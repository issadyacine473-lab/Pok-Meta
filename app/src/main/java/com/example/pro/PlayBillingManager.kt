package com.example.pro

import android.app.Activity
import android.content.Context
import android.util.Log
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

/**
 * Production Google Play Billing client managing real `pokemeta_pro` subscriptions
 * (`monthly` and `yearly` base plans), dynamic localized pricing, purchase acknowledgement,
 * and cross-device purchase restoration.
 */
class PlayBillingManager(
    context: Context,
    private val onFeedback: (String) -> Unit = {}
) : PurchasesUpdatedListener {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _dynamicPrices = MutableStateFlow(
        mapOf(
            BillingPlan.MONTHLY to BillingPlan.MONTHLY.fallbackPriceFr,
            BillingPlan.YEARLY to BillingPlan.YEARLY.fallbackPriceFr
        )
    )
    val dynamicPrices: StateFlow<Map<BillingPlan, String>> = _dynamicPrices.asStateFlow()

    private val _playEntitlement = MutableStateFlow(ServerEntitlementSnapshot())
    val playEntitlement: StateFlow<ServerEntitlementSnapshot> = _playEntitlement.asStateFlow()

    @Volatile
    private var cachedProductDetails: ProductDetails? = null

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .enablePrepaidPlans()
                .build()
        )
        .build()

    fun start() {
        scope.launch {
            if (ensureConnected()) {
                refreshCatalogAndPurchases()
            }
        }
    }

    private suspend fun ensureConnected(): Boolean {
        if (billingClient.isReady) return true
        return suspendCancellableCoroutine { cont ->
            try {
                billingClient.startConnection(object : BillingClientStateListener {
                    override fun onBillingSetupFinished(result: BillingResult) {
                        if (cont.isActive) {
                            cont.resume(result.responseCode == BillingClient.BillingResponseCode.OK)
                        }
                    }

                    override fun onBillingServiceDisconnected() {
                        if (cont.isActive) {
                            cont.resume(false)
                        }
                    }
                })
            } catch (e: Exception) {
                Log.w(TAG, "Play Billing connection failed", e)
                if (cont.isActive) cont.resume(false)
            }
        }
    }

    suspend fun refreshCatalogAndPurchases() {
        try {
            if (!ensureConnected()) return
            queryCatalogDetails()
            queryActiveSubscriptions()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Play Billing refresh skipped", e)
        }
    }

    private suspend fun queryCatalogDetails() {
        val productList = listOf(
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(PlayBillingConfig.PRODUCT_ID)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        )
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        val result = withContext(Dispatchers.IO) {
            billingClient.queryProductDetails(params)
        }
        if (result.billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
            return
        }
        val details = result.productDetailsList?.firstOrNull { it.productId == PlayBillingConfig.PRODUCT_ID }
            ?: return
        cachedProductDetails = details

        val updatedPrices = _dynamicPrices.value.toMutableMap()
        details.subscriptionOfferDetails.orEmpty().forEach { offer ->
            val phase = offer.pricingPhases.pricingPhaseList.lastOrNull() ?: return@forEach
            val formatted = phase.formattedPrice
            when (offer.basePlanId) {
                PlayBillingConfig.MONTHLY_BASE_PLAN_ID -> updatedPrices[BillingPlan.MONTHLY] = "$formatted/mois"
                PlayBillingConfig.YEARLY_BASE_PLAN_ID -> updatedPrices[BillingPlan.YEARLY] = "$formatted/an"
            }
        }
        _dynamicPrices.value = updatedPrices
    }

    private suspend fun queryActiveSubscriptions(): Boolean {
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        val result = withContext(Dispatchers.IO) {
            billingClient.queryPurchasesAsync(params)
        }
        if (result.billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
            return false
        }
        val activePurchase = result.purchasesList.firstOrNull { purchase ->
            purchase.products.contains(PlayBillingConfig.PRODUCT_ID) &&
                purchase.purchaseState == Purchase.PurchaseState.PURCHASED
        }
        if (activePurchase != null) {
            acknowledgeIfNeeded(activePurchase)
            _playEntitlement.value = ServerEntitlementSnapshot(
                isPro = true,
                planId = inferPlanId(activePurchase),
                status = if (activePurchase.isAutoRenewing) SubscriptionStatus.ACTIVE else SubscriptionStatus.CANCELLED_ACTIVE,
                expiresAtEpochMs = null,
                source = "google_play",
                syncedAtEpochMs = System.currentTimeMillis()
            )
            return true
        } else {
            _playEntitlement.value = ServerEntitlementSnapshot(
                isPro = false,
                planId = null,
                status = SubscriptionStatus.FREE,
                source = "google_play",
                syncedAtEpochMs = System.currentTimeMillis()
            )
            return false
        }
    }

    suspend fun launchSubscriptionPurchase(activity: Activity, plan: BillingPlan): BillingActionResult {
        if (!ensureConnected()) {
            return BillingActionResult(
                handled = false,
                messageFr = "Google Play est indisponible sur cet appareil. Vérifie ta connexion puis réessaie."
            )
        }
        if (cachedProductDetails == null) {
            queryCatalogDetails()
        }
        val details = cachedProductDetails
            ?: return BillingActionResult(
                handled = false,
                messageFr = "L'offre PokéMeta Pro n'est pas encore accessible depuis Google Play sur cet appareil."
            )

        val basePlanId = when (plan) {
            BillingPlan.MONTHLY -> PlayBillingConfig.MONTHLY_BASE_PLAN_ID
            BillingPlan.YEARLY -> PlayBillingConfig.YEARLY_BASE_PLAN_ID
        }
        val offer = details.subscriptionOfferDetails
            ?.firstOrNull { it.basePlanId == basePlanId }
            ?: details.subscriptionOfferDetails?.firstOrNull()
            ?: return BillingActionResult(
                handled = false,
                messageFr = "Forfait ${plan.titleFr} indisponible sur Google Play pour le moment."
            )

        val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
            .setOfferToken(offer.offerToken)
            .build()
        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParams))
            .build()

        val billingResult = billingClient.launchBillingFlow(activity, flowParams)
        return when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> BillingActionResult(
                handled = true,
                messageFr = "Ouverture du paiement sécurisé Google Play…"
            )
            BillingClient.BillingResponseCode.USER_CANCELED -> BillingActionResult(
                handled = false,
                messageFr = "Paiement annulé."
            )
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                queryActiveSubscriptions()
                BillingActionResult(
                    handled = true,
                    messageFr = "Ton abonnement PokéMeta Pro est déjà actif sur ce compte Google Play."
                )
            }
            else -> BillingActionResult(
                handled = false,
                messageFr = "Impossible de lancer l'abonnement Google Play (code ${billingResult.responseCode})."
            )
        }
    }

    suspend fun restorePurchases(currentServerSnapshot: ServerEntitlementSnapshot): BillingActionResult {
        val connected = ensureConnected()
        val foundInPlay = if (connected) queryActiveSubscriptions() else false
        return when {
            foundInPlay || currentServerSnapshot.isPro -> BillingActionResult(
                handled = true,
                messageFr = "Abonnement PokéMeta Pro restauré avec succès."
            )
            !connected -> BillingActionResult(
                handled = false,
                messageFr = "Connexion à Google Play impossible pour vérifier tes achats."
            )
            else -> BillingActionResult(
                handled = false,
                messageFr = "Aucun abonnement PokéMeta Pro actif trouvé sur ce compte Google Play."
            )
        }
    }

    override fun onPurchasesUpdated(billingResult: BillingResult, purchases: MutableList<Purchase>?) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                val list = purchases.orEmpty()
                scope.launch {
                    var activated = false
                    for (purchase in list) {
                        if (purchase.products.contains(PlayBillingConfig.PRODUCT_ID)) {
                            when (purchase.purchaseState) {
                                Purchase.PurchaseState.PURCHASED -> {
                                    acknowledgeIfNeeded(purchase)
                                    _playEntitlement.value = ServerEntitlementSnapshot(
                                        isPro = true,
                                        planId = inferPlanId(purchase),
                                        status = if (purchase.isAutoRenewing) SubscriptionStatus.ACTIVE else SubscriptionStatus.CANCELLED_ACTIVE,
                                        source = "google_play",
                                        syncedAtEpochMs = System.currentTimeMillis()
                                    )
                                    activated = true
                                }
                                Purchase.PurchaseState.PENDING -> {
                                    onFeedback("Paiement en attente de validation par Google Play.")
                                }
                            }
                        }
                    }
                    if (activated) {
                        onFeedback("PokéMeta Pro est maintenant actif. Merci !")
                    }
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                onFeedback("Abonnement annulé.")
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                scope.launch {
                    queryActiveSubscriptions()
                    onFeedback("Abonnement PokéMeta Pro déjà actif.")
                }
            }
            else -> {
                Log.w(TAG, "onPurchasesUpdated error ${billingResult.responseCode}: ${billingResult.debugMessage}")
                onFeedback("Erreur Google Play Billing (code ${billingResult.responseCode}).")
            }
        }
    }

    private suspend fun acknowledgeIfNeeded(purchase: Purchase) {
        if (purchase.isAcknowledged) return
        val params = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()
        val result = withContext(Dispatchers.IO) {
            billingClient.acknowledgePurchase(params)
        }
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            Log.w(TAG, "Acknowledge failed: ${result.responseCode} ${result.debugMessage}")
        }
    }

    private fun inferPlanId(purchase: Purchase): String? {
        val raw = purchase.originalJson.lowercase()
        return when {
            raw.contains(PlayBillingConfig.YEARLY_BASE_PLAN_ID) -> BillingPlan.YEARLY.planId
            raw.contains(PlayBillingConfig.MONTHLY_BASE_PLAN_ID) -> BillingPlan.MONTHLY.planId
            else -> null
        }
    }

    fun release() {
        runCatching { billingClient.endConnection() }
        scope.cancel()
    }

    companion object {
        private const val TAG = "PlayBillingManager"
    }
}
