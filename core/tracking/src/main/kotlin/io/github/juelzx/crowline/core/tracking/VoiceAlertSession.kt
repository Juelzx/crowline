package io.github.juelzx.crowline.core.tracking

import io.github.juelzx.crowline.core.domain.repository.SettingsRepository
import io.github.juelzx.crowline.core.domain.tracking.LiveTracking
import io.github.juelzx.crowline.core.domain.tracking.VoiceAlertPolicy
import io.github.juelzx.crowline.core.domain.tracking.VoiceAlertState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Spoken alerts for one tracking session: applies the user's current alert settings (also when
 * they change mid-session) and speaks whatever the [VoiceAlertPolicy] decides.
 */
internal class VoiceAlertSession @Inject constructor(
    private val announcer: VoiceAnnouncer,
    private val settingsRepository: SettingsRepository,
) {
    private var policy = VoiceAlertPolicy()
    private var state = VoiceAlertState()
    private var settingsJob: Job? = null

    /** Starts a fresh session; [scope] bounds how long settings are observed. */
    fun open(scope: CoroutineScope) {
        state = VoiceAlertState()
        announcer.open()
        if (settingsJob?.isActive != true) {
            settingsJob = scope.launch {
                settingsRepository.voiceAlerts.collect { config -> policy = VoiceAlertPolicy(config) }
            }
        }
    }

    fun onUpdate(live: LiveTracking) {
        val (next, alert) = policy.next(state, live)
        state = next
        alert?.let(announcer::announce)
    }

    /** Lets a last alert (e.g. "finish reached") play out, then frees the speech engine. */
    fun close() = announcer.release()
}
