package com.billziri.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Surfaces
val BgCanvas = Color(0xFFF4F6FA)
val SurfaceCard = Color(0xFFFFFFFF)
val SurfaceSubtle = Color(0xFFE8EDF5)
val SurfaceHighlight = Color(0xFFFFF6D6)

// Brand
val BrandCyan = Color(0xFF26B5F6)
val BrandBlue = Color(0xFF3B7CF5)
val BrandIndigo = Color(0xFF4E4CE6)

// Text
val TextPrimary = Color(0xFF1E2438)
val TextSecondary = Color(0xFF626B88)
val TextMuted = Color(0xFF8991A8)
val TextInverse = Color(0xFFFFFFFF)

// Semantic: foreground / pill / tile
val WarningFgLight = Color(0xFFD9820B)
val WarningPill = Color(0xFFF7B529)
val WarningTileLight = Color(0xFFFFF0C2)

val SuccessFgLight = Color(0xFF1CA672)
val SuccessPill = Color(0xFF2AD18D)
val SuccessTileLight = Color(0xFFDCF7EC)

val PurpleFgLight = Color(0xFFB84592)
val PurpleTileLight = Color(0xFFFCE8F4)

val InfoFgLight = Color(0xFF2C7BE5)
val InfoTileLight = Color(0xFFE6F0FD)

val NotificationDot = Color(0xFFF25C69)

val ErrorColor = Color(0xFFE5484D)

// Dark scheme (derived; the reference design is light-only)
val DarkCanvas = Color(0xFF0F1320)
val DarkCard = Color(0xFF181D2E)
val DarkSubtle = Color(0xFF252B40)

// Gradients
/** 135deg, cyan -> indigo. Primary CTA and active states. */
val GradientPrimary = Brush.linearGradient(listOf(BrandCyan, BrandIndigo))

/** Vertical cyan -> indigo for the navigation drawer. */
val GradientDrawer = Brush.verticalGradient(listOf(BrandCyan, BrandIndigo))

/** Soft fill under the income trend line. */
val GradientChartArea = Brush.verticalGradient(
    listOf(BrandCyan.copy(alpha = 0.22f), BrandCyan.copy(alpha = 0f)),
)

// Per-screen header hues (match the dashboard stat cards).
val GradientPurple = Brush.linearGradient(listOf(Color(0xFFB65CF0), Color(0xFF6D4AE8)))
val GradientAmber = Brush.linearGradient(listOf(Color(0xFFFFB020), Color(0xFFF26B1D)))
val GradientGreen = Brush.linearGradient(listOf(Color(0xFF2AD18D), Color(0xFF0E9F8E)))
val GradientRose = Brush.linearGradient(listOf(Color(0xFFFF7EB3), Color(0xFFE0457B)))

// Dark-mode counterparts for the semantic tints: deep tinted tiles and lighter foregrounds that stay legible on them.
val InfoTileDark = Color(0xFF1C2F55)
val SuccessTileDark = Color(0xFF123B2E)
val WarningTileDark = Color(0xFF40311A)
val PurpleTileDark = Color(0xFF3F2240)
val InfoFgDark = Color(0xFF7DB0FF)
val SuccessFgDark = Color(0xFF4FD6A0)
val WarningFgDark = Color(0xFFF0A840)
val PurpleFgDark = Color(0xFFF08CCB)
val GradientTeal = Brush.linearGradient(listOf(Color(0xFF2DD4BF), Color(0xFF0E7490)))
