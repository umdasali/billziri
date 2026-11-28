package com.billziri.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.billziri.ui.theme.BrandBlue
import com.billziri.ui.theme.GradientPrimary
import com.billziri.ui.theme.NotificationDot
import com.billziri.ui.theme.Radius
import com.billziri.ui.theme.Spacing
import com.billziri.ui.theme.TextInverse
import com.billziri.ui.theme.billZiri

/** The standard card: solid, with a hairline edge and a soft shadow. [background] tints highlighted cards. */
@Composable
fun SoftCard(
    modifier: Modifier = Modifier,
    background: Color = Color.White,
    padding: PaddingValues = PaddingValues(Spacing.CardPad),
    content: @Composable () -> Unit,
) {
    Box(modifier.panel(RoundedCornerShape(Radius.Card), tint = background).padding(padding)) { content() }
}

/** Primary CTA: cyan -> indigo gradient with a soft blue shadow, springs down when pressed. */
@Composable
fun GradientButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, brush: Brush = GradientPrimary) {
    Box(
        modifier
            .height(52.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .gradientPanel(RoundedCornerShape(Radius.Button), brush, elevation = 12.dp)
            .let { if (enabled) it.bounceClick(onClick) else it },
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.titleSmall, color = TextInverse)
    }
}

/** Secondary button: a white key with a hairline edge. Same size and radius as the primary. */
@Composable
fun SubtleButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .height(52.dp)
            .panel(RoundedCornerShape(Radius.Button), elevation = 4.dp)
            .bounceClick(onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
    }
}

/** 38dp tinted tile holding an 18dp glyph. */
@Composable
fun IconTile(icon: ImageVector, tint: Color, container: Color, modifier: Modifier = Modifier, contentDescription: String? = null) {
    Box(
        modifier.size(Spacing.IconTile).clip(RoundedCornerShape(Radius.Control)).background(container),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription, Modifier.size(Spacing.IconTileGlyph), tint = tint)
    }
}

/** Small status badge, e.g. "1 Late". */
@Composable
fun StatusPill(text: String, container: Color, content: Color = TextInverse, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(Radius.Badge))
            .background(container)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelSmall, color = content)
    }
}

/** Section label above a card (Details, Client, Item...). */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier.fillMaxWidth().padding(bottom = 8.dp),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.billZiri.textSecondary,
    )
}

/** White rounded key used in every screen header (back, menu, add, bell...). [badge] shows an alert count. */
@Composable
fun HeaderTile(icon: ImageVector, description: String, onClick: () -> Unit, modifier: Modifier = Modifier, badge: Int = 0) {
    Box(modifier) {
        Box(
            Modifier
                .size(Spacing.IconTile + 6.dp)
                .panel(RoundedCornerShape(Radius.Control + 2.dp), elevation = 6.dp)
                .bounceClick(onClick),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, description, Modifier.size(20.dp), tint = BrandBlue) }
        if (badge > 0) {
            Box(
                Modifier.align(Alignment.TopEnd).size(17.dp).clip(CircleShape).background(NotificationDot),
                contentAlignment = Alignment.Center,
            ) { Text(if (badge > 9) "9+" else "$badge", style = MaterialTheme.typography.labelSmall, color = Color.White) }
        }
    }
}

/** Colourful banner at the top of every screen: back key, title (+ optional subtitle), optional trailing key. */
@Composable
fun ScreenHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    brush: Brush = GradientPrimary,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier.fillMaxWidth().gradientPanel(RoundedCornerShape(Radius.Sheet), brush, elevation = 14.dp).padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HeaderTile(Icons.AutoMirrored.Filled.ArrowBack, "Back", onBack)
        Column(Modifier.weight(1f).padding(horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = Color.White, textAlign = TextAlign.Center, maxLines = 1)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.85f), maxLines = 1)
        }
        if (trailing != null) trailing() else Box(Modifier.size(Spacing.IconTile + 6.dp))
    }
}
