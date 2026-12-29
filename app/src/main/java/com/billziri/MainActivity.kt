package com.billziri

import android.content.Intent
import android.os.Bundle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import com.billziri.ui.shell.AppShell
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import android.view.WindowManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.billziri.security.AppLock
import com.billziri.ui.lock.LockScreen
import com.billziri.ui.theme.BillZiriTheme
import com.billziri.ui.theme.ThemeMode
import com.billziri.ui.theme.ThemeSettings

class MainActivity : ComponentActivity() {
    // Bumped each time the overdue notification is tapped, so a running app can react to it.
    private var overdueRequest by mutableIntStateOf(0)

    companion object {
        const val EXTRA_OPEN_OVERDUE = "open_overdue"
    }

    override fun onStart() {
        super.onStart()
        AppLock.onStarted()
    }

    override fun onStop() {
        AppLock.onStopped()
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(EXTRA_OPEN_OVERDUE, false)) overdueRequest++
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        if (intent.getBooleanExtra(EXTRA_OPEN_OVERDUE, false)) overdueRequest++
        // Alarms don't survive a force-stop, so re-arm the daily reminder whenever the app opens.
        com.billziri.notify.OverdueScheduler.ensureScheduled(applicationContext)
        ThemeSettings.load(applicationContext)
        AppLock.load(applicationContext)
        com.billziri.billing.Entitlements.load(applicationContext)
        // Ask Play what this account owns (quietly; a phone without Play just keeps what it knew).
        com.billziri.billing.BillingManager.get(applicationContext).start()
        setContent {
            val dark = when (ThemeSettings.mode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            // System-bar icons must contrast with whichever canvas is showing, including when the app overrides the system theme.
            SideEffect {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = !dark
            }
            // While locked (or lock is on) hide the app from screenshots and the recent-apps preview.
            SideEffect {
                if (AppLock.enabled) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
            BillZiriTheme(darkTheme = dark) {
                // The app stays composed underneath, so unlocking returns to exactly where the person was.
                var showTour by androidx.compose.runtime.remember {
                    androidx.compose.runtime.mutableStateOf(com.billziri.ui.onboarding.OnboardingState.shouldShow(applicationContext))
                }
                Box(Modifier.fillMaxSize()) {
                    AppShell(overdueRequest)
                    if (showTour) com.billziri.ui.onboarding.OnboardingScreen({
                        com.billziri.ui.onboarding.OnboardingState.markSeen(applicationContext)
                        showTour = false
                    })
                    if (AppLock.locked) LockScreen()
                }
            }
        }
    }
}
