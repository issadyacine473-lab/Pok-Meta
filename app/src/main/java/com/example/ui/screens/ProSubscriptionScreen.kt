package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pro.*
import com.example.ui.theme.*
import com.example.viewmodel.AnalyzerUiState

private data class TierComparisonRow(
    val featureFr: String,
    val freeValueFr: String,
    val proValueFr: String
)

private val TIER_COMPARISON_ROWS = listOf(
    TierComparisonRow("Éditeur d'équipe & légalité multi-formats", "Inclus", "Inclus"),
    TierComparisonRow("Dynamic Discovery (rotation 12h)", "Gratuit", "Gratuit"),
    TierComparisonRow("Live Meta (actualisation 24h réelle)", "Gratuit", "Gratuit"),
    TierComparisonRow("Analyse affinités, vitesse, menaces & conseils", "Inclus", "Inclus"),
    TierComparisonRow("Communauté, profil, GIFs & commentaires", "Inclus", "Inclus"),
    TierComparisonRow("Historique d'équipe", "5 versions", "Étendu + favoris & notes"),
    TierComparisonRow("Smart Optimizer (verrous & avant/après)", "—", "Illimité"),
    TierComparisonRow("Meta Intelligence & tendances historiques", "—", "Inclus"),
    TierComparisonRow("Matchup Lab (calculs exacts vs estimations)", "—", "Inclus"),
    TierComparisonRow("Advanced Analytics (radar, heatmaps, matrices)", "—", "Inclus"),
    TierComparisonRow("AI Coach Pro (contexte Live Meta & graphiques)", "Coach de base", "Quotas étendus + Pro"),
    TierComparisonRow("Tournament Mode (dossiers, rondes, bilans)", "—", "Inclus"),
    TierComparisonRow("Pro Reports PDF A4 vectoriels (3 thèmes)", "—", "Inclus"),
    TierComparisonRow("7 Thèmes personnalisés Pro", "Clair / Sombre", "7 thèmes Pro"),
    TierComparisonRow("Cloud Sync privé multi-appareils", "Local", "Sync Firebase + conflits")
)

