package com.billziri.util

private val ONES = arrayOf(
    "", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine", "Ten", "Eleven", "Twelve",
    "Thirteen", "Fourteen", "Fifteen", "Sixteen", "Seventeen", "Eighteen", "Nineteen",
)
private val TENS = arrayOf("", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety")

private fun below100(n: Int) = if (n < 20) ONES[n] else TENS[n / 10] + if (n % 10 != 0) " " + ONES[n % 10] else ""

private fun below1000(n: Int): String {
    val h = n / 100
    val rest = n % 100
    return listOfNotNull(
        if (h > 0) "${ONES[h]} Hundred" else null,
        if (rest > 0) below100(rest) else null,
    ).joinToString(" ")
}

private fun rupeesInWords(rupees: Long): String {
    if (rupees == 0L) return "Zero"
    // Indian grouping: crore (1e7), lakh (1e5), thousand, then the last three digits.
    var n = rupees
    val parts = ArrayList<String>()
    val crore = n / 10_000_000; n %= 10_000_000
    val lakh = (n / 100_000).toInt(); n %= 100_000
    val thousand = (n / 1_000).toInt(); n %= 1_000
    if (crore > 0) parts += rupeesInWords(crore) + " Crore"
    if (lakh > 0) parts += below100(lakh) + " Lakh"
    if (thousand > 0) parts += below100(thousand) + " Thousand"
    if (n > 0) parts += below1000(n.toInt())
    return parts.joinToString(" ")
}

/** 12345050 paise -> "Rupees One Lakh Twenty Three Thousand Four Hundred Fifty and Fifty Paise Only". */
fun amountInWords(paise: Long): String {
    val abs = Math.abs(paise)
    val rupees = abs / 100
    val p = (abs % 100).toInt()
    val sb = StringBuilder(if (paise < 0) "Minus " else "").append("Rupees ").append(rupeesInWords(rupees))
    if (p > 0) sb.append(" and ").append(below100(p)).append(" Paise")
    return sb.append(" Only").toString()
}
