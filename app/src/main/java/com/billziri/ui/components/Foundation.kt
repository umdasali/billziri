package com.billziri.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.billziri.ui.theme.BrandBlue
import com.billziri.ui.theme.BrandCyan
import com.billziri.ui.theme.BrandIndigo
import com.billziri.ui.theme.GradientPrimary
import com.billziri.ui.theme.InfoFg
import com.billziri.ui.theme.InfoTile
import com.billziri.ui.theme.PurpleFg
import com.billziri.ui.theme.PurpleTile
import com.billziri.ui.theme.Radius
import com.billziri.ui.theme.Spacing
import com.billziri.ui.theme.SuccessFg
import com.billziri.ui.theme.SuccessTile
import com.billziri.ui.theme.WarningFg
import com.billziri.ui.theme.WarningTile
import com.billziri.ui.theme.billZiri

/** Paints the status-bar strip in the canvas colour so scrolled content slides under the clock instead of through it. */
@Composable
fun StatusBarScrim(modifier: Modifier = Modifier) {
    androidx.compose.foundation.layout.Box(
        modifier.fillMaxWidth()
            .windowInsetsTopHeight(androidx.compose.foundation.layout.WindowInsets.statusBars)
            .background(MaterialTheme.colorScheme.background),
    )
}

/** The flat canvas every screen sits on. Using this one modifier everywhere keeps the screens consistent. */
fun Modifier.appBackground(): Modifier = composed { background(MaterialTheme.colorScheme.background) }

/** Standard screen insets: 20dp sides, status-bar-clearing top, and room above the system navigation bar. */
fun Modifier.screenPadding(bottom: Dp = 24.dp): Modifier = composed {
    padding(horizontal = Spacing.ScreenH).padding(top = Spacing.ScreenTop)
        .windowInsetsPadding(WindowInsets.navigationBars)
        .padding(bottom = bottom)
}

/** The blue gradient hero panel used for each screen's headline number. */
@Composable
fun HeroSurface(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(20.dp),
    content: @Composable () -> Unit,
) {
    Box(modifier.gradientPanel(RoundedCornerShape(28.dp), GradientPrimary, elevation = 18.dp).padding(padding)) { content() }
}

@Composable
private fun avatarPalette(): List<Pair<Color, Color>> =
    listOf(InfoTile to InfoFg, PurpleTile to PurpleFg, SuccessTile to SuccessFg, WarningTile to WarningFg)

/** A customer's initial on a tinted circle. The same name always gets the same colour. */
@Composable
fun Avatar(name: String, size: Dp = 42.dp, modifier: Modifier = Modifier) {
    val palette = avatarPalette()
    val (tint, fg) = palette[Math.floorMod(name.trim().lowercase().hashCode(), palette.size)]
    Box(modifier.size(size).clip(CircleShape).background(tint), contentAlignment = Alignment.Center) {
        Text(name.trim().take(1).uppercase().ifEmpty { "?" }, style = MaterialTheme.typography.titleMedium, color = fg)
    }
}

/** Shown when a list has nothing in it yet: a big icon tile, a headline, one line of help, one action. */
@Composable
fun EmptyState(icon: ImageVector, title: String, body: String, action: String, onAction: () -> Unit, modifier: Modifier = Modifier, brush: Brush = GradientPrimary) {
    Column(modifier.fillMaxWidth().padding(top = 40.dp, start = 12.dp, end = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(88.dp).panel(CircleShape, elevation = 12.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.size(60.dp).clip(CircleShape).background(InfoTile), contentAlignment = Alignment.Center) {
                Icon(icon, null, Modifier.size(30.dp), tint = BrandBlue)
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.height(6.dp))
        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.billZiri.textSecondary, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Spacer(Modifier.height(24.dp))
        GradientButton(action, onAction, Modifier.width(220.dp), brush = brush)
    }
}

/** Search box used by every list: a frosted field with a search glyph and a clear button. */
@Composable
fun SearchField(value: String, onChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value, onChange, modifier.fillMaxWidth().heightIn(min = Spacing.FieldHeight), singleLine = true,
        placeholder = { Text(hint) },
        leadingIcon = { Icon(Icons.Default.Search, null, tint = MaterialTheme.billZiri.textMuted) },
        trailingIcon = if (value.isNotEmpty()) ({
            Icon(Icons.Default.Clear, "Clear search", Modifier.clip(CircleShape).bounceClick { onChange("") }, tint = MaterialTheme.billZiri.textMuted)
        }) else null,
        shape = RoundedCornerShape(Radius.Control),
        textStyle = MaterialTheme.typography.bodyLarge,
        colors = fieldColors(strong = true),
    )
}

/** Text-field colours shared by every input: white fill, a visible grey edge, a brand-blue focus ring. */
@Composable
fun fieldColors(strong: Boolean = false) = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = MaterialTheme.billZiri.card,
    unfocusedContainerColor = MaterialTheme.billZiri.card,
    disabledContainerColor = MaterialTheme.billZiri.card,
    unfocusedBorderColor = MaterialTheme.billZiri.fieldBorder,
    disabledBorderColor = MaterialTheme.billZiri.fieldBorder,
    focusedBorderColor = BrandBlue,
    cursorColor = BrandBlue,
    focusedLabelColor = BrandBlue,
    unfocusedLabelColor = MaterialTheme.billZiri.textSecondary,
    focusedTextColor = MaterialTheme.colorScheme.onSurface,
    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
    disabledTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
    focusedPlaceholderColor = MaterialTheme.billZiri.textMuted,
    unfocusedPlaceholderColor = MaterialTheme.billZiri.textMuted,
    focusedSupportingTextColor = MaterialTheme.billZiri.textSecondary,
    unfocusedSupportingTextColor = MaterialTheme.billZiri.textSecondary,
)

/** Filter / choice chip: white when off, a soft blue fill with a blue edge when on. */
@Composable
fun AppFilterChip(selected: Boolean, onClick: () -> Unit, label: String, modifier: Modifier = Modifier) {
    FilterChip(
        selected = selected, onClick = onClick, label = { Text(label) }, modifier = modifier,
        shape = RoundedCornerShape(50),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.billZiri.card,
            selectedContainerColor = InfoTile,
            labelColor = MaterialTheme.billZiri.textSecondary,
            selectedLabelColor = MaterialTheme.billZiri.accentText,
        ),
        border = BorderStroke(1.dp, if (selected) BrandBlue.copy(alpha = 0.6f) else MaterialTheme.billZiri.fieldBorder),
    )
}
