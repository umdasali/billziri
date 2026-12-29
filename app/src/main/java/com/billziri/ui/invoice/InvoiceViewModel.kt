package com.billziri.ui.invoice

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.billziri.data.AppDatabase
import com.billziri.data.CustomerEntity
import com.billziri.data.InvoiceRepository
import com.billziri.data.ItemEntity
import com.billziri.data.NewInvoice
import com.billziri.data.NewInvoiceLine
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import com.billziri.gst.GstEngine
import com.billziri.gst.InvoiceResult
import com.billziri.gst.LineItem
import com.billziri.util.parsePercentToBp
import com.billziri.util.parseRupeesToPaise
import java.math.BigDecimal
import java.time.LocalDate

data class DraftItem(
    val id: Long,
    val name: String,
    val hsnSac: String,
    val quantity: BigDecimal,
    val unitPricePaise: Long,
    val gstRateBp: Int,
    /** This line's own discount in paise (a % entered in the dialog is turned into paise there). */
    val discountPaise: Long = 0,
)

enum class AmountMode { AMOUNT, PERCENT }

private fun plainRupees(paise: Long): String = BigDecimal(paise).movePointLeft(2).stripTrailingZeros().toPlainString()

/** Draft invoice state; profile, customers and numbering come from Room, Send saves it. */
class InvoiceViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = InvoiceRepository(AppDatabase.get(app))

    var number by mutableStateOf("")
    var businessName by mutableStateOf("")
    var businessEmail by mutableStateOf("")
    var sellerStateCode by mutableStateOf("27")
    var saving by mutableStateOf(false)
        private set

    /** Invoices made this calendar month, for the free plan's limit. */
    var createdThisMonth by mutableStateOf(0)
        private set
    var showLimitDialog by mutableStateOf(false)

    /** Free invoices left this month, or null when there is no limit. */
    val freeLeft: Int?
        get() = com.billziri.billing.freeInvoicesLeft(
            createdThisMonth, com.billziri.billing.Entitlements.isPro,
            com.billziri.billing.ProConfig.ENFORCE, com.billziri.billing.ProConfig.FREE_MONTHLY_INVOICES,
        )

    /** Id of the invoice being edited, or null when composing a new one. */
    var editingId by mutableStateOf<Long?>(null)
        private set

    val savedCustomers: StateFlow<List<CustomerEntity>> =
        repo.customers.observeAll().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        val monthStart = LocalDate.now().withDayOfMonth(1).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        viewModelScope.launch { repo.invoices.observeCreatedSince(monthStart).collect { createdThisMonth = it } }
        viewModelScope.launch {
            repo.ensureProfile()
            number = repo.nextInvoiceNumber()
            // Stay in sync when the profile is edited in settings.
            repo.profile.observe().collect { p ->
                if (p != null) {
                    businessName = p.name
                    businessEmail = p.email
                    sellerStateCode = p.stateCode
                    defaultNotes = p.defaultNotes
                    defaultTerms = p.defaultTerms
                    // A fresh, untouched invoice picks up newly saved defaults straight away.
                    if (editingId == null && notes.isBlank() && terms.isBlank()) { notes = defaultNotes; terms = defaultTerms }
                }
            }
        }
    }

    private var defaultNotes = ""
    private var defaultTerms = ""
    var notes by mutableStateOf("")
    var terms by mutableStateOf("")

    var client by mutableStateOf<CustomerEntity?>(null)
    val items = mutableStateListOf<DraftItem>()
    var invoiceDate by mutableStateOf(LocalDate.now())
    var dueDate by mutableStateOf(LocalDate.now().plusDays(30))
    var pricesIncludeGst by mutableStateOf(false)

    private var nextId = 1L

    // Discount and shipping are typed as text so half-entered values (e.g. "12.") survive recomposition.
    var discountText by mutableStateOf("")
    var discountMode by mutableStateOf(AmountMode.AMOUNT)
    var shippingText by mutableStateOf("")
    /** Blank means "same as the highest item rate". */
    var shippingGstText by mutableStateOf("")

    private val lineItems: List<LineItem>
        get() = items.map { LineItem(it.quantity, it.unitPricePaise, it.gstRateBp, it.discountPaise) }

    val discountValid: Boolean
        get() = discountText.isBlank() || when (discountMode) {
            AmountMode.AMOUNT -> parseRupeesToPaise(discountText) != null
            AmountMode.PERCENT -> discountText.trim().toBigDecimalOrNull()?.let { it.signum() >= 0 && it <= BigDecimal(100) } == true
        }

    /** The invoice-level discount in paise, whichever way it was typed. */
    val invoiceDiscountPaise: Long
        get() {
            if (discountText.isBlank() || !discountValid) return 0
            return when (discountMode) {
                AmountMode.AMOUNT -> parseRupeesToPaise(discountText) ?: 0
                AmountMode.PERCENT -> BigDecimal(GstEngine.afterLineDiscounts(lineItems))
                    .multiply(discountText.trim().toBigDecimal()).divide(BigDecimal(100), 0, java.math.RoundingMode.HALF_UP).toLong()
            }
        }

    val shippingValid: Boolean get() = shippingText.isBlank() || parseRupeesToPaise(shippingText) != null
    val shippingGstValid: Boolean get() = shippingGstText.isBlank() || parsePercentToBp(shippingGstText) != null
    val shippingPaise: Long get() = if (shippingValid) parseRupeesToPaise(shippingText) ?: 0 else 0

    /** Shipping is taxed at the rate of the goods it travels with: the highest rate on the invoice unless overridden. */
    val autoShippingRateBp: Int get() = items.maxOfOrNull { it.gstRateBp } ?: 0
    val shippingRateBp: Int get() = parsePercentToBp(shippingGstText) ?: autoShippingRateBp

    val result: InvoiceResult
        get() = GstEngine.calculate(
            items = lineItems,
            sellerStateCode = sellerStateCode,
            placeOfSupplyStateCode = client?.stateCode ?: sellerStateCode,
            pricesIncludeGst = pricesIncludeGst,
            invoiceDiscountPaise = invoiceDiscountPaise,
            shippingPaise = shippingPaise,
            shippingGstRateBp = shippingRateBp,
        )

    val isIntraState: Boolean get() = (client?.stateCode ?: sellerStateCode) == sellerStateCode

    val canSend: Boolean get() = !saving && number.isNotEmpty() && client != null && items.isNotEmpty() && !dueDate.isBefore(invoiceDate) &&
        discountValid && shippingValid && shippingGstValid

    val savedItems: StateFlow<List<ItemEntity>> =
        repo.items.observeAll().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun addItem(name: String, hsnSac: String, quantity: BigDecimal, unitPricePaise: Long, gstRateBp: Int, saveToCatalog: Boolean, discountPaise: Long = 0) {
        items += DraftItem(nextId++, name, hsnSac, quantity, unitPricePaise, gstRateBp, discountPaise)
        if (saveToCatalog) viewModelScope.launch {
            repo.items.insert(ItemEntity(name = name, hsnSac = hsnSac, unitPricePaise = unitPricePaise, gstRateBp = gstRateBp))
        }
    }

    /** Creates the customer in the address book and selects it for this invoice. */
    fun createCustomer(name: String, email: String, stateCode: String) {
        viewModelScope.launch {
            val draft = CustomerEntity(name = name, email = email, stateCode = stateCode)
            client = draft.copy(id = repo.customers.insert(draft))
        }
    }

    fun removeItem(item: DraftItem) { items.remove(item) }

    private fun buildNew(): NewInvoice? {
        val c = client ?: return null
        if (items.isEmpty()) return null
        val calc = result
        return NewInvoice(
            number = number,
            customer = c,
            sellerStateCode = sellerStateCode,
            invoiceDate = invoiceDate,
            dueDate = dueDate,
            pricesIncludeGst = pricesIncludeGst,
            lines = items.map { NewInvoiceLine(it.name, hsnSac = it.hsnSac, quantity = it.quantity, unitPricePaise = it.unitPricePaise, gstRateBp = it.gstRateBp, discountPaise = it.discountPaise) },
            result = calc,
            invoiceDiscountPaise = invoiceDiscountPaise,
            shippingPaise = shippingPaise,
            shippingGstRateBp = if (shippingPaise > 0) shippingRateBp else 0,
            notes = notes,
            terms = terms,
        )
    }

    private suspend fun resetDraft() {
        items.clear()
        client = null
        invoiceDate = LocalDate.now()
        dueDate = invoiceDate.plusDays(30)
        pricesIncludeGst = false
        discountText = ""; discountMode = AmountMode.AMOUNT
        shippingText = ""; shippingGstText = ""
        notes = defaultNotes; terms = defaultTerms
        editingId = null
        number = repo.nextInvoiceNumber()
    }

    /**
     * Called when the screen opens. [invoiceId] null starts a new invoice (keeping an unfinished draft,
     * but dropping a half-edited existing invoice); otherwise loads that invoice for editing.
     */
    fun begin(invoiceId: Long?) {
        if (invoiceId == null) {
            if (editingId != null) viewModelScope.launch { resetDraft() }
            // The number is only a suggestion; recompute it so a deletion elsewhere can't leave a stale one.
            else viewModelScope.launch { number = repo.nextInvoiceNumber() }
            return
        }
        if (editingId == invoiceId) return
        viewModelScope.launch {
            val inv = repo.invoices.get(invoiceId) ?: return@launch
            val lines = repo.lines(invoiceId)
            items.clear()
            lines.forEach { items += DraftItem(nextId++, it.name, it.hsnSac, it.quantity, it.unitPricePaise, it.gstRateBp, it.discountPaise) }
            // Prefer the live address-book entry; fall back to the snapshot if that customer was deleted.
            client = inv.customerId?.let { repo.customers.get(it) } ?: CustomerEntity(
                name = inv.customerName, gstin = inv.customerGstin, address = inv.customerAddress, stateCode = inv.customerStateCode,
            )
            number = inv.number
            invoiceDate = inv.invoiceDate
            dueDate = inv.dueDate
            pricesIncludeGst = inv.pricesIncludeGst
            discountMode = AmountMode.AMOUNT
            discountText = if (inv.invoiceDiscountPaise > 0) plainRupees(inv.invoiceDiscountPaise) else ""
            shippingText = if (inv.shippingPaise > 0) plainRupees(inv.shippingPaise) else ""
            shippingGstText = if (inv.shippingPaise > 0) plainRupees(inv.shippingGstRateBp.toLong()) else ""
            notes = inv.notes
            terms = inv.terms
            editingId = invoiceId
            loadedSignature = signature()
        }
    }

    /** What the form held when an existing invoice was loaded, to tell whether it has been changed. */
    private var loadedSignature = ""

    private fun signature(): String = listOf(
        client?.id, client?.name, invoiceDate, dueDate, pricesIncludeGst, discountText, discountMode, shippingText, shippingGstText, notes, terms,
        items.map { listOf(it.name, it.hsnSac, it.quantity, it.unitPricePaise, it.gstRateBp, it.discountPaise) },
    ).toString()

    /** True when leaving now would lose something: a half-filled new invoice, or edits to an existing one. */
    val hasUnsavedChanges: Boolean
        get() = if (editingId != null) signature() != loadedSignature else client != null || items.isNotEmpty()

    /** Clears the form without saving (used by the "Discard" choice). */
    fun discardAll() {
        viewModelScope.launch { resetDraft() }
    }

    /** Throws away a half-finished edit of an existing invoice (a new-invoice draft is kept). */
    fun discardEdit() {
        if (editingId != null) viewModelScope.launch { resetDraft() }
    }

    /** Builds the PDF document for the current draft without saving it; null if client or items are missing. */
    suspend fun previewDocument(): com.billziri.pdf.InvoiceDocument? {
        val new = buildNew() ?: return null
        val seller = repo.ensureProfile()
        return repo.draftDocument(new, seller)
    }

    /** Saves a new invoice, or updates the one being edited, then clears the draft. */
    fun save(onSaved: (Long) -> Unit) {
        val new = buildNew() ?: return
        if (!canSend) return
        // Only brand-new invoices count against the free plan; fixing an existing one is always allowed.
        if (editingId == null && freeLeft == 0) { showLimitDialog = true; return }
        saving = true
        val editId = editingId
        viewModelScope.launch {
            try {
                val id = if (editId != null) {
                    repo.updateInvoice(editId, new)
                    editId
                } else {
                    // Re-read the next number now so a stale suggestion can never skip or duplicate one.
                    repo.saveInvoice(new.copy(number = repo.nextInvoiceNumber()))
                }
                resetDraft()
                onSaved(id)
            } finally {
                saving = false
            }
        }
    }
}
