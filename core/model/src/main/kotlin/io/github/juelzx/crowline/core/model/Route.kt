package io.github.juelzx.crowline.core.model

/**
 * A straight line from [start] to [end]. Routes are the shareable unit
 * (export/import later); a [Mission] is one attempt on a route.
 */
data class Route(
    val id: Long = 0,
    val name: String,
    val start: GeoPoint,
    val end: GeoPoint,
    val createdAtMillis: Long,
)
