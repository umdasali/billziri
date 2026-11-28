package com.billziri.billing

/** Everything about the Pro plan that you may need to change lives here. */
object ProConfig {
    /**
     * Turn this on once the three products below exist in Play Console. While it is off nothing is locked,
     * so there is never a limit that people cannot pay to remove.
     */
    const val ENFORCE = false

    /** Invoices a free user can create per calendar month. Editing existing invoices is never limited. */
    const val FREE_MONTHLY_INVOICES = 10

    /** How long a subscription is trusted without Play confirming it again (e.g. while the phone is offline). */
    const val GRACE_DAYS = 7

    // Product IDs, exactly as created in Play Console (Monetize > Subscriptions / In-app products).
    const val MONTHLY_ID = "pro_monthly"
    const val YEARLY_ID = "pro_yearly"
    const val LIFETIME_ID = "pro_lifetime"

    /**
     * Base64 licensing key from Play Console (Monetize > Monetization setup). When set, every purchase's
     * signature is checked on the phone, which blocks the simple fake-purchase tricks. Blank skips the check.
     */
    const val PLAY_PUBLIC_KEY = ""
}
