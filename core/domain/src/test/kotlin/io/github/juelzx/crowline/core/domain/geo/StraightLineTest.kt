package io.github.juelzx.crowline.core.domain.geo

import io.github.juelzx.crowline.core.model.GeoPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.exp

class StraightLineTest {

    private val metersPerDegree = GeoMath.EARTH_RADIUS_METERS * PI / 180

    @Test
    fun `point north of an eastbound line is on the left`() {
        val line = StraightLine(GeoPoint(0.0, 0.0), GeoPoint(0.0, 1.0))

        val position = line.locate(GeoPoint(0.001, 0.5))

        assertEquals(-0.001 * metersPerDegree, position.offsetMeters, 0.01)
        assertEquals(0.5, position.alongTrackFraction, 1e-9)
    }

    @Test
    fun `point south of an eastbound line is on the right`() {
        val line = StraightLine(GeoPoint(0.0, 0.0), GeoPoint(0.0, 1.0))

        val position = line.locate(GeoPoint(-0.001, 0.25))

        assertEquals(0.001 * metersPerDegree, position.offsetMeters, 0.01)
        assertEquals(0.25, position.alongTrackFraction, 1e-9)
    }

    @Test
    fun `point east of a northbound line is on the right and scaled by latitude`() {
        val line = StraightLine(GeoPoint(49.0, 7.0), GeoPoint(50.0, 7.0))
        val point = GeoPoint(49.5, 7.001)

        val expected = GeoMath.haversineMeters(GeoPoint(49.5, 7.0), point)
        assertEquals(expected, line.locate(point).offsetMeters, 0.05)
    }

    @Test
    fun `start and end have zero offset and fractions 0 and 1`() {
        val line = StraightLine(GeoPoint(49.249, 7.36), GeoPoint(49.32, 7.51))

        val atStart = line.locate(line.start)
        val atEnd = line.locate(line.end)

        assertEquals(0.0, atStart.offsetMeters, 1e-6)
        assertEquals(0.0, atStart.alongTrackFraction, 1e-9)
        assertEquals(0.0, atEnd.offsetMeters, 1e-6)
        assertEquals(1.0, atEnd.alongTrackFraction, 1e-9)
    }

    @Test
    fun `fraction is outside 0 to 1 before start and beyond end`() {
        val line = StraightLine(GeoPoint(0.0, 0.0), GeoPoint(0.0, 1.0))

        assertTrue(line.locate(GeoPoint(0.0, -0.1)).alongTrackFraction < 0)
        assertTrue(line.locate(GeoPoint(0.0, 1.1)).alongTrackFraction > 1)
    }

    @Test
    fun `offset on a diagonal line matches brute force nearest distance`() {
        // ~25 km diagonal line in the Palatinate, deviations of a few dozen meters.
        val line = StraightLine(GeoPoint(49.249, 7.36), GeoPoint(49.40, 7.62))
        val probes = listOf(
            GeoPoint(49.30, 7.45),
            GeoPoint(49.33, 7.49),
            GeoPoint(49.36, 7.56),
        )

        probes.forEach { probe ->
            val expected = bruteForceDistance(line, probe)
            val actual = abs(line.locate(probe).offsetMeters)
            assertEquals("probe $probe", expected, actual, 0.5)
        }
    }

    @Test
    fun `line across the antimeridian is short`() {
        val line = StraightLine(GeoPoint(0.0, 179.9), GeoPoint(0.0, -179.9))

        assertEquals(0.2 * metersPerDegree, line.lengthMeters, 0.01)
        assertEquals(90.0, line.bearingDegrees, 1e-9)
        assertEquals(0.5, line.locate(GeoPoint(0.0, 180.0)).alongTrackFraction, 1e-9)
    }

    @Test
    fun `identical start and end are rejected`() {
        assertThrows(IllegalArgumentException::class.java) {
            StraightLine(GeoPoint(1.0, 1.0), GeoPoint(1.0, 1.0))
        }
    }

    /** Samples the rhumb line densely (straight in Mercator) and returns the closest great-circle distance. */
    private fun bruteForceDistance(line: StraightLine, point: GeoPoint, samples: Int = 50_000): Double {
        val y0 = GeoMath.mercatorY(line.start.latitude)
        val y1 = GeoMath.mercatorY(line.end.latitude)
        return (0..samples).minOf { i ->
            val f = i.toDouble() / samples
            val latitude = Math.toDegrees(2 * atan(exp(y0 + f * (y1 - y0))) - PI / 2)
            val longitude = line.start.longitude + f * (line.end.longitude - line.start.longitude)
            GeoMath.haversineMeters(GeoPoint(latitude, longitude), point)
        }
    }
}
