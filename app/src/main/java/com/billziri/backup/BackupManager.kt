package com.billziri.backup

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import androidx.sqlite.db.SimpleSQLiteQuery
import com.billziri.data.AppDatabase
import com.billziri.data.DB_VERSION
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

/** What a backup contains, shown to the user before they agree to replace their data. */
data class BackupInfo(val createdAtEpochMs: Long, val invoices: Int, val customers: Int, val dbVersion: Int)

/** A backup that was decrypted and checked, waiting for the user's go-ahead. */
class PreparedRestore(internal val dir: File, val info: BackupInfo)

/**
 * Creates and restores encrypted backups: database + logo + signature -> zip -> AES-GCM.
 * Restore is two steps so nothing is overwritten until the file has been decrypted, validated
 * and the user has confirmed: [prepareRestore] then [applyRestore].
 */
object BackupManager {
    private const val PREFS = "backup"
    private const val KEY_LAST = "last_backup_ms"
    private val REQUIRED_TABLES = listOf("business_profile", "customer", "item", "invoice", "invoice_line")

    fun lastBackupMs(context: Context): Long? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(KEY_LAST, 0L).takeIf { it > 0 }

    suspend fun createBackup(context: Context, target: Uri, password: CharArray): BackupInfo = withContext(Dispatchers.IO) {
        val started = System.currentTimeMillis()
        val app = context.applicationContext
        val room = AppDatabase.get(app)
        // Fold the write-ahead log into the main file so copying it captures everything.
        room.query(SimpleSQLiteQuery("PRAGMA wal_checkpoint(TRUNCATE)")).use { it.moveToFirst() }

        val info = BackupInfo(System.currentTimeMillis(), room.invoices().count(), room.customers().count(), DB_VERSION)
        val work = workDir(app, "backup-work")
        try {
            val manifest = File(work, BackupArchive.MANIFEST).apply {
                writeText(
                    JSONObject()
                        .put("format", 1).put("app", "BillZiri").put("dbVersion", info.dbVersion)
                        .put("createdAt", info.createdAtEpochMs).put("invoices", info.invoices).put("customers", info.customers)
                        .toString(),
                )
            }
            val entries = linkedMapOf(BackupArchive.MANIFEST to manifest, BackupArchive.DATABASE to app.getDatabasePath(AppDatabase.NAME))
            File(app.filesDir, BackupArchive.LOGO).takeIf { it.exists() }?.let { entries[BackupArchive.LOGO] = it }
            File(app.filesDir, BackupArchive.SIGNATURE).takeIf { it.exists() }?.let { entries[BackupArchive.SIGNATURE] = it }

            val zip = File(work, "backup.zip")
            zip.outputStream().use { BackupArchive.pack(entries, it) }
            val out = app.contentResolver.openOutputStream(target, "w") ?: throw BackupFormatException("Cannot write to that location")
            zip.inputStream().use { BackupCrypto.encrypt(it, out, password) }
        } finally {
            work.deleteRecursively() // never leave an unencrypted copy of the data behind
        }
        app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putLong(KEY_LAST, info.createdAtEpochMs).apply()
        android.util.Log.d("BillZiriBackup", "backup created in ${System.currentTimeMillis() - started} ms")
        info
    }

    /** Decrypts and validates [source] into a temp folder. Throws a descriptive IOException on any problem. */
    suspend fun prepareRestore(context: Context, source: Uri, password: CharArray): PreparedRestore = withContext(Dispatchers.IO) {
        val started = System.currentTimeMillis()
        val app = context.applicationContext
        val work = workDir(app, "restore-work")
        try {
            val zip = File(work, "in.zip")
            val input = app.contentResolver.openInputStream(source) ?: throw BackupFormatException("Cannot read that file")
            input.use { src -> zip.outputStream().use { BackupCrypto.decrypt(src, it, password) } }

            val extracted = File(work, "x")
            val names = zip.inputStream().use { BackupArchive.unpack(it, extracted) }
            zip.delete()
            if (BackupArchive.DATABASE !in names) throw BackupFormatException("The backup has no database")

            val info = validateDatabase(File(extracted, BackupArchive.DATABASE), File(extracted, BackupArchive.MANIFEST).takeIf { it.exists() })
            android.util.Log.d("BillZiriBackup", "backup opened in ${System.currentTimeMillis() - started} ms")
            PreparedRestore(extracted, info)
        } catch (e: Throwable) {
            work.deleteRecursively()
            throw e
        }
    }

