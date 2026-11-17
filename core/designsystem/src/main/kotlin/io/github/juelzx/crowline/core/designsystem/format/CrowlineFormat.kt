package io.github.juelzx.crowline.core.designsystem.format

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import io.github.juelzx.crowline.core.designsystem.R
import io.github.juelzx.crowline.core.model.UnitSystem
import java.text.DateFormat
import java.util.Date
import kotlin.math.roundToInt

/** Units chosen in the settings; provided once at the app root. */
val LocalUnitSystem = staticCompositionLocalOf { UnitSystem.METRIC }

/**
 * A short distance split into number and unit, e.g. ("35", "m") or ("115", "ft"), for layouts
 * that set them in different sizes.
 */
data class DistanceParts(val value: String, val unit: String)

/** Route lengths and walked distances: "850 m" / "1,84 km", or "850 ft" / "1.14 mi". */
@Composable
@ReadOnlyComposable
fun formatDistance(meters: Double): String = when (LocalUnitSystem.current) {
    UnitSystem.METRIC -> if (meters < MetersPerKilometer) {
        stringResource(R.string.crowline_distance_meters, meters.roundToInt())
    } else {
        stringResource(R.string.crowline_distance_kilometers, meters / MetersPerKilometer)
    }
    UnitSystem.IMPERIAL -> if (meters < FeetUpToMeters) {
        stringResource(R.string.crowline_distance_feet, UnitSystem.IMPERIAL.shortDistance(meters))
    } else {
        stringResource(R.string.crowline_distance_miles, meters / UnitSystem.METERS_PER_MILE)
    }
}

/** Deviations, radii and GPS accuracy: always "35 m" or "115 ft", never km or miles. */
@Composable
@ReadOnlyComposable
fun formatShortDistance(meters: Double): String {
    val parts = shortDistanceParts(meters)
    return stringResource(R.string.crowline_distance_short, parts.value, parts.unit)
}

@Composable
@ReadOnlyComposable
fun shortDistanceParts(meters: Double): DistanceParts = when (LocalUnitSystem.current) {
    UnitSystem.METRIC -> DistanceParts(meters.roundToInt().toString(), stringResource(R.string.crowline_unit_meters))
    UnitSystem.IMPERIAL -> DistanceParts(
        UnitSystem.IMPERIAL.shortDistance(meters).toString(),
        stringResource(R.string.crowline_unit_feet),
    )
}

/** "24:51" below one hour, "1:24:51" above. */
@Composable
@ReadOnlyComposable
fun formatDuration(millis: Long): String {
    val totalSeconds = millis / MillisPerSecond
    val hours = totalSeconds / SecondsPerHour
    val minutes = totalSeconds % SecondsPerHour / SecondsPerMinute
    val seconds = totalSeconds % SecondsPerMinute
    return if (hours > 0) {
        stringResource(R.string.crowline_duration_hours, hours, minutes, seconds)
    } else {
        stringResource(R.string.crowline_duration_minutes, minutes, seconds)
    }
}

/** Medium date in the app language, e.g. "17.11.2026" / "Nov 17, 2026". */
@Composable
fun formatDate(epochMillis: Long): String {
    val locale = LocalConfiguration.current.locales[0]
    return remember(epochMillis, locale) {
        DateFormat.getDateInstance(DateFormat.MEDIUM, locale).format(Date(epochMillis))
    }
}

private const val MetersPerKilometer = 1_000.0

/** Below a tenth of a mile, feet read better than "0.06 mi". */
private const val FeetUpToMeters = UnitSystem.METERS_PER_MILE / 10
private const val SecondsPerMinute = 60L
private const val SecondsPerHour = 3_600L
private const val MillisPerSecond = 1_000L
