package io.github.juelzx.crowline.core.domain.repository

import io.github.juelzx.crowline.core.domain.tracking.VoiceAlertConfig
import io.github.juelzx.crowline.core.model.UnitSystem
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

    /** Units for display and speech; defaults to what is usual in the device's region. */
    val unitSystem: Flow<UnitSystem>

    suspend fun setUnitSystem(unitSystem: UnitSystem)

    /** Version of the safety notice the user accepted; 0 if never. */
    val acceptedSafetyNoticeVersion: Flow<Int>

    suspend fun acceptSafetyNotice(version: Int)
}

/**
 * Bump when the safety notice changes materially: everyone has to accept the new text once.
 */
const val CurrentSafetyNoticeVersion = 1
