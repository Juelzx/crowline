package io.github.juelzx.crowline.core.model

/**
 * One attempt at walking a [Route]. Can span several days via pause/resume.
 *
 * @property startedAtMillis time the walker first reached the start point; scoring counts from here.
 *   `null` while still approaching the start.
 */
data class Mission(
    val id: Long = 0,
    val routeId: Long,
    val status: MissionStatus,
    val createdAtMillis: Long,
    val startedAtMillis: Long? = null,
    val finishedAtMillis: Long? = null,
)

enum class MissionStatus {
    /** Created, tracking not started yet. */
    PLANNED,

    /** Tracking is running. */
    ACTIVE,

    /** Tracking stopped temporarily (e.g. overnight); can be resumed. */
    PAUSED,

    /** Reached the end point. */
    FINISHED,

    /** Given up by the user. */
    ABORTED,
}

/** Scoring bands: share of distance walked within the given distance of the line. */
enum class DeviationBand(val maxMeters: Int) {
    WITHIN_25(25),
    WITHIN_50(50),
    WITHIN_75(75),
    WITHIN_100(100),
}
