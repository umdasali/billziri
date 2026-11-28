package com.billziri.ui.subscription

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.billziri.billing.BillingManager
import com.billziri.billing.BillingState
import com.billziri.billing.Entitlements
import com.billziri.billing.PlanOffer
import com.billziri.billing.ProConfig
import com.billziri.ui.components.GradientButton
import com.billziri.ui.components.ScreenHeader
import com.billziri.ui.components.SectionLabel
import com.billziri.ui.components.SoftCard
import com.billziri.ui.components.StatusPill
import com.billziri.ui.components.SubtleButton
import com.billziri.ui.components.appBackground
import com.billziri.ui.components.screenPadding
import com.billziri.ui.theme.GradientAmber
import com.billziri.ui.theme.Spacing
import com.billziri.ui.theme.SuccessFg
import com.billziri.ui.theme.WarningFg
import com.billziri.ui.theme.billZiri

private val ProFeatures = listOf(
    "Unlimited invoices every month",
    "Reports, GST summary and CSV export",
    "Expenses and profit view",
    "Payment reminders",
    "App lock with your phone's PIN or fingerprint",
)

/**
 * Plans, prices and purchase. Prices come from Google Play; there is no server. Until the Play Console
 * products exist the plans simply read "not available yet" and nothing is locked.
 */
@Composable
fun SubscriptionScreen(onBack: () -> Unit, reason: String = "", freeLeft: Int? = null, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val billing = BillingManager.get(context)
    LaunchedEffect(Unit) { billing.start() }
    val isPro = Entitlements.isPro

    Column(modifier.fillMaxSize().appBackground().verticalScroll(rememberScrollState()).screenPadding(bottom = 24.dp)) {
        ScreenHeader("BillZiri Pro", onBack, subtitle = if (isPro) "You're on Pro" else "Free plan", brush = GradientAmber)
        Spacer(Modifier.height(20.dp))

        if (reason.isNotBlank() && !isPro) {
            SoftCard(Modifier.fillMaxWidth()) {
                Text(reason, style = MaterialTheme.typography.titleSmall, color = WarningFg)
            }
            Spacer(Modifier.height(Spacing.CardGap))
        }

        SoftCard(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (isPro) "BillZiri Pro" else "Free", Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (isPro) StatusPill(Entitlements.plan.ifBlank { "Active" }, SuccessFg.copy(alpha = 0.16f), SuccessFg)
                }
                Text(
                    when {
                        isPro -> "Thank you for supporting BillZiri."
                        freeLeft != null -> "$freeLeft of ${ProConfig.FREE_MONTHLY_INVOICES} free invoices left this month."
                        else -> "Create invoices, record payments and back up your data."
                    },
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.billZiri.textSecondary,
                )
            }
        }

        if (!isPro) {
            Spacer(Modifier.height(Spacing.CardGap))
            SectionLabel("Choose a plan")
            val ready = billing.state == BillingState.Ready && billing.offers.isNotEmpty()
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.CardGap)) {
                PlanCard("Yearly", "Best value", billing.offers[ProConfig.YEARLY_ID], ProConfig.YEARLY_ID, "per year", highlight = true)
                PlanCard("Monthly", null, billing.offers[ProConfig.MONTHLY_ID], ProConfig.MONTHLY_ID, "per month")
                PlanCard("Lifetime", "Pay once", billing.offers[ProConfig.LIFETIME_ID], ProConfig.LIFETIME_ID, "one time")
            }
            if (!ready) {
                Text(
                    when (billing.state) {
                        BillingState.Connecting, BillingState.Idle -> "Loading plans from Google Play…"
                        else -> "Pro plans aren't available on this device yet."
                    },
                    Modifier.padding(top = 10.dp).fillMaxWidth(),
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.billZiri.textMuted, textAlign = TextAlign.Center,
                )
            }
        }

        Spacer(Modifier.height(Spacing.CardGap))
        SectionLabel("What Pro includes")
        SoftCard(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ProFeatures.forEach {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Check, null, Modifier.size(18.dp), tint = SuccessFg)
                        Spacer(Modifier.width(10.dp))
                        Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        SubtleButton("Restore purchase", { billing.restore() }, Modifier.fillMaxWidth())
        billing.message?.let {
            Text(it, Modifier.padding(top = 10.dp).fillMaxWidth(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.billZiri.textSecondary, textAlign = TextAlign.Center)
        }
        if (isPro && Entitlements.plan != "Lifetime") {
            TextButton(
                { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/account/subscriptions")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) },
                Modifier.align(Alignment.CenterHorizontally),
            ) { Text("Manage or cancel in Google Play") }
        }
        Text(
            "Subscriptions renew automatically until cancelled in Google Play. Purchases belong to your Google account, so Restore brings Pro back on a new phone.",
            Modifier.padding(top = 12.dp).fillMaxWidth(),
            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.billZiri.textMuted, textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun PlanCard(title: String, badge: String?, offer: PlanOffer?, productId: String, per: String, highlight: Boolean = false) {
    val context = LocalContext.current
    val billing = BillingManager.get(context)
    SoftCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    if (badge != null) {
                        Spacer(Modifier.width(8.dp))
                        StatusPill(badge, WarningFg.copy(alpha = 0.16f), WarningFg)
                    }
                }
                Text(
                    if (offer != null) "${offer.price} $per" else "Not available yet",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = MaterialTheme.billZiri.textSecondary,
                )
            }
            Spacer(Modifier.width(12.dp))
            val activity = context as? Activity
            if (highlight) GradientButton("Choose", { activity?.let { billing.buy(it, productId) } }, Modifier.width(112.dp), enabled = offer != null, brush = GradientAmber)
            else SubtleButton("Choose", { activity?.let { billing.buy(it, productId) } }, Modifier.width(112.dp))
        }
    }
}

/** The "this needs Pro" prompt shown wherever a free user hits a limit or a locked feature. */
@Composable
fun ProPromptDialog(message: String, onUpgrade: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("BillZiri Pro") },
        text = { Text(message) },
        confirmButton = { TextButton({ onDismiss(); onUpgrade() }) { Text("See Pro plans") } },
        dismissButton = { TextButton(onDismiss) { Text("Not now") } },
    )
}
