package io.github.juelzx.crowline.feature.mission

import io.github.juelzx.crowline.core.model.GeoPoint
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
}
