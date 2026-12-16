package com.billziri.ui.expenses

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.billziri.data.ExpenseCategory
import com.billziri.data.ExpenseEntity
import com.billziri.ui.components.AppFilterChip
import com.billziri.ui.components.Avatar
import com.billziri.ui.components.EmptyState
import com.billziri.ui.components.FormColumn
import com.billziri.ui.components.FormField
import com.billziri.ui.components.GradientButton
import com.billziri.ui.components.HeaderTile
import com.billziri.ui.components.PickerField
import com.billziri.ui.components.ScreenHeader
import com.billziri.ui.components.SubtleButton
import com.billziri.ui.components.SoftCard
import com.billziri.ui.components.appBackground
import com.billziri.ui.components.bounceClick
import com.billziri.ui.components.panel
import com.billziri.ui.components.screenPadding
import com.billziri.ui.invoice.DatePickDialog
import com.billziri.ui.theme.GradientTeal
import com.billziri.ui.theme.Radius
import com.billziri.ui.theme.Spacing
import com.billziri.ui.theme.billZiri
import com.billziri.util.formatPaise
import com.billziri.util.parseRupeesToPaise
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle

private const val NONE = -1L
private const val NEW = 0L
private val DateFmt = DateTimeFormatter.ofPattern("d MMM yyyy")

private fun plain(paise: Long) = BigDecimal(paise).movePointLeft(2).stripTrailingZeros().toPlainString()

