package com.billziri.gst

import java.math.BigDecimal
import java.math.RoundingMode

/** All money is in paise (Long). GST rates are in basis points: 1800 = 18%. */
data class LineItem(
    val quantity: BigDecimal,
    val unitPricePaise: Long,
    val gstRateBp: Int,
    val discountPaise: Long = 0,
)

data class LineResult(
    val taxablePaise: Long,
    val cgstPaise: Long,
    val sgstPaise: Long,
    val igstPaise: Long,
    val totalPaise: Long,
)

data class InvoiceResult(
    val lines: List<LineResult>,
    val taxablePaise: Long,
    val cgstPaise: Long,
    val sgstPaise: Long,
    val igstPaise: Long,
    /** Added to reach a whole-rupee grand total (can be negative). */
    val roundOffPaise: Long,
    val grandTotalPaise: Long,
    /** Taxable value of the items before any discount; subTotal - discount + shipping = taxablePaise. */
    val subTotalPaise: Long = taxablePaise,
    /** Line and invoice discounts together, expressed as taxable value. */
    val discountPaise: Long = 0,
    /** Taxable value of the shipping charge (already inside taxablePaise and the tax totals). */
    val shippingTaxablePaise: Long = 0,
)

object GstEngine {
    private val PAISE_PER_RUPEE = BigDecimal(100)
    private val BP = BigDecimal(10_000)

    /** Items' total after their own discounts, before any invoice-level discount; the base a % discount applies to. */
    fun afterLineDiscounts(items: List<LineItem>): Long = items.sumOf { (gross(it) - it.discountPaise).coerceAtLeast(0) }

    /**
     * Same state for seller and place of supply -> CGST + SGST (half rate each);
     * different states -> IGST (full rate).
     *
     * [invoiceDiscountPaise] comes off the items' total (as entered, so it includes GST when
     * [pricesIncludeGst]) and is shared across lines in proportion to their value, so every rate
     * is taxed on what the customer really pays. [shippingPaise] is added afterwards, undiscounted,
     * and taxed at [shippingGstRateBp].
     */
    fun calculate(
        items: List<LineItem>,
        sellerStateCode: String,
        placeOfSupplyStateCode: String,
        pricesIncludeGst: Boolean = false,
        invoiceDiscountPaise: Long = 0,
        shippingPaise: Long = 0,
        shippingGstRateBp: Int = 0,
    ): InvoiceResult {
        require(invoiceDiscountPaise >= 0) { "discount must not be negative" }
        require(shippingPaise >= 0) { "shipping must not be negative" }
        val intraState = sellerStateCode == placeOfSupplyStateCode

        val shares = allocate(invoiceDiscountPaise, items.map { (gross(it) - it.discountPaise).coerceAtLeast(0) })
        val effective = items.mapIndexed { i, it -> it.copy(discountPaise = it.discountPaise + shares[i]) }
        val results = effective.map { line(it, intraState, pricesIncludeGst) }
        val subTotal = items.sumOf { taxableOf(gross(it), it.gstRateBp, pricesIncludeGst) }
        val shipping = if (shippingPaise > 0) line(LineItem(BigDecimal.ONE, shippingPaise, shippingGstRateBp), intraState, pricesIncludeGst) else EMPTY

        val taxable = results.sumOf { it.taxablePaise } + shipping.taxablePaise
        val cgst = results.sumOf { it.cgstPaise } + shipping.cgstPaise
        val sgst = results.sumOf { it.sgstPaise } + shipping.sgstPaise
        val igst = results.sumOf { it.igstPaise } + shipping.igstPaise
        val gross = taxable + cgst + sgst + igst
        val rounded = BigDecimal(gross)
            .divide(PAISE_PER_RUPEE, 0, RoundingMode.HALF_UP)
            .multiply(PAISE_PER_RUPEE)
            .toLong()

        return InvoiceResult(
            results, taxable, cgst, sgst, igst, rounded - gross, rounded,
            subTotalPaise = subTotal,
            discountPaise = subTotal - results.sumOf { it.taxablePaise },
            shippingTaxablePaise = shipping.taxablePaise,
        )
    }

    private val EMPTY = LineResult(0, 0, 0, 0, 0)

    private fun gross(item: LineItem): Long = BigDecimal(item.unitPricePaise)
        .multiply(item.quantity)
        .setScale(0, RoundingMode.HALF_UP)
        .toLong()

    private fun taxableOf(amount: Long, rateBp: Int, inclusive: Boolean): Long =
        if (inclusive) BigDecimal(amount).multiply(BP).divide(BigDecimal(BP.toInt() + rateBp), 0, RoundingMode.HALF_UP).toLong() else amount

    /** Splits [total] across [bases] in proportion (rounded down, the last line takes the remainder); never more than the bases hold. */
    private fun allocate(total: Long, bases: List<Long>): List<Long> {
        val sum = bases.sum()
        if (total <= 0 || sum <= 0) return bases.map { 0L }
        val capped = minOf(total, sum)
        var left = capped
        return bases.mapIndexed { i, base ->
            val share = if (i == bases.lastIndex) left else minOf(left, BigDecimal(capped).multiply(BigDecimal(base)).divide(BigDecimal(sum), 0, RoundingMode.FLOOR).toLong())
            left -= share
            share
        }
    }

    private fun line(item: LineItem, intraState: Boolean, inclusive: Boolean): LineResult {
        require(item.quantity.signum() >= 0) { "quantity must not be negative" }
        require(item.unitPricePaise >= 0) { "price must not be negative" }
        require(item.gstRateBp >= 0) { "GST rate must not be negative" }
        require(item.discountPaise >= 0) { "discount must not be negative" }

        val afterDiscount = (gross(item) - item.discountPaise).coerceAtLeast(0)
        val taxable = taxableOf(afterDiscount, item.gstRateBp, inclusive)

        return if (intraState) {
            val half = taxOn(taxable, item.gstRateBp, halved = true)
            LineResult(taxable, half, half, 0, taxable + half * 2)
        } else {
            val igst = taxOn(taxable, item.gstRateBp, halved = false)
            LineResult(taxable, 0, 0, igst, taxable + igst)
        }
    }

    private fun taxOn(taxable: Long, rateBp: Int, halved: Boolean): Long {
        val divisor = if (halved) BP.multiply(BigDecimal(2)) else BP
        return BigDecimal(taxable)
            .multiply(BigDecimal(rateBp))
            .divide(divisor, 0, RoundingMode.HALF_UP)
            .toLong()
    }
}
