package io.github.juelzx.crowline.core.domain.usecase

import io.github.juelzx.crowline.core.domain.repository.MissionRepository
import io.github.juelzx.crowline.core.domain.tracking.TrackingController
import io.github.juelzx.crowline.core.domain.tracking.TrackingStatus
import javax.inject.Inject

/** Deletes a mission with its track and result, unless it is being tracked right now. */
class DeleteMissionUseCase @Inject constructor(
    private val missionRepository: MissionRepository,
    private val trackingController: TrackingController,
) {
    /** @return `false` if the mission is being tracked and was left alone. */
    suspend operator fun invoke(missionId: Long): Boolean {
        val status = trackingController.status.value
        if (status is TrackingStatus.Running && status.live.missionId == missionId) return false
        missionRepository.deleteMission(missionId)
        return true
    }
}
