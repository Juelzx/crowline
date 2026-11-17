package io.github.juelzx.crowline.core.domain.usecase

import io.github.juelzx.crowline.core.model.GeoPoint
import io.github.juelzx.crowline.core.testing.FakeReverseGeocoder
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ResolvePlaceLabelUseCaseTest {

    private val a = GeoPoint(51.16, 10.45)
    private val b = GeoPoint(51.17, 10.47)

    private suspend fun label(names: Map<GeoPoint, String>) =
        ResolvePlaceLabelUseCase(FakeReverseGeocoder(names))(a, b)

    @Test
    fun `names at both ends are joined start to finish`() = runTest {
        assertEquals("Stadtpark → Alte Brücke", label(mapOf(a to "Stadtpark", b to "Alte Brücke")))
    }

    @Test
    fun `the same name at both ends is shown once`() = runTest {
        assertEquals("Stadtpark", label(mapOf(a to "Stadtpark", b to "Stadtpark")))
    }

    @Test
    fun `a single known end is used alone`() = runTest {
        assertEquals("Alte Brücke", label(mapOf(b to "Alte Brücke")))
    }

    @Test
    fun `open terrain without names has no label`() = runTest {
        assertNull(label(emptyMap()))
    }
}
