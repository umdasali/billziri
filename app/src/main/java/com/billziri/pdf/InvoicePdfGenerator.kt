package com.billziri.pdf

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.billziri.data.BusinessProfileEntity
import com.billziri.data.InvoiceEntity
import com.billziri.data.InvoiceLineEntity
import com.billziri.util.GstStates
import com.billziri.util.amountInWords
import com.billziri.util.formatAmount
import com.billziri.util.formatPaise
import java.io.File
import java.io.OutputStream
import java.math.BigDecimal
import java.time.format.DateTimeFormatter

/** Everything needed to draw one invoice; built from stored rows so reprints match what was issued. */
data class InvoiceDocument(
    val invoice: InvoiceEntity,
    val lines: List<InvoiceLineEntity>,
    val seller: BusinessProfileEntity,
)

/** Draws an A4 GST invoice with Android's PdfDocument (1 unit = 1/72 inch). Flows onto extra pages as needed. */
object InvoicePdfGenerator {
    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val M = 36f // page margin
    private const val CONTENT_W = PAGE_W - 2 * M

    private val INK = Color.rgb(0x1E, 0x24, 0x38)
    private val MUTED = Color.rgb(0x7E, 0x86, 0x9E)
    private val BRAND = Color.rgb(0x3B, 0x7C, 0xF5)
    private val RULE = Color.rgb(0xDD, 0xE3, 0xEE)
    private val TINT = Color.rgb(0xF0, 0xF4, 0xFB)

    private val DATE = DateTimeFormatter.ofPattern("d MMM yyyy")

    // Table columns: label, width, right-aligned
    private class Col(val title: String, val w: Float, val right: Boolean)
    private val COLS = listOf(
        Col("#", 20f, false), Col("Item", 138f, false), Col("HSN/SAC", 52f, false), Col("Qty", 38f, true),
        Col("Rate", 62f, true), Col("Taxable", 64f, true), Col("GST %", 36f, true), Col("Tax", 55f, true),
        Col("Amount", 58f, true),
    )

    fun write(doc: InvoiceDocument, out: OutputStream) {
        val pdf = PdfDocument()
        try {
            Writer(pdf, doc).render()
            pdf.writeTo(out)
        } finally {
            pdf.close()
        }
    }

