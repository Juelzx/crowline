package io.github.juelzx.crowline.core.domain.repository

import io.github.juelzx.crowline.core.domain.tracking.VoiceAlertConfig
import kotlinx.coroutines.flow.Flow

/** User preferences that outlive the app process. */
interface SettingsRepository {
    /** Current voice alert settings; emits defaults until the user changes something. */
    val voiceAlerts: Flow<VoiceAlertConfig>

    suspend fun setVoiceAlertsEnabled(enabled: Boolean)

    /** Distances from the line whose crossing is announced; empty = only start and finish. */
    suspend fun setVoiceAlertThresholds(thresholdsMeters: Set<Int>)

    /** 0 disables repeats while outside the first threshold. */
    suspend fun setVoiceAlertRepeatSeconds(seconds: Int)
}
