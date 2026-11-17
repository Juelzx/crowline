package io.github.juelzx.crowline.core.domain.geo

import io.github.juelzx.crowline.core.model.GeoPoint
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/** Spherical earth helpers. All distances in meters, all angles in degrees unless noted. */
object GeoMath {

    /** IUGG mean earth radius. */
    const val EARTH_RADIUS_METERS = 6_371_008.8

    /** Web Mercator cannot represent the poles; latitudes are clamped to this value. */
    const val MAX_MERCATOR_LATITUDE = 85.051_128_78

    private const val FULL_CIRCLE_DEGREES = 360.0
    private const val QUARTER_PI = PI / 4
    private const val EPSILON = 1e-12

    /** Great-circle distance (shortest path on the sphere). Used for walked distance and radii. */
    fun haversineMeters(from: GeoPoint, to: GeoPoint): Double {
        val phi1 = from.latitude.toRadians()
        val phi2 = to.latitude.toRadians()
        val dPhi = phi2 - phi1
        val dLambda = normalizeRadians(to.longitude.toRadians() - from.longitude.toRadians())
        val h = sin(dPhi / 2).squared() + cos(phi1) * cos(phi2) * sin(dLambda / 2).squared()
        return 2 * EARTH_RADIUS_METERS * asin(sqrt(h.coerceIn(0.0, 1.0)))
    }

    /** Length of the rhumb line (constant compass bearing), i.e. the line that is straight on the map. */
    fun rhumbDistanceMeters(from: GeoPoint, to: GeoPoint): Double {
        val phi1 = from.latitude.toRadians()
        val phi2 = to.latitude.toRadians()
        val dPhi = phi2 - phi1
        val dPsi = mercatorY(to.latitude) - mercatorY(from.latitude)
        val q = if (abs(dPsi) > EPSILON) dPhi / dPsi else cos(phi1)
        val dLambda = normalizeRadians(to.longitude.toRadians() - from.longitude.toRadians())
        return sqrt(dPhi.squared() + (q * dLambda).squared()) * EARTH_RADIUS_METERS
    }

    /** Constant compass bearing of the rhumb line, 0..360 (0 = north, 90 = east). */
    fun rhumbBearingDegrees(from: GeoPoint, to: GeoPoint): Double {
        val dPsi = mercatorY(to.latitude) - mercatorY(from.latitude)
        val dLambda = normalizeRadians(to.longitude.toRadians() - from.longitude.toRadians())
        val bearing = Math.toDegrees(atan2(dLambda, dPsi))
        return (bearing + FULL_CIRCLE_DEGREES) % FULL_CIRCLE_DEGREES
    }

    /** Mercator northing on the unit sphere (radians). */
    internal fun mercatorY(latitudeDegrees: Double): Double {
        val phi = latitudeDegrees.coerceIn(-MAX_MERCATOR_LATITUDE, MAX_MERCATOR_LATITUDE).toRadians()
        return ln(tan(QUARTER_PI + phi / 2))
    }

    /** Wraps an angle in radians into [-PI, PI], so lines across the antimeridian take the short way. */
    internal fun normalizeRadians(angle: Double): Double {
        var a = angle
        while (a > PI) a -= 2 * PI
        while (a < -PI) a += 2 * PI
        return a
    }

    internal fun Double.toRadians(): Double = Math.toRadians(this)

    private fun Double.squared(): Double = this * this
}
