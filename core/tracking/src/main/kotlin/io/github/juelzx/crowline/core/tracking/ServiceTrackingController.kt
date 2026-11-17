package io.github.juelzx.crowline.core.tracking

import android.content.Context
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.juelzx.crowline.core.domain.tracking.TrackingController
import io.github.juelzx.crowline.core.domain.tracking.TrackingStatus
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

internal class ServiceTrackingController @Inject constructor(
    @param:ApplicationContext private val context: Context,
    statusHolder: TrackingStatusHolder,
) : TrackingController {

    override val status: StateFlow<TrackingStatus> = statusHolder.status

    override fun start(missionId: Long) {
        ContextCompat.startForegroundService(context, MissionTrackingService.startIntent(context, missionId))
    }

    override fun pause() = sendIfRunning(MissionTrackingService.ACTION_PAUSE)

    override fun abort() = sendIfRunning(MissionTrackingService.ACTION_ABORT)

    private fun sendIfRunning(action: String) {
        if (status.value is TrackingStatus.Running) {
            context.startService(MissionTrackingService.commandIntent(context, action))
        }
    }
}
