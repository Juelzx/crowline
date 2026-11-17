package io.github.juelzx.crowline.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.juelzx.crowline.core.domain.repository.SettingsRepository
import io.github.juelzx.crowline.core.domain.tracking.VoiceAlertConfig
import io.github.juelzx.crowline.core.model.UnitSystem
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val isLoading: Boolean = true,
    val unitSystem: UnitSystem = UnitSystem.METRIC,
    val voiceEnabled: Boolean = true,
    val thresholdsMeters: Set<Int> = emptySet(),
    val repeatSeconds: Int = 0,
) {
    val thresholdOptions: List<Int> get() = VoiceAlertConfig.ThresholdOptionsMeters
    val repeatOptions: List<Int> get() = VoiceAlertConfig.RepeatOptionsSeconds
}

sealed interface SettingsAction {
    data class SetUnitSystem(val unitSystem: UnitSystem) : SettingsAction

    data class SetVoiceEnabled(val enabled: Boolean) : SettingsAction

    /** Selects or deselects one warning distance. */
    data class ToggleThreshold(val meters: Int) : SettingsAction

    data class SetRepeatSeconds(val seconds: Int) : SettingsAction
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.voiceAlerts,
        settingsRepository.unitSystem,
    ) { config, units ->
        SettingsUiState(
            isLoading = false,
            unitSystem = units,
            voiceEnabled = config.enabled,
            thresholdsMeters = config.thresholdsMeters.toSet(),
            repeatSeconds = (config.repeatIntervalMillis / MILLIS_PER_SECOND).toInt(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), SettingsUiState())

    fun onAction(action: SettingsAction) {
        viewModelScope.launch {
            when (action) {
                is SettingsAction.SetUnitSystem -> settingsRepository.setUnitSystem(action.unitSystem)
                is SettingsAction.SetVoiceEnabled -> settingsRepository.setVoiceAlertsEnabled(action.enabled)
                is SettingsAction.ToggleThreshold -> {
                    // Read the stored value, not the UI state, so quick double taps never act on stale data.
                    val current = settingsRepository.voiceAlerts.first().thresholdsMeters.toSet()
                    val updated = if (action.meters in current) current - action.meters else current + action.meters
                    settingsRepository.setVoiceAlertThresholds(updated)
                }
                is SettingsAction.SetRepeatSeconds -> settingsRepository.setVoiceAlertRepeatSeconds(action.seconds)
            }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val MILLIS_PER_SECOND = 1_000L
    }
}
