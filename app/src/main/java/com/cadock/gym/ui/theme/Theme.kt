package com.cadock.gym.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Bg = Color(0xFF0F1115)
val Card = Color(0xFF181B22)
val Card2 = Color(0xFF222631)
val Line = Color(0xFF2C313D)
val Soft = Color(0xFFC9CED8)
val Muted = Color(0xFF8A91A0)
val Emerald = Color(0xFF10B981)
val Amber = Color(0xFFF59E0B)
val Danger = Color(0xFFF87171)
val Sky = Color(0xFF7DD3FC)
val PinYellow = Color(0xFFFDE68A)
val Ink = Bg

private val scheme = darkColorScheme(
    primary = Emerald,
    onPrimary = Ink,
    secondary = Amber,
    onSecondary = Ink,
    background = Bg,
    onBackground = Color(0xFFF3F4F6),
    surface = Card,
    onSurface = Color(0xFFF3F4F6),
    surfaceVariant = Card2,
    onSurfaceVariant = Soft,
    surfaceContainer = Card,
    surfaceContainerHigh = Card2,
    surfaceContainerHighest = Card2,
    surfaceContainerLow = Card,
    outline = Line,
    outlineVariant = Line,
    error = Danger,
)

private val type = Typography(
    headlineLarge = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.ExtraBold),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Bold),
    bodyLarge = TextStyle(fontSize = 16.sp),
    bodyMedium = TextStyle(fontSize = 14.sp),
    labelLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
)

@Composable
fun GymTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = type, content = content)
}
