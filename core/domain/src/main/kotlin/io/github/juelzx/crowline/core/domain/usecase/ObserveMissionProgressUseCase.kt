package io.github.juelzx.crowline.core.domain.usecase

import io.github.juelzx.crowline.core.domain.geo.StraightLine
import io.github.juelzx.crowline.core.domain.repository.MissionRepository
import io.github.juelzx.crowline.core.domain.repository.RouteRepository
import io.github.juelzx.crowline.core.domain.repository.TrackRepository
import io.github.juelzx.crowline.core.domain.scoring.CalculateMissionScoreUseCase
import io.github.juelzx.crowline.core.model.GeoPoint
import io.github.juelzx.crowline.core.model.LocationSample
import io.github.juelzx.crowline.core.model.Mission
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
 */
data class MissionProgress(
    val mission: Mission,
    val route: Route,
    val track: List<List<GeoPoint>>,
    val score: MissionScore,
)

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
        val score = if (startedAt == null) {
            MissionScore.EMPTY
        } else {
            val scored = track
                .map { segment -> segment.filter { it.timestampMillis >= startedAt }.map(LocationSample::point) }
                .filter { it.isNotEmpty() }
            calculateScore(StraightLine(route.start, route.end), scored)
        }
        return MissionProgress(
            mission = mission,
            route = route,
            track = track.map { segment -> segment.map(LocationSample::point) },
            score = score,
        )
    }
}
