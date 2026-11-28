package com.billziri.billing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.KeyPairGenerator
import java.security.Signature
import java.util.Base64
import java.util.concurrent.TimeUnit

class ProStatusTest {
    private val day = TimeUnit.DAYS.toMillis(1)
    private val now = 1_800_000_000_000L

    @Test fun lifetimeIsAlwaysPro() = assertTrue(isProNow(true, 0, now, 7))

    @Test fun subscriptionIsTrustedForTheGracePeriodOnly() {
        assertTrue(isProNow(false, now - 3 * day, now, 7))
        assertFalse(isProNow(false, now - 8 * day, now, 7))
    }

    @Test fun nothingBoughtMeansFree() {
        assertFalse(isProNow(false, 0, now, 7))
    }

    @Test fun freeLeftCountsDownAndNeverGoesNegative() {
        assertEquals(10, freeInvoicesLeft(0, false, true, 10))
        assertEquals(3, freeInvoicesLeft(7, false, true, 10))
        assertEquals(0, freeInvoicesLeft(10, false, true, 10))
        assertEquals(0, freeInvoicesLeft(25, false, true, 10))
    }

    @Test fun proOrSwitchedOffMeansNoLimit() {
        assertNull(freeInvoicesLeft(99, true, true, 10))
        assertNull(freeInvoicesLeft(99, false, false, 10))
    }

    @Test fun signatureCheckAcceptsGooglesSignatureAndRejectsTampering() {
        val pair = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
        val publicKey = Base64.getEncoder().encodeToString(pair.public.encoded)
        val data = """{"orderId":"GPA.1","productId":"pro_lifetime"}"""
        val sig = Signature.getInstance("SHA1withRSA").run {
            initSign(pair.private); update(data.toByteArray()); Base64.getEncoder().encodeToString(sign())
        }
        assertTrue(PurchaseVerifier.verify(publicKey, data, sig))
        assertFalse(PurchaseVerifier.verify(publicKey, data.replace("pro_lifetime", "pro_free"), sig))
        assertFalse(PurchaseVerifier.verify(publicKey, data, ""))
        assertTrue("no key configured: check is off", PurchaseVerifier.verify("", data, ""))
    }
}
