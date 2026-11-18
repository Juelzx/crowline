package io.github.juelzx.crowline.feature.mission

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.juelzx.crowline.core.designsystem.icon.CrowlineIcons
import io.github.juelzx.crowline.core.model.Route

/**
 * Back button plus, only for lines the user named, a small dark name tag. Deliberately not a wide
 * white bar with a place name: that reads like a navigation search field, and this challenge is
 * about ignoring streets. The mute button sits opposite, where navigation apps put it, and only
 * while [voiceEnabled] is not `null`.
 */
@Composable
internal fun MissionTopBar(
    route: Route,
    onBack: () -> Unit,
    voiceEnabled: Boolean?,
    onToggleVoice: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
        Box(modifier = Modifier.weight(1f)) {
            if (route.name.isNotBlank()) RouteNameTag(route.name)
        }
        if (voiceEnabled != null) VoiceToggle(enabled = voiceEnabled, onToggle = onToggleVoice)
    }
}

/** Shows the current state like navigation apps do: a crossed-out speaker while muted. */
@Composable
private fun VoiceToggle(enabled: Boolean, onToggle: () -> Unit) {
    Surface(
        shape = CircleShape,
        shadowElevation = 4.dp,
        // Muted stands out, so a forgotten mute is noticed before the walk goes silent.
        color = if (enabled) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.inverseSurface,
        contentColor = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.inverseOnSurface,
    ) {
        IconToggleButton(checked = enabled, onCheckedChange = { onToggle() }) {
            Icon(
                painter = painterResource(if (enabled) CrowlineIcons.VolumeOn else CrowlineIcons.VolumeOff),
                contentDescription = stringResource(R.string.feature_mission_voice_alerts),
            )
        }
    }
}

@Composable
private fun RouteNameTag(name: String) {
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
                text = name,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
