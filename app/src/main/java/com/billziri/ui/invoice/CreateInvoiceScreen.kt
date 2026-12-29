package com.billziri.ui.invoice

import com.billziri.ui.components.Avatar
import com.billziri.ui.components.PickerItem
import com.billziri.ui.components.SearchPickerDialog
import com.billziri.ui.components.HeaderTile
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.billziri.ui.components.AppFilterChip
import com.billziri.ui.components.FormColumn
import com.billziri.ui.components.FormRow
import com.billziri.ui.components.SegmentedToggle
import com.billziri.ui.components.FormField
import com.billziri.ui.components.PickerField
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.billziri.ui.components.GradientButton
import com.billziri.ui.components.IconTile
import com.billziri.ui.components.SectionLabel
import com.billziri.ui.components.SoftCard
import com.billziri.ui.components.SubtleButton
import com.billziri.ui.theme.*
import com.billziri.util.formatPaise
import com.billziri.util.parsePercentToBp
import com.billziri.util.parseRupeesToPaise
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private val DateFmt = DateTimeFormatter.ofPattern("d MMM yyyy")

@Composable
fun CreateInvoiceScreen(
    onBack: () -> Unit,
    onSaved: (Long) -> Unit = { onBack() },
    editInvoiceId: Long? = null,
    onUpgrade: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    vm: InvoiceViewModel = viewModel(),
) {
    var showItemDialog by remember { mutableStateOf(false) }
    var showClientDialog by remember { mutableStateOf(false) }
    var pickingDate by remember { mutableStateOf<DateField?>(null) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    androidx.compose.runtime.LaunchedEffect(editInvoiceId) { vm.begin(editInvoiceId) }
    val editing = vm.editingId != null || editInvoiceId != null
    // Leaving an edit without saving must not leave its changes behind (rotation, though, keeps them).
    val activity = context as? android.app.Activity
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { if (activity?.isChangingConfigurations != true) vm.discardEdit() }
    }

    // Leaving with unsaved work asks first; a new invoice can also be kept as a draft.
    var confirmLeave by remember { mutableStateOf(false) }
    val requestBack: () -> Unit = { if (vm.hasUnsavedChanges) confirmLeave = true else onBack() }
    androidx.activity.compose.BackHandler(enabled = vm.hasUnsavedChanges) { confirmLeave = true }
    if (confirmLeave) {
        val isEdit = vm.editingId != null
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirmLeave = false },
            title = { Text(if (isEdit) "Discard your changes?" else "Leave this invoice?") },
            text = {
                Text(
                    if (isEdit) "Your edits to this invoice haven't been saved."
                    else "It hasn't been saved yet. Keep it as a draft to carry on later, or discard it.",
                )
            },
            confirmButton = {
                Row {
                    if (!isEdit) TextButton({ confirmLeave = false; onBack() }) { Text("Keep draft") }
                    TextButton({ confirmLeave = false; vm.discardAll(); onBack() }) { Text("Discard") }
                }
            },
            dismissButton = { TextButton({ confirmLeave = false }) { Text("Keep editing") } },
        )
    }

    fun preview() {
        scope.launch {
            val doc = vm.previewDocument()
            if (doc == null) {
                android.widget.Toast.makeText(context, "Add a client and an item to preview", android.widget.Toast.LENGTH_SHORT).show()
                return@launch
            }
            try {
                val file = com.billziri.pdf.InvoicePdfActions.renderDraft(context, doc)
                com.billziri.pdf.InvoicePdfActions.view(context, file, "Preview ${doc.invoice.number}")
            } catch (e: Exception) {
                android.widget.Toast.makeText(context, "Could not create the preview", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }

    Column(
        modifier
            .fillMaxSize()
            .appBackground()
            .verticalScroll(rememberScrollState())
            .screenPadding(bottom = 24.dp),
    ) {
        ScreenHeader(if (editing) "Edit Invoice" else "Create Invoice", requestBack, trailing = { HeaderTile(Icons.Default.Search, "Preview PDF", { preview() }) })
        Spacer(Modifier.height(20.dp))

        // Free plan: say how many invoices are left before the limit bites, and link to the plans.
        val left = if (vm.editingId == null && editInvoiceId == null) vm.freeLeft else null
        if (left != null) {
            SoftCard(Modifier.fillMaxWidth().clickable { onUpgrade("Upgrade for unlimited invoices every month") }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (left > 0) "$left free invoice${if (left == 1) "" else "s"} left this month" else "No free invoices left this month",
                        Modifier.weight(1f), style = MaterialTheme.typography.titleSmall,
                        color = if (left > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error,
                    )
                    Text("See Pro", style = MaterialTheme.typography.labelLarge, color = BrandBlue)
                }
            }
            Spacer(Modifier.height(Spacing.CardGap))
        }

        SectionLabel("Details")
        SoftCard(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text("No. ${vm.number}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.height(10.dp))
                    Text(vm.businessName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    Text(vm.businessEmail, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.billZiri.textSecondary)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Place of supply", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        if (vm.isIntraState) "Same state" else "Other state",
                        style = MaterialTheme.typography.titleSmall, color = BrandBlue,
                    )
                    Text(
                        if (vm.isIntraState) "CGST + SGST" else "IGST",
                        style = MaterialTheme.typography.labelLarge, color = MaterialTheme.billZiri.textSecondary,
                    )
                }
            }
        }

        Spacer(Modifier.height(Spacing.CardGap))
        SectionLabel("Client")
        SoftCard(Modifier.fillMaxWidth().clickable { showClientDialog = true }) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                val c = vm.client
                if (c != null) Avatar(c.name, 40.dp) else Box(
                    Modifier.size(40.dp).clip(CircleShape).background(InfoTile),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Default.Person, null, Modifier.size(20.dp), tint = InfoFg) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(c?.name ?: "Select client", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        c?.let { listOf("State ${it.stateCode}", it.gstin).filter { x -> x.isNotBlank() }.joinToString(" · ") } ?: "Tap to choose or add",
                        style = MaterialTheme.typography.labelLarge, color = MaterialTheme.billZiri.textSecondary,
                    )
                }
                Icon(Icons.Default.Edit, "Edit client", Modifier.size(18.dp), tint = MaterialTheme.billZiri.textMuted)
            }
        }

        Spacer(Modifier.height(Spacing.CardGap))
        SectionLabel("Item")
        SoftCard(Modifier.fillMaxWidth(), padding = androidx.compose.foundation.layout.PaddingValues(vertical = 6.dp, horizontal = Spacing.CardPad)) {
            Column {
                vm.items.forEach { item ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconTile(Icons.Default.Edit, PurpleFg, PurpleTile)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(item.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                "QTY : ${item.quantity.stripTrailingZeros().toPlainString()} x ${formatPaise(item.unitPricePaise)} · GST ${formatBp(item.gstRateBp)}",
                                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.billZiri.textSecondary,
                            )
                            if (item.discountPaise > 0) Text(
                                "Discount −${formatPaise(item.discountPaise)}",
                                style = MaterialTheme.typography.labelMedium, color = SuccessFg,
                            )
                        }
                        Text(
                            formatPaise((java.math.BigDecimal(item.unitPricePaise).multiply(item.quantity).setScale(0, java.math.RoundingMode.HALF_UP).toLong() - item.discountPaise).coerceAtLeast(0)),
                            style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface,
                        )
                        Icon(
                            Icons.Default.Delete, "Remove ${item.name}",
                            Modifier.padding(start = 8.dp).size(20.dp).clickable { vm.removeItem(item) },
                            tint = MaterialTheme.billZiri.textMuted,
                        )
                    }
                }
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(Radius.Control)).clickable { showItemDialog = true }.padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(Icons.Default.Add, null, Modifier.size(18.dp), tint = BrandBlue)
                    Spacer(Modifier.width(6.dp))
                    Text("Add item", style = MaterialTheme.typography.titleSmall, color = BrandBlue)
                }
            }
        }

        Spacer(Modifier.height(Spacing.CardGap))
        SectionLabel("Date")
        SoftCard(Modifier.fillMaxWidth()) {
            FormRow {
                PickerField("Invoice date", vm.invoiceDate.format(DateFmt), { pickingDate = DateField.Invoice }, Modifier.weight(1f), icon = Icons.Default.DateRange)
                PickerField("Due date", vm.dueDate.format(DateFmt), { pickingDate = DateField.Due }, Modifier.weight(1f), icon = Icons.Default.DateRange)
            }
        }
        if (vm.dueDate.isBefore(vm.invoiceDate)) {
            Text("Due date is before the invoice date", Modifier.padding(top = 6.dp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
        }

        Spacer(Modifier.height(Spacing.CardGap))
        SoftCard(Modifier.fillMaxWidth(), padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Prices include GST", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Switch(vm.pricesIncludeGst, { vm.pricesIncludeGst = it })
            }
        }

        Spacer(Modifier.height(Spacing.CardGap))
        SectionLabel("Discount & shipping")
        SoftCard(Modifier.fillMaxWidth()) {
            FormColumn {
                FormRow {
                    FormField(
                        vm.discountText, { vm.discountText = it }, "Discount on invoice", Modifier.weight(1f),
                        isError = !vm.discountValid, keyboard = KeyboardType.Decimal,
                        prefix = if (vm.discountMode == AmountMode.AMOUNT) "₹" else null,
                        suffix = if (vm.discountMode == AmountMode.PERCENT) "%" else null,
                    )
                    SegmentedToggle(
                        listOf("₹", "%"), if (vm.discountMode == AmountMode.AMOUNT) 0 else 1,
                        { vm.discountMode = if (it == 0) AmountMode.AMOUNT else AmountMode.PERCENT },
                    )
                }
                FormRow {
                    FormField(
                        vm.shippingText, { vm.shippingText = it }, "Shipping", Modifier.weight(1f),
                        isError = !vm.shippingValid, keyboard = KeyboardType.Decimal, prefix = "₹",
                    )
                    FormField(
                        vm.shippingGstText, { vm.shippingGstText = it }, "GST rate", Modifier.weight(1f),
                        isError = !vm.shippingGstValid, keyboard = KeyboardType.Decimal, suffix = "%",
                    )
                }
                Text(
                    if (vm.items.isEmpty()) "Leave the GST rate blank to use the highest rate on the invoice."
                    else "Leave the GST rate blank to use ${formatBp(vm.autoShippingRateBp)}, the highest rate on the invoice.",
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.billZiri.textMuted,
                )
            }
        }

        Spacer(Modifier.height(Spacing.CardGap))
        SectionLabel("Notes & terms")
        SoftCard(Modifier.fillMaxWidth()) {
            FormColumn {
                FormField(vm.notes, { vm.notes = it }, "Notes (shown on the invoice)", singleLine = false, capitalization = KeyboardCapitalization.Sentences)
                FormField(vm.terms, { vm.terms = it }, "Terms & conditions", singleLine = false, capitalization = KeyboardCapitalization.Sentences)
            }
        }

        Spacer(Modifier.height(Spacing.CardGap))
        Totals(vm)

        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth()) {
            SubtleButton("Cancel", requestBack, Modifier.weight(1f))
            Spacer(Modifier.width(Spacing.CardGap))
            GradientButton(if (vm.saving) "Saving…" else if (editing) "Save changes" else "Save", { vm.save(onSaved) }, Modifier.weight(1f), enabled = vm.canSend)
        }
        if (!vm.canSend) {
            Text(
                "Add a client and at least one item to save.",
                Modifier.padding(top = 8.dp).fillMaxWidth(),
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.billZiri.textMuted,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }

    if (vm.showLimitDialog) com.billziri.ui.subscription.ProPromptDialog(
        "You've used your ${com.billziri.billing.ProConfig.FREE_MONTHLY_INVOICES} free invoices for this month. Upgrade to Pro for unlimited invoices.",
        onUpgrade = { onUpgrade("You've reached the free limit of ${com.billziri.billing.ProConfig.FREE_MONTHLY_INVOICES} invoices a month") },
        onDismiss = { vm.showLimitDialog = false },
    )
    if (showItemDialog) ItemDialog(
        catalog = vm.savedItems.collectAsState().value,
        onDismiss = { showItemDialog = false },
        onAdd = { n, h, q, p, g, save, disc -> vm.addItem(n, h, q, p, g, save, disc); showItemDialog = false },
    )
    if (showClientDialog) ClientDialog(
        saved = vm.savedCustomers.collectAsState().value,
        onDismiss = { showClientDialog = false },
        onPick = { vm.client = it; showClientDialog = false },
        onCreate = { n, e, st -> vm.createCustomer(n, e, st); showClientDialog = false },
    )
    pickingDate?.let { field ->
        DatePickDialog(
            initial = if (field == DateField.Invoice) vm.invoiceDate else vm.dueDate,
            onDismiss = { pickingDate = null },
            onPick = { d ->
                if (field == DateField.Invoice) vm.invoiceDate = d else vm.dueDate = d
                pickingDate = null
            },
        )
    }
}

