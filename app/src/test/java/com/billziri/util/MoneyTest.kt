package com.billziri.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoneyTest {
    @Test fun formatsIndianGrouping() {
        assertEquals("₹0", formatPaise(0))
        assertEquals("₹999", formatPaise(99_900))
        assertEquals("₹1,000", formatPaise(100_000))
        assertEquals("₹1,23,456.78", formatPaise(12_345_678))
        assertEquals("₹1,23,45,678", formatPaise(1_234_567_800))
        assertEquals("-₹50.05", formatPaise(-5005))
    }

    @Test fun parsesRupees() {
        assertEquals(12345L, parseRupeesToPaise("123.45"))
        assertEquals(60000L, parseRupeesToPaise(" 600 "))
        assertNull(parseRupeesToPaise(""))
        assertNull(parseRupeesToPaise("abc"))
        assertNull(parseRupeesToPaise("-5"))
    }

    @Test fun parsesPercent() {
        assertEquals(1800, parsePercentToBp("18"))
        assertEquals(250, parsePercentToBp("2.5"))
        assertNull(parsePercentToBp("101"))
        assertNull(parsePercentToBp("x"))
    }
}
