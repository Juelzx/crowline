package io.github.juelzx.crowline.core.domain.location

import io.github.juelzx.crowline.core.model.GeoPoint

/** Looks up a human-readable place name near a coordinate. Implemented in :core:location. */
interface ReverseGeocoder {
    /** A short name such as a park, street or village, or `null` if there is none or lookup fails. */
    suspend fun placeName(point: GeoPoint): String?
}
