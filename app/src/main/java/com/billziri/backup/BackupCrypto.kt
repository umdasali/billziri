package com.billziri.backup

import java.io.DataInputStream
import java.io.EOFException
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.CharBuffer
import java.security.GeneralSecurityException
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.CipherInputStream
import javax.crypto.CipherOutputStream
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

class BackupFormatException(message: String) : IOException(message)

/** Wrong password, or the file was modified or cut short (AES-GCM cannot tell these apart). */
class WrongPasswordException : IOException("Wrong password, or the backup file is damaged")

/**
 * Password-based file encryption: PBKDF2-HMAC-SHA256 derives an AES-256 key, AES-GCM encrypts and
 * authenticates. Layout: "BZBK1" | iterations (int) | salt (16) | iv (12) | ciphertext+tag.
 * The header is bound to the ciphertext as additional authenticated data, so editing it fails decryption.
 */
object BackupCrypto {
    private val MAGIC = "BZBK1".toByteArray(Charsets.US_ASCII)
    const val DEFAULT_ITERATIONS = 200_000
    private const val SALT_LEN = 16
    private const val IV_LEN = 12
    private const val TAG_BITS = 128
    private const val MIN_ITERATIONS = 1_000
    private const val MAX_ITERATIONS = 5_000_000 // a crafted file must not be able to hang the phone

    /** Encrypts [input] to [output] and closes [output]. The password array is wiped afterwards. */
    fun encrypt(input: InputStream, output: OutputStream, password: CharArray, iterations: Int = DEFAULT_ITERATIONS) {
        require(iterations in MIN_ITERATIONS..MAX_ITERATIONS) { "iterations out of range" }
        val random = SecureRandom()
        val salt = ByteArray(SALT_LEN).also(random::nextBytes)
        val iv = ByteArray(IV_LEN).also(random::nextBytes)
        val header = ByteBuffer.allocate(MAGIC.size + 4 + SALT_LEN + IV_LEN)
            .put(MAGIC).putInt(iterations).put(salt).put(iv).array()
        try {
            val cipher = cipher(Cipher.ENCRYPT_MODE, deriveKey(password, salt, iterations), iv, header)
            output.write(header)
            CipherOutputStream(output, cipher).use { input.copyTo(it) }
        } finally {
            password.fill('\u0000')
        }
    }

    /** Decrypts [input] to [output]. Throws [BackupFormatException] or [WrongPasswordException]. */
    fun decrypt(input: InputStream, output: OutputStream, password: CharArray) {
        try {
            val data = DataInputStream(input)
            val header = ByteArray(MAGIC.size + 4 + SALT_LEN + IV_LEN)
            try {
                data.readFully(header)
            } catch (e: EOFException) {
                throw BackupFormatException("This is not a BillZiri backup")
            }
            val buf = ByteBuffer.wrap(header)
            val magic = ByteArray(MAGIC.size).also(buf::get)
            if (!magic.contentEquals(MAGIC)) throw BackupFormatException("This is not a BillZiri backup")
            val iterations = buf.getInt()
            if (iterations !in MIN_ITERATIONS..MAX_ITERATIONS) throw BackupFormatException("Unsupported or corrupt backup")
            val salt = ByteArray(SALT_LEN).also(buf::get)
            val iv = ByteArray(IV_LEN).also(buf::get)

            val cipher = cipher(Cipher.DECRYPT_MODE, deriveKey(password, salt, iterations), iv, header)
            try {
                CipherInputStream(data, cipher).use { it.copyTo(output) }
            } catch (e: IOException) {
                if (e.cause is GeneralSecurityException) throw WrongPasswordException()
                throw e
            } catch (e: GeneralSecurityException) {
                throw WrongPasswordException()
            }
        } finally {
            password.fill('\u0000')
        }
    }

    private fun deriveKey(password: CharArray, salt: ByteArray, iterations: Int): SecretKeySpec {
        val buf = Charsets.UTF_8.encode(CharBuffer.wrap(password))
        val pw = ByteArray(buf.remaining()).also { buf.get(it) }
        try {
            require(pw.isNotEmpty()) { "password must not be empty" }
            return SecretKeySpec(pbkdf2HmacSha256(pw, salt, iterations), "AES")
        } finally {
            pw.fill(0)
            if (buf.hasArray()) buf.array().fill(0)
        }
    }

    /**
     * PBKDF2-HMAC-SHA256 (RFC 8018), one 32-byte block. Same output as the JDK's
     * "PBKDF2WithHmacSHA256", but built on [Mac] because on Android that is backed by native code
     * while the built-in PBKDF2 is pure Java and takes minutes for 200,000 rounds on slow hardware.
     */
    internal fun pbkdf2HmacSha256(password: ByteArray, salt: ByteArray, iterations: Int): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(password, "HmacSHA256"))
        mac.update(salt)
        mac.update(byteArrayOf(0, 0, 0, 1)) // block index 1, big-endian
        var u = mac.doFinal()
        val t = u.copyOf()
        for (round in 1 until iterations) {
            u = mac.doFinal(u)
            for (i in t.indices) t[i] = (t[i].toInt() xor u[i].toInt()).toByte()
        }
        return t
    }

    private fun cipher(mode: Int, key: SecretKeySpec, iv: ByteArray, aad: ByteArray): Cipher =
        Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(mode, key, GCMParameterSpec(TAG_BITS, iv))
            updateAAD(aad)
        }
}
