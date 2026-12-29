package com.billziri.ui.dashboard

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.billziri.data.InvoiceEntity
import com.billziri.ui.components.LimitFontScale
import com.billziri.ui.components.ChartColors
import com.billziri.ui.components.HeaderTile
import com.billziri.ui.components.HeroSurface
import com.billziri.ui.components.appBackground
import com.billziri.ui.components.panel
import com.billziri.ui.components.gradientPanel
import com.billziri.ui.components.screenPadding
import androidx.compose.foundation.layout.PaddingValues
import com.billziri.ui.components.IconTile
import com.billziri.ui.components.IncomeChart
import com.billziri.ui.components.SoftCard
import com.billziri.ui.components.StatusPill
import com.billziri.ui.components.bounceClick
import com.billziri.ui.components.entrance
import com.billziri.ui.components.rememberCountUp
import com.billziri.ui.invoice.InvoiceGroup
import com.billziri.ui.theme.*
import com.billziri.util.formatPaise
import java.time.LocalDate
import java.time.LocalTime

@Composable
fun DashboardScreen(
    stats: DashboardStats,
    recent: List<InvoiceEntity>,
    period: IncomePeriod,
    businessName: String,
    onPeriodChange: (IncomePeriod) -> Unit,
    onMenu: () -> Unit,
    onNotifications: () -> Unit,
    onCreateInvoice: () -> Unit,
    onOpenInvoice: (Long) -> Unit,
    onOpenInvoices: () -> Unit,
    onOpenCustomers: () -> Unit,
    onOpenItems: () -> Unit,
    onOpenBackup: () -> Unit,
    modifier: Modifier = Modifier,
    today: LocalDate = LocalDate.now(),
) {
    val canvas = MaterialTheme.colorScheme.background
    Box(modifier.fillMaxSize().appBackground()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .screenPadding(bottom = 132.dp),
            verticalArrangement = Arrangement.spacedBy(Spacing.Section),
        ) {
            TopBar(businessName, stats.lateCount, onMenu, onNotifications, Modifier.entrance(0))
            HeroCard(stats, period, onPeriodChange, Modifier.entrance(1))
            QuickActions(onOpenInvoices, onOpenCustomers, onOpenItems, onOpenBackup, Modifier.entrance(2))
            StatsGrid(stats, Modifier.entrance(3))

            if (recent.isNotEmpty()) {
                Column(Modifier.entrance(4), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Recent invoices", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp), color = MaterialTheme.colorScheme.onBackground)
                        Text(
                            "See all",
                            Modifier.clip(RoundedCornerShape(Radius.Badge)).bounceClick(onOpenInvoices).padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelLarge, color = BrandBlue,
                        )
                    }
                    InvoiceGroup(recent, today, onOpenInvoice, Modifier.entrance(5))
                }
            }
        }

        com.billziri.ui.components.StatusBarScrim(Modifier.align(Alignment.TopStart))

        NewInvoiceButton(
            onCreateInvoice,
            Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.navigationBars).padding(bottom = 20.dp).entrance(6, offset = 40.dp),
        )
    }
}

@Composable
private fun TopBar(businessName: String, lateCount: Int, onMenu: () -> Unit, onNotifications: () -> Unit, modifier: Modifier = Modifier) {
    val hour = remember { LocalTime.now().hour }
    val greeting = when { hour < 12 -> "Good morning"; hour < 17 -> "Good afternoon"; else -> "Good evening" }
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        HeaderTile(Icons.Default.Menu, "Open menu", onMenu)
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(greeting, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.billZiri.textSecondary)
            Text(
                businessName.ifBlank { "Welcome" },
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        // The badge counts overdue invoices, the thing that most needs attention.
        HeaderTile(Icons.Default.Notifications, "Overdue invoices: $lateCount", onNotifications, badge = lateCount)
    }
}

@Composable
private fun HeroCard(stats: DashboardStats, period: IncomePeriod, onPeriodChange: (IncomePeriod) -> Unit, modifier: Modifier = Modifier) {
    val total = rememberCountUp(stats.periodTotalPaise, durationMs = 1100)
    HeroSurface(modifier.fillMaxWidth(), PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 12.dp)) {
        Column {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text("Total invoiced", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.82f))
                    Spacer(Modifier.height(2.dp))
                    Text(
                        formatPaise(total),
                        style = MaterialTheme.typography.displaySmall.copy(fontSize = 34.sp),
                        color = Color.White, maxLines = 1,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(period.rangeLabel, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.78f))
                }
                PeriodToggle(period, onPeriodChange)
            }
            Spacer(Modifier.height(10.dp))
            LimitFontScale(1.15f) {
                IncomeChart(
                    labels = stats.buckets.map { it.label },
                    valuesPaise = stats.buckets.map { it.totalPaise },
                    colors = ChartColors.onGradient(),
                )
            }
            if (stats.totalCount == 0) {
                Text(
                    "Create your first invoice to see your income here.",
                    Modifier.padding(bottom = 8.dp),
                    style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.85f),
                )
            }
        }
    }
}

/** Two-option pill whose white thumb glides between the options. */
@Composable
private fun PeriodToggle(selected: IncomePeriod, onChange: (IncomePeriod) -> Unit) = LimitFontScale(1.15f) {
    val optionWidth = 76.dp
    val thumbX by animateDpAsState(optionWidth * selected.ordinal, tween(280, easing = FastOutSlowInEasing), label = "thumb")
    Box(Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.2f)).padding(3.dp)) {
        Box(
            Modifier.offset(x = thumbX).width(optionWidth).height(28.dp)
                .clip(RoundedCornerShape(50)).background(Color.White),
        )
        Row {
            IncomePeriod.entries.forEach { p ->
                val textColor by animateColorAsState(if (p == selected) BrandIndigo else Color.White, tween(240), label = "toggleText")
                Box(
                    Modifier.width(optionWidth).height(28.dp).clip(RoundedCornerShape(50))
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onChange(p) },
                    contentAlignment = Alignment.Center,
                ) { Text(p.label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = textColor) }
            }
        }
    }
}

