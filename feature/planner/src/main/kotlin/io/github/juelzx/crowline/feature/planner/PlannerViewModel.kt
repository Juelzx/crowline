package io.github.juelzx.crowline.feature.planner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.juelzx.crowline.core.domain.geo.StraightLine
import io.github.juelzx.crowline.core.domain.location.LocationSettings
import io.github.juelzx.crowline.core.domain.location.LocationTracker
import io.github.juelzx.crowline.core.domain.location.PlaceSearch
import io.github.juelzx.crowline.core.domain.repository.RouteRepository
import io.github.juelzx.crowline.core.domain.tracking.TrackingController
import io.github.juelzx.crowline.core.domain.tracking.TrackingStatus
import io.github.juelzx.crowline.core.domain.usecase.CreateLineMissionUseCase
import io.github.juelzx.crowline.core.domain.usecase.ResolvePlaceLabelUseCase
import io.github.juelzx.crowline.core.domain.usecase.SaveRouteUseCase
import io.github.juelzx.crowline.core.map.CameraFocus
import io.github.juelzx.crowline.core.model.GeoPoint
import io.github.juelzx.crowline.core.model.PlaceSuggestion
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.cos
import kotlin.math.log2
import kotlin.math.max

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

/** The place search while it is open. */
data class PlaceSearchState(
    val query: String = "",
    val results: List<PlaceSuggestion> = emptyList(),
    val isLoading: Boolean = false,
    /** The last search could not reach the service; differs from "nothing found". */
    val failed: Boolean = false,
) {
    /** Too short queries are not sent, so "nothing found" must not show for them. */
    val isSearchable: Boolean get() = query.trim().length >= MIN_QUERY_LENGTH

    internal companion object {
        const val MIN_QUERY_LENGTH = 2
    }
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
    /** `null` while the search bar is closed. */
    val search: PlaceSearchState? = null,
    /** The saved route this line is, or `null` for a line that is not saved (yet). */
    val savedRouteId: Long? = null,
    /** Name the saved route has; a different [name] can be saved again. */
    val savedName: String? = null,
    val isSaving: Boolean = false,
    /** Set once a save went through; the UI confirms it, then sends [PlannerAction.SavedNoticeShown]. */
    val showSavedNotice: Boolean = false,
) {
    /** Nothing left to save: the line is saved under its current name. */
    val isSaved: Boolean
        get() = savedRouteId != null && savedName == name.trim()

    val canSave: Boolean
        get() = !isBusy && !isSaved

    /** Saving or creating the mission; the line must not change meanwhile. */
    val isBusy: Boolean
        get() = isSaving || isCreatingMission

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

    /** Keeps the line among the saved routes without starting it. */
    data object SaveRoute : PlannerAction

    /** Shows a saved route on the map, ready to start or rename. */
    data class OpenRoute(val routeId: Long) : PlannerAction

    data object SavedNoticeShown : PlannerAction

    /** Location permission is available: show and center on the user's position. */
    data object LocateMe : PlannerAction

    data object MissionOpened : PlannerAction

    data object OpenSearch : PlannerAction

    data object CloseSearch : PlannerAction

    data class SearchQueryChanged(val query: String) : PlannerAction

    /** Moves the map to the place; the user then sets A and B there as usual. */
    data class PlaceSelected(val place: PlaceSuggestion) : PlannerAction
}

