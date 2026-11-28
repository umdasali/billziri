package com.billziri.billing

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.concurrent.TimeUnit

/** True if a lifetime purchase exists, or a subscription was confirmed by Play recently enough to still be trusted. */
fun isProNow(lifetime: Boolean, subscriptionVerifiedAt: Long, now: Long, graceDays: Int): Boolean =
    lifetime || (subscriptionVerifiedAt > 0 && now - subscriptionVerifiedAt < TimeUnit.DAYS.toMillis(graceDays.toLong()))

/** How many free invoices are left this month; null when there is no limit (Pro, or limits switched off). */
fun freeInvoicesLeft(createdThisMonth: Int, isPro: Boolean, enforce: Boolean, limit: Int): Int? =
    if (isPro || !enforce) null else (limit - createdThisMonth).coerceAtLeast(0)

/**
 * Whether this phone has BillZiri Pro. Google Play is the record of who bought what; the phone keeps only
 * its last answer, so Pro keeps working offline for a grace period, and a refund or cancellation takes
 * effect the next time Play is asked.
 */
object Entitlements {
    private const val PREFS = "billziri_pro"
    private const val LIFETIME = "lifetime"
    private const val SUB_VERIFIED_AT = "sub_verified_at"
    private const val PLAN = "plan"

    var isPro by mutableStateOf(false)
        private set
    var plan by mutableStateOf("")
        private set

    /** The check every Pro feature uses: everything is allowed while [ProConfig.ENFORCE] is off. */
    val allowsPro: Boolean get() = !ProConfig.ENFORCE || isPro

    fun load(context: Context) {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        isPro = isProNow(p.getBoolean(LIFETIME, false), p.getLong(SUB_VERIFIED_AT, 0), System.currentTimeMillis(), ProConfig.GRACE_DAYS)
        plan = p.getString(PLAN, "") ?: ""
    }

    /** Records what Play just reported. [planName] is only for display ("Lifetime", "Yearly", "Monthly"). */
    fun update(context: Context, lifetime: Boolean, subscriptionActive: Boolean, planName: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(LIFETIME, lifetime)
            .putLong(SUB_VERIFIED_AT, if (subscriptionActive) System.currentTimeMillis() else 0)
            .putString(PLAN, planName)
            .apply()
        load(context)
    }
}
