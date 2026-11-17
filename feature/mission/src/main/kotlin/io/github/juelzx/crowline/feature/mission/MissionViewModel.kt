package io.github.juelzx.crowline.feature.mission

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.juelzx.crowline.core.domain.repository.MissionRepository
import io.github.juelzx.crowline.core.domain.tracking.LiveTracking
import io.github.juelzx.crowline.core.domain.tracking.TrackingController
import io.github.juelzx.crowline.core.domain.tracking.TrackingStatus
import io.github.juelzx.crowline.core.model.Mission
import io.github.juelzx.crowline.core.model.MissionStatus
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class MissionUiState(
    val isLoading: Boolean = true,
    val mission: Mission? = null,
    /** Live data while this mission is being tracked, otherwise `null`. */
    val live: LiveTracking? = null,
) {
    val isTracking: Boolean get() = live != null

    private val isOpen: Boolean
        get() = mission != null && mission.status != MissionStatus.FINISHED && mission.status != MissionStatus.ABORTED

    /** ACTIVE without a running session means tracking was interrupted (e.g. process death): resumable. */
    val canStart: Boolean get() = isOpen && !isTracking
    val canPause: Boolean get() = isTracking
    val canAbort: Boolean get() = isOpen
}

sealed interface MissionAction {
    /** Location permission is granted; start or resume tracking. */
    data object Start : MissionAction

    data object Pause : MissionAction

    data object Abort : MissionAction
}

@HiltViewModel(assistedFactory = MissionViewModel.Factory::class)
class MissionViewModel @AssistedInject constructor(
    @Assisted private val missionId: Long,
    missionRepository: MissionRepository,
    private val trackingController: TrackingController,
) : ViewModel() {

    val uiState: StateFlow<MissionUiState> = combine(
        missionRepository.observeMission(missionId),
        trackingController.status,
    ) { mission, status ->
        val live = (status as? TrackingStatus.Running)?.live?.takeIf { it.missionId == missionId }
        MissionUiState(isLoading = false, mission = mission, live = live)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = MissionUiState(),
    )

    fun onAction(action: MissionAction) {
        when (action) {
            MissionAction.Start -> trackingController.start(missionId)
            MissionAction.Pause -> trackingController.pause()
            MissionAction.Abort -> trackingController.abort()
        }
    }

    @AssistedFactory
    interface Factory {
        fun create(missionId: Long): MissionViewModel
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
