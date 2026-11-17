package io.github.juelzx.crowline.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class BandColor(val container: Color, val content: Color)

/**
 * Fixed colors for the deviation bands, the same in light and dark theme so their meaning never
 * changes. Index 0 is the tightest band (≤ 25 m); [outside] is beyond the widest band.
 */
object DeviationColors {
    val bands: List<BandColor> = listOf(
        BandColor(container = TrailGreen, content = Color.White),
        BandColor(container = Color(0xFFE9B949), content = Ink),
        BandColor(container = Color(0xFFF0803C), content = Ink),
        BandColor(container = Color(0xFFC23B22), content = Color.White),
    )

    val outside = BandColor(container = Color(0xFF7A1E14), content = Color.White)

    /** Color for the band at [index], or [outside] when the index is past the last band. */
    fun forBand(index: Int): BandColor = bands.getOrElse(index) { outside }
}
