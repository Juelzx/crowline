package io.github.juelzx.crowline.core.model

/** A WGS84 coordinate in decimal degrees. */
data class GeoPoint(
    val latitude: Double,
    val longitude: Double,
) {
    init {
        require(latitude in -MAX_LATITUDE..MAX_LATITUDE) { "latitude out of range: $latitude" }
        require(longitude in -MAX_LONGITUDE..MAX_LONGITUDE) { "longitude out of range: $longitude" }
    }

    companion object {
        const val MAX_LATITUDE = 90.0
        const val MAX_LONGITUDE = 180.0
    }
}

/** One GPS fix as delivered by the location provider. */
data class LocationSample(
    val point: GeoPoint,
    val accuracyMeters: Float,
    val timestampMillis: Long,
)
