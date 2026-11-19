package io.github.juelzx.crowline.feature.history

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.juelzx.crowline.core.designsystem.format.formatDate
import io.github.juelzx.crowline.core.designsystem.format.formatDistance
import io.github.juelzx.crowline.core.designsystem.format.formatShortDistance
import io.github.juelzx.crowline.core.designsystem.icon.CrowlineIcons
import io.github.juelzx.crowline.core.designsystem.theme.CrowlineTheme
import io.github.juelzx.crowline.core.designsystem.theme.DeviationColors
import io.github.juelzx.crowline.core.domain.usecase.MissionListItem
import io.github.juelzx.crowline.core.model.DeviationBand
import io.github.juelzx.crowline.core.model.GeoPoint
import io.github.juelzx.crowline.core.model.Mission
import io.github.juelzx.crowline.core.model.MissionStatus
import io.github.juelzx.crowline.core.model.Route
import kotlin.math.roundToInt

@Composable
internal fun HistoryRoute(
    onBack: () -> Unit,
    onOpenMission: (missionId: Long) -> Unit,
    onOpenResult: (missionId: Long) -> Unit,
    onNewLine: () -> Unit,
    onOpenRoute: (routeId: Long) -> Unit,
    viewModel: HistoryViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    HistoryScreen(
        uiState = uiState,
        onFilter = viewModel::setFilter,
        onOpen = { item ->
            if (item.mission.status.isOpen) onOpenMission(item.mission.id) else onOpenResult(item.mission.id)
        },
        onBack = onBack,
        onNewLine = onNewLine,
        onDelete = viewModel::delete,
        onSection = viewModel::setSection,
        onOpenRoute = onOpenRoute,
        onRemoveRoute = viewModel::removeRoute,
    )
}

