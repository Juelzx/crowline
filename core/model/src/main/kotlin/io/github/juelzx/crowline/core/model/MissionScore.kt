package io.github.juelzx.crowline.core.model

/**
 * Result of a mission.
 *
 * @property walkedMeters distance actually walked (pauses excluded).
 * @property bandShares share (0..1) of [walkedMeters] that stayed within each band. Bands are
 *   cumulative: everything within 25 m also counts as within 50 m.
 * @property maxDeviationMeters largest absolute distance from the line.
 * @property averageDeviationMeters distance-weighted average distance from the line.
 */
data class MissionScore(
    val walkedMeters: Double,
    val bandShares: Map<DeviationBand, Double>,
    val maxDeviationMeters: Double,
    val averageDeviationMeters: Double = 0.0,
) {
    fun shareWithin(band: DeviationBand): Double = bandShares[band] ?: 0.0

    companion object {
        val EMPTY = MissionScore(
            walkedMeters = 0.0,
            bandShares = DeviationBand.entries.associateWith { 0.0 },
            maxDeviationMeters = 0.0,
        )
    }
}

/**
 * Stored outcome of a finished mission, so lists don't have to re-score whole tracks.
 *
 * @property movingMillis time spent on course, pauses excluded.
 */
data class MissionResult(
    val score: MissionScore,
    val movingMillis: Long,
)
