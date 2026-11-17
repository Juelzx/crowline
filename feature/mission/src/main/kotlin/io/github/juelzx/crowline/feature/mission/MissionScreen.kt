package io.github.juelzx.crowline.feature.mission

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.juelzx.crowline.core.designsystem.icon.CrowlineIcons
import io.github.juelzx.crowline.core.designsystem.theme.CrowlineTheme
import io.github.juelzx.crowline.core.domain.geo.StraightLine
import io.github.juelzx.crowline.core.domain.tracking.TrackingPhase
import io.github.juelzx.crowline.core.map.CameraFocus
import io.github.juelzx.crowline.core.map.CrowlineMap
import io.github.juelzx.crowline.core.model.GeoPoint
import io.github.juelzx.crowline.core.model.Mission
import io.github.juelzx.crowline.core.model.MissionStatus
import io.github.juelzx.crowline.core.model.Route

@Composable
internal fun MissionRoute(
    missionId: Long,
    onBack: () -> Unit,
    onShowResult: () -> Unit,
    viewModel: MissionViewModel = hiltViewModel<MissionViewModel, MissionViewModel.Factory>(
        creationCallback = { factory -> factory.create(missionId) },
    ),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // Read only inside the compass, so heading changes don't recompose the whole screen.
    val magneticHeading = viewModel.magneticHeading.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var permissionDenied by rememberSaveable { mutableStateOf(false) }

    // Coming back from the app settings with the permission granted clears the warning.
    LifecycleResumeEffect(Unit) {
        if (context.hasFineLocation()) permissionDenied = false
        onPauseOrDispose { }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        // A declined notification permission must not block the walk; only location does.
        permissionDenied = !context.hasFineLocation()
        if (!permissionDenied) viewModel.onAction(MissionAction.Start)
    }

    // Location is usually granted already in the planner, so ask for whatever is still missing
    // (typically notifications) instead of skipping the request once location is there.
    val startTracking = {
        val missing = context.missingTrackingPermissions()
        if (missing.isEmpty()) {
            viewModel.onAction(MissionAction.Start)
        } else {
            permissionLauncher.launch(missing)
        }
    }

    // An aborted mission has nothing left to show: leave once the status is stored, not before,
    // so the write is never cancelled with this screen's ViewModel.
    var abortRequested by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(abortRequested, uiState.mission?.status) {
        if (abortRequested && uiState.mission?.status == MissionStatus.ABORTED) onBack()
    }

    MissionScreen(
        uiState = uiState,
        permissionDenied = permissionDenied,
        onStart = startTracking,
        onPause = { viewModel.onAction(MissionAction.Pause) },
        onAbort = {
            abortRequested = true
            viewModel.onAction(MissionAction.Abort)
        },
        onBack = onBack,
        onShowResult = onShowResult,
        onSimulate = {
            // A simulated walk is only useful while tracking, so start that as well.
            if (uiState.canStart) startTracking()
            viewModel.onAction(MissionAction.SimulateWalk)
        },
        onStopSimulation = { viewModel.onAction(MissionAction.StopSimulation) },
        magneticHeading = { magneticHeading.value },
    )
}

@Composable
internal fun MissionScreen(
    uiState: MissionUiState,
    permissionDenied: Boolean,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onAbort: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onSimulate: () -> Unit = {},
    onStopSimulation: () -> Unit = {},
    magneticHeading: () -> Double? = { null },
    onShowResult: () -> Unit = {},
) {
    val mission = uiState.mission
    val route = uiState.route
    when {
        uiState.isLoading -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        mission == null || route == null -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.feature_mission_not_found))
        }
        else -> MissionContent(
            uiState = uiState,
            route = route,
            permissionDenied = permissionDenied,
            onStart = onStart,
            onPause = onPause,
            onAbort = onAbort,
            onBack = onBack,
            onSimulate = onSimulate,
            onStopSimulation = onStopSimulation,
            magneticHeading = magneticHeading,
            onShowResult = onShowResult,
            modifier = modifier,
        )
    }
}

