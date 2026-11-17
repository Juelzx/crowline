package io.github.juelzx.crowline.core.domain.tracking

import io.github.juelzx.crowline.core.domain.geo.GeoMath
import io.github.juelzx.crowline.core.domain.location.LocationTracker
import io.github.juelzx.crowline.core.domain.repository.MissionRepository
import io.github.juelzx.crowline.core.domain.repository.RouteRepository
import io.github.juelzx.crowline.core.domain.repository.TrackRepository
import io.github.juelzx.crowline.core.model.GeoPoint
import io.github.juelzx.crowline.core.model.LocationSample
import io.github.juelzx.crowline.core.model.Mission
import io.github.juelzx.crowline.core.model.MissionStatus
import io.github.juelzx.crowline.core.model.Route
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.PI

class RunMissionTrackingUseCaseTest {

    private val route = Route(
        id = 1,
        name = "Test",
        start = GeoPoint(0.0, 0.0),
        end = GeoPoint(0.0, 0.01),
        createdAtMillis = 0,
    )
    private val routes = FakeRouteRepository(route)
    private val missions = FakeMissionRepository()
    private val tracks = FakeTrackRepository()

    private fun metersToDegrees(meters: Double) = meters / (GeoMath.EARTH_RADIUS_METERS * PI / 180)

    private fun sample(eastMeters: Double, time: Long) =
        LocationSample(GeoPoint(0.0, metersToDegrees(eastMeters)), accuracyMeters = 5f, timestampMillis = time)

    private fun useCase(vararg samples: LocationSample) = RunMissionTrackingUseCase(
        locationTracker = FakeLocationTracker(samples.toList()),
        missionRepository = missions,
        routeRepository = routes,
        trackRepository = tracks,
    )

    @Test
    fun `full walk records start, finish and completes`() = runTest {
        missions.put(Mission(id = 7, routeId = 1, status = MissionStatus.PLANNED, createdAtMillis = 0))

        val emitted = useCase(
            sample(-50.0, time = 1),
            sample(0.0, time = 2),
            sample(500.0, time = 3),
            sample(1_110.0, time = 4),
            sample(1_200.0, time = 5), // after finish: must not be consumed
        )(missionId = 7).toList()

        val mission = missions.get(7)
        assertEquals(MissionStatus.FINISHED, mission.status)
        assertEquals(2L, mission.startedAtMillis)
        assertEquals(
            listOf(TrackingPhase.APPROACHING_START, TrackingPhase.APPROACHING_START, TrackingPhase.ON_COURSE,
                TrackingPhase.ON_COURSE, TrackingPhase.FINISHED),
            emitted.map(LiveTracking::phase),
        )
        assertEquals(listOf(1L, 2L, 3L, 4L), tracks.samples.map { it.second.timestampMillis })
        assertEquals(setOf(0), tracks.samples.map { it.first }.toSet())
    }

    @Test
    fun `resuming a started mission continues on course in a new segment`() = runTest {
        missions.put(
            Mission(id = 7, routeId = 1, status = MissionStatus.PAUSED, createdAtMillis = 0, startedAtMillis = 2),
        )
        tracks.samples += 0 to sample(100.0, time = 1)

        val emitted = useCase(sample(300.0, time = 10))(missionId = 7).toList()

        assertEquals(TrackingPhase.ON_COURSE, emitted.first().phase)
        assertEquals(MissionStatus.ACTIVE, missions.get(7).status)
        assertEquals(1, tracks.samples.last().first)
    }

    @Test(expected = IllegalStateException::class)
    fun `finished missions cannot be tracked again`() = runTest {
        missions.put(Mission(id = 7, routeId = 1, status = MissionStatus.FINISHED, createdAtMillis = 0))

        useCase(sample(0.0, time = 1))(missionId = 7).toList()
    }
}

private class FakeLocationTracker(private val samples: List<LocationSample>) : LocationTracker {
    override fun locationUpdates(intervalMillis: Long): Flow<LocationSample> = samples.asFlow()
}

private class FakeRouteRepository(private val route: Route) : RouteRepository {
    override fun observeRoutes(): Flow<List<Route>> = flowOf(listOf(route))
    override fun observeRoute(id: Long): Flow<Route?> = flowOf(route.takeIf { it.id == id })
    override suspend fun saveRoute(route: Route): Long = route.id
    override suspend fun deleteRoute(id: Long) = Unit
}

private class FakeMissionRepository : MissionRepository {
    private val missions = MutableStateFlow<Map<Long, Mission>>(emptyMap())

    fun put(mission: Mission) {
        missions.value += mission.id to mission
    }

    fun get(id: Long): Mission = missions.value.getValue(id)

    override fun observeMissions(): Flow<List<Mission>> = missions.map { it.values.toList() }
    override fun observeMission(id: Long): Flow<Mission?> = missions.map { it[id] }
    override suspend fun createMission(routeId: Long): Long = error("not needed")

    override suspend fun updateStatus(id: Long, status: MissionStatus) = put(get(id).copy(status = status))

    override suspend fun markStarted(id: Long, atMillis: Long) {
        if (get(id).startedAtMillis == null) put(get(id).copy(startedAtMillis = atMillis))
    }
}

private class FakeTrackRepository : TrackRepository {
    val samples = mutableListOf<Pair<Int, LocationSample>>()

    override fun observeTrack(missionId: Long): Flow<List<List<LocationSample>>> = error("not needed")
    override suspend fun nextSegmentIndex(missionId: Long): Int = (samples.maxOfOrNull { it.first } ?: -1) + 1
    override suspend fun appendSample(missionId: Long, segment: Int, sample: LocationSample) {
        samples += segment to sample
    }
}
