package io.github.juelzx.crowline.core.domain.usecase

import io.github.juelzx.crowline.core.model.Mission
import io.github.juelzx.crowline.core.model.MissionStatus
import io.github.juelzx.crowline.core.testing.FakeMissionRepository
import io.github.juelzx.crowline.core.testing.FakeTrackingController
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeleteMissionUseCaseTest {

    private val missions = FakeMissionRepository().apply {
        put(Mission(id = 1, routeId = 1, status = MissionStatus.FINISHED, createdAtMillis = 0))
        put(Mission(id = 2, routeId = 1, status = MissionStatus.ACTIVE, createdAtMillis = 0))
    }
    private val tracking = FakeTrackingController()
    private val delete = DeleteMissionUseCase(missions, tracking)

    @Test
    fun `finished missions can be deleted`() = runTest {
        assertTrue(delete(1))

        assertEquals(listOf(2L), missions.observeMissions().first().map { it.id })
    }

    @Test
    fun `a mission being tracked is left alone`() = runTest {
        tracking.start(2)

        assertFalse(delete(2))
        assertEquals(2, missions.observeMissions().first().size)
    }
}
