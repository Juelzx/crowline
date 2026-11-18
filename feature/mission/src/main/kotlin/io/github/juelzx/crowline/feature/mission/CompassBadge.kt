package io.github.juelzx.crowline.feature.mission

import android.hardware.GeomagneticField
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.juelzx.crowline.core.designsystem.format.formatDistance
import io.github.juelzx.crowline.core.domain.geo.GeoMath
import io.github.juelzx.crowline.core.model.GeoPoint
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.roundToInt

/**
 * Compass badge for the mission screen: the arrow plus a label below (target and distance, or
 * the course while there is no GPS fix).
 *
 * With a heading sensor the arrow is relative to where the phone points; without one it falls
 * back to map direction (the map is north-up).
 */
@Composable
internal fun CompassBadge(
    target: CompassTarget,
    magneticHeading: () -> Double?,
    modifier: Modifier = Modifier,
) {
    val declination = remember(target.anchor) {
        GeomagneticField(
            target.anchor.latitude.toFloat(),
            target.anchor.longitude.toFloat(),
            0f,
            System.currentTimeMillis(),
        ).declination.toDouble()
    }
    val currentTarget by rememberUpdatedState(target)
    val rotation = remember { Animatable(0f) }

    LaunchedEffect(declination) {
        snapshotFlow { arrowDegrees(currentTarget.bearingDegrees(), magneticHeading(), declination) }
            .collectLatest { desired ->
                val from = rotation.value.toDouble()
                rotation.animateTo((from + shortestTurn(from, desired)).toFloat(), tween(ArrowAnimationMillis))
            }
    }

    val (label, description) = when (target) {
        is CompassTarget.Point -> {
            val distance = formatDistance(GeoMath.haversineMeters(target.position, target.target))
            stringResource(R.string.feature_mission_compass_label, target.label, distance) to
                stringResource(R.string.feature_mission_compass_description, target.label, distance)
        }
        is CompassTarget.Course -> {
            val degrees = target.bearingDegrees.roundToInt() % FullCircle.toInt()
            stringResource(R.string.feature_mission_compass_course_label, degrees) to
                stringResource(R.string.feature_mission_compass_course_description, degrees)
        }
    }
    // The course is a fallback: a muted arrow tells it apart from the live direction to the target.
    val arrowColor = when (target) {
        is CompassTarget.Point -> MaterialTheme.colorScheme.primary
        is CompassTarget.Course -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier.semantics { contentDescription = description },
    ) {
        Surface(shape = CircleShape, shadowElevation = 4.dp, modifier = Modifier.size(64.dp)) {
            CompassArrow(
                fill = arrowColor,
                outline = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.graphicsLayer { rotationZ = rotation.value },
            )
        }
        Surface(shape = RoundedCornerShape(50), shadowElevation = 2.dp) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun CompassArrow(fill: Color, outline: Color, modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .padding(12.dp),
    ) {
        // Navigation arrow pointing up (= towards the target after rotation).
        val arrow = Path().apply {
            moveTo(size.width / 2, 0f)
            lineTo(size.width * ArrowWing, size.height)
            lineTo(size.width / 2, size.height * ArrowNotch)
            lineTo(size.width * (1 - ArrowWing), size.height)
            close()
        }
        drawPath(arrow, fill)
        drawPath(arrow, outline, style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round))
    }
}

/** Screen rotation of the arrow pointing from [position] to [target]; see the bearing overload. */
internal fun arrowDegrees(position: GeoPoint, target: GeoPoint, magneticHeading: Double?, declination: Double): Double =
    arrowDegrees(GeoMath.rhumbBearingDegrees(position, target), magneticHeading, declination)

/**
 * Screen rotation of the arrow in degrees: [bearing] relative to where the phone points
 * (true north = magnetic + [declination]), or relative to north when there is no heading.
 */
internal fun arrowDegrees(bearing: Double, magneticHeading: Double?, declination: Double): Double {
    val heading = magneticHeading?.let { it + declination } ?: 0.0
    return normalizeDegrees(bearing - heading)
}

/** Signed smallest rotation from [from] to [to], in -180..180, so the arrow never spins the long way. */
internal fun shortestTurn(from: Double, to: Double): Double {
    val delta = normalizeDegrees(to - from)
    return if (delta > HalfCircle) delta - FullCircle else delta
}

private fun normalizeDegrees(degrees: Double): Double = ((degrees % FullCircle) + FullCircle) % FullCircle

private const val FullCircle = 360.0
private const val HalfCircle = 180.0
private const val ArrowAnimationMillis = 150
private const val ArrowWing = 0.12f
private const val ArrowNotch = 0.72f
