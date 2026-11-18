package io.github.juelzx.crowline.core.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import io.github.juelzx.crowline.core.data.di.DeviceLocal
import io.github.juelzx.crowline.core.domain.repository.SettingsRepository
import io.github.juelzx.crowline.core.domain.tracking.VoiceAlertConfig
import io.github.juelzx.crowline.core.model.UnitSystem
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * Settings in a Preferences DataStore; unset keys fall back to [VoiceAlertConfig] defaults.
 * The accepted safety notice lives in [deviceStore], which Android backup skips: a fresh install
 * must show the notice again even when the other settings are restored.
 */
internal class DataStoreSettingsRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    @param:DeviceLocal private val deviceStore: DataStore<Preferences>,
) : SettingsRepository {

    private val defaults = VoiceAlertConfig()

    override val voiceAlerts: Flow<VoiceAlertConfig> = dataStore.data
        .map { preferences ->
            defaults.copy(
                enabled = preferences[VoiceEnabled] ?: defaults.enabled,
                thresholdsMeters = preferences[VoiceThresholds]
                    ?.mapNotNull(String::toIntOrNull)
                    ?.sorted()
                    ?: defaults.thresholdsMeters,
                repeatIntervalMillis = preferences[VoiceRepeatSeconds]
                    ?.let { it * MILLIS_PER_SECOND }
                    ?: defaults.repeatIntervalMillis,
            )
        }
        .distinctUntilChanged()

    override suspend fun setVoiceAlertsEnabled(enabled: Boolean) {
        dataStore.edit { it[VoiceEnabled] = enabled }
    }

    override suspend fun setVoiceAlertThresholds(thresholdsMeters: Set<Int>) {
        dataStore.edit { it[VoiceThresholds] = thresholdsMeters.map(Int::toString).toSet() }
    }

    override suspend fun setVoiceAlertRepeatSeconds(seconds: Int) {
        require(seconds >= 0) { "repeat interval must not be negative" }
        dataStore.edit { it[VoiceRepeatSeconds] = seconds }
    }

    override val unitSystem: Flow<UnitSystem> = dataStore.data
        .map { preferences ->
            preferences[Units]?.let { stored -> UnitSystem.entries.find { it.name == stored } } ?: regionDefault()
        }
        .distinctUntilChanged()

    override suspend fun setUnitSystem(unitSystem: UnitSystem) {
        dataStore.edit { it[Units] = unitSystem.name }
    }

    /** Feet and miles where they are the everyday units for distances on foot. */
    private fun regionDefault(): UnitSystem =
        if (Locale.getDefault().country in ImperialRegions) UnitSystem.IMPERIAL else UnitSystem.METRIC

    override val acceptedSafetyNoticeVersion: Flow<Int> = deviceStore.data
        .map { preferences -> preferences[SafetyNoticeVersion] ?: 0 }
        .distinctUntilChanged()

    override suspend fun acceptSafetyNotice(version: Int) {
        deviceStore.edit { it[SafetyNoticeVersion] = version }
    }

    private companion object {
        const val MILLIS_PER_SECOND = 1_000L
        val VoiceEnabled = booleanPreferencesKey("voice_alerts_enabled")
        val VoiceThresholds = stringSetPreferencesKey("voice_alert_thresholds_m")
        val VoiceRepeatSeconds = intPreferencesKey("voice_alert_repeat_s")
        val SafetyNoticeVersion = intPreferencesKey("safety_notice_accepted_version")
        val Units = stringPreferencesKey("unit_system")
        val ImperialRegions = setOf("US", "GB", "LR", "MM")
    }
}
