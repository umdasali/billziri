package com.billziri.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.billziri.R

/**
 * Inter (SIL Open Font License), shipped as one variable font. Each weight maps to a point on its
 * weight axis so 400/500/600/700 all render as true weights, not synthesised bold. Chosen over
 * Plus Jakarta Sans because that font's 0.17em word space reads as cramped at UI sizes.
 */
val AppFontFamily: FontFamily = FontFamily(
    Font(R.font.inter, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(R.font.inter, FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
    Font(R.font.inter, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(R.font.inter, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
)

private fun style(size: Int, weight: FontWeight, lineHeight: Int, spacing: Double = 0.0, tabular: Boolean = false) = TextStyle(
    fontFamily = AppFontFamily,
    fontSize = size.sp,
    fontWeight = weight,
    letterSpacing = spacing.sp,
    lineHeight = lineHeight.sp,
    fontFeatureSettings = if (tabular) "tnum" else null,
)

/**
 * One scale, one job per style, so Material's own widgets (text fields, dialogs, pickers, chips)
 * and our screens agree:
 *   display / headline  big numbers and dialog titles
 *   title               screen titles, money values, and list / card titles (titleSmall)
 *   body                reading text: paragraphs, text-field input, dialog messages
 *   label               captions, metadata, buttons, badges
 */
val AppTypography = Typography(
    displayLarge = style(40, FontWeight.Bold, 48, -0.8, tabular = true),
    displayMedium = style(34, FontWeight.Bold, 42, -0.6, tabular = true),
    displaySmall = style(28, FontWeight.Bold, 36, -0.5, tabular = true),

    headlineLarge = style(26, FontWeight.Bold, 34),
    headlineMedium = style(22, FontWeight.Bold, 30),
    headlineSmall = style(20, FontWeight.SemiBold, 28), // dialog titles

    titleLarge = style(18, FontWeight.SemiBold, 26),    // screen titles
    titleMedium = style(16, FontWeight.Bold, 22, tabular = true), // money values
    titleSmall = style(14, FontWeight.SemiBold, 20),    // list and card titles, button text

    bodyLarge = style(15, FontWeight.Normal, 22),       // text-field input
    bodyMedium = style(14, FontWeight.Normal, 21),      // paragraphs, dialog messages
    bodySmall = style(12, FontWeight.Normal, 18),       // helper and error text

    labelLarge = style(13, FontWeight.Medium, 18, 0.1),  // captions, text buttons
    labelMedium = style(12, FontWeight.Medium, 16, 0.1), // metadata
    labelSmall = style(11, FontWeight.SemiBold, 14, 0.2), // badges, axis labels
)
