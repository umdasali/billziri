package com.billziri.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GstinTest {
    @Test fun acceptsValidGstin() {
        assertTrue(Gstin.isValid("27AAPFU0939F1ZV"))
    }

    @Test fun rejectsBadChecksumFormatAndState() {
        assertFalse(Gstin.isValid("27AAPFU0939F1ZW")) // wrong check char
        assertFalse(Gstin.isValid("27AAPFU0939F1Z")) // too short
        assertFalse(Gstin.isValid("27aapfu0939f1zv")) // lowercase
        assertFalse(Gstin.isValid("00AAPFU0939F1ZV")) // unknown state
        assertFalse(Gstin.isValid(""))
    }

    @Test fun checkCharMatchesKnownExample() {
        assertEquals('V', Gstin.checkChar("27AAPFU0939F1Z"))
    }

    @Test fun stateLookup() {
        assertEquals("Maharashtra", GstStates.name("27"))
        assertEquals(null, GstStates.name("25"))
    }
}
