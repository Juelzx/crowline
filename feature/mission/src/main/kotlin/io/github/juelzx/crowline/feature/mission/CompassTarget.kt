package io.github.juelzx.crowline.feature.mission

import io.github.juelzx.crowline.core.domain.geo.GeoMath
import io.github.juelzx.crowline.core.domain.tracking.GpsQuality
import io.github.juelzx.crowline.core.domain.tracking.LiveTracking
import io.github.juelzx.crowline.core.domain.tracking.TrackingPhase
import io.github.juelzx.crowline.core.model.GeoPoint
import io.github.juelzx.crowline.core.model.Route

/** What the compass arrow points at. */
internal sealed interface CompassTarget {
    /** Where the declination is looked up; it barely changes over the length of a line. */
    val anchor: GeoPoint

    /** With a current GPS fix: straight at [target] (A while approaching, then B). */
    data class Point(val position: GeoPoint, val target: GeoPoint, val label: String) : CompassTarget {
        override val anchor: GeoPoint get() = target
    }

    /**
     * Without a current fix (still searching or signal lost): the course of the line A→B. It
     * needs only the heading sensor, and following it keeps you parallel to the line.
     */
    data class Course(val bearingDegrees: Double, override val anchor: GeoPoint) : CompassTarget
}

/**
 * Compass target while [live] tracking runs, `null` once the finish is reached. A fix only
 * counts as current until the signal is reported lost; the last position would otherwise
 * steer the arrow from a place the walker has long left.
 */
internal fun compassTargetFor(live: LiveTracking, route: Route, lineBearingDegrees: Double): CompassTarget? {
    val position = live.fix?.sample?.point?.takeIf { live.gps.quality != GpsQuality.LOST }
    return when {
        live.phase == TrackingPhase.FINISHED -> null
        position == null -> CompassTarget.Course(lineBearingDegrees, anchor = route.start)
        live.phase == TrackingPhase.APPROACHING_START -> CompassTarget.Point(position, route.start, label = "A")
        else -> CompassTarget.Point(position, route.end, label = "B")
    }
}

/** True-north bearing the arrow should show for this target. */
internal fun CompassTarget.bearingDegrees(): Double = when (this) {
    is CompassTarget.Point -> GeoMath.rhumbBearingDegrees(position, target)
    is CompassTarget.Course -> bearingDegrees
}
