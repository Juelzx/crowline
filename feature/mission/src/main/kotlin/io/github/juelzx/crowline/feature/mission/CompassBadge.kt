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

/**
 * Arrow that always points at [target] (A while approaching, then B), with the distance below.
 *
 * With a heading sensor the arrow is relative to where the phone points; without one it falls
 * back to map direction (the map is north-up).
 */
@Composable
internal fun CompassBadge(
    position: GeoPoint,
    target: GeoPoint,
    targetLabel: String,
    magneticHeading: () -> Double?,
    modifier: Modifier = Modifier,
) {
    val declination = remember(target) {
        GeomagneticField(
            target.latitude.toFloat(),
            target.longitude.toFloat(),
            0f,
            System.currentTimeMillis(),
        ).declination.toDouble()
    }
    val currentPosition by rememberUpdatedState(position)
    val rotation = remember { Animatable(0f) }

    LaunchedEffect(target, declination) {
        snapshotFlow { arrowDegrees(currentPosition, target, magneticHeading(), declination) }
            .collectLatest { desired ->
                val from = rotation.value.toDouble()
                rotation.animateTo((from + shortestTurn(from, desired)).toFloat(), tween(ArrowAnimationMillis))
            }
    }

    val distance = formatDistance(GeoMath.haversineMeters(position, target))
    val description = stringResource(R.string.feature_mission_compass_description, targetLabel, distance)
    val arrowColor = MaterialTheme.colorScheme.primary
    val outlineColor = MaterialTheme.colorScheme.onSurface

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier.semantics { contentDescription = description },
    ) {
        Surface(shape = CircleShape, shadowElevation = 4.dp, modifier = Modifier.size(64.dp)) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp)
                    .graphicsLayer { rotationZ = rotation.value },
            ) {
                // Navigation arrow pointing up (= towards the target after rotation).
                val arrow = Path().apply {
                    moveTo(size.width / 2, 0f)
                    lineTo(size.width * ArrowWing, size.height)
                    lineTo(size.width / 2, size.height * ArrowNotch)
                    lineTo(size.width * (1 - ArrowWing), size.height)
                    close()
                }
                drawPath(arrow, arrowColor)
                drawPath(arrow, outlineColor, style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round))
            }
        }
        Surface(shape = RoundedCornerShape(50), shadowElevation = 2.dp) {
            Text(
                text = stringResource(R.string.feature_mission_compass_label, targetLabel, distance),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }
}

/**
 * Screen rotation of the arrow in degrees: bearing to the target relative to where the phone
 * points (true north = magnetic + [declination]), or relative to north when there is no heading.
 */
internal fun arrowDegrees(position: GeoPoint, target: GeoPoint, magneticHeading: Double?, declination: Double): Double {
    val bearing = GeoMath.rhumbBearingDegrees(position, target)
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
