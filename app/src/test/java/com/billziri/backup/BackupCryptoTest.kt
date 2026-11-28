package com.billziri.backup

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Random

class BackupCryptoTest {
    private val iter = 1_000 // fast for tests; the real default is 200,000

    private fun encrypt(data: ByteArray, pw: String = "correct horse"): ByteArray =
        ByteArrayOutputStream().also { BackupCrypto.encrypt(ByteArrayInputStream(data), it, pw.toCharArray(), iter) }.toByteArray()

    private fun decrypt(blob: ByteArray, pw: String = "correct horse"): ByteArray =
        ByteArrayOutputStream().also { BackupCrypto.decrypt(ByteArrayInputStream(blob), it, pw.toCharArray()) }.toByteArray()

    @Test fun roundTripsSmallAndLargeAndEmptyData() {
        listOf(0, 1, 1000, 300_000).forEach { size ->
            val data = ByteArray(size).also(Random(size.toLong())::nextBytes)
            assertArrayEquals("size $size", data, decrypt(encrypt(data)))
        }
    }

    @Test fun wrongPasswordIsRejected() {
        val blob = encrypt("secret invoices".toByteArray())
        try { decrypt(blob, "wrong"); fail("should not decrypt") } catch (e: WrongPasswordException) { /* expected */ }
    }

    @Test fun tamperedCiphertextIsRejected() {
        val blob = encrypt(ByteArray(5000) { it.toByte() })
        blob[blob.size / 2] = (blob[blob.size / 2].toInt() xor 0x01).toByte()
        try { decrypt(blob); fail("should not decrypt") } catch (e: WrongPasswordException) { /* expected */ }
    }

    @Test fun tamperedHeaderIsRejected() {
        val blob = encrypt("data".toByteArray())
        blob[10] = (blob[10].toInt() xor 0x01).toByte() // inside the salt
        try { decrypt(blob); fail("should not decrypt") } catch (e: WrongPasswordException) { /* expected */ }
    }

    @Test fun truncatedFileIsRejected() {
        val blob = encrypt(ByteArray(5000) { 7 })
        try { decrypt(blob.copyOf(blob.size - 5)); fail("should not decrypt") } catch (e: WrongPasswordException) { /* expected */ }
    }

    @Test fun nonBackupFilesAreRecognised() {
        try { decrypt("hello world, definitely not a backup file".toByteArray()); fail() } catch (e: BackupFormatException) { /* expected */ }
        try { decrypt(ByteArray(3)); fail() } catch (e: BackupFormatException) { /* expected */ }
    }

    @Test fun outputDoesNotContainPlaintextAndDiffersEachTime() {
        val data = "PLAINTEXT-MARKER-PLAINTEXT-MARKER".toByteArray()
        val a = encrypt(data)
        val b = encrypt(data)
        assertFalse(String(a, Charsets.ISO_8859_1).contains("PLAINTEXT-MARKER"))
        assertFalse(a.contentEquals(b)) // fresh salt and IV
        assertTrue(a.size > data.size)
    }

    @Test fun absurdIterationCountIsRejectedBeforeAnyWork() {
        val blob = encrypt("x".toByteArray())
        // Iteration count lives right after the 5-byte magic; set it to 0x7FFFFFFF.
        blob[5] = 0x7F; blob[6] = 0xFF.toByte(); blob[7] = 0xFF.toByte(); blob[8] = 0xFF.toByte()
        try { decrypt(blob); fail() } catch (e: BackupFormatException) { /* expected */ }
    }
}

class Pbkdf2Test {
    private fun hex(b: ByteArray) = b.joinToString("") { "%02x".format(it) }

    @org.junit.Test fun matchesPublishedPbkdf2Sha256Vectors() {
        val pw = "password".toByteArray(); val salt = "salt".toByteArray()
        org.junit.Assert.assertEquals("120fb6cffcf8b32c43e7225256c4f837a86548c92ccc35480805987cb70be17b", hex(BackupCrypto.pbkdf2HmacSha256(pw, salt, 1)))
        org.junit.Assert.assertEquals("ae4d0c95af6b46d32d0adff928f06dd02a303f8ef3c251dfd6e2d85a95474c43", hex(BackupCrypto.pbkdf2HmacSha256(pw, salt, 2)))
        org.junit.Assert.assertEquals("c5e478d59288c841aa530db6845c4c8d962893a001ce4e11a4963873aa98134a", hex(BackupCrypto.pbkdf2HmacSha256(pw, salt, 4096)))
    }

    /** Backups made with the JDK/Bouncy Castle implementation must keep opening, including non-ASCII passwords. */
    @org.junit.Test fun identicalToTheBuiltInImplementation() {
        val random = java.util.Random(42)
        listOf("testpass123", "pässwörd€-日本語", "a", "x".repeat(200)).forEach { password ->
            val salt = ByteArray(16).also(random::nextBytes)
            val builtIn = javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(javax.crypto.spec.PBEKeySpec(password.toCharArray(), salt, 1_000, 256)).encoded
            org.junit.Assert.assertArrayEquals(password, builtIn, BackupCrypto.pbkdf2HmacSha256(password.toByteArray(Charsets.UTF_8), salt, 1_000))
        }
    }

    @org.junit.Test fun realisticIterationCountIsFast() {
        val t0 = System.nanoTime()
        BackupCrypto.pbkdf2HmacSha256("testpass123".toByteArray(), ByteArray(16), BackupCrypto.DEFAULT_ITERATIONS)
        val ms = (System.nanoTime() - t0) / 1_000_000
        org.junit.Assert.assertTrue("took ${ms}ms", ms < 10_000)
    }
}
