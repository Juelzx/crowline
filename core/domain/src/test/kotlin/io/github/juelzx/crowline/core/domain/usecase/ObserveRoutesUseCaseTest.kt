package io.github.juelzx.crowline.core.domain.usecase

import io.github.juelzx.crowline.core.domain.repository.RouteRepository
import io.github.juelzx.crowline.core.model.GeoPoint
import io.github.juelzx.crowline.core.model.Route
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ObserveRoutesUseCaseTest {

    @Test
    fun `routes are emitted newest first`() = runTest {
        val repository = FakeRouteRepository(
            listOf(route(id = 1, createdAt = 100), route(id = 2, createdAt = 300), route(id = 3, createdAt = 200)),
        )

        val routes = ObserveRoutesUseCase(repository)().first()

        assertEquals(listOf(2L, 3L, 1L), routes.map(Route::id))
    }

    private fun route(id: Long, createdAt: Long) = Route(
        id = id,
        name = "Route $id",
        start = GeoPoint(49.25, 7.36),
        end = GeoPoint(49.30, 7.40),
        createdAtMillis = createdAt,
    )
}

private class FakeRouteRepository(initial: List<Route>) : RouteRepository {
    private val routes = MutableStateFlow(initial)

    override fun observeRoutes(): Flow<List<Route>> = routes

    override fun observeRoute(id: Long): Flow<Route?> = routes.map { list -> list.find { it.id == id } }

    override suspend fun saveRoute(route: Route): Long {
        routes.value = routes.value.filterNot { it.id == route.id } + route
        return route.id
    }

    override suspend fun deleteRoute(id: Long) {
        routes.value = routes.value.filterNot { it.id == id }
    }
}
