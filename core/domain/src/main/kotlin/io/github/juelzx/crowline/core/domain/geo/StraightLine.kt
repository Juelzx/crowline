package io.github.juelzx.crowline.core.domain.geo

import io.github.juelzx.crowline.core.domain.geo.GeoMath.toRadians
import io.github.juelzx.crowline.core.model.GeoPoint
import kotlin.math.cos
import kotlin.math.sqrt

/**
 * The challenge line from [start] to [end]: a rhumb line, which is a straight line on the
 * (Web Mercator) map and keeps a constant compass bearing.
 *
 * Deviations are computed in Mercator space, where the line is exactly straight, and converted
 * back to ground meters with the local Mercator scale factor `cos(latitude)`. Mercator is
 * conformal, so this is accurate for the deviations that matter here (up to a few hundred meters),
 * independent of how long the line is.
 */
class StraightLine(val start: GeoPoint, val end: GeoPoint) {

    // Mercator coordinates relative to start: x is unwrapped longitude, so start is x = 0.
    private val startY = GeoMath.mercatorY(start.latitude)
    private val dx = relativeX(end)
    private val dy = GeoMath.mercatorY(end.latitude) - startY
    private val lengthSquared = dx * dx + dy * dy

    init {
        require(lengthSquared > 0.0) { "start and end must differ" }
    }

    /** Length of the line on the ground. */
    val lengthMeters: Double = GeoMath.rhumbDistanceMeters(start, end)

    /** Compass bearing to follow, 0..360. */
    val bearingDegrees: Double = GeoMath.rhumbBearingDegrees(start, end)

    /** Where [point] lies relative to the line. */
    fun locate(point: GeoPoint): LinePosition {
        val px = relativeX(point)
        val py = GeoMath.mercatorY(point.latitude) - startY

        // Cross product > 0 means the point is left of the direction start -> end.
        val cross = dx * py - dy * px
        val mercatorDistance = cross / sqrt(lengthSquared)
        val groundScale = GeoMath.EARTH_RADIUS_METERS * cos(point.latitude.toRadians())

        return LinePosition(
            offsetMeters = -mercatorDistance * groundScale,
            alongTrackFraction = (dx * px + dy * py) / lengthSquared,
        )
    }

    /** Longitude of [point] relative to [start] in radians, unwrapped across the antimeridian. */
    private fun relativeX(point: GeoPoint): Double =
        GeoMath.normalizeRadians(point.longitude.toRadians() - start.longitude.toRadians())
}

/**
 * @property offsetMeters signed perpendicular distance to the (infinite) line:
 *   positive = right of the walking direction, negative = left.
 * @property alongTrackFraction progress along the line: 0 at start, 1 at end,
 *   below 0 before the start and above 1 beyond the end.
 */
data class LinePosition(
    val offsetMeters: Double,
    val alongTrackFraction: Double,
)
