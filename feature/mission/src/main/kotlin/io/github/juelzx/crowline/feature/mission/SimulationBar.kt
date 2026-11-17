package io.github.juelzx.crowline.feature.mission

import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.Settings
import android.util.Log
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.juelzx.crowline.core.domain.location.SimulationState

/**
 * Debug-only strip under the top bar to replay a fake walk. Hidden in release builds, where
 * [MissionUiState.canSimulate] is false.
 */
@Composable
internal fun SimulationBar(
    uiState: MissionUiState,
    onSimulate: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isOpen = uiState.canStart || uiState.canPause
    if (!uiState.canSimulate || (!isOpen && uiState.simulation == SimulationState.Idle)) return

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.inverseSurface,
        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
        shadowElevation = 4.dp,
        modifier = modifier,
    ) {
        when (uiState.simulation) {
            SimulationState.Idle -> BarRow(
                text = stringResource(R.string.feature_mission_simulate_hint),
                action = stringResource(R.string.feature_mission_simulate),
                onAction = onSimulate,
            )
            SimulationState.Running -> BarRow(
                text = stringResource(R.string.feature_mission_simulate_running),
                action = stringResource(R.string.feature_mission_simulate_stop),
                onAction = onStop,
            )
            SimulationState.NeedsMockLocationApp -> NeedsMockLocationApp(onRetry = onSimulate)
        }
    }
}

@Composable
private fun BarRow(text: String, action: String, onAction: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(start = 14.dp, end = 4.dp),
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
        TextButton(onClick = onAction) {
            Text(text = action, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun NeedsMockLocationApp(onRetry: () -> Unit) {
    val context = LocalContext.current
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 4.dp),
    ) {
        Text(
            text = stringResource(R.string.feature_mission_simulate_needs_mock),
            style = MaterialTheme.typography.bodyMedium,
        )
        Row(horizontalArrangement = Arrangement.End, modifier = Modifier) {
            TextButton(
                onClick = {
                    try {
                        context.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
                    } catch (e: ActivityNotFoundException) {
                        Log.w("SimulationBar", "Developer options not available", e)
                    }
                },
            ) {
                Text(
                    text = stringResource(R.string.feature_mission_open_developer_options),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            TextButton(onClick = onRetry) {
                Text(
                    text = stringResource(R.string.feature_mission_simulate_retry),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}
