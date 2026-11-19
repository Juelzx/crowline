package io.github.juelzx.crowline.core.model

/**
 * A straight line from [start] to [end]. Routes are the shareable unit
 * (export/import later); a [Mission] is one attempt on a route.
 *
 * @property name the user's own name; may be blank, the UI then falls back to [placeLabel].
 * @property placeLabel place names around the endpoints ("Stadtpark → Alte Brücke"), resolved
 *   once when the route is created; `null` in open terrain without names.
 * @property saved the user kept the route to walk (or later share) it; routes created only by
 *   starting a mission right away stay out of the saved list.
 */
data class Route(
    val id: Long = 0,
    val name: String,
    val start: GeoPoint,
    val end: GeoPoint,
    val createdAtMillis: Long,
    val placeLabel: String? = null,
    val saved: Boolean = false,
)
