package io.github.juelzx.crowline.feature.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.juelzx.crowline.core.designsystem.format.formatDate
import io.github.juelzx.crowline.core.designsystem.format.formatDistance
import io.github.juelzx.crowline.core.designsystem.icon.CrowlineIcons
import io.github.juelzx.crowline.core.domain.geo.StraightLine
import io.github.juelzx.crowline.core.domain.usecase.MissionProgress

@Composable
internal fun ResultRoute(
    missionId: Long,
    onBack: () -> Unit,
    onOpenHistory: () -> Unit,
    onNewLine: () -> Unit,
    onWalkAgain: (newMissionId: Long) -> Unit,
    viewModel: ResultViewModel = hiltViewModel<ResultViewModel, ResultViewModel.Factory>(
        creationCallback = { factory -> factory.create(missionId) },
    ),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.newMissionId) {
        uiState.newMissionId?.let { newMissionId ->
            onWalkAgain(newMissionId)
            viewModel.onAction(ResultAction.NewMissionOpened)
        }
    }
    LaunchedEffect(uiState.isDeleted) {
        if (uiState.isDeleted) onBack()
    }

    ResultScreen(
        uiState = uiState,
        onBack = onBack,
        onOpenHistory = onOpenHistory,
        onNewLine = onNewLine,
        onWalkAgain = { viewModel.onAction(ResultAction.WalkAgain) },
        onDelete = { viewModel.onAction(ResultAction.Delete) },
    )
}

@Composable
internal fun ResultScreen(
    uiState: ResultUiState,
    onBack: () -> Unit,
    onOpenHistory: () -> Unit,
    onNewLine: () -> Unit,
    onWalkAgain: () -> Unit,
    modifier: Modifier = Modifier,
    onDelete: () -> Unit = {},
) {
    val progress = uiState.progress
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    if (confirmDelete) {
        DeleteMissionDialog(
            onConfirm = {
                confirmDelete = false
                onDelete()
            },
            onDismiss = { confirmDelete = false },
        )
    }
    when {
        // While leaving after a delete the mission is already gone: no "not found" flash.
        uiState.isLoading || uiState.isDeleted -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        progress == null -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.feature_history_not_found))
        }
        else -> Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(
                        painter = painterResource(CrowlineIcons.Back),
                        contentDescription = stringResource(R.string.feature_history_back),
                    )
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onOpenHistory) {
                    Text(stringResource(R.string.feature_history_all_missions), fontWeight = FontWeight.SemiBold)
                }
                IconButton(onClick = { confirmDelete = true }) {
                    Icon(
                        painter = painterResource(CrowlineIcons.Delete),
                        contentDescription = stringResource(R.string.feature_history_delete),
                    )
                }
            }
            ResultHeader(progress)
            ScoreCard(progress)
            BandsCard(progress.score)
            StatsRow(progress)
            ResultButtons(
                isCreatingAttempt = uiState.isCreatingAttempt,
                onNewLine = onNewLine,
                onWalkAgain = onWalkAgain,
            )
        }
    }
}

@Composable
private fun ResultHeader(progress: MissionProgress) {
    val route = progress.route
    val length = StraightLine(route.start, route.end).lengthMeters
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(horizontal = 4.dp)) {
        StatusChip(progress.mission.status)
        Text(
            text = route.title(),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        route.placeLabel?.takeIf { route.name.isNotBlank() }?.let {
            Text(text = it, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
        }
        Text(
            text = stringResource(
                R.string.feature_history_result_meta,
                formatDate(progress.mission.createdAtMillis),
                formatDistance(length),
                pluralStringResource(R.plurals.feature_history_stages, progress.track.size, progress.track.size),
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ResultButtons(isCreatingAttempt: Boolean, onNewLine: () -> Unit, onWalkAgain: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 4.dp)) {
        OutlinedButton(
            onClick = onNewLine,
            modifier = Modifier
                .weight(1f)
                .height(54.dp),
        ) {
            Text(stringResource(R.string.feature_history_new_line))
        }
        Button(
            onClick = onWalkAgain,
            enabled = !isCreatingAttempt,
            modifier = Modifier
                .weight(1f)
                .height(54.dp),
        ) {
            Text(stringResource(R.string.feature_history_walk_again), fontWeight = FontWeight.Bold)
        }
    }
}
