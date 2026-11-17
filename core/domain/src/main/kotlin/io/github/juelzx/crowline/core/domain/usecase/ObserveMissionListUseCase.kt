package io.github.juelzx.crowline.core.domain.usecase

import io.github.juelzx.crowline.core.domain.geo.StraightLine
import io.github.juelzx.crowline.core.domain.repository.MissionRepository
import io.github.juelzx.crowline.core.domain.repository.RouteRepository
import io.github.juelzx.crowline.core.model.Mission
import io.github.juelzx.crowline.core.model.MissionResult
import io.github.juelzx.crowline.core.model.Route
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

/**
 * One row of the mission list.
 *
 * @property result stored final score; `null` unless the mission was finished.
 */
data class MissionListItem(
    val mission: Mission,
    val route: Route,
    val lengthMeters: Double,
    val result: MissionResult?,
)

/** All missions with their route and stored result, newest first. */
class ObserveMissionListUseCase @Inject constructor(
    private val missionRepository: MissionRepository,
    private val routeRepository: RouteRepository,
) {
    operator fun invoke(): Flow<List<MissionListItem>> = combine(
        missionRepository.observeMissions(),
        routeRepository.observeRoutes(),
        missionRepository.observeResults(),
    ) { missions, routes, results ->
        val routesById = routes.associateBy(Route::id)
        missions
            .mapNotNull { mission ->
                routesById[mission.routeId]?.let { route ->
                    MissionListItem(
                        mission = mission,
                        route = route,
                        lengthMeters = StraightLine(route.start, route.end).lengthMeters,
                        result = results[mission.id],
                    )
                }
            }
            .sortedByDescending { it.mission.createdAtMillis }
    }
}
