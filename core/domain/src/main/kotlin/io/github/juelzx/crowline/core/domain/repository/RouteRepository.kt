package io.github.juelzx.crowline.core.domain.repository

import io.github.juelzx.crowline.core.model.Route
import kotlinx.coroutines.flow.Flow

interface RouteRepository {
    fun observeRoutes(): Flow<List<Route>>

    fun observeRoute(id: Long): Flow<Route?>

    /** Inserts or updates [route] and returns its id. */
    suspend fun saveRoute(route: Route): Long

    suspend fun deleteRoute(id: Long)
}
