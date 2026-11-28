package com.billziri.ui.reports

import com.billziri.data.ExpenseCategory
import com.billziri.data.ExpenseEntity
import com.billziri.data.InvoiceEntity
import com.billziri.ui.dashboard.balancePaise
import java.time.LocalDate
import java.time.YearMonth

/** One month of a financial year: what was invoiced and the GST on it. */
data class MonthRow(
    val month: YearMonth,
    val count: Int,
    val taxablePaise: Long,
    val cgstPaise: Long,
    val sgstPaise: Long,
    val igstPaise: Long,
    val totalPaise: Long,
) {
    val taxPaise: Long get() = cgstPaise + sgstPaise + igstPaise
}

data class CustomerRow(val name: String, val count: Int, val totalPaise: Long, val outstandingPaise: Long)

data class ReportSummary(
    val count: Int,
    val taxablePaise: Long,
    val cgstPaise: Long,
    val sgstPaise: Long,
    val igstPaise: Long,
    val totalPaise: Long,
    val receivedPaise: Long,
    val outstandingPaise: Long,
) {
    val taxPaise: Long get() = cgstPaise + sgstPaise + igstPaise
}

/** The calendar year a financial year starts in: April 2026 to March 2027 is 2026. */
fun financialYearStart(date: LocalDate): Int = if (date.monthValue >= 4) date.year else date.year - 1

/** "FY 2026-27". */
fun financialYearLabel(start: Int): String = "FY %d-%02d".format(start, (start + 1) % 100)

/** Financial years that have invoices, plus the current one, newest first. */
fun availableYears(invoices: List<InvoiceEntity>, today: LocalDate): List<Int> =
    (invoices.map { financialYearStart(it.invoiceDate) } + financialYearStart(today)).distinct().sortedDescending()

fun invoicesInYear(invoices: List<InvoiceEntity>, start: Int): List<InvoiceEntity> =
    invoices.filter { financialYearStart(it.invoiceDate) == start }

/** All twelve months, April first; months with no invoices have zero rows. */
fun monthlyRows(yearInvoices: List<InvoiceEntity>, start: Int): List<MonthRow> =
    (0 until 12).map { i ->
        val month = YearMonth.of(start, 4).plusMonths(i.toLong())
        val inMonth = yearInvoices.filter { YearMonth.from(it.invoiceDate) == month }
        MonthRow(
            month, inMonth.size,
            inMonth.sumOf { it.taxablePaise }, inMonth.sumOf { it.cgstPaise }, inMonth.sumOf { it.sgstPaise },
            inMonth.sumOf { it.igstPaise }, inMonth.sumOf { it.grandTotalPaise },
        )
    }

/** Customers ranked by amount invoiced. Grouped by name, since an invoice keeps its own copy of the customer. */
fun customerRows(yearInvoices: List<InvoiceEntity>): List<CustomerRow> =
    yearInvoices.groupBy { it.customerName.trim().lowercase() }
        .map { (_, list) ->
            CustomerRow(
                name = list.first().customerName.trim(),
                count = list.size,
                totalPaise = list.sumOf { it.grandTotalPaise },
                outstandingPaise = list.sumOf { it.balancePaise() },
            )
        }
        .sortedWith(compareByDescending<CustomerRow> { it.totalPaise }.thenBy { it.name.lowercase() })

fun summarize(yearInvoices: List<InvoiceEntity>): ReportSummary = ReportSummary(
    count = yearInvoices.size,
    taxablePaise = yearInvoices.sumOf { it.taxablePaise },
    cgstPaise = yearInvoices.sumOf { it.cgstPaise },
    sgstPaise = yearInvoices.sumOf { it.sgstPaise },
    igstPaise = yearInvoices.sumOf { it.igstPaise },
    totalPaise = yearInvoices.sumOf { it.grandTotalPaise },
    receivedPaise = yearInvoices.sumOf { it.paidPaise },
    outstandingPaise = yearInvoices.sumOf { it.balancePaise() },
)

private fun csv(value: String): String =
    if (value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"" + value.replace("\"", "\"\"") + "\"" else value

private fun rupees(paise: Long): String = java.math.BigDecimal(paise).movePointLeft(2).setScale(2).toPlainString()

/** One row per invoice, oldest first, with amounts in plain rupees so a spreadsheet can total them. */
fun invoiceRegisterCsv(yearInvoices: List<InvoiceEntity>): String {
    val header = listOf(
        "Invoice no", "Date", "Customer", "GSTIN", "State code", "Taxable value", "CGST", "SGST", "IGST",
        "Round off", "Invoice total", "Received", "Balance", "Status",
    )
    val rows = yearInvoices.sortedWith(compareBy({ it.invoiceDate }, { it.number })).map { i ->
        listOf(
            i.number, i.invoiceDate.toString(), i.customerName, i.customerGstin, i.customerStateCode,
            rupees(i.taxablePaise), rupees(i.cgstPaise), rupees(i.sgstPaise), rupees(i.igstPaise),
            rupees(i.roundOffPaise), rupees(i.grandTotalPaise), rupees(i.paidPaise), rupees(i.balancePaise()),
            i.status.name,
        )
    }
    return (listOf(header) + rows).joinToString("\r\n") { it.joinToString(",") { c -> csv(c) } } + "\r\n"
}

fun expensesInYear(expenses: List<ExpenseEntity>, start: Int): List<ExpenseEntity> =
    expenses.filter { financialYearStart(it.spentOn) == start }

/** One month of the profit view: what was earned (before GST), what was spent, and the difference. */
data class ProfitRow(val month: YearMonth, val incomePaise: Long, val expensePaise: Long) {
    val netPaise: Long get() = incomePaise - expensePaise
}

/**
 * Income is the invoiced taxable value (GST is collected for the government, so it is not income); expenses
 * are counted as paid. Every month of the year is returned, April first.
 */
fun profitRows(yearInvoices: List<InvoiceEntity>, yearExpenses: List<ExpenseEntity>, start: Int): List<ProfitRow> =
    (0 until 12).map { i ->
        val month = YearMonth.of(start, 4).plusMonths(i.toLong())
        ProfitRow(
            month,
            yearInvoices.filter { YearMonth.from(it.invoiceDate) == month }.sumOf { it.taxablePaise },
            yearExpenses.filter { YearMonth.from(it.spentOn) == month }.sumOf { it.amountPaise },
        )
    }

data class CategoryRow(val category: ExpenseCategory, val totalPaise: Long, val count: Int)

/** Where the money went, biggest first. */
fun expensesByCategory(yearExpenses: List<ExpenseEntity>): List<CategoryRow> =
    yearExpenses.groupBy { it.category }
        .map { (c, list) -> CategoryRow(c, list.sumOf { it.amountPaise }, list.size) }
        .sortedByDescending { it.totalPaise }

/** Net profit as a percentage of income, or null when there was no income to measure against. */
fun marginPercent(incomePaise: Long, netPaise: Long): Int? =
    if (incomePaise <= 0) null else Math.round(netPaise * 100.0 / incomePaise).toInt()
