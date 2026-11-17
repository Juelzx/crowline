package io.github.juelzx.crowline.feature.planner

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import io.github.juelzx.crowline.core.model.GeoPoint
import kotlin.math.abs
import kotlin.math.roundToInt

// Metric only for now; imperial follows with the settings screen.

internal const val FullCircle = 360
private const val MetersPerKilometer = 1_000.0
private const val CompassQuarters = 4

@Composable
internal fun formatDistance(meters: Double): String =
    if (meters < MetersPerKilometer) {
        stringResource(R.string.feature_planner_meters, meters.roundToInt())
    } else {
        stringResource(R.string.feature_planner_kilometers, meters / MetersPerKilometer)
    }

/** "51.164° N 10.452° E", with localized cardinal letters. */
@Composable
internal fun formatCoordinates(point: GeoPoint): String {
    val compass = stringArrayResource(R.array.feature_planner_compass_points)
    val quarter = compass.size / CompassQuarters
    return stringResource(
        R.string.feature_planner_coordinates,
        abs(point.latitude),
        compass[if (point.latitude >= 0) 0 else 2 * quarter],
        abs(point.longitude),
        compass[if (point.longitude >= 0) quarter else 3 * quarter],
    )
}

/** Index of the nearest of [points] equally spaced compass points, starting at north. */
internal fun compassIndex(bearingDegrees: Double, points: Int): Int {
    val sector = FullCircle.toDouble() / points
    return ((bearingDegrees / sector).roundToInt() % points + points) % points
}
