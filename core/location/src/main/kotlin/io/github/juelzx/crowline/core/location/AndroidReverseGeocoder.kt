package io.github.juelzx.crowline.core.location

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.juelzx.crowline.core.domain.location.ReverseGeocoder
import io.github.juelzx.crowline.core.model.GeoPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject
import kotlin.coroutines.resume

/**
 * Uses the platform [Geocoder]: free, no API key, but needs network and a geocoder backend
 * (present on Play-services devices). Any failure simply yields no name.
 */
internal class AndroidReverseGeocoder @Inject constructor(
    @ApplicationContext private val context: Context,
) : ReverseGeocoder {

    private val geocoder by lazy { Geocoder(context) }

    override suspend fun placeName(point: GeoPoint): String? {
        if (!Geocoder.isPresent()) return null
        return try {
            firstAddress(point)?.bestName()
        } catch (e: IOException) {
            Log.w(TAG, "Reverse geocoding failed", e)
            null
        }
    }

    private suspend fun firstAddress(point: GeoPoint): Address? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { continuation ->
                geocoder.getFromLocation(
                    point.latitude,
                    point.longitude,
                    1,
                    object : Geocoder.GeocodeListener {
                        override fun onGeocode(addresses: MutableList<Address>) {
                            continuation.resume(addresses.firstOrNull())
                        }

                        override fun onError(errorMessage: String?) {
                            Log.w(TAG, "Reverse geocoding failed: $errorMessage")
                            continuation.resume(null)
                        }
                    },
                )
            }
        } else {
            withContext(Dispatchers.IO) {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(point.latitude, point.longitude, 1)?.firstOrNull()
            }
        }

    private companion object {
        const val TAG = "ReverseGeocoder"
    }
}

/**
 * Prefers a named feature (park, bridge) over the street, then the district and the town.
 * Feature names containing digits are house numbers or plus codes and are skipped.
 */
internal fun Address.bestName(): String? {
    val feature = featureName?.takeUnless { name -> name.any(Char::isDigit) || name == thoroughfare }
    return listOf(feature, thoroughfare, subLocality, locality, subAdminArea)
        .firstOrNull { !it.isNullOrBlank() }
}
