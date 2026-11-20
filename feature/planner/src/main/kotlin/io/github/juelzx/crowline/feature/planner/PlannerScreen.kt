package io.github.juelzx.crowline.feature.planner

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.juelzx.crowline.core.designsystem.component.ActionBanner
import io.github.juelzx.crowline.core.designsystem.component.BannerTone
import io.github.juelzx.crowline.core.designsystem.component.SystemSettings
import io.github.juelzx.crowline.core.designsystem.icon.CrowlineIcons
import io.github.juelzx.crowline.core.designsystem.theme.CrowlineTheme
import io.github.juelzx.crowline.core.map.CameraFocus
import io.github.juelzx.crowline.core.map.CrowlineMap
import io.github.juelzx.crowline.core.model.GeoPoint

/** Room the floating top bar takes from the map. */
private val TopBarInset = 72.dp

private val LocationPermissions = arrayOf(
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION,
)

@Composable
internal fun PlannerRoute(
    routeId: Long?,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onMissionCreated: (missionId: Long) -> Unit,
    viewModel: PlannerViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val locationEnabled by viewModel.locationEnabled.collectAsStateWithLifecycle()
    val runningMissionId by viewModel.runningMissionId.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        if (grants.values.any { it }) viewModel.onAction(PlannerAction.LocateMe)
    }
    val locateMe = {
        if (context.hasLocationPermission()) {
            viewModel.onAction(PlannerAction.LocateMe)
        } else {
            permissionLauncher.launch(LocationPermissions)
        }
    }

    // Once per screen instance, not again after configuration changes: show the saved route the
    // planner was opened with, or else center on the user.
    var initialFocusDone by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!initialFocusDone) {
            initialFocusDone = true
            if (routeId != null) viewModel.onAction(PlannerAction.OpenRoute(routeId)) else locateMe()
        }
    }

    // Also says where saved routes are found, which the icon alone does not.
    LaunchedEffect(uiState.showSavedNotice) {
        if (uiState.showSavedNotice) {
            Toast.makeText(context, R.string.feature_planner_saved_notice, Toast.LENGTH_SHORT).show()
            viewModel.onAction(PlannerAction.SavedNoticeShown)
        }
    }

    LaunchedEffect(uiState.createdMissionId) {
        uiState.createdMissionId?.let { missionId ->
            onMissionCreated(missionId)
            viewModel.onAction(PlannerAction.MissionOpened)
        }
    }

    PlannerScreen(
        uiState = uiState,
        onAction = viewModel::onAction,
        onLocateMe = locateMe,
        onOpenHistory = onOpenHistory,
        onOpenSettings = onOpenSettings,
        locationEnabled = locationEnabled,
        runningMissionId = runningMissionId,
        onOpenMission = onMissionCreated,
    )
}

