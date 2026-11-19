package io.github.juelzx.crowline.core.domain.usecase

import io.github.juelzx.crowline.core.model.GeoPoint
import io.github.juelzx.crowline.core.model.MissionStatus
import io.github.juelzx.crowline.core.testing.FakeMissionRepository
import io.github.juelzx.crowline.core.testing.FakeRouteRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CreateLineMissionUseCaseTest {

    private val routes = FakeRouteRepository(nowMillis = { 1_000L })
    private val missions = FakeMissionRepository()
    private val createLineMission = CreateLineMissionUseCase(routes, missions)

    private val a = GeoPoint(51.16, 10.45)
    private val b = GeoPoint(51.17, 10.47)

    @Test
    fun `saves the route and plans a mission on it`() = runTest {
        val missionId = createLineMission(name = "  Sonntagslinie ", start = a, end = b, placeLabel = "Stadtpark")

        val route = routes.current.single()
        assertEquals("Sonntagslinie", route.name)
        assertEquals("Stadtpark", route.placeLabel)
        assertEquals(a, route.start)
        assertEquals(b, route.end)
        assertEquals(1_000L, route.createdAtMillis)
        assertFalse(route.saved)

        val mission = missions.get(missionId)
        assertEquals(route.id, mission.routeId)
        assertEquals(MissionStatus.PLANNED, mission.status)
    }

    @Test
    fun `a saved route is reused and renamed`() = runTest {
        val routeId = routes.createRoute(name = "Alt", start = a, end = b, placeLabel = null, saved = true)

        val missionId = createLineMission(name = "Neu", start = a, end = b, placeLabel = null, routeId = routeId)

        val route = routes.current.single()
        assertEquals("Neu", route.name)
        assertTrue(route.saved)
        assertEquals(routeId, missions.get(missionId).routeId)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `a line needs two different points`() = runTest {
        createLineMission(name = "", start = a, end = a, placeLabel = null)
    }
}
