package com.billziri.ui.reports

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.billziri.data.InvoiceEntity
import com.billziri.pdf.InvoicePdfActions
import com.billziri.ui.components.AppFilterChip
import com.billziri.ui.components.Avatar
import com.billziri.ui.components.EmptyState
import com.billziri.ui.components.GradientButton
import com.billziri.ui.components.ScreenHeader
import com.billziri.ui.components.SectionLabel
import com.billziri.ui.components.SoftCard
import com.billziri.ui.components.appBackground
import com.billziri.ui.components.panel
import com.billziri.ui.components.screenPadding
import com.billziri.ui.theme.BrandBlue
import com.billziri.ui.theme.GradientRose
import com.billziri.ui.theme.Radius
import com.billziri.ui.theme.Spacing
import com.billziri.ui.theme.WarningFg
import com.billziri.ui.theme.billZiri
import com.billziri.util.formatPaise
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.format.TextStyle

private enum class ReportTab(val label: String) { Gst("GST summary"), Customers("By customer"), Profit("Profit") }

@Composable
fun ReportsScreen(invoices: List<InvoiceEntity>, expenses: List<com.billziri.data.ExpenseEntity>, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val today = remember { LocalDate.now() }
    val years = remember(invoices, expenses) {
        (availableYears(invoices, today) + expenses.map { financialYearStart(it.spentOn) }).distinct().sortedDescending()
    }
    var yearStart by rememberSaveable { mutableStateOf(financialYearStart(today)) }
    var tabName by rememberSaveable { mutableStateOf(ReportTab.Gst.name) }
    var exporting by remember { mutableStateOf(false) }
    // A year can vanish (its last invoice deleted); fall back to the newest one.
    val year = if (yearStart in years) yearStart else years.first()
    val yearInvoices = remember(invoices, year) { invoicesInYear(invoices, year) }
    val yearExpenses = remember(expenses, year) { expensesInYear(expenses, year) }
    val summary = remember(yearInvoices) { summarize(yearInvoices) }
    val tab = ReportTab.valueOf(tabName)

    Column(modifier.fillMaxSize().appBackground().verticalScroll(rememberScrollState()).screenPadding(bottom = 24.dp)) {
        ScreenHeader("Reports", onBack, subtitle = financialYearLabel(year), brush = GradientRose)
        Spacer(Modifier.height(16.dp))

        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            years.forEach { y -> AppFilterChip(y == year, { yearStart = y }, financialYearLabel(y)) }
        }
        Spacer(Modifier.height(Spacing.CardGap))

        if (yearInvoices.isEmpty() && yearExpenses.isEmpty()) {
            EmptyStateNote("Nothing in ${financialYearLabel(year)}", "Reports appear here once you create invoices or record expenses.")
            return@Column
        }

        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReportTab.entries.forEach { t -> AppFilterChip(t == tab, { tabName = t.name }, t.label) }
        }
        Spacer(Modifier.height(Spacing.CardGap))

        if (tab == ReportTab.Profit) {
            ProfitView(yearInvoices, yearExpenses, year)
            return@Column
        }
        if (yearInvoices.isEmpty()) {
            EmptyStateNote("No invoices in ${financialYearLabel(year)}", "Create an invoice to see this report.")
            return@Column
        }

        SummaryGrid(summary)
        Spacer(Modifier.height(Spacing.CardGap))
        when (tab) {
            ReportTab.Gst -> GstSummary(monthlyRows(yearInvoices, year).filter { it.count > 0 }.reversed(), summary)
            ReportTab.Customers -> CustomerSales(customerRows(yearInvoices))
            ReportTab.Profit -> Unit
        }

        Spacer(Modifier.height(20.dp))
        GradientButton(
            if (exporting) "Preparing…" else "Export invoice register (CSV)",
            {
                exporting = true
                scope.launch {
                    try {
                        val file = withContext(Dispatchers.IO) {
                            val dir = File(context.cacheDir, "invoices").apply { mkdirs() }
                            File(dir, "billziri-invoices-${financialYearLabel(year).replace(' ', '-')}.csv")
                                .also { it.writeText("\uFEFF" + invoiceRegisterCsv(yearInvoices)) } // BOM so Excel reads UTF-8 customer names correctly
                        }
                        InvoicePdfActions.shareFile(context, file, "text/csv", "BillZiri invoices ${financialYearLabel(year)}", "Share report")
                    } finally {
                        exporting = false
                    }
                }
            },
            Modifier.fillMaxWidth(), enabled = !exporting, brush = GradientRose,
        )
        Text(
            "One row per invoice with GST split out, ready to open in Excel or send to your accountant.",
            Modifier.padding(top = 8.dp).fillMaxWidth(),
            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.billZiri.textMuted, textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun EmptyStateNote(title: String, body: String) {
    Column(Modifier.fillMaxWidth().padding(top = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.height(6.dp))
        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.billZiri.textSecondary, textAlign = TextAlign.Center)
    }
}

