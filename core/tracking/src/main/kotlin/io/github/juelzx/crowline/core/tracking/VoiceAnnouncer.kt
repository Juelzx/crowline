package io.github.juelzx.crowline.core.tracking

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.juelzx.crowline.core.domain.tracking.LineSide
import io.github.juelzx.crowline.core.domain.tracking.VoiceAlert
import io.github.juelzx.crowline.core.model.UnitSystem
import java.util.Locale
import javax.inject.Inject
import kotlin.math.roundToInt

/**
 * Speaks [VoiceAlert]s with the platform text-to-speech engine, in the app's language.
 *
 * Other audio (music, podcasts) is ducked while an alert plays. The engine binds to the
 * application context, so an alert started right before the service stops still finishes.
 */
internal class VoiceAnnouncer @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val audioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()
    private val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
        .setAudioAttributes(audioAttributes)
        .build()

    /** Units the deviation is spoken in; kept current by [VoiceAlertSession]. */
    var unitSystem: UnitSystem = UnitSystem.METRIC

    private var engine: TextToSpeech? = null
    private var isReady = false
    private var isSpeaking = false
    private var releaseWhenDone = false

    /** Latest alert that arrived before the engine was ready; older ones are stale by then. */
    private var pending: String? = null

    /** Prepares the engine; call when a tracking session starts. */
    fun open() {
        releaseWhenDone = false
        if (engine == null) engine = TextToSpeech(context, ::onInit)
    }

    fun announce(alert: VoiceAlert) {
        val text = textFor(alert)
        val tts = engine
        if (tts == null || !isReady) {
            pending = text
            return
        }
        audioManager.requestAudioFocus(focusRequest)
        isSpeaking = true
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, UTTERANCE_ID)
    }

    /** Stops the current alert and drops one still waiting for the engine. */
    fun silence() {
        pending = null
        if (isSpeaking) {
            engine?.stop()
            // stop() reports onStop, not onDone, so the listener never ends the utterance itself.
            onUtteranceEnded()
        }
    }

    /** Frees the engine once the current alert has been spoken (e.g. "finish reached"). */
    fun release() {
        if (isSpeaking) releaseWhenDone = true else shutDown()
    }

    private fun onInit(status: Int) {
        val tts = engine ?: return
        if (status != TextToSpeech.SUCCESS) {
            Log.w(TAG, "Text-to-speech unavailable (status $status)")
            return
        }
        val appLocale = context.resources.configuration.locales[0]
        val result = tts.setLanguage(appLocale)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            Log.w(TAG, "No voice for $appLocale, falling back to English")
            tts.setLanguage(Locale.ENGLISH)
        }
        tts.setAudioAttributes(audioAttributes)
        tts.setOnUtteranceProgressListener(
            object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) = Unit

                // Called on a binder thread; all state lives on the main thread.
                override fun onDone(utteranceId: String?) {
                    mainHandler.post(::onUtteranceEnded)
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    mainHandler.post(::onUtteranceEnded)
                }
            },
        )
        isReady = true
        pending?.let { text ->
            pending = null
            audioManager.requestAudioFocus(focusRequest)
            isSpeaking = true
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, UTTERANCE_ID)
        }
    }

    private fun onUtteranceEnded() {
        isSpeaking = false
        audioManager.abandonAudioFocusRequest(focusRequest)
        if (releaseWhenDone) shutDown()
    }

    private fun shutDown() {
        releaseWhenDone = false
        isReady = false
        isSpeaking = false
        pending = null
        engine?.shutdown()
        engine = null
        audioManager.abandonAudioFocusRequest(focusRequest)
    }

    private fun textFor(alert: VoiceAlert): String {
        val resources = context.resources
        return when (alert) {
            VoiceAlert.StartReached -> resources.getString(R.string.core_tracking_voice_start)
            VoiceAlert.FinishReached -> resources.getString(R.string.core_tracking_voice_finish)
            VoiceAlert.BackOnLine -> resources.getString(R.string.core_tracking_voice_back_on_line)
            VoiceAlert.GpsWeak -> resources.getString(R.string.core_tracking_voice_gps_weak)
            VoiceAlert.GpsRecovered -> resources.getString(R.string.core_tracking_voice_gps_recovered)
            is VoiceAlert.OffLine -> {
                val imperial = unitSystem == UnitSystem.IMPERIAL
                // Feet are rounded to tens, matching the 5 m steps of the metric announcement.
                val amount = if (imperial) {
                    (UnitSystem.IMPERIAL.shortDistance(alert.meters.toDouble()) / FEET_STEP.toDouble())
                        .roundToInt() * FEET_STEP
                } else {
                    alert.meters
                }
                val plural = when {
                    alert.side == LineSide.LEFT && imperial -> R.plurals.core_tracking_voice_off_left_feet
                    alert.side == LineSide.LEFT -> R.plurals.core_tracking_voice_off_left
                    imperial -> R.plurals.core_tracking_voice_off_right_feet
                    else -> R.plurals.core_tracking_voice_off_right
                }
                resources.getQuantityString(plural, amount, amount)
            }
        }
    }

    private companion object {
        const val TAG = "VoiceAnnouncer"
        const val UTTERANCE_ID = "crowline-alert"
        const val FEET_STEP = 10
    }
}
