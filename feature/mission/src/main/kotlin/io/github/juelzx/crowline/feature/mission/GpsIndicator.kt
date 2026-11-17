package io.github.juelzx.crowline.feature.mission

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.juelzx.crowline.core.designsystem.format.formatShortDistance
import io.github.juelzx.crowline.core.designsystem.theme.DeviationColors
import io.github.juelzx.crowline.core.domain.tracking.GpsQuality
import io.github.juelzx.crowline.core.domain.tracking.GpsSignal

/** Three signal bars plus the accuracy, e.g. "▂▄▆ ±4 m"; struck through when the signal is lost. */
@Composable
internal fun GpsIndicator(gps: GpsSignal, modifier: Modifier = Modifier) {
    val (filled, color) = when (gps.quality) {
        GpsQuality.GOOD -> Bars to DeviationColors.forBand(0).container
        GpsQuality.FAIR -> Bars - 1 to DeviationColors.forBand(1).container
        GpsQuality.POOR -> 1 to DeviationColors.forBand(PoorBand).container
        GpsQuality.SEARCHING, GpsQuality.LOST -> 0 to MaterialTheme.colorScheme.onSurfaceVariant
    }
    val empty = MaterialTheme.colorScheme.surfaceContainerHigh
    val slash = MaterialTheme.colorScheme.onSurfaceVariant
    val accuracy = gps.accuracyMeters?.let { formatShortDistance(it.toDouble()) }
    val description = stringResource(
        R.string.feature_mission_gps_description,
        stringResource(gps.quality.label()),
        accuracy?.let { stringResource(R.string.feature_mission_gps_accuracy, it) } ?: "",
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
    ) {
        Canvas(modifier = Modifier.size(width = 16.dp, height = 12.dp)) {
            val gap = 2.dp.toPx()
            val barWidth = (size.width - gap * (Bars - 1)) / Bars
            repeat(Bars) { index ->
                val barHeight = size.height * (index + 1) / Bars
                drawRoundRect(
                    color = if (index < filled) color else empty,
                    topLeft = Offset(index * (barWidth + gap), size.height - barHeight),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(1.dp.toPx()),
                )
            }
            if (gps.quality == GpsQuality.LOST) {
                drawLine(slash, Offset(0f, 0f), Offset(size.width, size.height), 1.5.dp.toPx(), StrokeCap.Round)
            }
        }
        accuracy?.let {
            Text(
                text = stringResource(R.string.feature_mission_gps_accuracy_short, it),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

/** Warning strip shown while scoring is paused by a weak or lost signal. */
@Composable
internal fun GpsWarningBanner(gps: GpsSignal, modifier: Modifier = Modifier) {
    val text = if (gps.quality == GpsQuality.LOST) {
        stringResource(R.string.feature_mission_gps_lost_banner)
    } else {
        val accuracy = formatShortDistance(gps.accuracyMeters?.toDouble() ?: 0.0)
        stringResource(R.string.feature_mission_gps_weak_banner, accuracy)
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        shadowElevation = 4.dp,
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            GpsIndicator(gps.copy(accuracyMeters = null))
            Text(text = text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        }
    }
}

private fun GpsQuality.label(): Int = when (this) {
    GpsQuality.SEARCHING -> R.string.feature_mission_gps_searching
    GpsQuality.GOOD -> R.string.feature_mission_gps_good
    GpsQuality.FAIR -> R.string.feature_mission_gps_fair
    GpsQuality.POOR -> R.string.feature_mission_gps_poor
    GpsQuality.LOST -> R.string.feature_mission_gps_lost
}

private const val Bars = 3

/** Index of the red deviation band color, reused for a poor signal. */
private const val PoorBand = 3

