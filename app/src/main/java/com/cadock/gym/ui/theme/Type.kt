package com.cadock.gym.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.cadock.gym.R

// ── Tipografia (embutida, 100% offline) ────────────────────────────────────
val Jakarta = FontFamily(
    Font(R.font.jakarta_regular, FontWeight.Normal),
    Font(R.font.jakarta_medium, FontWeight.Medium),
    Font(R.font.jakarta_semibold, FontWeight.SemiBold),
    Font(R.font.jakarta_bold, FontWeight.Bold),
    Font(R.font.jakarta_extrabold, FontWeight.ExtraBold),
    // Black não existe na família: cai no ExtraBold
    Font(R.font.jakarta_extrabold, FontWeight.Black),
)

/** Dígitos tabulares em todo o app: pesos, reps, contadores e cronômetros não "dançam" de largura. */
private const val TNUM = "tnum"

private fun style(size: Int, line: Int, weight: FontWeight, tracking: TextUnit = 0.sp) = TextStyle(
    fontFamily = Jakarta, fontSize = size.sp, lineHeight = line.sp, fontWeight = weight,
    letterSpacing = tracking, fontFeatureSettings = TNUM,
)

val GymTypography = Typography(
    displayLarge = style(40, 46, FontWeight.ExtraBold, (-1).sp),
    displayMedium = style(34, 40, FontWeight.ExtraBold, (-0.8).sp),
    displaySmall = style(30, 36, FontWeight.ExtraBold, (-0.6).sp),
    headlineLarge = style(28, 34, FontWeight.ExtraBold, (-0.5).sp),
    headlineMedium = style(24, 30, FontWeight.Bold, (-0.3).sp),
    headlineSmall = style(22, 28, FontWeight.Bold, (-0.2).sp),
    titleLarge = style(20, 26, FontWeight.Bold),
    titleMedium = style(17, 22, FontWeight.Bold),
    titleSmall = style(15, 20, FontWeight.SemiBold),
    bodyLarge = style(16, 22, FontWeight.Normal),
    bodyMedium = style(14, 20, FontWeight.Normal),
    bodySmall = style(12, 16, FontWeight.Normal),
    labelLarge = style(15, 20, FontWeight.SemiBold),
    labelMedium = style(13, 18, FontWeight.Medium),
    labelSmall = style(11, 14, FontWeight.Medium),
)
