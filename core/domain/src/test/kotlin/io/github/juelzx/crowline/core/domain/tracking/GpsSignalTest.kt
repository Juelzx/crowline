package io.github.juelzx.crowline.core.domain.tracking

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GpsSignalTest {

    @Test
    fun `accuracy maps to quality levels`() {
        assertEquals(GpsQuality.GOOD, GpsSignal.of(4f).quality)
        assertEquals(GpsQuality.GOOD, GpsSignal.of(10f).quality)
        assertEquals(GpsQuality.FAIR, GpsSignal.of(18f).quality)
        assertEquals(GpsQuality.POOR, GpsSignal.of(25f).quality)
        assertEquals(GpsQuality.POOR, GpsSignal.of(60f).quality)
    }

    @Test
    fun `only unscored fixes and lost signal count as weak`() {
        val poorButScored = GpsSignal.of(25f)
        assertTrue(poorButScored.isScored)
        assertFalse(poorButScored.isWeak)

        val unscored = GpsSignal.of(45f)
        assertFalse(unscored.isScored)
        assertTrue(unscored.isWeak)

        assertTrue(GpsSignal.Lost.isWeak)
        assertFalse(GpsSignal.Searching.isWeak)
    }
}
