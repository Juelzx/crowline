package io.github.juelzx.crowline.core.database.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import io.github.juelzx.crowline.core.model.DeviationBand
import io.github.juelzx.crowline.core.model.MissionResult
import io.github.juelzx.crowline.core.model.MissionScore

/** Final score of a finished mission; deleted together with its mission. */
@Entity(
    tableName = "mission_results",
    foreignKeys = [
        ForeignKey(
            entity = MissionEntity::class,
            parentColumns = ["id"],
            childColumns = ["mission_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class MissionResultEntity(
    @PrimaryKey @ColumnInfo(name = "mission_id") val missionId: Long,
    @ColumnInfo(name = "walked_m") val walkedMeters: Double,
    @ColumnInfo(name = "within_25") val within25: Double,
    @ColumnInfo(name = "within_50") val within50: Double,
    @ColumnInfo(name = "within_75") val within75: Double,
    @ColumnInfo(name = "within_100") val within100: Double,
    @ColumnInfo(name = "max_deviation_m") val maxDeviationMeters: Double,
    @ColumnInfo(name = "avg_deviation_m") val averageDeviationMeters: Double,
    @ColumnInfo(name = "moving_ms") val movingMillis: Long,
)

fun MissionResultEntity.asExternalModel() = MissionResult(
    score = MissionScore(
        walkedMeters = walkedMeters,
        bandShares = mapOf(
            DeviationBand.WITHIN_25 to within25,
            DeviationBand.WITHIN_50 to within50,
            DeviationBand.WITHIN_75 to within75,
            DeviationBand.WITHIN_100 to within100,
        ),
        maxDeviationMeters = maxDeviationMeters,
        averageDeviationMeters = averageDeviationMeters,
    ),
    movingMillis = movingMillis,
)

fun MissionResult.asEntity(missionId: Long) = MissionResultEntity(
    missionId = missionId,
    walkedMeters = score.walkedMeters,
    within25 = score.shareWithin(DeviationBand.WITHIN_25),
    within50 = score.shareWithin(DeviationBand.WITHIN_50),
    within75 = score.shareWithin(DeviationBand.WITHIN_75),
    within100 = score.shareWithin(DeviationBand.WITHIN_100),
    maxDeviationMeters = score.maxDeviationMeters,
    averageDeviationMeters = score.averageDeviationMeters,
    movingMillis = movingMillis,
)
