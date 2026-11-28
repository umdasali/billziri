package com.billziri.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.math.BigDecimal
import java.time.LocalDate

/** Single row (id = 1): the seller. Money and rates follow the engine: paise and basis points. */
@Entity(tableName = "business_profile")
data class BusinessProfileEntity(
    @PrimaryKey val id: Long = 1,
    val name: String,
    val gstin: String = "",
    val address: String = "",
    val email: String = "",
    val phone: String = "",
    val stateCode: String,
    val bankDetails: String = "",
    val upiId: String = "",
    val logoPath: String? = null,
    val signaturePath: String? = null,
    /** Prefilled on every new invoice; each invoice can still change them. */
    @ColumnInfo(defaultValue = "") val defaultNotes: String = "",
    @ColumnInfo(defaultValue = "") val defaultTerms: String = "",
)

@Entity(tableName = "customer")
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val email: String = "",
    val phone: String = "",
    val gstin: String = "",
    val address: String = "",
    val stateCode: String,
)

/** Catalog entry used to prefill invoice lines. */
@Entity(tableName = "item")
data class ItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val hsnSac: String = "",
    val unitPricePaise: Long,
    val gstRateBp: Int,
)

enum class InvoiceStatus { DRAFT, SENT, PAID }

/**
 * Customer fields are snapshotted so an issued invoice never changes when the
 * customer is edited later. [customerId] is kept only for lookups and becomes
 * null if the customer is deleted.
 */
@Entity(
    tableName = "invoice",
    foreignKeys = [ForeignKey(CustomerEntity::class, ["id"], ["customerId"], onDelete = ForeignKey.SET_NULL)],
    indices = [Index("customerId"), Index(value = ["number"], unique = true), Index("invoiceDate")],
)
data class InvoiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val number: String,
    val customerId: Long?,
    val customerName: String,
    val customerGstin: String,
    @ColumnInfo(defaultValue = "") val customerAddress: String = "",
    val customerStateCode: String,
    val sellerStateCode: String,
    val invoiceDate: LocalDate,
    val dueDate: LocalDate,
    val pricesIncludeGst: Boolean,
    val taxablePaise: Long,
    val cgstPaise: Long,
    val sgstPaise: Long,
    val igstPaise: Long,
    val roundOffPaise: Long,
    val grandTotalPaise: Long,
    val status: InvoiceStatus = InvoiceStatus.DRAFT,
    val createdAtEpochMs: Long,
    /** Sum of this invoice's payments, kept in step by the repository so lists and stats need no join. */
    @ColumnInfo(defaultValue = "0") val paidPaise: Long = 0,
    /** When a payment reminder was last sent (0 = never), so it isn't sent twice by accident. */
    @ColumnInfo(defaultValue = "0") val remindedAtEpochMs: Long = 0,
    /** Taxable value of the items before discounts. 0 on invoices made before discounts existed. */
    @ColumnInfo(defaultValue = "0") val subTotalPaise: Long = 0,
    /** All discounts together, as taxable value (what the PDF shows as "Discount"). */
    @ColumnInfo(defaultValue = "0") val discountTotalPaise: Long = 0,
    /** The invoice-level discount exactly as entered, so editing can bring it back. */
    @ColumnInfo(defaultValue = "0") val invoiceDiscountPaise: Long = 0,
    /** Shipping as entered, its GST rate, and its taxable value. */
    @ColumnInfo(defaultValue = "0") val shippingPaise: Long = 0,
    @ColumnInfo(defaultValue = "0") val shippingGstRateBp: Int = 0,
    @ColumnInfo(defaultValue = "0") val shippingTaxablePaise: Long = 0,
    @ColumnInfo(defaultValue = "") val notes: String = "",
    @ColumnInfo(defaultValue = "") val terms: String = "",
)

@Entity(
    tableName = "invoice_line",
    foreignKeys = [ForeignKey(InvoiceEntity::class, ["id"], ["invoiceId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("invoiceId")],
)
data class InvoiceLineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val invoiceId: Long,
    val position: Int,
    val name: String,
    val hsnSac: String = "",
    val quantity: BigDecimal,
    val unitPricePaise: Long,
    val gstRateBp: Int,
    val discountPaise: Long = 0,
    val taxablePaise: Long,
    val cgstPaise: Long,
    val sgstPaise: Long,
    val igstPaise: Long,
    val totalPaise: Long,
)

enum class PaymentMethod(val label: String) {
    CASH("Cash"), UPI("UPI"), BANK("Bank transfer"), CHEQUE("Cheque"), OTHER("Other"),
}

/** One amount received against an invoice; an invoice is paid once its payments add up to the total. */
@Entity(
    tableName = "payment",
    foreignKeys = [ForeignKey(InvoiceEntity::class, ["id"], ["invoiceId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("invoiceId")],
)
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val invoiceId: Long,
    val amountPaise: Long,
    val paidOn: LocalDate,
    val method: PaymentMethod = PaymentMethod.CASH,
    val note: String = "",
    val createdAtEpochMs: Long,
)

enum class ExpenseCategory(val label: String) {
    RENT("Rent"), SALARY("Salaries"), SUPPLIES("Supplies"), TRAVEL("Travel"),
    UTILITIES("Utilities"), MARKETING("Marketing"), FEES("Taxes & fees"), OTHER("Other"),
}

/** Money the business spent. [amountPaise] is the amount actually paid; profit reports treat it as a cost as it stands. */
@Entity(tableName = "expense", indices = [Index("spentOn")])
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val amountPaise: Long,
    val spentOn: LocalDate,
    val category: ExpenseCategory = ExpenseCategory.OTHER,
    val vendor: String = "",
    val note: String = "",
    val createdAtEpochMs: Long,
)
