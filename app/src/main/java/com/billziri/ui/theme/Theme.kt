package com.billziri.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** One radius scale for the whole app: sheets/dialogs > cards > buttons > inputs/tiles > badges. */
object Radius {
    val Sheet = 28.dp
    val Card = 20.dp
    val Button = 16.dp
    val Control = 14.dp
    val Badge = 8.dp
}

object Spacing {
    val ScreenTop: Dp = 48.dp
    val Section: Dp = 20.dp
    val ScreenH: Dp = 20.dp
    val CardPad: Dp = 16.dp
    val CardGap: Dp = 14.dp
    val IconTile: Dp = 38.dp
    val IconTileGlyph: Dp = 18.dp
    /** Every text field and selector is this tall; fields in a form are this far apart. */
    val FieldHeight: Dp = 56.dp
    val FieldGap: Dp = 12.dp
}

/** Tokens Material's ColorScheme has no slot for. */
data class BillZiriColors(
    val canvas: Color,
    val card: Color,
    val subtle: Color,
    val highlight: Color,
    val textSecondary: Color,
    val textMuted: Color,
    /** Thin rules between list rows and inside cards. */
    val divider: Color,
    /** Outline of text fields and unselected chips. */
    val fieldBorder: Color,
    val infoTile: Color, val successTile: Color, val warningTile: Color, val purpleTile: Color,
    val infoFg: Color, val successFg: Color, val warningFg: Color, val purpleFg: Color,
    /** Text colours for the small status pills, which sit on the tile colours above. */
    val pillOk: Color, val pillWarn: Color, val pillInfo: Color,
    /** Readable accent for selected chips and links on the card colour. */
    val accentText: Color,
)

private val LightExtras = BillZiriColors(
    BgCanvas, SurfaceCard, SurfaceSubtle, SurfaceHighlight, TextSecondary, TextMuted,
    divider = Color(0xFFEDF0F6), fieldBorder = Color(0xFFD5DCEA),
    infoTile = InfoTileLight, successTile = SuccessTileLight, warningTile = WarningTileLight, purpleTile = PurpleTileLight,
    infoFg = InfoFgLight, successFg = SuccessFgLight, warningFg = WarningFgLight, purpleFg = PurpleFgLight,
    pillOk = Color(0xFF0E7A52), pillWarn = Color(0xFFA35F00), pillInfo = Color(0xFF2057C4),
    accentText = BrandIndigo,
)
private val DarkExtras = BillZiriColors(
    DarkCanvas, DarkCard, DarkSubtle, Color(0xFF3A3220), Color(0xFFA9B1C9), Color(0xFF8189A4),
    divider = Color(0xFF2A3047), fieldBorder = Color(0xFF3B4464),
    infoTile = InfoTileDark, successTile = SuccessTileDark, warningTile = WarningTileDark, purpleTile = PurpleTileDark,
    infoFg = InfoFgDark, successFg = SuccessFgDark, warningFg = WarningFgDark, purpleFg = PurpleFgDark,
    pillOk = Color(0xFF6BE3B0), pillWarn = Color(0xFFF5B95A), pillInfo = Color(0xFF9CC0FF),
    accentText = Color(0xFFA9C8FF),
)

// The tints and foregrounds below follow the theme: pastel in light mode, deep and glowing in dark mode.
val InfoTile: Color @Composable get() = MaterialTheme.billZiri.infoTile
val SuccessTile: Color @Composable get() = MaterialTheme.billZiri.successTile
val WarningTile: Color @Composable get() = MaterialTheme.billZiri.warningTile
val PurpleTile: Color @Composable get() = MaterialTheme.billZiri.purpleTile
val InfoFg: Color @Composable get() = MaterialTheme.billZiri.infoFg
val SuccessFg: Color @Composable get() = MaterialTheme.billZiri.successFg
val WarningFg: Color @Composable get() = MaterialTheme.billZiri.warningFg
val PurpleFg: Color @Composable get() = MaterialTheme.billZiri.purpleFg

val LocalBillZiriColors = staticCompositionLocalOf { LightExtras }

val MaterialTheme.billZiri: BillZiriColors
    @Composable get() = LocalBillZiriColors.current

private val LightScheme = lightColorScheme(
    primary = BrandBlue,
    onPrimary = TextInverse,
    secondary = BrandCyan,
    tertiary = BrandIndigo,
    background = BgCanvas,
    onBackground = TextPrimary,
    surface = SurfaceCard,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceSubtle,
    onSurfaceVariant = TextSecondary,
    outline = TextMuted,
    outlineVariant = SurfaceSubtle,
    error = ErrorColor,
    // Material's defaults tint these purple; keep every dialog, menu, chip and picker on-brand instead.
    surfaceTint = BrandBlue,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF8FAFD),
    surfaceContainer = Color(0xFFF1F4FA),
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = SurfaceSubtle,
    primaryContainer = InfoTileLight,
    onPrimaryContainer = BrandIndigo,
    secondaryContainer = InfoTileLight,
    onSecondaryContainer = BrandIndigo,
    tertiaryContainer = Color(0xFFE9E8FB),
    onTertiaryContainer = BrandIndigo,
)

private val DarkScheme = darkColorScheme(
    primary = BrandCyan,
    onPrimary = DarkCanvas,
    secondary = BrandBlue,
    tertiary = BrandIndigo,
    background = DarkCanvas,
    onBackground = Color(0xFFF1F3FA),
    surface = DarkCard,
    onSurface = Color(0xFFF1F3FA),
    surfaceVariant = DarkSubtle,
    onSurfaceVariant = TextMuted,
    outline = TextSecondary,
    outlineVariant = DarkSubtle,
    error = Color(0xFFFF7A7F),
    surfaceTint = BrandCyan,
    surfaceContainerLowest = DarkCanvas,
    surfaceContainerLow = DarkCard,
    surfaceContainer = DarkCard,
    surfaceContainerHigh = DarkSubtle,
    surfaceContainerHighest = Color(0xFF2E3550),
    primaryContainer = DarkSubtle,
    onPrimaryContainer = BrandCyan,
    secondaryContainer = DarkSubtle,
    onSecondaryContainer = BrandCyan,
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(Radius.Control), // text fields
    small = RoundedCornerShape(Radius.Control),      // chips
    medium = RoundedCornerShape(Radius.Card),
    large = RoundedCornerShape(Radius.Sheet),
    extraLarge = RoundedCornerShape(Radius.Sheet),
)

@Composable
fun BillZiriTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalBillZiriColors provides if (darkTheme) DarkExtras else LightExtras) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkScheme else LightScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}
