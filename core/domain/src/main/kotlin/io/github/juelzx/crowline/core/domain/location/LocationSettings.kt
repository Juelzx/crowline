package io.github.juelzx.crowline.core.domain.location

import kotlinx.coroutines.flow.Flow

/** System-wide location switch. Implemented in :core:location. */
interface LocationSettings {
    /** Whether location services are on; emits again whenever the user toggles them. */
    val isLocationEnabled: Flow<Boolean>
}
