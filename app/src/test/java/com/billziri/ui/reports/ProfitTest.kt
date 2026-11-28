package com.billziri.ui.reports

import com.billziri.data.ExpenseCategory
import com.billziri.data.ExpenseEntity
import com.billziri.data.InvoiceEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class ProfitTest {
    private fun inv(date: String, taxableRupees: Long, gstRupees: Long = 0) = InvoiceEntity(
        number = "INV-$date", customerId = null, customerName = "C", customerGstin = "", customerStateCode = "27", sellerStateCode = "27",
        invoiceDate = LocalDate.parse(date), dueDate = LocalDate.parse(date).plusDays(30), pricesIncludeGst = false,
        taxablePaise = taxableRupees * 100, cgstPaise = gstRupees * 50, sgstPaise = gstRupees * 50, igstPaise = 0, roundOffPaise = 0,
        grandTotalPaise = (taxableRupees + gstRupees) * 100, createdAtEpochMs = 0,
    )

    private fun exp(date: String, rupees: Long, cat: ExpenseCategory = ExpenseCategory.OTHER) = ExpenseEntity(
        title = "x", amountPaise = rupees * 100, spentOn = LocalDate.parse(date), category = cat, createdAtEpochMs = 0,
    )

    @Test fun incomeExcludesGst() {
        val rows = profitRows(listOf(inv("2026-05-10", 1000, gstRupees = 180)), emptyList(), 2026)
        assertEquals(1000_00L, rows[1].incomePaise) // May
    }

    @Test fun monthsRunAprilToMarchAndNetIsIncomeMinusExpenses() {
        val rows = profitRows(
            listOf(inv("2026-04-05", 5000), inv("2027-03-20", 2000)),
            listOf(exp("2026-04-30", 1200), exp("2026-04-02", 300), exp("2027-03-01", 2500)),
            2026,
        )
        assertEquals(12, rows.size)
        assertEquals(YearMonth.of(2026, 4), rows.first().month)
        assertEquals(3500_00L, rows.first().netPaise)   // 5000 - 1500
        assertEquals(-500_00L, rows.last().netPaise)    // 2000 - 2500: a loss month
        assertEquals(0L, rows[5].netPaise)
    }

    @Test fun expensesAreAssignedToTheirFinancialYear() {
        val all = listOf(exp("2026-03-31", 10), exp("2026-04-01", 20), exp("2027-03-31", 30), exp("2027-04-01", 40))
        assertEquals(listOf(20L, 30L), expensesInYear(all, 2026).map { it.amountPaise / 100 })
    }

    @Test fun categoriesRankedBiggestFirst() {
        val rows = expensesByCategory(
            listOf(exp("2026-05-01", 100, ExpenseCategory.RENT), exp("2026-05-02", 40, ExpenseCategory.TRAVEL), exp("2026-06-01", 100, ExpenseCategory.TRAVEL)),
        )
        assertEquals(listOf(ExpenseCategory.TRAVEL, ExpenseCategory.RENT), rows.map { it.category })
        assertEquals(140_00L, rows[0].totalPaise)
        assertEquals(2, rows[0].count)
    }

    @Test fun marginIsAPercentOfIncome() {
        assertEquals(30, marginPercent(1000_00, 300_00))
        assertEquals(-50, marginPercent(1000_00, -500_00))
        assertNull(marginPercent(0, -100_00))
    }
}
