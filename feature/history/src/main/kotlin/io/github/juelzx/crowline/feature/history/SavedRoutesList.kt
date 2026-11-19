package io.github.juelzx.crowline.feature.history

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.juelzx.crowline.core.designsystem.format.formatDate
import io.github.juelzx.crowline.core.designsystem.format.formatDistance
import io.github.juelzx.crowline.core.domain.usecase.SavedRouteItem

/** Routes kept for later; tapping one shows it in the planner, ready to start. */
@Composable
internal fun SavedRoutesList(
    routes: List<SavedRouteItem>,
    onOpen: (routeId: Long) -> Unit,
    onRemove: (routeId: Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var pendingRemove by rememberSaveable { mutableStateOf<Long?>(null) }
    pendingRemove?.let { routeId ->
        RemoveRouteDialog(
            onConfirm = {
                pendingRemove = null
                onRemove(routeId)
            },
            onDismiss = { pendingRemove = null },
        )
    }

    if (routes.isEmpty()) {
        Box(modifier = modifier.fillMaxSize()) {
            Text(
                text = stringResource(R.string.feature_history_routes_empty),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(32.dp),
            )
        }
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        items(routes, key = { it.route.id }) { item ->
            RouteCard(
                item = item,
                onClick = { onOpen(item.route.id) },
                onLongClick = { pendingRemove = item.route.id },
            )
        }
        item {
            Text(
                text = stringResource(R.string.feature_history_routes_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun RouteCard(item: SavedRouteItem, onClick: () -> Unit, onLongClick: () -> Unit) {
    val route = item.route
    val shape = RoundedCornerShape(20.dp)
    Surface(
        shape = shape,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
                onLongClickLabel = stringResource(R.string.feature_history_route_remove),
            ),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
                        R.string.feature_history_route_meta,
                        formatDate(route.createdAtMillis),
                        formatDistance(item.lengthMeters),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (item.attempts > 0) {
                        pluralStringResource(R.plurals.feature_history_route_attempts, item.attempts, item.attempts)
                    } else {
                        stringResource(R.string.feature_history_route_not_walked)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(R.string.feature_history_route_open),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun RemoveRouteDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.feature_history_route_remove_title)) },
        text = { Text(stringResource(R.string.feature_history_route_remove_text)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    stringResource(R.string.feature_history_route_remove_confirm),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.feature_history_delete_dismiss)) }
        },
    )
}
