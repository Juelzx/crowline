package io.github.juelzx.crowline.core.domain.usecase

import io.github.juelzx.crowline.core.model.GeoPoint
import io.github.juelzx.crowline.core.model.Route
import io.github.juelzx.crowline.core.testing.FakeRouteRepository
import kotlinx.coroutines.flow.first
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
        start = GeoPoint(51.16, 10.45),
        end = GeoPoint(51.20, 10.50),
        createdAtMillis = createdAt,
    )
}
