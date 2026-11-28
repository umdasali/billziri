package com.billziri.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BusinessProfileDao {
    @Query("SELECT * FROM business_profile WHERE id = 1")
    fun observe(): Flow<BusinessProfileEntity?>

    @Query("SELECT * FROM business_profile WHERE id = 1")
    suspend fun get(): BusinessProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(profile: BusinessProfileEntity)
}

@Dao
interface CustomerDao {
    @Query("SELECT * FROM customer ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customer WHERE id = :id")
    suspend fun get(id: Long): CustomerEntity?

    @Query("SELECT COUNT(*) FROM customer")
    suspend fun count(): Int

    @Insert suspend fun insert(customer: CustomerEntity): Long
    @Update suspend fun update(customer: CustomerEntity)

    @Query("DELETE FROM customer WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface ItemDao {
    @Query("SELECT * FROM item ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<ItemEntity>>

    @Insert suspend fun insert(item: ItemEntity): Long
    @Update suspend fun update(item: ItemEntity)

    @Query("DELETE FROM item WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface PaymentDao {
    @Query("SELECT * FROM payment WHERE invoiceId = :invoiceId ORDER BY paidOn DESC, id DESC")
    fun observeFor(invoiceId: Long): Flow<List<PaymentEntity>>

    @Insert suspend fun insert(payment: PaymentEntity): Long

    @Query("DELETE FROM payment WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT invoiceId FROM payment WHERE id = :id")
    suspend fun invoiceIdOf(id: Long): Long?

    @Query("SELECT COALESCE(SUM(amountPaise), 0) FROM payment WHERE invoiceId = :invoiceId")
    suspend fun totalFor(invoiceId: Long): Long
}

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expense ORDER BY spentOn DESC, id DESC")
    fun observeAll(): Flow<List<ExpenseEntity>>

    @Insert suspend fun insert(expense: ExpenseEntity): Long
    @Update suspend fun update(expense: ExpenseEntity)

    @Query("DELETE FROM expense WHERE id = :id")
    suspend fun delete(id: Long)
}

data class MonthlyTotal(val month: String, val totalPaise: Long)
data class CustomerTotal(val customerName: String, val totalPaise: Long)

@Dao
interface InvoiceDao {
    @Insert suspend fun insertInvoice(invoice: InvoiceEntity): Long
    @Insert suspend fun insertLines(lines: List<InvoiceLineEntity>)

    @Transaction
    suspend fun insertWithLines(invoice: InvoiceEntity, lines: List<InvoiceLineEntity>): Long {
        val id = insertInvoice(invoice)
        insertLines(lines.map { it.copy(invoiceId = id) })
        return id
    }

    @Query("SELECT * FROM invoice ORDER BY invoiceDate DESC, id DESC")
    fun observeAll(): Flow<List<InvoiceEntity>>

    @Query("SELECT * FROM invoice WHERE id = :id")
    suspend fun get(id: Long): InvoiceEntity?

    @Query("SELECT * FROM invoice_line WHERE invoiceId = :invoiceId ORDER BY position")
    suspend fun lines(invoiceId: Long): List<InvoiceLineEntity>

    @Update suspend fun updateInvoice(invoice: InvoiceEntity)

    @Query("DELETE FROM invoice_line WHERE invoiceId = :invoiceId")
    suspend fun deleteLines(invoiceId: Long)

    @Transaction
    suspend fun replaceWithLines(invoice: InvoiceEntity, lines: List<InvoiceLineEntity>) {
        updateInvoice(invoice)
        deleteLines(invoice.id)
        insertLines(lines.map { it.copy(invoiceId = invoice.id) })
    }

    @Query("UPDATE invoice SET status = :status WHERE id = :id")
    suspend fun setStatus(id: Long, status: InvoiceStatus)

    @Query("UPDATE invoice SET paidPaise = :paidPaise, status = :status WHERE id = :id")
    suspend fun setPaid(id: Long, paidPaise: Long, status: InvoiceStatus)

    /** Not fully paid and past due as of [todayEpochDay]; oldest first. */
    @Query("SELECT * FROM invoice WHERE status != 'PAID' AND dueDate < :todayEpochDay ORDER BY dueDate")
    suspend fun openOverdue(todayEpochDay: Long): List<InvoiceEntity>

    /** Invoices created (not dated) since [sinceEpochMs]; the free plan's monthly limit counts these. */
    @Query("SELECT COUNT(*) FROM invoice WHERE createdAtEpochMs >= :sinceEpochMs")
    fun observeCreatedSince(sinceEpochMs: Long): Flow<Int>

    @Query("UPDATE invoice SET remindedAtEpochMs = :epochMs WHERE id = :id")
    suspend fun markReminded(id: Long, epochMs: Long)

    @Query("SELECT * FROM invoice WHERE id = :id")
    fun observe(id: Long): Flow<InvoiceEntity?>

    @Query("DELETE FROM invoice WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT COUNT(*) FROM invoice")
    suspend fun count(): Int

    /** Numbers starting with [prefix] (e.g. "INV-2627-"), used to find the next serial in a financial year. */
    @Query("SELECT number FROM invoice WHERE number LIKE :prefix || '%'")
    suspend fun numbersWithPrefix(prefix: String): List<String>

    /** Invoices created on or after [fromEpochDay], for the free-tier monthly limit. */
    @Query("SELECT COUNT(*) FROM invoice WHERE invoiceDate >= :fromEpochDay AND invoiceDate <= :toEpochDay")
    suspend fun countBetween(fromEpochDay: Long, toEpochDay: Long): Int

    @Query(
        """SELECT strftime('%Y-%m', invoiceDate * 86400, 'unixepoch') AS month, SUM(grandTotalPaise) AS totalPaise
           FROM invoice GROUP BY month ORDER BY month DESC"""
    )
    fun observeMonthlyTotals(): Flow<List<MonthlyTotal>>

    @Query("SELECT customerName, SUM(grandTotalPaise) AS totalPaise FROM invoice GROUP BY customerName ORDER BY totalPaise DESC")
    fun observeCustomerTotals(): Flow<List<CustomerTotal>>
}
