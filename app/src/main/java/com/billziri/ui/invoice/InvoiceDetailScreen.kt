package com.billziri.ui.invoice

import androidx.compose.ui.unit.sp
import com.billziri.ui.dashboard.isLate
import com.billziri.ui.dashboard.balancePaise
import com.billziri.ui.dashboard.isPartiallyPaid
import com.billziri.ui.components.StatusPill
import com.billziri.ui.components.Avatar
import com.billziri.ui.components.HeroSurface
import com.billziri.ui.components.ScreenHeader
import com.billziri.ui.components.screenPadding
import com.billziri.ui.components.appBackground
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.billziri.data.AppDatabase
import com.billziri.data.InvoiceEntity
import com.billziri.data.InvoiceStatus
import com.billziri.ui.dashboard.isOpen
import com.billziri.pdf.InvoicePdfActions
import com.billziri.ui.components.GradientButton
import com.billziri.ui.components.SoftCard
import com.billziri.ui.components.SubtleButton
import com.billziri.ui.theme.BrandBlue
import com.billziri.ui.theme.Radius
import com.billziri.ui.theme.Spacing
import com.billziri.ui.theme.billZiri
import com.billziri.util.formatPaise
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter

private val DateFmt = DateTimeFormatter.ofPattern("d MMM yyyy")

