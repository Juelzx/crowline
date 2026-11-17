package io.github.juelzx.crowline.core.domain.tracking

import io.github.juelzx.crowline.core.domain.geo.GeoMath
import io.github.juelzx.crowline.core.domain.scoring.CalculateMissionScoreUseCase
import io.github.juelzx.crowline.core.domain.usecase.ObserveMissionProgressUseCase
import io.github.juelzx.crowline.core.model.GeoPoint
import io.github.juelzx.crowline.core.model.LocationSample
import io.github.juelzx.crowline.core.model.Mission
import io.github.juelzx.crowline.core.model.MissionStatus
import io.github.juelzx.crowline.core.model.Route
import io.github.juelzx.crowline.core.testing.FakeLocationTracker
import io.github.juelzx.crowline.core.testing.FakeMissionRepository
import io.github.juelzx.crowline.core.testing.FakeRouteRepository
import io.github.juelzx.crowline.core.testing.FakeTrackRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.take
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
    private val routes = FakeRouteRepository(listOf(route))
    private val missions = FakeMissionRepository()
    private val tracks = FakeTrackRepository()

    private fun metersToDegrees(meters: Double) = meters / (GeoMath.EARTH_RADIUS_METERS * PI / 180)

    private fun sample(eastMeters: Double, time: Long) =
        LocationSample(GeoPoint(0.0, metersToDegrees(eastMeters)), accuracyMeters = 5f, timestampMillis = time)

    private fun useCase(vararg samples: LocationSample) = useCase(FakeLocationTracker(samples = samples.toList()))

    private fun useCase(locationTracker: FakeLocationTracker) = RunMissionTrackingUseCase(
        locationTracker = locationTracker,
        missionRepository = missions,
        routeRepository = routes,
        trackRepository = tracks,
        observeMissionProgress = ObserveMissionProgressUseCase(
            missions,
            routes,
            tracks,
            CalculateMissionScoreUseCase(),
        ),
    )

    @Test
    fun `inaccurate fixes are reported as poor signal but not recorded`() = runTest {
        missions.put(
            Mission(id = 7, routeId = 1, status = MissionStatus.PAUSED, createdAtMillis = 0, startedAtMillis = 1),
        )
        val good = sample(100.0, time = 1)
        val inaccurate = sample(200.0, time = 2).copy(accuracyMeters = 45f)
        val tracker = FakeLocationTracker(updates = flowOf(good, inaccurate))

        val emitted = useCase(tracker)(missionId = 7).take(3).toList()

        val poor = emitted.last()
        assertEquals(GpsQuality.POOR, poor.gps.quality)
        assertEquals(false, poor.gps.isScored)
        assertEquals(true, poor.gps.isWeak)
        // The last usable position stays visible.
        assertEquals(good, poor.fix?.sample)
        assertEquals(listOf(1L), tracks.samples(7).map { it.second.timestampMillis })
    }

    @Test
    fun `a gap without fixes is reported as lost signal`() = runTest {
        missions.put(
            Mission(id = 7, routeId = 1, status = MissionStatus.PAUSED, createdAtMillis = 0, startedAtMillis = 1),
        )
        val tracker = FakeLocationTracker(
            updates = flow {
                emit(sample(100.0, time = 1))
                delay(20_000)
                emit(sample(110.0, time = 2))
            },
        )

        val qualities = useCase(tracker)(missionId = 7).take(4).toList().map { it.gps.quality }

        assertEquals(
            listOf(GpsQuality.SEARCHING, GpsQuality.GOOD, GpsQuality.LOST, GpsQuality.GOOD),
            qualities,
        )
    }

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
        assertEquals(listOf(1L, 2L, 3L, 4L), tracks.samples(7).map { it.second.timestampMillis })
        assertEquals(setOf(0), tracks.samples(7).map { it.first }.toSet())

        // The final score is stored: on course from t=2 (A) to t=4 (B), 1110 m straight on the line.
        val result = missions.observeResults().first().getValue(7)
        assertEquals(1_110.0, result.score.walkedMeters, 1.0)
        assertEquals(2L, result.movingMillis)
    }

    @Test
    fun `resuming a started mission continues on course in a new segment`() = runTest {
        missions.put(
            Mission(id = 7, routeId = 1, status = MissionStatus.PAUSED, createdAtMillis = 0, startedAtMillis = 2),
        )
        tracks.add(missionId = 7, segment = 0, sample = sample(100.0, time = 1))

        val emitted = useCase(sample(300.0, time = 10))(missionId = 7).toList()

        assertEquals(TrackingPhase.ON_COURSE, emitted.first().phase)
        assertEquals(MissionStatus.ACTIVE, missions.get(7).status)
        assertEquals(1, tracks.samples(7).last().first)
    }

    @Test(expected = IllegalStateException::class)
    fun `finished missions cannot be tracked again`() = runTest {
        missions.put(Mission(id = 7, routeId = 1, status = MissionStatus.FINISHED, createdAtMillis = 0))

        useCase(sample(0.0, time = 1))(missionId = 7).toList()
    }
}
