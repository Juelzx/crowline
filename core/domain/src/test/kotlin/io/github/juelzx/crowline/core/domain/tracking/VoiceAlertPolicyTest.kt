package io.github.juelzx.crowline.core.domain.tracking

import io.github.juelzx.crowline.core.domain.geo.LinePosition
import io.github.juelzx.crowline.core.model.GeoPoint
import io.github.juelzx.crowline.core.model.LocationSample
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VoiceAlertPolicyTest {

    private val policy = VoiceAlertPolicy(VoiceAlertConfig(repeatIntervalMillis = 30_000, hysteresisMeters = 5.0))
    private val onCourse = VoiceAlertState(phase = TrackingPhase.ON_COURSE)

    private fun live(offset: Double, atSeconds: Long, phase: TrackingPhase = TrackingPhase.ON_COURSE) =
        LiveTracking(
            missionId = 1,
            phase = phase,
            fix = LiveFix(
                sample = LocationSample(GeoPoint(0.0, 0.0), accuracyMeters = 5f, timestampMillis = atSeconds * 1_000),
                position = LinePosition(offsetMeters = offset, alongTrackFraction = 0.5),
                distanceToStartMeters = 0.0,
                distanceToEndMeters = 0.0,
            ),
        )

    /** Feeds [updates] through the policy and returns the alerts in order (null = silent). */
    private fun run(start: VoiceAlertState, vararg updates: LiveTracking): List<VoiceAlert?> {
        var state = start
        return updates.map { update ->
            val (next, alert) = policy.next(state, update)
            state = next
            alert
        }
    }

    @Test
    fun `reaching A and B is announced`() {
        val approaching = VoiceAlertState(phase = TrackingPhase.APPROACHING_START)

        val alerts = run(
            approaching,
            live(offset = 3.0, atSeconds = 1),
            live(offset = 2.0, atSeconds = 2, phase = TrackingPhase.FINISHED),
        )

        assertEquals(listOf(VoiceAlert.StartReached, VoiceAlert.FinishReached), alerts)
    }

    @Test
    fun `each threshold is announced once on the way out`() {
        val alerts = run(
            onCourse,
            live(offset = 10.0, atSeconds = 1),
            live(offset = 26.0, atSeconds = 2),
            live(offset = 30.0, atSeconds = 3),
            live(offset = -55.0, atSeconds = 4),
        )

        assertEquals(
            listOf(
                null,
                VoiceAlert.OffLine(25, LineSide.RIGHT),
                null,
                VoiceAlert.OffLine(55, LineSide.LEFT),
            ),
            alerts,
        )
    }

    @Test
    fun `jitter at a threshold does not repeat the alert`() {
        val alerts = run(
            onCourse,
            live(offset = 26.0, atSeconds = 1),
            live(offset = 24.0, atSeconds = 2),
            live(offset = 26.0, atSeconds = 3),
            live(offset = 21.0, atSeconds = 4),
        )

        assertEquals(listOf(VoiceAlert.OffLine(25, LineSide.RIGHT), null, null, null), alerts)
    }

    @Test
    fun `clearly back inside is announced`() {
        val alerts = run(onCourse, live(offset = 30.0, atSeconds = 1), live(offset = 15.0, atSeconds = 2))

        assertEquals(VoiceAlert.BackOnLine, alerts.last())
    }

    @Test
    fun `staying outside repeats after the interval`() {
        val alerts = run(
            onCourse,
            live(offset = 40.0, atSeconds = 0),
            live(offset = 41.0, atSeconds = 20),
            live(offset = 43.0, atSeconds = 30),
        )

        assertEquals(
            listOf(VoiceAlert.OffLine(40, LineSide.RIGHT), null, VoiceAlert.OffLine(45, LineSide.RIGHT)),
            alerts,
        )
    }

    @Test
    fun `resuming off the line announces the deviation right away`() {
        val resumed = VoiceAlertState()

        val alerts = run(resumed, LiveTracking(1, TrackingPhase.ON_COURSE), live(offset = 60.0, atSeconds = 1))

        assertEquals(listOf(null, VoiceAlert.OffLine(60, LineSide.RIGHT)), alerts)
    }

    @Test
    fun `weak gps is announced once and recovery only with a good signal`() {
        val good = live(offset = 3.0, atSeconds = 1)
        val unscored = good.copy(gps = GpsSignal.of(45f))
        val lost = good.copy(gps = GpsSignal.Lost)
        val borderline = good.copy(gps = GpsSignal.of(25f))
        val fair = good.copy(gps = GpsSignal.of(15f))

        val alerts = run(onCourse, good.copy(gps = GpsSignal.of(5f)), unscored, lost, borderline, fair)

        assertEquals(listOf(null, VoiceAlert.GpsWeak, null, null, VoiceAlert.GpsRecovered), alerts)
    }

    @Test
    fun `disabled alerts stay silent`() {
        val silent = VoiceAlertPolicy(VoiceAlertConfig(enabled = false))

        val (_, alert) = silent.next(onCourse, live(offset = 80.0, atSeconds = 1))

        assertNull(alert)
    }
}
