package io.github.juelzx.crowline.core.domain.tracking

import io.github.juelzx.crowline.core.model.DeviationBand
import kotlin.math.abs
import kotlin.math.roundToInt

/** Tunables for spoken alerts; the user-facing ones are stored via `SettingsRepository`. */
data class VoiceAlertConfig(
    val enabled: Boolean = true,
    /** Distances from the line whose crossing is announced. Empty = only start and finish. */
    val thresholdsMeters: List<Int> = DeviationBand.entries.map(DeviationBand::maxMeters),
    /** Repeat while outside the first threshold; 0 disables repeats. */
    val repeatIntervalMillis: Long = 30_000,
    /** Coming back inside a threshold needs this extra margin, so GPS jitter at a border stays quiet. */
    val hysteresisMeters: Double = 5.0,
    /** Spoken distances are rounded to this step ("about 45 m"); GPS is not more precise anyway. */
    val announceStepMeters: Int = 5,
) {
    companion object {
        /** Thresholds the user can pick from; 10 m is for the ambitious. */
        val ThresholdOptionsMeters: List<Int> = listOf(10) + DeviationBand.entries.map(DeviationBand::maxMeters)

        /** Repeat intervals the user can pick from; 0 = off. */
        val RepeatOptionsSeconds: List<Int> = listOf(0, 15, 30, 60)
    }
}

enum class LineSide { LEFT, RIGHT }

/** Something worth saying out loud during a mission. */
sealed interface VoiceAlert {
    data object StartReached : VoiceAlert

    data object FinishReached : VoiceAlert

    /** Back inside the first threshold after having been outside. */
    data object BackOnLine : VoiceAlert

    /** [meters] is already rounded for speaking; [side] is where the walker is, not where to go. */
    data class OffLine(val meters: Int, val side: LineSide) : VoiceAlert

    /** GPS too weak to score, or lost; scoring pauses until it recovers. */
    data object GpsWeak : VoiceAlert

    data object GpsRecovered : VoiceAlert
}

/**
 * Per-session memory of the alert policy.
 *
 * @property level number of thresholds currently exceeded (0 = within the first one).
 * @property gpsWeak whether a weak-GPS warning is outstanding.
 */
data class VoiceAlertState(
    val phase: TrackingPhase? = null,
    val level: Int = 0,
    val lastAlertAtMillis: Long? = null,
    val gpsWeak: Boolean = false,
)

/**
 * Decides when to speak, from the stream of [LiveTracking] updates. Pure and stateless like
 * [MissionProgressTracker]: the caller keeps the [VoiceAlertState] of the running session.
 *
 * - Crossing a threshold outwards announces the deviation once.
 * - While outside, the deviation is repeated every [VoiceAlertConfig.repeatIntervalMillis].
 * - Coming back inside the first threshold says so once.
 * - Reaching A and B is always announced.
 * - Losing a usable GPS signal is announced once, and again once it is good or fair again
 *   (deliberately not "just usable", so a borderline signal doesn't chatter).
 */
class VoiceAlertPolicy(private val config: VoiceAlertConfig = VoiceAlertConfig()) {

    fun next(state: VoiceAlertState, live: LiveTracking): Pair<VoiceAlertState, VoiceAlert?> {
        val fix = live.fix
        val now = fix?.sample?.timestampMillis
        val level = fix?.let { levelFor(abs(it.position.offsetMeters), state.level) } ?: state.level
        val gpsAlert = gpsAlert(state.gpsWeak, live)

        val alert = when {
            !config.enabled -> null
            else -> phaseAlert(state.phase, live.phase)
                ?: gpsAlert
                ?: fix?.takeIf { live.phase == TrackingPhase.ON_COURSE }
                    ?.let { deviationAlert(state, level, it.position.offsetMeters, it.sample.timestampMillis) }
        }

        val newState = VoiceAlertState(
            phase = live.phase,
            level = level,
            lastAlertAtMillis = if (alert != null && now != null) now else state.lastAlertAtMillis,
            gpsWeak = when (gpsAlert) {
                VoiceAlert.GpsWeak -> true
                VoiceAlert.GpsRecovered -> false
                else -> state.gpsWeak
            },
        )
        return newState to alert
    }

    private fun gpsAlert(wasWeak: Boolean, live: LiveTracking): VoiceAlert? {
        val quality = live.gps.quality
        return when {
            live.phase == TrackingPhase.FINISHED -> null
            !wasWeak && live.gps.isWeak -> VoiceAlert.GpsWeak
            wasWeak && (quality == GpsQuality.GOOD || quality == GpsQuality.FAIR) -> VoiceAlert.GpsRecovered
            else -> null
        }
    }

    private fun phaseAlert(previous: TrackingPhase?, current: TrackingPhase): VoiceAlert? = when {
        previous == TrackingPhase.APPROACHING_START && current == TrackingPhase.ON_COURSE -> VoiceAlert.StartReached
        previous == TrackingPhase.ON_COURSE && current == TrackingPhase.FINISHED -> VoiceAlert.FinishReached
        else -> null
    }

    private fun deviationAlert(state: VoiceAlertState, level: Int, offsetMeters: Double, now: Long): VoiceAlert? =
        when {
            level > state.level || level > 0 && isRepeatDue(state, now) -> offLine(offsetMeters)
            level == 0 && state.level > 0 -> VoiceAlert.BackOnLine
            else -> null
        }

    private fun isRepeatDue(state: VoiceAlertState, now: Long): Boolean {
        val last = state.lastAlertAtMillis ?: return true
        return config.repeatIntervalMillis > 0 && now - last >= config.repeatIntervalMillis
    }

    /** Thresholds exceeded by [distance]; going down only once clearly back inside (hysteresis). */
    private fun levelFor(distance: Double, current: Int): Int {
        val raw = config.thresholdsMeters.count { distance > it }
        if (raw >= current) return raw
        val withMargin = config.thresholdsMeters.count { distance > it - config.hysteresisMeters }
        return minOf(current, withMargin)
    }

    private fun offLine(offsetMeters: Double) = VoiceAlert.OffLine(
        meters = (abs(offsetMeters) / config.announceStepMeters).roundToInt() * config.announceStepMeters,
        side = if (offsetMeters >= 0) LineSide.RIGHT else LineSide.LEFT,
    )
}
