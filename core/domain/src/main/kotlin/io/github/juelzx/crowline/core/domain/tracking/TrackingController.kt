package io.github.juelzx.crowline.core.domain.tracking

import kotlinx.coroutines.flow.StateFlow

/** Snapshot of a running tracking session, published to UI and notification. */
data class LiveTracking(
    val missionId: Long,
    val phase: TrackingPhase,
    /** Latest accepted fix; `null` until the first sufficiently accurate GPS fix arrives. Can be stale, see [gps]. */
    val fix: LiveFix? = null,
    /** Quality of the most recent GPS update, including fixes too inaccurate to be scored. */
    val gps: GpsSignal = GpsSignal.Searching,
)

sealed interface TrackingStatus {
    data object Idle : TrackingStatus

    data class Running(val live: LiveTracking) : TrackingStatus
}

/**
 * Starts and stops tracking. The implementation runs it in a foreground service, so tracking
 * continues with the screen off. Callers must hold location permission before [start].
 */
interface TrackingController {
    val status: StateFlow<TrackingStatus>

    /** Starts or resumes tracking [missionId]. Switching missions pauses the current one. */
    fun start(missionId: Long)

    /** Stops tracking; the mission becomes PAUSED and can be resumed later. */
    fun pause()

    /** Stops tracking and gives up the mission (ABORTED). */
    fun abort()
}
