package com.billziri.util

import java.math.BigDecimal
import java.math.RoundingMode

/** Formats paise as rupees with Indian digit grouping: 12345678 -> "₹1,23,456.78"; whole rupees drop the decimals. */
fun formatPaise(paise: Long): String {
    val negative = paise < 0
    val abs = Math.abs(paise)
    val rupees = (abs / 100).toString()
    val grouped = if (rupees.length <= 3) rupees else {
        val head = rupees.dropLast(3).reversed().chunked(2).joinToString(",").reversed()
        head + "," + rupees.takeLast(3)
    }
    val frac = abs % 100
    val body = if (frac == 0L) grouped else "$grouped.${frac.toString().padStart(2, '0')}"
    return (if (negative) "-₹" else "₹") + body
}

/** "123.45" -> 12345 paise; null for blank, malformed or negative input. */
fun parseRupeesToPaise(text: String): Long? {
    val v = text.trim().toBigDecimalOrNull() ?: return null
    if (v.signum() < 0) return null
    return v.movePointRight(2).setScale(0, RoundingMode.HALF_UP).toLong()
}

/** "18" or "2.5" percent -> basis points (1800, 250); null if invalid. */
fun parsePercentToBp(text: String): Int? {
    val v = text.trim().toBigDecimalOrNull() ?: return null
    if (v.signum() < 0 || v > BigDecimal(100)) return null
    return v.movePointRight(2).setScale(0, RoundingMode.HALF_UP).toInt()
}

/** Grouped amount without the rupee sign and always with two decimals, for table columns: "1,23,456.00". */
fun formatAmount(paise: Long): String {
    val f = formatPaise(Math.abs(paise)).removePrefix("₹")
    val withDecimals = if (f.contains('.')) f else "$f.00"
    return if (paise < 0) "-$withDecimals" else withDecimals
}