    /**
     * Replaces the live database and images with the prepared backup. The caller must restart the
     * app afterwards: open view models still point at the old (closed) database.
     */
    suspend fun applyRestore(context: Context, prepared: PreparedRestore) = withContext(Dispatchers.IO) {
        val app = context.applicationContext
        val dbFile = app.getDatabasePath(AppDatabase.NAME)
        val staged = File(dbFile.parentFile, "restore.tmp")
        File(prepared.dir, BackupArchive.DATABASE).copyTo(staged, overwrite = true)

        // Images: put the backed-up ones in place and drop any the backup does not have,
        // then point the profile at whatever now exists (paths from another install may differ).
        listOf(BackupArchive.LOGO to "logoPath", BackupArchive.SIGNATURE to "signaturePath").forEach { (name, column) ->
            val live = File(app.filesDir, name)
            val fromBackup = File(prepared.dir, name)
            if (fromBackup.exists()) fromBackup.copyTo(live, overwrite = true) else live.delete()
            SQLiteDatabase.openDatabase(staged.path, null, SQLiteDatabase.OPEN_READWRITE).use { db ->
                if (live.exists()) db.execSQL("UPDATE business_profile SET $column = ?", arrayOf(live.absolutePath))
                else db.execSQL("UPDATE business_profile SET $column = NULL")
            }
        }

        AppDatabase.closeAndReset()
        File(dbFile.path + "-wal").delete()
        File(dbFile.path + "-shm").delete()
        if (!staged.renameTo(dbFile)) { // rename is atomic; copying is the fallback
            staged.copyTo(dbFile, overwrite = true)
            staged.delete()
        }
        prepared.dir.parentFile?.deleteRecursively()
    }

    fun discard(prepared: PreparedRestore) {
        prepared.dir.parentFile?.deleteRecursively()
    }

    private fun workDir(context: Context, name: String): File =
        File(context.cacheDir, name).apply { deleteRecursively(); mkdirs() }

    private fun validateDatabase(db: File, manifest: File?): BackupInfo {
        val head = ByteArray(16)
        db.inputStream().use { it.read(head) }
        if (!head.contentEquals("SQLite format 3\u0000".toByteArray(Charsets.ISO_8859_1))) throw BackupFormatException("The backup's database is not valid")

        SQLiteDatabase.openDatabase(db.path, null, SQLiteDatabase.OPEN_READONLY).use { sql ->
            val version = sql.version
            if (version > DB_VERSION) throw BackupFormatException("This backup was made by a newer version of BillZiri. Update the app and try again.")
            sql.rawQuery("PRAGMA quick_check", null).use { c ->
                if (!c.moveToFirst() || c.getString(0) != "ok") throw BackupFormatException("The backup's database is damaged")
            }
            val tables = sql.rawQuery("SELECT name FROM sqlite_master WHERE type = 'table'", null).use { c ->
                buildSet { while (c.moveToNext()) add(c.getString(0)) }
            }
            val missing = REQUIRED_TABLES - tables
            if (missing.isNotEmpty()) throw BackupFormatException("The backup is missing data (${missing.joinToString()})")

            fun count(table: String) = sql.rawQuery("SELECT COUNT(*) FROM $table", null).use { it.moveToFirst(); it.getInt(0) }
            val createdAt = manifest?.let { runCatching { JSONObject(it.readText()).getLong("createdAt") }.getOrNull() } ?: db.lastModified()
            return BackupInfo(createdAt, count("invoice"), count("customer"), version)
        }
    }
}
