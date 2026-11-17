package io.github.juelzx.crowline.core.domain.usecase

import io.github.juelzx.crowline.core.domain.repository.MissionRepository
import javax.inject.Inject

/** "Walk it again": a fresh mission on an existing route. Returns the new mission id. */
class StartNewAttemptUseCase @Inject constructor(
    private val missionRepository: MissionRepository,
) {
    suspend operator fun invoke(routeId: Long): Long = missionRepository.createMission(routeId)
}