private enum class DateField { Invoice, Due }

private fun formatBp(bp: Int): String = BigDecimal(bp).movePointLeft(2).stripTrailingZeros().toPlainString() + "%"

@Composable
private fun Totals(vm: InvoiceViewModel) {
    val r = vm.result
    SoftCard(Modifier.fillMaxWidth()) { Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (r.discountPaise > 0 || r.shippingTaxablePaise > 0) {
            TotalRow("Sub Total", formatPaise(r.subTotalPaise))
            if (r.discountPaise > 0) TotalRow("Discount", "−" + formatPaise(r.discountPaise))
            if (r.shippingTaxablePaise > 0) TotalRow("Shipping", formatPaise(r.shippingTaxablePaise))
            TotalRow("Taxable value", formatPaise(r.taxablePaise))
        } else {
            TotalRow("Sub Total", formatPaise(r.taxablePaise))
        }
        if (vm.isIntraState) {
            TotalRow("CGST", formatPaise(r.cgstPaise))
            TotalRow("SGST", formatPaise(r.sgstPaise))
        } else {
            TotalRow("IGST", formatPaise(r.igstPaise))
        }
        if (r.roundOffPaise != 0L) TotalRow("Round off", formatPaise(r.roundOffPaise))
        Spacer(Modifier.height(2.dp))
        TotalRow("Total", formatPaise(r.grandTotalPaise), strong = true)
    } }
}

