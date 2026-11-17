package io.github.juelzx.crowline.feature.mission

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.juelzx.crowline.core.designsystem.theme.CrowlineFonts
import io.github.juelzx.crowline.core.designsystem.format.formatDistance
import io.github.juelzx.crowline.core.designsystem.format.formatShortDistance
import io.github.juelzx.crowline.core.designsystem.format.shortDistanceParts
import io.github.juelzx.crowline.core.domain.tracking.TrackingConfig
import io.github.juelzx.crowline.core.domain.tracking.TrackingPhase
import io.github.juelzx.crowline.core.model.MissionStatus
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * The big live readout: offset from the line, distance to A, or a status message.
 * [header] (status pill and GPS) sits next to the number to save a row.
 */
@Composable
internal fun Readout(uiState: MissionUiState, header: @Composable () -> Unit) {
    val live = uiState.live
    val fix = live?.fix
    when {
        live == null -> IdleReadout(uiState, header)
        fix == null -> MessageReadout(stringResource(R.string.feature_mission_waiting_for_gps), null, header)
        live.phase == TrackingPhase.APPROACHING_START -> NumberReadout(
            meters = fix.distanceToStartMeters,
            title = stringResource(R.string.feature_mission_to_start_label),
            hint = null,
            header = header,
        )
        live.phase == TrackingPhase.FINISHED ->
            MessageReadout(stringResource(R.string.feature_mission_finished), null, header)
        else -> {
            val offset = fix.position.offsetMeters
            val onLine = abs(offset) < OnLineToleranceMeters
            NumberReadout(
                meters = abs(offset),
                title = stringResource(
                    when {
                        onLine -> R.string.feature_mission_on_line
                        offset > 0 -> R.string.feature_mission_side_right
                        else -> R.string.feature_mission_side_left
                    },
                ),
                hint = stringResource(
                    when {
                        onLine -> R.string.feature_mission_hold_course
                        offset > 0 -> R.string.feature_mission_correct_left
                        else -> R.string.feature_mission_correct_right
                    },
                ),
                header = header,
            )
        }
    }
}

/** Readout while no tracking session runs for this mission. */
@Composable
private fun IdleReadout(uiState: MissionUiState, header: @Composable () -> Unit) {
    val (title, hint) = when (uiState.mission?.status) {
        MissionStatus.FINISHED -> stringResource(R.string.feature_mission_finished) to stringResource(
            R.string.feature_mission_finished_hint,
            formatDistance(uiState.score.walkedMeters),
            formatShortDistance(uiState.score.maxDeviationMeters),
        )
        MissionStatus.ABORTED ->
            stringResource(R.string.feature_mission_status_aborted) to
                stringResource(R.string.feature_mission_aborted_hint)
        MissionStatus.PLANNED, null -> stringResource(R.string.feature_mission_planned_title) to stringResource(
            R.string.feature_mission_planned_hint,
            formatShortDistance(TrackingConfig().startRadiusMeters),
        )
        MissionStatus.ACTIVE, MissionStatus.PAUSED ->
            stringResource(R.string.feature_mission_status_paused) to
                stringResource(R.string.feature_mission_paused_hint)
    }
    MessageReadout(title, hint, header)
}

@Composable
private fun NumberReadout(meters: Double, title: String, hint: String?, header: @Composable () -> Unit) {
    val distance = shortDistanceParts(meters)
    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = distance.value,
                fontSize = NumberSize,
                fontFamily = CrowlineFonts.Display,
                lineHeight = NumberSize,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = distance.unit,
                fontSize = UnitSize,
                fontFamily = CrowlineFonts.Display,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 3.dp, bottom = 6.dp),
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.padding(bottom = 6.dp)) {
            header()
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            hint?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun MessageReadout(title: String, hint: String?, header: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        header()
        Text(text = title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        hint?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private val NumberSize = 64.sp
private val UnitSize = 24.sp
