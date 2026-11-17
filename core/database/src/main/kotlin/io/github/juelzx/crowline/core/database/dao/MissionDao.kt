package io.github.juelzx.crowline.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import io.github.juelzx.crowline.core.database.model.MissionEntity
import io.github.juelzx.crowline.core.database.model.MissionResultEntity
import io.github.juelzx.crowline.core.model.MissionStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface MissionDao {
    @Query("SELECT * FROM missions ORDER BY created_at DESC")
    fun observeAll(): Flow<List<MissionEntity>>

    @Query("SELECT * FROM missions WHERE id = :id")
    fun observeById(id: Long): Flow<MissionEntity?>

    @Insert
    suspend fun insert(mission: MissionEntity): Long

    @Query("UPDATE missions SET status = :status, finished_at = :finishedAtMillis WHERE id = :id")
    suspend fun updateStatus(id: Long, status: MissionStatus, finishedAtMillis: Long?)

    /** Only the first arrival at the start point counts. */
    @Query("UPDATE missions SET started_at = :startedAtMillis WHERE id = :id AND started_at IS NULL")
    suspend fun markStarted(id: Long, startedAtMillis: Long)

    /** Track points and the result go with it (foreign keys cascade). */
    @Query("DELETE FROM missions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Upsert
    suspend fun upsertResult(result: MissionResultEntity)

    @Query("SELECT * FROM mission_results")
    fun observeResults(): Flow<List<MissionResultEntity>>
}