@Composable
private fun TotalRow(label: String, value: String, strong: Boolean = false) {
    Row(Modifier.fillMaxWidth()) {
        Text(
            label, Modifier.weight(1f),
            style = if (strong) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelLarge,
            color = if (strong) MaterialTheme.colorScheme.onBackground else MaterialTheme.billZiri.textSecondary,
        )
        Text(
            value,
            style = if (strong) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge,
            color = if (strong) MaterialTheme.colorScheme.onBackground else MaterialTheme.billZiri.textSecondary,
        )
    }
}

@Composable
private fun ItemDialog(
    catalog: List<com.billziri.data.ItemEntity>,
    onDismiss: () -> Unit,
    onAdd: (String, String, BigDecimal, Long, Int, Boolean, Long) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var hsn by remember { mutableStateOf("") }
    var qty by remember { mutableStateOf("1") }
    var price by remember { mutableStateOf("") }
    var gst by remember { mutableStateOf("18") }
    var saveToCatalog by remember { mutableStateOf(false) }
    var showCatalog by remember { mutableStateOf(false) }
    var discount by remember { mutableStateOf("") }
    var percent by remember { mutableStateOf(false) }
    val q = qty.trim().toBigDecimalOrNull()?.takeIf { it.signum() > 0 }
    val p = parseRupeesToPaise(price)
    val g = parsePercentToBp(gst)
    val gross = if (q != null && p != null) BigDecimal(p).multiply(q).setScale(0, java.math.RoundingMode.HALF_UP).toLong() else 0L
    // Typed as ₹ or %, but kept as paise: that is what the invoice stores and the GST engine uses.
    val d: Long? = when {
        discount.isBlank() -> 0L
        percent -> discount.trim().toBigDecimalOrNull()?.takeIf { it.signum() >= 0 && it <= BigDecimal(100) }
            ?.let { BigDecimal(gross).multiply(it).divide(BigDecimal(100), 0, java.math.RoundingMode.HALF_UP).toLong() }
        else -> parseRupeesToPaise(discount)?.takeIf { it <= gross }
    }
    val valid = name.isNotBlank() && q != null && p != null && g != null && d != null
    // Typing a name that already exists in the catalog makes "save to catalog" pointless.
    val inCatalog = catalog.any { it.name.equals(name.trim(), ignoreCase = true) }

    if (showCatalog) SearchPickerDialog(
        title = "Saved items",
        searchHint = "Search by name or HSN",
        items = catalog.map {
            val rate = java.math.BigDecimal(it.gstRateBp).movePointLeft(2).stripTrailingZeros().toPlainString()
            PickerItem(
                it.id.toString(), it.name,
                subtitle = (if (it.hsnSac.isNotBlank()) "HSN ${it.hsnSac} · " else "") + "GST $rate%",
                trailing = formatPaise(it.unitPricePaise),
            )
        },
        onDismiss = { showCatalog = false },
        onPick = { picked ->
            catalog.firstOrNull { it.id.toString() == picked.id }?.let { c ->
                name = c.name; hsn = c.hsnSac
                price = java.math.BigDecimal(c.unitPricePaise).movePointLeft(2).stripTrailingZeros().toPlainString()
                gst = java.math.BigDecimal(c.gstRateBp).movePointLeft(2).stripTrailingZeros().toPlainString()
            }
            showCatalog = false
        },
    )

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add item") },
        text = {
            FormColumn(Modifier.verticalScroll(rememberScrollState())) {
                if (catalog.isNotEmpty()) {
                    PickerField(
                        "Saved items", "Choose from ${catalog.size} saved",
                        { showCatalog = true }, Modifier.fillMaxWidth(),
                        icon = androidx.compose.material.icons.Icons.Default.Search,
                    )
                    Text("Or enter manually", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.billZiri.textSecondary)
                }
                FormField(name, { name = it }, "Name *", capitalization = KeyboardCapitalization.Sentences)
                FormField(hsn, { hsn = it.filter(Char::isDigit).take(8) }, "HSN / SAC (optional)", keyboard = KeyboardType.Number)
                FormRow {
                    FormField(qty, { qty = it }, "Quantity *", Modifier.weight(1f), isError = q == null, keyboard = KeyboardType.Decimal)
                    FormField(price, { price = it }, "Price *", Modifier.weight(1f), isError = price.isNotEmpty() && p == null, keyboard = KeyboardType.Decimal, prefix = "₹")
                }
                FormField(gst, { gst = it }, "GST rate *", isError = g == null, keyboard = KeyboardType.Decimal, suffix = "%")
                FormRow {
                    FormField(
                        discount, { discount = it }, "Discount", Modifier.weight(1f), isError = d == null, keyboard = KeyboardType.Decimal,
                        prefix = if (!percent) "₹" else null, suffix = if (percent) "%" else null,
                        imeAction = androidx.compose.ui.text.input.ImeAction.Done,
                    )
                    SegmentedToggle(listOf("₹", "%"), if (percent) 1 else 0, { percent = it == 1 })
                }
                if (!inCatalog) Row(Modifier.fillMaxWidth().clickable { saveToCatalog = !saveToCatalog }, verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Checkbox(saveToCatalog, { saveToCatalog = it })
                    Text("Save to catalog", style = MaterialTheme.typography.labelLarge)
                }
            }
        },
        confirmButton = {
            TextButton({ onAdd(name.trim(), hsn, q!!, p!!, g!!, saveToCatalog && !inCatalog, d!!) }, enabled = valid) { Text("Add") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } },
    )
}

