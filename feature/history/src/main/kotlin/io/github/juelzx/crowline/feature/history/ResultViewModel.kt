package io.github.juelzx.crowline.feature.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.juelzx.crowline.core.domain.usecase.DeleteMissionUseCase
import io.github.juelzx.crowline.core.domain.usecase.MissionProgress
import io.github.juelzx.crowline.core.domain.usecase.ObserveMissionProgressUseCase
import io.github.juelzx.crowline.core.domain.usecase.StartNewAttemptUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ResultUiState(
    val isLoading: Boolean = true,
    val progress: MissionProgress? = null,
    val isCreatingAttempt: Boolean = false,
    /** Set once "walk again" created a mission; the UI navigates and reports back. */
    val newMissionId: Long? = null,
    /** Deleted on request; the UI leaves the screen. */
    val isDeleted: Boolean = false,
)

sealed interface ResultAction {
    data object WalkAgain : ResultAction

    data object NewMissionOpened : ResultAction

    data object Delete : ResultAction
}

@HiltViewModel(assistedFactory = ResultViewModel.Factory::class)
class ResultViewModel @AssistedInject constructor(
    @Assisted private val missionId: Long,
    observeMissionProgress: ObserveMissionProgressUseCase,
    private val startNewAttempt: StartNewAttemptUseCase,
    private val deleteMission: DeleteMissionUseCase,
) : ViewModel() {

    private data class Transient(
        val isCreatingAttempt: Boolean = false,
        val newMissionId: Long? = null,
        val isDeleted: Boolean = false,
    )

    private val transient = MutableStateFlow(Transient())

    val uiState: StateFlow<ResultUiState> = combine(observeMissionProgress(missionId), transient) { progress, t ->
        ResultUiState(
            isLoading = false,
            progress = progress,
            isCreatingAttempt = t.isCreatingAttempt,
            newMissionId = t.newMissionId,
            isDeleted = t.isDeleted,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), ResultUiState())

    fun onAction(action: ResultAction) {
        when (action) {
            ResultAction.WalkAgain -> walkAgain()
            ResultAction.NewMissionOpened -> transient.update { it.copy(newMissionId = null) }
            ResultAction.Delete -> viewModelScope.launch {
                if (deleteMission(missionId)) transient.update { it.copy(isDeleted = true) }
            }
        }
    }

    private fun walkAgain() {
        val routeId = uiState.value.progress?.route?.id ?: return
        if (transient.value.isCreatingAttempt) return
        transient.update { it.copy(isCreatingAttempt = true) }
        viewModelScope.launch {
            val missionId = startNewAttempt(routeId)
            transient.update { Transient(isCreatingAttempt = false, newMissionId = missionId) }
        }
    }

    @AssistedFactory
    interface Factory {
        fun create(missionId: Long): ResultViewModel
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
