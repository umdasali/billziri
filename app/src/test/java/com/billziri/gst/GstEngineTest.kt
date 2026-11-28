package com.billziri.gst

import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class GstEngineTest {
    private fun item(qty: String, rupees: Long, rateBp: Int, discountRupees: Long = 0) =
        LineItem(BigDecimal(qty), rupees * 100, rateBp, discountRupees * 100)

    @Test
    fun intraState_splitsIntoCgstAndSgst() {
        // 2 x Rs 500 at 18% -> taxable 1000, 90 + 90 tax, total 1180
        val r = GstEngine.calculate(listOf(item("2", 500, 1800)), "27", "27")
        assertEquals(100_000, r.taxablePaise)
        assertEquals(9_000, r.cgstPaise)
        assertEquals(9_000, r.sgstPaise)
        assertEquals(0, r.igstPaise)
        assertEquals(118_000, r.grandTotalPaise)
        assertEquals(0, r.roundOffPaise)
    }

    @Test
    fun interState_usesIgst() {
        val r = GstEngine.calculate(listOf(item("1", 1000, 1200)), "27", "29")
        assertEquals(12_000, r.igstPaise)
        assertEquals(0, r.cgstPaise)
        assertEquals(0, r.sgstPaise)
        assertEquals(112_000, r.grandTotalPaise)
    }

    @Test
    fun discountReducesTaxableValue() {
        val r = GstEngine.calculate(listOf(item("1", 1000, 1800, discountRupees = 100)), "27", "29")
        assertEquals(90_000, r.taxablePaise)
        assertEquals(16_200, r.igstPaise)
    }

    @Test
    fun inclusivePrices_backOutTax() {
        // Rs 1180 inclusive at 18% -> taxable 1000, tax 180
        val r = GstEngine.calculate(listOf(item("1", 1180, 1800)), "27", "29", pricesIncludeGst = true)
        assertEquals(100_000, r.taxablePaise)
        assertEquals(18_000, r.igstPaise)
        assertEquals(118_000, r.grandTotalPaise)
    }

    @Test
    fun grandTotal_roundsToWholeRupee() {
        // 1 x Rs 99.50 at 5% intra: taxable 9950, 5% = 497.5 -> cgst/sgst 249 each (HALF_UP of 248.75)
        val line = LineItem(BigDecimal.ONE, 9_950, 500)
        val r = GstEngine.calculate(listOf(line), "27", "27")
        assertEquals(9_950, r.taxablePaise)
        assertEquals(249, r.cgstPaise)
        assertEquals(249, r.sgstPaise)
        // gross 10448 -> rounds to 10400
        assertEquals(10_400, r.grandTotalPaise)
        assertEquals(-48, r.roundOffPaise)
    }

    @Test
    fun fractionalQuantity() {
        val r = GstEngine.calculate(listOf(item("1.5", 200, 0)), "27", "27")
        assertEquals(30_000, r.taxablePaise)
        assertEquals(30_000, r.grandTotalPaise)
    }

    @Test
    fun emptyInvoice_isZero() {
        val r = GstEngine.calculate(emptyList(), "27", "27")
        assertEquals(0, r.grandTotalPaise)
    }

    @Test
    fun negativeInputs_rejected() {
        assertThrows(IllegalArgumentException::class.java) {
            GstEngine.calculate(listOf(item("-1", 100, 1800)), "27", "27")
        }
    }

    @Test
    fun invoiceDiscount_isSharedAcrossRatesSoEachLineIsTaxedOnWhatIsPaid() {
        // 1000 @ 18% and 1000 @ 5%, Rs 200 off the invoice: 100 off each line.
        val r = GstEngine.calculate(
            listOf(item("1", 1000, 1800), item("1", 1000, 500)), "27", "29",
            invoiceDiscountPaise = 20_000,
        )
        assertEquals(listOf(90_000L, 90_000L), r.lines.map { it.taxablePaise })
        assertEquals(16_200L + 4_500L, r.igstPaise)
        assertEquals(200_000L, r.subTotalPaise)
        assertEquals(20_000L, r.discountPaise)
        assertEquals(180_000L, r.taxablePaise)
    }

    @Test
    fun invoiceDiscount_uneven_lastLineTakesRemainderAndNothingIsLost() {
        val r = GstEngine.calculate(
            listOf(item("1", 100, 0), item("1", 100, 0), item("1", 100, 0)), "27", "27",
            invoiceDiscountPaise = 10_000, // Rs 100 over 3 equal lines: 33.33, 33.33, 33.34
        )
        assertEquals(20_000L, r.taxablePaise)
        assertEquals(10_000L, r.discountPaise)
        assertEquals(listOf(6_667L, 6_667L, 6_666L), r.lines.map { it.taxablePaise })
    }

    @Test
    fun invoiceDiscount_cannotExceedTheItemsTotal() {
        val r = GstEngine.calculate(listOf(item("1", 100, 1800)), "27", "27", invoiceDiscountPaise = 999_999)
        assertEquals(0L, r.taxablePaise)
        assertEquals(0L, r.grandTotalPaise)
    }

    @Test
    fun lineAndInvoiceDiscountsStack() {
        val r = GstEngine.calculate(
            listOf(item("1", 1000, 1800, discountRupees = 100)), "27", "29", invoiceDiscountPaise = 9_000,
        )
        assertEquals(81_000L, r.taxablePaise) // 1000 - 100 - 90
        assertEquals(19_000L, r.discountPaise)
        assertEquals(100_000L, r.subTotalPaise)
    }

    @Test
    fun shipping_isTaxedAtItsOwnRateAndAddedAfterDiscount() {
        val r = GstEngine.calculate(
            listOf(item("1", 1000, 1800)), "27", "27",
            invoiceDiscountPaise = 10_000, shippingPaise = 5_000, shippingGstRateBp = 1800,
        )
        assertEquals(90_000L, r.lines.single().taxablePaise)
        assertEquals(5_000L, r.shippingTaxablePaise)
        assertEquals(95_000L, r.taxablePaise)
        assertEquals(17_100L, r.cgstPaise + r.sgstPaise) // 18% of 950
        assertEquals(r.subTotalPaise - r.discountPaise + r.shippingTaxablePaise, r.taxablePaise)
    }

    @Test
    fun shipping_inclusivePricesBackOutItsTaxToo() {
        val r = GstEngine.calculate(
            listOf(item("1", 1180, 1800)), "27", "29", pricesIncludeGst = true,
            shippingPaise = 11_800, shippingGstRateBp = 1800,
        )
        assertEquals(10_000L, r.shippingTaxablePaise)
        assertEquals(110_000L, r.taxablePaise)
        assertEquals(129_800L, r.grandTotalPaise) // 1100 taxable + 198 IGST
    }

    @Test
    fun breakdownAlwaysAddsUp() {
        val r = GstEngine.calculate(
            listOf(item("3", 333, 1200, discountRupees = 7), item("2", 49, 500)), "27", "29",
            pricesIncludeGst = true, invoiceDiscountPaise = 12_345, shippingPaise = 6_000, shippingGstRateBp = 1200,
        )
        assertEquals(r.taxablePaise, r.subTotalPaise - r.discountPaise + r.shippingTaxablePaise)
    }

    @Test
    fun afterLineDiscountsIsTheBaseForPercentDiscounts() {
        val items = listOf(LineItem(BigDecimal("2"), 50_000, 1800, 10_000), LineItem(BigDecimal.ONE, 20_000, 500))
        assertEquals(110_000L, GstEngine.afterLineDiscounts(items))
    }
}
