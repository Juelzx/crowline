package io.github.juelzx.crowline.core.domain.tracking

import io.github.juelzx.crowline.core.domain.geo.GeoMath
import io.github.juelzx.crowline.core.domain.geo.StraightLine
import io.github.juelzx.crowline.core.model.GeoPoint
import io.github.juelzx.crowline.core.model.LocationSample
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI

class MissionProgressTrackerTest {

    /** ~1.1 km eastbound line on the equator. */
    private val line = StraightLine(GeoPoint(0.0, 0.0), GeoPoint(0.0, 0.01))
    private val tracker = MissionProgressTracker(line)
    private val approaching = TrackingState(TrackingPhase.APPROACHING_START)
    private val onCourse = TrackingState(TrackingPhase.ON_COURSE)

    private fun metersToDegrees(meters: Double) = meters / (GeoMath.EARTH_RADIUS_METERS * PI / 180)

    private fun sample(eastMeters: Double, northMeters: Double = 0.0, accuracy: Float = 5f, time: Long = 0) =
        LocationSample(GeoPoint(metersToDegrees(northMeters), metersToDegrees(eastMeters)), accuracy, time)

    @Test
    fun `inaccurate fixes are ignored entirely`() {
        val step = tracker.process(approaching, sample(0.0, accuracy = 50f))

        assertNull(step.fix)
        assertFalse(step.record)
        assertNull(step.event)
        assertEquals(approaching, step.state)
    }

    @Test
    fun `entering the start radius starts the mission`() {
        val far = tracker.process(approaching, sample(-100.0))
        assertNull(far.event)
        assertEquals(TrackingPhase.APPROACHING_START, far.state.phase)

        val near = tracker.process(far.state, sample(-20.0))
        assertEquals(TrackingEvent.START_REACHED, near.event)
        assertEquals(TrackingPhase.ON_COURSE, near.state.phase)
    }

    @Test
    fun `finish is only reached after the start`() {
        val atEndWithoutStart = tracker.process(approaching, sample(line.lengthMeters))
        assertNull(atEndWithoutStart.event)

        val atEnd = tracker.process(onCourse, sample(line.lengthMeters - 10))
        assertEquals(TrackingEvent.FINISH_REACHED, atEnd.event)
        assertEquals(TrackingPhase.FINISHED, atEnd.state.phase)
    }

    @Test
    fun `fixes after finishing are ignored`() {
        val step = tracker.process(TrackingState(TrackingPhase.FINISHED), sample(500.0))

        assertNull(step.fix)
        assertFalse(step.record)
    }

    @Test
    fun `jitter below the minimum distance is not recorded but still reported`() {
        val first = tracker.process(onCourse, sample(500.0))
        assertTrue(first.record)

        val jitter = tracker.process(first.state, sample(501.0))
        assertFalse(jitter.record)
        assertEquals(first.state.lastRecorded, jitter.state.lastRecorded)
        assertEquals(501.0, jitter.fix!!.position.alongTrackFraction * line.lengthMeters, 0.5)

        val moved = tracker.process(jitter.state, sample(510.0))
        assertTrue(moved.record)
    }

    @Test
    fun `offset is reported with side`() {
        val step = tracker.process(onCourse, sample(500.0, northMeters = 12.0))

        assertEquals(-12.0, step.fix!!.position.offsetMeters, 0.01)
    }
}
