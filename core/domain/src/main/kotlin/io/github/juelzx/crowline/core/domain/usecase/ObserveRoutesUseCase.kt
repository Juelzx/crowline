package io.github.juelzx.crowline.core.domain.usecase

import io.github.juelzx.crowline.core.domain.repository.RouteRepository
import io.github.juelzx.crowline.core.model.Route
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** All saved routes, newest first. */
class ObserveRoutesUseCase @Inject constructor(
    private val routeRepository: RouteRepository,
) {
    operator fun invoke(): Flow<List<Route>> =
        routeRepository.observeRoutes().map { routes -> routes.sortedByDescending(Route::createdAtMillis) }
}
