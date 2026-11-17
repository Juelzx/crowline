package io.github.juelzx.crowline.core.database

import androidx.room.TypeConverter
import io.github.juelzx.crowline.core.model.MissionStatus

internal class Converters {
    @TypeConverter
    fun missionStatusToString(status: MissionStatus): String = status.name

    @TypeConverter
    fun stringToMissionStatus(value: String): MissionStatus = MissionStatus.valueOf(value)
}
