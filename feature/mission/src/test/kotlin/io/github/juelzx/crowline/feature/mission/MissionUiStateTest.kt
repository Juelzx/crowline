package io.github.juelzx.crowline.feature.mission

import io.github.juelzx.crowline.core.domain.tracking.LiveTracking
import io.github.juelzx.crowline.core.domain.tracking.TrackingPhase
import io.github.juelzx.crowline.core.model.Mission
import io.github.juelzx.crowline.core.model.MissionStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class MissionUiStateTest {

    private fun state(status: MissionStatus, tracking: Boolean) = MissionUiState(
        isLoading = false,
        mission = Mission(id = 1, routeId = 1, status = status, createdAtMillis = 0),
        live = if (tracking) LiveTracking(1, TrackingPhase.ON_COURSE) else null,
    )

    private fun MissionUiState.controls() = Triple(canStart, canPause, canAbort)

    @Test
    fun `available controls per mission status`() {
        assertEquals(Triple(true, false, true), state(MissionStatus.PLANNED, tracking = false).controls())
        assertEquals(Triple(false, true, true), state(MissionStatus.ACTIVE, tracking = true).controls())
        assertEquals(Triple(true, false, true), state(MissionStatus.PAUSED, tracking = false).controls())
        assertEquals(Triple(false, false, false), state(MissionStatus.FINISHED, tracking = false).controls())
        assertEquals(Triple(false, false, false), state(MissionStatus.ABORTED, tracking = false).controls())
    }

    @Test
    fun `active mission without running session is resumable`() {
        assertEquals(Triple(true, false, true), state(MissionStatus.ACTIVE, tracking = false).controls())
    }
}
