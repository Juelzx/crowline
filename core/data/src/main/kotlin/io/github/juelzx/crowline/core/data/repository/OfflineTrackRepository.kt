package io.github.juelzx.crowline.core.data.repository

import io.github.juelzx.crowline.core.database.dao.TrackPointDao
import io.github.juelzx.crowline.core.database.model.asExternalModel
import io.github.juelzx.crowline.core.database.model.asTrackPointEntity
import io.github.juelzx.crowline.core.domain.repository.TrackRepository
import io.github.juelzx.crowline.core.model.LocationSample
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

internal class OfflineTrackRepository @Inject constructor(
    private val trackPointDao: TrackPointDao,
) : TrackRepository {

    override fun observeTrack(missionId: Long): Flow<List<List<LocationSample>>> =
        trackPointDao.observeByMission(missionId).map { points ->
            // DAO already sorts by segment, so groupBy keeps segment order.
            points.groupBy { it.segment }.values.map { segment -> segment.map { it.asExternalModel() } }
        }

    override suspend fun nextSegmentIndex(missionId: Long): Int =
        trackPointDao.maxSegment(missionId)?.plus(1) ?: 0

    override suspend fun appendSample(missionId: Long, segment: Int, sample: LocationSample) =
        trackPointDao.insert(sample.asTrackPointEntity(missionId, segment))
}
