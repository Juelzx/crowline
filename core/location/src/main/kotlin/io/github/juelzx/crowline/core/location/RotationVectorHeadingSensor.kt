package io.github.juelzx.crowline.core.location

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.juelzx.crowline.core.domain.location.HeadingSensor
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.emptyFlow
import javax.inject.Inject

/**
 * Heading from the fused rotation-vector sensor (accelerometer + magnetometer + gyroscope),
 * corrected for the current screen rotation.
 */
internal class RotationVectorHeadingSensor @Inject constructor(
    @ApplicationContext context: Context,
) : HeadingSensor {

    private val sensorManager = context.getSystemService(SensorManager::class.java)
    private val displayManager = context.getSystemService(DisplayManager::class.java)

    override fun magneticHeadings(): Flow<Double> {
        val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) ?: return emptyFlow()
        return callbackFlow {
            val rotationMatrix = FloatArray(MATRIX_SIZE)
            val remapped = FloatArray(MATRIX_SIZE)
            val orientation = FloatArray(ORIENTATION_SIZE)

            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                    val (axisX, axisY) = remapAxes()
                    SensorManager.remapCoordinateSystem(rotationMatrix, axisX, axisY, remapped)
                    SensorManager.getOrientation(remapped, orientation)
                    val degrees = Math.toDegrees(orientation[0].toDouble())
                    trySend((degrees + FULL_CIRCLE) % FULL_CIRCLE)
                }

                override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
            }

            sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
            awaitClose { sensorManager.unregisterListener(listener) }
        }.conflate()
    }

    /** Device axes that map to the screen's x/y for the current display rotation. */
    private fun remapAxes(): Pair<Int, Int> =
        when (displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation) {
            Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
            Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
            Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
            else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
        }

    private companion object {
        const val MATRIX_SIZE = 9
        const val ORIENTATION_SIZE = 3
        const val FULL_CIRCLE = 360.0
    }
}
