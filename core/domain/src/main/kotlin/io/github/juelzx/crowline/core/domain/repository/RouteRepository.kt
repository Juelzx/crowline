package io.github.juelzx.crowline.core.domain.repository

import io.github.juelzx.crowline.core.model.GeoPoint
import io.github.juelzx.crowline.core.model.Route
import kotlinx.coroutines.flow.Flow

interface RouteRepository {
    fun observeRoutes(): Flow<List<Route>>

    fun observeRoute(id: Long): Flow<Route?>

    /** Stores a new route stamped with the current time and returns its id. */
    suspend fun createRoute(
        name: String,
        start: GeoPoint,
        end: GeoPoint,
        placeLabel: String?,
        saved: Boolean = false,
    ): Long

    /** Inserts or updates [route] and returns its id. */
    suspend fun saveRoute(route: Route): Long

    suspend fun deleteRoute(id: Long)
}
