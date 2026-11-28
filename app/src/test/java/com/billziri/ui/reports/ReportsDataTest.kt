package com.billziri.ui.reports

import com.billziri.data.InvoiceEntity
import com.billziri.data.InvoiceStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class ReportsDataTest {
    private fun inv(
        date: String, customer: String, total: Long, cgst: Long = 0, sgst: Long = 0, igst: Long = 0,
        paid: Long = 0, number: String = "INV-$date-$customer",
    ) = InvoiceEntity(
        number = number, customerId = null, customerName = customer, customerGstin = "", customerStateCode = "27",
        sellerStateCode = "27", invoiceDate = LocalDate.parse(date), dueDate = LocalDate.parse(date).plusDays(30),
        pricesIncludeGst = false, taxablePaise = total - cgst - sgst - igst, cgstPaise = cgst, sgstPaise = sgst, igstPaise = igst,
        roundOffPaise = 0, grandTotalPaise = total, createdAtEpochMs = 0, paidPaise = paid,
        status = if (paid >= total) InvoiceStatus.PAID else InvoiceStatus.SENT,
    )

    @Test fun financialYearBoundaries() {
        assertEquals(2025, financialYearStart(LocalDate.of(2026, 3, 31)))
        assertEquals(2026, financialYearStart(LocalDate.of(2026, 4, 1)))
        assertEquals("FY 2026-27", financialYearLabel(2026))
        assertEquals("FY 2099-00", financialYearLabel(2099))
    }

    @Test fun yearsListIncludesCurrentAndInvoiceYearsNewestFirst() {
        val list = availableYears(listOf(inv("2024-05-01", "A", 1), inv("2025-08-01", "A", 1)), LocalDate.of(2026, 11, 26))
        assertEquals(listOf(2026, 2025, 2024), list)
    }

    @Test fun invoicesAreFilteredIntoTheirFinancialYear() {
        val all = listOf(inv("2026-03-31", "A", 100), inv("2026-04-01", "A", 200), inv("2027-03-31", "A", 300), inv("2027-04-01", "A", 400))
        assertEquals(listOf(200L, 300L), invoicesInYear(all, 2026).map { it.grandTotalPaise })
    }

    @Test fun monthlyRowsRunAprilToMarchAndSumGst() {
        val year = listOf(
            inv("2026-04-10", "A", 1180_00, cgst = 90_00, sgst = 90_00),
            inv("2026-04-20", "B", 2360_00, igst = 360_00),
            inv("2027-03-05", "A", 500_00, cgst = 25_00, sgst = 25_00),
        )
        val rows = monthlyRows(year, 2026)
        assertEquals(12, rows.size)
        assertEquals(YearMonth.of(2026, 4), rows.first().month)
        assertEquals(YearMonth.of(2027, 3), rows.last().month)
        val april = rows.first()
        assertEquals(2, april.count)
        assertEquals(3540_00L, april.totalPaise)
        assertEquals(90_00L, april.cgstPaise)
        assertEquals(360_00L, april.igstPaise)
        assertEquals(540_00L, april.taxPaise)
        assertEquals(0, rows[1].count)
    }

    @Test fun customersRankedByInvoicedTotalWithOutstanding() {
        val year = listOf(
            inv("2026-05-01", "Acme", 1000_00, paid = 400_00),
            inv("2026-06-01", "acme ", 500_00, paid = 500_00),
            inv("2026-06-02", "Zed", 2000_00),
        )
        val rows = customerRows(year)
        assertEquals(listOf("Zed", "Acme"), rows.map { it.name })
        assertEquals(2, rows[1].count)
        assertEquals(1500_00L, rows[1].totalPaise)
        assertEquals(600_00L, rows[1].outstandingPaise)
        assertEquals(2000_00L, rows[0].outstandingPaise)
    }

    @Test fun summaryTotals() {
        val s = summarize(listOf(inv("2026-05-01", "A", 1000_00, cgst = 50_00, sgst = 50_00, paid = 300_00), inv("2026-05-02", "B", 500_00)))
        assertEquals(2, s.count)
        assertEquals(1500_00L, s.totalPaise)
        assertEquals(100_00L, s.taxPaise)
        assertEquals(300_00L, s.receivedPaise)
        assertEquals(1200_00L, s.outstandingPaise)
    }

    @Test fun csvHasHeaderEscapesAndPlainRupees() {
        val out = invoiceRegisterCsv(listOf(inv("2026-05-01", "Smith, \"Bros\"", 1180_50, cgst = 90_00, sgst = 90_00, number = "INV-2627-0001")))
        val lines = out.trim().split("\r\n")
        assertEquals(2, lines.size)
        assertTrue(lines[0].startsWith("Invoice no,Date,Customer,GSTIN"))
        assertTrue(lines[1].startsWith("INV-2627-0001,2026-05-01,\"Smith, \"\"Bros\"\"\","))
        assertTrue(lines[1].contains(",1180.50,"))
        assertTrue(lines[1].endsWith(",SENT"))
    }
}
