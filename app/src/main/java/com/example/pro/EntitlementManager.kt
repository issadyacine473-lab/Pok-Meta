package com.example.pro

import org.json.JSONObject

/**
 * All 10 PokéMeta Pro modules with independent feature-flag governance.
 */
enum class ProModule(
    val key: String,
    val titleFr: String,
    val shortSummaryFr: String
) {
    SMART_OPTIMIZER(
        "smart_optimizer",
        "Smart Optimizer",
        "Optimisation complète avec verrous, orientations et comparatif avant/après"
    ),
    META_INTELLIGENCE(
        "meta_intelligence",
        "Meta Intelligence",
        "Usage réel, tendances historiques, partenaires fréquents et contres"
    ),
    MATCHUP_LAB(
        "matchup_lab",
        "Matchup Lab",
        "Confrontations Pokémon et équipes, dégâts exacts vs estimations"
    ),
    AI_COACH_PRO(
        "ai_coach_pro",
        "AI Coach Pro",
        "Analyses contextualisées Live Meta, lecture des graphiques et quotas étendus"
    ),
    TOURNAMENT_MODE(
        "tournament_mode",
        "Tournament Mode",
        "Dossiers de tournoi, checklists, notes, rondes manuelles et bilans"
    ),
    TEAM_EVOLUTION(
        "team_evolution",
        "Team Evolution",
        "Historique étendu, favoris, notes, comparaison et courbe de progression"
    ),
    ADVANCED_ANALYTICS(
        "advanced_analytics",
        "Advanced Analytics",
        "Radar, cartes thermiques, couverture, vitesse, rôles et polyvalence"
    ),
    PRO_REPORTS(
        "pro_reports",
        "Pro Reports PDF",
        "Rapports stratégiques A4 vectoriels dans la DA PokéMeta avec aperçu"
    ),
    CUSTOM_THEMES(
        "custom_themes",
        "Thèmes Pro (7)",
        "Emerald Pro, Obsidian, Sapphire, Crimson, Amethyst, Titanium, Solar"
    ),
    CLOUD_SYNC(
        "cloud_sync",
        "Cloud Sync",
        "Synchronisation Firebase des équipes privées, tournois, notes et préférences"
    )
}

enum class BillingPlan(
    val planId: String,
    val titleFr: String,
    val fallbackPriceFr: String,
    val billingCycleFr: String,
    val savingsBadgeFr: String?
) {
    MONTHLY(
        planId = "monthly",
        titleFr = "Mensuel",
        fallbackPriceFr = "2,99 €/mois",
        billingCycleFr = "Facturé chaque mois · Résiliable à tout moment",
        savingsBadgeFr = null
    ),
    YEARLY(
        planId = "yearly",
        titleFr = "Annuel",
        fallbackPriceFr = "24,99 €/an",
        billingCycleFr = "Soit ~2,08 €/mois · Facturé annuellement",
        savingsBadgeFr = "Économisez ~30 %"
    )
}

enum class SubscriptionStatus(val labelFr: String) {
    FREE("PokéMeta Free"),
    ACTIVE("PokéMeta Pro actif"),
    GRACE_PERIOD("Renouvellement en attente"),
    CANCELLED_ACTIVE("Pro actif jusqu'à l'échéance"),
    EXPIRED("Abonnement expiré (données conservées)"),
    DEV_PREVIEW("PokéMeta Pro (Aperçu développeur)")
}

object PlayBillingConfig {
    const val PRODUCT_ID = "pokemeta_pro"
    const val MONTHLY_BASE_PLAN_ID = "monthly"
    const val YEARLY_BASE_PLAN_ID = "yearly"

    /**
     * Commercialization kill-switch: real payments MUST stay disabled until
     * legal, publisher, and Google Play Console verification are complete.
     */
    const val BILLING_LIVE_ENABLED = false

    const val MANAGE_SUBSCRIPTIONS_URL =
        "https://play.google.com/store/account/subscriptions?sku=$PRODUCT_ID"
}

/**
 * Read-only entitlement record synchronized from /users/{uid}/entitlements/pro.
 * Firestore security rules strictly forbid any client write to this document.
 */
data class ServerEntitlementSnapshot(
    val isPro: Boolean = false,
    val planId: String? = null,
    val status: SubscriptionStatus = SubscriptionStatus.FREE,
    val expiresAtEpochMs: Long? = null,
    val source: String = "none",
    val syncedAtEpochMs: Long? = null
)

