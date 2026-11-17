package io.github.juelzx.crowline.core.map

import io.github.juelzx.crowline.core.model.GeoPoint

/**
 * A request to move the map camera to [target].
 *
 * The map animates whenever a new instance arrives, so bump [requestId] to re-center on the same
 * point (e.g. pressing "my location" twice).
 */
data class CameraFocus(
    val target: GeoPoint,
    val zoom: Double,
    val requestId: Long,
)
