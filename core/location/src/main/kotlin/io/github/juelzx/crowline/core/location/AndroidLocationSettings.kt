package io.github.juelzx.crowline.core.location

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.location.LocationManager
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.juelzx.crowline.core.domain.location.LocationSettings
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import javax.inject.Inject

/** Follows the system location switch via the providers-changed broadcast. */
internal class AndroidLocationSettings @Inject constructor(
    @ApplicationContext private val context: Context,
) : LocationSettings {

    private val locationManager = context.getSystemService(LocationManager::class.java)

    override val isLocationEnabled: Flow<Boolean> = callbackFlow {
        fun publish() {
            trySend(LocationManagerCompat.isLocationEnabled(locationManager))
        }

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) = publish()
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter(LocationManager.PROVIDERS_CHANGED_ACTION),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        publish()
        awaitClose { context.unregisterReceiver(receiver) }
    }.distinctUntilChanged()
}