data class EntitlementState(
    val devProOverride: Boolean = false,
    val serverSnapshot: ServerEntitlementSnapshot = ServerEntitlementSnapshot(),
    val featureFlags: Map<ProModule, Boolean> = ProModule.entries.associateWith { true },
    val dynamicPrices: Map<BillingPlan, String> = mapOf(
        BillingPlan.MONTHLY to BillingPlan.MONTHLY.fallbackPriceFr,
        BillingPlan.YEARLY to BillingPlan.YEARLY.fallbackPriceFr
    ),
    val billingLiveEnabled: Boolean = PlayBillingConfig.BILLING_LIVE_ENABLED,
    val selectedBillingPlan: BillingPlan = BillingPlan.YEARLY,
    val lastRestoreMessageFr: String? = null
) {
    val isServerProValid: Boolean
        get() = serverSnapshot.isPro &&
            (serverSnapshot.expiresAtEpochMs == null || serverSnapshot.expiresAtEpochMs > System.currentTimeMillis()) &&
            serverSnapshot.status in setOf(
                SubscriptionStatus.ACTIVE,
                SubscriptionStatus.GRACE_PERIOD,
                SubscriptionStatus.CANCELLED_ACTIVE
            )

    val isPro: Boolean
        get() = isServerProValid || (!billingLiveEnabled && devProOverride)

    val effectiveStatus: SubscriptionStatus
        get() = when {
            isServerProValid -> serverSnapshot.status
            !billingLiveEnabled && devProOverride -> SubscriptionStatus.DEV_PREVIEW
            serverSnapshot.status == SubscriptionStatus.EXPIRED -> SubscriptionStatus.EXPIRED
            else -> SubscriptionStatus.FREE
        }

    val activePlan: BillingPlan?
        get() = when {
            serverSnapshot.planId == BillingPlan.YEARLY.planId -> BillingPlan.YEARLY
            serverSnapshot.planId == BillingPlan.MONTHLY.planId -> BillingPlan.MONTHLY
            !billingLiveEnabled && devProOverride -> selectedBillingPlan
            else -> null
        }

    fun hasAccess(module: ProModule): Boolean = isPro && (featureFlags[module] ?: true)

    fun isModuleEnabled(module: ProModule): Boolean = featureFlags[module] ?: true

    fun priceFor(plan: BillingPlan): String = dynamicPrices[plan] ?: plan.fallbackPriceFr
}

data class BillingActionResult(
    val handled: Boolean,
    val messageFr: String
)

/**
 * Contract for future server-side Google Play Developer API receipt verification.
 */
interface BillingReceiptVerifier {
    suspend fun verifyPurchaseToken(
        productId: String,
        planId: String,
        purchaseToken: String
    ): ServerEntitlementSnapshot?
}

/**
 * Google Play Billing architecture facade prepared for product `pokemeta_pro`
 * (`monthly` 2,99 €/mois & `yearly` 24,99 €/an). Real charges stay disabled
 * while [PlayBillingConfig.BILLING_LIVE_ENABLED] is false.
 */
class PlayBillingFacade(
    private val verifier: BillingReceiptVerifier? = null
) {
    fun loadCatalogPrices(): Map<BillingPlan, String> {
        // When BILLING_LIVE_ENABLED is flipped to true after validation,
        // query ProductDetails from Google Play BillingClient for PRODUCT_ID.
        return mapOf(
            BillingPlan.MONTHLY to BillingPlan.MONTHLY.fallbackPriceFr,
            BillingPlan.YEARLY to BillingPlan.YEARLY.fallbackPriceFr
        )
    }

    fun launchSubscriptionFlow(plan: BillingPlan): BillingActionResult {
        if (!PlayBillingConfig.BILLING_LIVE_ENABLED) {
            return BillingActionResult(
                handled = false,
                messageFr = "Paiements désactivés pendant la phase de validation (${PlayBillingConfig.PRODUCT_ID} · ${plan.planId} · ${plan.fallbackPriceFr}). Activez la bascule Développeur dans Préférences pour tester PokéMeta Pro."
            )
        }
        return BillingActionResult(
            handled = true,
            messageFr = "Initialisation Google Play Billing (${PlayBillingConfig.PRODUCT_ID} / ${plan.planId})…"
        )
    }

    suspend fun restorePurchases(
        currentServerSnapshot: ServerEntitlementSnapshot
    ): BillingActionResult {
        if (!PlayBillingConfig.BILLING_LIVE_ENABLED) {
            return if (currentServerSnapshot.isPro) {
                BillingActionResult(
                    handled = true,
                    messageFr = "Droits PokéMeta Pro vérifiés depuis votre compte."
                )
            } else {
                BillingActionResult(
                    handled = false,
                    messageFr = "Aucun achat Google Play actif à restaurer (commercialisation actuellement désactivée)."
                )
            }
        }
        val verified = verifier?.verifyPurchaseToken(
            productId = PlayBillingConfig.PRODUCT_ID,
            planId = currentServerSnapshot.planId ?: BillingPlan.YEARLY.planId,
            purchaseToken = ""
        )
        return if (verified?.isPro == true) {
            BillingActionResult(true, "Abonnement PokéMeta Pro restauré avec succès.")
        } else {
            BillingActionResult(false, "Aucun abonnement actif trouvé sur ce compte Google Play.")
        }
    }

    companion object {
        fun encodeFlags(flags: Map<ProModule, Boolean>): String = JSONObject().apply {
            ProModule.entries.forEach { put(it.key, flags[it] ?: true) }
        }.toString()

        fun decodeFlags(raw: String?): Map<ProModule, Boolean> {
            val defaults = ProModule.entries.associateWith { true }.toMutableMap()
            if (raw.isNullOrBlank()) return defaults
            runCatching {
                val obj = JSONObject(raw)
                ProModule.entries.forEach { module ->
                    if (obj.has(module.key)) defaults[module] = obj.optBoolean(module.key, true)
                }
            }
            return defaults
        }
    }
}