@Composable
private fun SummaryGrid(s: ReportSummary) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.CardGap)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.CardGap)) {
            SummaryTile("Invoiced", formatPaise(s.totalPaise), "${s.count} invoice${if (s.count == 1) "" else "s"}", Modifier.weight(1f))
            SummaryTile("GST charged", formatPaise(s.taxPaise), "on ${formatPaise(s.taxablePaise)} taxable", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.CardGap)) {
            SummaryTile("Received", formatPaise(s.receivedPaise), "payments recorded", Modifier.weight(1f))
            SummaryTile(
                "Outstanding", formatPaise(s.outstandingPaise), if (s.outstandingPaise > 0) "still to collect" else "all settled",
                Modifier.weight(1f), valueColor = if (s.outstandingPaise > 0) WarningFg else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun SummaryTile(label: String, value: String, sub: String, modifier: Modifier = Modifier, valueColor: Color = MaterialTheme.colorScheme.onSurface) {
    SoftCard(modifier) {
        Column {
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.billZiri.textSecondary)
            Spacer(Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold), color = valueColor, maxLines = 1)
            Spacer(Modifier.height(2.dp))
            Text(sub, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.billZiri.textMuted, maxLines = 1)
        }
    }
}

@Composable
private fun GstSummary(months: List<MonthRow>, total: ReportSummary) {
    SectionLabel("By month")
    Column(Modifier.fillMaxWidth().panel(RoundedCornerShape(Radius.Card))) {
        months.forEachIndexed { i, m ->
            if (i > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.billZiri.divider)
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "${m.month.month.getDisplayName(TextStyle.FULL, androidx.compose.ui.text.intl.Locale.current.platformLocale)} ${m.month.year}",
                            style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text("${m.count} invoice${if (m.count == 1) "" else "s"}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.billZiri.textSecondary)
                    }
                    Text(formatPaise(m.totalPaise), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                }
                Spacer(Modifier.height(8.dp))
                TaxLine("Taxable value", m.taxablePaise)
                if (m.cgstPaise != 0L) TaxLine("CGST", m.cgstPaise)
                if (m.sgstPaise != 0L) TaxLine("SGST", m.sgstPaise)
                if (m.igstPaise != 0L) TaxLine("IGST", m.igstPaise)
            }
        }
    }

    Spacer(Modifier.height(Spacing.CardGap))
    SectionLabel("Whole year")
    SoftCard(Modifier.fillMaxWidth()) {
        Column {
            TaxLine("Taxable value", total.taxablePaise)
            TaxLine("CGST", total.cgstPaise)
            TaxLine("SGST", total.sgstPaise)
            TaxLine("IGST", total.igstPaise)
            HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.billZiri.divider)
            Row {
                Text("Total GST", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(formatPaise(total.taxPaise), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = BrandBlue)
            }
        }
    }
}

