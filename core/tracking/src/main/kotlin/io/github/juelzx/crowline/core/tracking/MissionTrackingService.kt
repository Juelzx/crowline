package io.github.juelzx.crowline.core.tracking

import android.Manifest
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import dagger.hilt.android.AndroidEntryPoint
import io.github.juelzx.crowline.core.domain.repository.MissionRepository
import io.github.juelzx.crowline.core.domain.tracking.RunMissionTrackingUseCase
import io.github.juelzx.crowline.core.domain.tracking.TrackingStatus
import io.github.juelzx.crowline.core.domain.tracking.VoiceAlertPolicy
import io.github.juelzx.crowline.core.domain.tracking.VoiceAlertState
import io.github.juelzx.crowline.core.model.MissionStatus
import io.github.juelzx.crowline.core.tracking.di.ApplicationScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Foreground service (type `location`) that keeps a mission tracked while the screen is off.
 *
 * Lifecycle of the mission status:
 * - start/resume -> ACTIVE (set by [RunMissionTrackingUseCase])
 * - end point reached -> FINISHED (set by the use case), service stops itself
 * - pause / abort command -> PAUSED / ABORTED, service stops
 * - service destroyed unexpectedly or tracking error -> PAUSED, so the mission can be resumed
 */
@AndroidEntryPoint
class MissionTrackingService : Service() {

    @Inject internal lateinit var runMissionTracking: RunMissionTrackingUseCase

    @Inject internal lateinit var missionRepository: MissionRepository

    @Inject internal lateinit var statusHolder: TrackingStatusHolder

    @Inject internal lateinit var notifications: TrackingNotifications

    /** Outlives the service, so final status writes are not cancelled with it. */
    @Inject
    @ApplicationScope
    internal lateinit var applicationScope: CoroutineScope

    @Inject internal lateinit var voiceAnnouncer: VoiceAnnouncer

    private val voiceAlertPolicy = VoiceAlertPolicy()
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var trackingJob: Job? = null
    private var currentMissionId: Long? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startTracking(intent.getLongExtra(EXTRA_MISSION_ID, NO_MISSION))
            ACTION_PAUSE -> endSession(MissionStatus.PAUSED)
            ACTION_ABORT -> endSession(MissionStatus.ABORTED)
            else -> stopIfIdle()
        }
        // Location FGS may not be restarted from the background, so never ask the system to.
        return START_NOT_STICKY
    }

    private fun startTracking(missionId: Long) {
        // startForegroundService() requires startForeground() in every case, even when bailing out.
        promoteToForeground()
        if (missionId == NO_MISSION || !hasLocationPermission()) {
            Log.w(TAG, "Not tracking: missionId=$missionId, permission=${hasLocationPermission()}")
            stopIfIdle()
            return
        }
        if (missionId == currentMissionId && trackingJob?.isActive == true) return

        currentMissionId?.let { previous -> writeStatus(previous, MissionStatus.PAUSED) }
        trackingJob?.cancel()
        currentMissionId = missionId

        voiceAnnouncer.open()
        trackingJob = serviceScope.launch {
            var alertState = VoiceAlertState()
            runMissionTracking(missionId)
                .catch { error ->
                    Log.e(TAG, "Tracking of mission $missionId failed", error)
                    writeStatus(missionId, MissionStatus.PAUSED)
                }
                .collect { live ->
                    statusHolder.update(TrackingStatus.Running(live))
                    notifications.update(live)
                    val (nextAlertState, alert) = voiceAlertPolicy.next(alertState, live)
                    alertState = nextAlertState
                    alert?.let(voiceAnnouncer::announce)
                }
            // Completed: finished or failed. Either way the session is over.
            if (currentMissionId == missionId) shutDown()
        }
    }

    private fun endSession(status: MissionStatus) {
        val missionId = currentMissionId
        trackingJob?.cancel()
        if (missionId != null) writeStatus(missionId, status)
        shutDown()
    }

    private fun stopIfIdle() {
        if (currentMissionId == null) shutDown()
    }

    private fun shutDown() {
        currentMissionId = null
        trackingJob = null
        statusHolder.update(TrackingStatus.Idle)
        voiceAnnouncer.release()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        // Killed without a pause/abort command (e.g. by the system): keep the mission resumable.
        currentMissionId?.let { writeStatus(it, MissionStatus.PAUSED) }
        statusHolder.update(TrackingStatus.Idle)
        voiceAnnouncer.release()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun writeStatus(missionId: Long, status: MissionStatus) {
        applicationScope.launch { missionRepository.updateStatus(missionId, status) }
    }

    private fun promoteToForeground() {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
        } else {
            0
        }
        ServiceCompat.startForeground(this, TrackingNotifications.NOTIFICATION_ID, notifications.initial(), type)
    }

    private fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    companion object {
        internal const val ACTION_START = "io.github.juelzx.crowline.tracking.START"
        internal const val ACTION_PAUSE = "io.github.juelzx.crowline.tracking.PAUSE"
        internal const val ACTION_ABORT = "io.github.juelzx.crowline.tracking.ABORT"
        private const val EXTRA_MISSION_ID = "mission_id"
        private const val NO_MISSION = -1L
        private const val TAG = "MissionTracking"

        internal fun startIntent(context: Context, missionId: Long): Intent =
            commandIntent(context, ACTION_START).putExtra(EXTRA_MISSION_ID, missionId)

        internal fun commandIntent(context: Context, action: String): Intent =
            Intent(context, MissionTrackingService::class.java).setAction(action)
    }
}
