package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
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
    TierComparisonRow("Éditeur, formats & légalité", "Inclus", "Inclus"),
    TierComparisonRow("Découvrir & Live Meta 24h", "Gratuit", "Gratuit"),
    TierComparisonRow("Analyse & Communauté", "Inclus", "Inclus"),
    TierComparisonRow("Historique d'équipe", "5 versions", "Étendu"),
    TierComparisonRow("Smart Optimizer", "—", "Inclus"),
    TierComparisonRow("Meta Intelligence", "—", "Inclus"),
    TierComparisonRow("Matchup Lab & Radar", "—", "Inclus"),
    TierComparisonRow("AI Coach", "Standard", "Étendu"),
    TierComparisonRow("Tournament Mode", "—", "Inclus"),
    TierComparisonRow("Thèmes personnalisés", "Clair / Sombre", "7 thèmes"),
    TierComparisonRow("Cloud Sync privé", "Local", "Multi-appareils")
)

private fun ProModule.iconVector(): ImageVector = when (this) {
    ProModule.SMART_OPTIMIZER -> Icons.Outlined.AutoFixHigh
    ProModule.META_INTELLIGENCE -> Icons.Outlined.Insights
    ProModule.MATCHUP_LAB -> Icons.AutoMirrored.Outlined.CompareArrows
    ProModule.AI_COACH_PRO -> Icons.Outlined.AutoAwesome
    ProModule.TOURNAMENT_MODE -> Icons.Outlined.EmojiEvents
    ProModule.TEAM_EVOLUTION -> Icons.Outlined.Timeline
    ProModule.ADVANCED_ANALYTICS -> Icons.Outlined.Radar
    ProModule.CUSTOM_THEMES -> Icons.Outlined.Palette
    ProModule.CLOUD_SYNC -> Icons.Outlined.CloudSync
}

