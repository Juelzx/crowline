package io.github.juelzx.crowline.feature.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.juelzx.crowline.core.domain.usecase.DeleteMissionUseCase
import io.github.juelzx.crowline.core.domain.usecase.MissionListItem
import io.github.juelzx.crowline.core.domain.usecase.ObserveMissionListUseCase
import io.github.juelzx.crowline.core.domain.usecase.ObserveSavedRoutesUseCase
import io.github.juelzx.crowline.core.domain.usecase.RemoveSavedRouteUseCase
import io.github.juelzx.crowline.core.domain.usecase.SavedRouteItem
import io.github.juelzx.crowline.core.model.MissionStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** The two lists of the screen: attempts walked and routes kept for later. */
enum class HistorySection { MISSIONS, ROUTES }

enum class HistoryFilter {
    ALL,

    /** Can still be walked: planned, running or paused. */
    OPEN,

    /** Finished or aborted. */
    DONE,
}

data class HistoryUiState(
    val isLoading: Boolean = true,
    val section: HistorySection = HistorySection.MISSIONS,
    val filter: HistoryFilter = HistoryFilter.ALL,
    val items: List<MissionListItem> = emptyList(),
    val routes: List<SavedRouteItem> = emptyList(),
) {
    val visibleItems: List<MissionListItem>
        get() = items.filter { item ->
            when (filter) {
                HistoryFilter.ALL -> true
                HistoryFilter.OPEN -> item.mission.status.isOpen
                HistoryFilter.DONE -> !item.mission.status.isOpen
            }
        }
}

internal val MissionStatus.isOpen: Boolean
    get() = this != MissionStatus.FINISHED && this != MissionStatus.ABORTED

@HiltViewModel
class HistoryViewModel @Inject constructor(
    observeMissionList: ObserveMissionListUseCase,
    observeSavedRoutes: ObserveSavedRoutesUseCase,
    private val deleteMission: DeleteMissionUseCase,
    private val removeSavedRoute: RemoveSavedRouteUseCase,
) : ViewModel() {

    private val filter = MutableStateFlow(HistoryFilter.ALL)
    private val section = MutableStateFlow(HistorySection.MISSIONS)

    val uiState: StateFlow<HistoryUiState> = combine(
        observeMissionList(),
        observeSavedRoutes(),
        filter,
        section,
    ) { items, routes, filter, section ->
        HistoryUiState(isLoading = false, section = section, filter = filter, items = items, routes = routes)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), HistoryUiState())

    /** Deletes a mission unless it is being tracked; the list updates by itself. */
    fun delete(missionId: Long) {
        viewModelScope.launch { deleteMission(missionId) }
    }

    /** Takes a route off the saved list; missions walked on it stay. */
    fun removeRoute(routeId: Long) {
        viewModelScope.launch { removeSavedRoute(routeId) }
    }

    fun setFilter(filter: HistoryFilter) {
        this.filter.value = filter
    }

    fun setSection(section: HistorySection) {
        this.section.value = section
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
