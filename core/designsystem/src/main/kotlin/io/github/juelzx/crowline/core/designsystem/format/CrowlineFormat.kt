package io.github.juelzx.crowline.core.designsystem.format

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import io.github.juelzx.crowline.core.designsystem.R
import java.text.DateFormat
import java.util.Date
import kotlin.math.roundToInt

// Shared, localized formatting. Metric only for now; imperial follows with the units setting.

private const val MetersPerKilometer = 1_000.0
private const val SecondsPerMinute = 60L
private const val SecondsPerHour = 3_600L
private const val MillisPerSecond = 1_000L

/** "850 m" below one kilometer, "1,84 km" above (decimal separator per locale). */
@Composable
fun formatDistance(meters: Double): String =
    if (meters < MetersPerKilometer) {
        stringResource(R.string.crowline_distance_meters, meters.roundToInt())
    } else {
        stringResource(R.string.crowline_distance_kilometers, meters / MetersPerKilometer)
    }

/** "24:51" below one hour, "1:24:51" above. */
@Composable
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
