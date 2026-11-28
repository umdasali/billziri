package com.billziri.util

/** "₹85K", "₹1.3L", "₹2.5Cr", "₹0" - short labels for chart axes, Indian units. */
fun formatCompactPaise(paise: Long): String {
    val rupees = Math.abs(paise) / 100.0
    fun trim(v: Double) = (Math.round(v * 10) / 10.0).let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() }
    val body = when {
        rupees >= 10_000_000 -> trim(rupees / 10_000_000) + "Cr"
        rupees >= 100_000 -> trim(rupees / 100_000) + "L"
        rupees >= 1_000 -> trim(rupees / 1_000) + "K"
        else -> trim(rupees)
    }
    return (if (paise < 0) "-₹" else "₹") + body
}

/** Smallest "nice" 1/2/5 x 10^n rupee ceiling at or above [maxPaise], in paise. Zero data gets a ₹1,000 axis. */
fun niceMaxPaise(maxPaise: Long): Long {
    val rupees = maxPaise / 100.0
    if (rupees <= 0.0) return 100_000
    val pow = Math.pow(10.0, Math.floor(Math.log10(rupees)))
    val nice = listOf(1.0, 2.0, 5.0, 10.0).first { it * pow >= rupees - 1e-9 } * pow
    return Math.round(nice * 100)
}
