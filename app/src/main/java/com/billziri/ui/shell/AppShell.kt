package com.billziri.ui.shell

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.billziri.ui.dashboard.DashboardScreen
import com.billziri.ui.drawer.AppDrawer
import com.billziri.ui.drawer.DrawerDestination

private enum class Screen { Dashboard, CreateInvoice, Profile, InvoiceDetail, Customers, Items, Invoices, Backup, Subscriptions, Reports, Expenses }

/**
 * Drawer sits behind; the active screen slides right and shrinks, leaving a
 * rounded translucent preview peeking out. Tap the preview or press back to close.
 */
@Composable
fun AppShell(overdueRequest: Int = 0) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var screen by rememberSaveable { mutableStateOf(Screen.Dashboard) }
    var openInvoiceId by rememberSaveable { mutableStateOf(0L) }
    // 0 = composing a new invoice; otherwise the id of the invoice being edited.
    var editInvoiceId by rememberSaveable { mutableStateOf(0L) }
    // Where "back" from an invoice goes: the list if that is where it was opened from.
    // The list's search and filter live here so they survive opening an invoice and coming back.
    var invoiceQuery by rememberSaveable { mutableStateOf("") }
    var invoiceFilterName by rememberSaveable { mutableStateOf(com.billziri.ui.invoice.InvoiceFilter.All.name) }
    var detailReturn by rememberSaveable { mutableStateOf(Screen.Dashboard) }
    // Tapping the daily overdue notification jumps straight to the Late list, once per tap.
    var handledOverdue by rememberSaveable { mutableStateOf(0) }
    androidx.compose.runtime.LaunchedEffect(overdueRequest) {
        if (overdueRequest > handledOverdue) {
            handledOverdue = overdueRequest
            invoiceQuery = ""
            invoiceFilterName = com.billziri.ui.invoice.InvoiceFilter.Late.name
            screen = Screen.Invoices
        }
    }
    // Where a free user was sent to the plans from, so the screen can say why.
    var upgradeReason by rememberSaveable { mutableStateOf("") }
    val needPro = { reason: String -> upgradeReason = reason; screen = Screen.Subscriptions }
    val expensesVm: com.billziri.ui.expenses.ExpensesViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val expenses by expensesVm.expenses.collectAsState()
    val dashboardVm: com.billziri.ui.dashboard.DashboardViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val invoices by dashboardVm.invoices.collectAsState()
    val businessName by dashboardVm.businessName.collectAsState()
    val stats = remember(invoices, dashboardVm.period) {
        com.billziri.ui.dashboard.computeDashboardStats(invoices, java.time.LocalDate.now(), dashboardVm.period)
    }
    // Deeper screens slide in from the right and slide back out; going deeper is "forward".
    val rank = { sc: Screen -> when (sc) { Screen.Dashboard -> 0; Screen.InvoiceDetail -> 2; else -> 1 } }
    AnimatedContent(
        targetState = screen,
        transitionSpec = {
            if (rank(targetState) > rank(initialState)) {
                (slideInHorizontally(tween(340, easing = FastOutSlowInEasing)) { it / 5 } + fadeIn(tween(300))) togetherWith
                    (fadeOut(tween(160)) + scaleOut(tween(300), targetScale = 0.96f))
            } else {
                (fadeIn(tween(300)) + scaleIn(tween(300), initialScale = 0.96f)) togetherWith
                    (slideOutHorizontally(tween(300, easing = FastOutSlowInEasing)) { it / 5 } + fadeOut(tween(200)))
            }.using(SizeTransform(clip = false))
        },
        label = "screens",
    ) { current ->
        Box(Modifier.fillMaxSize()) {
        when (current) {
            Screen.CreateInvoice -> {
                val leave = { screen = if (editInvoiceId != 0L) Screen.InvoiceDetail else Screen.Dashboard }
                BackHandler { leave() }
                com.billziri.ui.invoice.CreateInvoiceScreen(
                    onBack = leave,
                    onSaved = { id ->
                        if (editInvoiceId == 0L) detailReturn = Screen.Invoices
                        openInvoiceId = id; editInvoiceId = 0L; screen = Screen.InvoiceDetail
                    },
                    editInvoiceId = editInvoiceId.takeIf { it != 0L },
                    onUpgrade = needPro,
                )
            }
            Screen.InvoiceDetail -> {
                BackHandler { screen = detailReturn }
                com.billziri.ui.invoice.InvoiceDetailScreen(
                    openInvoiceId,
                    onBack = { screen = detailReturn },
                    onEdit = { editInvoiceId = it; screen = Screen.CreateInvoice },
                    onUpgrade = needPro,
                )
            }
            Screen.Backup -> {
                BackHandler { screen = Screen.Dashboard }
                com.billziri.ui.backup.BackupScreen(onBack = { screen = Screen.Dashboard })
            }
            Screen.Invoices -> {
                BackHandler { screen = Screen.Dashboard }
                com.billziri.ui.invoice.InvoicesScreen(
                    invoices = invoices,
                    query = invoiceQuery,
                    onQueryChange = { invoiceQuery = it },
                    filter = com.billziri.ui.invoice.InvoiceFilter.valueOf(invoiceFilterName),
                    onFilterChange = { invoiceFilterName = it.name },
                    onBack = { screen = Screen.Dashboard },
                    onCreate = { editInvoiceId = 0L; screen = Screen.CreateInvoice },
                    onOpen = { openInvoiceId = it; detailReturn = Screen.Invoices; screen = Screen.InvoiceDetail },
                )
            }
            Screen.Reports -> {
                BackHandler { screen = Screen.Dashboard }
                com.billziri.ui.reports.ReportsScreen(invoices = invoices, expenses = expenses, onBack = { screen = Screen.Dashboard })
            }
            Screen.Expenses -> {
                BackHandler { screen = Screen.Dashboard }
                com.billziri.ui.expenses.ExpensesScreen(onBack = { screen = Screen.Dashboard }, vm = expensesVm)
            }
            Screen.Subscriptions -> {
                BackHandler { screen = Screen.Dashboard }
                com.billziri.ui.subscription.SubscriptionScreen(onBack = { screen = Screen.Dashboard }, reason = upgradeReason)
            }
            Screen.Profile -> {
                BackHandler { screen = Screen.Dashboard }
                com.billziri.ui.profile.BusinessProfileScreen(onBack = { screen = Screen.Dashboard }, onUpgrade = needPro)
            }
            Screen.Customers -> {
                BackHandler { screen = Screen.Dashboard }
                com.billziri.ui.customers.CustomersScreen(onBack = { screen = Screen.Dashboard })
            }
            Screen.Items -> {
                BackHandler { screen = Screen.Dashboard }
                com.billziri.ui.items.ItemsScreen(onBack = { screen = Screen.Dashboard })
            }
            Screen.Dashboard -> DashboardWithDrawer(
                stats = stats,
                invoices = invoices,
                period = dashboardVm.period,
                businessName = businessName,
                onPeriodChange = { dashboardVm.period = it },
                go = { screen = it },
                createInvoice = { editInvoiceId = 0L; screen = Screen.CreateInvoice },
                openInvoice = { openInvoiceId = it; detailReturn = Screen.Dashboard; screen = Screen.InvoiceDetail },
                openInvoices = { invoiceQuery = ""; invoiceFilterName = it.name; screen = Screen.Invoices },
                needPro = needPro,
            )
        }
        // The dashboard draws its own scrim inside the card that slides over the drawer.
        if (current != Screen.Dashboard) com.billziri.ui.components.StatusBarScrim(Modifier.align(androidx.compose.ui.Alignment.TopStart))
        }
    }
}

