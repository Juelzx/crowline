package io.github.juelzx.crowline.feature.onboarding

import io.github.juelzx.crowline.core.domain.repository.CurrentSafetyNoticeVersion
import io.github.juelzx.crowline.core.testing.FakeSettingsRepository
import io.github.juelzx.crowline.core.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class OnboardingViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val settings = FakeSettingsRepository()

    // Lazy: the ViewModel scope must be created after the rule has replaced Dispatchers.Main.
    private val viewModel by lazy { OnboardingViewModel(settings) }

    @Test
    fun `accepting needs the reading confirmation first`() {
        viewModel.accept()

        assertFalse(viewModel.uiState.value.isAccepted)
        assertEquals(0, settings.acceptedSafetyNoticeVersion.value)
    }

    @Test
    fun `accepting stores the current notice version`() {
        viewModel.setConfirmedReading(true)
        viewModel.accept()

        assertTrue(viewModel.uiState.value.isAccepted)
        assertEquals(CurrentSafetyNoticeVersion, settings.acceptedSafetyNoticeVersion.value)
    }
}
