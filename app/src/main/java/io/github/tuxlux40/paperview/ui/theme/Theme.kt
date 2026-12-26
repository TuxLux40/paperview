package io.github.tuxlux40.paperview.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = PaperPink,
    onPrimary = Color.White,
    secondary = PaperBlue,
    tertiary = PaperAccent,
    background = PaperBackgroundDark,
    surface = PaperSurfaceDark,
    surfaceVariant = PaperSurfaceMutedDark,
    outline = PaperBorderDark,
    onBackground = PaperTextDark,
    onSurface = PaperTextDark,
    onSurfaceVariant = PaperTextMutedDark
)

private val LightColorScheme = lightColorScheme(
    primary = PaperPink,
    onPrimary = Color.White,
    secondary = PaperBlue,
    tertiary = PaperAccent,
    background = PaperBackgroundLight,
    surface = PaperSurfaceLight,
    surfaceVariant = PaperSurfaceMutedLight,
    outline = PaperBorderLight,
    onBackground = PaperTextLight,
    onSurface = PaperTextLight,
    onSurfaceVariant = PaperTextMutedLight
)

@Composable
fun PaperViewTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = PaperViewTypography,
        content = content
    )
}
