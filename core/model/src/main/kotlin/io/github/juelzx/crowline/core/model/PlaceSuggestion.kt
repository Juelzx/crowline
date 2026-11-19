package io.github.juelzx.crowline.core.model

/**
 * A place found by name, e.g. a town, street or landmark.
 *
 * @property bounds two opposite corners of the place's area, or empty for point-like places.
 */
data class PlaceSuggestion(
    val name: String,
    val point: GeoPoint,
    val postcode: String? = null,
    /** Town or city the place lies in. */
    val locality: String? = null,
    /** State or province. */
    val region: String? = null,
    val country: String? = null,
    val bounds: List<GeoPoint> = emptyList(),
)
