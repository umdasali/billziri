package com.billziri.ui.drawer

import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.billziri.ui.theme.GradientDrawer
import com.billziri.ui.theme.Radius
import com.billziri.ui.theme.Spacing
import com.billziri.ui.theme.TextInverse

enum class DrawerDestination(val label: String, val icon: ImageVector) {
    Invoices("Invoices", Icons.AutoMirrored.Filled.List),
    Customers("Customers", Icons.Default.Person),
    Items("Items", Icons.Default.ShoppingCart),
    Expenses("Expenses", Icons.AutoMirrored.Filled.Send),
    Reports("Reports", Icons.Default.DateRange),
    InvoiceSettings("Invoice Settings", Icons.Default.Settings),
    Backup("Backup & Restore", Icons.Default.Lock),
    Subscriptions("Subscriptions", Icons.Default.AccountCircle),
    WriteUs("Write Us", Icons.Default.Email),
    RateUs("Rate Us", Icons.Default.Star),
}

@Composable
fun AppDrawer(
    name: String,
    email: String,
    onClose: () -> Unit,
    onNavigate: (DrawerDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    // The dashboard peeks out over the right ~26% of the screen, so content stays inside the visible strip.
    Box(modifier.fillMaxSize().background(GradientDrawer)) {
    Column(
        Modifier
            .fillMaxHeight()
            .fillMaxWidth(0.70f)
            .padding(start = Spacing.ScreenH)
            .verticalScroll(androidx.compose.foundation.rememberScrollState()) // ten entries: scroll on short phones instead of clipping
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(top = Spacing.ScreenTop, bottom = 32.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            DrawerTile(Modifier.clickable(onClick = onClose)) {
                Icon(Icons.Default.Close, "Close menu", Modifier.size(20.dp), tint = TextInverse)
            }
        }
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier.size(84.dp).clip(RoundedCornerShape(Radius.Card + 4.dp)).background(Color.White.copy(alpha = 0.25f)),
            contentAlignment = Alignment.Center,
        ) { Text(name.take(1).uppercase(), style = MaterialTheme.typography.displaySmall, color = TextInverse) }
        Spacer(Modifier.height(12.dp))
        Text(name, style = MaterialTheme.typography.titleLarge, color = TextInverse)
        if (email.isNotBlank()) Text(email, style = MaterialTheme.typography.labelLarge, color = TextInverse.copy(alpha = 0.75f))
        Spacer(Modifier.height(32.dp))

        DrawerDestination.entries.forEach { dest ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(Radius.Control)).clickable { onNavigate(dest) }.padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DrawerTile { Icon(dest.icon, null, Modifier.size(Spacing.IconTileGlyph), tint = TextInverse) }
                Spacer(Modifier.width(14.dp))
                Text(dest.label, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, color = TextInverse)
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = TextInverse.copy(alpha = 0.8f))
            }
        }

    }
    }
}

@Composable
private fun DrawerTile(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier.size(Spacing.IconTile + 4.dp).clip(RoundedCornerShape(Radius.Control)).background(Color.White.copy(alpha = 0.2f)),
        contentAlignment = Alignment.Center,
    ) { content() }
}
