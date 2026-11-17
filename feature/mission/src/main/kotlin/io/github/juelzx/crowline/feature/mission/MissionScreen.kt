package io.github.juelzx.crowline.feature.mission

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.juelzx.crowline.core.designsystem.theme.CrowlineTheme

/** Placeholder for the live tracking screen (deviation, voice alerts, pause/resume). */
@Composable
internal fun MissionScreen(missionId: Long, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = stringResource(R.string.feature_mission_placeholder, missionId))
    }
}

@Preview(showBackground = true)
@Composable
private fun MissionScreenPreview() {
    CrowlineTheme { MissionScreen(missionId = 1) }
}