@Composable
private fun QuickActions(onInvoices: () -> Unit, onCustomers: () -> Unit, onItems: () -> Unit, onBackup: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        QuickAction("Invoices", Icons.AutoMirrored.Filled.List, InfoFg, InfoTile, onInvoices)
        QuickAction("Customers", Icons.Default.Person, PurpleFg, PurpleTile, onCustomers)
        QuickAction("Items", Icons.Default.ShoppingCart, WarningFg, WarningTile, onItems)
        QuickAction("Backup", Icons.Default.Lock, SuccessFg, SuccessTile, onBackup)
    }
}

@Composable
private fun QuickAction(label: String, icon: ImageVector, fg: Color, tile: Color, onClick: () -> Unit) = LimitFontScale(1.2f) {
    Column(Modifier.widthIn(min = 72.dp).bounceClick(onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(60.dp).panel(RoundedCornerShape(20.dp), tint = tile, elevation = 8.dp),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, label, Modifier.size(26.dp), tint = fg) }
        Spacer(Modifier.height(8.dp))
        Text(label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onBackground, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun StatsGrid(stats: DashboardStats, modifier: Modifier = Modifier) {
    val open = rememberCountUp(stats.openPaise)
    val thisMonth = rememberCountUp(stats.thisMonthPaise)
    val avg = rememberCountUp(stats.avgPaise)
    val paid = rememberCountUp(stats.paidPaise)
    val change = percentChange(stats.thisMonthPaise, stats.lastMonthPaise)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            StatTile(
                Icons.Default.Info, Brush.linearGradient(listOf(Color(0xFFFFB020), Color(0xFFF26B1D))), Color(0xFFF26B1D),
                "Open invoices", formatPaise(open), "${stats.openCount} unpaid", Modifier.weight(1f),
            ) { if (stats.lateCount > 0) StatPill("${stats.lateCount} late") }
            StatTile(
                Icons.Default.DateRange, Brush.linearGradient(listOf(Color(0xFF26B5F6), Color(0xFF3B7CF5))), BrandBlue,
                "This month", formatPaise(thisMonth),
                "${stats.thisMonthCount} invoice${if (stats.thisMonthCount == 1) "" else "s"}", Modifier.weight(1f),
            ) {
                if (change != null) StatPill(if (change >= 0) "▲ $change%" else "▼ ${-change}%")
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            StatTile(
                Icons.Default.Check, Brush.linearGradient(listOf(Color(0xFF2AD18D), Color(0xFF0E9F8E))), Color(0xFF0E9F8E),
                "Collected", formatPaise(paid), "${stats.paidCount} paid", Modifier.weight(1f),
            )
            StatTile(
                Icons.Default.Refresh, Brush.linearGradient(listOf(Color(0xFFB65CF0), Color(0xFF6D4AE8))), Color(0xFF6D4AE8),
                "Avg. invoice", formatPaise(avg), "${stats.totalCount} total", Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun StatPill(text: String) {
    Box(Modifier.clip(RoundedCornerShape(Radius.Badge)).background(Color.White.copy(alpha = 0.25f)).padding(horizontal = 8.dp, vertical = 3.dp)) {
        Text(text, style = MaterialTheme.typography.labelSmall, color = Color.White)
    }
}

/** Bold gradient stat card: white text on a saturated colour, one hue per metric. */
@Composable
private fun StatTile(
    icon: ImageVector, brush: Brush, glow: Color,
    label: String, value: String, sub: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) = LimitFontScale(1.15f) {
    Box(modifier.gradientPanel(RoundedCornerShape(Radius.Card), brush, elevation = 12.dp, glow = glow).padding(16.dp)) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).background(Color.White.copy(alpha = 0.25f)), contentAlignment = Alignment.Center) {
                    Icon(icon, null, Modifier.size(17.dp), tint = Color.White)
                }
                Spacer(Modifier.width(8.dp))
                Text(label, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.92f), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(14.dp))
            Text(
                value,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 22.sp, fontWeight = FontWeight.Bold),
                color = Color.White, maxLines = 1,
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                trailing?.invoke()
                Text(sub, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.85f), maxLines = 1)
            }
        }
    }
}

@Composable
private fun NewInvoiceButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .gradientPanel(RoundedCornerShape(30.dp), GradientPrimary, elevation = 18.dp, glow = BrandIndigo)
            .bounceClick(onClick)
            .padding(horizontal = 28.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Default.Add, null, Modifier.size(22.dp), tint = Color.White)
        Spacer(Modifier.width(8.dp))
        Text("New invoice", style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp), color = Color.White)
    }
}

/** Paid / Late / Open badge, shared with the invoice list and detail screens. */
@Composable
fun InvoiceStatusPill(inv: InvoiceEntity, today: LocalDate = LocalDate.now()) {
    when {
        !inv.isOpen() -> StatusPill("Paid", SuccessTile, MaterialTheme.billZiri.pillOk)
        inv.isLate(today) -> StatusPill("Late", WarningTile, MaterialTheme.billZiri.pillWarn)
        inv.isPartiallyPaid() -> StatusPill("Partial", InfoTile, MaterialTheme.billZiri.pillInfo)
        else -> StatusPill("Open", InfoTile, MaterialTheme.billZiri.pillInfo)
    }
}

private fun Color.luminance() = 0.2126f * red + 0.7152f * green + 0.0722f * blue