@Composable
private fun TaxLine(label: String, paise: Long) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.billZiri.textSecondary)
        Text(formatPaise(paise), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun CustomerSales(rows: List<CustomerRow>) {
    SectionLabel("Ranked by amount invoiced")
    val max = rows.maxOfOrNull { it.totalPaise }?.coerceAtLeast(1) ?: 1
    Column(Modifier.fillMaxWidth().panel(RoundedCornerShape(Radius.Card))) {
        rows.forEachIndexed { i, r ->
            if (i > 0) HorizontalDivider(Modifier.padding(start = 68.dp), color = MaterialTheme.billZiri.divider)
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(r.name, 40.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(r.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                        Text(
                            "${r.count} invoice${if (r.count == 1) "" else "s"}" + if (r.outstandingPaise > 0) " · ${formatPaise(r.outstandingPaise)} due" else "",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (r.outstandingPaise > 0) WarningFg else MaterialTheme.billZiri.textSecondary, maxLines = 1,
                        )
                    }
                    Text(formatPaise(r.totalPaise), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                }
                Spacer(Modifier.height(10.dp))
                Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(MaterialTheme.billZiri.divider)) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(r.totalPaise.toFloat() / max).clip(RoundedCornerShape(3.dp)).background(GradientRose))
                }
            }
        }
    }
}

@Composable
private fun ProfitView(yearInvoices: List<InvoiceEntity>, yearExpenses: List<com.billziri.data.ExpenseEntity>, year: Int) {
    val rows = remember(yearInvoices, yearExpenses, year) { profitRows(yearInvoices, yearExpenses, year) }
    val income = rows.sumOf { it.incomePaise }
    val spent = rows.sumOf { it.expensePaise }
    val net = income - spent
    val margin = marginPercent(income, net)
    val gain = MaterialTheme.billZiri.pillOk
    val loss = MaterialTheme.colorScheme.error

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.CardGap)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.CardGap)) {
            SummaryTile("Income", formatPaise(income), "invoiced, before GST", Modifier.weight(1f))
            SummaryTile("Expenses", formatPaise(spent), "${yearExpenses.size} recorded", Modifier.weight(1f))
        }
        SoftCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(if (net >= 0) "Net profit" else "Net loss", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.billZiri.textSecondary)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        formatPaise(net), style = MaterialTheme.typography.titleMedium.copy(fontSize = 26.sp, fontWeight = FontWeight.Bold),
                        color = if (net >= 0) gain else loss, maxLines = 1,
                    )
                }
                if (margin != null) Text("$margin% margin", style = MaterialTheme.typography.labelLarge, color = if (net >= 0) gain else loss)
            }
        }
        Text(
            "Income is what you invoiced without GST (the GST isn't yours to keep). Expenses are counted as you paid them.",
            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.billZiri.textMuted,
        )

        SectionLabel("By month")
        Column(Modifier.fillMaxWidth().panel(RoundedCornerShape(Radius.Card))) {
            val active = rows.filter { it.incomePaise != 0L || it.expensePaise != 0L }.reversed()
            if (active.isEmpty()) Text("No activity yet.", Modifier.padding(16.dp), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.billZiri.textSecondary)
            active.forEachIndexed { i, r ->
                if (i > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.billZiri.divider)
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${r.month.month.getDisplayName(TextStyle.FULL, androidx.compose.ui.text.intl.Locale.current.platformLocale)} ${r.month.year}",
                            Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            (if (r.netPaise < 0) "−" else "") + formatPaise(Math.abs(r.netPaise)),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = if (r.netPaise >= 0) gain else loss,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    TaxLine("Income", r.incomePaise)
                    TaxLine("Expenses", r.expensePaise)
                }
            }
        }

        val categories = remember(yearExpenses) { expensesByCategory(yearExpenses) }
        if (categories.isNotEmpty()) {
            SectionLabel("Where the money went")
            val max = categories.maxOf { it.totalPaise }.coerceAtLeast(1)
            Column(Modifier.fillMaxWidth().panel(RoundedCornerShape(Radius.Card))) {
                categories.forEachIndexed { i, c ->
                    if (i > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.billZiri.divider)
                    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
                        Row {
                            Column(Modifier.weight(1f)) {
                                Text(c.category.label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                Text("${c.count} expense${if (c.count == 1) "" else "s"}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.billZiri.textSecondary)
                            }
                            Text(formatPaise(c.totalPaise), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                        }
                        Spacer(Modifier.height(10.dp))
                        Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(MaterialTheme.billZiri.divider)) {
                            Box(Modifier.fillMaxHeight().fillMaxWidth(c.totalPaise.toFloat() / max).clip(RoundedCornerShape(3.dp)).background(GradientRose))
                        }
                    }
                }
            }
        }
    }
}
