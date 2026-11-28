package com.billziri.util

import org.junit.Assert.assertEquals
import org.junit.Test

class AmountInWordsTest {
    @Test fun wholeRupees() {
        assertEquals("Rupees Zero Only", amountInWords(0))
        assertEquals("Rupees One Only", amountInWords(100))
        assertEquals("Rupees Nineteen Only", amountInWords(1_900))
        assertEquals("Rupees One Thousand Only", amountInWords(100_000))
        assertEquals("Rupees One Thousand One Hundred Eighty Only", amountInWords(118_000))
    }

    @Test fun indianGrouping() {
        assertEquals(
            "Rupees One Lakh Twenty Three Thousand Four Hundred Fifty Six Only",
            amountInWords(12_345_600),
        )
        assertEquals("Rupees One Crore Only", amountInWords(1_000_000_000))
        assertEquals(
            "Rupees Twelve Crore Thirty Four Lakh Fifty Six Thousand Seven Hundred Eighty Nine Only",
            amountInWords(123_456_789_00),
        )
    }

    @Test fun withPaise() {
        assertEquals("Rupees Five and Fifty Paise Only", amountInWords(550))
        assertEquals("Rupees Zero and Five Paise Only", amountInWords(5))
    }

    @Test fun amountColumnFormat() {
        assertEquals("1,23,456.00", formatAmount(12_345_600))
        assertEquals("0.50", formatAmount(50))
        assertEquals("-10.00", formatAmount(-1000))
    }
}
