package io.github.juelzx.crowline.feature.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.juelzx.crowline.core.designsystem.theme.CrowlineFonts
import io.github.juelzx.crowline.core.designsystem.format.formatDuration
import io.github.juelzx.crowline.core.designsystem.format.formatShortDistance
import io.github.juelzx.crowline.core.designsystem.theme.DeviationColors
import io.github.juelzx.crowline.core.domain.usecase.MissionProgress
import io.github.juelzx.crowline.core.map.CameraFocus
import io.github.juelzx.crowline.core.map.CrowlineMap
import io.github.juelzx.crowline.core.model.DeviationBand
import io.github.juelzx.crowline.core.model.MissionScore
import kotlin.math.roundToInt

/** Map preview of line and track, with the headline number below. */
@Composable
internal fun ScoreCard(progress: MissionProgress) {
    val route = progress.route
    val focus = remember(route.id) { CameraFocus.Bounds(listOf(route.start, route.end), requestId = 0) }
    val hasScore = progress.score.walkedMeters > 0
    Surface(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
        Column {
            CrowlineMap(
                start = route.start,
                end = route.end,
                track = progress.track,
                cameraFocus = focus,
                interactive = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp),
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.padding(18.dp),
            ) {
                Text(
                    text = if (hasScore) {
                        stringResource(
                            R.string.feature_history_percent,
                            (progress.score.shareWithin(DeviationBand.WITHIN_25) * Percent).roundToInt(),
                        )
                    } else {
                        stringResource(R.string.feature_history_no_value)
                    },
                    fontSize = 52.sp,
                    fontFamily = CrowlineFonts.Display,
                    lineHeight = 52.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = if (hasScore) {
                        stringResource(
                            R.string.feature_history_hero_hint,
                            formatShortDistance(DeviationBand.WITHIN_25.maxMeters.toDouble()),
                        )
                    } else {
                        stringResource(R.string.feature_history_hero_empty)
                    },
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }
}

@Composable
internal fun BandsCard(score: MissionScore) {
    Surface(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(18.dp)) {
            Text(
                text = stringResource(R.string.feature_history_bands).uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            DeviationBand.entries.forEachIndexed { index, band ->
                val share = score.shareWithin(band)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(
                            R.string.feature_history_band_label,
                            formatShortDistance(band.maxMeters.toDouble()),
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.width(64.dp),
                    )
                    Meter(
                        fraction = share.toFloat(),
                        color = DeviationColors.forBand(index).container,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = stringResource(R.string.feature_history_percent, (share * Percent).roundToInt()),
                        style = MaterialTheme.typography.labelLarge,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(48.dp),
                    )
                }
            }
        }
    }
}

@Composable
internal fun StatsRow(progress: MissionProgress) {
    val score = progress.score
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StatTile(
            label = stringResource(R.string.feature_history_stat_max),
            value = formatShortDistance(score.maxDeviationMeters),
            modifier = Modifier.weight(1f),
        )
        StatTile(
            label = stringResource(R.string.feature_history_stat_average),
            value = formatShortDistance(score.averageDeviationMeters),
            modifier = Modifier.weight(1f),
        )
        StatTile(
            label = stringResource(R.string.feature_history_stat_duration),
            value = formatDuration(progress.movingMillis),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(16.dp), modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(text = value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun Meter(fraction: Float, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .height(10.dp)
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(10.dp)
                .clip(RoundedCornerShape(50))
                .background(color),
        )
    }
}
