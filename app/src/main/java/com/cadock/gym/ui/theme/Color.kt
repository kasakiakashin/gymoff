package com.cadock.gym.ui.theme

import androidx.compose.ui.graphics.Color

// ── Tokens ────────────────────────────────────────────────────────────────
// Superfícies tonais (separação por tom, não por sombra). Dark fixo, fundo quase preto para OLED.
val BgCanvas = Color(0xFF0A0B0D)
val SurfaceCard = Color(0xFF131519)
val SurfaceElevated = Color(0xFF1B1E24)
val SurfacePressed = Color(0xFF111615)
val SurfaceNav = Color(0xFF0E1014)
val HairlineBorder = Color(0xFF23272F)

val TextPrimary = Color(0xFFF2F4F7)
val TextSecondary = Color(0xFF98A1AE)
val TextTertiary = Color(0xFF5D6572)

/** Cor de ação única: CTA, progresso e concluído. */
val Accent = Color(0xFF10B981)
val AccentContainer = Color(0xFF0E2920)
val OnAccent = Color(0xFF051A12)
/** Linha de série concluída. */
val DoneRow = Color(0xFF0E1F19)

/** Semântica secundária: só em detalhes (máquina ocupada, drop-set). */
val Warning = Color(0xFFD97706)
val WarmupBlue = Color(0xFF60A5FA)
val Danger = Color(0xFFF87171)

/** Selos de ficha monocromáticos. */
val BadgeBg = Color(0xFF1E222A)
val BadgeBorder = Color(0xFF2E3440)

// ── Nomes legados (todas as telas usam): apontam para os tokens novos ──────
val Bg = BgCanvas
val Card = SurfaceCard
val Card2 = SurfaceElevated
val Line = HairlineBorder
val Soft = Color(0xFFD0D5DD)
val Muted = TextSecondary
val Emerald = Accent
val Amber = Warning
val Sky = WarmupBlue
val PinYellow = TextSecondary
val Ink = OnAccent
