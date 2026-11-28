package com.billziri.security

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Optional app lock that reuses the phone's own screen lock (PIN, pattern, password or fingerprint), so
 * BillZiri stores no secret of its own. The app locks when it starts and when it has been in the
 * background for more than [GRACE_MS]; the grace period keeps a quick app switch from nagging.
 */
object AppLock {
    private const val PREFS = "billziri_prefs"
    private const val KEY = "app_lock"
    private const val GRACE_MS = 30_000L

    var enabled by mutableStateOf(false)
        private set
    var locked by mutableStateOf(false)
        private set

    private var loaded = false
    private var backgroundedAt = 0L

    /** True while the system's lock screen is showing, so leaving our app for it doesn't count as leaving. */
    var authenticating = false

    /** Reads the setting once per process; a rotation (new Activity, same process) must not re-lock. */
    fun load(context: Context) {
        if (loaded) return
        loaded = true
        enabled = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY, false)
        locked = enabled
    }

    fun setEnabled(context: Context, value: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY, value).apply()
        enabled = value
        locked = false
    }

    fun unlock() { locked = false }

    fun onStopped() {
        if (enabled && !authenticating) backgroundedAt = System.currentTimeMillis()
    }

    fun onStarted() {
        if (enabled && !authenticating && backgroundedAt > 0 && System.currentTimeMillis() - backgroundedAt > GRACE_MS) locked = true
        backgroundedAt = 0
    }

    /** Whether the phone has a screen lock we can ask for; without one there is nothing to check against. */
    fun isDeviceSecure(context: Context): Boolean =
        (context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager).isDeviceSecure

    /** The system screen that asks for the phone's PIN, pattern, password or fingerprint. */
    fun authIntent(context: Context, title: String = "Unlock BillZiri"): Intent? =
        @Suppress("DEPRECATION")
        (context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager)
            .createConfirmDeviceCredentialIntent(title, "Use your phone's screen lock")
}
