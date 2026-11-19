package io.github.juelzx.crowline.core.domain.location

import io.github.juelzx.crowline.core.model.GeoPoint
import io.github.juelzx.crowline.core.model.PlaceSuggestion

/** Finds places by (partial) name while the user types. Implemented in :core:location. */
interface PlaceSearch {
    /**
     * Places matching [query], best first; places close to [near] rank a little higher.
     * Fails when the lookup is impossible (e.g. offline), so that differs from "nothing found".
     */
    suspend fun search(query: String, near: GeoPoint?): Result<List<PlaceSuggestion>>
}
