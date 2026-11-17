package io.github.juelzx.crowline.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import io.github.juelzx.crowline.core.designsystem.R

/**
 * Brand fonts from the design prototype, both bundled variable fonts under the SIL Open Font
 * License (texts in `core/designsystem/fonts-licenses`).
 */
object CrowlineFonts {
    /** Space Grotesk: headlines and the big numbers, legible at a glance outdoors. */
    val Display: FontFamily = variableFamily(R.font.space_grotesk)

    /** Inter: body text, labels and buttons. */
    val Text: FontFamily = variableFamily(R.font.inter)
}

private val Weights = listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold)

/** One variable font file serves every weight through its `wght` axis. */
private fun variableFamily(resId: Int): FontFamily = FontFamily(
    Weights.map { weight ->
        Font(
            resId = resId,
            weight = weight,
            variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
        )
    },
)

private fun TextStyle.display() = copy(fontFamily = CrowlineFonts.Display)

private fun TextStyle.text() = copy(fontFamily = CrowlineFonts.Text)

/** Material 3 sizes; display, headline and title in Space Grotesk, the rest in Inter. */
internal val CrowlineTypography: Typography = Typography().run {
    copy(
        displayLarge = displayLarge.display(),
        displayMedium = displayMedium.display(),
        displaySmall = displaySmall.display(),
        headlineLarge = headlineLarge.display(),
        headlineMedium = headlineMedium.display(),
        headlineSmall = headlineSmall.display(),
        titleLarge = titleLarge.display(),
        titleMedium = titleMedium.text(),
        titleSmall = titleSmall.text(),
        bodyLarge = bodyLarge.text(),
        bodyMedium = bodyMedium.text(),
        bodySmall = bodySmall.text(),
        labelLarge = labelLarge.text(),
        labelMedium = labelMedium.text(),
        labelSmall = labelSmall.text(),
    )
}
