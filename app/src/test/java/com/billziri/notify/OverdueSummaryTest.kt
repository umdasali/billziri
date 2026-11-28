package com.billziri.notify

import com.billziri.data.InvoiceEntity
import com.billziri.data.InvoiceStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class OverdueSummaryTest {
    private fun inv(customer: String, due: String, total: Long, paid: Long = 0) = InvoiceEntity(
        number = "INV-$customer-$due", customerId = null, customerName = customer, customerGstin = "", customerStateCode = "27",
        sellerStateCode = "27", invoiceDate = LocalDate.parse(due).minusDays(30), dueDate = LocalDate.parse(due),
        pricesIncludeGst = false, taxablePaise = total, cgstPaise = 0, sgstPaise = 0, igstPaise = 0, roundOffPaise = 0,
        grandTotalPaise = total, status = InvoiceStatus.SENT, createdAtEpochMs = 0, paidPaise = paid,
    )

    @Test fun nothingOverdueMeansNoNotification() = assertNull(overdueSummary(emptyList()))

    @Test fun singleInvoice() {
        val s = overdueSummary(listOf(inv("Acme", "2026-11-01", 236000)))!!
        assertEquals("1 invoice overdue", s.title)
        assertEquals("₹2,360 to collect · Acme", s.text)
    }

    @Test fun countsBalancesAndNamesOldestFirstWithMore() {
        val s = overdueSummary(
            listOf(
                inv("Zed", "2026-11-10", 100000),
                inv("Acme", "2026-10-01", 236000, paid = 100000),
                inv("Bluefin", "2026-11-01", 50000),
                inv("Acme", "2026-11-05", 10000),
            ),
        )!!
        assertEquals("4 invoices overdue", s.title)
        // 1000 + 1360 + 500 + 100 rupees of balance; oldest due dates first, Acme counted once.
        assertEquals("₹2,960 to collect · Acme, Bluefin and 1 more", s.text)
    }

    @Test fun triggerIsTodayNineIfAheadElseTomorrow() {
        val zone = ZoneId.of("Asia/Kolkata")
        val morning = ZonedDateTime.of(2026, 11, 26, 7, 30, 0, 0, zone)
        assertEquals(ZonedDateTime.of(2026, 11, 26, 9, 0, 0, 0, zone), nextTrigger(morning))
        val after = ZonedDateTime.of(2026, 11, 26, 9, 0, 0, 0, zone)
        assertEquals(ZonedDateTime.of(2026, 11, 27, 9, 0, 0, 0, zone), nextTrigger(after))
        val evening = ZonedDateTime.of(2026, 12, 31, 22, 0, 0, 0, zone)
        assertEquals(ZonedDateTime.of(2027, 1, 1, 9, 0, 0, 0, zone), nextTrigger(evening))
    }
}
