package io.github.juelzx.crowline.feature.planner

import io.github.juelzx.crowline.core.model.GeoPoint
import io.github.juelzx.crowline.core.model.PlaceSuggestion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaceZoomTest {

    private fun place(vararg corners: GeoPoint) =
        PlaceSuggestion(name = "Somewhere", point = GeoPoint(51.5, 7.1), bounds = corners.toList())

    @Test
    fun `place without an area gets street level`() {
        assertEquals(16.0, zoomFor(place()), 0.0)
    }

    @Test
    fun `a town of about 15 km fits on screen`() {
        val zoom = zoomFor(place(GeoPoint(51.60, 7.00), GeoPoint(51.47, 7.20)))

        assertTrue("zoom $zoom", zoom in 11.0..12.0)
    }

    @Test
    fun `huge areas never zoom out further than a region`() {
        // The city of Bremen's area reaches up to Bremerhaven.
        assertEquals(10.0, zoomFor(place(GeoPoint(53.61, 8.48), GeoPoint(53.01, 8.99))), 0.0)
    }
}
