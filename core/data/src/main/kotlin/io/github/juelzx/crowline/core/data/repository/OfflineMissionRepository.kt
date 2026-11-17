package io.github.juelzx.crowline.core.data.repository

import io.github.juelzx.crowline.core.database.dao.MissionDao
import io.github.juelzx.crowline.core.database.model.MissionEntity
import io.github.juelzx.crowline.core.database.model.asEntity
import io.github.juelzx.crowline.core.database.model.asExternalModel
import io.github.juelzx.crowline.core.domain.repository.MissionRepository
import io.github.juelzx.crowline.core.model.Mission
import io.github.juelzx.crowline.core.model.MissionResult
import io.github.juelzx.crowline.core.model.MissionStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

internal class OfflineMissionRepository @Inject constructor(
    private val missionDao: MissionDao,
    private val clock: Clock,
) : MissionRepository {

    override fun observeMissions(): Flow<List<Mission>> =
        missionDao.observeAll().map { entities -> entities.map(MissionEntity::asExternalModel) }

    override fun observeMission(id: Long): Flow<Mission?> =
        missionDao.observeById(id).map { it?.asExternalModel() }

    override suspend fun createMission(routeId: Long): Long = missionDao.insert(
        MissionEntity(
            routeId = routeId,
            status = MissionStatus.PLANNED,
            createdAtMillis = clock.nowMillis(),
            finishedAtMillis = null,
        ),
    )

    override suspend fun updateStatus(id: Long, status: MissionStatus) {
        val isTerminal = status == MissionStatus.FINISHED || status == MissionStatus.ABORTED
        missionDao.updateStatus(id, status, finishedAtMillis = if (isTerminal) clock.nowMillis() else null)
    }

    override suspend fun markStarted(id: Long, atMillis: Long) = missionDao.markStarted(id, atMillis)

    override suspend fun deleteMission(id: Long) = missionDao.deleteById(id)

    override suspend fun saveResult(id: Long, result: MissionResult) = missionDao.upsertResult(result.asEntity(id))

    override fun observeResults(): Flow<Map<Long, MissionResult>> =
        missionDao.observeResults().map { entities ->
            entities.associate { it.missionId to it.asExternalModel() }
        }
}
