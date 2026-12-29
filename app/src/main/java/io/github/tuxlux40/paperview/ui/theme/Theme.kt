package io.github.tuxlux40.paperview.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = PvPrimaryLight,
    onPrimary = PvPrimaryDeep,
    primaryContainer = Color(0xFF172554),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = PvEmeraldLight,
    onSecondary = Color(0xFF022C22),
    tertiary = PvVioletLight,
    error = PvCoralLight,
    background = PvBackgroundDark,
    surface = PvSurfaceDark,
    surfaceVariant = PvSurfaceMutedDark,
    outline = PvBorderDark,
    outlineVariant = PvBorderDark,
    onBackground = PvTextDark,
    onSurface = PvTextDark,
    onSurfaceVariant = PvTextMutedDark
)

private val LightColorScheme = lightColorScheme(
    primary = PvPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = PvPrimaryDeep,
    secondary = PvEmerald,
    onSecondary = Color.White,
    tertiary = PvViolet,
    error = PvCoral,
    background = PvBackgroundLight,
    surface = PvSurfaceLight,
    surfaceVariant = PvSurfaceMutedLight,
    outline = PvBorderLight,
    outlineVariant = PvBorderLight,
    onBackground = PvTextLight,
    onSurface = PvTextLight,
    onSurfaceVariant = PvTextMutedLight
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
