package io.github.juelzx.crowline.core.designsystem.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

// Primary actions are line orange with ink text, as in the prototype (ink on orange passes contrast).
private val LightColorScheme = lightColorScheme(
    primary = LineOrange,
    onPrimary = Ink,
    primaryContainer = LineOrangeContainer,
    onPrimaryContainer = Ink,
    secondary = Ink,
    onSecondary = Color.White,
    tertiary = TrailGreen,
    onTertiary = Color.White,
    background = Sand,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = SandContainer,
    onSurfaceVariant = Muted,
    surfaceContainerHigh = SandContainer,
    outline = SandOutline,
    outlineVariant = SandOutline,
    inverseSurface = Ink,
    inverseOnSurface = Sand,
)

private val DarkColorScheme = darkColorScheme(
    primary = LineOrange,
    onPrimary = Ink,
    primaryContainer = LineOrange,
    onPrimaryContainer = Ink,
    secondary = Sand,
    onSecondary = Ink,
    tertiary = TrailGreenLight,
    onTertiary = Ink,
    background = Ink,
    onBackground = Sand,
    surface = InkSurface,
    onSurface = Sand,
    surfaceVariant = InkContainer,
    onSurfaceVariant = MutedLight,
    surfaceContainerHigh = InkContainer,
    outline = InkOutline,
    outlineVariant = InkOutline,
    inverseSurface = Sand,
    inverseOnSurface = Ink,
)

@Composable
fun CrowlineTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = CrowlineTypography,
        content = content,
    )
}
