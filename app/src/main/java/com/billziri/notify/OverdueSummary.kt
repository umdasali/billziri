package com.billziri.notify

import com.billziri.data.InvoiceEntity
import com.billziri.ui.dashboard.balancePaise
import com.billziri.util.formatPaise
import java.time.ZonedDateTime

data class OverdueSummary(val title: String, val text: String)

/** Wording for the daily notification; null when nothing is overdue, so no notification is shown. */
fun overdueSummary(overdue: List<InvoiceEntity>): OverdueSummary? {
    if (overdue.isEmpty()) return null
    val title = "${overdue.size} invoice${if (overdue.size == 1) "" else "s"} overdue"
    val names = overdue.sortedBy { it.dueDate }.map { it.customerName.trim() }.distinct()
    val shown = names.take(2).joinToString(", ")
    val rest = names.size - 2
    val who = if (rest > 0) "$shown and $rest more" else shown
    return OverdueSummary(title, "${formatPaise(overdue.sumOf { it.balancePaise() })} to collect · $who")
}

/** The next time the daily alarm should fire: [hour]:00 today if still ahead, otherwise tomorrow. */
fun nextTrigger(now: ZonedDateTime, hour: Int = 9): ZonedDateTime {
    val today = now.withHour(hour).withMinute(0).withSecond(0).withNano(0)
    return if (today.isAfter(now)) today else today.plusDays(1)
}
