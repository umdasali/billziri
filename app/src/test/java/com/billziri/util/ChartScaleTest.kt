package com.billziri.util

import org.junit.Assert.assertEquals
import org.junit.Test

class ChartScaleTest {
    @Test fun compactLabels() {
        assertEquals("₹0", formatCompactPaise(0))
        assertEquals("₹950", formatCompactPaise(95_000))
        assertEquals("₹1K", formatCompactPaise(100_000))
        assertEquals("₹1.5K", formatCompactPaise(150_000))
        assertEquals("₹85K", formatCompactPaise(8_500_000))
        assertEquals("₹1.3L", formatCompactPaise(12_500_000 + 500_000))
        assertEquals("₹2.5Cr", formatCompactPaise(2_500_000_000))
    }

    @Test fun niceAxisMax() {
        assertEquals(100_000L, niceMaxPaise(0))
        assertEquals(100_000L, niceMaxPaise(100_000)) // exactly ₹1,000 stays
        assertEquals(200_000L, niceMaxPaise(100_001))
        assertEquals(500_000L, niceMaxPaise(300_000)) // ₹3,000 -> ₹5,000
        assertEquals(10_000_000L, niceMaxPaise(8_500_000)) // ₹85,000 -> ₹1,00,000
        assertEquals(200_000_000L, niceMaxPaise(130_030_000)) // ₹13,00,300 -> ₹20,00,000
    }
}
