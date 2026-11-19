package io.github.juelzx.crowline.core.domain.usecase

import io.github.juelzx.crowline.core.domain.geo.StraightLine
import io.github.juelzx.crowline.core.domain.repository.MissionRepository
import io.github.juelzx.crowline.core.domain.repository.RouteRepository
import io.github.juelzx.crowline.core.model.Route
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

/**
 * One row of the saved routes list.
 *
 * @property attempts missions started on the route, whatever their outcome.
 */
data class SavedRouteItem(
    val route: Route,
    val lengthMeters: Double,
    val attempts: Int,
)

/** Routes the user saved, newest first. */
class ObserveSavedRoutesUseCase @Inject constructor(
    private val routeRepository: RouteRepository,
    private val missionRepository: MissionRepository,
) {
    operator fun invoke(): Flow<List<SavedRouteItem>> = combine(
        routeRepository.observeRoutes(),
        missionRepository.observeMissions(),
    ) { routes, missions ->
        val attempts = missions.groupingBy { it.routeId }.eachCount()
        routes
            .filter(Route::saved)
            .sortedByDescending(Route::createdAtMillis)
            .map { route ->
                SavedRouteItem(
                    route = route,
                    lengthMeters = StraightLine(route.start, route.end).lengthMeters,
                    attempts = attempts[route.id] ?: 0,
                )
            }
    }
}
