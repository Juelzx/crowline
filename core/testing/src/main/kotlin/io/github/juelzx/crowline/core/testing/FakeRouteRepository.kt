package io.github.juelzx.crowline.core.testing

import io.github.juelzx.crowline.core.domain.repository.RouteRepository
import io.github.juelzx.crowline.core.model.GeoPoint
import io.github.juelzx.crowline.core.model.Route
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** In-memory [RouteRepository]; new routes get ids after the highest existing one. */
class FakeRouteRepository(
    initial: List<Route> = emptyList(),
    private val nowMillis: () -> Long = { 0L },
) : RouteRepository {

    private val routes = MutableStateFlow(initial)
    private var nextId = (initial.maxOfOrNull(Route::id) ?: 0L) + 1

    val current: List<Route> get() = routes.value

    override fun observeRoutes(): Flow<List<Route>> = routes

    override fun observeRoute(id: Long): Flow<Route?> = routes.map { list -> list.find { it.id == id } }

    override suspend fun createRoute(
        name: String,
        start: GeoPoint,
        end: GeoPoint,
        placeLabel: String?,
        saved: Boolean,
    ): Long =
        saveRoute(
            Route(
                name = name,
                start = start,
                end = end,
                createdAtMillis = nowMillis(),
                placeLabel = placeLabel,
                saved = saved,
            ),
        )

    override suspend fun saveRoute(route: Route): Long {
        val id = if (route.id == 0L) nextId++ else route.id
        routes.value = routes.value.filterNot { it.id == id } + route.copy(id = id)
        return id
    }

    override suspend fun deleteRoute(id: Long) {
        routes.value = routes.value.filterNot { it.id == id }
    }
}
