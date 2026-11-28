package com.billziri.ui.invoice

import com.billziri.data.InvoiceEntity
import com.billziri.data.InvoiceStatus
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class InvoiceFilterTest {
    private val today = LocalDate.of(2026, 11, 25)

    private fun inv(number: String, customer: String, rupees: Long, due: String, status: InvoiceStatus = InvoiceStatus.DRAFT, gstin: String = "") =
        InvoiceEntity(
            number = number, customerId = null, customerName = customer, customerGstin = gstin, customerStateCode = "27",
            sellerStateCode = "27", invoiceDate = LocalDate.of(2026, 11, 1), dueDate = LocalDate.parse(due),
            pricesIncludeGst = false, taxablePaise = rupees * 100, cgstPaise = 0, sgstPaise = 0, igstPaise = 0,
            roundOffPaise = 0, grandTotalPaise = rupees * 100, status = status, createdAtEpochMs = 0,
        )

    private val a = inv("INV-0001", "Acme Traders", 38_350, due = "2026-12-25")                  // open
    private val b = inv("INV-0002", "Bluefin Studio", 100_300, due = "2026-11-10")               // open + late
    private val c = inv("INV-0003", "Kaveri Exports", 18_500, due = "2026-11-10", status = InvoiceStatus.PAID, gstin = "29AABCT1332L1ZA")
    private val all = listOf(a, b, c)

    private fun numbers(q: String = "", f: InvoiceFilter = InvoiceFilter.All) =
        filterInvoices(all, q, f, today).map { it.number }

    @Test fun statusFilters() {
        assertEquals(listOf("INV-0001", "INV-0002", "INV-0003"), numbers())
        assertEquals(listOf("INV-0001", "INV-0002"), numbers(f = InvoiceFilter.Open)) // late is also open
        assertEquals(listOf("INV-0002"), numbers(f = InvoiceFilter.Late))
        assertEquals(listOf("INV-0003"), numbers(f = InvoiceFilter.Paid))
    }

    @Test fun searchesNumberCustomerAndGstinIgnoringCase() {
        assertEquals(listOf("INV-0002"), numbers("0002"))
        assertEquals(listOf("INV-0001"), numbers("  acme "))
        assertEquals(listOf("INV-0003"), numbers("aabct"))
        assertEquals(emptyList<String>(), numbers("zzz"))
    }

    @Test fun searchesAmountsIncludingIndianGrouping() {
        assertEquals(listOf("INV-0001"), numbers("38350"))
        assertEquals(listOf("INV-0002"), numbers("1,00,300"))
        assertEquals(listOf("INV-0001"), numbers("383")) // partial amount
    }

    @Test fun searchAndStatusCombine() {
        assertEquals(emptyList<String>(), numbers("acme", InvoiceFilter.Paid))
        assertEquals(listOf("INV-0003"), numbers("kaveri", InvoiceFilter.Paid))
    }

    @Test fun counts() {
        val counts = filterCounts(all, today)
        assertEquals(3, counts[InvoiceFilter.All])
        assertEquals(2, counts[InvoiceFilter.Open])
        assertEquals(1, counts[InvoiceFilter.Late])
        assertEquals(1, counts[InvoiceFilter.Paid])
    }
}
