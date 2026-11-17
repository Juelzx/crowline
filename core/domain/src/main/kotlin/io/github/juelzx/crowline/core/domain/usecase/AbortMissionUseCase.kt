package io.github.juelzx.crowline.core.domain.usecase

import io.github.juelzx.crowline.core.domain.repository.MissionRepository
import io.github.juelzx.crowline.core.domain.tracking.TrackingController
import io.github.juelzx.crowline.core.domain.tracking.TrackingStatus
import io.github.juelzx.crowline.core.model.MissionStatus
import javax.inject.Inject

/**
 * Gives up a mission. While it is tracked, the tracking service stops and stores the status
 * itself; a paused or planned mission has no service to tell, so the status is written here.
 */
class AbortMissionUseCase @Inject constructor(
    private val missionRepository: MissionRepository,
    private val trackingController: TrackingController,
) {
    suspend operator fun invoke(missionId: Long) {
        val status = trackingController.status.value
        if (status is TrackingStatus.Running && status.live.missionId == missionId) {
            trackingController.abort()
        } else {
            missionRepository.updateStatus(missionId, MissionStatus.ABORTED)
        }
    }
}
