package io.github.juelzx.crowline.core.domain.tracking

import io.github.juelzx.crowline.core.domain.geo.StraightLine
import io.github.juelzx.crowline.core.domain.location.LocationTracker
import io.github.juelzx.crowline.core.domain.repository.MissionRepository
import io.github.juelzx.crowline.core.domain.repository.RouteRepository
import io.github.juelzx.crowline.core.domain.repository.TrackRepository
import io.github.juelzx.crowline.core.domain.usecase.ObserveMissionProgressUseCase
import io.github.juelzx.crowline.core.model.MissionStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.transformWhile
import javax.inject.Inject

/**
 * Runs one tracking session for a mission: collects GPS fixes, persists the track, records
 * start/finish and emits live progress.
 *
 * The flow completes on its own when the end point is reached (mission FINISHED). Cancelling the
 * collector ends the session; setting PAUSED/ABORTED is up to the caller, because only the caller
 * knows why it stopped.
 */
class RunMissionTrackingUseCase @Inject constructor(
    private val locationTracker: LocationTracker,
    private val missionRepository: MissionRepository,
    private val routeRepository: RouteRepository,
    private val trackRepository: TrackRepository,
    private val observeMissionProgress: ObserveMissionProgressUseCase,
) {

    operator fun invoke(missionId: Long, config: TrackingConfig = TrackingConfig()): Flow<LiveTracking> = flow {
        val mission = checkNotNull(missionRepository.observeMission(missionId).first()) {
            "Mission $missionId not found"
        }
        check(mission.status != MissionStatus.FINISHED && mission.status != MissionStatus.ABORTED) {
            "Mission $missionId is already ${mission.status}"
        }
        val route = checkNotNull(routeRepository.observeRoute(mission.routeId).first()) {
            "Route ${mission.routeId} not found"
        }

        val tracker = MissionProgressTracker(StraightLine(route.start, route.end), config)
        val segment = trackRepository.nextSegmentIndex(missionId)
        var state = TrackingState(
            phase = if (mission.startedAtMillis != null) TrackingPhase.ON_COURSE else TrackingPhase.APPROACHING_START,
        )

        missionRepository.updateStatus(missionId, MissionStatus.ACTIVE)
        emit(LiveTracking(missionId, state.phase))

        val updates = locationTracker.locationUpdates(config.updateIntervalMillis).transformWhile { sample ->
            val step = tracker.process(state, sample)
            state = step.state

            if (step.record) trackRepository.appendSample(missionId, segment, sample)
            when (step.event) {
                TrackingEvent.START_REACHED -> missionRepository.markStarted(missionId, sample.timestampMillis)
                TrackingEvent.FINISH_REACHED -> {
                    missionRepository.updateStatus(missionId, MissionStatus.FINISHED)
                    // Store the final score once, so mission lists don't re-score whole tracks.
                    observeMissionProgress(missionId).first()
                        ?.let { missionRepository.saveResult(missionId, it.result) }
                }
                null -> Unit
            }
            step.fix?.let { emit(LiveTracking(missionId, state.phase, it)) }

            state.phase != TrackingPhase.FINISHED
        }
        emitAll(updates)
    }
}
