package io.github.juelzx.crowline.feature.planner

import org.junit.Assert.assertEquals
import org.junit.Test

class CompassIndexTest {

    @Test
    fun `bearings snap to the nearest of 16 compass points`() {
        assertEquals(0, compassIndex(0.0, 16))
        assertEquals(2, compassIndex(35.0, 16)) // NE
        assertEquals(4, compassIndex(90.0, 16)) // E
        assertEquals(8, compassIndex(180.0, 16)) // S
        assertEquals(15, compassIndex(337.0, 16)) // NNW
        assertEquals(0, compassIndex(359.0, 16)) // wraps to N
    }
}
