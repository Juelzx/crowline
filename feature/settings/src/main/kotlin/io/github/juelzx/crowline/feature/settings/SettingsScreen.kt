package io.github.juelzx.crowline.feature.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.juelzx.crowline.core.designsystem.format.formatShortDistance
import io.github.juelzx.crowline.core.designsystem.icon.CrowlineIcons
import io.github.juelzx.crowline.core.designsystem.theme.CrowlineTheme

@Composable
internal fun SettingsRoute(
    onBack: () -> Unit,
    onOpenSafetyNotice: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SettingsScreen(
        uiState = uiState,
        onAction = viewModel::onAction,
        onBack = onBack,
        onOpenSafetyNotice = onOpenSafetyNotice,
    )
}

@Composable
internal fun SettingsScreen(
    uiState: SettingsUiState,
    onAction: (SettingsAction) -> Unit,
    onBack: () -> Unit,
    onOpenSafetyNotice: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(
                    painter = painterResource(CrowlineIcons.Back),
                    contentDescription = stringResource(R.string.feature_settings_back),
                )
            }
            Text(
                text = stringResource(R.string.feature_settings_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
        }
        // Stored values arrive a moment after the screen opens; fade them in instead of popping.
        AnimatedVisibility(visible = !uiState.isLoading, enter = fadeIn(tween(ContentFadeMillis))) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                UnitsSection(uiState.unitSystem) { onAction(SettingsAction.SetUnitSystem(it)) }
                VoiceAlertSection(uiState, onAction)
            }
        }
        AboutSection(onOpenSafetyNotice = onOpenSafetyNotice)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VoiceAlertSection(uiState: SettingsUiState, onAction: (SettingsAction) -> Unit) {
    SettingsCard(title = stringResource(R.string.feature_settings_voice_section)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.feature_settings_voice_enabled),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(R.string.feature_settings_voice_enabled_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = uiState.voiceEnabled,
                onCheckedChange = { onAction(SettingsAction.SetVoiceEnabled(it)) },
            )
        }

        SettingLabel(
            title = stringResource(R.string.feature_settings_thresholds),
            hint = stringResource(
                if (uiState.thresholdsMeters.isEmpty()) {
                    R.string.feature_settings_thresholds_none
                } else {
                    R.string.feature_settings_thresholds_hint
                },
            ),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            uiState.thresholdOptions.forEach { meters ->
                FilterChip(
                    selected = meters in uiState.thresholdsMeters,
                    onClick = { onAction(SettingsAction.ToggleThreshold(meters)) },
                    enabled = uiState.voiceEnabled,
                    label = { Text(formatShortDistance(meters.toDouble())) },
                )
            }
        }

        SettingLabel(
            title = stringResource(R.string.feature_settings_repeat),
            hint = stringResource(R.string.feature_settings_repeat_hint),
        )
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            uiState.repeatOptions.forEachIndexed { index, seconds ->
                SegmentedButton(
                    selected = seconds == uiState.repeatSeconds,
                    onClick = { onAction(SettingsAction.SetRepeatSeconds(seconds)) },
                    enabled = uiState.voiceEnabled,
                    shape = SegmentedButtonDefaults.itemShape(index, uiState.repeatOptions.size),
                    label = {
                        Text(
                            if (seconds == 0) {
                                stringResource(R.string.feature_settings_repeat_off)
                            } else {
                                stringResource(R.string.feature_settings_seconds, seconds)
                            },
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun SettingLabel(title: String, hint: String) {
    Column(modifier = Modifier.padding(top = 8.dp)) {
        Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Text(
            text = hint,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
internal fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Surface(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            content()
        }
    }
}

private const val ContentFadeMillis = 150

@Preview(showBackground = true)
@Composable
private fun SettingsScreenPreview() {
    CrowlineTheme {
        SettingsScreen(
            uiState = SettingsUiState(
                isLoading = false,
                voiceEnabled = true,
                thresholdsMeters = setOf(25, 50, 100),
                repeatSeconds = 30,
            ),
            onAction = {},
            onBack = {},
            onOpenSafetyNotice = {},
        )
    }
}
