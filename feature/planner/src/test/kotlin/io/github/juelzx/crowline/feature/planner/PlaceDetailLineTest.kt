package io.github.juelzx.crowline.feature.planner

import io.github.juelzx.crowline.core.model.GeoPoint
import io.github.juelzx.crowline.core.model.PlaceSuggestion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaceDetailLineTest {

    private val point = GeoPoint(51.5, 7.0)

    @Test
    fun `place in a town shows postcode, town, state and country`() {
        val station = PlaceSuggestion(
            name = "Gelsenkirchen Hauptbahnhof",
            point = point,
            postcode = "45879",
            locality = "Gelsenkirchen",
            region = "Nordrhein-Westfalen",
            country = "Deutschland",
        )

        assertEquals("45879 Gelsenkirchen, Nordrhein-Westfalen, Deutschland", station.detailLine())
    }

    @Test
    fun `parts repeating the name are left out`() {
        val bremen = PlaceSuggestion(
            name = "Bremen",
            point = point,
            postcode = "28195",
            locality = "Bremen",
            region = "Bremen",
            country = "Deutschland",
        )

        assertEquals("28195, Deutschland", bremen.detailLine())
    }

    @Test
    fun `no details at all gives no line`() {
        assertNull(PlaceSuggestion(name = "Somewhere", point = point).detailLine())
    }
}
