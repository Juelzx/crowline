package io.github.juelzx.crowline.core.tracking

import io.github.juelzx.crowline.core.domain.tracking.TrackingStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** Process-wide bridge: the service writes, the UI reads via [TrackingController.status]. */
@Singleton
internal class TrackingStatusHolder @Inject constructor() {
    private val mutableStatus = MutableStateFlow<TrackingStatus>(TrackingStatus.Idle)
    val status: StateFlow<TrackingStatus> = mutableStatus.asStateFlow()

    fun update(status: TrackingStatus) {
        mutableStatus.value = status
    }
}
