package io.github.juelzx.crowline.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class UnitSystemTest {

    @Test
    fun `short distances are meters or feet`() {
        assertEquals(25, UnitSystem.METRIC.shortDistance(25.0))
        assertEquals(82, UnitSystem.IMPERIAL.shortDistance(25.0))
        assertEquals(328, UnitSystem.IMPERIAL.shortDistance(100.0))
    }
}
