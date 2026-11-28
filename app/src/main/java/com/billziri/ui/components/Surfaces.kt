package com.billziri.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.billziri.ui.theme.BrandBlue
import com.billziri.ui.theme.billZiri

/*
 * The app's surfaces: clean and high-contrast. Solid fills (so text is always crisp), a hairline
 * edge for definition, and one soft shadow for lift. No translucency, textures or decoration.
 */

private val Hairline = Color(0xFFE3E8F1)
private val ShadowTint = Color(0xFF1E2438)

/** A standard panel: solid fill, hairline edge, soft shadow. [tint] gives highlighted panels a pastel fill. */
fun Modifier.panel(shape: Shape, tint: Color = Color.White, elevation: Dp = 10.dp): Modifier = composed {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val fill = if (dark) MaterialTheme.billZiri.card else tint
    val edge = if (dark) Color.White.copy(alpha = 0.08f) else Hairline
    shadow(elevation, shape, ambientColor = ShadowTint.copy(alpha = if (dark) 0.30f else 0.06f), spotColor = ShadowTint.copy(alpha = if (dark) 0.40f else 0.12f))
        .clip(shape)
        .background(fill)
        .border(1.dp, edge, shape)
}

/** A solid colour-gradient surface with a coloured shadow. Used for primary actions and the hero panel. */
fun Modifier.gradientPanel(shape: Shape, brush: Brush, elevation: Dp = 14.dp, glow: Color = BrandBlue): Modifier =
    shadow(elevation, shape, ambientColor = glow.copy(alpha = 0.22f), spotColor = glow.copy(alpha = 0.34f))
        .clip(shape)
        .background(brush)