@Composable
private fun DashboardWithDrawer(
    stats: com.billziri.ui.dashboard.DashboardStats,
    invoices: List<com.billziri.data.InvoiceEntity>,
    period: com.billziri.ui.dashboard.IncomePeriod,
    businessName: String,
    onPeriodChange: (com.billziri.ui.dashboard.IncomePeriod) -> Unit,
    go: (Screen) -> Unit,
    openInvoice: (Long) -> Unit,
    openInvoices: (com.billziri.ui.invoice.InvoiceFilter) -> Unit,
    createInvoice: () -> Unit,
    needPro: (String) -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var open by rememberSaveable { mutableStateOf(false) }
    val progress by animateFloatAsState(if (open) 1f else 0f, spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow), label = "drawer")
    BackHandler(enabled = open) { open = false }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val widthPx = constraints.maxWidth.toFloat()
        if (progress > 0f) {
            AppDrawer(
                name = businessName.ifBlank { "BillZiri" },
                email = "",
                onClose = { open = false },
                onNavigate = {
                    open = false
                    when (it) {
                        DrawerDestination.Invoices -> openInvoices(com.billziri.ui.invoice.InvoiceFilter.All)
                        DrawerDestination.InvoiceSettings -> go(Screen.Profile)
                        DrawerDestination.Backup -> go(Screen.Backup)
                        DrawerDestination.Customers -> go(Screen.Customers)
                        DrawerDestination.Items -> go(Screen.Items)
                        DrawerDestination.Reports -> if (com.billziri.billing.Entitlements.allowsPro) go(Screen.Reports) else needPro("Reports are part of BillZiri Pro")
                        DrawerDestination.Expenses -> if (com.billziri.billing.Entitlements.allowsPro) go(Screen.Expenses) else needPro("Expenses are part of BillZiri Pro")
                        DrawerDestination.Subscriptions -> needPro("")
                        DrawerDestination.WriteUs -> com.billziri.AppInfo.writeToUs(context)
                        DrawerDestination.RateUs -> com.billziri.AppInfo.rateUs(context)
                    }
                },
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = widthPx * 0.74f * progress
                    val s = 1f - 0.12f * progress
                    scaleX = s; scaleY = s
                    alpha = 1f - 0.15f * progress
                    shape = RoundedCornerShape((30 * progress).dp)
                    clip = true
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                },
        ) {
            DashboardScreen(
                stats = stats,
                recent = invoices.take(5),
                period = period,
                businessName = businessName,
                onPeriodChange = onPeriodChange,
                onMenu = { open = true },
                onNotifications = { openInvoices(com.billziri.ui.invoice.InvoiceFilter.Late) },
                onCreateInvoice = createInvoice,
                onOpenInvoice = openInvoice,
                onOpenInvoices = { openInvoices(com.billziri.ui.invoice.InvoiceFilter.All) },
                onOpenCustomers = { go(Screen.Customers) },
                onOpenItems = { go(Screen.Items) },
                onOpenBackup = { go(Screen.Backup) },
            )
            if (open) Box(Modifier.fillMaxSize().clickable { open = false })
        }
    }
}
