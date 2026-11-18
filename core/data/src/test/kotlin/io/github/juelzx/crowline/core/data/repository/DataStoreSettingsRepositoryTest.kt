package io.github.juelzx.crowline.core.data.repository

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import io.github.juelzx.crowline.core.domain.tracking.VoiceAlertConfig
import io.github.juelzx.crowline.core.model.UnitSystem
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class DataStoreSettingsRepositoryTest {

    @get:Rule
    val folder = TemporaryFolder()

    private fun TestScope.repository() = DataStoreSettingsRepository(
        PreferenceDataStoreFactory.create(scope = backgroundScope) {
            File(folder.root, "settings.preferences_pb")
        },
        PreferenceDataStoreFactory.create(scope = backgroundScope) {
            File(folder.root, "device_local.preferences_pb")
        },
    )

    @Test
    fun `defaults apply until something is saved`() = runTest {
        assertEquals(VoiceAlertConfig(), repository().voiceAlerts.first())
    }

    @Test
    fun `saved values come back`() = runTest {
        val settings = repository()

        settings.setVoiceAlertsEnabled(false)
        settings.setVoiceAlertThresholds(setOf(50, 10))
        settings.setVoiceAlertRepeatSeconds(15)

        val config = settings.voiceAlerts.first()
        assertFalse(config.enabled)
        assertEquals(listOf(10, 50), config.thresholdsMeters)
        assertEquals(15_000L, config.repeatIntervalMillis)
    }

    @Test
    fun `safety notice acceptance is remembered by version`() = runTest {
        val settings = repository()
        assertEquals(0, settings.acceptedSafetyNoticeVersion.first())

        settings.acceptSafetyNotice(1)

        assertEquals(1, settings.acceptedSafetyNoticeVersion.first())
    }

    @Test
    fun `chosen unit system is stored`() = runTest {
        val settings = repository()

        settings.setUnitSystem(UnitSystem.IMPERIAL)

        assertEquals(UnitSystem.IMPERIAL, settings.unitSystem.first())
    }

    @Test
    fun `no thresholds is a valid choice`() = runTest {
        val settings = repository()

        settings.setVoiceAlertThresholds(emptySet())

        assertEquals(emptyList<Int>(), settings.voiceAlerts.first().thresholdsMeters)
    }
}
