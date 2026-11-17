package io.github.juelzx.crowline.core.domain.usecase

import io.github.juelzx.crowline.core.domain.geo.GeoMath
import io.github.juelzx.crowline.core.domain.scoring.CalculateMissionScoreUseCase
import io.github.juelzx.crowline.core.model.DeviationBand
import io.github.juelzx.crowline.core.model.GeoPoint
import io.github.juelzx.crowline.core.model.LocationSample
import io.github.juelzx.crowline.core.model.Mission
import io.github.juelzx.crowline.core.model.MissionScore
import io.github.juelzx.crowline.core.model.MissionStatus
import io.github.juelzx.crowline.core.model.Route
import io.github.juelzx.crowline.core.testing.FakeMissionRepository
import io.github.juelzx.crowline.core.testing.FakeRouteRepository
import io.github.juelzx.crowline.core.testing.FakeTrackRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.math.PI

class ObserveMissionProgressUseCaseTest {

    /** ~1.1 km eastbound line on the equator. */
    private val route = Route(
        id = 1,
        name = "",
        start = GeoPoint(0.0, 0.0),
        end = GeoPoint(0.0, 0.01),
        createdAtMillis = 0,
    )
    private val missions = FakeMissionRepository()
    private val tracks = FakeTrackRepository()
    private val observe = ObserveMissionProgressUseCase(
        missionRepository = missions,
        routeRepository = FakeRouteRepository(listOf(route)),
        trackRepository = tracks,
        calculateScore = CalculateMissionScoreUseCase(),
    )

    private fun degrees(meters: Double) = meters / (GeoMath.EARTH_RADIUS_METERS * PI / 180)

    private fun sample(eastMeters: Double, northMeters: Double, time: Long) =
        LocationSample(GeoPoint(degrees(northMeters), degrees(eastMeters)), accuracyMeters = 5f, timestampMillis = time)

    @Test
    fun `unknown mission has no progress`() = runTest {
        assertNull(observe(missionId = 99).first())
    }

    @Test
    fun `before reaching A the track is shown but not scored`() = runTest {
        missions.put(Mission(id = 7, routeId = 1, status = MissionStatus.ACTIVE, createdAtMillis = 0))
        tracks.add(7, 0, sample(-300.0, 0.0, time = 1))
        tracks.add(7, 0, sample(-200.0, 0.0, time = 2))

        val progress = observe(7).first()!!

        assertEquals(2, progress.track.single().size)
        assertEquals(MissionScore.EMPTY, progress.score)
    }

    @Test
    fun `only the part after reaching A counts for the score`() = runTest {
        missions.put(
            Mission(id = 7, routeId = 1, status = MissionStatus.ACTIVE, createdAtMillis = 0, startedAtMillis = 3),
        )
        // Approach far off the line, then 200 m on course 10 m north (left) of it.
        tracks.add(7, 0, sample(-100.0, 300.0, time = 1))
        tracks.add(7, 0, sample(-50.0, 200.0, time = 2))
        tracks.add(7, 0, sample(0.0, 10.0, time = 3))
        tracks.add(7, 0, sample(100.0, 10.0, time = 4))
        tracks.add(7, 1, sample(150.0, 10.0, time = 5))
        tracks.add(7, 1, sample(250.0, 10.0, time = 6))

        val progress = observe(7).first()!!

        assertEquals(listOf(4, 2), progress.track.map { it.size })
        assertEquals(200.0, progress.score.walkedMeters, 1.0)
        assertEquals(1.0, progress.score.shareWithin(DeviationBand.entries.first()), 1e-9)
        assertEquals(10.0, progress.score.maxDeviationMeters, 0.1)
        // Segment 0 on course from t=3 to t=4, segment 1 from t=5 to t=6; the pause in between is excluded.
        assertEquals(2L, progress.movingMillis)
    }
}
