package io.github.juelzx.crowline.core.domain.usecase

import io.github.juelzx.crowline.core.model.GeoPoint
import io.github.juelzx.crowline.core.model.Mission
import io.github.juelzx.crowline.core.model.MissionResult
import io.github.juelzx.crowline.core.model.MissionScore
import io.github.juelzx.crowline.core.model.MissionStatus
import io.github.juelzx.crowline.core.model.Route
import io.github.juelzx.crowline.core.testing.FakeMissionRepository
import io.github.juelzx.crowline.core.testing.FakeRouteRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ObserveMissionListUseCaseTest {

    private val route = Route(
        id = 1,
        name = "Sonntagslinie",
        start = GeoPoint(0.0, 0.0),
        end = GeoPoint(0.0, 0.01),
        createdAtMillis = 0,
    )
    private val missions = FakeMissionRepository()
    private val observe = ObserveMissionListUseCase(missions, FakeRouteRepository(listOf(route)))

    @Test
    fun `missions come newest first with route, length and stored result`() = runTest {
        missions.put(Mission(id = 1, routeId = 1, status = MissionStatus.FINISHED, createdAtMillis = 100))
        missions.put(Mission(id = 2, routeId = 1, status = MissionStatus.PAUSED, createdAtMillis = 200))
        val result = MissionResult(MissionScore.EMPTY.copy(walkedMeters = 1_100.0), movingMillis = 60_000)
        missions.saveResult(1, result)

        val items = observe().first()

        assertEquals(listOf(2L, 1L), items.map { it.mission.id })
        assertNull(items[0].result)
        assertEquals(result, items[1].result)
        assertEquals("Sonntagslinie", items[1].route.name)
        assertEquals(1_113.0, items[1].lengthMeters, 2.0)
    }

    @Test
    fun `missions whose route is gone are left out`() = runTest {
        missions.put(Mission(id = 3, routeId = 99, status = MissionStatus.PLANNED, createdAtMillis = 0))

        assertEquals(emptyList<MissionListItem>(), observe().first())
    }
}