@Composable
internal fun HistoryScreen(
    uiState: HistoryUiState,
    onFilter: (HistoryFilter) -> Unit,
    onOpen: (MissionListItem) -> Unit,
    onBack: () -> Unit,
    onNewLine: () -> Unit,
    onDelete: (missionId: Long) -> Unit,
    modifier: Modifier = Modifier,
    onSection: (HistorySection) -> Unit = {},
    onOpenRoute: (routeId: Long) -> Unit = {},
    onRemoveRoute: (routeId: Long) -> Unit = {},
) {
    Column(modifier = modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
            IconButton(onClick = onBack) {
                Icon(
                    painter = painterResource(CrowlineIcons.Back),
                    contentDescription = stringResource(R.string.feature_history_back),
                )
            }
            Text(
                text = stringResource(R.string.feature_history_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
        }
        SectionTabs(selected = uiState.section, onSelect = onSection)
        Box(modifier = Modifier.weight(1f)) {
            when {
                uiState.isLoading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                uiState.section == HistorySection.ROUTES -> SavedRoutesList(
                    routes = uiState.routes,
                    onOpen = onOpenRoute,
                    onRemove = onRemoveRoute,
                )
                else -> MissionList(uiState = uiState, onFilter = onFilter, onOpen = onOpen, onDelete = onDelete)
            }
        }
        Button(
            onClick = onNewLine,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .height(54.dp),
        ) {
            Text(stringResource(R.string.feature_history_new_line), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SectionTabs(selected: HistorySection, onSelect: (HistorySection) -> Unit) {
    PrimaryTabRow(selectedTabIndex = selected.ordinal, containerColor = Color.Transparent) {
        HistorySection.entries.forEach { section ->
            Tab(
                selected = section == selected,
                onClick = { onSelect(section) },
                unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                text = {
                    Text(
                        text = stringResource(
                            when (section) {
                                HistorySection.MISSIONS -> R.string.feature_history_section_missions
                                HistorySection.ROUTES -> R.string.feature_history_section_routes
                            },
                        ),
                        fontWeight = FontWeight.SemiBold,
                    )
                },
            )
        }
    }
}

@Composable
private fun MissionList(
    uiState: HistoryUiState,
    onFilter: (HistoryFilter) -> Unit,
    onOpen: (MissionListItem) -> Unit,
    onDelete: (missionId: Long) -> Unit,
) {
    var pendingDelete by rememberSaveable { mutableStateOf<Long?>(null) }
    pendingDelete?.let { missionId ->
        DeleteMissionDialog(
            onConfirm = {
                pendingDelete = null
                onDelete(missionId)
            },
            onDismiss = { pendingDelete = null },
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp),
        ) {
            HistoryFilter.entries.forEach { filter ->
                FilterChip(
                    selected = filter == uiState.filter,
                    onClick = { onFilter(filter) },
                    label = { Text(filter.label()) },
                )
            }
        }
        if (uiState.visibleItems.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize()) {
                Text(
                    text = stringResource(R.string.feature_history_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(32.dp),
                )
            }
            return@Column
        }
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(uiState.visibleItems, key = { it.mission.id }) { item ->
                MissionCard(
                    item = item,
                    onClick = { onOpen(item) },
                    onLongClick = { pendingDelete = item.mission.id },
                )
            }
            item {
                Text(
                    text = stringResource(R.string.feature_history_delete_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun MissionCard(
    item: MissionListItem,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val route = item.route
    val shape = RoundedCornerShape(20.dp)
    Surface(
        shape = shape,
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
                onLongClickLabel = stringResource(R.string.feature_history_delete),
            ),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                    Text(
                        text = route.title(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    route.placeLabel?.takeIf { route.name.isNotBlank() }?.let { place ->
                        Text(
                            text = place,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = stringResource(
                            R.string.feature_history_meta,
                            formatDate(item.mission.createdAtMillis),
                            formatDistance(item.lengthMeters),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                StatusChip(item.mission.status)
            }
            CardFooter(item)
        }
    }
}

@Composable
private fun CardFooter(item: MissionListItem) {
    val result = item.result
    when {
        result != null -> {
            val share = result.score.shareWithin(DeviationBand.WITHIN_25)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.feature_history_percent, (share * Percent).roundToInt()),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(
                        R.string.feature_history_within_25,
                        formatShortDistance(DeviationBand.WITHIN_25.maxMeters.toDouble()),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                ShareBar(share.toFloat())
            }
        }
        item.mission.status.isOpen -> Text(
            text = stringResource(R.string.feature_history_continue),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
        )
        else -> Unit
    }
}

@Composable
private fun ShareBar(fraction: Float) {
    Box(
        modifier = Modifier
            .width(96.dp)
            .height(8.dp)
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(8.dp)
                .background(DeviationColors.forBand(0).container),
        )
    }
}

@Composable
internal fun StatusChip(status: MissionStatus, modifier: Modifier = Modifier) {
    val finished = DeviationColors.forBand(0)
    val (container, content) = when (status) {
        MissionStatus.FINISHED -> finished.container to finished.content
        MissionStatus.PAUSED, MissionStatus.ACTIVE ->
            MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        MissionStatus.PLANNED, MissionStatus.ABORTED ->
            MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Text(
        text = stringResource(status.label()),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = content,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(container)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@Composable
private fun HistoryFilter.label(): String = stringResource(
    when (this) {
        HistoryFilter.ALL -> R.string.feature_history_filter_all
        HistoryFilter.OPEN -> R.string.feature_history_filter_open
        HistoryFilter.DONE -> R.string.feature_history_filter_done
    },
)

@Preview(showBackground = true)
@Composable
private fun HistoryScreenPreview() {
    val route = Route(
        id = 1,
        name = "Sonntagslinie",
        start = GeoPoint(51.16, 10.45),
        end = GeoPoint(51.17, 10.47),
        createdAtMillis = 0,
        placeLabel = "Stadtpark → Alte Brücke",
    )
    CrowlineTheme {
        HistoryScreen(
            uiState = HistoryUiState(
                isLoading = false,
                items = listOf(
                    MissionListItem(
                        mission = Mission(id = 1, routeId = 1, status = MissionStatus.PAUSED, createdAtMillis = 0),
                        route = route,
                        lengthMeters = 1_840.0,
                        result = null,
                    ),
                ),
            ),
            onFilter = {},
            onOpen = {},
            onBack = {},
            onNewLine = {},
            onDelete = {},
        )
    }
}
