package io.github.juelzx.crowline.feature.planner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.juelzx.crowline.core.domain.geo.StraightLine
import io.github.juelzx.crowline.core.domain.location.LocationSettings
import io.github.juelzx.crowline.core.domain.location.LocationTracker
import io.github.juelzx.crowline.core.domain.tracking.TrackingController
import io.github.juelzx.crowline.core.domain.tracking.TrackingStatus
import io.github.juelzx.crowline.core.domain.usecase.CreateLineMissionUseCase
import io.github.juelzx.crowline.core.domain.usecase.ResolvePlaceLabelUseCase
import io.github.juelzx.crowline.core.map.CameraFocus
import io.github.juelzx.crowline.core.model.GeoPoint
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** What the planner asks of the user next. */
enum class PlannerStep { PLACE_START, PLACE_END, REVIEW }

data class LineSummary(
    val lengthMeters: Double,
    val bearingDegrees: Double,
)

sealed interface PlaceLabelState {
    data object Loading : PlaceLabelState

    /** [label] is `null` in open terrain without place names. */
    data class Resolved(val label: String?) : PlaceLabelState
}

data class PlannerUiState(
    val start: GeoPoint? = null,
    val end: GeoPoint? = null,
    val line: LineSummary? = null,
    val name: String = "",
    val place: PlaceLabelState? = null,
    val userLocation: GeoPoint? = null,
    val cameraFocus: CameraFocus? = null,
    val isCreatingMission: Boolean = false,
    /** Set once the mission exists; the UI navigates and reports back with [PlannerAction.MissionOpened]. */
    val createdMissionId: Long? = null,
) {
    val step: PlannerStep
        get() = when {
            start == null -> PlannerStep.PLACE_START
            end == null -> PlannerStep.PLACE_END
            else -> PlannerStep.REVIEW
        }
}

sealed interface PlannerAction {
    /** First tap sets A, second sets B, a further tap starts a new line at the tapped point. */
    data class MapTapped(val point: GeoPoint) : PlannerAction

    data class NameChanged(val name: String) : PlannerAction

    data object ResetLine : PlannerAction

    data object StartMission : PlannerAction

    /** Location permission is available: show and center on the user's position. */
    data object LocateMe : PlannerAction

    data object MissionOpened : PlannerAction
}

@HiltViewModel
class PlannerViewModel @Inject constructor(
    private val locationTracker: LocationTracker,
    locationSettings: LocationSettings,
    private val resolvePlaceLabel: ResolvePlaceLabelUseCase,
    private val createLineMission: CreateLineMissionUseCase,
    trackingController: TrackingController,
) : ViewModel() {

    private var cameraRequests = 0L
    private var placeJob: Job? = null

    private val _uiState = MutableStateFlow(
        PlannerUiState(cameraFocus = CameraFocus.Point(OverviewCenter, OverviewZoom, cameraRequests)),
    )
    val uiState: StateFlow<PlannerUiState> = _uiState.asStateFlow()

    /** System location switch; when off, the planner offers a shortcut to turn it on. */
    val locationEnabled: StateFlow<Boolean> = locationSettings.isLocationEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialValue = true)

    /** Mission the tracking service is walking right now; the planner offers a way back to it. */
    val runningMissionId: StateFlow<Long?> = trackingController.status
        .map { status -> (status as? TrackingStatus.Running)?.live?.missionId }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialValue = null)

    fun onAction(action: PlannerAction) {
        when (action) {
            is PlannerAction.MapTapped -> onMapTapped(action.point)
            is PlannerAction.NameChanged -> _uiState.update { it.copy(name = action.name) }
            PlannerAction.ResetLine -> resetLine(newStart = null)
            PlannerAction.StartMission -> startMission()
            PlannerAction.LocateMe -> locateMe()
            PlannerAction.MissionOpened -> onMissionOpened()
        }
    }

    /** The line now lives in its mission; back on the planner the user starts with a clean map. */
    private fun onMissionOpened() {
        resetLine(newStart = null)
        _uiState.update { it.copy(name = "", createdMissionId = null) }
    }

    private fun onMapTapped(point: GeoPoint) {
        val state = _uiState.value
        if (state.isCreatingMission) return
        val start = state.start
        when {
            start == null || state.end != null -> resetLine(newStart = point)
            point != start -> setEnd(start, point)
        }
    }

    private fun resetLine(newStart: GeoPoint?) {
        placeJob?.cancel()
        _uiState.update { it.copy(start = newStart, end = null, line = null, place = null) }
    }

    private fun setEnd(start: GeoPoint, end: GeoPoint) {
        val line = StraightLine(start, end)
        _uiState.update {
            it.copy(
                end = end,
                line = LineSummary(line.lengthMeters, line.bearingDegrees),
                place = PlaceLabelState.Loading,
            )
        }
        placeJob?.cancel()
        placeJob = viewModelScope.launch {
            val label = resolvePlaceLabel(start, end)
            _uiState.update { current ->
                if (current.start == start && current.end == end) {
                    current.copy(place = PlaceLabelState.Resolved(label))
                } else {
                    current
                }
            }
        }
    }

    private fun startMission() {
        val state = _uiState.value
        val start = state.start
        val end = state.end
        if (start == null || end == null || state.isCreatingMission) return

        _uiState.update { it.copy(isCreatingMission = true) }
        viewModelScope.launch {
            // Store the place label with the route; give an in-flight lookup the chance to finish.
            placeJob?.join()
            val placeLabel = (_uiState.value.place as? PlaceLabelState.Resolved)?.label
            val missionId = createLineMission(state.name, start, end, placeLabel)
            _uiState.update { it.copy(isCreatingMission = false, createdMissionId = missionId) }
        }
    }

    private fun locateMe() {
        viewModelScope.launch {
            val location = locationTracker.currentLocation()?.point ?: return@launch
            cameraRequests++
            _uiState.update {
                it.copy(
                    userLocation = location,
                    cameraFocus = CameraFocus.Point(location, LocatedZoom, cameraRequests),
                )
            }
        }
    }

    internal companion object {
        /** Central Europe until the user's position is known. */
        val OverviewCenter = GeoPoint(latitude = 51.16, longitude = 10.45)
        const val OverviewZoom = 4.5
        const val LocatedZoom = 15.0
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
