package io.github.juelzx.crowline.feature.settings

import io.github.juelzx.crowline.core.testing.FakeSettingsRepository
import io.github.juelzx.crowline.core.testing.MainDispatcherRule
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeSettingsRepository()
    // Lazy: the ViewModel scope must be created after the rule has replaced Dispatchers.Main.
    private val viewModel by lazy { SettingsViewModel(repository) }

    @Test
    fun `shows the stored voice alert settings`() = runTest(mainDispatcherRule.dispatcher) {
        backgroundScope.launch { viewModel.uiState.collect {} }
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(setOf(25, 50, 75, 100), state.thresholdsMeters)
        assertEquals(30, state.repeatSeconds)
        assertEquals(listOf(10, 25, 50, 75, 100), state.thresholdOptions)
    }

    @Test
    fun `toggling a distance adds or removes it`() {
        viewModel.onAction(SettingsAction.ToggleThreshold(10))
        viewModel.onAction(SettingsAction.ToggleThreshold(75))

        assertEquals(listOf(10, 25, 50, 100), repository.voiceAlerts.value.thresholdsMeters)
    }

    @Test
    fun `switch and repeat are saved`() {
        viewModel.onAction(SettingsAction.SetVoiceEnabled(false))
        viewModel.onAction(SettingsAction.SetRepeatSeconds(0))

        val config = repository.voiceAlerts.value
        assertFalse(config.enabled)
        assertEquals(0L, config.repeatIntervalMillis)
    }
}
