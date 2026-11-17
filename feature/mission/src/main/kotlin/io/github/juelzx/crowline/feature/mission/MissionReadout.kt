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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.juelzx.crowline.core.domain.tracking.TrackingConfig
import io.github.juelzx.crowline.core.domain.tracking.TrackingPhase
import io.github.juelzx.crowline.core.model.MissionStatus
import kotlin.math.abs
import kotlin.math.roundToInt

/** The big live readout: offset from the line, distance to A, or a status message. */
@Composable
internal fun Readout(uiState: MissionUiState) {
    val live = uiState.live
    val fix = live?.fix
    when {
        live == null -> IdleReadout(uiState)
        fix == null -> MessageReadout(title = stringResource(R.string.feature_mission_waiting_for_gps), hint = null)
        live.phase == TrackingPhase.APPROACHING_START -> NumberReadout(
            meters = fix.distanceToStartMeters,
            title = stringResource(R.string.feature_mission_to_start_label),
            hint = null,
        )
        live.phase == TrackingPhase.FINISHED -> MessageReadout(
            title = stringResource(R.string.feature_mission_finished),
            hint = null,
        )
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
            )
        }
    }
}

/** Readout while no tracking session runs for this mission. */
@Composable
private fun IdleReadout(uiState: MissionUiState) {
    when (uiState.mission?.status) {
        MissionStatus.FINISHED -> MessageReadout(
            title = stringResource(R.string.feature_mission_finished),
            hint = stringResource(
                R.string.feature_mission_finished_hint,
                formatDistance(uiState.score.walkedMeters),
                uiState.score.maxDeviationMeters.roundToInt(),
            ),
        )
        MissionStatus.ABORTED -> MessageReadout(
            title = stringResource(R.string.feature_mission_status_aborted),
            hint = stringResource(R.string.feature_mission_aborted_hint),
        )
        MissionStatus.PLANNED, null -> MessageReadout(
            title = stringResource(R.string.feature_mission_planned_title),
            hint = stringResource(
                R.string.feature_mission_planned_hint,
                TrackingConfig().startRadiusMeters.roundToInt(),
            ),
        )
        MissionStatus.ACTIVE, MissionStatus.PAUSED -> MessageReadout(
            title = stringResource(R.string.feature_mission_status_paused),
            hint = stringResource(R.string.feature_mission_paused_hint),
        )
    }
}

@Composable
private fun NumberReadout(meters: Double, title: String, hint: String?) {
    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = meters.roundToInt().toString(),
                fontSize = 80.sp,
                lineHeight = 80.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = stringResource(R.string.feature_mission_unit_meters),
                fontSize = 28.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
            )
        }
        Column(modifier = Modifier.padding(bottom = 10.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            hint?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun MessageReadout(title: String, hint: String?) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
        hint?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

