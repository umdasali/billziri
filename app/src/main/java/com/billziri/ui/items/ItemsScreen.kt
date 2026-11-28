package com.billziri.ui.items

import com.billziri.ui.theme.WarningTile
import com.billziri.ui.theme.WarningFg
import androidx.compose.material.icons.filled.ShoppingCart
import com.billziri.ui.components.bounceClick
import com.billziri.ui.components.IconTile
import com.billziri.ui.components.SearchField
import com.billziri.ui.components.EmptyState
import com.billziri.ui.components.screenPadding
import com.billziri.ui.components.appBackground
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.billziri.data.ItemEntity
import com.billziri.ui.components.FormColumn
import com.billziri.ui.components.FormField
import com.billziri.ui.components.GradientButton
import com.billziri.ui.components.HeaderTile
import com.billziri.ui.components.ScreenHeader
import com.billziri.ui.components.SoftCard
import com.billziri.ui.components.panel
import com.billziri.ui.components.SubtleButton
import com.billziri.ui.theme.Spacing
import com.billziri.ui.theme.billZiri
import com.billziri.util.formatPaise
import com.billziri.util.parsePercentToBp
import com.billziri.util.parseRupeesToPaise
import java.math.BigDecimal

private const val NONE = -1L
private const val NEW = 0L
private val GST_SLABS = listOf("0", "5", "12", "18", "28")

private fun plain(paise: Long) = BigDecimal(paise).movePointLeft(2).stripTrailingZeros().toPlainString()

@Composable
fun ItemsScreen(onBack: () -> Unit, modifier: Modifier = Modifier, vm: ItemsViewModel = viewModel()) {
    var editingId by rememberSaveable { mutableLongStateOf(NONE) }
    val items by vm.items.collectAsState()
    BackHandler(enabled = editingId != NONE) { editingId = NONE }

    if (editingId != NONE) {
        val existing = items.firstOrNull { it.id == editingId }
        ItemForm(
            initial = existing,
            onSave = { vm.save(it) { editingId = NONE } },
            onDelete = existing?.let { i -> { vm.delete(i.id) { editingId = NONE } } },
            onCancel = { editingId = NONE },
            modifier = modifier,
        )
        return
    }

    var query by rememberSaveable { mutableStateOf("") }
    val shown = remember(items, query) {
        val q = query.trim()
        if (q.isEmpty()) items else items.filter { it.name.contains(q, true) || it.hsnSac.contains(q, true) }
    }

    Column(
        modifier.fillMaxSize().appBackground()
            .screenPadding(bottom = 0.dp),
    ) {
        ScreenHeader("Items", onBack, subtitle = "${items.size} saved", brush = com.billziri.ui.theme.GradientAmber, trailing = { HeaderTile(Icons.Default.Add, "Add item", { editingId = NEW }) })
        Spacer(Modifier.height(16.dp))
        if (items.isNotEmpty()) {
            SearchField(query, { query = it }, "Search name or HSN/SAC")
            Spacer(Modifier.height(12.dp))
        }
        if (items.isEmpty()) {
            EmptyState(Icons.Default.ShoppingCart, "No items yet", "Save products and services to add them to invoices in one tap.", "Add item", { editingId = NEW }, brush = com.billziri.ui.theme.GradientAmber)
        } else if (shown.isEmpty()) {
            Text("No matches", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.billZiri.textSecondary)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(Spacing.CardGap - 4.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp)) {
                item {
                    Column(Modifier.fillMaxWidth().panel(androidx.compose.foundation.shape.RoundedCornerShape(com.billziri.ui.theme.Radius.Card))) {
                        shown.forEachIndexed { idx, i ->
                            if (idx > 0) androidx.compose.material3.HorizontalDivider(Modifier.padding(start = 68.dp), color = MaterialTheme.billZiri.divider)
                            Box(Modifier.fillMaxWidth().bounceClick { editingId = i.id }.padding(horizontal = 16.dp, vertical = 14.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        IconTile(Icons.Default.ShoppingCart, WarningFg, WarningTile)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(i.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            val sub = listOf(i.hsnSac.takeIf { it.isNotBlank() }?.let { "HSN/SAC $it" }, "GST ${plain(i.gstRateBp.toLong())}%")
                                .filterNotNull().joinToString(" · ")
                            Text(sub, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.billZiri.textSecondary)
                        }
                        Text(formatPaise(i.unitPricePaise), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ItemForm(
    initial: ItemEntity?,
    onSave: (ItemEntity) -> Unit,
    onDelete: (() -> Unit)?,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var name by rememberSaveable { mutableStateOf(initial?.name ?: "") }
    var hsn by rememberSaveable { mutableStateOf(initial?.hsnSac ?: "") }
    var price by rememberSaveable { mutableStateOf(initial?.let { plain(it.unitPricePaise) } ?: "") }
    var gst by rememberSaveable { mutableStateOf(initial?.let { plain(it.gstRateBp.toLong()) } ?: "18") }
    var confirmDelete by remember { mutableStateOf(false) }

    val paise = parseRupeesToPaise(price)
    val bp = parsePercentToBp(gst)
    // HSN is 4/6/8 digits and SAC is 6 digits, so anything shorter than 4 is a typo.
    val hsnError = if (hsn.isEmpty() || hsn.length in listOf(4, 6, 8)) null else "Use 4, 6 or 8 digits"
    val valid = name.isNotBlank() && paise != null && bp != null && hsnError == null

    Column(
        modifier.fillMaxSize().appBackground()
            .verticalScroll(rememberScrollState())
            .screenPadding(bottom = 24.dp),
    ) {
        ScreenHeader(if (initial == null) "New Item" else "Edit Item", onCancel, brush = com.billziri.ui.theme.GradientAmber)
        Spacer(Modifier.height(20.dp))
        SoftCard(Modifier.fillMaxWidth()) {
            FormColumn {
                FormField(name, { name = it }, "Name *", capitalization = KeyboardCapitalization.Sentences)
                FormField(hsn, { hsn = it.filter(Char::isDigit).take(8) }, "HSN / SAC (optional)", error = hsnError, keyboard = KeyboardType.Number)
                FormField(price, { price = it }, "Price *", isError = price.isNotEmpty() && paise == null, keyboard = KeyboardType.Decimal, prefix = "₹")
                FormField(gst, { gst = it }, "GST rate *", isError = bp == null, keyboard = KeyboardType.Decimal, suffix = "%")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GST_SLABS.forEach { s ->
                        com.billziri.ui.components.AppFilterChip(gst == s, { gst = s }, "$s%")
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        Row(Modifier.fillMaxWidth()) {
            SubtleButton("Cancel", onCancel, Modifier.weight(1f))
            Spacer(Modifier.width(Spacing.CardGap))
            GradientButton("Save", { onSave(ItemEntity(initial?.id ?: 0, name.trim(), hsn, paise!!, bp!!)) }, Modifier.weight(1f), enabled = valid)
        }
        if (onDelete != null) TextButton({ confirmDelete = true }, Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp)) {
            Text("Delete item", color = MaterialTheme.colorScheme.error)
        }
    }

    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Delete ${initial?.name}?") },
        text = { Text("Invoices already issued are not affected.") },
        confirmButton = { TextButton({ confirmDelete = false; onDelete?.invoke() }) { Text("Delete", color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton({ confirmDelete = false }) { Text("Cancel") } },
    )
}
