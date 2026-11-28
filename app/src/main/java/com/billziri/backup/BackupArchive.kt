package com.billziri.backup

import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** The zip inside a backup. Only these four entry names exist; anything else in a file is ignored. */
object BackupArchive {
    const val MANIFEST = "manifest.json"
    const val DATABASE = "billziri.db"
    const val LOGO = "logo.png"
    const val SIGNATURE = "signature.png"
    private val ALLOWED = setOf(MANIFEST, DATABASE, LOGO, SIGNATURE)

    /** Writes [entries] (name -> file) as a zip. Does not close [out]. */
    fun pack(entries: Map<String, File>, out: OutputStream) {
        val zip = ZipOutputStream(out)
        entries.forEach { (name, file) ->
            require(name in ALLOWED) { "unexpected entry $name" }
            zip.putNextEntry(ZipEntry(name))
            file.inputStream().use { it.copyTo(zip) }
            zip.closeEntry()
        }
        zip.finish()
    }

    /**
     * Extracts the known entries into [destDir] and returns their names. Entry names are matched
     * exactly (never used as paths, so "../" tricks do nothing) and total output is capped.
     */
    fun unpack(input: InputStream, destDir: File, maxBytes: Long = 512L * 1024 * 1024): Set<String> {
        destDir.mkdirs()
        val found = linkedSetOf<String>()
        var total = 0L
        ZipInputStream(input).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (entry.isDirectory || entry.name !in ALLOWED) continue
                File(destDir, entry.name).outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val n = zip.read(buf)
                        if (n < 0) break
                        total += n
                        if (total > maxBytes) throw BackupFormatException("Backup is too large")
                        out.write(buf, 0, n)
                    }
                }
                found += entry.name
            }
        }
        return found
    }
}
