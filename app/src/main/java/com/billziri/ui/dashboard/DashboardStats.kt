package com.billziri.ui.dashboard

import com.billziri.data.InvoiceEntity
import com.billziri.data.InvoiceStatus
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale

enum class IncomePeriod(val label: String, val rangeLabel: String) {
    Weekly("Weekly", "Last 6 weeks"),
    Monthly("Monthly", "Last 6 months"),
}

data class Bucket(val label: String, val totalPaise: Long)

data class DashboardStats(
    val buckets: List<Bucket>,
    val periodTotalPaise: Long,
    val totalCount: Int,
    val openCount: Int,
    val openPaise: Long,
    val lateCount: Int,
    val thisMonthPaise: Long,
    val thisMonthCount: Int,
    val lastMonthPaise: Long,
    val avgPaise: Long,
    val paidCount: Int,
    val paidPaise: Long,
)

/** An invoice is open until its payments cover the total. */
fun InvoiceEntity.isOpen(): Boolean = status != InvoiceStatus.PAID

/** Still to be received. */
fun InvoiceEntity.balancePaise(): Long = (grandTotalPaise - paidPaise).coerceAtLeast(0)

/** Open with part of the total already received. */
fun InvoiceEntity.isPartiallyPaid(): Boolean = isOpen() && paidPaise > 0

/** Open and past its due date. */
fun InvoiceEntity.isLate(today: LocalDate): Boolean = isOpen() && dueDate.isBefore(today)

/** Pure function of the invoice list and today's date, so it is easy to test. */
fun computeDashboardStats(
    invoices: List<InvoiceEntity>,
    today: LocalDate,
    period: IncomePeriod,
    bucketCount: Int = 6,
): DashboardStats {
    val buckets = when (period) {
        IncomePeriod.Monthly -> {
            val current = YearMonth.from(today)
            (bucketCount - 1 downTo 0).map { back ->
                val m = current.minusMonths(back.toLong())
                Bucket(
                    m.month.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                    invoices.filter { YearMonth.from(it.invoiceDate) == m }.sumOf { it.grandTotalPaise },
                )
            }
        }
        IncomePeriod.Weekly -> {
            val thisMonday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val fmt = DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())
            (bucketCount - 1 downTo 0).map { back ->
                val start = thisMonday.minusWeeks(back.toLong())
                val end = start.plusDays(6)
                Bucket(
                    start.format(fmt),
                    invoices.filter { !it.invoiceDate.isBefore(start) && !it.invoiceDate.isAfter(end) }.sumOf { it.grandTotalPaise },
                )
            }
        }
    }

    val thisMonth = YearMonth.from(today)
    val lastMonth = thisMonth.minusMonths(1)
    val open = invoices.filter { it.isOpen() }
    val paid = invoices.filter { !it.isOpen() }
    val thisMonthInvoices = invoices.filter { YearMonth.from(it.invoiceDate) == thisMonth }

    return DashboardStats(
        buckets = buckets,
        periodTotalPaise = buckets.sumOf { it.totalPaise },
        totalCount = invoices.size,
        openCount = open.size,
        openPaise = open.sumOf { it.balancePaise() },
        lateCount = open.count { it.isLate(today) },
        thisMonthPaise = thisMonthInvoices.sumOf { it.grandTotalPaise },
        thisMonthCount = thisMonthInvoices.size,
        lastMonthPaise = invoices.filter { YearMonth.from(it.invoiceDate) == lastMonth }.sumOf { it.grandTotalPaise },
        avgPaise = if (invoices.isEmpty()) 0 else invoices.sumOf { it.grandTotalPaise } / invoices.size,
        paidCount = paid.size,
        paidPaise = invoices.sumOf { it.paidPaise },
    )
}

/** Percent change from [previous] to [current]; null when there is nothing to compare against. */
fun percentChange(current: Long, previous: Long): Int? =
    if (previous <= 0) null else Math.round((current - previous) * 100.0 / previous).toInt()