@Composable
fun ExpensesScreen(onBack: () -> Unit, modifier: Modifier = Modifier, vm: ExpensesViewModel = viewModel()) {
    var editingId by rememberSaveable { mutableLongStateOf(NONE) }
    val expenses by vm.expenses.collectAsState()
    BackHandler(enabled = editingId != NONE) { editingId = NONE }

    if (editingId != NONE) {
        val existing = expenses.firstOrNull { it.id == editingId }
        ExpenseForm(
            initial = existing,
            onSave = { vm.save(it) { editingId = NONE } },
            onDelete = existing?.let { e -> { vm.delete(e.id) { editingId = NONE } } },
            onCancel = { editingId = NONE },
            modifier = modifier,
        )
        return
    }

    val thisMonth = YearMonth.now()
    val monthTotal = expenses.filter { YearMonth.from(it.spentOn) == thisMonth }.sumOf { it.amountPaise }
    val byMonth = remember(expenses) { expenses.groupBy { YearMonth.from(it.spentOn) }.toList().sortedByDescending { it.first } }

    Column(modifier.fillMaxSize().appBackground().screenPadding(bottom = 0.dp)) {
        ScreenHeader(
            "Expenses", onBack, subtitle = "${formatPaise(monthTotal)} this month", brush = GradientTeal,
            trailing = { HeaderTile(Icons.Default.Add, "Add expense", { editingId = NEW }) },
        )
        Spacer(Modifier.height(16.dp))
        if (expenses.isEmpty()) {
            EmptyState(
                Icons.AutoMirrored.Filled.Send, "No expenses yet", "Record what you spend to see your real profit in Reports.",
                "Add expense", { editingId = NEW }, brush = GradientTeal,
            )
            return@Column
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(Spacing.CardGap), contentPadding = PaddingValues(bottom = 24.dp)) {
            byMonth.forEach { (month, list) ->
                item(key = month.toString()) {
                    Column {
                        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                            Text(
                                "${month.month.getDisplayName(TextStyle.FULL, androidx.compose.ui.text.intl.Locale.current.platformLocale)} ${month.year}",
                                Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.billZiri.textSecondary,
                            )
                            Text(formatPaise(list.sumOf { it.amountPaise }), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.billZiri.textSecondary)
                        }
                        Column(Modifier.fillMaxWidth().panel(RoundedCornerShape(Radius.Card))) {
                            list.forEachIndexed { i, e ->
                                if (i > 0) HorizontalDivider(Modifier.padding(start = 68.dp), color = MaterialTheme.billZiri.divider)
                                Row(
                                    Modifier.fillMaxWidth().bounceClick { editingId = e.id }.padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Avatar(e.category.label, 40.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(e.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                                        Text(
                                            listOf(e.category.label, e.spentOn.format(DateFmt)).joinToString(" · "),
                                            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.billZiri.textSecondary, maxLines = 1,
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        formatPaise(e.amountPaise),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface,
                                    )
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
private fun ExpenseForm(
    initial: ExpenseEntity?,
    onSave: (ExpenseEntity) -> Unit,
    onDelete: (() -> Unit)?,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var title by rememberSaveable { mutableStateOf(initial?.title ?: "") }
    var amount by rememberSaveable { mutableStateOf(initial?.let { plain(it.amountPaise) } ?: "") }
    var dateText by rememberSaveable { mutableStateOf((initial?.spentOn ?: LocalDate.now()).toString()) }
    var categoryName by rememberSaveable { mutableStateOf((initial?.category ?: ExpenseCategory.OTHER).name) }
    var vendor by rememberSaveable { mutableStateOf(initial?.vendor ?: "") }
    var note by rememberSaveable { mutableStateOf(initial?.note ?: "") }
    var pickingDate by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    val paise = parseRupeesToPaise(amount)?.takeIf { it > 0 }
    val date = LocalDate.parse(dateText)
    val valid = title.isNotBlank() && paise != null

    Column(modifier.fillMaxSize().appBackground().verticalScroll(rememberScrollState()).screenPadding(bottom = 24.dp)) {
        ScreenHeader(if (initial == null) "New Expense" else "Edit Expense", onCancel, brush = GradientTeal)
        Spacer(Modifier.height(20.dp))
        SoftCard(Modifier.fillMaxWidth()) {
            FormColumn {
                FormField(title, { title = it }, "What was it for? *", capitalization = KeyboardCapitalization.Sentences)
                FormField(
                    amount, { amount = it }, "Amount *", isError = amount.isNotEmpty() && paise == null,
                    keyboard = KeyboardType.Decimal, prefix = "₹",
                )
                PickerField("Date", date.format(DateFmt), { pickingDate = true }, icon = Icons.Default.DateRange)
                Text("Category", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.billZiri.textSecondary)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExpenseCategory.entries.forEach { c -> AppFilterChip(categoryName == c.name, { categoryName = c.name }, c.label) }
                }
                FormField(vendor, { vendor = it }, "Paid to (optional)", capitalization = KeyboardCapitalization.Words)
                FormField(note, { note = it }, "Note (optional)", singleLine = false, capitalization = KeyboardCapitalization.Sentences)
            }
        }
        Spacer(Modifier.height(24.dp))
        Row(Modifier.fillMaxWidth()) {
            SubtleButton("Cancel", onCancel, Modifier.weight(1f))
            Spacer(Modifier.width(Spacing.CardGap))
            GradientButton(
                "Save",
                {
                    onSave(
                        ExpenseEntity(
                            id = initial?.id ?: 0, title = title.trim(), amountPaise = paise!!, spentOn = date,
                            category = ExpenseCategory.valueOf(categoryName), vendor = vendor.trim(), note = note.trim(),
                            createdAtEpochMs = initial?.createdAtEpochMs ?: System.currentTimeMillis(),
                        ),
                    )
                },
                Modifier.weight(1f), enabled = valid, brush = GradientTeal,
            )
        }
        if (onDelete != null) TextButton({ confirmDelete = true }, Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp)) {
            Text("Delete expense", color = MaterialTheme.colorScheme.error)
        }
    }

    if (pickingDate) DatePickDialog(date, { pickingDate = false }, { dateText = it.toString(); pickingDate = false })
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Delete this expense?") },
        text = { Text("It will no longer count towards your profit figures.") },
        confirmButton = { TextButton({ confirmDelete = false; onDelete?.invoke() }) { Text("Delete", color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton({ confirmDelete = false }) { Text("Cancel") } },
    )
}
