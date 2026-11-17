package io.github.juelzx.crowline.core.domain.repository

import io.github.juelzx.crowline.core.model.Mission
import io.github.juelzx.crowline.core.model.MissionResult
import io.github.juelzx.crowline.core.model.MissionStatus
import kotlinx.coroutines.flow.Flow

interface MissionRepository {
    /** All missions, newest first. */
    fun observeMissions(): Flow<List<Mission>>

    fun observeMission(id: Long): Flow<Mission?>

    /** Creates a new [MissionStatus.PLANNED] mission for [routeId] and returns its id. */
    suspend fun createMission(routeId: Long): Long

    suspend fun updateStatus(id: Long, status: MissionStatus)

    /** Records the first arrival at the start point; later calls are ignored. */
    suspend fun markStarted(id: Long, atMillis: Long)

    /** Deletes the mission with its track and result; the route stays for further attempts. */
    suspend fun deleteMission(id: Long)

    /** Stores (or replaces) the outcome of a mission. */
    suspend fun saveResult(id: Long, result: MissionResult)

    /** Stored results by mission id; missions without one are absent. */
    fun observeResults(): Flow<Map<Long, MissionResult>>
}
