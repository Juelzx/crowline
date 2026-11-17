package io.github.juelzx.crowline.core.domain.repository

import io.github.juelzx.crowline.core.model.Mission
import io.github.juelzx.crowline.core.model.MissionStatus
import kotlinx.coroutines.flow.Flow

interface MissionRepository {
    fun observeMissions(): Flow<List<Mission>>

    fun observeMission(id: Long): Flow<Mission?>

    /** Creates a new [MissionStatus.PLANNED] mission for [routeId] and returns its id. */
    suspend fun createMission(routeId: Long): Long

    suspend fun updateStatus(id: Long, status: MissionStatus)

    /** Records the first arrival at the start point; later calls are ignored. */
    suspend fun markStarted(id: Long, atMillis: Long)
}
