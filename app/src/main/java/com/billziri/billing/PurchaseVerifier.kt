package com.billziri.billing

import java.util.Base64
import java.security.KeyFactory
import java.security.Signature
import java.security.spec.X509EncodedKeySpec

/** Checks that purchase data really was signed by Google Play with your app's key. */
object PurchaseVerifier {
    /** True when the signature matches, or when no key is configured (verification is then off). */
    fun verify(base64PublicKey: String, signedData: String, signature: String): Boolean {
        if (base64PublicKey.isBlank()) return true
        if (signedData.isEmpty() || signature.isEmpty()) return false
        return try {
            val key = KeyFactory.getInstance("RSA").generatePublic(X509EncodedKeySpec(Base64.getMimeDecoder().decode(base64PublicKey)))
            Signature.getInstance("SHA1withRSA").run {
                initVerify(key)
                update(signedData.toByteArray())
                verify(Base64.getMimeDecoder().decode(signature))
            }
        } catch (e: Exception) {
            false
        }
    }
}
