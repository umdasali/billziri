package com.billziri.ui.invoice

import com.billziri.data.InvoiceEntity
import com.billziri.ui.dashboard.isLate
import com.billziri.ui.dashboard.isOpen
import java.time.LocalDate

/** Open includes Late (an invoice is open until paid; late is open and past due). */
enum class InvoiceFilter(val label: String) {
    All("All"), Open("Open"), Late("Late"), Paid("Paid");

    fun accepts(inv: InvoiceEntity, today: LocalDate): Boolean = when (this) {
        All -> true
        Open -> inv.isOpen()
        Late -> inv.isLate(today)
        Paid -> !inv.isOpen()
    }
}

/**
 * Filters by status, then by [query]: matches the invoice number, customer name or GSTIN
 * (case-insensitive), or an amount in rupees such as "38350" or "1,00,300".
 * Order is preserved.
 */
fun filterInvoices(invoices: List<InvoiceEntity>, query: String, filter: InvoiceFilter, today: LocalDate): List<InvoiceEntity> {
    val q = query.trim()
    val amountQuery = q.replace(",", "").takeIf { it.isNotEmpty() && it.all { c -> c.isDigit() || c == '.' } }
    return invoices.filter { inv ->
        filter.accepts(inv, today) && (
            q.isEmpty() ||
                inv.number.contains(q, ignoreCase = true) ||
                inv.customerName.contains(q, ignoreCase = true) ||
                inv.customerGstin.contains(q, ignoreCase = true) ||
                (amountQuery != null && rupeesText(inv.grandTotalPaise).contains(amountQuery))
            )
    }
}

/** How many invoices each filter chip would show, ignoring the search text. */
fun filterCounts(invoices: List<InvoiceEntity>, today: LocalDate): Map<InvoiceFilter, Int> =
    InvoiceFilter.entries.associateWith { f -> invoices.count { f.accepts(it, today) } }

/** 3830000 -> "38300", 3830050 -> "38300.5": plain rupees with no grouping, trailing zeros trimmed. */
private fun rupeesText(paise: Long): String =
    java.math.BigDecimal(paise).movePointLeft(2).stripTrailingZeros().toPlainString()
