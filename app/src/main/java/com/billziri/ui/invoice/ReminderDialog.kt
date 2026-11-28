package com.billziri.ui.invoice

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.billziri.data.AppDatabase
import com.billziri.data.InvoiceEntity
import com.billziri.pdf.InvoicePdfActions
import com.billziri.ui.components.FormColumn
import com.billziri.ui.components.FormField
import com.billziri.ui.components.GradientButton
import com.billziri.ui.components.SubtleButton
import com.billziri.ui.components.fieldColors
import com.billziri.ui.dashboard.balancePaise
import com.billziri.ui.theme.billZiri
import com.billziri.util.internationalPhone
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val LastFmt = DateTimeFormatter.ofPattern("d MMM yyyy")

/** Edit-then-send payment reminder: WhatsApp, SMS, or any app (with the invoice PDF attached). */
@Composable
fun ReminderDialog(invoice: InvoiceEntity, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val db = remember { AppDatabase.get(context) }
    var message by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf<String?>(null) }
    var ready by remember { mutableStateOf(false) }

    LaunchedEffect(invoice.id) {
        val customer = invoice.customerId?.let { db.customers().get(it) }
        val profile = db.businessProfile().get()
        phone = customer?.phone?.let { internationalPhone(it) }
        message = ReminderMessage.build(
            customerName = invoice.customerName, invoiceNumber = invoice.number, dueDate = invoice.dueDate,
            balancePaise = invoice.balancePaise(), paidPaise = invoice.paidPaise, today = LocalDate.now(),
            businessName = profile?.name.orEmpty(), upiId = profile?.upiId.orEmpty(),
        )
        ready = true
    }

    fun sent(action: () -> Unit) {
        try {
            action()
            scope.launch { db.invoices().markReminded(invoice.id, System.currentTimeMillis()) }
            onDismiss()
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, "No app found to send this", Toast.LENGTH_SHORT).show()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Send reminder") },
        text = {
            FormColumn(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    if (phone != null) "To ${invoice.customerName} · +$phone" else "No phone number saved for ${invoice.customerName}. You'll pick the contact in the app.",
                    style = MaterialTheme.typography.labelLarge, color = MaterialTheme.billZiri.textSecondary,
                )
                FormField(message, { message = it }, "Message", singleLine = false, minLines = 8, enabled = ready, capitalization = androidx.compose.ui.text.input.KeyboardCapitalization.Sentences)
                if (invoice.remindedAtEpochMs > 0) {
                    val last = Instant.ofEpochMilli(invoice.remindedAtEpochMs).atZone(ZoneId.systemDefault()).toLocalDate()
                    Text("Last reminder sent ${last.format(LastFmt)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.billZiri.textMuted)
                }
                GradientButton("Send on WhatsApp", { sent { openWhatsApp(context, phone, message) } }, Modifier.fillMaxWidth(), enabled = ready && message.isNotBlank())
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SubtleButton("SMS", { if (ready) sent { openSms(context, phone, message) } }, Modifier.weight(1f))
                    SubtleButton("More…", {
                        if (ready) scope.launch {
                            val file = InvoicePdfActions.render(context, invoice.id)
                            if (file != null) sent { InvoicePdfActions.shareFile(context, file, "application/pdf", "Payment reminder ${invoice.number}", "Send reminder", message) }
                        }
                    }, Modifier.weight(1f))
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } },
    )
}

private fun openWhatsApp(context: Context, phone: String?, text: String) {
    val uri = Uri.parse("https://wa.me/${phone.orEmpty()}").buildUpon().appendQueryParameter("text", text).build()
    context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

private fun openSms(context: Context, phone: String?, text: String) {
    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${phone.orEmpty()}"))
        .putExtra("sms_body", text).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
}
