package io.github.juelzx.crowline.feature.mission

import io.github.juelzx.crowline.core.domain.geo.StraightLine
import io.github.juelzx.crowline.core.domain.tracking.GpsSignal
import io.github.juelzx.crowline.core.domain.tracking.LiveFix
import io.github.juelzx.crowline.core.domain.tracking.LiveTracking
import io.github.juelzx.crowline.core.domain.tracking.TrackingPhase
import io.github.juelzx.crowline.core.model.GeoPoint
import io.github.juelzx.crowline.core.model.LocationSample
import io.github.juelzx.crowline.core.model.Route
import org.junit.Assert.assertEquals
import org.junit.Test

class CompassMathTest {

    private val here = GeoPoint(0.0, 0.0)
    private val east = GeoPoint(0.0, 0.01)
    private val north = GeoPoint(0.01, 0.0)

    @Test
    fun `without a heading the arrow follows the north-up map`() {
        assertEquals(90.0, arrowDegrees(here, east, magneticHeading = null, declination = 0.0), 1e-6)
        assertEquals(0.0, arrowDegrees(here, north, magneticHeading = null, declination = 0.0), 1e-6)
    }

    @Test
    fun `the arrow is relative to where the phone points`() {
        // Facing east, a target in the east is straight ahead; one in the north is to the left.
        assertEquals(0.0, arrowDegrees(here, east, magneticHeading = 90.0, declination = 0.0), 1e-6)
        assertEquals(270.0, arrowDegrees(here, north, magneticHeading = 90.0, declination = 0.0), 1e-6)
    }

    @Test
    fun `declination turns magnetic into true heading`() {
        // Magnetic 85° plus 5° east declination is true east.
        assertEquals(0.0, arrowDegrees(here, east, magneticHeading = 85.0, declination = 5.0), 1e-6)
    }

    @Test
    fun `the arrow always takes the short way round`() {
        assertEquals(20.0, shortestTurn(from = 350.0, to = 10.0), 1e-9)
        assertEquals(-20.0, shortestTurn(from = 10.0, to = 350.0), 1e-9)
        assertEquals(-20.0, shortestTurn(from = 730.0, to = 350.0), 1e-9)
    }

    private val route = Route(id = 1, name = "", start = here, end = east, createdAtMillis = 0)
    private val courseEast = 90.0

    private fun live(phase: TrackingPhase, at: GeoPoint?, gps: GpsSignal = GpsSignal.of(5f)) = LiveTracking(
        missionId = 1,
        phase = phase,
        fix = at?.let { point ->
            LiveFix(
                sample = LocationSample(point, accuracyMeters = 5f, timestampMillis = 0),
                position = StraightLine(here, east).locate(point),
                distanceToStartMeters = 0.0,
                distanceToEndMeters = 0.0,
            )
        },
        gps = gps,
    )

    @Test
    fun `with a current fix the arrow points at A, then at B`() {
        val beforeStart = compassTargetFor(live(TrackingPhase.APPROACHING_START, north), route, courseEast)
        assertEquals(CompassTarget.Point(position = north, target = here, label = "A"), beforeStart)

        val onCourse = compassTargetFor(live(TrackingPhase.ON_COURSE, north), route, courseEast)
        assertEquals(CompassTarget.Point(position = north, target = east, label = "B"), onCourse)
    }

    @Test
    fun `without a fix yet the arrow shows the course of the line`() {
        val searching = live(TrackingPhase.APPROACHING_START, at = null, GpsSignal.Searching)
        val target = compassTargetFor(searching, route, courseEast)

        assertEquals(CompassTarget.Course(courseEast, anchor = here), target)
    }

    @Test
    fun `a lost signal switches to the course instead of the stale position`() {
        val target = compassTargetFor(live(TrackingPhase.ON_COURSE, north, GpsSignal.Lost), route, courseEast)

        assertEquals(CompassTarget.Course(courseEast, anchor = here), target)
    }

    @Test
    fun `no compass once the finish is reached`() {
        assertEquals(null, compassTargetFor(live(TrackingPhase.FINISHED, east), route, courseEast))
    }

    @Test
    fun `the course arrow turns with the phone`() {
        // Line heading east, phone facing north: the course is to the right.
        val course = CompassTarget.Course(courseEast, anchor = here)
        assertEquals(90.0, arrowDegrees(course.bearingDegrees(), magneticHeading = 0.0, declination = 0.0), 1e-6)
        assertEquals(0.0, arrowDegrees(course.bearingDegrees(), magneticHeading = 90.0, declination = 0.0), 1e-6)
    }
}
