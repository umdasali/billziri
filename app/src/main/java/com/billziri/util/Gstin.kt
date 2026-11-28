package com.billziri.util

object Gstin {
    private const val ALPHABET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ"
    private val FORMAT = Regex("^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][1-9A-Z]Z[0-9A-Z]$")

    /** Check character for the first 14 characters (mod-36 weighted sum, weights 1,2,1,2...). */
    fun checkChar(first14: String): Char {
        var sum = 0
        first14.forEachIndexed { i, c ->
            val v = ALPHABET.indexOf(c)
            val p = v * if (i % 2 == 0) 1 else 2
            sum += p / 36 + p % 36
        }
        return ALPHABET[(36 - sum % 36) % 36]
    }

    /** True for a well-formed GSTIN with a known state prefix and a correct check character. */
    fun isValid(value: String): Boolean =
        FORMAT.matches(value) &&
            GstStates.name(value.take(2)) != null &&
            checkChar(value.take(14)) == value[14]
}
