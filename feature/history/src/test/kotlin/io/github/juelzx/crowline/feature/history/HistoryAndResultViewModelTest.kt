package io.github.juelzx.crowline.feature.history

import io.github.juelzx.crowline.core.domain.scoring.CalculateMissionScoreUseCase
import io.github.juelzx.crowline.core.domain.usecase.DeleteMissionUseCase
import io.github.juelzx.crowline.core.domain.usecase.ObserveMissionListUseCase
import io.github.juelzx.crowline.core.domain.usecase.ObserveMissionProgressUseCase
import io.github.juelzx.crowline.core.domain.usecase.ObserveSavedRoutesUseCase
import io.github.juelzx.crowline.core.domain.usecase.RemoveSavedRouteUseCase
import io.github.juelzx.crowline.core.domain.usecase.StartNewAttemptUseCase
import io.github.juelzx.crowline.core.model.GeoPoint
import io.github.juelzx.crowline.core.model.Mission
import io.github.juelzx.crowline.core.model.MissionStatus
import io.github.juelzx.crowline.core.model.Route
import io.github.juelzx.crowline.core.testing.FakeMissionRepository
import io.github.juelzx.crowline.core.testing.FakeRouteRepository
import io.github.juelzx.crowline.core.testing.FakeTrackRepository
import io.github.juelzx.crowline.core.testing.FakeTrackingController
import io.github.juelzx.crowline.core.testing.MainDispatcherRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class HistoryAndResultViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val route = Route(
        id = 1,
        name = "",
        start = GeoPoint(0.0, 0.0),
        end = GeoPoint(0.0, 0.01),
        createdAtMillis = 0,
        saved = true,
    )
    private val routes = FakeRouteRepository(listOf(route))
    private val missions = FakeMissionRepository().apply {
        put(Mission(id = 1, routeId = 1, status = MissionStatus.FINISHED, createdAtMillis = 1))
        put(Mission(id = 2, routeId = 1, status = MissionStatus.PAUSED, createdAtMillis = 2))
        put(Mission(id = 3, routeId = 1, status = MissionStatus.ABORTED, createdAtMillis = 3))
    }

    // Lazy: ViewModel scopes must be created after the rule has replaced Dispatchers.Main.
    private val history by lazy {
        HistoryViewModel(
            ObserveMissionListUseCase(missions, routes),
            ObserveSavedRoutesUseCase(routes, missions),
            DeleteMissionUseCase(missions, FakeTrackingController()),
            RemoveSavedRouteUseCase(routes, missions),
        )
    }
    private val result by lazy {
        ResultViewModel(
            missionId = 1,
            observeMissionProgress = ObserveMissionProgressUseCase(
                missions,
                routes,
                FakeTrackRepository(),
                CalculateMissionScoreUseCase(),
            ),
            startNewAttempt = StartNewAttemptUseCase(missions),
            deleteMission = DeleteMissionUseCase(missions, FakeTrackingController()),
        )
    }

    @Test
    fun `filters split open from done missions`() = runTest(mainDispatcherRule.dispatcher) {
        backgroundScope.launch { history.uiState.collect {} }
        testScheduler.advanceUntilIdle()

        assertEquals(listOf(3L, 2L, 1L), history.uiState.value.visibleItems.map { it.mission.id })
        history.setFilter(HistoryFilter.OPEN)
        assertEquals(listOf(2L), history.uiState.value.visibleItems.map { it.mission.id })
        history.setFilter(HistoryFilter.DONE)
        assertEquals(listOf(3L, 1L), history.uiState.value.visibleItems.map { it.mission.id })
    }

    @Test
    fun `routes tab lists saved routes and removing keeps walked ones`() = runTest(mainDispatcherRule.dispatcher) {
        backgroundScope.launch { history.uiState.collect {} }
        testScheduler.advanceUntilIdle()

        history.setSection(HistorySection.ROUTES)
        assertEquals(HistorySection.ROUTES, history.uiState.value.section)
        assertEquals(listOf(1L to 3), history.uiState.value.routes.map { it.route.id to it.attempts })

        history.removeRoute(1)
        testScheduler.advanceUntilIdle()

        assertTrue(history.uiState.value.routes.isEmpty())
        assertEquals(3, history.uiState.value.items.size)
    }

    @Test
    fun `walk again creates a fresh mission on the same route`() = runTest(mainDispatcherRule.dispatcher) {
        backgroundScope.launch { result.uiState.collect {} }
        testScheduler.advanceUntilIdle()

        result.onAction(ResultAction.WalkAgain)
        testScheduler.advanceUntilIdle()

        val newId = result.uiState.value.newMissionId!!
        assertEquals(MissionStatus.PLANNED, missions.get(newId).status)
        assertEquals(1L, missions.get(newId).routeId)

        result.onAction(ResultAction.NewMissionOpened)
        testScheduler.advanceUntilIdle()
        assertNull(result.uiState.value.newMissionId)
    }

    @Test
    fun `deleting from the result removes the mission`() = runTest(mainDispatcherRule.dispatcher) {
        backgroundScope.launch { result.uiState.collect {} }
        testScheduler.advanceUntilIdle()

        result.onAction(ResultAction.Delete)
        testScheduler.advanceUntilIdle()

        assertEquals(true, result.uiState.value.isDeleted)
        assertEquals(listOf(2L, 3L), missions.observeMissions().first().map { it.id }.sorted())
    }
}
