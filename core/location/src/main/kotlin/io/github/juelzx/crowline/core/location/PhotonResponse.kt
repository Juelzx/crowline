package io.github.juelzx.crowline.core.location

import io.github.juelzx.crowline.core.model.GeoPoint
import io.github.juelzx.crowline.core.model.PlaceSuggestion
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

/**
 * Turns a Photon GeoJSON answer into suggestions. Entries that would look identical in the list
 * (OSM often has a town as boundary and as place node) are shown once.
 *
 * @throws IllegalArgumentException if [json] is not a Photon feature collection.
 */
internal fun parsePhotonResponse(json: String): List<PlaceSuggestion> {
    val features = Json.parseToJsonElement(json).jsonObject["features"]?.jsonArray.orEmpty()
    return features
        .mapNotNull { feature -> feature.jsonObject.toSuggestion() }
        .distinctBy { listOf(it.name, it.postcode, it.locality, it.region, it.country) }
}

private fun JsonObject.toSuggestion(): PlaceSuggestion? {
    val properties = this["properties"]?.jsonObject
    val point = (this["geometry"]?.jsonObject?.get("coordinates") as? JsonArray)
        ?.toPoint(lonIndex = 0, latIndex = 1)
    val name = properties?.placeName()
    if (properties == null || point == null || name == null) return null

    fun text(key: String) = properties.text(key)

    // Photon's extent is [minLon, maxLat, maxLon, minLat].
    val extent = properties["extent"] as? JsonArray
    val bounds = listOfNotNull(
        extent?.toPoint(lonIndex = 0, latIndex = 1),
        extent?.toPoint(lonIndex = 2, latIndex = 3),
    ).takeIf { it.size == 2 && it[0] != it[1] }.orEmpty()

    return PlaceSuggestion(
        name = name,
        point = point,
        postcode = text("postcode"),
        locality = text("city") ?: text("county"),
        region = text("state"),
        country = text("country"),
        bounds = bounds,
    )
}

/** Addresses often have no name of their own; they are named by street and house number. */
private fun JsonObject.placeName(): String? {
    val street = text("street")?.let { street -> listOfNotNull(street, text("housenumber")).joinToString(" ") }
    return text("name") ?: street ?: text("city")
}

private fun JsonObject.text(key: String): String? =
    (this[key] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }

private fun JsonArray.toPoint(lonIndex: Int, latIndex: Int): GeoPoint? {
    val lon = (getOrNull(lonIndex) as? JsonPrimitive)?.doubleOrNull
    val lat = (getOrNull(latIndex) as? JsonPrimitive)?.doubleOrNull
    val valid = lat != null && lon != null &&
        lat in -GeoPoint.MAX_LATITUDE..GeoPoint.MAX_LATITUDE &&
        lon in -GeoPoint.MAX_LONGITUDE..GeoPoint.MAX_LONGITUDE
    return if (valid) GeoPoint(lat, lon) else null
}
