package com.billziri.util

import java.time.LocalDate
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue

class InvoiceNumberTest {
    @Test fun financialYearRollsOverInApril() {
        assertEquals("2526", InvoiceNumber.financialYearCode(LocalDate.of(2026, 3, 31)))
        assertEquals("2627", InvoiceNumber.financialYearCode(LocalDate.of(2026, 4, 1)))
        assertEquals("2627", InvoiceNumber.financialYearCode(LocalDate.of(2027, 3, 31)))
        assertEquals("9900", InvoiceNumber.financialYearCode(LocalDate.of(2099, 12, 1)))
    }

    @Test fun firstInvoiceOfTheYearIsOne() {
        assertEquals("INV-2627-0001", InvoiceNumber.next(LocalDate.of(2026, 11, 26), emptyList()))
    }

    @Test fun continuesFromTheHighestSerialOfThatYearOnly() {
        val existing = listOf("INV-2526-0123", "INV-2627-0001", "INV-2627-0009", "INV-0042")
        assertEquals("INV-2627-0010", InvoiceNumber.next(LocalDate.of(2026, 11, 26), existing))
        assertEquals("INV-2526-0124", InvoiceNumber.next(LocalDate.of(2026, 2, 1), existing))
    }

    @Test fun serialRestartsInANewFinancialYear() {
        assertEquals("INV-2728-0001", InvoiceNumber.next(LocalDate.of(2027, 4, 1), listOf("INV-2627-0500")))
    }

    @Test fun staysWithinTheGstSixteenCharacterLimit() {
        assertTrue(InvoiceNumber.format(LocalDate.of(2026, 11, 26), 9999).length <= 16)
    }
}
