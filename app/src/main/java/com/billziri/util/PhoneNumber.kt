package com.billziri.util

/**
 * Digits-only number with country code, as WhatsApp links and SMS want it, or null if it can't be one.
 * A bare 10-digit number is taken to be Indian (+91).
 */
fun internationalPhone(raw: String, defaultCountryCode: String = "91"): String? {
    val digits = raw.filter { it.isDigit() }
    return when {
        raw.trim().startsWith("+") -> digits.takeIf { it.length in 8..15 }
        digits.length == 10 -> defaultCountryCode + digits
        digits.length == 11 && digits.startsWith("0") -> defaultCountryCode + digits.drop(1)
        digits.length in 11..15 -> digits
        else -> null
    }
}