@Composable
internal fun ProSubscriptionScreen(
    state: AnalyzerUiState,
    onSelectPlan: (BillingPlan) -> Unit,
    onSubscribe: (BillingPlan) -> Unit,
    onRestore: () -> Unit,
    onOpenDevToggleInfo: () -> Unit
) {
    val c = PokeMetaTheme.colors
    val entitlement = state.entitlement
    val selectedPlan = entitlement.selectedBillingPlan
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("pro_subscription_screen"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Banner — strictly aligned with PokéMeta obsidian/emerald terminal aesthetic
        item("hero") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(BentoCardShape)
                    .background(
                        Brush.linearGradient(
                            listOf(c.aiSurfaceStart, c.aiSurfaceMid, c.aiSurfaceEnd)
                        )
                    )
                    .border(1.dp, c.electricGreen.copy(alpha = 0.45f), BentoCardShape)
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WorkspacePremium,
                            contentDescription = null,
                            tint = c.electricGreen,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "POKÉMETA PRO",
                            style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.2.sp),
                            color = c.electricGreen
                        )
                        if (entitlement.isPro) {
                            Text(
                                text = "ACTIF",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.buttonPrimaryFg,
                                modifier = Modifier
                                    .background(c.electricGreen, PillShape)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = "POKÉMETA PRO — La stratégie sans limites.",
                        style = MaterialTheme.typography.headlineMedium,
                        color = androidx.compose.ui.graphics.Color.White
                    )
                    Text(
                        text = "Conçu pour les joueurs compétitifs : optimisation complète, intelligence métagame sourcée, laboratoire de matchups, rapports PDF A4 et synchronisation privée. Zéro publicité, zéro perte de données.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = androidx.compose.ui.graphics.Color(0xFFD0D5DD)
                    )
                    if (!entitlement.billingLiveEnabled) {
                        Surface(
                            shape = BentoSubCardShape,
                            color = c.electricGreenSoft.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, c.electricGreen.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onOpenDevToggleInfo)
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.Science,
                                    contentDescription = null,
                                    tint = c.electricGreenOnSoft,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (entitlement.devProOverride) {
                                        "Mode Aperçu Développeur actif : tous les modules Pro sont débloqués localement sans paiement réel."
                                    } else {
                                        "Paiements Google Play désactivés pendant la validation. Touchez pour tester Pro via la bascule Développeur."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.electricGreenOnSoft
                                )
                            }
                        }
                    }
                }
            }
        }

        // Plan Selector: Monthly (2,99 €/mois) vs Yearly (24,99 €/an, ~30% savings)
        item("plans") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Choisir votre formule",
                    style = MaterialTheme.typography.titleLarge,
                    color = c.textPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BillingPlan.entries.forEach { plan ->
                        val selected = selectedPlan == plan
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(BentoSubCardShape)
                                .clickable { onSelectPlan(plan) }
                                .testTag("plan_card_${plan.planId}"),
                            shape = BentoSubCardShape,
                            color = if (selected) c.electricGreenSoft else c.surfaceCard,
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) c.electricGreen else c.hairline
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = plan.titleFr,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = c.textPrimary
                                    )
                                    if (selected) {
                                        Icon(
                                            Icons.Default.CheckCircle,
                                            contentDescription = "Sélectionné",
                                            tint = c.electricGreen,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = entitlement.priceFor(plan),
                                    style = MonoLargeStyle,
                                    color = if (selected) c.electricGreen else c.textPrimary
                                )
                                if (plan.savingsBadgeFr != null) {
                                    Text(
                                        text = plan.savingsBadgeFr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.electricGreenOnSoft,
                                        modifier = Modifier
                                            .background(c.electricGreen.copy(alpha = 0.2f), PillShape)
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                } else {
                                    Spacer(Modifier.height(18.dp))
                                }
                                Text(
                                    text = plan.billingCycleFr,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.textSecondary
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = { onSubscribe(selectedPlan) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("btn_pro_subscribe"),
                    shape = UberButtonShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.buttonPrimaryBg,
                        contentColor = c.buttonPrimaryFg
                    )
                ) {
                    Text(
                        text = if (!entitlement.billingLiveEnabled) {
                            "Abonnement en préparation · ${entitlement.priceFor(selectedPlan)}"
                        } else {
                            "Passer à PokéMeta Pro · ${entitlement.priceFor(selectedPlan)}"
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onRestore,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("btn_pro_restore"),
                        shape = UberButtonShape,
                        border = BorderStroke(1.dp, c.hairline)
                    ) {
                        Text("Restaurer mes achats", color = c.textPrimary, style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(PlayBillingConfig.MANAGE_SUBSCRIPTIONS_URL))
                                )
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("btn_pro_manage"),
                        shape = UberButtonShape,
                        border = BorderStroke(1.dp, c.hairline)
                    ) {
                        Text("Gérer sur Play Store", color = c.textPrimary, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        // All 10 Pro Advantages
        item("benefits_header") {
            Text(
                text = "Les 10 modules PokéMeta Pro",
                style = MaterialTheme.typography.titleLarge,
                color = c.textPrimary
            )
        }
        items(ProModule.entries, key = { "benefit_${it.key}" }) { module ->
            Surface(
                shape = BentoSubCardShape,
                color = c.surfaceCard,
                border = BorderStroke(1.dp, c.hairline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = c.electricGreen,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(Modifier.weight(1f)) {
                        Text(module.titleFr, style = MaterialTheme.typography.titleSmall, color = c.textPrimary)
                        Text(module.shortSummaryFr, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                    }
                }
            }
        }

        // Free vs Pro transparent comparison
        item("comparison") {
            Surface(
                shape = BentoCardShape,
                color = c.surfaceCard,
                border = BorderStroke(1.dp, c.hairline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Comparatif Free vs Pro",
                        style = MaterialTheme.typography.titleLarge,
                        color = c.textPrimary
                    )
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Text("Fonctionnalité", Modifier.weight(1.5f), style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                        Text("Free", Modifier.weight(0.75f), style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                        Text("Pro", Modifier.weight(0.9f), style = MaterialTheme.typography.labelMedium, color = c.electricGreen)
                    }
                    HorizontalDivider(color = c.hairline)
                    TIER_COMPARISON_ROWS.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(row.featureFr, Modifier.weight(1.5f), style = MaterialTheme.typography.bodySmall, color = c.textPrimary)
                            Text(row.freeValueFr, Modifier.weight(0.75f), style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                            Text(
                                row.proValueFr,
                                Modifier.weight(0.9f),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = c.electricGreen
                            )
                        }
                        HorizontalDivider(color = c.hairline.copy(alpha = 0.5f))
                    }
                }
            }
        }

        // Subscription terms & data guarantee
        item("terms") {
            Surface(
                shape = BentoSubCardShape,
                color = c.surfaceElevated,
                border = BorderStroke(1.dp, c.hairline)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Conditions d'abonnement & garantie données",
                        style = MaterialTheme.typography.titleSmall,
                        color = c.textPrimary
                    )
                    Text(
                        text = "• Produit Google Play prévu : ${PlayBillingConfig.PRODUCT_ID} (${PlayBillingConfig.MONTHLY_BASE_PLAN_ID} / ${PlayBillingConfig.YEARLY_BASE_PLAN_ID}).\n" +
                            "• Renouvellement automatique résiliable à tout moment depuis Google Play.\n" +
                            "• En cas d'expiration, aucune donnée personnelle (équipes, historique, notes, tournois) n'est jamais supprimée.\n" +
                            "• Dynamic Discovery et la fraîcheur Live Meta 24h restent 100 % gratuits pour tous les joueurs.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary
                    )
                }
            }
        }
    }
}
