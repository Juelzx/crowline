package io.github.juelzx.crowline.core.domain.location

import io.github.juelzx.crowline.core.model.LocationSample
import kotlinx.coroutines.flow.Flow

/** Platform-independent source of GPS fixes. Implemented in :core:location. */
interface LocationTracker {
    /**
     * Cold flow of location updates. Collecting it starts GPS, cancelling stops it.
     * Callers must ensure location permission is granted before collecting.
     */
    fun locationUpdates(intervalMillis: Long): Flow<LocationSample>
}
