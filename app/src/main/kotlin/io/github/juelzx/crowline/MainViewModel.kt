package io.github.juelzx.crowline

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.juelzx.crowline.core.domain.repository.CurrentSafetyNoticeVersion
import io.github.juelzx.crowline.core.domain.repository.SettingsRepository
import io.github.juelzx.crowline.core.domain.tracking.TrackingController
import io.github.juelzx.crowline.core.domain.tracking.TrackingStatus
import io.github.juelzx.crowline.core.model.UnitSystem
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    settingsRepository: SettingsRepository,
    trackingController: TrackingController,
) : ViewModel() {

    /**
     * Whether the app has to start with the safety notice; `null` while unknown. Read once on
     * purpose: accepting during this session navigates on its own and must not rebuild the app.
     */
    val needsOnboarding: StateFlow<Boolean?> = flow {
        emit(settingsRepository.acceptedSafetyNoticeVersion.first() < CurrentSafetyNoticeVersion)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, initialValue = null)

    /**
     * Mission the tracking service is still walking when the app (re)starts, e.g. after the task
     * was swiped away mid-walk. The app then opens straight on it instead of the planner.
     */
    val runningMissionId: Long? =
        (trackingController.status.value as? TrackingStatus.Running)?.live?.missionId

    /** Live, so switching units in the settings updates every screen immediately. */
    val unitSystem: StateFlow<UnitSystem> = settingsRepository.unitSystem
        .stateIn(viewModelScope, SharingStarted.Eagerly, initialValue = UnitSystem.METRIC)
}
