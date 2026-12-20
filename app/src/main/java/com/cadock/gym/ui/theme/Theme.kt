package com.cadock.gym.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

/** Tema escuro fixo. Tokens em Color.kt, tipografia em Type.kt. */
private val scheme = darkColorScheme(
    primary = Accent,
    onPrimary = OnAccent,
    primaryContainer = AccentContainer,
    onPrimaryContainer = Accent,
    secondary = Warning,
    onSecondary = OnAccent,
    background = BgCanvas,
    onBackground = TextPrimary,
    surface = SurfaceCard,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = Soft,
    surfaceContainer = SurfaceCard,
    surfaceContainerHigh = SurfaceElevated,
    surfaceContainerHighest = SurfaceElevated,
    surfaceContainerLow = SurfaceCard,
    surfaceContainerLowest = BgCanvas,
    outline = HairlineBorder,
    outlineVariant = HairlineBorder,
    error = Danger,
)

@Composable
fun GymTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = GymTypography, content = content)
}
