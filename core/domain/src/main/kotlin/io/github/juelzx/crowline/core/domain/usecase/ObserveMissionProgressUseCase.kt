package io.github.juelzx.crowline.core.domain.usecase

import io.github.juelzx.crowline.core.domain.geo.StraightLine
import io.github.juelzx.crowline.core.domain.repository.MissionRepository
import io.github.juelzx.crowline.core.domain.repository.RouteRepository
import io.github.juelzx.crowline.core.domain.repository.TrackRepository
import io.github.juelzx.crowline.core.domain.scoring.CalculateMissionScoreUseCase
import io.github.juelzx.crowline.core.model.GeoPoint
import io.github.juelzx.crowline.core.model.LocationSample
import io.github.juelzx.crowline.core.model.Mission
import io.github.juelzx.crowline.core.model.MissionResult
import io.github.juelzx.crowline.core.model.MissionScore
import io.github.juelzx.crowline.core.model.Route
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import javax.inject.Inject

/**
 * Everything a mission screen shows besides the live GPS fix.
 *
 * @property track the whole walked track including the approach to A, one list per segment.
 * @property score computed from the part walked after reaching A only.
 * @property movingMillis time on course since reaching A; gaps between segments (pauses) excluded.
 */
data class MissionProgress(
    val mission: Mission,
    val route: Route,
    val track: List<List<GeoPoint>>,
    val score: MissionScore,
    val movingMillis: Long = 0,
) {
    val result: MissionResult get() = MissionResult(score, movingMillis)
}

/** Keeps [MissionProgress] up to date while the mission is tracked. `null` if mission or route is missing. */
class ObserveMissionProgressUseCase @Inject constructor(
    private val missionRepository: MissionRepository,
    private val routeRepository: RouteRepository,
    private val trackRepository: TrackRepository,
    private val calculateScore: CalculateMissionScoreUseCase,
) {

    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(missionId: Long): Flow<MissionProgress?> =
        missionRepository.observeMission(missionId).flatMapLatest { mission ->
            if (mission == null) {
                flowOf(null)
            } else {
                combine(
                    routeRepository.observeRoute(mission.routeId),
                    trackRepository.observeTrack(missionId),
                ) { route, track -> route?.let { progressOf(mission, it, track) } }
            }
        }

    private fun progressOf(mission: Mission, route: Route, track: List<List<LocationSample>>): MissionProgress {
        val startedAt = mission.startedAtMillis
        val scored = if (startedAt == null) {
            emptyList()
        } else {
            track.map { segment -> segment.filter { it.timestampMillis >= startedAt } }.filter { it.isNotEmpty() }
        }
        val score = if (scored.isEmpty()) {
            MissionScore.EMPTY
        } else {
            calculateScore(StraightLine(route.start, route.end), scored.map { it.map(LocationSample::point) })
        }
        return MissionProgress(
            mission = mission,
            route = route,
            track = track.map { segment -> segment.map(LocationSample::point) },
            score = score,
            movingMillis = scored.sumOf { it.last().timestampMillis - it.first().timestampMillis },
        )
    }
}
