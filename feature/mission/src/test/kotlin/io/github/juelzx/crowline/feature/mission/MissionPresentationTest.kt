package io.github.juelzx.crowline.feature.mission

import io.github.juelzx.crowline.core.domain.geo.GeoMath
import io.github.juelzx.crowline.core.domain.geo.StraightLine
import io.github.juelzx.crowline.core.domain.tracking.LiveFix
import io.github.juelzx.crowline.core.domain.tracking.LiveTracking
import io.github.juelzx.crowline.core.domain.tracking.TrackingPhase
import io.github.juelzx.crowline.core.model.GeoPoint
import io.github.juelzx.crowline.core.model.LocationSample
import io.github.juelzx.crowline.core.model.Mission
import io.github.juelzx.crowline.core.model.MissionStatus
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.PI

class MissionPresentationTest {

    /** ~1.1 km eastbound line on the equator. */
    private val line = StraightLine(GeoPoint(0.0, 0.0), GeoPoint(0.0, 0.01))

    private fun east(meters: Double) = GeoPoint(0.0, meters / (GeoMath.EARTH_RADIUS_METERS * PI / 180))

    private fun mission(status: MissionStatus, started: Boolean) = Mission(
        id = 1,
        routeId = 1,
        status = status,
        createdAtMillis = 0,
        startedAtMillis = if (started) 1 else null,
    )

    private fun live(phase: TrackingPhase, eastMeters: Double): LiveTracking {
        val point = east(eastMeters)
        return LiveTracking(
            missionId = 1,
            phase = phase,
            fix = LiveFix(
                sample = LocationSample(point, accuracyMeters = 5f, timestampMillis = 0),
                position = line.locate(point),
                distanceToStartMeters = 0.0,
                distanceToEndMeters = 0.0,
            ),
        )
    }

    @Test
    fun `offsets map to the tightest band containing them`() {
        assertEquals(0, bandIndexOf(0.0))
        assertEquals(0, bandIndexOf(-25.0))
        assertEquals(1, bandIndexOf(25.1))
        assertEquals(3, bandIndexOf(-99.0))
        assertEquals(4, bandIndexOf(150.0))
    }

    @Test
    fun `progress follows the live fix while on course`() {
        val state = MissionUiState(
            isLoading = false,
            mission = mission(MissionStatus.ACTIVE, started = true),
            live = live(TrackingPhase.ON_COURSE, eastMeters = line.lengthMeters / 2),
        )

        assertEquals(0.5, state.progressFraction(line), 1e-6)
    }

    @Test
    fun `progress is zero while approaching A`() {
        val state = MissionUiState(
            isLoading = false,
            mission = mission(MissionStatus.ACTIVE, started = false),
            live = live(TrackingPhase.APPROACHING_START, eastMeters = -100.0),
        )

        assertEquals(0.0, state.progressFraction(line), 1e-9)
    }

    @Test
    fun `paused missions show progress of the last recorded point`() {
        val state = MissionUiState(
            isLoading = false,
            mission = mission(MissionStatus.PAUSED, started = true),
            track = listOf(listOf(east(0.0), east(line.lengthMeters / 4))),
        )

        assertEquals(0.25, state.progressFraction(line), 1e-6)
    }

    @Test
    fun `finished missions are complete and progress never leaves 0 to 1`() {
        val finished = MissionUiState(isLoading = false, mission = mission(MissionStatus.FINISHED, started = true))
        val overshoot = MissionUiState(
            isLoading = false,
            mission = mission(MissionStatus.ACTIVE, started = true),
            live = live(TrackingPhase.ON_COURSE, eastMeters = line.lengthMeters * 2),
        )

        assertEquals(1.0, finished.progressFraction(line), 1e-9)
        assertEquals(1.0, overshoot.progressFraction(line), 1e-9)
    }
}