@HiltViewModel
class PlannerViewModel @Inject constructor(
    private val locationTracker: LocationTracker,
    locationSettings: LocationSettings,
    private val resolvePlaceLabel: ResolvePlaceLabelUseCase,
    private val createLineMission: CreateLineMissionUseCase,
    trackingController: TrackingController,
    private val placeSearch: PlaceSearch,
    private val saveRouteUseCase: SaveRouteUseCase,
    private val routeRepository: RouteRepository,
) : ViewModel() {

    private var cameraRequests = 0L
    private var placeJob: Job? = null
    private var searchJob: Job? = null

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
            PlannerAction.SaveRoute -> saveRoute()
            is PlannerAction.OpenRoute -> openRoute(action.routeId)
            PlannerAction.SavedNoticeShown -> _uiState.update { it.copy(showSavedNotice = false) }
            PlannerAction.LocateMe -> locateMe()
            // The line now lives in its mission; back on the planner the user starts with a clean map.
            PlannerAction.MissionOpened -> {
                resetLine(newStart = null)
                _uiState.update { it.copy(name = "", createdMissionId = null) }
            }
            PlannerAction.OpenSearch -> _uiState.update { it.copy(search = it.search ?: PlaceSearchState()) }
            PlannerAction.CloseSearch -> closeSearch()
            is PlannerAction.SearchQueryChanged -> onSearchQueryChanged(action.query)
            is PlannerAction.PlaceSelected -> {
                searchJob?.cancel()
                cameraRequests++
                val focus = CameraFocus.Point(action.place.point, zoomFor(action.place), cameraRequests)
                _uiState.update { it.copy(search = null, cameraFocus = focus) }
            }
        }
    }

    private fun closeSearch() {
        searchJob?.cancel()
        _uiState.update { it.copy(search = null) }
    }

    /** Waits for a typing pause before asking the service, which is shared and rate limited. */
    private fun onSearchQueryChanged(query: String) {
        searchJob?.cancel()
        val searchable = PlaceSearchState(query = query).isSearchable
        _uiState.update { state ->
            val search = state.search ?: return@update state
            state.copy(
                search = if (searchable) {
                    search.copy(query = query, isLoading = true, failed = false)
                } else {
                    PlaceSearchState(query = query)
                },
            )
        }
        if (!searchable) return
        searchJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MILLIS)
            val result = placeSearch.search(query, near = _uiState.value.userLocation)
            _uiState.update { state ->
                val search = state.search?.takeIf { it.query == query } ?: return@update state
                state.copy(
                    search = search.copy(
                        results = result.getOrDefault(emptyList()),
                        isLoading = false,
                        failed = result.isFailure,
                    ),
                )
            }
        }
    }

    private fun onMapTapped(point: GeoPoint) {
        val state = _uiState.value
        if (state.isBusy) return
        // A tap next to the open suggestions only dismisses them; it must not set A by accident.
        if (state.search != null) {
            closeSearch()
            return
        }
        val start = state.start
        when {
            start == null || state.end != null -> resetLine(newStart = point)
            point != start -> setEnd(start, point)
        }
    }

    private fun resetLine(newStart: GeoPoint?) {
        placeJob?.cancel()
        _uiState.update {
            it.copy(start = newStart, end = null, line = null, place = null, savedRouteId = null, savedName = null)
        }
    }

    private fun setEnd(start: GeoPoint, end: GeoPoint) {
        val line = StraightLine(start, end)
        _uiState.update {
            it.copy(
                end = end,
                line = LineSummary(line.lengthMeters, line.bearingDegrees),
                place = PlaceLabelState.Loading,
                savedRouteId = null,
                savedName = null,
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
        if (start == null || end == null || state.isBusy) return

        _uiState.update { it.copy(isCreatingMission = true) }
        viewModelScope.launch {
            // Store the place label with the route; give an in-flight lookup the chance to finish.
            placeJob?.join()
            val placeLabel = (_uiState.value.place as? PlaceLabelState.Resolved)?.label
            val missionId = createLineMission(state.name, start, end, placeLabel, routeId = state.savedRouteId)
            _uiState.update { it.copy(isCreatingMission = false, createdMissionId = missionId) }
        }
    }

    private fun saveRoute() {
        val state = _uiState.value
        val start = state.start
        val end = state.end
        if (start == null || end == null || !state.canSave) return

        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            placeJob?.join()
            val placeLabel = (_uiState.value.place as? PlaceLabelState.Resolved)?.label
            val routeId = saveRouteUseCase(state.savedRouteId, state.name, start, end, placeLabel)
            _uiState.update { it.copy(
                    isSaving = false,
                    savedRouteId = routeId,
                    savedName = state.name.trim(),
                    showSavedNotice = true,
                ) }
        }
    }

    private fun openRoute(routeId: Long) {
        viewModelScope.launch {
            val route = routeRepository.observeRoute(routeId).first() ?: return@launch
            placeJob?.cancel()
            searchJob?.cancel()
            cameraRequests++
            val line = StraightLine(route.start, route.end)
            _uiState.update {
                it.copy(
                    start = route.start,
                    end = route.end,
                    line = LineSummary(line.lengthMeters, line.bearingDegrees),
                    name = route.name,
                    place = PlaceLabelState.Resolved(route.placeLabel),
                    search = null,
                    savedRouteId = route.id.takeIf { route.saved },
                    savedName = route.name.takeIf { route.saved },
                    cameraFocus = CameraFocus.Bounds(listOf(route.start, route.end), cameraRequests),
                )
            }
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

        const val SEARCH_DEBOUNCE_MILLIS = 350L
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

/**
 * Zoom that shows roughly the area of [place], always centered on the place itself: OSM areas can
 * be far larger than what people mean (the city of Bremen's area includes Bremerhaven), so they
 * only set the zoom, within the range of a town to a street.
 */
internal fun zoomFor(place: PlaceSuggestion): Double {
    if (place.bounds.size < 2) return PlaceZoom
    val latitudes = place.bounds.map { it.latitude }
    val longitudes = place.bounds.map { it.longitude }
    val latSpan = latitudes.max() - latitudes.min()
    val lonSpan = (longitudes.max() - longitudes.min()) * cos(Math.toRadians(place.point.latitude))
    val span = max(latSpan, lonSpan).coerceAtLeast(MinSpanDegrees)
    return log2(VisibleDegreesAtZoomZero / span).coerceIn(MinPlaceZoom, PlaceZoom)
}

/** For places without an area, such as an address or a landmark; also the closest zoom. */
private const val PlaceZoom = 16.0
private const val MinPlaceZoom = 10.0
private const val MinSpanDegrees = 1e-4

/** Degrees across a phone-wide map (~400 dp of 256 dp tiles) at zoom 0, with some margin. */
private const val VisibleDegreesAtZoomZero = 360.0 * 400 / 256 / 1.5
