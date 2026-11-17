package io.github.juelzx.crowline.core.database.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import io.github.juelzx.crowline.core.model.Mission
import io.github.juelzx.crowline.core.model.MissionStatus

@Entity(
    tableName = "missions",
    foreignKeys = [
        ForeignKey(
            entity = RouteEntity::class,
            parentColumns = ["id"],
            childColumns = ["route_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("route_id")],
)
data class MissionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "route_id") val routeId: Long,
    val status: MissionStatus,
    @ColumnInfo(name = "created_at") val createdAtMillis: Long,
    @ColumnInfo(name = "started_at") val startedAtMillis: Long? = null,
    @ColumnInfo(name = "finished_at") val finishedAtMillis: Long?,
)

fun MissionEntity.asExternalModel() = Mission(
    id = id,
    routeId = routeId,
    status = status,
    createdAtMillis = createdAtMillis,
    startedAtMillis = startedAtMillis,
    finishedAtMillis = finishedAtMillis,
)
