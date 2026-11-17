package io.github.juelzx.crowline.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import io.github.juelzx.crowline.core.database.model.TrackPointEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackPointDao {
    @Insert
    suspend fun insert(point: TrackPointEntity)

    @Query("SELECT * FROM track_points WHERE mission_id = :missionId ORDER BY segment, timestamp, id")
    fun observeByMission(missionId: Long): Flow<List<TrackPointEntity>>

    @Query("SELECT MAX(segment) FROM track_points WHERE mission_id = :missionId")
    suspend fun maxSegment(missionId: Long): Int?
}
