package io.github.juelzx.crowline.core.data.repository

import io.github.juelzx.crowline.core.database.dao.RouteDao
import io.github.juelzx.crowline.core.database.model.RouteEntity
import io.github.juelzx.crowline.core.database.model.asEntity
import io.github.juelzx.crowline.core.database.model.asExternalModel
import io.github.juelzx.crowline.core.domain.repository.RouteRepository
import io.github.juelzx.crowline.core.model.GeoPoint
import io.github.juelzx.crowline.core.model.Route
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** Routes live only on the device; there is no backend. */
internal class OfflineRouteRepository @Inject constructor(
    private val routeDao: RouteDao,
    private val clock: Clock,
) : RouteRepository {

    override fun observeRoutes(): Flow<List<Route>> =
        routeDao.observeAll().map { entities -> entities.map(RouteEntity::asExternalModel) }

    override fun observeRoute(id: Long): Flow<Route?> =
        routeDao.observeById(id).map { it?.asExternalModel() }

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
                createdAtMillis = clock.nowMillis(),
                placeLabel = placeLabel,
                saved = saved,
            ),
        )

    override suspend fun saveRoute(route: Route): Long {
        val rowId = routeDao.upsert(route.asEntity())
        return if (rowId == UPDATED_ROW) route.id else rowId
    }

    override suspend fun deleteRoute(id: Long) = routeDao.deleteById(id)

    private companion object {
        /** Room's @Upsert returns -1 when an existing row was updated. */
        const val UPDATED_ROW = -1L
    }
}
