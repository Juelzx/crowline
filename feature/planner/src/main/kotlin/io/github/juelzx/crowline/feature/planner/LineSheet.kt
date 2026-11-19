package io.github.juelzx.crowline.feature.planner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.juelzx.crowline.core.designsystem.format.formatDistance
import io.github.juelzx.crowline.core.designsystem.format.formatShortDistance
import io.github.juelzx.crowline.core.designsystem.icon.CrowlineIcons
import io.github.juelzx.crowline.core.domain.tracking.TrackingConfig
import io.github.juelzx.crowline.core.model.GeoPoint
import kotlin.math.roundToInt

/** Bottom sheet shown once A and B are set: name, place, line stats and the start button. */
@Composable
internal fun LineSheet(
    uiState: PlannerUiState,
    onAction: (PlannerAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        shadowElevation = 12.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 24.dp),
        ) {
            OutlinedTextField(
                value = uiState.name,
                onValueChange = { onAction(PlannerAction.NameChanged(it)) },
                label = { Text(stringResource(R.string.feature_planner_name_label)) },
                placeholder = { Text(stringResource(R.string.feature_planner_name_placeholder)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            uiState.start?.let { start -> PlaceRow(place = uiState.place, start = start) }
            uiState.line?.let { line -> LineStats(line) }
            SheetButtons(uiState = uiState, onAction = onAction)
        }
    }
}

@Composable
private fun PlaceRow(place: PlaceLabelState?, start: GeoPoint, modifier: Modifier = Modifier) {
    val text = when (place) {
        null, PlaceLabelState.Loading -> stringResource(R.string.feature_planner_place_loading)
        is PlaceLabelState.Resolved -> place.label
            ?.let { stringResource(R.string.feature_planner_place_auto, it) }
            ?: stringResource(R.string.feature_planner_place_open_terrain, formatCoordinates(start))
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier,
    ) {
        Icon(
            painter = painterResource(CrowlineIcons.Place),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun LineStats(line: LineSummary, modifier: Modifier = Modifier) {
    val compass = stringArrayResource(R.array.feature_planner_compass_points)
    val radiusMeters = TrackingConfig().finishRadiusMeters
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier.fillMaxWidth()) {
        StatTile(
            label = stringResource(R.string.feature_planner_length),
            value = formatDistance(line.lengthMeters),
            modifier = Modifier.weight(1f),
        )
        StatTile(
            label = stringResource(R.string.feature_planner_bearing),
            value = stringResource(
                R.string.feature_planner_bearing_value,
                line.bearingDegrees.roundToInt() % FullCircle,
                compass[compassIndex(line.bearingDegrees, compass.size)],
            ),
            modifier = Modifier.weight(1f),
        )
        StatTile(
            label = stringResource(R.string.feature_planner_radius),
            value = formatShortDistance(radiusMeters),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(text = value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** Discard (icon only, so the labels of the other two fit on one line), save and start. */
@Composable
private fun SheetButtons(uiState: PlannerUiState, onAction: (PlannerAction) -> Unit, modifier: Modifier = Modifier) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier) {
        OutlinedIconButton(
            onClick = { onAction(PlannerAction.ResetLine) },
            enabled = !uiState.isBusy,
            modifier = Modifier.size(52.dp),
        ) {
            Icon(
                painter = painterResource(CrowlineIcons.Close),
                contentDescription = stringResource(R.string.feature_planner_reset),
            )
        }
        SaveButton(
            uiState = uiState,
            onClick = { onAction(PlannerAction.SaveRoute) },
            modifier = Modifier
                .weight(1.1f)
                .height(52.dp),
        )
        Button(
            onClick = { onAction(PlannerAction.StartMission) },
            enabled = !uiState.isBusy,
            contentPadding = CompactButtonPadding,
            modifier = Modifier
                .weight(1.4f)
                .height(52.dp),
        ) {
            if (uiState.isCreatingMission) {
                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
            } else {
                Icon(
                    painter = painterResource(CrowlineIcons.Play),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.feature_planner_start_mission), fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** Shows "saved" once nothing is left to save; renaming a saved route makes it savable again. */
@Composable
private fun SaveButton(uiState: PlannerUiState, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(
        onClick = onClick,
        enabled = uiState.canSave,
        contentPadding = CompactButtonPadding,
        modifier = modifier,
    ) {
        if (uiState.isSaving) {
            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
        } else {
            Icon(
                painter = painterResource(if (uiState.isSaved) CrowlineIcons.Check else CrowlineIcons.Bookmark),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = stringResource(
                    if (uiState.isSaved) R.string.feature_planner_saved else R.string.feature_planner_save,
                ),
                maxLines = 1,
            )
        }
    }
}

private val CompactButtonPadding = PaddingValues(horizontal = 12.dp)
