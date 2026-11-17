package io.github.juelzx.crowline.feature.onboarding

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.juelzx.crowline.core.designsystem.theme.CrowlineFonts
import io.github.juelzx.crowline.core.designsystem.icon.CrowlineIcons
import io.github.juelzx.crowline.core.designsystem.theme.CrowlineTheme

/** First start: welcome plus safety notes that must be accepted before the map opens. */
@Composable
internal fun OnboardingRoute(
    onAccepted: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(uiState.isAccepted) {
        if (uiState.isAccepted) onAccepted()
    }
    SafetyNoticeScreen(
        mode = SafetyNoticeMode.FirstRun(
            hasConfirmedReading = uiState.hasConfirmedReading,
            onConfirmedReadingChange = viewModel::setConfirmedReading,
            onAccept = viewModel::accept,
        ),
    )
}

/** Same notes, read-only, reachable from the settings. */
@Composable
internal fun SafetyNoticeReviewRoute(onClose: () -> Unit) {
    SafetyNoticeScreen(mode = SafetyNoticeMode.Review(onClose = onClose))
}

internal sealed interface SafetyNoticeMode {
    data class FirstRun(
        val hasConfirmedReading: Boolean,
        val onConfirmedReadingChange: (Boolean) -> Unit,
        val onAccept: () -> Unit,
    ) : SafetyNoticeMode

    data class Review(val onClose: () -> Unit) : SafetyNoticeMode
}

@Composable
internal fun SafetyNoticeScreen(mode: SafetyNoticeMode, modifier: Modifier = Modifier) {
    Column(
        verticalArrangement = Arrangement.spacedBy(24.dp),
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
    ) {
        Header(isFirstRun = mode is SafetyNoticeMode.FirstRun)
        SafetyCard(mode)
        Footer(mode)
    }
}

@Composable
private fun Header(isFirstRun: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Image(
                painter = painterResource(CrowlineIcons.BrandMark),
                contentDescription = null,
                modifier = Modifier.size(44.dp),
            )
            Text(
                text = stringResource(R.string.feature_onboarding_brand),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        }
        if (isFirstRun) {
            Text(
                text = stringResource(R.string.feature_onboarding_headline),
                fontSize = 38.sp,
                fontFamily = CrowlineFonts.Display,
                lineHeight = 40.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(R.string.feature_onboarding_intro),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Text(
                text = stringResource(R.string.feature_onboarding_review_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun SafetyCard(mode: SafetyNoticeMode) {
    Surface(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(20.dp)) {
            Text(
                text = stringResource(R.string.feature_onboarding_safety_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            SafetyItem(R.drawable.feature_onboarding_ic_lock, R.string.feature_onboarding_safety_property)
            SafetyItem(R.drawable.feature_onboarding_ic_water, R.string.feature_onboarding_safety_crossings)
            SafetyItem(R.drawable.feature_onboarding_ic_terrain, R.string.feature_onboarding_safety_terrain)
            SafetyItem(CrowlineIcons.MyLocation, R.string.feature_onboarding_safety_gps)
            if (mode is SafetyNoticeMode.FirstRun) {
                HorizontalDivider()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.toggleable(
                        value = mode.hasConfirmedReading,
                        role = Role.Checkbox,
                        onValueChange = mode.onConfirmedReadingChange,
                    ),
                ) {
                    // The whole row toggles; the checkbox itself only shows the state.
                    Checkbox(checked = mode.hasConfirmedReading, onCheckedChange = null)
                    Text(
                        text = stringResource(R.string.feature_onboarding_accept_check),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }
}

@Composable
private fun SafetyItem(@DrawableRes icon: Int, text: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(painter = painterResource(icon), contentDescription = null, modifier = Modifier.size(20.dp))
        Text(text = stringResource(text), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun Footer(mode: SafetyNoticeMode) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        when (mode) {
            is SafetyNoticeMode.FirstRun -> {
                Button(
                    onClick = mode.onAccept,
                    enabled = mode.hasConfirmedReading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                ) {
                    Text(stringResource(R.string.feature_onboarding_accept), fontWeight = FontWeight.Bold)
                }
                Text(
                    text = stringResource(R.string.feature_onboarding_later),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            is SafetyNoticeMode.Review -> OutlinedButton(
                onClick = mode.onClose,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Text(stringResource(R.string.feature_onboarding_close))
            }
        }
    }
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun OnboardingPreview() {
    CrowlineTheme {
        SafetyNoticeScreen(
            mode = SafetyNoticeMode.FirstRun(
                hasConfirmedReading = false,
                onConfirmedReadingChange = {},
                onAccept = {},
            ),
        )
    }
}
