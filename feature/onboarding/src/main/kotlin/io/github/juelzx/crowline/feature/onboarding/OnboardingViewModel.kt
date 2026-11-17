package io.github.juelzx.crowline.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.juelzx.crowline.core.domain.repository.CurrentSafetyNoticeVersion
import io.github.juelzx.crowline.core.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class OnboardingUiState(
    val hasConfirmedReading: Boolean = false,
    /** Set once the acceptance is stored; the UI moves on and the notice never shows again. */
    val isAccepted: Boolean = false,
)

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    fun setConfirmedReading(confirmed: Boolean) {
        _uiState.update { it.copy(hasConfirmedReading = confirmed) }
    }

    fun accept() {
        if (!_uiState.value.hasConfirmedReading) return
        viewModelScope.launch {
            settingsRepository.acceptSafetyNotice(CurrentSafetyNoticeVersion)
            _uiState.update { it.copy(isAccepted = true) }
        }
    }
}
