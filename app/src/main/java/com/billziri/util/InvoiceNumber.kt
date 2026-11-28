package com.billziri.util

import java.time.LocalDate

/**
 * Invoice numbers look like `INV-2627-0001`: prefix, financial year (April to March, here 2026-27),
 * and a serial that restarts at 0001 each April. GST rules cap an invoice number at 16 characters
 * (letters, digits, hyphen, slash), require it to be unique within the financial year and to run
 * in sequence; this format is 13 characters and satisfies all of that. The invoice already carries
 * its own date, so the number does not repeat it.
 */
object InvoiceNumber {
    private const val PREFIX = "INV"

    /** "2627" for any date from 1 Apr 2026 to 31 Mar 2027. */
    fun financialYearCode(date: LocalDate): String {
        val startYear = if (date.monthValue >= 4) date.year else date.year - 1
        return "%02d%02d".format(startYear % 100, (startYear + 1) % 100)
    }

    /** Everything before the serial, e.g. "INV-2627-". */
    fun prefixFor(date: LocalDate): String = "$PREFIX-${financialYearCode(date)}-"

    fun format(date: LocalDate, serial: Int): String = prefixFor(date) + "%04d".format(serial)

    /** One more than the highest serial among [existing] numbers that start with this date's prefix. */
    fun next(date: LocalDate, existing: List<String>): String {
        val prefix = prefixFor(date)
        val highest = existing.mapNotNull { n -> n.takeIf { it.startsWith(prefix) }?.removePrefix(prefix)?.toIntOrNull() }.maxOrNull() ?: 0
        return format(date, highest + 1)
    }
}
