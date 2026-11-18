package io.github.juelzx.crowline.feature.mission

import io.github.juelzx.crowline.core.domain.location.HeadingSensor
import io.github.juelzx.crowline.core.domain.location.SimulationState
import io.github.juelzx.crowline.core.domain.location.WalkSimulator
import io.github.juelzx.crowline.core.domain.scoring.CalculateMissionScoreUseCase
import io.github.juelzx.crowline.core.domain.usecase.AbortMissionUseCase
import io.github.juelzx.crowline.core.domain.usecase.ObserveMissionProgressUseCase
import io.github.juelzx.crowline.core.model.GeoPoint
import io.github.juelzx.crowline.core.testing.FakeLocationSettings
import io.github.juelzx.crowline.core.testing.FakeMissionRepository
import io.github.juelzx.crowline.core.testing.FakeRouteRepository
import io.github.juelzx.crowline.core.testing.FakeSettingsRepository
import io.github.juelzx.crowline.core.testing.FakeTrackRepository
import io.github.juelzx.crowline.core.testing.FakeTrackingController
import io.github.juelzx.crowline.core.testing.MainDispatcherRule
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class MissionViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val missions = FakeMissionRepository()
    private val tracking = FakeTrackingController()
    private val settings = FakeSettingsRepository()

    // Lazy: the ViewModel scope must be created after the rule has replaced Dispatchers.Main.
    private val viewModel by lazy {
        MissionViewModel(
            missionId = 1,
            observeMissionProgress = ObserveMissionProgressUseCase(
                missions,
                FakeRouteRepository(),
                FakeTrackRepository(),
                CalculateMissionScoreUseCase(),
            ),
            trackingController = tracking,
            walkSimulator = NoWalkSimulator,
            headingSensor = NoHeadingSensor,
            locationSettings = FakeLocationSettings(),
            abortMission = AbortMissionUseCase(missions, tracking),
            settingsRepository = settings,
        )
    }

    @Test
    fun `mute button toggles the voice alert setting`() = runTest(mainDispatcherRule.dispatcher) {
        backgroundScope.launch { viewModel.uiState.collect {} }
        assertTrue(viewModel.uiState.value.voiceEnabled)

        viewModel.onAction(MissionAction.ToggleVoice)
        assertFalse(settings.voiceAlerts.value.enabled)
        assertFalse(viewModel.uiState.value.voiceEnabled)

        viewModel.onAction(MissionAction.ToggleVoice)
        assertTrue(settings.voiceAlerts.value.enabled)
        assertTrue(viewModel.uiState.value.voiceEnabled)
    }

    @Test
    fun `mute set in the settings shows on the mission screen`() = runTest(mainDispatcherRule.dispatcher) {
        backgroundScope.launch { viewModel.uiState.collect {} }

        settings.setVoiceAlertsEnabled(false)

        assertFalse(viewModel.uiState.value.voiceEnabled)
    }

    private object NoWalkSimulator : WalkSimulator {
        override val isAvailable = false
        override val state: StateFlow<SimulationState> = MutableStateFlow(SimulationState.Idle)

        override fun start(start: GeoPoint, end: GeoPoint) = Unit

        override fun stop() = Unit
    }

    private object NoHeadingSensor : HeadingSensor {
        override fun magneticHeadings() = emptyFlow<Double>()
    }
}
