package io.github.juelzx.crowline.core.model

import kotlin.math.roundToInt

/** How distances are shown and spoken. Scoring always works in meters internally. */
enum class UnitSystem {
    /** Meters and kilometers. */
    METRIC,

    /** Feet and miles. */
    IMPERIAL,
    ;

    /** A short distance (deviation, radius, accuracy) in this system's small unit: meters or feet. */
    fun shortDistance(meters: Double): Int =
        (if (this == IMPERIAL) meters * FEET_PER_METER else meters).roundToInt()

    companion object {
        const val FEET_PER_METER = 3.28084
        const val METERS_PER_MILE = 1_609.344
    }
}
