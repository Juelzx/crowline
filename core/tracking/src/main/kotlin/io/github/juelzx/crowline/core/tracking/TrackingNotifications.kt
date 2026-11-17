package io.github.juelzx.crowline.core.tracking

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.juelzx.crowline.core.domain.tracking.GpsQuality
import io.github.juelzx.crowline.core.domain.tracking.LiveFix
import io.github.juelzx.crowline.core.domain.tracking.LiveTracking
import io.github.juelzx.crowline.core.domain.tracking.TrackingPhase
import io.github.juelzx.crowline.core.model.UnitSystem
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

/** Builds and updates the ongoing tracking notification. */
@Singleton
internal class TrackingNotifications @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private val manager = NotificationManagerCompat.from(context)

    fun initial(): Notification {
        ensureChannel()
        return builder().setContentText(context.getString(R.string.core_tracking_waiting_for_gps)).build()
    }

    fun update(live: LiveTracking, units: UnitSystem) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return // Tracking keeps running; the user just doesn't see live values in the shade.
        }
        manager.notify(NOTIFICATION_ID, builder().setContentText(describe(live, units)).build())
    }

    private fun describe(live: LiveTracking, units: UnitSystem): String {
        val fix = live.fix
        return when {
            live.gps.quality == GpsQuality.LOST -> context.getString(R.string.core_tracking_gps_lost)
            live.gps.isWeak -> context.getString(R.string.core_tracking_gps_weak)
            fix == null -> context.getString(R.string.core_tracking_waiting_for_gps)
            else -> describeFix(live.phase, fix, units)
        }
    }

    private fun describeFix(phase: TrackingPhase, fix: LiveFix, units: UnitSystem): String {
        val unitLabel = context.getString(
            if (units == UnitSystem.IMPERIAL) R.string.core_tracking_unit_feet else R.string.core_tracking_unit_meters,
        )
        return when (phase) {
            TrackingPhase.APPROACHING_START -> context.getString(
                R.string.core_tracking_to_start,
                units.shortDistance(fix.distanceToStartMeters),
                unitLabel,
            )
            TrackingPhase.ON_COURSE -> {
                val side = if (fix.position.offsetMeters >= 0) {
                    R.string.core_tracking_offset_right
                } else {
                    R.string.core_tracking_offset_left
                }
                context.getString(side, units.shortDistance(abs(fix.position.offsetMeters)), unitLabel)
            }
            TrackingPhase.FINISHED -> context.getString(R.string.core_tracking_finished)
        }
    }

    private fun builder(): NotificationCompat.Builder =
        NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.core_tracking_ic_notification)
            .setContentTitle(context.getString(R.string.core_tracking_notification_title))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_NAVIGATION)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(openAppIntent())
            .addAction(0, context.getString(R.string.core_tracking_action_pause), pauseIntent())

    private fun openAppIntent(): PendingIntent? =
        context.packageManager.getLaunchIntentForPackage(context.packageName)?.let { launch ->
            PendingIntent.getActivity(context, 0, launch, PendingIntent.FLAG_IMMUTABLE)
        }

    private fun pauseIntent(): PendingIntent = PendingIntent.getService(
        context,
        0,
        MissionTrackingService.commandIntent(context, MissionTrackingService.ACTION_PAUSE),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun ensureChannel() {
        val channel = NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_LOW)
            .setName(context.getString(R.string.core_tracking_channel_name))
            .setShowBadge(false)
            .build()
        manager.createNotificationChannel(channel)
    }

    companion object {
        const val NOTIFICATION_ID = 1
        private const val CHANNEL_ID = "mission_tracking"
    }
}
