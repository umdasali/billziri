package com.billziri.ui.invoice

import com.billziri.util.formatPaise
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/** Builds the polite, ready-to-send reminder text; the sender can still edit it before sending. */
object ReminderMessage {
    private val DateFmt = DateTimeFormatter.ofPattern("d MMM yyyy")

    fun build(
        customerName: String,
        invoiceNumber: String,
        dueDate: LocalDate,
        balancePaise: Long,
        paidPaise: Long,
        today: LocalDate,
        businessName: String,
        upiId: String,
    ): String {
        val days = ChronoUnit.DAYS.between(dueDate, today)
        val amount = if (paidPaise > 0) "the balance of ${formatPaise(balancePaise)} (${formatPaise(paidPaise)} already received)" else formatPaise(balancePaise)
        val due = dueDate.format(DateFmt)
        val timing = when {
            days < 0 -> "is due on $due, ${-days} day${if (-days == 1L) "" else "s"} from now"
            days == 0L -> "is due today"
            else -> "was due on $due and is now $days day${if (days == 1L) "" else "s"} overdue"
        }
        val ask = if (days < 0) "Kindly arrange the payment by the due date." else "Kindly arrange the payment at your earliest convenience."
        return buildString {
            append("Hi ${customerName.trim()},\n\n")
            append("This is a friendly reminder that invoice $invoiceNumber for $amount $timing.\n")
            append(ask)
            if (upiId.isNotBlank()) append("\nYou can pay by UPI to ${upiId.trim()}.")
            append("\n\nIf you have already paid, please ignore this message.\n\nThank you")
            if (businessName.isNotBlank()) append(",\n${businessName.trim()}") else append(".")
        }
    }
}
