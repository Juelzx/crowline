package io.github.juelzx.crowline.core.domain.usecase

import io.github.juelzx.crowline.core.domain.repository.MissionRepository
import io.github.juelzx.crowline.core.domain.repository.RouteRepository
import io.github.juelzx.crowline.core.model.GeoPoint
import javax.inject.Inject

/** Saves a line drawn in the planner as a new route and creates the first mission on it. */
class CreateLineMissionUseCase @Inject constructor(
    private val routeRepository: RouteRepository,
    private val missionRepository: MissionRepository,
) {
    /** @return the id of the new mission. */
    suspend operator fun invoke(name: String, start: GeoPoint, end: GeoPoint, placeLabel: String?): Long {
        require(start != end) { "start and end must differ" }
        val routeId = routeRepository.createRoute(
            name = name.trim(),
            start = start,
            end = end,
            placeLabel = placeLabel,
        )
        return missionRepository.createMission(routeId)
    }
}
