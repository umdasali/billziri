package com.billziri.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PhoneNumberTest {
    @Test fun tenDigitsGetIndianCode() = assertEquals("919876543210", internationalPhone("98765 43210"))
    @Test fun leadingZeroIsDropped() = assertEquals("919876543210", internationalPhone("09876543210"))
    @Test fun plusNumbersKeepTheirCode() = assertEquals("14155550123", internationalPhone("+1 (415) 555-0123"))
    @Test fun alreadyInternationalDigitsPass() = assertEquals("919876543210", internationalPhone("919876543210"))
    @Test fun tooShortOrEmptyIsNull() {
        assertNull(internationalPhone(""))
        assertNull(internationalPhone("12345"))
    }
}
