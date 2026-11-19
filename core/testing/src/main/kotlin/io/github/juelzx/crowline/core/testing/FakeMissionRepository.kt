package io.github.juelzx.crowline.core.testing

import io.github.juelzx.crowline.core.domain.repository.MissionRepository
import io.github.juelzx.crowline.core.model.Mission
import io.github.juelzx.crowline.core.model.MissionResult
import io.github.juelzx.crowline.core.model.MissionStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** In-memory [MissionRepository]. */
class FakeMissionRepository : MissionRepository {

    private val missions = MutableStateFlow<Map<Long, Mission>>(emptyMap())
    private var nextId = 1L

    fun put(mission: Mission) {
        missions.value += mission.id to mission
        nextId = maxOf(nextId, mission.id + 1)
    }

    fun get(id: Long): Mission = missions.value.getValue(id)

    val current: List<Mission> get() = missions.value.values.toList()

    override fun observeMissions(): Flow<List<Mission>> = missions.map { it.values.toList() }

    override fun observeMission(id: Long): Flow<Mission?> = missions.map { it[id] }

    override suspend fun createMission(routeId: Long): Long {
        val id = nextId
        put(Mission(id = id, routeId = routeId, status = MissionStatus.PLANNED, createdAtMillis = 0))
        return id
    }

    override suspend fun updateStatus(id: Long, status: MissionStatus) = put(get(id).copy(status = status))

    override suspend fun markStarted(id: Long, atMillis: Long) {
        if (get(id).startedAtMillis == null) put(get(id).copy(startedAtMillis = atMillis))
    }

    private val results = MutableStateFlow<Map<Long, MissionResult>>(emptyMap())

    override suspend fun deleteMission(id: Long) {
        missions.value -= id
        results.value -= id
    }

    override suspend fun saveResult(id: Long, result: MissionResult) {
        results.value += id to result
    }

    override fun observeResults(): Flow<Map<Long, MissionResult>> = results
}
