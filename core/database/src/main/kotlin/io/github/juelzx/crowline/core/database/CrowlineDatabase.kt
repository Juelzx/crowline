package io.github.juelzx.crowline.core.database

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import io.github.juelzx.crowline.core.database.dao.MissionDao
import io.github.juelzx.crowline.core.database.dao.RouteDao
import io.github.juelzx.crowline.core.database.dao.TrackPointDao
import io.github.juelzx.crowline.core.database.model.MissionEntity
import io.github.juelzx.crowline.core.database.model.MissionResultEntity
import io.github.juelzx.crowline.core.database.model.RouteEntity
import io.github.juelzx.crowline.core.database.model.TrackPointEntity

/**
 * Schema history:
 * - 1: routes, missions
 * - 2: track_points, missions.started_at
 * - 3: routes.place_label
 * - 4: mission_results
 * - 5: routes.saved
 */
@Database(
    entities = [RouteEntity::class, MissionEntity::class, TrackPointEntity::class, MissionResultEntity::class],
    version = 5,
    exportSchema = true,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5),
    ],
)
@TypeConverters(Converters::class)
abstract class CrowlineDatabase : RoomDatabase() {
    abstract fun routeDao(): RouteDao

    abstract fun missionDao(): MissionDao

    abstract fun trackPointDao(): TrackPointDao
}
