package io.github.juelzx.crowline.core.location

import io.github.juelzx.crowline.core.model.GeoPoint
import io.github.juelzx.crowline.core.model.PlaceSuggestion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotonResponseTest {

    @Test
    fun `town with extent becomes a suggestion with bounds`() {
        val json = """
            {"type":"FeatureCollection","features":[{"type":"Feature","properties":{
              "osm_key":"place","type":"city","name":"Breckerfeld","county":"Ennepe-Ruhr-Kreis",
              "state":"Nordrhein-Westfalen","country":"Deutschland","postcode":"58339","countrycode":"DE",
              "extra":{"admin_level":"8"},"extent":[7.3640909,51.3188668,7.5209726,51.2130913]},
              "geometry":{"type":"Point","coordinates":[7.4667789,51.2603083]}}]}
        """.trimIndent()

        assertEquals(
            listOf(
                PlaceSuggestion(
                    name = "Breckerfeld",
                    point = GeoPoint(51.2603083, 7.4667789),
                    postcode = "58339",
                    locality = "Ennepe-Ruhr-Kreis",
                    region = "Nordrhein-Westfalen",
                    country = "Deutschland",
                    bounds = listOf(GeoPoint(51.3188668, 7.3640909), GeoPoint(51.2130913, 7.5209726)),
                ),
            ),
            parsePhotonResponse(json),
        )
    }

    @Test
    fun `address without a name is named by street and house number`() {
        val json = """
            {"features":[{"properties":{"type":"house","street":"Alter Fährweg","housenumber":"7",
              "city":"Witten","postcode":"58456"},"geometry":{"coordinates":[7.29,51.42]}}]}
        """.trimIndent()

        val place = parsePhotonResponse(json).single()

        assertEquals("Alter Fährweg 7", place.name)
        assertEquals("Witten", place.locality)
        assertTrue(place.bounds.isEmpty())
    }

    @Test
    fun `places that would look identical are listed once`() {
        val feature = """
            {"properties":{"name":"Brem","state":"Saarland","country":"Deutschland"},
             "geometry":{"coordinates":[6.6,49.3]}}
        """.trimIndent()
        val json = """{"features":[$feature,$feature]}"""

        assertEquals(1, parsePhotonResponse(json).size)
    }

    @Test
    fun `features without coordinates or name are skipped`() {
        val json = """
            {"features":[{"properties":{"name":"Nowhere"},"geometry":{}},
                         {"properties":{},"geometry":{"coordinates":[7.0,51.0]}}]}
        """.trimIndent()

        assertTrue(parsePhotonResponse(json).isEmpty())
    }

    @Test
    fun `query is encoded and the location bias stays weak`() {
        val url = photonUrl(" Gelsenkirchen Hbf ", near = GeoPoint(51.5, 7.1), language = "de", citiesOnly = false)

        assertTrue(url.startsWith("https://photon.komoot.io/api/?q=Gelsenkirchen+Hbf&"))
        assertTrue("lat=51.5&lon=7.1" in url)
        assertTrue("location_bias_scale=0.2" in url)
        assertFalse("lat=" in photonUrl("bre", near = null, language = "de", citiesOnly = false))
    }

    @Test
    fun `city query asks for cities only`() {
        val url = photonUrl("bre", near = null, language = "de", citiesOnly = true)

        assertTrue("osm_tag=place:city" in url)
    }

    @Test
    fun `matching cities go on top, unrelated fuzzy cities are dropped`() {
        fun place(name: String) = PlaceSuggestion(name = name, point = GeoPoint(53.0, 8.8))
        val bremen = place("Bremen")

        val merged = mergeSuggestions(
            query = "bre",
            cities = listOf(bremen, place("Breslau"), place("Gelsenkirchen")),
            general = listOf(place("Bre"), bremen, place("BRE")),
            max = 6,
        )

        assertEquals(listOf("Bremen", "Breslau", "Bre", "BRE"), merged.map { it.name })
    }
}
