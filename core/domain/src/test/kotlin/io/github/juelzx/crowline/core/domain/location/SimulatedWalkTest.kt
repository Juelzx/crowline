package io.github.juelzx.crowline.core.domain.location

import io.github.juelzx.crowline.core.domain.geo.GeoMath
import io.github.juelzx.crowline.core.domain.geo.StraightLine
import io.github.juelzx.crowline.core.model.GeoPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class SimulatedWalkTest {

    private val a = GeoPoint(51.16, 10.45)
    private val b = GeoPoint(51.17, 10.47)
    private val line = StraightLine(a, b)
    private val walk = SimulatedWalk.positions(a, b, stepMeters = 5.0)

    @Test
    fun `the walk approaches A from behind and ends exactly at B`() {
        val first = line.locate(walk.first())
        assertEquals(-SimulatedWalk.ApproachMeters / line.lengthMeters, first.alongTrackFraction, 0.002)
        assertEquals(0.0, first.offsetMeters, 0.5)
        assertEquals(0.0, GeoMath.haversineMeters(walk.last(), b), 0.5)
    }

    @Test
    fun `steps are evenly spaced`() {
        walk.zipWithNext().dropLast(1).forEach { (from, to) ->
            assertEquals(5.0, GeoMath.haversineMeters(from, to), 2.5)
        }
    }

    @Test
    fun `the walk crosses the deviation bands on both sides`() {
        val offsets = walk.map { line.locate(it).offsetMeters }

        assertTrue("goes beyond 50 m right", offsets.max() > 50)
        assertTrue("goes beyond 25 m left", offsets.min() < -25)
        assertTrue("stays within 100 m", offsets.all { abs(it) < 100 })
    }

    @Test
    fun `the geometric offset matches the planned profile`() {
        val middle = walk[walk.size / 2]
        val position = line.locate(middle)

        assertEquals(SimulatedWalk.offsetAt(position.alongTrackFraction), position.offsetMeters, 1.5)
    }
}
