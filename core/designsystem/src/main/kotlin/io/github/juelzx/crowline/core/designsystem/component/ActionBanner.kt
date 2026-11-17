package io.github.juelzx.crowline.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Floating strip with one action, e.g. "Location is off · Turn on". */
@Composable
fun ActionBanner(
    text: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    tone: BannerTone = BannerTone.Warning,
) {
    val (container, content) = when (tone) {
        BannerTone.Warning -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        BannerTone.Info -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = container,
        contentColor = content,
        shadowElevation = 4.dp,
        modifier = modifier,
    ) {
        BannerRow(text = text, actionLabel = actionLabel, onAction = onAction, actionColor = content)
    }
}

@Composable
private fun BannerRow(text: String, actionLabel: String, onAction: () -> Unit, actionColor: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.padding(start = 14.dp, end = 4.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 10.dp),
        )
        TextButton(onClick = onAction) {
            Text(actionLabel, fontWeight = FontWeight.Bold, color = actionColor)
        }
    }
}