@Composable
private fun MissionContent(
    uiState: MissionUiState,
    route: Route,
    permissionDenied: Boolean,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onAbort: () -> Unit,
    onBack: () -> Unit,
    onSimulate: () -> Unit,
    onStopSimulation: () -> Unit,
    magneticHeading: () -> Double?,
    onShowResult: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val line = remember(route) { StraightLine(route.start, route.end) }
    var panelHeight by remember { mutableStateOf(0.dp) }
    var cameraRequests by remember { mutableLongStateOf(0L) }
    var cameraFocus by remember(route.id) {
        mutableStateOf<CameraFocus>(CameraFocus.Bounds(listOf(route.start, route.end), requestId = 0))
    }
    var confirmAbort by rememberSaveable { mutableStateOf(false) }
    val position = uiState.live?.fix?.sample?.point

    Box(modifier = modifier.fillMaxSize()) {
        CrowlineMap(
            start = route.start,
            end = route.end,
            userLocation = position,
            track = uiState.track,
            cameraFocus = cameraFocus,
            contentPadding = PaddingValues(top = TopBarHeight, bottom = panelHeight),
            modifier = Modifier.fillMaxSize(),
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            MissionTopBar(route = route, onBack = onBack)
            SimulationBar(uiState = uiState, onSimulate = onSimulate, onStop = onStopSimulation)
            SetupBanners(
                locationEnabled = uiState.locationEnabled,
                permissionDenied = permissionDenied,
            )
            uiState.live?.gps?.takeIf { it.isWeak && uiState.locationEnabled }?.let { GpsWarningBanner(it) }
        }

        val phase = uiState.live?.phase
        if (position != null && phase != null && phase != TrackingPhase.FINISHED) {
            val toStart = phase == TrackingPhase.APPROACHING_START
            CompassBadge(
                position = position,
                target = if (toStart) route.start else route.end,
                targetLabel = if (toStart) "A" else "B",
                magneticHeading = magneticHeading,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 16.dp, bottom = panelHeight + 16.dp),
            )
        }

        if (position != null) {
            SmallFloatingActionButton(
                onClick = {
                    cameraRequests++
                    cameraFocus = CameraFocus.Point(position, FollowZoom, cameraRequests)
                },
                containerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = panelHeight + 16.dp),
            ) {
                Icon(
                    painter = painterResource(CrowlineIcons.MyLocation),
                    contentDescription = stringResource(R.string.feature_mission_center_on_me),
                )
            }
        }

        MissionPanel(
            uiState = uiState,
            line = line,
            onStart = onStart,
            onPause = onPause,
            onAbort = { confirmAbort = true },
            onDone = onShowResult,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .onSizeChanged { size -> panelHeight = with(density) { size.height.toDp() } },
        )
    }

    if (confirmAbort) {
        AbortDialog(
            onConfirm = {
                confirmAbort = false
                onAbort()
            },
            onDismiss = { confirmAbort = false },
        )
    }
}

/**
 * Back button plus, only for lines the user named, a small dark name tag. Deliberately not a wide
 * white bar with a place name: that reads like a navigation search field, and this challenge is
 * about ignoring streets.
 */
@Composable
private fun MissionTopBar(route: Route, onBack: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Surface(shape = CircleShape, shadowElevation = 4.dp) {
            IconButton(onClick = onBack) {
                Icon(
                    painter = painterResource(CrowlineIcons.Back),
                    contentDescription = stringResource(R.string.feature_mission_back),
                )
            }
        }
        if (route.name.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                shadowElevation = 4.dp,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(start = 10.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
                ) {
                    Icon(
                        painter = painterResource(CrowlineIcons.Line),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = route.name,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun AbortDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.feature_mission_abort_title)) },
        text = { Text(stringResource(R.string.feature_mission_abort_text)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.feature_mission_abort_confirm), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.feature_mission_abort_dismiss)) }
        },
    )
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

/**
 * Permissions of [trackingPermissions] not granted yet. Android stops showing the dialog after a
 * permission was declined twice, so asking on every start does not nag.
 */
private fun Context.missingTrackingPermissions(): Array<String> = trackingPermissions()
    .filter { ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED }
    .toTypedArray()

/** Space the top bar covers on the map, so the line is never fitted underneath it. */
private val TopBarHeight = 76.dp
private const val FollowZoom = 17.0

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun MissionScreenPreview() {
    CrowlineTheme {
        MissionScreen(
            uiState = MissionUiState(
                isLoading = false,
                mission = Mission(id = 1, routeId = 1, status = MissionStatus.PLANNED, createdAtMillis = 0),
                route = Route(
                    id = 1,
                    name = "Sonntagslinie",
                    start = GeoPoint(51.16, 10.45),
                    end = GeoPoint(51.17, 10.47),
                    createdAtMillis = 0,
                    placeLabel = "Stadtpark → Alte Brücke",
                ),
            ),
            permissionDenied = false,
            onStart = {},
            onPause = {},
            onAbort = {},
            onBack = {},
        )
    }
}

