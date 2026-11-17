package io.github.juelzx.crowline.core.domain.location

import io.github.juelzx.crowline.core.model.GeoPoint
import kotlinx.coroutines.flow.StateFlow

sealed interface SimulationState {
    data object Idle : SimulationState

    data object Running : SimulationState

    /** The device does not accept fake locations from this app (developer option not set). */
    data object NeedsMockLocationApp : SimulationState
}

/**
 * Development aid: replays a walk from A to B as the device location, so the whole tracking chain
 * (service, notification, map, score, voice) can be tried indoors. Only debug builds implement it;
 * release builds report [isAvailable] = false.
 */
interface WalkSimulator {
    val isAvailable: Boolean

    val state: StateFlow<SimulationState>

    /** Starts (or restarts) a simulated walk along the line from [start] to [end]. */
    fun start(start: GeoPoint, end: GeoPoint)

    fun stop()
}
