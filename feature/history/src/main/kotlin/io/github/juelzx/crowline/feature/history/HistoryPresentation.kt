package io.github.juelzx.crowline.feature.history

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.juelzx.crowline.core.model.MissionStatus
import io.github.juelzx.crowline.core.model.Route

internal const val Percent = 100

/** The user's name for the route, else its place label, else a generic title. */
@Composable
internal fun Route.title(): String =
    name.ifBlank { placeLabel ?: stringResource(R.string.feature_history_untitled) }

internal fun MissionStatus.label(): Int = when (this) {
    MissionStatus.PLANNED -> R.string.feature_history_status_planned
    MissionStatus.ACTIVE -> R.string.feature_history_status_active
    MissionStatus.PAUSED -> R.string.feature_history_status_paused
    MissionStatus.FINISHED -> R.string.feature_history_status_finished
    MissionStatus.ABORTED -> R.string.feature_history_status_aborted
}
