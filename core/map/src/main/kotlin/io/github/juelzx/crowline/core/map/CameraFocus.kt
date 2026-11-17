package io.github.juelzx.crowline.core.map

import io.github.juelzx.crowline.core.model.GeoPoint

/**
 * A request to move the map camera.
 *
 * The map animates whenever a new instance arrives, so bump [requestId] to repeat a move to the
 * same place (e.g. pressing "my location" twice).
 */
sealed interface CameraFocus {
    val requestId: Long

    /** Centers on [target] at [zoom]. */
    data class Point(
        val target: GeoPoint,
        val zoom: Double,
        override val requestId: Long,
    ) : CameraFocus

    /** Fits all [points] (e.g. A and B) into view with some margin. */
    data class Bounds(
        val points: List<GeoPoint>,
        override val requestId: Long,
    ) : CameraFocus {
        init {
            require(points.size >= 2) { "bounds need at least two points" }
        }
    }
}
