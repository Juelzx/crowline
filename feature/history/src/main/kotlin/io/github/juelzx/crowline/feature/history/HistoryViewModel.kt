package io.github.juelzx.crowline.feature.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.juelzx.crowline.core.domain.usecase.DeleteMissionUseCase
import io.github.juelzx.crowline.core.domain.usecase.MissionListItem
import io.github.juelzx.crowline.core.domain.usecase.ObserveMissionListUseCase
import io.github.juelzx.crowline.core.model.MissionStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class HistoryFilter {
    ALL,

    /** Can still be walked: planned, running or paused. */
    OPEN,

    /** Finished or aborted. */
    DONE,
}

data class HistoryUiState(
    val isLoading: Boolean = true,
    val filter: HistoryFilter = HistoryFilter.ALL,
    val items: List<MissionListItem> = emptyList(),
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
    private val deleteMission: DeleteMissionUseCase,
) : ViewModel() {

    private val filter = MutableStateFlow(HistoryFilter.ALL)

    val uiState: StateFlow<HistoryUiState> = combine(observeMissionList(), filter) { items, filter ->
        HistoryUiState(isLoading = false, filter = filter, items = items)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), HistoryUiState())

    /** Deletes a mission unless it is being tracked; the list updates by itself. */
    fun delete(missionId: Long) {
        viewModelScope.launch { deleteMission(missionId) }
    }

    fun setFilter(filter: HistoryFilter) {
        this.filter.value = filter
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
