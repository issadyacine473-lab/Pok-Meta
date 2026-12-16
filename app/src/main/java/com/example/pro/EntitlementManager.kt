package com.example.pro

/**
 * All 9 PokéMeta Pro modules.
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
    EXPIRED("Abonnement expiré (données conservées)")
}

object PlayBillingConfig {
    const val PRODUCT_ID = "pokemeta_pro"
    const val MONTHLY_BASE_PLAN_ID = "monthly"
    const val YEARLY_BASE_PLAN_ID = "yearly"

    /**
     * Production billing enabled via Google Play Billing SDK (`PlayBillingManager`).
     */
    const val BILLING_LIVE_ENABLED = true

    const val MANAGE_SUBSCRIPTIONS_URL =
        "https://play.google.com/store/account/subscriptions?sku=$PRODUCT_ID"
}

/**
 * Entitlement record synchronized from read-only Firestore `/users/{uid}/entitlements/pro`
 * or verified active Google Play Billing purchase.
 */
data class ServerEntitlementSnapshot(
    val isPro: Boolean = false,
    val planId: String? = null,
    val status: SubscriptionStatus = SubscriptionStatus.FREE,
    val expiresAtEpochMs: Long? = null,
    val source: String = "none",
    val syncedAtEpochMs: Long? = null
) {
    fun isCurrentlyValid(nowMs: Long = System.currentTimeMillis()): Boolean =
        isPro &&
            (expiresAtEpochMs == null || expiresAtEpochMs > nowMs) &&
            status in setOf(
                SubscriptionStatus.ACTIVE,
                SubscriptionStatus.GRACE_PERIOD,
                SubscriptionStatus.CANCELLED_ACTIVE
            )

    fun isExpired(nowMs: Long = System.currentTimeMillis()): Boolean =
        status == SubscriptionStatus.EXPIRED ||
            (isPro && expiresAtEpochMs != null && expiresAtEpochMs <= nowMs)
}

data class EntitlementState(
    val serverSnapshot: ServerEntitlementSnapshot = ServerEntitlementSnapshot(),
    val playBillingSnapshot: ServerEntitlementSnapshot = ServerEntitlementSnapshot(),
    val dynamicPrices: Map<BillingPlan, String> = mapOf(
        BillingPlan.MONTHLY to BillingPlan.MONTHLY.fallbackPriceFr,
        BillingPlan.YEARLY to BillingPlan.YEARLY.fallbackPriceFr
    ),
    val billingLiveEnabled: Boolean = PlayBillingConfig.BILLING_LIVE_ENABLED,
    val selectedBillingPlan: BillingPlan = BillingPlan.YEARLY,
    val lastRestoreMessageFr: String? = null
) {
    val isServerProValid: Boolean
        get() = serverSnapshot.isCurrentlyValid()

    val isPlayBillingProValid: Boolean
        get() = playBillingSnapshot.isCurrentlyValid()

    val isPro: Boolean
        get() = isServerProValid || isPlayBillingProValid

    val effectiveStatus: SubscriptionStatus
        get() = when {
            isServerProValid -> serverSnapshot.status
            isPlayBillingProValid -> playBillingSnapshot.status
            serverSnapshot.isExpired() || playBillingSnapshot.isExpired() -> SubscriptionStatus.EXPIRED
            else -> SubscriptionStatus.FREE
        }

    val activePlan: BillingPlan?
        get() {
            val planId = serverSnapshot.planId.takeIf { isServerProValid }
                ?: playBillingSnapshot.planId.takeIf { isPlayBillingProValid }
            return when (planId) {
                BillingPlan.YEARLY.planId -> BillingPlan.YEARLY
                BillingPlan.MONTHLY.planId -> BillingPlan.MONTHLY
                else -> null
            }
        }

    fun hasAccess(module: ProModule): Boolean = isPro

    fun priceFor(plan: BillingPlan): String = dynamicPrices[plan] ?: plan.fallbackPriceFr
}

data class BillingActionResult(
    val handled: Boolean,
    val messageFr: String
)
