package io.github.juelzx.crowline.core.domain.location

import io.github.juelzx.crowline.core.model.LocationSample
import kotlinx.coroutines.flow.Flow

/**
 * Platform-independent source of GPS fixes. Implemented in :core:location.
 * Callers must ensure location permission is granted before using it.
 */
interface LocationTracker {
    /** Cold flow of location updates. Collecting it starts GPS, cancelling stops it. */
    fun locationUpdates(intervalMillis: Long): Flow<LocationSample>

    /** A single fresh fix, or `null` if none is available (no permission, location off). */
    suspend fun currentLocation(): LocationSample?
}
