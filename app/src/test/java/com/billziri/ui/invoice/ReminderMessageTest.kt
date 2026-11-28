package com.billziri.ui.invoice

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ReminderMessageTest {
    private val today = LocalDate.of(2026, 11, 26)
    private fun msg(due: String, balance: Long = 236000, paid: Long = 0, upi: String = "", biz: String = "Ninja Corp") =
        ReminderMessage.build("Acme", "INV-2627-0002", LocalDate.parse(due), balance, paid, today, biz, upi)

    @Test fun overdueSaysHowManyDays() {
        val m = msg("2026-11-21")
        assertTrue(m, m.contains("was due on 21 Nov 2026 and is now 5 days overdue"))
        assertTrue(m, m.contains("₹2,360"))
        assertTrue(m, m.endsWith("Thank you,\nNinja Corp"))
    }

    @Test fun oneDayOverdueIsSingular() = assertTrue(msg("2026-11-25").contains("1 day overdue"))

    @Test fun dueTodayAndUpcoming() {
        assertTrue(msg("2026-11-26").contains("is due today"))
        val upcoming = msg("2026-11-29")
        assertTrue(upcoming, upcoming.contains("is due on 29 Nov 2026, 3 days from now"))
        assertTrue(upcoming, upcoming.contains("by the due date"))
    }

    @Test fun partialPaymentMentionsBalanceAndReceived() {
        val m = msg("2026-11-21", balance = 136000, paid = 100000)
        assertTrue(m, m.contains("balance of ₹1,360 (₹1,000 already received)"))
    }

    @Test fun upiAppearsOnlyWhenSet() {
        assertTrue(msg("2026-11-21", upi = "ninja@upi").contains("UPI to ninja@upi"))
        assertFalse(msg("2026-11-21").contains("UPI"))
    }

    @Test fun missingBusinessNameStillEndsCleanly() = assertTrue(msg("2026-11-21", biz = "").endsWith("Thank you."))
}
