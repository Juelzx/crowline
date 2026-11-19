package io.github.juelzx.crowline.core.database.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import io.github.juelzx.crowline.core.model.GeoPoint
import io.github.juelzx.crowline.core.model.Route

@Entity(tableName = "routes")
data class RouteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    @ColumnInfo(name = "start_lat") val startLat: Double,
    @ColumnInfo(name = "start_lng") val startLng: Double,
    @ColumnInfo(name = "end_lat") val endLat: Double,
    @ColumnInfo(name = "end_lng") val endLng: Double,
    @ColumnInfo(name = "created_at") val createdAtMillis: Long,
    @ColumnInfo(name = "place_label") val placeLabel: String? = null,
    @ColumnInfo(name = "saved", defaultValue = "0") val saved: Boolean = false,
)

fun RouteEntity.asExternalModel() = Route(
    id = id,
    name = name,
    start = GeoPoint(startLat, startLng),
    end = GeoPoint(endLat, endLng),
    createdAtMillis = createdAtMillis,
    placeLabel = placeLabel,
    saved = saved,
)

fun Route.asEntity() = RouteEntity(
    id = id,
    name = name,
    startLat = start.latitude,
    startLng = start.longitude,
    endLat = end.latitude,
    endLng = end.longitude,
    createdAtMillis = createdAtMillis,
    placeLabel = placeLabel,
    saved = saved,
)
