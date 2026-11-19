package io.github.juelzx.crowline.core.domain.usecase

import io.github.juelzx.crowline.core.domain.repository.MissionRepository
import io.github.juelzx.crowline.core.domain.repository.RouteRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * Takes a route off the saved list. Missions already walked on it still need it for their map
 * and score, so the route itself is only deleted when no mission uses it.
 */
class RemoveSavedRouteUseCase @Inject constructor(
    private val routeRepository: RouteRepository,
    private val missionRepository: MissionRepository,
) {
    suspend operator fun invoke(routeId: Long) {
        val route = routeRepository.observeRoute(routeId).first() ?: return
        val walked = missionRepository.observeMissions().first().any { it.routeId == routeId }
        if (walked) {
            routeRepository.saveRoute(route.copy(saved = false))
        } else {
            routeRepository.deleteRoute(routeId)
        }
    }
}
