package io.github.juelzx.crowline.core.domain.location

import io.github.juelzx.crowline.core.domain.geo.GeoMath
import io.github.juelzx.crowline.core.model.GeoPoint
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Generates a believable test walk along a line: it approaches A from behind, zigzags across the
 * deviation bands (up to about 60 m on both sides) and ends exactly at B.
 *
 * Works in a local flat projection around A, which is plenty accurate for simulated walks of a
 * few kilometers.
 */
object SimulatedWalk {

    /** Distance walked towards A before the line starts, to exercise the approach phase. */
    const val ApproachMeters = 60.0

    // Offset profile: two sine waves that are zero at A and B.
    private const val MainWaveMeters = 52.0
    private const val MainWaveHalfPeriods = 3
    private const val RippleMeters = 8.0
    private const val RippleHalfPeriods = 13

    /** Positions [stepMeters] apart along the walk, from before A to B. */
    fun positions(start: GeoPoint, end: GeoPoint, stepMeters: Double): List<GeoPoint> {
        require(stepMeters > 0) { "step must be positive" }
        val metersPerDegreeLat = GeoMath.EARTH_RADIUS_METERS * PI / HALF_CIRCLE_DEGREES
        val metersPerDegreeLng = metersPerDegreeLat * cos(start.latitude * PI / HALF_CIRCLE_DEGREES)

        val dx = (end.longitude - start.longitude) * metersPerDegreeLng
        val dy = (end.latitude - start.latitude) * metersPerDegreeLat
        val length = hypot(dx, dy)
        require(length > 0) { "start and end must differ" }

        // Unit vectors along the line and to its right (east of north-bound).
        val ux = dx / length
        val uy = dy / length
        val rx = uy
        val ry = -ux

        val totalMeters = ApproachMeters + length
        val steps = ceil(totalMeters / stepMeters).toInt()
        return (0..steps).map { i ->
            val along = minOf(i * stepMeters, totalMeters) - ApproachMeters
            val offset = if (along <= 0) 0.0 else offsetAt(along / length)
            val x = ux * along + rx * offset
            val y = uy * along + ry * offset
            GeoPoint(
                latitude = start.latitude + y / metersPerDegreeLat,
                longitude = start.longitude + x / metersPerDegreeLng,
            )
        }
    }

    /** Signed offset (positive = right) at [fraction] 0..1 of the line. */
    internal fun offsetAt(fraction: Double): Double =
        MainWaveMeters * sin(PI * MainWaveHalfPeriods * fraction) +
            RippleMeters * sin(PI * RippleHalfPeriods * fraction)

    private const val HALF_CIRCLE_DEGREES = 180.0
}
