package io.github.juelzx.crowline.core.location

import android.Manifest
import android.location.Location
import android.os.Looper
import android.util.Log
import androidx.annotation.RequiresPermission
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import io.github.juelzx.crowline.core.domain.location.LocationTracker
import io.github.juelzx.crowline.core.model.GeoPoint
import io.github.juelzx.crowline.core.model.LocationSample
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

internal class FusedLocationTracker @Inject constructor(
    private val client: FusedLocationProviderClient,
) : LocationTracker {

    @RequiresPermission(Manifest.permission.ACCESS_FINE_LOCATION)
    override fun locationUpdates(intervalMillis: Long): Flow<LocationSample> = callbackFlow {
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, intervalMillis)
            .setWaitForAccurateLocation(true)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.locations.forEach { location -> trySend(location.toSample()) }
            }
        }

        client.requestLocationUpdates(request, callback, Looper.getMainLooper())
            .addOnFailureListener { error -> close(error) }

        awaitClose { client.removeLocationUpdates(callback) }
    }

    @RequiresPermission(
        anyOf = [Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION],
    )
    override suspend fun currentLocation(): LocationSample? {
        val cancellation = CancellationTokenSource()
        return try {
            client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cancellation.token)
                .await()
                ?.toSample()
        } catch (e: SecurityException) {
            // Permission was revoked between the caller's check and this call.
            Log.w(TAG, "No location permission", e)
            null
        } finally {
            // Stops the GPS request if the caller was cancelled before a fix arrived.
            cancellation.cancel()
        }
    }

    private companion object {
        const val TAG = "FusedLocationTracker"
    }
}

private fun Location.toSample() = LocationSample(
    point = GeoPoint(latitude, longitude),
    accuracyMeters = accuracy,
    timestampMillis = time,
)
