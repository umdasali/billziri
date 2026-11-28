package com.billziri.data

import androidx.room.withTransaction
import com.billziri.gst.InvoiceResult
import java.math.BigDecimal
import java.time.LocalDate

data class NewInvoiceLine(
    val name: String,
    val hsnSac: String = "",
    val quantity: BigDecimal,
    val unitPricePaise: Long,
    val gstRateBp: Int,
    val discountPaise: Long = 0,
)

data class NewInvoice(
    val number: String,
    val customer: CustomerEntity,
    val sellerStateCode: String,
    val invoiceDate: LocalDate,
    val dueDate: LocalDate,
    val pricesIncludeGst: Boolean,
    val lines: List<NewInvoiceLine>,
    /** The extras exactly as entered; [result] already has them applied. */
    val invoiceDiscountPaise: Long = 0,
    val shippingPaise: Long = 0,
    val shippingGstRateBp: Int = 0,
    val notes: String = "",
    val terms: String = "",
    /** Computed by GstEngine; lines must be in the same order as result.lines. */
    val result: InvoiceResult,
)

class InvoiceRepository(private val db: AppDatabase) {
    val profile = db.businessProfile()
    val customers = db.customers()
    val items = db.items()
    val invoices = db.invoices()
    val payments = db.payments()
    val expenses = db.expenses()

    /** Returns the stored profile, creating a default one on first launch. */
    suspend fun ensureProfile(): BusinessProfileEntity =
        profile.get() ?: BusinessProfileEntity(name = "My Business", stateCode = "27").also { profile.save(it) }

    suspend fun nextInvoiceNumber(date: LocalDate = LocalDate.now()): String =
        com.billziri.util.InvoiceNumber.next(date, invoices.numbersWithPrefix(com.billziri.util.InvoiceNumber.prefixFor(date)))

    private fun assemble(
        new: NewInvoice, customer: CustomerEntity, status: InvoiceStatus, id: Long, createdAtEpochMs: Long,
    ): Pair<InvoiceEntity, List<InvoiceLineEntity>> {
        require(new.lines.size == new.result.lines.size) { "lines and result.lines must match" }
        val r = new.result
        val invoice = InvoiceEntity(
            id = id,
            number = new.number,
            customerId = customer.id.takeIf { it != 0L },
            customerName = customer.name,
            customerGstin = customer.gstin,
            customerAddress = customer.address,
            customerStateCode = customer.stateCode,
            sellerStateCode = new.sellerStateCode,
            invoiceDate = new.invoiceDate,
            dueDate = new.dueDate,
            pricesIncludeGst = new.pricesIncludeGst,
            taxablePaise = r.taxablePaise,
            cgstPaise = r.cgstPaise,
            sgstPaise = r.sgstPaise,
            igstPaise = r.igstPaise,
            roundOffPaise = r.roundOffPaise,
            grandTotalPaise = r.grandTotalPaise,
            status = status,
            createdAtEpochMs = createdAtEpochMs,
            subTotalPaise = r.subTotalPaise,
            discountTotalPaise = r.discountPaise,
            invoiceDiscountPaise = new.invoiceDiscountPaise,
            shippingPaise = new.shippingPaise,
            shippingGstRateBp = new.shippingGstRateBp,
            shippingTaxablePaise = r.shippingTaxablePaise,
            notes = new.notes.trim(),
            terms = new.terms.trim(),
        )
        val lines = new.lines.mapIndexed { i, l ->
            val lr = r.lines[i]
            InvoiceLineEntity(
                invoiceId = id, position = i, name = l.name, hsnSac = l.hsnSac, quantity = l.quantity,
                unitPricePaise = l.unitPricePaise, gstRateBp = l.gstRateBp, discountPaise = l.discountPaise,
                taxablePaise = lr.taxablePaise, cgstPaise = lr.cgstPaise, sgstPaise = lr.sgstPaise,
                igstPaise = lr.igstPaise, totalPaise = lr.totalPaise,
            )
        }
        return invoice to lines
    }

    /** Saves the customer (if new) and the invoice with its lines atomically. */
    suspend fun saveInvoice(new: NewInvoice, status: InvoiceStatus = InvoiceStatus.DRAFT): Long = db.withTransaction {
        val customer = if (new.customer.id == 0L) new.customer.copy(id = customers.insert(new.customer)) else new.customer
        val (invoice, lines) = assemble(new, customer, status, id = 0, createdAtEpochMs = System.currentTimeMillis())
        invoices.insertWithLines(invoice, lines)
    }

    /** Rewrites an existing invoice and its lines in place; id, number, status and creation time are kept. */
    suspend fun updateInvoice(id: Long, new: NewInvoice) = db.withTransaction {
        val existing = invoices.get(id) ?: error("Invoice $id no longer exists")
        val customer = if (new.customer.id == 0L) new.customer.copy(id = customers.insert(new.customer)) else new.customer
        val (invoice, lines) = assemble(new.copy(number = existing.number), customer, existing.status, id, existing.createdAtEpochMs)
        // The total may have changed under existing payments, so settle status against the new total.
        val updated = invoice.copy(paidPaise = existing.paidPaise, remindedAtEpochMs = existing.remindedAtEpochMs, status = settledStatus(existing.status, existing.paidPaise, invoice.grandTotalPaise))
        invoices.replaceWithLines(updated, lines)
    }

    /** Records money received and settles the invoice: paid once payments reach the total. */
    suspend fun addPayment(invoiceId: Long, amountPaise: Long, paidOn: LocalDate, method: PaymentMethod, note: String) = db.withTransaction {
        require(amountPaise > 0) { "Payment must be positive" }
        payments.insert(PaymentEntity(invoiceId = invoiceId, amountPaise = amountPaise, paidOn = paidOn, method = method, note = note.trim(), createdAtEpochMs = System.currentTimeMillis()))
        resettle(invoiceId)
    }

    suspend fun deletePayment(paymentId: Long) = db.withTransaction {
        val invoiceId = payments.invoiceIdOf(paymentId) ?: return@withTransaction
        payments.delete(paymentId)
        resettle(invoiceId)
    }

    private suspend fun resettle(invoiceId: Long) {
        val inv = invoices.get(invoiceId) ?: return
        val paid = payments.totalFor(invoiceId)
        invoices.setPaid(invoiceId, paid, settledStatus(inv.status, paid, inv.grandTotalPaise))
    }

    /** Builds (without storing) what [saveInvoice] would store, for previewing a draft. */
    fun draftDocument(new: NewInvoice, seller: BusinessProfileEntity): com.billziri.pdf.InvoiceDocument {
        val (invoice, lines) = assemble(new, new.customer, InvoiceStatus.DRAFT, id = 0, createdAtEpochMs = System.currentTimeMillis())
        return com.billziri.pdf.InvoiceDocument(invoice, lines, seller)
    }

    suspend fun lines(invoiceId: Long) = invoices.lines(invoiceId)
}

/** PAID once fully received; otherwise an invoice that had been PAID goes back to SENT. */
internal fun settledStatus(current: InvoiceStatus, paidPaise: Long, totalPaise: Long): InvoiceStatus = when {
    paidPaise >= totalPaise && totalPaise > 0 -> InvoiceStatus.PAID
    current == InvoiceStatus.PAID -> InvoiceStatus.SENT
    else -> current
}