@Composable
internal fun PlannerScreen(
    uiState: PlannerUiState,
    onAction: (PlannerAction) -> Unit,
    onLocateMe: () -> Unit,
    onOpenHistory: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenSettings: () -> Unit = {},
    locationEnabled: Boolean = true,
    runningMissionId: Long? = null,
    onOpenMission: (missionId: Long) -> Unit = {},
) {
    val density = LocalDensity.current
    var sheetHeight by remember { mutableStateOf(0.dp) }
    val bottomInset = if (uiState.step == PlannerStep.REVIEW) sheetHeight else 0.dp

    Box(modifier = modifier.fillMaxSize()) {
        CrowlineMap(
            start = uiState.start,
            end = uiState.end,
            userLocation = uiState.userLocation,
            // A saved route is fitted between top bar and sheet, so it waits until the sheet is measured.
            cameraFocus = uiState.cameraFocus.takeUnless { it is CameraFocus.Bounds && bottomInset == 0.dp },
            contentPadding = PaddingValues(top = TopBarInset, bottom = bottomInset),
            onMapClick = { point -> onAction(PlannerAction.MapTapped(point)) },
            modifier = Modifier.fillMaxSize(),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val search = uiState.search
            if (search != null) {
                BackHandler { onAction(PlannerAction.CloseSearch) }
                PlaceSearchBar(
                    state = search,
                    onQueryChange = { query -> onAction(PlannerAction.SearchQueryChanged(query)) },
                    onClose = { onAction(PlannerAction.CloseSearch) },
                    onSelect = { place -> onAction(PlannerAction.PlaceSelected(place)) },
                )
            } else {
                PlannerTopBar(
                    onOpenSearch = { onAction(PlannerAction.OpenSearch) },
                    onOpenHistory = onOpenHistory,
                    onOpenSettings = onOpenSettings,
                )
                PlannerBanners(
                    locationEnabled = locationEnabled,
                    runningMissionId = runningMissionId,
                    onOpenMission = onOpenMission,
                )
                when (uiState.step) {
                    PlannerStep.PLACE_START -> HintChip(stringResource(R.string.feature_planner_hint_start))
                    PlannerStep.PLACE_END -> HintChip(stringResource(R.string.feature_planner_hint_end))
                    PlannerStep.REVIEW -> Unit
                }
            }
        }

        SmallFloatingActionButton(
            onClick = onLocateMe,
            containerColor = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = bottomInset + 16.dp),
        ) {
            Icon(
                painter = painterResource(CrowlineIcons.MyLocation),
                contentDescription = stringResource(R.string.feature_planner_locate_me),
            )
        }

        if (uiState.step == PlannerStep.REVIEW) {
            LineSheet(
                uiState = uiState,
                onAction = onAction,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    // Edge-to-edge windows are not resized for the keyboard, so the sheet rises above it
                    // itself; the map stays put underneath.
                    .imePadding()
                    .onSizeChanged { size -> sheetHeight = with(density) { size.height.toDp() } },
            )
        }
    }
}

/** Location-off warning and, while tracking runs, a way back to that mission. */
@Composable
private fun PlannerBanners(locationEnabled: Boolean, runningMissionId: Long?, onOpenMission: (Long) -> Unit) {
    if (runningMissionId != null) {
        ActionBanner(
            text = stringResource(R.string.feature_planner_mission_running),
            actionLabel = stringResource(R.string.feature_planner_open_mission),
            onAction = { onOpenMission(runningMissionId) },
            tone = BannerTone.Info,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    if (!locationEnabled) {
        val context = LocalContext.current
        ActionBanner(
            text = stringResource(R.string.feature_planner_location_off),
            actionLabel = stringResource(R.string.feature_planner_turn_on),
            onAction = { SystemSettings.openLocation(context) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun PlannerTopBar(
    onOpenSearch: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        shadowElevation = 6.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        ) {
            Image(
                painter = painterResource(CrowlineIcons.BrandMark),
                contentDescription = null,
                modifier = Modifier.size(28.dp),
            )
            Text(
                text = stringResource(R.string.feature_planner_app_name),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onOpenSearch) {
                Icon(
                    painter = painterResource(CrowlineIcons.Search),
                    contentDescription = stringResource(R.string.feature_planner_search_open),
                )
            }
            IconButton(onClick = onOpenHistory) {
                Icon(
                    painter = painterResource(CrowlineIcons.History),
                    contentDescription = stringResource(R.string.feature_planner_open_history),
                )
            }
            IconButton(onClick = onOpenSettings) {
                Icon(
                    painter = painterResource(CrowlineIcons.Settings),
                    contentDescription = stringResource(R.string.feature_planner_open_settings),
                )
            }
        }
    }
}

@Composable
private fun HintChip(text: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.inverseSurface,
        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
        modifier = modifier,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        )
    }
}

private fun Context.hasLocationPermission(): Boolean = LocationPermissions.any { permission ->
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
}

@Preview(showBackground = true)
@Composable
private fun PlannerScreenReviewPreview() {
    CrowlineTheme {
        PlannerScreen(
            uiState = PlannerUiState(
                start = GeoPoint(51.16, 10.45),
                end = GeoPoint(51.17, 10.47),
                line = LineSummary(lengthMeters = 1_840.0, bearingDegrees = 35.0),
                name = "Sonntagslinie",
                place = PlaceLabelState.Resolved("Stadtpark → Alte Brücke"),
            ),
            onAction = {},
            onLocateMe = {},
            onOpenHistory = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun PlannerScreenEmptyPreview() {
    CrowlineTheme {
        PlannerScreen(uiState = PlannerUiState(), onAction = {}, onLocateMe = {}, onOpenHistory = {})
    }
}
