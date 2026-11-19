package io.github.juelzx.crowline.core.domain.usecase

import io.github.juelzx.crowline.core.domain.repository.MissionRepository
import io.github.juelzx.crowline.core.domain.repository.RouteRepository
import io.github.juelzx.crowline.core.model.GeoPoint
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * Plans a mission on a line from the planner: on the saved route it came from, or else on a new
 * route that stays out of the saved list.
 */
class CreateLineMissionUseCase @Inject constructor(
    private val routeRepository: RouteRepository,
    private val missionRepository: MissionRepository,
) {
    /**
     * @param routeId the saved route the line came from; reused (and renamed if the name changed)
     *   as long as its endpoints are unchanged, so all attempts on it stay together.
     * @return the id of the new mission.
     */
    suspend operator fun invoke(
        name: String,
        start: GeoPoint,
        end: GeoPoint,
        placeLabel: String?,
        routeId: Long? = null,
    ): Long {
        require(start != end) { "start and end must differ" }
        val existing = routeId
            ?.let { routeRepository.observeRoute(it).first() }
            ?.takeIf { it.start == start && it.end == end }
        val missionRouteId = if (existing != null) {
            if (existing.name != name.trim()) routeRepository.saveRoute(existing.copy(name = name.trim()))
            existing.id
        } else {
            routeRepository.createRoute(name = name.trim(), start = start, end = end, placeLabel = placeLabel)
        }
        return missionRepository.createMission(missionRouteId)
    }
}
