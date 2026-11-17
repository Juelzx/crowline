package io.github.juelzx.crowline.core.domain.scoring

import io.github.juelzx.crowline.core.domain.geo.GeoMath
import io.github.juelzx.crowline.core.domain.geo.StraightLine
import io.github.juelzx.crowline.core.model.DeviationBand
import io.github.juelzx.crowline.core.model.GeoPoint
import io.github.juelzx.crowline.core.model.MissionScore
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.PI

class CalculateMissionScoreUseCaseTest {

    private val score = CalculateMissionScoreUseCase()

    /** Eastbound line along the equator, where 1 m north = metersToDegrees(1) latitude. */
    private val line = StraightLine(GeoPoint(0.0, 0.0), GeoPoint(0.0, 0.01))

    private fun metersToDegrees(meters: Double) = meters / (GeoMath.EARTH_RADIUS_METERS * PI / 180)

    private fun pointAt(longitude: Double, offsetNorthMeters: Double = 0.0) =
        GeoPoint(metersToDegrees(offsetNorthMeters), longitude)

    @Test
    fun `track exactly on the line scores 100 percent in every band`() {
        val track = listOf(pointAt(0.0), pointAt(0.005), pointAt(0.01))

        val result = score(line, listOf(track))

        DeviationBand.entries.forEach { assertEquals(1.0, result.shareWithin(it), 1e-9) }
        assertEquals(0.0, result.maxDeviationMeters, 1e-6)
        assertEquals(GeoMath.haversineMeters(track.first(), track.last()), result.walkedMeters, 0.01)
    }

    @Test
    fun `pieces are classified by their worse end and bands are cumulative`() {
        val onLine = listOf(pointAt(0.0), pointAt(0.004))
        val offsetPart = listOf(pointAt(0.004, 30.0), pointAt(0.008, 30.0))
        val track = onLine + offsetPart

        val result = score(line, listOf(track))

        val onLineMeters = GeoMath.haversineMeters(onLine[0], onLine[1])
        val total = result.walkedMeters
        assertEquals(onLineMeters / total, result.shareWithin(DeviationBand.WITHIN_25), 1e-9)
        assertEquals(1.0, result.shareWithin(DeviationBand.WITHIN_50), 1e-9)
        assertEquals(1.0, result.shareWithin(DeviationBand.WITHIN_100), 1e-9)
        assertEquals(30.0, result.maxDeviationMeters, 0.01)
    }

    @Test
    fun `average deviation is weighted by distance`() {
        val parallel = listOf(pointAt(0.0, 20.0), pointAt(0.006, 20.0))
        val further = listOf(pointAt(0.006, 40.0), pointAt(0.008, 40.0))

        val result = score(line, listOf(parallel, further))

        val longMeters = GeoMath.haversineMeters(parallel[0], parallel[1])
        val shortMeters = GeoMath.haversineMeters(further[0], further[1])
        val expected = (20 * longMeters + 40 * shortMeters) / (longMeters + shortMeters)
        assertEquals(expected, result.averageDeviationMeters, 0.05)
    }

    @Test
    fun `gap between paused segments is not counted as walked`() {
        val morning = listOf(pointAt(0.0), pointAt(0.002))
        val afternoon = listOf(pointAt(0.008), pointAt(0.01))

        val result = score(line, listOf(morning, afternoon))

        val expected = GeoMath.haversineMeters(morning[0], morning[1]) +
            GeoMath.haversineMeters(afternoon[0], afternoon[1])
        assertEquals(expected, result.walkedMeters, 0.01)
    }

    @Test
    fun `empty track yields the empty score`() {
        assertEquals(MissionScore.EMPTY, score(line, emptyList()))
        assertEquals(MissionScore.EMPTY, score(line, listOf(listOf(pointAt(0.0)))))
    }
}
