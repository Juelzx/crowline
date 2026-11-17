package io.github.juelzx.crowline.feature.mission

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.juelzx.crowline.core.designsystem.icon.CrowlineIcons
import io.github.juelzx.crowline.core.designsystem.theme.DeviationColors
import io.github.juelzx.crowline.core.domain.geo.StraightLine
import io.github.juelzx.crowline.core.domain.tracking.TrackingPhase
import io.github.juelzx.crowline.core.model.DeviationBand
import io.github.juelzx.crowline.core.model.MissionStatus
import kotlin.math.roundToInt

/** Bottom panel of the mission screen: status, big live readout, progress, live score and controls. */
@Composable
internal fun MissionPanel(
    uiState: MissionUiState,
    line: StraightLine,
    permissionDenied: Boolean,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onAbort: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        shadowElevation = 12.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 24.dp),
        ) {
            StatusRow(uiState)
            Readout(uiState)
            ProgressSection(uiState, line)
            LiveScore(uiState)
            if (permissionDenied) {
                Text(
                    text = stringResource(R.string.feature_mission_permission_needed),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            MissionControls(uiState, onStart, onPause, onAbort, onDone)
        }
    }
}

@Composable
private fun StatusRow(uiState: MissionUiState) {
    val live = uiState.live
    val fix = live?.fix
    val neutral = MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurface
    val (label, colors) = when {
        live == null -> {
            val status = uiState.mission?.status ?: MissionStatus.PLANNED
            val finished = DeviationColors.forBand(0)
            stringResource(status.label()) to
                if (status == MissionStatus.FINISHED) finished.container to finished.content else neutral
        }
        fix == null -> stringResource(R.string.feature_mission_pill_searching_gps) to neutral
        live.phase == TrackingPhase.APPROACHING_START ->
            stringResource(R.string.feature_mission_pill_approaching) to neutral
        live.phase == TrackingPhase.FINISHED -> {
            val finished = DeviationColors.forBand(0)
            stringResource(R.string.feature_mission_status_finished) to (finished.container to finished.content)
        }
        else -> {
            val index = bandIndexOf(fix.position.offsetMeters)
            val band = DeviationColors.forBand(index)
            val text = DeviationBand.entries.getOrNull(index)
                ?.let { stringResource(R.string.feature_mission_pill_band, it.maxMeters) }
                ?: stringResource(R.string.feature_mission_pill_outside, DeviationBand.entries.last().maxMeters)
            text to (band.container to band.content)
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = colors.second,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(colors.first)
                .padding(horizontal = 12.dp, vertical = 6.dp),
        )
        Spacer(Modifier.weight(1f))
        fix?.let {
            Text(
                text = stringResource(R.string.feature_mission_gps_accuracy, it.sample.accuracyMeters.roundToInt()),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ProgressSection(uiState: MissionUiState, line: StraightLine) {
    val fraction = uiState.progressFraction(line)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Meter(fraction = fraction.toFloat(), color = MaterialTheme.colorScheme.primary, height = 8)
        Row {
            Text(
                text = stringResource(
                    R.string.feature_mission_progress_walked,
                    formatDistance(line.lengthMeters * fraction),
                    formatDistance(line.lengthMeters),
                ),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(
                    R.string.feature_mission_progress_remaining,
                    formatDistance(line.lengthMeters * (1 - fraction)),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LiveScore(uiState: MissionUiState) {
    val hasScore = uiState.score.walkedMeters > 0
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = stringResource(R.string.feature_mission_live_score).uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DeviationBand.entries.forEachIndexed { index, band ->
                val share = uiState.score.shareWithin(band)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (hasScore) {
                            stringResource(R.string.feature_mission_percent, (share * Percent).roundToInt())
                        } else {
                            stringResource(R.string.feature_mission_no_value)
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Meter(fraction = share.toFloat(), color = DeviationColors.forBand(index).container, height = 6)
                    Text(
                        text = stringResource(R.string.feature_mission_band_label, band.maxMeters),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun Meter(fraction: Float, color: Color, height: Int) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height.dp)
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .fillMaxHeight()
                .clip(RoundedCornerShape(50))
                .background(color),
        )
    }
}

@Composable
private fun MissionControls(
    uiState: MissionUiState,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onAbort: () -> Unit,
    onDone: () -> Unit,
) {
    val buttonModifier = Modifier.height(56.dp)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        when {
            uiState.canPause -> Button(
                onClick = onPause,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                ),
                modifier = buttonModifier.weight(2f),
            ) {
                ButtonContent(CrowlineIcons.Pause, stringResource(R.string.feature_mission_pause))
            }
            uiState.canStart -> Button(onClick = onStart, modifier = buttonModifier.weight(2f)) {
                val label = if (uiState.mission?.status == MissionStatus.PLANNED) {
                    R.string.feature_mission_start
                } else {
                    R.string.feature_mission_resume
                }
                ButtonContent(CrowlineIcons.Play, stringResource(label))
            }
            else -> Button(onClick = onDone, modifier = buttonModifier.weight(1f)) {
                Text(stringResource(R.string.feature_mission_done), fontWeight = FontWeight.Bold)
            }
        }
        if (uiState.canAbort) {
            OutlinedButton(onClick = onAbort, modifier = buttonModifier.weight(1f)) {
                Text(stringResource(R.string.feature_mission_abort), textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun ButtonContent(icon: Int, label: String) {
    Icon(painter = painterResource(icon), contentDescription = null, modifier = Modifier.size(18.dp))
    Spacer(Modifier.width(8.dp))
    Text(label, fontWeight = FontWeight.Bold)
}

private const val Percent = 100
