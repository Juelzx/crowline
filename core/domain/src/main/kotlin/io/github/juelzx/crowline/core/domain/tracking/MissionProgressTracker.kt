package io.github.juelzx.crowline.core.domain.tracking

import io.github.juelzx.crowline.core.domain.geo.GeoMath
import io.github.juelzx.crowline.core.domain.geo.LinePosition
import io.github.juelzx.crowline.core.domain.geo.StraightLine
import io.github.juelzx.crowline.core.model.LocationSample

enum class TrackingPhase {
    /** Walking towards the start point; nothing is scored yet. */
    APPROACHING_START,

    /** Start point reached; deviation from the line is scored. */
    ON_COURSE,

    /** End point reached. */
    FINISHED,
}

enum class TrackingEvent { START_REACHED, FINISH_REACHED }

/** Where the walker is, derived from one accepted fix. */
data class LiveFix(
    val sample: LocationSample,
    val position: LinePosition,
    val distanceToStartMeters: Double,
    val distanceToEndMeters: Double,
)

data class TrackingState(
    val phase: TrackingPhase,
    val lastRecorded: LocationSample? = null,
)

/**
 * Result of feeding one fix into the tracker.
 *
 * @property fix `null` if the fix was rejected (too inaccurate or mission already finished).
 * @property record whether the fix should be stored in the track.
 */
data class TrackingStep(
    val state: TrackingState,
    val fix: LiveFix?,
    val record: Boolean,
    val event: TrackingEvent?,
)

/**
 * Pure state machine that turns raw GPS fixes into mission progress. Holds no state itself,
 * so it is trivially testable and survives process death via [TrackingState] + the database.
 */
class MissionProgressTracker(
    private val line: StraightLine,
    private val config: TrackingConfig = TrackingConfig(),
) {

    fun process(state: TrackingState, sample: LocationSample): TrackingStep {
        if (state.phase == TrackingPhase.FINISHED || sample.accuracyMeters > config.maxAccuracyMeters) {
            return TrackingStep(state, fix = null, record = false, event = null)
        }

        val fix = LiveFix(
            sample = sample,
            position = line.locate(sample.point),
            distanceToStartMeters = GeoMath.haversineMeters(sample.point, line.start),
            distanceToEndMeters = GeoMath.haversineMeters(sample.point, line.end),
        )

        val event = when {
            state.phase == TrackingPhase.APPROACHING_START &&
                fix.distanceToStartMeters <= config.startRadiusMeters -> TrackingEvent.START_REACHED
            state.phase == TrackingPhase.ON_COURSE &&
                fix.distanceToEndMeters <= config.finishRadiusMeters -> TrackingEvent.FINISH_REACHED
            else -> null
        }
        val phase = when (event) {
            TrackingEvent.START_REACHED -> TrackingPhase.ON_COURSE
            TrackingEvent.FINISH_REACHED -> TrackingPhase.FINISHED
            null -> state.phase
        }

        val last = state.lastRecorded
        val record = event != null || last == null ||
            GeoMath.haversineMeters(last.point, sample.point) >= config.minRecordDistanceMeters

        return TrackingStep(
            state = TrackingState(phase = phase, lastRecorded = if (record) sample else last),
            fix = fix,
            record = record,
            event = event,
        )
    }
}
