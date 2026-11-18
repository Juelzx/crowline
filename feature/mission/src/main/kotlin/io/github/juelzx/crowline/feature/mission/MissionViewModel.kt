package io.github.juelzx.crowline.feature.mission

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.juelzx.crowline.core.domain.location.HeadingSensor
import io.github.juelzx.crowline.core.domain.location.LocationSettings
import io.github.juelzx.crowline.core.domain.location.SimulationState
import io.github.juelzx.crowline.core.domain.location.WalkSimulator
import io.github.juelzx.crowline.core.domain.repository.SettingsRepository
import io.github.juelzx.crowline.core.domain.tracking.LiveTracking
import io.github.juelzx.crowline.core.domain.tracking.TrackingController
import io.github.juelzx.crowline.core.domain.tracking.TrackingStatus
import io.github.juelzx.crowline.core.domain.usecase.AbortMissionUseCase
import io.github.juelzx.crowline.core.domain.usecase.ObserveMissionProgressUseCase
import io.github.juelzx.crowline.core.model.GeoPoint
import io.github.juelzx.crowline.core.model.Mission
import io.github.juelzx.crowline.core.model.MissionScore
import io.github.juelzx.crowline.core.model.MissionStatus
import io.github.juelzx.crowline.core.model.Route
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MissionUiState(
    val isLoading: Boolean = true,
    val mission: Mission? = null,
    val route: Route? = null,
    /** Walked track, one list per tracking session. */
    val track: List<List<GeoPoint>> = emptyList(),
    /** Score of the part walked since reaching A. */
    val score: MissionScore = MissionScore.EMPTY,
    /** Live data while this mission is being tracked, otherwise `null`. */
    val live: LiveTracking? = null,
    /** Debug builds can replay a fake walk along the line. */
    val canSimulate: Boolean = false,
    val simulation: SimulationState = SimulationState.Idle,
    /** System location switch; tracking cannot work while it is off. */
    val locationEnabled: Boolean = true,
    /** The "voice alerts" setting; the map's mute button and the settings screen share it. */
    val voiceEnabled: Boolean = true,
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

    /** Mutes or unmutes the voice alerts, also mid-walk. */
    data object ToggleVoice : MissionAction

    /** Debug only: replay a walk from before A to B as the device location. */
    data object SimulateWalk : MissionAction

    data object StopSimulation : MissionAction
}

@HiltViewModel(assistedFactory = MissionViewModel.Factory::class)
class MissionViewModel @AssistedInject constructor(
    @Assisted private val missionId: Long,
    observeMissionProgress: ObserveMissionProgressUseCase,
    private val trackingController: TrackingController,
    private val walkSimulator: WalkSimulator,
    headingSensor: HeadingSensor,
    locationSettings: LocationSettings,
    private val abortMission: AbortMissionUseCase,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    /** Phone heading for the compass; the sensor only runs while the screen collects it. */
    val magneticHeading: StateFlow<Double?> = headingSensor.magneticHeadings()
        .map<Double, Double?> { it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialValue = null)

    val uiState: StateFlow<MissionUiState> = combine(
        observeMissionProgress(missionId),
        trackingController.status,
        walkSimulator.state,
        locationSettings.isLocationEnabled,
        settingsRepository.voiceAlerts.map { it.enabled },
    ) { progress, status, simulation, locationEnabled, voiceEnabled ->
        val live = (status as? TrackingStatus.Running)?.live?.takeIf { it.missionId == missionId }
        MissionUiState(
            isLoading = false,
            mission = progress?.mission,
            route = progress?.route,
            track = progress?.track.orEmpty(),
            score = progress?.score ?: MissionScore.EMPTY,
            live = live,
            canSimulate = walkSimulator.isAvailable,
            simulation = simulation,
            locationEnabled = locationEnabled,
            voiceEnabled = voiceEnabled,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = MissionUiState(),
    )

    fun onAction(action: MissionAction) {
        when (action) {
            MissionAction.Start -> trackingController.start(missionId)
            MissionAction.Pause -> {
                walkSimulator.stop()
                trackingController.pause()
            }
            MissionAction.Abort -> {
                walkSimulator.stop()
                viewModelScope.launch { abortMission(missionId) }
            }
            // Read the stored value, not uiState: that one is stale while nothing collects it.
            MissionAction.ToggleVoice -> viewModelScope.launch {
                val enabled = settingsRepository.voiceAlerts.first().enabled
                settingsRepository.setVoiceAlertsEnabled(!enabled)
            }
            MissionAction.SimulateWalk -> uiState.value.route?.let { walkSimulator.start(it.start, it.end) }
            MissionAction.StopSimulation -> walkSimulator.stop()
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
