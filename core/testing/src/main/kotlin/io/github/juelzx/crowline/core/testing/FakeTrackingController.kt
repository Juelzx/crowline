package io.github.juelzx.crowline.core.testing

import io.github.juelzx.crowline.core.domain.tracking.LiveTracking
import io.github.juelzx.crowline.core.domain.tracking.TrackingController
import io.github.juelzx.crowline.core.domain.tracking.TrackingPhase
import io.github.juelzx.crowline.core.domain.tracking.TrackingStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Records commands and pretends to track instantly. */
class FakeTrackingController : TrackingController {
    private val state = MutableStateFlow<TrackingStatus>(TrackingStatus.Idle)

    override val status: StateFlow<TrackingStatus> = state

    override fun start(missionId: Long) {
        state.value = TrackingStatus.Running(LiveTracking(missionId, TrackingPhase.APPROACHING_START))
    }

    override fun pause() {
        state.value = TrackingStatus.Idle
    }

    override fun abort() {
        state.value = TrackingStatus.Idle
    }
}
