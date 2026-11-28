package com.billziri.ui.invoice

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.billziri.data.PaymentMethod
import com.billziri.ui.components.AppFilterChip
import com.billziri.ui.components.FormColumn
import com.billziri.ui.components.FormField
import com.billziri.ui.components.PickerField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import com.billziri.ui.theme.Radius
import com.billziri.ui.theme.billZiri
import com.billziri.util.formatPaise
import com.billziri.util.parseRupeesToPaise
import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val PayDateFmt = DateTimeFormatter.ofPattern("d MMM yyyy")

/** Records money received. The amount starts at the full balance, so a one-tap save marks the invoice paid. */
@Composable
fun PaymentDialog(
    balancePaise: Long,
    onDismiss: () -> Unit,
    onSave: (amountPaise: Long, paidOn: LocalDate, method: PaymentMethod, note: String) -> Unit,
) {
    var amount by rememberSaveable { mutableStateOf(BigDecimal(balancePaise).movePointLeft(2).stripTrailingZeros().toPlainString()) }
    var dateText by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    var methodName by rememberSaveable { mutableStateOf(PaymentMethod.CASH.name) }
    var note by rememberSaveable { mutableStateOf("") }
    var pickingDate by rememberSaveable { mutableStateOf(false) }

    val date = LocalDate.parse(dateText)
    val paise = parseRupeesToPaise(amount)
    val error = when {
        amount.isBlank() -> null
        paise == null || paise <= 0 -> "Enter an amount"
        paise > balancePaise -> "More than the ${formatPaise(balancePaise)} still due"
        else -> null
    }
    val valid = paise != null && paise in 1..balancePaise

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record payment") },
        text = {
            FormColumn {
                Text("${formatPaise(balancePaise)} due", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.billZiri.textSecondary)
                FormField(amount, { amount = it }, "Amount received *", error = error, keyboard = KeyboardType.Decimal, prefix = "₹")
                PickerField("Date", date.format(PayDateFmt), { pickingDate = true }, icon = Icons.Default.DateRange)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PaymentMethod.entries.forEach { m ->
                        AppFilterChip(methodName == m.name, { methodName = m.name }, m.label)
                    }
                }
                FormField(note, { note = it }, "Note (optional)", imeAction = androidx.compose.ui.text.input.ImeAction.Done)
            }
        },
        confirmButton = {
            TextButton({ onSave(paise!!, date, PaymentMethod.valueOf(methodName), note) }, enabled = valid) { Text("Save") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } },
    )
    if (pickingDate) DatePickDialog(date, { pickingDate = false }, { dateText = it.toString(); pickingDate = false })
}
