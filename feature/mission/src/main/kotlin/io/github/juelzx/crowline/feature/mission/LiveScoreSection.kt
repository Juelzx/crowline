package io.github.juelzx.crowline.feature.mission

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.juelzx.crowline.core.designsystem.format.formatShortDistance
import io.github.juelzx.crowline.core.designsystem.icon.CrowlineIcons
import io.github.juelzx.crowline.core.designsystem.theme.DeviationColors
import io.github.juelzx.crowline.core.model.DeviationBand
import kotlin.math.roundToInt

/**
 * Live band score, collapsed by default so the map stays visible while walking. The collapsed
 * header still shows the headline number (share within the tightest band).
 */
@Composable
internal fun LiveScoreSection(uiState: MissionUiState, modifier: Modifier = Modifier) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val chevronRotation by animateFloatAsState(if (expanded) HalfTurn else 0f, label = "chevron")
    val hasScore = uiState.score.walkedMeters > 0
    val headline = if (hasScore) {
        stringResource(
            R.string.feature_mission_live_score_summary,
            (uiState.score.shareWithin(DeviationBand.WITHIN_25) * Percent).roundToInt(),
            formatShortDistance(DeviationBand.WITHIN_25.maxMeters.toDouble()),
        )
    } else {
        stringResource(R.string.feature_mission_no_value)
    }
    val state = stringResource(
        if (expanded) R.string.feature_mission_expanded else R.string.feature_mission_collapsed,
    )

    Column(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = MinTouchTarget)
                .clickable(
                    onClickLabel = stringResource(R.string.feature_mission_toggle_live_score),
                    role = Role.Button,
                ) { expanded = !expanded }
                .semantics { stateDescription = state },
        ) {
            Text(
                text = stringResource(R.string.feature_mission_live_score).uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            if (!expanded) {
                Text(text = headline, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
            Icon(
                painter = painterResource(CrowlineIcons.Expand),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(20.dp)
                    .rotate(chevronRotation),
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            BandColumns(uiState, hasScore)
        }
    }
}

@Composable
private fun BandColumns(uiState: MissionUiState, hasScore: Boolean) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        DeviationBand.entries.forEachIndexed { index, band ->
            val share = uiState.score.shareWithin(band)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                Text(
                    text = if (hasScore) {
                        stringResource(R.string.feature_mission_percent, (share * Percent).roundToInt())
                    } else {
                        stringResource(R.string.feature_mission_no_value)
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Meter(fraction = share.toFloat(), color = DeviationColors.forBand(index).container, height = 6)
                Text(
                    text = stringResource(
                        R.string.feature_mission_band_label,
                        formatShortDistance(band.maxMeters.toDouble()),
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private const val Percent = 100
private const val HalfTurn = 180f
private val MinTouchTarget = 44.dp
