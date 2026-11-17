package io.github.juelzx.crowline.core.database.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import io.github.juelzx.crowline.core.model.GeoPoint
import io.github.juelzx.crowline.core.model.LocationSample

/**
 * One recorded GPS fix. [segment] numbers the uninterrupted tracking sessions of a mission
 * (0, 1, 2, ...); a new segment starts after every pause.
 */
@Entity(
    tableName = "track_points",
    foreignKeys = [
        ForeignKey(
            entity = MissionEntity::class,
            parentColumns = ["id"],
            childColumns = ["mission_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("mission_id", "segment")],
)
data class TrackPointEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "mission_id") val missionId: Long,
    val segment: Int,
    val latitude: Double,
    val longitude: Double,
    @ColumnInfo(name = "accuracy_m") val accuracyMeters: Float,
    @ColumnInfo(name = "timestamp") val timestampMillis: Long,
)

fun TrackPointEntity.asExternalModel() = LocationSample(
    point = GeoPoint(latitude, longitude),
    accuracyMeters = accuracyMeters,
    timestampMillis = timestampMillis,
)

fun LocationSample.asTrackPointEntity(missionId: Long, segment: Int) = TrackPointEntity(
    missionId = missionId,
    segment = segment,
    latitude = point.latitude,
    longitude = point.longitude,
    accuracyMeters = accuracyMeters,
    timestampMillis = timestampMillis,
)
