package io.github.juelzx.crowline.feature.planner

import io.github.juelzx.crowline.core.domain.geo.StraightLine
import io.github.juelzx.crowline.core.domain.usecase.CreateLineMissionUseCase
import io.github.juelzx.crowline.core.domain.usecase.ResolvePlaceLabelUseCase
import io.github.juelzx.crowline.core.domain.usecase.SaveRouteUseCase
import io.github.juelzx.crowline.core.map.CameraFocus
import io.github.juelzx.crowline.core.model.GeoPoint
import io.github.juelzx.crowline.core.model.LocationSample
import io.github.juelzx.crowline.core.model.PlaceSuggestion
import io.github.juelzx.crowline.core.testing.FakeLocationSettings
import io.github.juelzx.crowline.core.testing.FakeLocationTracker
import io.github.juelzx.crowline.core.testing.FakeMissionRepository
import io.github.juelzx.crowline.core.testing.FakePlaceSearch
import io.github.juelzx.crowline.core.testing.FakeReverseGeocoder
import io.github.juelzx.crowline.core.testing.FakeRouteRepository
import io.github.juelzx.crowline.core.testing.FakeTrackingController
import io.github.juelzx.crowline.core.testing.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlannerViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val a = GeoPoint(51.16, 10.45)
    private val b = GeoPoint(51.17, 10.47)
    private val c = GeoPoint(51.18, 10.40)

    private val locationTracker = FakeLocationTracker()
    private val geocoder = FakeReverseGeocoder(mapOf(a to "Stadtpark", b to "Alte Brücke"))
    private val routes = FakeRouteRepository()
    private val missions = FakeMissionRepository()
    private val tracking = FakeTrackingController()
    private val bremen = PlaceSuggestion(
        name = "Bremen",
        point = GeoPoint(53.08, 8.80),
        country = "Deutschland",
        bounds = listOf(GeoPoint(53.23, 8.48), GeoPoint(53.01, 8.99)),
    )
    private val placeSearch = FakePlaceSearch(listOf(bremen))

    // Lazy: the ViewModel scope must be created after the rule has replaced Dispatchers.Main.
    private val viewModel by lazy {
        PlannerViewModel(
            locationTracker = locationTracker,
            locationSettings = FakeLocationSettings(),
            resolvePlaceLabel = ResolvePlaceLabelUseCase(geocoder),
            createLineMission = CreateLineMissionUseCase(routes, missions),
            trackingController = tracking,
            placeSearch = placeSearch,
            saveRouteUseCase = SaveRouteUseCase(routes),
            routeRepository = routes,
        )
    }

    private val state get() = viewModel.uiState.value

    private fun tap(point: GeoPoint) = viewModel.onAction(PlannerAction.MapTapped(point))

    @Test
    fun `two taps set A and B and describe the line`() {
        assertEquals(PlannerStep.PLACE_START, state.step)

        tap(a)
        assertEquals(PlannerStep.PLACE_END, state.step)
        assertEquals(a, state.start)

        tap(b)
        assertEquals(PlannerStep.REVIEW, state.step)
        assertEquals(b, state.end)
        val expected = StraightLine(a, b)
        assertEquals(expected.lengthMeters, state.line!!.lengthMeters, 1e-6)
        assertEquals(expected.bearingDegrees, state.line!!.bearingDegrees, 1e-6)
        assertEquals(PlaceLabelState.Resolved("Stadtpark → Alte Brücke"), state.place)
    }

    @Test
    fun `tapping A again does not create a zero-length line`() {
        tap(a)
        tap(a)

        assertEquals(PlannerStep.PLACE_END, state.step)
    }

    @Test
    fun `a further tap starts a new line there`() {
        tap(a)
        tap(b)
        tap(c)

        assertEquals(c, state.start)
        assertNull(state.end)
        assertNull(state.line)
        assertNull(state.place)
    }

    @Test
    fun `reset clears the line but keeps the name`() {
        tap(a)
        tap(b)
        viewModel.onAction(PlannerAction.NameChanged("Sonntagslinie"))

        viewModel.onAction(PlannerAction.ResetLine)

        assertEquals(PlannerStep.PLACE_START, state.step)
        assertEquals("Sonntagslinie", state.name)
    }

    @Test
    fun `the place is loading until the lookup returns`() {
        val gate = CompletableDeferred<Unit>()
        geocoder.gate = gate
        tap(a)
        tap(b)
        assertEquals(PlaceLabelState.Loading, state.place)

        gate.complete(Unit)

        assertEquals(PlaceLabelState.Resolved("Stadtpark → Alte Brücke"), state.place)
    }

    @Test
    fun `starting a mission saves the route with name and place`() {
        tap(a)
        tap(b)
        viewModel.onAction(PlannerAction.NameChanged("Sonntagslinie"))

        viewModel.onAction(PlannerAction.StartMission)

        val route = routes.current.single()
        assertEquals("Sonntagslinie", route.name)
        assertEquals("Stadtpark → Alte Brücke", route.placeLabel)
        val missionId = state.createdMissionId!!
        assertEquals(route.id, missions.get(missionId).routeId)

        viewModel.onAction(PlannerAction.MissionOpened)
        assertNull(state.createdMissionId)
        // Back on the planner the map is clean for the next line.
        assertEquals(PlannerStep.PLACE_START, state.step)
        assertEquals("", state.name)
    }

    @Test
    fun `starting a mission waits for a pending place lookup`() {
        val gate = CompletableDeferred<Unit>()
        geocoder.gate = gate
        tap(a)
        tap(b)

        viewModel.onAction(PlannerAction.StartMission)
        assertEquals(true, state.isCreatingMission)
        assertEquals(emptyList<Any>(), routes.current)

        gate.complete(Unit)

        assertEquals("Stadtpark → Alte Brücke", routes.current.single().placeLabel)
        assertEquals(false, state.isCreatingMission)
    }

    @Test
    fun `locate me shows the position and moves the camera`() {
        val initialFocus = state.cameraFocus!!
        locationTracker.current = LocationSample(c, accuracyMeters = 5f, timestampMillis = 0)

        viewModel.onAction(PlannerAction.LocateMe)

        assertEquals(c, state.userLocation)
        assertEquals(c, (state.cameraFocus as CameraFocus.Point).target)
        assertNotEquals(initialFocus.requestId, state.cameraFocus!!.requestId)
    }

    @Test
    fun `without a fix the camera stays put`() {
        val initialFocus = state.cameraFocus

        viewModel.onAction(PlannerAction.LocateMe)

        assertEquals(initialFocus, state.cameraFocus)
        assertNull(state.userLocation)
    }

    @Test
    fun `exposes the mission the tracking service is walking`() = runTest(mainDispatcherRule.dispatcher) {
        backgroundScope.launch { viewModel.runningMissionId.collect {} }
        assertNull(viewModel.runningMissionId.value)

        tracking.start(missionId = 7)
        assertEquals(7L, viewModel.runningMissionId.value)

        tracking.pause()
        assertNull(viewModel.runningMissionId.value)
    }

    @Test
    fun `typing searches after a pause and only once`() = runTest(mainDispatcherRule.dispatcher) {
        viewModel.onAction(PlannerAction.OpenSearch)

        viewModel.onAction(PlannerAction.SearchQueryChanged("br"))
        viewModel.onAction(PlannerAction.SearchQueryChanged("bre"))
        assertTrue(state.search!!.isLoading)
        advanceTimeBy(PlannerViewModel.SEARCH_DEBOUNCE_MILLIS - 1)
        assertTrue(placeSearch.queries.isEmpty())

        advanceUntilIdle()
        assertEquals(listOf("bre"), placeSearch.queries)
        assertEquals(listOf(bremen), state.search!!.results)
        assertEquals(false, state.search!!.isLoading)
    }

    @Test
    fun `a single letter is not sent`() = runTest(mainDispatcherRule.dispatcher) {
        viewModel.onAction(PlannerAction.OpenSearch)

        viewModel.onAction(PlannerAction.SearchQueryChanged("b"))
        advanceUntilIdle()

        assertTrue(placeSearch.queries.isEmpty())
        assertEquals(PlaceSearchState(query = "b"), state.search)
    }

    @Test
    fun `an unreachable service is reported, not shown as no results`() = runTest(mainDispatcherRule.dispatcher) {
        placeSearch.failing = true
        viewModel.onAction(PlannerAction.OpenSearch)

        viewModel.onAction(PlannerAction.SearchQueryChanged("bre"))
        advanceUntilIdle()

        assertTrue(state.search!!.failed)
    }

    @Test
    fun `choosing a place closes the search and centers the map on it`() = runTest(mainDispatcherRule.dispatcher) {
        viewModel.onAction(PlannerAction.OpenSearch)

        viewModel.onAction(PlannerAction.PlaceSelected(bremen))

        assertNull(state.search)
        assertEquals(bremen.point, (state.cameraFocus as CameraFocus.Point).target)
        assertEquals(PlannerStep.PLACE_START, state.step)
    }

    @Test
    fun `a map tap while searching only closes the search`() {
        viewModel.onAction(PlannerAction.OpenSearch)

        tap(a)

        assertNull(state.search)
        assertNull(state.start)
    }

    @Test
    fun `saving keeps the line on the map without starting it`() {
        tap(a)
        tap(b)
        viewModel.onAction(PlannerAction.NameChanged("Sonntagslinie"))

        viewModel.onAction(PlannerAction.SaveRoute)

        val route = routes.current.single()
        assertTrue(route.saved)
        assertEquals("Sonntagslinie", route.name)
        assertEquals("Stadtpark → Alte Brücke", route.placeLabel)
        assertTrue(missions.current.isEmpty())
        assertEquals(PlannerStep.REVIEW, state.step)
        assertTrue(state.isSaved)
    }

    @Test
    fun `renaming a saved line makes it savable again and updates the same route`() {
        tap(a)
        tap(b)
        viewModel.onAction(PlannerAction.SaveRoute)

        viewModel.onAction(PlannerAction.NameChanged("Neu"))
        assertFalse(state.isSaved)
        viewModel.onAction(PlannerAction.SaveRoute)

        assertEquals(listOf("Neu"), routes.current.map { it.name })
        assertTrue(state.isSaved)
    }

    @Test
    fun `moving the line after saving leaves it unsaved`() {
        tap(a)
        tap(b)
        viewModel.onAction(PlannerAction.SaveRoute)

        tap(c)

        assertNull(state.savedRouteId)
        assertFalse(state.isSaved)
    }

    @Test
    fun `an opened saved route is shown and walked on the same route`() {
        val routeId = routes.current.size.toLong() + 1
        tap(a)
        tap(b)
        viewModel.onAction(PlannerAction.NameChanged("Sonntagslinie"))
        viewModel.onAction(PlannerAction.SaveRoute)
        viewModel.onAction(PlannerAction.ResetLine)

        viewModel.onAction(PlannerAction.OpenRoute(routeId))

        assertEquals(a, state.start)
        assertEquals(b, state.end)
        assertEquals("Sonntagslinie", state.name)
        assertEquals(PlaceLabelState.Resolved("Stadtpark → Alte Brücke"), state.place)
        assertTrue(state.isSaved)
        assertEquals(listOf(a, b), (state.cameraFocus as CameraFocus.Bounds).points)

        viewModel.onAction(PlannerAction.StartMission)

        assertEquals(1, routes.current.size)
        assertEquals(routeId, missions.get(state.createdMissionId!!).routeId)
    }
}
