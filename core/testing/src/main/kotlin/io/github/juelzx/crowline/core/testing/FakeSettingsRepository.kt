package io.github.juelzx.crowline.core.testing

import io.github.juelzx.crowline.core.domain.repository.SettingsRepository
import io.github.juelzx.crowline.core.domain.tracking.VoiceAlertConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** In-memory [SettingsRepository] starting from defaults. */
class FakeSettingsRepository(initial: VoiceAlertConfig = VoiceAlertConfig()) : SettingsRepository {

    private val state = MutableStateFlow(initial)

    override val voiceAlerts: StateFlow<VoiceAlertConfig> = state

    override suspend fun setVoiceAlertsEnabled(enabled: Boolean) {
        state.value = state.value.copy(enabled = enabled)
    }

    override suspend fun setVoiceAlertThresholds(thresholdsMeters: Set<Int>) {
        state.value = state.value.copy(thresholdsMeters = thresholdsMeters.sorted())
    }

    override suspend fun setVoiceAlertRepeatSeconds(seconds: Int) {
        state.value = state.value.copy(repeatIntervalMillis = seconds * MILLIS_PER_SECOND)
    }

    private companion object {
        const val MILLIS_PER_SECOND = 1_000L
    }
}
