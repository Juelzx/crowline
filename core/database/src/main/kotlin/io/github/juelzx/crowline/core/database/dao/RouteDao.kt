package io.github.juelzx.crowline.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import io.github.juelzx.crowline.core.database.model.RouteEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RouteDao {
    @Query("SELECT * FROM routes")
    fun observeAll(): Flow<List<RouteEntity>>

    @Query("SELECT * FROM routes WHERE id = :id")
    fun observeById(id: Long): Flow<RouteEntity?>

    /** Returns the new row id on insert, or -1 on update. */
    @Upsert
    suspend fun upsert(route: RouteEntity): Long

    @Query("DELETE FROM routes WHERE id = :id")
    suspend fun deleteById(id: Long)
}