private fun ProModule.conciseSubtitleFr(): String = when (this) {
    ProModule.SMART_OPTIMIZER -> "Optimisation d'équipe avec verrous et avant/après."
    ProModule.META_INTELLIGENCE -> "Usage réel, tendances, partenaires et contres."
    ProModule.MATCHUP_LAB -> "Confrontations et calculs de dégâts déterministes."
    ProModule.AI_COACH_PRO -> "Analyses contextualisées Live Meta et quotas étendus."
    ProModule.TOURNAMENT_MODE -> "Dossiers de tournoi, checklists et suivi des rondes."
    ProModule.TEAM_EVOLUTION -> "Historique étendu, favoris et courbe de progression."
    ProModule.ADVANCED_ANALYTICS -> "Radar 6 axes, carte thermique et profil de vitesse."
    ProModule.CUSTOM_THEMES -> "7 thèmes Pro contrastés adaptés à votre style."
    ProModule.CLOUD_SYNC -> "Synchronisation Firebase sécurisée multi-appareils."
}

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
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // 1. Airy editorial Uber One-inspired header with refined gold Pro emblem
        item("hero") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(c.surfaceCard, BentoSubCardShape)
                            .border(1.dp, c.hairline, BentoSubCardShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WorkspacePremium,
                            contentDescription = "Logo PokéMeta Pro",
                            tint = c.proGold,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "PokéMeta Pro",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.4).sp
                            ),
                            color = c.textPrimary
                        )
                        if (entitlement.isPro) {
                            Text(
                                text = "ACTIF",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = c.electricGreenOnSoft,
                                modifier = Modifier
                                    .background(c.electricGreenSoft, PillShape)
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Text(
                    text = "La stratégie sans limites.",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Medium,
                        letterSpacing = (-0.2).sp
                    ),
                    color = c.textSecondary
                )

                // Subtle signature emerald-to-mauve brand accent hairline
                Box(
                    modifier = Modifier
                        .width(56.dp)
                        .height(2.5.dp)
                        .clip(PillShape)
                        .background(Brush.horizontalGradient(listOf(c.electricGreen, c.mauve)))
                )
            }
        }

        // 2. Two perfectly aligned, equal-height monochrome plan cards + primary CTA
        item("plans") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BillingPlan.entries.forEach { plan ->
                        val selected = selectedPlan == plan
                        val fullPrice = entitlement.priceFor(plan)
                        val slashIndex = fullPrice.indexOf('/')
                        val amountText = if (slashIndex > 0) fullPrice.substring(0, slashIndex).trim() else fullPrice
                        val periodText = if (slashIndex > 0) fullPrice.substring(slashIndex).trim() else ""

                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(BentoCardShape)
                                .clickable { onSelectPlan(plan) }
                                .testTag("plan_card_${plan.planId}"),
                            shape = BentoCardShape,
                            color = c.surfaceCard,
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) c.textPrimary else c.hairline
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = plan.titleFr,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = c.textPrimary
                                        )
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = "Sélectionné",
                                                tint = c.textPrimary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .border(1.5.dp, c.hairline, CircleShape)
                                            )
                                        }
                                    }

                                    // Large monochrome price typography
                                    Text(
                                        text = buildAnnotatedString {
                                            withStyle(
                                                SpanStyle(
                                                    fontSize = 24.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = c.textPrimary
                                                )
                                            ) {
                                                append(amountText)
                                            }
                                            if (periodText.isNotEmpty()) {
                                                withStyle(
                                                    SpanStyle(
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        color = c.textSecondary
                                                    )
                                                ) {
                                                    append(" ")
                                                    append(periodText)
                                                }
                                            }
                                        },
                                        style = MonoLargeStyle,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Spacer(Modifier.height(12.dp))

                                if (plan == BillingPlan.YEARLY) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "-30 %",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = c.electricGreenOnSoft,
                                            modifier = Modifier
                                                .background(c.electricGreenSoft, PillShape)
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                        Text(
                                            text = "Soit ~2,08 €/mois",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = c.textSecondary
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "Sans engagement",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                // Full-width monochrome primary action button
                Button(
                    onClick = { onSubscribe(selectedPlan) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .testTag("btn_pro_subscribe"),
                    shape = UberButtonShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.buttonPrimaryBg,
                        contentColor = c.buttonPrimaryFg
                    )
                ) {
                    Text(
                        text = if (entitlement.isPro) {
                            "Abonnement actif · ${entitlement.priceFor(selectedPlan)}"
                        } else {
                            "Continuer · ${entitlement.priceFor(selectedPlan)}"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onRestore,
                        modifier = Modifier.testTag("btn_pro_restore")
                    ) {
                        Text(
                            text = "Restaurer",
                            color = c.textSecondary,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    Text("·", color = c.textMuted)
                    TextButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(PlayBillingConfig.MANAGE_SUBSCRIPTIONS_URL))
                                )
                            }
                        },
                        modifier = Modifier.testTag("btn_pro_manage")
                    ) {
                        Text(
                            text = "Gérer l'abonnement",
                            color = c.textSecondary,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }

        // 3. Clear presentation of all 9 Pro modules with sober monochrome icons
        item("benefits_card") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Inclus dans PokéMeta Pro",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = c.textPrimary
                )
                Surface(
                    shape = BentoCardShape,
                    color = c.surfaceCard,
                    border = BorderStroke(1.dp, c.hairline)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        val modules = ProModule.entries
                        modules.forEachIndexed { index, module ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(c.surfaceElevated, BentoSubCardShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = module.iconVector(),
                                        contentDescription = null,
                                        tint = c.textPrimary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = module.titleFr,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = c.textPrimary
                                    )
                                    Text(
                                        text = module.conciseSubtitleFr(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.textSecondary
                                    )
                                }
                            }
                            if (index < modules.lastIndex) {
                                HorizontalDivider(
                                    color = c.hairline,
                                    modifier = Modifier.padding(start = 66.dp, end = 16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Clean monochrome Free vs Pro comparison table
        item("comparison") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Comparer Free et Pro",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = c.textPrimary
                )
                Surface(
                    shape = BentoCardShape,
                    color = c.surfaceCard,
                    border = BorderStroke(1.dp, c.hairline)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Fonctionnalité",
                                modifier = Modifier.weight(1.45f),
                                style = MaterialTheme.typography.labelMedium,
                                color = c.textSecondary
                            )
                            Text(
                                text = "Free",
                                modifier = Modifier.weight(0.75f),
                                style = MaterialTheme.typography.labelMedium,
                                color = c.textSecondary
                            )
                            Row(
                                modifier = Modifier.weight(0.85f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .background(c.electricGreen, CircleShape)
                                )
                                Text(
                                    text = "Pro",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = c.textPrimary
                                )
                            }
                        }
                        HorizontalDivider(color = c.hairline)
                        TIER_COMPARISON_ROWS.forEachIndexed { idx, row ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = row.featureFr,
                                    modifier = Modifier.weight(1.45f),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.textPrimary
                                )
                                Text(
                                    text = row.freeValueFr,
                                    modifier = Modifier.weight(0.75f),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.textSecondary
                                )
                                Text(
                                    text = row.proValueFr,
                                    modifier = Modifier.weight(0.85f),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = c.textPrimary
                                )
                            }
                            if (idx < TIER_COMPARISON_ROWS.lastIndex) {
                                HorizontalDivider(color = c.hairline.copy(alpha = 0.55f))
                            }
                        }
                    }
                }
            }
        }

        // 5. Subscription terms & discreet developer preview link
        item("terms") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Abonnement renouvelé automatiquement via Google Play, résiliable à tout moment. Les paiements réels sont désactivés pendant la prévisualisation et vos données restent conservées même après expiration.",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textMuted,
                    textAlign = TextAlign.Center
                )
                if (!entitlement.billingLiveEnabled) {
                    Text(
                        text = if (entitlement.devProOverride) {
                            "Aperçu Développeur Pro actif · Aucun paiement facturé"
                        } else {
                            "Tester PokéMeta Pro gratuitement via le Mode Développeur (Préférences)"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = c.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .clip(PillShape)
                            .clickable(onClick = onOpenDevToggleInfo)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}
