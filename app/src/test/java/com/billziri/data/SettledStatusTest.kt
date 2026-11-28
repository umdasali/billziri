package com.billziri.data

import org.junit.Assert.assertEquals
import org.junit.Test

class SettledStatusTest {
    @Test fun fullPaymentMarksPaid() {
        assertEquals(InvoiceStatus.PAID, settledStatus(InvoiceStatus.SENT, 100_00, 100_00))
        assertEquals(InvoiceStatus.PAID, settledStatus(InvoiceStatus.DRAFT, 150_00, 100_00)) // overpayment still paid
    }

    @Test fun partialPaymentLeavesItOpen() {
        assertEquals(InvoiceStatus.SENT, settledStatus(InvoiceStatus.SENT, 40_00, 100_00))
        assertEquals(InvoiceStatus.DRAFT, settledStatus(InvoiceStatus.DRAFT, 40_00, 100_00))
    }

    @Test fun removingPaymentReopensAPaidInvoice() {
        assertEquals(InvoiceStatus.SENT, settledStatus(InvoiceStatus.PAID, 40_00, 100_00))
        assertEquals(InvoiceStatus.SENT, settledStatus(InvoiceStatus.PAID, 0, 100_00))
    }
}