@Composable
fun InvoiceDetailScreen(
    invoiceId: Long,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit = {},
    onUpgrade: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val db = remember { AppDatabase.get(context) }
    val repo = remember { com.billziri.data.InvoiceRepository(db) }
    val invoice by db.invoices().observe(invoiceId).collectAsState(initial = null)
    val payments by db.payments().observeFor(invoiceId).collectAsState(initial = emptyList())
    var recording by remember { mutableStateOf(false) }
    var reminding by remember { mutableStateOf(false) }
    var deletingPayment by remember { mutableStateOf<com.billziri.data.PaymentEntity?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    fun withPdf(action: (java.io.File, InvoiceEntity) -> Unit) {
        val inv = invoice ?: return
        scope.launch {
            busy = true; error = null
            try {
                val file = InvoicePdfActions.render(context, invoiceId)
                if (file != null) action(file, inv) else error = "Invoice not found"
            } catch (e: Exception) {
                error = "Could not create the PDF: ${e.message}"
            } finally {
                busy = false
            }
        }
    }

    Column(
        modifier.fillMaxSize().appBackground()
            .verticalScroll(rememberScrollState())
            .screenPadding(bottom = 24.dp),
    ) {
        ScreenHeader(invoice?.number ?: "Invoice", onBack)
        Spacer(Modifier.height(20.dp))

        val inv = invoice
        if (inv == null) {
            Text("Loading…", color = MaterialTheme.billZiri.textSecondary, style = MaterialTheme.typography.labelLarge)
            return@Column
        }

        val today = java.time.LocalDate.now()
        val statusLabel = when { !inv.isOpen() -> "Paid"; inv.isLate(today) -> "Late"; inv.isPartiallyPaid() -> "Partial"; else -> "Open" }
        HeroSurface(Modifier.fillMaxWidth(), androidx.compose.foundation.layout.PaddingValues(20.dp)) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Total", Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.82f))
                    // The usual coloured pill would vanish on the blue hero, so it is frosted white here.
                    StatusPill(statusLabel, androidx.compose.ui.graphics.Color.White.copy(alpha = 0.24f))
                }
                Text(
                    formatPaise(inv.grandTotalPaise),
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 34.sp), color = androidx.compose.ui.graphics.Color.White,
                )
                Spacer(Modifier.height(6.dp))
                Text("${inv.number} · Due ${inv.dueDate.format(DateFmt)}", style = MaterialTheme.typography.labelMedium, color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.78f))
                Spacer(Modifier.height(14.dp))
                val fraction = if (inv.grandTotalPaise > 0) (inv.paidPaise.toFloat() / inv.grandTotalPaise).coerceIn(0f, 1f) else 0f
                androidx.compose.material3.LinearProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                    color = androidx.compose.ui.graphics.Color.White,
                    trackColor = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.25f),
                    gapSize = 0.dp,
                    drawStopIndicator = {},
                )
                Spacer(Modifier.height(8.dp))
                Row {
                    Text("Received ${formatPaise(inv.paidPaise)}", Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = androidx.compose.ui.graphics.Color.White)
                    Text("Balance ${formatPaise(inv.balancePaise())}", style = MaterialTheme.typography.labelMedium, color = androidx.compose.ui.graphics.Color.White)
                }
            }
        }
        Spacer(Modifier.height(Spacing.CardGap))
        SoftCard(Modifier.fillMaxWidth()) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(inv.customerName, 44.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Billed to", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.billZiri.textSecondary)
                        Text(inv.customerName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row {
                    Column(Modifier.weight(1f)) {
                        Text("Invoice date", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.billZiri.textSecondary)
                        Text(inv.invoiceDate.format(DateFmt), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Due date", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.billZiri.textSecondary)
                        Text(inv.dueDate.format(DateFmt), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        com.billziri.ui.components.SectionLabel("Summary")
        SoftCard(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                // The walk from sub total to taxable value only appears when a discount or shipping changed it.
                if (inv.discountTotalPaise > 0 || inv.shippingTaxablePaise > 0) {
                    SummaryRow("Sub total", formatPaise(inv.subTotalPaise))
                    if (inv.discountTotalPaise > 0) SummaryRow("Discount", "−" + formatPaise(inv.discountTotalPaise))
                    if (inv.shippingTaxablePaise > 0) SummaryRow("Shipping", formatPaise(inv.shippingTaxablePaise))
                }
                SummaryRow("Taxable value", formatPaise(inv.taxablePaise))
                if (inv.customerStateCode == inv.sellerStateCode) {
                    SummaryRow("CGST", formatPaise(inv.cgstPaise))
                    SummaryRow("SGST", formatPaise(inv.sgstPaise))
                } else {
                    SummaryRow("IGST", formatPaise(inv.igstPaise))
                }
                if (inv.roundOffPaise != 0L) SummaryRow("Round off", formatPaise(inv.roundOffPaise))
                androidx.compose.material3.HorizontalDivider(Modifier.padding(vertical = 4.dp), color = MaterialTheme.billZiri.divider)
                SummaryRow("Total", formatPaise(inv.grandTotalPaise), strong = true)
            }
        }

        if (inv.notes.isNotBlank() || inv.terms.isNotBlank()) {
            Spacer(Modifier.height(Spacing.CardGap))
            SoftCard(Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (inv.notes.isNotBlank()) Column {
                        Text("Notes", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.billZiri.textSecondary)
                        Text(inv.notes, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                    }
                    if (inv.terms.isNotBlank()) Column {
                        Text("Terms & conditions", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.billZiri.textSecondary)
                        Text(inv.terms, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        com.billziri.ui.components.SectionLabel("Payments")
        SoftCard(Modifier.fillMaxWidth(), padding = androidx.compose.foundation.layout.PaddingValues(vertical = 4.dp, horizontal = Spacing.CardPad)) {
            Column {
                if (payments.isEmpty()) {
                    Text(
                        "No payments recorded yet.",
                        Modifier.padding(vertical = 12.dp),
                        style = MaterialTheme.typography.labelLarge, color = MaterialTheme.billZiri.textSecondary,
                    )
                }
                payments.forEachIndexed { i, p ->
                    if (i > 0) androidx.compose.material3.HorizontalDivider(color = MaterialTheme.billZiri.divider)
                    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(formatPaise(p.amountPaise), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                listOf(p.paidOn.format(DateFmt), p.method.label, p.note).filter { it.isNotBlank() }.joinToString(" · "),
                                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.billZiri.textSecondary,
                            )
                        }
                        androidx.compose.material3.IconButton({ deletingPayment = p }) {
                            Icon(androidx.compose.material.icons.Icons.Default.Delete, "Remove payment", tint = MaterialTheme.billZiri.textMuted)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        GradientButton(
            if (busy) "Preparing PDF…" else "Share PDF",
            { withPdf { f, i -> InvoicePdfActions.share(context, f, "Invoice ${i.number}") } },
            Modifier.fillMaxWidth(), enabled = !busy,
        )
        Spacer(Modifier.height(12.dp))
        if (inv.isOpen()) {
            Spacer(Modifier.height(12.dp))
            SubtleButton("Record payment", { recording = true }, Modifier.fillMaxWidth())
            Spacer(Modifier.height(12.dp))
            SubtleButton(
                "Send payment reminder",
                { if (com.billziri.billing.Entitlements.allowsPro) reminding = true else onUpgrade("Payment reminders are part of BillZiri Pro") },
                Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(12.dp))
        SubtleButton("Print / Save as PDF", { withPdf { f, i -> InvoicePdfActions.print(context, f, "Invoice ${i.number}") } }, Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        SubtleButton("Edit invoice", { onEdit(invoiceId) }, Modifier.fillMaxWidth())
        Spacer(Modifier.height(20.dp))
        Text(
            "Delete invoice",
            Modifier.fillMaxWidth().clip(RoundedCornerShape(Radius.Control)).clickable { confirmDelete = true }.padding(vertical = 12.dp),
            style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center,
        )
        error?.let {
            Text(it, Modifier.padding(top = 12.dp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
        }
    }

    val inv = invoice
    if (reminding && inv != null) ReminderDialog(inv) { reminding = false }
    if (recording && inv != null) PaymentDialog(
        balancePaise = inv.balancePaise(),
        onDismiss = { recording = false },
        onSave = { amount, date, method, note ->
            recording = false
            scope.launch { repo.addPayment(invoiceId, amount, date, method, note) }
        },
    )
    deletingPayment?.let { p ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { deletingPayment = null },
            title = { Text("Remove this payment?") },
            text = { Text("${formatPaise(p.amountPaise)} on ${p.paidOn.format(DateFmt)} will be taken off what's been received.") },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    deletingPayment = null
                    scope.launch { repo.deletePayment(p.id) }
                }) { Text("Remove", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { deletingPayment = null }) { Text("Cancel") } },
        )
    }

    if (confirmDelete) androidx.compose.material3.AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Delete ${invoice?.number ?: "invoice"}?") },
        text = { Text("This permanently removes the invoice and its line items. It can't be undone.") },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = {
                confirmDelete = false
                scope.launch {
                    AppDatabase.get(context).invoices().delete(invoiceId)
                    onBack()
                }
            }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { androidx.compose.material3.TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
    )
}

@Composable
private fun SummaryRow(label: String, value: String, strong: Boolean = false) {
    Row(Modifier.fillMaxWidth()) {
        Text(
            label, Modifier.weight(1f),
            style = if (strong) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelLarge,
            color = if (strong) MaterialTheme.colorScheme.onSurface else MaterialTheme.billZiri.textSecondary,
        )
        Text(
            value,
            style = if (strong) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
