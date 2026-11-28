package com.billziri.backup

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class BackupArchiveTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun file(name: String, content: ByteArray) = File(tmp.root, "src-$name").also { it.writeBytes(content) }

    @Test fun packAndUnpackRoundTrip() {
        val db = ByteArray(10_000) { (it * 31).toByte() }
        val logo = byteArrayOf(1, 2, 3)
        val out = ByteArrayOutputStream()
        BackupArchive.pack(
            mapOf(BackupArchive.DATABASE to file("db", db), BackupArchive.LOGO to file("logo", logo), BackupArchive.MANIFEST to file("m", "{}".toByteArray())),
            out,
        )
        val dest = File(tmp.root, "out")
        val names = BackupArchive.unpack(ByteArrayInputStream(out.toByteArray()), dest)
        assertEquals(setOf(BackupArchive.DATABASE, BackupArchive.LOGO, BackupArchive.MANIFEST), names)
        assertArrayEquals(db, File(dest, BackupArchive.DATABASE).readBytes())
        assertArrayEquals(logo, File(dest, BackupArchive.LOGO).readBytes())
        assertFalse(File(dest, BackupArchive.SIGNATURE).exists())
    }

    @Test fun unknownAndPathTraversalEntriesAreIgnored() {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { z ->
            listOf("../evil.txt", "sub/dir/x.db", "billziri.db").forEach { name ->
                z.putNextEntry(ZipEntry(name)); z.write("data".toByteArray()); z.closeEntry()
            }
        }
        val dest = File(tmp.root, "out2")
        val names = BackupArchive.unpack(ByteArrayInputStream(out.toByteArray()), dest)
        assertEquals(setOf("billziri.db"), names)
        assertFalse(File(tmp.root, "evil.txt").exists())
        assertFalse(File(dest, "evil.txt").exists())
        assertEquals(listOf("billziri.db"), dest.list()!!.toList())
    }

    @Test fun oversizedArchiveIsRejected() {
        val out = ByteArrayOutputStream()
        BackupArchive.pack(mapOf(BackupArchive.DATABASE to file("big", ByteArray(5000))), out)
        try {
            BackupArchive.unpack(ByteArrayInputStream(out.toByteArray()), File(tmp.root, "out3"), maxBytes = 1000)
            fail("should be rejected")
        } catch (e: BackupFormatException) { /* expected */ }
    }

    @Test(expected = IllegalArgumentException::class)
    fun packRejectsUnknownEntryNames() {
        BackupArchive.pack(mapOf("secrets.txt" to file("s", byteArrayOf(1))), ByteArrayOutputStream())
    }
}
