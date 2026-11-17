package io.github.juelzx.crowline.core.domain.tracking

enum class GpsQuality {
    /** No fix yet in this session. */
    SEARCHING,

    GOOD,

    FAIR,

    /** Imprecise; above [TrackingConfig.maxAccuracyMeters] fixes are not scored at all. */
    POOR,

    /** No fix for [TrackingConfig.signalLostAfterMillis]. */
    LOST,
}

/**
 * How trustworthy the current position is.
 *
 * @property accuracyMeters accuracy of the latest fix (68 % radius as reported by Android);
 *   `null` while searching or after the signal was lost.
 * @property isScored whether fixes of this quality count towards the score.
 */
data class GpsSignal(
    val quality: GpsQuality,
    val accuracyMeters: Float? = null,
    val isScored: Boolean = quality == GpsQuality.GOOD || quality == GpsQuality.FAIR,
) {
    /** Weak enough to warn about: scoring is paused or the signal is gone. */
    val isWeak: Boolean get() = quality == GpsQuality.LOST || (quality == GpsQuality.POOR && !isScored)

    companion object {
        val Searching = GpsSignal(GpsQuality.SEARCHING)
        val Lost = GpsSignal(GpsQuality.LOST)

        fun of(accuracyMeters: Float, config: TrackingConfig = TrackingConfig()): GpsSignal = GpsSignal(
            quality = when {
                accuracyMeters <= config.goodAccuracyMeters -> GpsQuality.GOOD
                accuracyMeters <= config.fairAccuracyMeters -> GpsQuality.FAIR
                else -> GpsQuality.POOR
            },
            accuracyMeters = accuracyMeters,
            isScored = accuracyMeters <= config.maxAccuracyMeters,
        )
    }
}
