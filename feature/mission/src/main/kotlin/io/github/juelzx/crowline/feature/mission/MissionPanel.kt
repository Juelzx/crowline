package io.github.juelzx.crowline.feature.mission

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.ui.unit.dp
import io.github.juelzx.crowline.core.designsystem.format.formatDistance
import io.github.juelzx.crowline.core.designsystem.format.formatShortDistance
import io.github.juelzx.crowline.core.designsystem.icon.CrowlineIcons
import io.github.juelzx.crowline.core.designsystem.theme.DeviationColors
import io.github.juelzx.crowline.core.domain.geo.StraightLine
import io.github.juelzx.crowline.core.domain.tracking.TrackingPhase
import io.github.juelzx.crowline.core.model.DeviationBand
import io.github.juelzx.crowline.core.model.MissionStatus
import kotlin.math.roundToInt

/**
 * Bottom panel of the mission screen, kept compact so the map stays visible: live readout with
 * status, a one-line progress bar, the collapsible live score and the controls.
 */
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
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        shadowElevation = 12.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 16.dp),
        ) {
            Readout(uiState) { StatusLine(uiState) }
            ProgressLine(uiState, line)
            LiveScoreSection(uiState)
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

/** Status pill (band, phase or mission status) with the GPS signal next to it. */
@Composable
private fun StatusLine(uiState: MissionUiState) {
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
            val colors = DeviationColors.forBand(index)
            val withinBand = DeviationBand.entries.getOrNull(index)
            val text = if (withinBand != null) {
                stringResource(R.string.feature_mission_pill_band, formatShortDistance(withinBand.maxMeters.toDouble()))
            } else {
                stringResource(
                    R.string.feature_mission_pill_outside,
                    formatShortDistance(DeviationBand.entries.last().maxMeters.toDouble()),
                )
            }
            text to (colors.container to colors.content)
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = colors.second,
            maxLines = 1,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(colors.first)
                .padding(horizontal = 10.dp, vertical = 4.dp),
        )
        live?.let { GpsIndicator(it.gps) }
    }
}

/** Thin progress bar with "walked / total" next to it; the distance left is on the compass. */
@Composable
private fun ProgressLine(uiState: MissionUiState, line: StraightLine) {
    val fraction = uiState.progressFraction(line)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(modifier = Modifier.weight(1f)) {
            Meter(fraction = fraction.toFloat(), color = MaterialTheme.colorScheme.primary, height = 6)
        }
        Text(
            text = stringResource(
                R.string.feature_mission_progress_compact,
                formatDistance(line.lengthMeters * fraction),
                formatDistance(line.lengthMeters),
            ),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
internal fun Meter(fraction: Float, color: Color, height: Int) {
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
    // The main action takes the free width; "abort" keeps its natural width so it never wraps.
    val mainModifier = Modifier
        .height(ButtonHeight)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        when {
            uiState.canPause -> Button(
                onClick = onPause,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                ),
                modifier = mainModifier.weight(1f),
            ) {
                ButtonContent(CrowlineIcons.Pause, stringResource(R.string.feature_mission_pause))
            }
            uiState.canStart -> Button(onClick = onStart, modifier = mainModifier.weight(1f)) {
                val label = if (uiState.mission?.status == MissionStatus.PLANNED) {
                    R.string.feature_mission_start
                } else {
                    R.string.feature_mission_resume
                }
                ButtonContent(CrowlineIcons.Play, stringResource(label))
            }
            else -> Button(onClick = onDone, modifier = mainModifier.weight(1f)) {
                Text(stringResource(R.string.feature_mission_done), fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
        if (uiState.canAbort) {
            OutlinedButton(
                onClick = onAbort,
                contentPadding = PaddingValues(horizontal = 20.dp),
                modifier = Modifier.height(ButtonHeight),
            ) {
                Text(stringResource(R.string.feature_mission_abort), maxLines = 1, softWrap = false)
            }
        }
    }
}

@Composable
private fun ButtonContent(icon: Int, label: String) {
    Icon(painter = painterResource(icon), contentDescription = null, modifier = Modifier.size(18.dp))
    Spacer(Modifier.width(8.dp))
    Text(label, fontWeight = FontWeight.Bold, maxLines = 1)
}

private val ButtonHeight = 48.dp
