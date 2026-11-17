package io.github.juelzx.crowline.core.domain.usecase

import io.github.juelzx.crowline.core.domain.tracking.TrackingStatus
import io.github.juelzx.crowline.core.model.Mission
import io.github.juelzx.crowline.core.model.MissionStatus
import io.github.juelzx.crowline.core.testing.FakeMissionRepository
import io.github.juelzx.crowline.core.testing.FakeTrackingController
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class AbortMissionUseCaseTest {

    private val missions = FakeMissionRepository().apply {
        put(Mission(id = 1, routeId = 1, status = MissionStatus.PAUSED, createdAtMillis = 0))
        put(Mission(id = 2, routeId = 1, status = MissionStatus.ACTIVE, createdAtMillis = 0))
    }
    private val tracking = FakeTrackingController()
    private val abort = AbortMissionUseCase(missions, tracking)

    @Test
    fun `a paused mission is aborted directly`() = runTest {
        abort(1)

        assertEquals(MissionStatus.ABORTED, missions.observeMission(1).first()?.status)
    }

    @Test
    fun `a tracked mission is aborted through the tracking service`() = runTest {
        tracking.start(2)

        abort(2)

        assertEquals(TrackingStatus.Idle, tracking.status.value)
        // The real service writes the status; the use case must not race it.
        assertEquals(MissionStatus.ACTIVE, missions.observeMission(2).first()?.status)
    }

    @Test
    fun `aborting another mission leaves the running one alone`() = runTest {
        tracking.start(2)

        abort(1)

        assertEquals(2L, (tracking.status.value as TrackingStatus.Running).live.missionId)
        assertEquals(MissionStatus.ABORTED, missions.observeMission(1).first()?.status)
    }
}
