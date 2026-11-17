package io.github.juelzx.crowline.feature.mission

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.juelzx.crowline.core.designsystem.theme.CrowlineTheme
import io.github.juelzx.crowline.core.domain.tracking.LiveTracking
import io.github.juelzx.crowline.core.domain.tracking.TrackingPhase
import io.github.juelzx.crowline.core.model.Mission
import io.github.juelzx.crowline.core.model.MissionStatus
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
internal fun MissionRoute(
    missionId: Long,
    viewModel: MissionViewModel = hiltViewModel<MissionViewModel, MissionViewModel.Factory>(
        creationCallback = { factory -> factory.create(missionId) },
    ),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var permissionDenied by rememberSaveable { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        permissionDenied = result[Manifest.permission.ACCESS_FINE_LOCATION] != true
        if (!permissionDenied) viewModel.onAction(MissionAction.Start)
    }

    MissionScreen(
        uiState = uiState,
        permissionDenied = permissionDenied,
        onStart = {
            if (context.hasFineLocation()) {
                viewModel.onAction(MissionAction.Start)
            } else {
                permissionLauncher.launch(trackingPermissions())
            }
        },
        onPause = { viewModel.onAction(MissionAction.Pause) },
        onAbort = { viewModel.onAction(MissionAction.Abort) },
    )
}

@Composable
internal fun MissionScreen(
    uiState: MissionUiState,
    permissionDenied: Boolean,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onAbort: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val mission = uiState.mission
        when {
            uiState.isLoading -> CircularProgressIndicator()
            mission == null -> Text(stringResource(R.string.feature_mission_not_found))
            else -> {
                Text(text = stringResource(mission.status.label()), style = MaterialTheme.typography.titleMedium)
                uiState.live?.let { LiveTrackingInfo(it) }
                if (permissionDenied) {
                    Text(
                        text = stringResource(R.string.feature_mission_permission_needed),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                MissionControls(uiState, mission, onStart, onPause, onAbort)
            }
        }
    }
}

@Composable
private fun LiveTrackingInfo(live: LiveTracking) {
    val fix = live.fix
    if (fix == null) {
        Text(stringResource(R.string.feature_mission_waiting_for_gps))
        return
    }
    when (live.phase) {
        TrackingPhase.APPROACHING_START -> Text(
            text = stringResource(R.string.feature_mission_to_start, fix.distanceToStartMeters.roundToInt()),
            style = MaterialTheme.typography.headlineSmall,
        )
        TrackingPhase.ON_COURSE -> {
            val offset = fix.position.offsetMeters
            Text(
                text = stringResource(R.string.feature_mission_offset_meters, abs(offset).roundToInt()),
                style = MaterialTheme.typography.displayLarge,
            )
            Text(
                stringResource(
                    if (offset >= 0) R.string.feature_mission_side_right else R.string.feature_mission_side_left,
                ),
            )
            Text(
                stringResource(
                    R.string.feature_mission_progress,
                    (fix.position.alongTrackFraction.coerceIn(0.0, 1.0) * PERCENT).roundToInt(),
                ),
            )
        }
        TrackingPhase.FINISHED -> Text(
            text = stringResource(R.string.feature_mission_finished),
            style = MaterialTheme.typography.headlineSmall,
        )
    }
}

@Composable
private fun MissionControls(
    uiState: MissionUiState,
    mission: Mission,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onAbort: () -> Unit,
) {
    if (uiState.canStart) {
        val label = if (mission.status == MissionStatus.PLANNED) {
            R.string.feature_mission_start
        } else {
            R.string.feature_mission_resume
        }
        Button(onClick = onStart, modifier = Modifier.fillMaxWidth()) { Text(stringResource(label)) }
    }
    if (uiState.canPause) {
        Button(onClick = onPause, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.feature_mission_pause))
        }
    }
    if (uiState.canAbort) {
        OutlinedButton(onClick = onAbort, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.feature_mission_abort))
        }
    }
}

private fun MissionStatus.label(): Int = when (this) {
    MissionStatus.PLANNED -> R.string.feature_mission_status_planned
    MissionStatus.ACTIVE -> R.string.feature_mission_status_active
    MissionStatus.PAUSED -> R.string.feature_mission_status_paused
    MissionStatus.FINISHED -> R.string.feature_mission_status_finished
    MissionStatus.ABORTED -> R.string.feature_mission_status_aborted
}

private fun Context.hasFineLocation(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED

/** Fine location is required for scoring; notifications only make the live values visible. */
private fun trackingPermissions(): Array<String> = buildList {
    add(Manifest.permission.ACCESS_FINE_LOCATION)
    add(Manifest.permission.ACCESS_COARSE_LOCATION)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
}.toTypedArray()

private const val PERCENT = 100

@Preview(showBackground = true)
@Composable
private fun MissionScreenPreview() {
    CrowlineTheme {
        MissionScreen(
            uiState = MissionUiState(
                isLoading = false,
                mission = Mission(id = 1, routeId = 1, status = MissionStatus.PLANNED, createdAtMillis = 0),
            ),
            permissionDenied = false,
            onStart = {},
            onPause = {},
            onAbort = {},
        )
    }
}
