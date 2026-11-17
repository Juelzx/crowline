package io.github.juelzx.crowline.feature.mission

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.juelzx.crowline.core.domain.geo.StraightLine
import io.github.juelzx.crowline.core.domain.tracking.TrackingPhase
import io.github.juelzx.crowline.core.model.DeviationBand
import io.github.juelzx.crowline.core.model.MissionStatus
import kotlin.math.roundToInt

// Metric only for now; imperial follows with the settings screen.

private const val MetersPerKilometer = 1_000.0

/** Below this offset the walker is told to simply hold the course. */
internal const val OnLineToleranceMeters = 5.0

/** Index of the tightest [DeviationBand] containing [offsetMeters]; `entries.size` if outside all bands. */
internal fun bandIndexOf(offsetMeters: Double): Int {
    val index = DeviationBand.entries.indexOfFirst { kotlin.math.abs(offsetMeters) <= it.maxMeters }
    return if (index >= 0) index else DeviationBand.entries.size
}

/**
 * How far along the line the walker is, 0..1: the live fix while tracking, otherwise the last
 * recorded point once A was reached.
 */
internal fun MissionUiState.progressFraction(line: StraightLine): Double {
    val mission = mission ?: return 0.0
    val liveFix = live?.fix?.takeIf { live.phase != TrackingPhase.APPROACHING_START }
    return when {
        mission.status == MissionStatus.FINISHED -> 1.0
        liveFix != null -> liveFix.position.alongTrackFraction
        mission.startedAtMillis != null -> track.lastOrNull()?.lastOrNull()
            ?.let { line.locate(it).alongTrackFraction } ?: 0.0
        else -> 0.0
    }.coerceIn(0.0, 1.0)
}

@Composable
internal fun formatDistance(meters: Double): String =
    if (meters < MetersPerKilometer) {
        stringResource(R.string.feature_mission_meters, meters.roundToInt())
    } else {
        stringResource(R.string.feature_mission_kilometers, meters / MetersPerKilometer)
    }

internal fun MissionStatus.label(): Int = when (this) {
    MissionStatus.PLANNED -> R.string.feature_mission_status_planned
    MissionStatus.ACTIVE -> R.string.feature_mission_status_active
    MissionStatus.PAUSED -> R.string.feature_mission_status_paused
    MissionStatus.FINISHED -> R.string.feature_mission_status_finished
    MissionStatus.ABORTED -> R.string.feature_mission_status_aborted
}
