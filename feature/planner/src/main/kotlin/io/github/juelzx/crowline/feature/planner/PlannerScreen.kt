package io.github.juelzx.crowline.feature.planner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.juelzx.crowline.core.designsystem.theme.CrowlineTheme

@Composable
internal fun PlannerRoute(
    onOpenHistory: () -> Unit,
    viewModel: PlannerViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    PlannerScreen(uiState = uiState, onOpenHistory = onOpenHistory)
}

@Composable
internal fun PlannerScreen(
    uiState: PlannerUiState,
    onOpenHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = stringResource(R.string.feature_planner_title), style = MaterialTheme.typography.headlineMedium)
        if (uiState.isLoading) {
            CircularProgressIndicator()
        } else {
            Text(
                text = pluralStringResource(
                    R.plurals.feature_planner_saved_routes,
                    uiState.routes.size,
                    uiState.routes.size,
                ),
            )
        }
        Button(onClick = onOpenHistory) {
            Text(text = stringResource(R.string.feature_planner_open_history))
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PlannerScreenPreview() {
    CrowlineTheme {
        PlannerScreen(uiState = PlannerUiState(isLoading = false), onOpenHistory = {})
    }
}
