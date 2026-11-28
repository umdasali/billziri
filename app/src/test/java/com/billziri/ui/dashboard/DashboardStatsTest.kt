package com.billziri.ui.dashboard

import com.billziri.data.InvoiceEntity
import com.billziri.data.InvoiceStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DashboardStatsTest {
    private val today = LocalDate.of(2026, 11, 25) // a Wednesday

    private fun inv(date: String, totalRupees: Long, due: String = "2026-12-31", status: InvoiceStatus = InvoiceStatus.DRAFT, paidRupees: Long? = null) =
        InvoiceEntity(
            number = "INV-$date-$totalRupees", customerId = null, customerName = "C", customerGstin = "",
            customerStateCode = "27", sellerStateCode = "27", invoiceDate = LocalDate.parse(date), dueDate = LocalDate.parse(due),
            pricesIncludeGst = false, taxablePaise = totalRupees * 100, cgstPaise = 0, sgstPaise = 0, igstPaise = 0,
            roundOffPaise = 0, grandTotalPaise = totalRupees * 100, status = status, createdAtEpochMs = 0,
            paidPaise = (paidRupees ?: if (status == InvoiceStatus.PAID) totalRupees else 0) * 100,
        )

    @Test fun emptyData() {
        val s = computeDashboardStats(emptyList(), today, IncomePeriod.Monthly)
        assertEquals(6, s.buckets.size)
        assertTrue(s.buckets.all { it.totalPaise == 0L })
        assertEquals(0, s.totalCount)
        assertEquals(0L, s.avgPaise)
        assertEquals(0, s.lateCount)
    }

    @Test fun monthlyBucketsAreOldestFirstAndGroupByMonth() {
        val s = computeDashboardStats(
            listOf(inv("2026-11-02", 1000), inv("2026-11-20", 500), inv("2026-10-31", 200), inv("2026-06-30", 70), inv("2026-05-31", 9999)),
            today, IncomePeriod.Monthly,
        )
        // Window is Jun..Nov 2026; May falls outside.
        assertEquals(listOf(70L, 0L, 0L, 0L, 200L, 1500L).map { it * 100 }, s.buckets.map { it.totalPaise })
        assertEquals(1500_00L, s.thisMonthPaise)
        assertEquals(2, s.thisMonthCount)
        assertEquals(200_00L, s.lastMonthPaise)
    }

    @Test fun weeklyBucketsStartOnMonday() {
        // Today is Wed 25 Nov, so the current week is Mon 23..Sun 29 Nov and the previous is Mon 16..Sun 22.
        val s = computeDashboardStats(
            listOf(inv("2026-11-23", 100), inv("2026-11-25", 50), inv("2026-11-22", 30), inv("2026-11-16", 10)),
            today, IncomePeriod.Weekly,
        )
        assertEquals(listOf(0L, 40_00L, 150_00L), s.buckets.takeLast(3).map { it.totalPaise })
        assertEquals(6, s.buckets.size)
    }

    @Test fun openLatePaid() {
        val s = computeDashboardStats(
            listOf(
                inv("2026-11-01", 100, due = "2026-11-10"), // open + late
                inv("2026-11-02", 200, due = "2026-11-25"), // open, due today -> not late
                inv("2026-11-03", 400, due = "2026-11-05", status = InvoiceStatus.PAID), // paid, past due -> not late
            ),
            today, IncomePeriod.Monthly,
        )
        assertEquals(2, s.openCount)
        assertEquals(300_00L, s.openPaise)
        assertEquals(1, s.lateCount)
        assertEquals(1, s.paidCount)
        assertEquals(400_00L, s.paidPaise)
        assertEquals(233_33L, s.avgPaise) // 700 / 3 rupees, floored in paise
    }

    @Test fun lateOnlyWhenOpenAndPastDue() {
        assertTrue(inv("2026-11-01", 1, due = "2026-11-24").isLate(today))
        assertFalse(inv("2026-11-01", 1, due = "2026-11-25").isLate(today))
        assertFalse(inv("2026-11-01", 1, due = "2026-11-01", status = InvoiceStatus.PAID).isLate(today))
    }

    @Test fun percentChange() {
        assertEquals(50, percentChange(150, 100))
        assertEquals(-25, percentChange(75, 100))
        assertNull(percentChange(100, 0))
    }

    @Test fun partialPaymentsReduceOpenAndCountAsCollected() {
        val s = computeDashboardStats(
            listOf(
                inv("2026-11-01", 1000, due = "2026-11-10", paidRupees = 300), // open, 700 still due, late
                inv("2026-11-02", 500, status = InvoiceStatus.PAID),           // fully paid
            ),
            today, IncomePeriod.Monthly,
        )
        assertEquals(1, s.openCount)
        assertEquals(700_00L, s.openPaise)
        assertEquals(1, s.paidCount)
        assertEquals(800_00L, s.paidPaise) // 300 received + 500 received
        val p = inv("2026-11-01", 1000, paidRupees = 300)
        assertTrue(p.isPartiallyPaid())
        assertEquals(700_00L, p.balancePaise())
    }
}
