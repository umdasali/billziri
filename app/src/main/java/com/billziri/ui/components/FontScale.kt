package com.billziri.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

/**
 * Caps how far the phone's "font size" setting can grow text inside compact widgets (toggles, tiles,
 * chart labels) whose size can't stretch. Body text elsewhere still follows the setting in full.
 */
@Composable
fun LimitFontScale(max: Float, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    if (density.fontScale <= max) {
        content()
    } else {
        CompositionLocalProvider(LocalDensity provides Density(density.density, max)) { content() }
    }
}