/** Pick a saved customer or quick-add one; full details are edited under Customers. */
@Composable
private fun ClientDialog(
    saved: List<com.billziri.data.CustomerEntity>,
    onDismiss: () -> Unit,
    onPick: (com.billziri.data.CustomerEntity) -> Unit,
    onCreate: (String, String, String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var state by remember { mutableStateOf("27") }
    var pickingState by remember { mutableStateOf(false) }
    // The saved list loads asynchronously, so decide on the form from the live list, not its first value.
    var addRequested by remember { mutableStateOf(false) }
    val adding = addRequested || saved.isEmpty()

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Client") },
        text = {
            FormColumn(Modifier.verticalScroll(rememberScrollState())) {
                if (saved.isNotEmpty()) {
                    Text("Saved customers", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.billZiri.textSecondary)
                    saved.forEach { c ->
                        TextButton({ onPick(c) }) { Text("${c.name} · ${c.stateCode}") }
                    }
                    if (!adding) TextButton({ addRequested = true }) { Text("+ New customer") }
                }
                if (adding) {
                    FormField(name, { name = it }, "Name *", capitalization = KeyboardCapitalization.Words)
                    FormField(email, { email = it.trim() }, "Email (optional)", keyboard = KeyboardType.Email, imeAction = androidx.compose.ui.text.input.ImeAction.Done)
                    com.billziri.ui.components.StateField(state, { pickingState = true })
                }
            }
        },
        confirmButton = {
            if (adding) TextButton({ onCreate(name.trim(), email.trim(), state) }, enabled = name.isNotBlank()) { Text("Save") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } },
    )
    if (pickingState) com.billziri.ui.components.StatePickerDialog(state, { pickingState = false }, { state = it; pickingState = false })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DatePickDialog(initial: LocalDate, onDismiss: () -> Unit, onPick: (LocalDate) -> Unit) {
    val state = rememberDatePickerState(initialSelectedDateMillis = initial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton({
                state.selectedDateMillis?.let { onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) } ?: onDismiss()
            }) { Text("OK") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } },
    ) { DatePicker(state) }
}
