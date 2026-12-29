package com.billziri.ui.onboarding

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.billziri.ui.theme.BrandIndigo
import com.billziri.ui.theme.GradientAmber
import com.billziri.ui.theme.GradientGreen
import com.billziri.ui.theme.GradientPrimary
import com.billziri.ui.theme.GradientPurple
import kotlinx.coroutines.launch

/** Remembers whether the welcome tour has been shown, and shows it to new installs only (not to people updating). */
object OnboardingState {
    private const val PREFS = "billziri_onboarding"
    private const val KEY = "seen"

    fun shouldShow(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY, false)) return false
        val info = runCatching { context.packageManager.getPackageInfo(context.packageName, 0) }.getOrNull()
        // An update keeps firstInstallTime but moves lastUpdateTime; someone who already uses the app doesn't need a tour.
        val freshInstall = info != null && info.firstInstallTime == info.lastUpdateTime
        if (!freshInstall) prefs.edit().putBoolean(KEY, true).apply()
        return freshInstall
    }

    fun markSeen(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY, true).apply()
    }
}

private class Page(val icon: ImageVector, val brush: Brush, val title: String, val body: String)

private val pages = listOf(
    Page(Icons.Default.Add, GradientPrimary, "GST invoices in seconds",
        "Add your customer and items. CGST, SGST or IGST is worked out for you, with the right round-off and total."),
    Page(Icons.Default.Share, GradientPurple, "Share a professional PDF",
        "Send invoices on WhatsApp, email or print them. Your logo, bank details and UPI are included."),
    Page(Icons.Default.Notifications, GradientAmber, "Know who owes you",
        "Record payments, see what is overdue and send polite reminders, so money doesn't slip through."),
    Page(Icons.Default.Lock, GradientGreen, "Private and works offline",
        "Everything stays on your phone, with no account and no sign-up. Back it up with a password whenever you like."),
)

/** A short welcome tour: swipe through or skip. [onFinish] runs once, on Skip or on the last page's button. */
@Composable
fun OnboardingScreen(onFinish: () -> Unit, modifier: Modifier = Modifier) {
    val pager = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    val last = pager.currentPage == pages.lastIndex
    BackHandler(enabled = pager.currentPage > 0) { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 12.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            if (!last) Text(
                "Skip", Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onFinish).padding(horizontal = 14.dp, vertical = 10.dp),
                style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary,
            )
        }
        HorizontalPager(pager, Modifier.weight(1f)) { i ->
            val page = pages[i]
            Column(
                Modifier.fillMaxSize().padding(horizontal = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
            ) {
                Box(Modifier.size(132.dp).clip(RoundedCornerShape(36.dp)).background(page.brush), contentAlignment = Alignment.Center) {
                    Icon(page.icon, null, Modifier.size(64.dp), tint = Color.White)
                }
                Spacer(Modifier.height(36.dp))
                Text(page.title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                Text(page.body, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalArrangement = Arrangement.Center) {
            repeat(pages.size) { i ->
                val on = i == pager.currentPage
                Box(
                    Modifier.padding(horizontal = 4.dp).size(width = if (on) 24.dp else 8.dp, height = 8.dp)
                        .clip(CircleShape).background(if (on) BrandIndigo else MaterialTheme.colorScheme.outlineVariant),
                )
            }
        }
        Box(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 24.dp).height(56.dp)
                .clip(RoundedCornerShape(16.dp)).background(GradientPrimary)
                .clickable { if (last) onFinish() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
            contentAlignment = Alignment.Center,
        ) {
            Text(if (last) "Get started" else "Next", style = MaterialTheme.typography.titleMedium, color = Color.White)
        }
    }
}
