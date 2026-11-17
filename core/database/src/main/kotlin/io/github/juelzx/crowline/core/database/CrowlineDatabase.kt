package io.github.juelzx.crowline.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import io.github.juelzx.crowline.core.database.dao.MissionDao
import io.github.juelzx.crowline.core.database.dao.RouteDao
import io.github.juelzx.crowline.core.database.model.MissionEntity
import io.github.juelzx.crowline.core.database.model.RouteEntity

@Database(
    entities = [RouteEntity::class, MissionEntity::class],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class CrowlineDatabase : RoomDatabase() {
    abstract fun routeDao(): RouteDao

    abstract fun missionDao(): MissionDao
}
