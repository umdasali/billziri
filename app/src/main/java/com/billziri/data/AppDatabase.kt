package com.billziri.data

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

/** Bumped with every schema change; backups from a newer version are refused on restore. */
const val DB_VERSION = 6

/**
 * Invoices marked paid before payments existed become one full payment each, so they stay paid
 * and show a payment history.
 */
class Migration2To3 : androidx.room.migration.AutoMigrationSpec {
    override fun onPostMigrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
        db.execSQL("UPDATE invoice SET paidPaise = grandTotalPaise WHERE status = 'PAID'")
        db.execSQL(
            """INSERT INTO payment (invoiceId, amountPaise, paidOn, method, note, createdAtEpochMs)
               SELECT id, grandTotalPaise, invoiceDate, 'OTHER', 'Marked paid', createdAtEpochMs FROM invoice WHERE status = 'PAID'""",
        )
    }
}

@Database(
    entities = [
        BusinessProfileEntity::class,
        CustomerEntity::class,
        ItemEntity::class,
        InvoiceEntity::class,
        InvoiceLineEntity::class,
        PaymentEntity::class,
        ExpenseEntity::class,
    ],
    version = DB_VERSION,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3, spec = Migration2To3::class),
        AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5),
        AutoMigration(from = 5, to = 6),
    ],
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun businessProfile(): BusinessProfileDao
    abstract fun customers(): CustomerDao
    abstract fun items(): ItemDao
    abstract fun invoices(): InvoiceDao
    abstract fun payments(): PaymentDao
    abstract fun expenses(): ExpenseDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        const val NAME = "billziri.db"

        /** Closes the connection so the database file can be replaced; the next get() reopens it. */
        fun closeAndReset() = synchronized(this) {
            instance?.close()
            instance = null
        }

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, NAME)
                .build().also { instance = it }
        }
    }
}
