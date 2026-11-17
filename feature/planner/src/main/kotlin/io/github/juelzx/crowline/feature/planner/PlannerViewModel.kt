package io.github.juelzx.crowline.feature.planner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.juelzx.crowline.core.domain.usecase.ObserveRoutesUseCase
import io.github.juelzx.crowline.core.model.Route
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class PlannerUiState(
    val isLoading: Boolean = true,
    val routes: List<Route> = emptyList(),
)

@HiltViewModel
class PlannerViewModel @Inject constructor(
    observeRoutes: ObserveRoutesUseCase,
) : ViewModel() {

    val uiState: StateFlow<PlannerUiState> = observeRoutes()
        .map { routes -> PlannerUiState(isLoading = false, routes = routes) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = PlannerUiState(),
        )

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
