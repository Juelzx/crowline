package io.github.juelzx.crowline.core.domain.geo

import io.github.juelzx.crowline.core.model.GeoPoint
import org.junit.Assert.assertEquals
import org.junit.Test

class GeoMathTest {

    private val metersPerDegree = GeoMath.EARTH_RADIUS_METERS * Math.PI / 180

    @Test
    fun `haversine of one degree along a meridian`() {
        val d = GeoMath.haversineMeters(GeoPoint(49.0, 7.0), GeoPoint(50.0, 7.0))
        assertEquals(metersPerDegree, d, 0.01)
    }

    @Test
    fun `haversine across the antimeridian takes the short way`() {
        val d = GeoMath.haversineMeters(GeoPoint(0.0, 179.9), GeoPoint(0.0, -179.9))
        assertEquals(0.2 * metersPerDegree, d, 0.01)
    }

    @Test
    fun `rhumb distance along the equator equals one degree arc`() {
        val d = GeoMath.rhumbDistanceMeters(GeoPoint(0.0, 0.0), GeoPoint(0.0, 1.0))
        assertEquals(metersPerDegree, d, 0.01)
    }

    @Test
    fun `rhumb distance along a parallel is shortened by cos latitude`() {
        val d = GeoMath.rhumbDistanceMeters(GeoPoint(60.0, 0.0), GeoPoint(60.0, 1.0))
        assertEquals(metersPerDegree * 0.5, d, 0.01)
    }

    @Test
    fun `rhumb distance along a meridian equals haversine`() {
        val a = GeoPoint(10.0, 20.0)
        val b = GeoPoint(30.0, 20.0)
        assertEquals(GeoMath.haversineMeters(a, b), GeoMath.rhumbDistanceMeters(a, b), 0.01)
    }

    @Test
    fun `rhumb bearings for cardinal directions`() {
        val origin = GeoPoint(49.0, 7.0)
        assertEquals(0.0, GeoMath.rhumbBearingDegrees(origin, GeoPoint(50.0, 7.0)), 1e-9)
        assertEquals(90.0, GeoMath.rhumbBearingDegrees(origin, GeoPoint(49.0, 8.0)), 1e-9)
        assertEquals(180.0, GeoMath.rhumbBearingDegrees(origin, GeoPoint(48.0, 7.0)), 1e-9)
        assertEquals(270.0, GeoMath.rhumbBearingDegrees(origin, GeoPoint(49.0, 6.0)), 1e-9)
    }
}
