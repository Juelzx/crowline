package io.github.juelzx.crowline.core.domain.scoring

import io.github.juelzx.crowline.core.domain.geo.GeoMath
import io.github.juelzx.crowline.core.domain.geo.StraightLine
import io.github.juelzx.crowline.core.model.DeviationBand
import io.github.juelzx.crowline.core.model.GeoPoint
import io.github.juelzx.crowline.core.model.MissionScore
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.max

/**
 * Scores a walked track against a [StraightLine].
 *
 * The track is weighted by distance walked, not by number of GPS fixes, so standing still or
 * a burst of fixes does not distort the result. Each piece between two consecutive fixes counts
 * with the worse (larger) deviation of its two ends, which is the conservative choice.
 *
 * A track is given as segments: one segment per uninterrupted tracking session. The gap between
 * two segments (e.g. a pause overnight) is not counted as walked distance.
 */
class CalculateMissionScoreUseCase @Inject constructor() {

    operator fun invoke(line: StraightLine, segments: List<List<GeoPoint>>): MissionScore {
        val deviationsBySegment = segments.map { segment -> segment.map { abs(line.locate(it).offsetMeters) } }
        val maxDeviation = deviationsBySegment.flatten().maxOrNull() ?: 0.0
        val pieces = segments.zip(deviationsBySegment, ::piecesOf).flatten()
        val walkedMeters = pieces.sumOf(Piece::meters)

        if (walkedMeters == 0.0) return MissionScore.EMPTY.copy(maxDeviationMeters = maxDeviation)

        return MissionScore(
            walkedMeters = walkedMeters,
            bandShares = DeviationBand.entries.associateWith { band ->
                pieces.filter { it.deviationMeters <= band.maxMeters }.sumOf(Piece::meters) / walkedMeters
            },
            maxDeviationMeters = maxDeviation,
            averageDeviationMeters = pieces.sumOf { it.meters * it.meanDeviationMeters } / walkedMeters,
        )
    }

    private fun piecesOf(segment: List<GeoPoint>, deviations: List<Double>): List<Piece> =
        (1 until segment.size).map { i ->
            Piece(
                meters = GeoMath.haversineMeters(segment[i - 1], segment[i]),
                deviationMeters = max(deviations[i - 1], deviations[i]),
                meanDeviationMeters = (deviations[i - 1] + deviations[i]) / 2,
            )
        }

    /** Track piece between two consecutive fixes; bands use the worse end, the average the mean. */
    private data class Piece(val meters: Double, val deviationMeters: Double, val meanDeviationMeters: Double)
}
