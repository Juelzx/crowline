package io.github.juelzx.crowline.core.domain.usecase

import io.github.juelzx.crowline.core.domain.repository.RouteRepository
import io.github.juelzx.crowline.core.model.GeoPoint
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/** Keeps a line from the planner among the saved routes, without starting a mission on it. */
class SaveRouteUseCase @Inject constructor(
    private val routeRepository: RouteRepository,
) {
    /**
     * @param routeId the saved route the line came from; it is updated (e.g. renamed) instead of
     *   saving a copy, as long as its endpoints are unchanged.
     * @return the id of the saved route.
     */
    suspend operator fun invoke(
        routeId: Long?,
        name: String,
        start: GeoPoint,
        end: GeoPoint,
        placeLabel: String?,
    ): Long {
        require(start != end) { "start and end must differ" }
        val existing = routeId
            ?.let { routeRepository.observeRoute(it).first() }
            ?.takeIf { it.start == start && it.end == end }
        return if (existing != null) {
            routeRepository.saveRoute(existing.copy(name = name.trim(), saved = true))
        } else {
            routeRepository.createRoute(name.trim(), start, end, placeLabel, saved = true)
        }
    }
}
