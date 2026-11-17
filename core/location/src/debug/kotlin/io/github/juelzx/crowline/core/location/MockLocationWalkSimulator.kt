package io.github.juelzx.crowline.core.location

import android.annotation.SuppressLint
import android.location.Location
import android.location.LocationManager
import android.os.SystemClock
import android.util.Log
import com.google.android.gms.location.FusedLocationProviderClient
import io.github.juelzx.crowline.core.domain.geo.GeoMath
import io.github.juelzx.crowline.core.domain.location.SimulatedWalk
import io.github.juelzx.crowline.core.domain.location.SimulationState
import io.github.juelzx.crowline.core.domain.location.WalkSimulator
import io.github.juelzx.crowline.core.model.GeoPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Debug-only [WalkSimulator]: pushes a [SimulatedWalk] into the fused location provider via mock
 * mode, so every consumer (tracking service included) sees it as the real device position.
 *
 * Requires Crowline to be selected under Developer options → "Select mock location app".
 */
@Singleton
internal class MockLocationWalkSimulator @Inject constructor(
    private val client: FusedLocationProviderClient,
) : WalkSimulator {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var job: Job? = null
    private val _state = MutableStateFlow<SimulationState>(SimulationState.Idle)

    override val isAvailable: Boolean = true

    override val state: StateFlow<SimulationState> = _state.asStateFlow()

    override fun start(start: GeoPoint, end: GeoPoint) {
        job?.cancel()
        job = scope.launch {
            try {
                client.setMockMode(true).await()
                _state.value = SimulationState.Running
                walk(start, end)
                _state.value = SimulationState.Idle
            } catch (e: SecurityException) {
                Log.w(TAG, "Crowline is not the mock location app", e)
                _state.value = SimulationState.NeedsMockLocationApp
            } finally {
                withContext(NonCancellable) { disableMockMode() }
                if (_state.value == SimulationState.Running) _state.value = SimulationState.Idle
            }
        }
    }

    override fun stop() {
        job?.cancel()
        job = null
    }

    // Without location permission setMockLocation throws a SecurityException, handled in start().
    @SuppressLint("MissingPermission")
    private suspend fun walk(start: GeoPoint, end: GeoPoint) {
        // Aim for a ~3 minute walk regardless of the line length, but never slower than walking.
        val lineMeters = GeoMath.haversineMeters(start, end)
        val speed = (lineMeters / TARGET_SECONDS).coerceIn(MIN_SPEED_MPS, MAX_SPEED_MPS)
        val step = speed * INTERVAL_MILLIS / MILLIS_PER_SECOND
        SimulatedWalk.positions(start, end, step).forEach { point ->
            client.setMockLocation(point.toMockLocation(speed.toFloat())).await()
            delay(INTERVAL_MILLIS)
        }
    }

    private suspend fun disableMockMode() {
        try {
            client.setMockMode(false).await()
        } catch (e: SecurityException) {
            Log.w(TAG, "Could not leave mock mode", e)
        }
    }

    private fun GeoPoint.toMockLocation(speedMps: Float) = Location(LocationManager.GPS_PROVIDER).also {
        it.latitude = latitude
        it.longitude = longitude
        it.accuracy = MOCK_ACCURACY_METERS
        it.speed = speedMps
        it.time = System.currentTimeMillis()
        it.elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
    }

    private companion object {
        const val TAG = "WalkSimulator"
        const val INTERVAL_MILLIS = 1_000L
        const val MILLIS_PER_SECOND = 1_000.0
        const val TARGET_SECONDS = 180.0
        const val MIN_SPEED_MPS = 3.0
        const val MAX_SPEED_MPS = 50.0
        const val MOCK_ACCURACY_METERS = 4f
    }
}