    private fun paint(size: Float, bold: Boolean = false, color: Int = INK, align: Paint.Align = Paint.Align.LEFT) =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            textAlign = align
            typeface = if (bold) Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) else Typeface.SANS_SERIF
        }

    private class Writer(private val pdf: PdfDocument, private val d: InvoiceDocument) {
        private var page: PdfDocument.Page? = null
        private lateinit var c: Canvas
        private var y = M
        private var pageNo = 0
        private val intra = d.invoice.customerStateCode == d.invoice.sellerStateCode

        fun render() {
            newPage()
            header()
            parties()
            table()
            totals()
            notesAndTerms()
            footer()
            finishPage()
        }

        private fun newPage() {
            finishPage()
            pageNo++
            page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNo).create())
            c = page!!.canvas
            y = M
        }

        private fun finishPage() {
            page?.let {
                // Page number only matters once the invoice spills over.
                if (pageNo > 1) c.drawText("Page $pageNo", PAGE_W - M, PAGE_H - 18f, paint(8f, color = MUTED, align = Paint.Align.RIGHT))
                pdf.finishPage(it)
            }
            page = null
        }

        private fun ensure(height: Float, repeatHeader: Boolean = false) {
            if (y + height > PAGE_H - M) {
                newPage()
                if (repeatHeader) tableHeader()
            }
        }

        /** Draws wrapped text at (x, y) and returns its height. */
        private fun wrapped(text: String, x: Float, top: Float, width: Float, p: TextPaint): Float {
            if (text.isBlank()) return 0f
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, p, width.toInt())
                .setAlignment(Layout.Alignment.ALIGN_NORMAL).setIncludePad(false).build()
            c.save(); c.translate(x, top); layout.draw(c); c.restore()
            return layout.height.toFloat()
        }

        private fun header() {
            val s = d.seller
            var left = M
            logo(s.logoPath)?.let { bmp ->
                val scale = minOf(56f / bmp.width, 56f / bmp.height)
                val w = bmp.width * scale; val h = bmp.height * scale
                c.drawBitmap(bmp, null, android.graphics.RectF(M, y, M + w, y + h), Paint(Paint.FILTER_BITMAP_FLAG))
                left = M + w + 12f
            }
            val leftW = 300f - (left - M)
            var ly = y
            ly += wrapped(s.name, left, ly, leftW, paint(15f, bold = true)) + 3f
            if (s.address.isNotBlank()) ly += wrapped(s.address, left, ly, leftW, paint(9f, color = MUTED)) + 2f
            if (s.gstin.isNotBlank()) ly += wrapped("GSTIN: ${s.gstin}", left, ly, leftW, paint(9f, bold = true)) + 2f
            val contact = listOf(s.phone, s.email).filter { it.isNotBlank() }.joinToString("  ·  ")
            if (contact.isNotEmpty()) ly += wrapped(contact, left, ly, leftW, paint(9f, color = MUTED)) + 2f

            // Right block: document title and numbers.
            val rx = PAGE_W - M
            c.drawText(if (s.gstin.isNotBlank()) "TAX INVOICE" else "INVOICE", rx, y + 14f, paint(17f, bold = true, color = BRAND, align = Paint.Align.RIGHT))
            var ry = y + 32f
            listOf("Invoice No." to d.invoice.number, "Date" to d.invoice.invoiceDate.format(DATE), "Due" to d.invoice.dueDate.format(DATE)).forEach { (k, v) ->
                c.drawText(k, rx - 90f, ry, paint(9f, color = MUTED, align = Paint.Align.RIGHT))
                c.drawText(v, rx, ry, paint(9f, bold = true, align = Paint.Align.RIGHT))
                ry += 13f
            }
            y = maxOf(ly, ry, y + 60f) + 10f
            rule()
        }

        private fun parties() {
            val inv = d.invoice
            val top = y + 4f
            c.drawText("BILL TO", M, top + 8f, paint(8f, bold = true, color = MUTED))
            var ly = top + 20f
            ly += wrapped(inv.customerName, M, ly, 280f, paint(11f, bold = true)) + 2f
            if (inv.customerAddress.isNotBlank()) ly += wrapped(inv.customerAddress, M, ly, 280f, paint(9f, color = MUTED)) + 2f
            if (inv.customerGstin.isNotBlank()) ly += wrapped("GSTIN: ${inv.customerGstin}", M, ly, 280f, paint(9f)) + 2f

            val rx = PAGE_W - M
            c.drawText("PLACE OF SUPPLY", rx, top + 8f, paint(8f, bold = true, color = MUTED, align = Paint.Align.RIGHT))
            val stateName = GstStates.name(inv.customerStateCode) ?: inv.customerStateCode
            c.drawText("${inv.customerStateCode} · $stateName", rx, top + 22f, paint(10f, bold = true, align = Paint.Align.RIGHT))
            c.drawText(if (intra) "Intra-state (CGST + SGST)" else "Inter-state (IGST)", rx, top + 35f, paint(9f, color = MUTED, align = Paint.Align.RIGHT))
            if (inv.pricesIncludeGst) c.drawText("Prices include GST", rx, top + 47f, paint(9f, color = MUTED, align = Paint.Align.RIGHT))
            y = maxOf(ly, top + 52f) + 8f
        }

        private fun rule() {
            c.drawLine(M, y, PAGE_W - M, y, Paint().apply { color = RULE; strokeWidth = 0.8f })
            y += 8f
        }

        private fun tableHeader() {
            val h = 20f
            c.drawRect(M, y, PAGE_W - M, y + h, Paint().apply { color = TINT })
            var x = M
            val p = paint(8.5f, bold = true, color = MUTED)
            COLS.forEach { col ->
                cell(col.title, x, y + 13.5f, col, p)
                x += col.w
            }
            y += h
        }

        private fun cell(text: String, x: Float, baseline: Float, col: Col, p: TextPaint) {
            p.textAlign = if (col.right) Paint.Align.RIGHT else Paint.Align.LEFT
            c.drawText(text, if (col.right) x + col.w - 4f else x + 4f, baseline, p)
        }

        private fun table() {
            tableHeader()
            val body = paint(9f)
            d.lines.forEachIndexed { i, l ->
                val namePaint = paint(9f, bold = true)
                val nameLayout = StaticLayout.Builder.obtain(l.name, 0, l.name.length, namePaint, (COLS[1].w - 8f).toInt())
                    .setIncludePad(false).build()
                val discountNote = if (l.discountPaise > 0) "Discount −${formatPaise(l.discountPaise)}" else null
                val rowH = maxOf(nameLayout.height.toFloat(), 11f) + (if (discountNote != null) 10f else 0f) + 10f
                ensure(rowH, repeatHeader = true)

                var x = M
                val base = y + 13f
                cell("${i + 1}", x, base, COLS[0], body); x += COLS[0].w
                c.save(); c.translate(x + 4f, y + 5f); nameLayout.draw(c); c.restore()
                if (discountNote != null) c.drawText(discountNote, x + 4f, y + 5f + nameLayout.height + 8f, paint(7.5f, color = MUTED))
                x += COLS[1].w
                cell(l.hsnSac.ifBlank { "-" }, x, base, COLS[2], body); x += COLS[2].w
                cell(l.quantity.stripTrailingZeros().toPlainString(), x, base, COLS[3], body); x += COLS[3].w
                cell(formatAmount(l.unitPricePaise), x, base, COLS[4], body); x += COLS[4].w
                cell(formatAmount(l.taxablePaise), x, base, COLS[5], body); x += COLS[5].w
                cell(BigDecimal(l.gstRateBp).movePointLeft(2).stripTrailingZeros().toPlainString(), x, base, COLS[6], body); x += COLS[6].w
                cell(formatAmount(l.cgstPaise + l.sgstPaise + l.igstPaise), x, base, COLS[7], body); x += COLS[7].w
                cell(formatAmount(l.totalPaise), x, base, COLS[8], paint(9f, bold = true))
                y += rowH
                c.drawLine(M, y, PAGE_W - M, y, Paint().apply { color = RULE; strokeWidth = 0.5f })
            }
            y += 10f
        }

        private fun totals() {
            val inv = d.invoice
            val rows = buildList {
                // Only show the walk from sub total to taxable value when discount or shipping changed it.
                if (inv.discountTotalPaise > 0 || inv.shippingTaxablePaise > 0) {
                    add("Sub total" to formatPaise(inv.subTotalPaise))
                    if (inv.discountTotalPaise > 0) add("Discount" to "−" + formatPaise(inv.discountTotalPaise))
                    if (inv.shippingTaxablePaise > 0) add("Shipping" to formatPaise(inv.shippingTaxablePaise))
                }
                add("Taxable value" to formatPaise(inv.taxablePaise))
                if (intra) {
                    add("CGST" to formatPaise(inv.cgstPaise))
                    add("SGST" to formatPaise(inv.sgstPaise))
                } else add("IGST" to formatPaise(inv.igstPaise))
                if (inv.roundOffPaise != 0L) add("Round off" to formatPaise(inv.roundOffPaise))
            }
            val words = amountInWords(inv.grandTotalPaise)
            ensure(rows.size * 15f + 70f + if (inv.paidPaise > 0) 36f else 0f)
            val labelX = PAGE_W - M - 130f
            val valueX = PAGE_W - M - 8f
            // Words on the left, totals on the right, drawn from the same top.
            val top = y
            c.drawText("Amount in words", M, top + 10f, paint(8f, bold = true, color = MUTED))
            wrapped(words, M, top + 14f, 250f, paint(9.5f, bold = true))
            var ty = top
            rows.forEach { (k, v) ->
                c.drawText(k, labelX, ty + 10f, paint(9.5f, color = MUTED))
                c.drawText(v, valueX, ty + 10f, paint(9.5f, align = Paint.Align.RIGHT))
                ty += 15f
            }
            ty += 3f
            c.drawRect(labelX - 8f, ty, PAGE_W - M, ty + 24f, Paint().apply { color = BRAND })
            c.drawText("Total", labelX, ty + 16f, paint(11f, bold = true, color = Color.WHITE))
            c.drawText(formatPaise(inv.grandTotalPaise), valueX, ty + 16f, paint(11f, bold = true, color = Color.WHITE, align = Paint.Align.RIGHT))
            var bottom = ty + 24f
            if (inv.paidPaise > 0) {
                val balance = (inv.grandTotalPaise - inv.paidPaise).coerceAtLeast(0)
                bottom += 6f
                c.drawText("Amount received", labelX, bottom + 10f, paint(9.5f, color = MUTED))
                c.drawText(formatPaise(inv.paidPaise), valueX, bottom + 10f, paint(9.5f, align = Paint.Align.RIGHT))
                bottom += 15f
                c.drawText("Balance due", labelX, bottom + 10f, paint(10.5f, bold = true))
                c.drawText(formatPaise(balance), valueX, bottom + 10f, paint(10.5f, bold = true, align = Paint.Align.RIGHT))
                bottom += 15f
            }
            y = maxOf(bottom, top + 60f) + 18f
        }

        /** Free-text notes and terms, each in its own labelled block under the totals. */
        private fun notesAndTerms() {
            val inv = d.invoice
            val width = PAGE_W - 2 * M
            listOf("NOTES" to inv.notes, "TERMS & CONDITIONS" to inv.terms).filter { it.second.isNotBlank() }.forEach { (title, text) ->
                val p = paint(9f)
                val h = StaticLayout.Builder.obtain(text, 0, text.length, p, width.toInt()).setIncludePad(false).build().height.toFloat()
                ensure(h + 26f)
                c.drawText(title, M, y + 8f, paint(8f, bold = true, color = MUTED))
                wrapped(text, M, y + 14f, width, p)
                y += h + 26f
            }
        }

        private fun footer() {
            val s = d.seller
            val hasPayment = s.bankDetails.isNotBlank() || s.upiId.isNotBlank()
            val sig = logo(s.signaturePath)
            ensure(110f)
            val top = y
            var ly = top
            if (hasPayment) {
                c.drawText("PAYMENT DETAILS", M, ly + 8f, paint(8f, bold = true, color = MUTED))
                ly += 14f
                if (s.bankDetails.isNotBlank()) ly += wrapped(s.bankDetails, M, ly, 290f, paint(9f)) + 3f
                if (s.upiId.isNotBlank()) ly += wrapped("UPI: ${s.upiId}", M, ly, 290f, paint(9f, bold = true))
            }
            // Signature block, right side.
            val rx = PAGE_W - M
            c.drawText("For ${s.name}", rx, top + 8f, paint(9f, bold = true, align = Paint.Align.RIGHT))
            var sy = top + 14f
            if (sig != null) {
                val scale = minOf(120f / sig.width, 44f / sig.height)
                val w = sig.width * scale; val h = sig.height * scale
                c.drawBitmap(sig, null, android.graphics.RectF(rx - w, sy, rx, sy + h), Paint(Paint.FILTER_BITMAP_FLAG))
            }
            sy += 50f
            c.drawLine(rx - 130f, sy, rx, sy, Paint().apply { color = RULE; strokeWidth = 0.8f })
            c.drawText("Authorised Signatory", rx, sy + 11f, paint(8.5f, color = MUTED, align = Paint.Align.RIGHT))
            y = maxOf(ly, sy + 11f) + 14f

            c.drawText("This is a computer generated invoice.", PAGE_W / 2f, PAGE_H - 18f, paint(8f, color = MUTED, align = Paint.Align.CENTER))
        }

        private fun logo(path: String?): Bitmap? =
            path?.takeIf { File(it).exists() }?.let { BitmapFactory.decodeFile(it) }
    }
}
