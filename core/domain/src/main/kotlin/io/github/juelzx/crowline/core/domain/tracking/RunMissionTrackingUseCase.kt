package io.github.juelzx.crowline.core.domain.tracking

import io.github.juelzx.crowline.core.domain.geo.StraightLine
import io.github.juelzx.crowline.core.domain.location.LocationTracker
import io.github.juelzx.crowline.core.domain.repository.MissionRepository
import io.github.juelzx.crowline.core.domain.repository.RouteRepository
import io.github.juelzx.crowline.core.domain.repository.TrackRepository
import io.github.juelzx.crowline.core.domain.usecase.ObserveMissionProgressUseCase
import io.github.juelzx.crowline.core.model.LocationSample
import io.github.juelzx.crowline.core.model.MissionStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.transformWhile
import javax.inject.Inject

/**
 * Runs one tracking session for a mission: collects GPS fixes, persists the track, records
 * start/finish and emits live progress.
 *
 * Every GPS update is reported, also fixes too inaccurate to score, so the UI can show the
 * signal quality; after [TrackingConfig.signalLostAfterMillis] without any update the signal is
 * reported as lost.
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
        var lastFix: LiveFix? = null

        missionRepository.updateStatus(missionId, MissionStatus.ACTIVE)
        emit(LiveTracking(missionId, state.phase))

        val updates = locationTracker.locationUpdates(config.updateIntervalMillis)
            .withSignalLost(config.signalLostAfterMillis)
            .transformWhile { sample ->
                if (sample == null) {
                    // Keep showing the last position, but flag it as stale.
                    emit(LiveTracking(missionId, state.phase, lastFix, GpsSignal.Lost))
                    return@transformWhile true
                }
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
                step.fix?.let { lastFix = it }
                emit(LiveTracking(missionId, state.phase, lastFix, GpsSignal.of(sample.accuracyMeters, config)))

                state.phase != TrackingPhase.FINISHED
            }
        emitAll(updates)
    }
}

/**
 * Passes every sample on and inserts a single `null` once no new sample arrived for [timeoutMillis].
 * Nothing is inserted before the first sample: that is "searching", not "lost".
 *
 * The buffer decouples the timer from slow downstream work (database writes), so a new sample
 * cancels only the pending timer, never the processing of the previous sample.
 */
@OptIn(ExperimentalCoroutinesApi::class)
private fun Flow<LocationSample>.withSignalLost(timeoutMillis: Long): Flow<LocationSample?> =
    transformLatest { sample ->
        emit(sample)
        delay(timeoutMillis)
        emit(null)
    }.buffer(Channel.UNLIMITED)
