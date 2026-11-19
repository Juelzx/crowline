package io.github.juelzx.crowline.core.domain.usecase

import io.github.juelzx.crowline.core.model.GeoPoint
import io.github.juelzx.crowline.core.model.Mission
import io.github.juelzx.crowline.core.model.MissionStatus
import io.github.juelzx.crowline.core.model.Route
import io.github.juelzx.crowline.core.testing.FakeMissionRepository
import io.github.juelzx.crowline.core.testing.FakeRouteRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SavedRoutesUseCaseTest {

    private val a = GeoPoint(51.16, 10.45)
    private val b = GeoPoint(51.17, 10.47)

    private val routes = FakeRouteRepository(nowMillis = { 1_000L })
    private val missions = FakeMissionRepository()
    private val saveRoute = SaveRouteUseCase(routes)
    private val removeSavedRoute = RemoveSavedRouteUseCase(routes, missions)
    private val observeSavedRoutes = ObserveSavedRoutesUseCase(routes, missions)

    @Test
    fun `saving stores a saved route without a mission`() = runTest {
        val id = saveRoute(routeId = null, name = " Sonntagslinie ", start = a, end = b, placeLabel = "Stadtpark")

        val route = routes.current.single()
        assertEquals(id, route.id)
        assertEquals("Sonntagslinie", route.name)
        assertEquals("Stadtpark", route.placeLabel)
        assertTrue(route.saved)
        assertTrue(missions.observeMissions().first().isEmpty())
    }

    @Test
    fun `saving the same route again renames it instead of copying it`() = runTest {
        val id = saveRoute(routeId = null, name = "Alt", start = a, end = b, placeLabel = null)

        val again = saveRoute(routeId = id, name = "Neu", start = a, end = b, placeLabel = null)

        assertEquals(id, again)
        assertEquals(listOf("Neu"), routes.current.map(Route::name))
    }

    @Test
    fun `a moved line is saved as a new route`() = runTest {
        val id = saveRoute(routeId = null, name = "Alt", start = a, end = b, placeLabel = null)

        val moved = saveRoute(routeId = id, name = "Alt", start = a, end = GeoPoint(51.18, 10.48), placeLabel = null)

        assertEquals(2, routes.current.size)
        assertTrue(moved != id)
    }

    @Test
    fun `only saved routes are listed, newest first, with their attempts`() = runTest {
        val routes = FakeRouteRepository(
            listOf(
                route(id = 1, createdAt = 100),
                route(id = 2, createdAt = 300),
                route(id = 3, createdAt = 200, saved = false),
            ),
        )
        missions.put(mission(id = 1, routeId = 1))
        missions.put(mission(id = 2, routeId = 1))

        val items = ObserveSavedRoutesUseCase(routes, missions)().first()

        assertEquals(listOf(2L, 1L), items.map { it.route.id })
        assertEquals(listOf(0, 2), items.map(SavedRouteItem::attempts))
        assertTrue(items.all { it.lengthMeters > 0 })
    }

    @Test
    fun `removing an unused route deletes it`() = runTest {
        val id = saveRoute(routeId = null, name = "", start = a, end = b, placeLabel = null)

        removeSavedRoute(id)

        assertTrue(routes.current.isEmpty())
    }

    @Test
    fun `removing a walked route keeps it for its missions`() = runTest {
        val id = saveRoute(routeId = null, name = "", start = a, end = b, placeLabel = null)
        missions.createMission(id)

        removeSavedRoute(id)

        assertFalse(routes.current.single().saved)
        assertTrue(observeSavedRoutes().first().isEmpty())
    }

    private fun route(id: Long, createdAt: Long, saved: Boolean = true) =
        Route(id = id, name = "Route $id", start = a, end = b, createdAtMillis = createdAt, saved = saved)

    private fun mission(id: Long, routeId: Long) =
        Mission(id = id, routeId = routeId, status = MissionStatus.FINISHED, createdAtMillis = 0)
}
