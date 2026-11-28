package com.billziri.billing

import android.app.Activity
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.acknowledgePurchase
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** What the Subscriptions screen shows for one plan, taken from Play so the price is right in every country. */
data class PlanOffer(val id: String, val price: String, val details: ProductDetails)

enum class BillingState { Idle, Connecting, Ready, Unavailable }

/**
 * Talks to Google Play Billing. There is no server: Play is the record of purchases, tied to the person's
 * Google account, so "Restore purchase" is just asking Play again.
 */
class BillingManager private constructor(context: Context) : PurchasesUpdatedListener {
    private val app = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    var state by mutableStateOf(BillingState.Idle)
        private set
    var offers by mutableStateOf<Map<String, PlanOffer>>(emptyMap())
        private set
    /** A short note for the screen: a pending payment, a failed purchase, a restore result. */
    var message by mutableStateOf<String?>(null)

    private val client: BillingClient = BillingClient.newBuilder(app)
        .setListener(this)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .build()

    /** Connects (if not already) and refreshes both the plans and the purchases. Safe to call repeatedly. */
    fun start() {
        if (client.isReady) {
            scope.launch { loadOffers(); refreshPurchases() }
            return
        }
        if (state == BillingState.Connecting) return
        state = BillingState.Connecting
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    state = BillingState.Ready
                    scope.launch { loadOffers(); refreshPurchases() }
                } else {
                    state = BillingState.Unavailable
                }
            }

            override fun onBillingServiceDisconnected() {
                state = BillingState.Idle
            }
        })
    }

    /** Asks Play what this Google account owns; the answer replaces whatever the phone had remembered. */
    fun restore() {
        message = null
        if (!client.isReady) { start(); return }
        scope.launch {
            refreshPurchases()
            message = if (Entitlements.isPro) "Pro restored" else "No Pro purchase found for this Google account"
        }
    }

    fun buy(activity: Activity, productId: String) {
        val offer = offers[productId] ?: run { message = "That plan isn't available right now"; return }
        val productParams = BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(offer.details).apply {
            offer.details.subscriptionOfferDetails?.firstOrNull()?.offerToken?.let { setOfferToken(it) }
        }.build()
        val result = client.launchBillingFlow(activity, BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(productParams)).build())
        if (result.responseCode != BillingClient.BillingResponseCode.OK) message = "Couldn't start the purchase"
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> scope.launch { refreshPurchases() }
            BillingClient.BillingResponseCode.USER_CANCELED -> Unit
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> scope.launch { refreshPurchases() }
            else -> message = "The purchase didn't go through"
        }
    }

    private suspend fun loadOffers() {
        val found = mutableMapOf<String, PlanOffer>()
        suspend fun query(type: String, ids: List<String>) {
            val params = QueryProductDetailsParams.newBuilder()
                .setProductList(ids.map { QueryProductDetailsParams.Product.newBuilder().setProductId(it).setProductType(type).build() })
                .build()
            val response = client.queryProductDetails(params)
            if (response.billingResult.responseCode != BillingClient.BillingResponseCode.OK) return
            response.productDetailsList.orEmpty().forEach { d ->
                val price = if (type == BillingClient.ProductType.SUBS) {
                    d.subscriptionOfferDetails?.firstOrNull()?.pricingPhases?.pricingPhaseList?.lastOrNull()?.formattedPrice
                } else d.oneTimePurchaseOfferDetails?.formattedPrice
                if (price != null) found[d.productId] = PlanOffer(d.productId, price, d)
            }
        }
        query(BillingClient.ProductType.SUBS, listOf(ProConfig.MONTHLY_ID, ProConfig.YEARLY_ID))
        query(BillingClient.ProductType.INAPP, listOf(ProConfig.LIFETIME_ID))
        offers = found
    }

    private suspend fun refreshPurchases() {
        val subs = client.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build())
        val inapp = client.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build())
        // If Play couldn't answer, keep what the phone already believes rather than taking Pro away.
        if (subs.billingResult.responseCode != BillingClient.BillingResponseCode.OK ||
            inapp.billingResult.responseCode != BillingClient.BillingResponseCode.OK
        ) return

        var lifetime = false
        var subscription = false
        var plan = ""
        for (p in subs.purchasesList + inapp.purchasesList) {
            if (!PurchaseVerifier.verify(ProConfig.PLAY_PUBLIC_KEY, p.originalJson, p.signature)) continue
            if (p.purchaseState == Purchase.PurchaseState.PENDING) { message = "Your payment is pending. Pro turns on once it clears."; continue }
            if (p.purchaseState != Purchase.PurchaseState.PURCHASED) continue
            // Unacknowledged purchases are refunded by Play after three days, so confirm each one.
            if (!p.isAcknowledged) client.acknowledgePurchase(AcknowledgePurchaseParams.newBuilder().setPurchaseToken(p.purchaseToken).build())
            when {
                ProConfig.LIFETIME_ID in p.products -> { lifetime = true; plan = "Lifetime" }
                ProConfig.YEARLY_ID in p.products -> { subscription = true; if (plan != "Lifetime") plan = "Yearly" }
                ProConfig.MONTHLY_ID in p.products -> { subscription = true; if (plan.isEmpty()) plan = "Monthly" }
            }
        }
        Entitlements.update(app, lifetime, subscription, plan)
    }

    companion object {
        @Volatile private var instance: BillingManager? = null
        fun get(context: Context): BillingManager =
            instance ?: synchronized(this) { instance ?: BillingManager(context).also { instance = it } }
    }
}
