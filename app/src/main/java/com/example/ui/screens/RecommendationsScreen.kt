package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.PokemonDatabase
import com.example.engine.MicroAdjustment
import com.example.engine.ReplacementCandidate
import com.example.ui.components.PokeMetaBentoCard
import com.example.ui.components.PokemonSprite
import com.example.ui.components.TypeBadge
import com.example.ui.components.bounceClick
import com.example.ui.theme.*
import com.example.viewmodel.AnalyzerUiState

@Composable
fun RecommendationsScreen(
    state: AnalyzerUiState,
    onApplyMicroAdjustment: (MicroAdjustment) -> Unit,
    onApplyReplacement: (ReplacementCandidate) -> Unit
) {
    val colors = PokeMetaTheme.colors
    val analysis = state.analysis

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("recommendations_screen"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Targeted Micro-Adjustments
        item {
            PokeMetaBentoCard(
                contentPadding = PaddingValues(16.dp),
                borderColor = colors.borderGlow
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colors.electricGreenSoft,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.AutoFixHigh,
                                contentDescription = null,
                                tint = colors.electricGreen,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                    Text(
                        text = "Micro-ajustements ciblés",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = colors.textPrimary
                    )
                }
                Spacer(Modifier.height(10.dp))

                if (analysis.microAdjustments.isEmpty()) {
                    Surface(
                        shape = SoftChipShape,
                        color = colors.legalSoft,
                        border = BorderStroke(0.8.dp, colors.legal.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = "Votre configuration d'objets, Téra-Types et coverage est déjà très optimisée pour ${state.activeRegulation.shortName}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.electricGreenOnSoft,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        analysis.microAdjustments.forEach { adj ->
                            Surface(
                                shape = BentoSubCardShape,
                                color = colors.surfaceSubtle,
                                border = BorderStroke(0.9.dp, colors.hairline)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Surface(
                                            shape = PillShape,
                                            color = colors.mauveSoft
                                        ) {
                                            Text(
                                                text = adj.kind.labelFr,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = colors.mauveOnSoft,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            text = adj.titleFr,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = adj.rationaleFr,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(PillShape)
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(colors.electricGreenDeep, colors.electricGreen)
                                                )
                                            )
                                            .bounceClick { onApplyMicroAdjustment(adj) }
                                            .padding(horizontal = 12.dp, vertical = 9.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Icons.Default.Check,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = "Appliquer",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = Color.White
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Weakest Link Identification
        if (analysis.weakestLinkNameFr != null) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = BentoCardShape,
                    color = colors.watchSoft,
                    border = BorderStroke(1.2.dp, colors.watch.copy(alpha = 0.50f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colors.watch.copy(alpha = 0.18f),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.WarningAmber,
                                    contentDescription = null,
                                    tint = colors.watch,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Maillon faible : ${analysis.weakestLinkNameFr}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = colors.watch
                            )
                            Text(
                                text = analysis.weakestLinkReasonFr.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textPrimary
                            )
                        }
                    }
                }
            }
        }

        // 3. Top 3 Meta Replacements (100% legal)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "3 Remplaçants Meta",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = colors.textPrimary
                )
                Surface(
                    shape = PillShape,
                    color = colors.mauveSoft,
                    border = BorderStroke(0.9.dp, colors.mauve.copy(alpha = 0.40f))
                ) {
                    Text(
                        text = "100 % légal · ${state.activeRegulation.shortName}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.mauveOnSoft,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
        items(analysis.metaReplacements, key = { "meta_${it.candidateMember.species.slug}" }) { rep ->
            ReplacementCard(
                rep = rep,
                state = state,
                onApply = { onApplyReplacement(rep) }
            )
        }

        // 4. Top 3 Anti-Meta Replacements (100% legal)
        item {
            Spacer(Modifier.height(2.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "3 Remplaçants Anti-Meta",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = colors.textPrimary
                )
                Surface(
                    shape = PillShape,
                    color = colors.electricGreenSoft,
                    border = BorderStroke(0.9.dp, colors.electricGreen.copy(alpha = 0.40f))
                ) {
                    Text(
                        text = "Contre Top 15",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.electricGreenOnSoft,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
        items(analysis.antiMetaReplacements, key = { "anti_${it.candidateMember.species.slug}" }) { rep ->
            ReplacementCard(
                rep = rep,
                state = state,
                onApply = { onApplyReplacement(rep) }
            )
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun ReplacementCard(
    rep: ReplacementCandidate,
    state: AnalyzerUiState,
    onApply: () -> Unit
) {
    val colors = PokeMetaTheme.colors
    val ctaGradient = if (rep.isAntiMeta) {
        listOf(colors.electricGreenDeep, colors.electricGreen)
    } else {
        listOf(colors.mauveDeep, colors.mauve, colors.mauveVivid)
    }
    val ctaShadowColor = if (rep.isAntiMeta) colors.electricGreen else colors.mauve
    val tagBg = if (rep.isAntiMeta) colors.electricGreenSoft else colors.mauveSoft
    val tagFg = if (rep.isAntiMeta) colors.electricGreenOnSoft else colors.mauveOnSoft
    val sp = rep.candidateMember.species
    val primaryType = sp.types.first()
    val secondaryType = sp.types.getOrNull(1)

    val deltaDef = rep.afterScores.defense - rep.beforeScores.defense
    val deltaOff = rep.afterScores.offense - rep.beforeScores.offense
    val deltaSyn = rep.afterScores.synergy - rep.beforeScores.synergy
    val deltaCrit = rep.criticalThreatsAfter - rep.criticalThreatsBefore

    PokeMetaBentoCard(
        contentPadding = PaddingValues(0.dp),
        borderColor = primaryType.color.copy(alpha = 0.42f)
    ) {
        // Subtle elemental top showcase wash
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            primaryType.color.copy(alpha = if (colors.isDark) 0.28f else 0.16f),
                            (secondaryType?.color ?: primaryType.color).copy(alpha = if (colors.isDark) 0.10f else 0.05f),
                            Color.Transparent
                        )
                    )
                )
                .padding(horizontal = 14.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PokemonSprite(
                    pokemonId = sp.id,
                    contentDescription = sp.nameFr,
                    primaryType = primaryType,
                    spriteMode = state.spriteMode,
                    shiny = state.shinyEnabled,
                    size = 72.dp,
                    heldItem = rep.candidateMember.item,
                    showWatermark = true
                )

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = sp.nameFr,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            shape = PillShape,
                            color = tagBg,
                            border = BorderStroke(0.8.dp, ctaShadowColor.copy(alpha = 0.40f))
                        ) {
                            Text(
                                text = "${rep.usagePercent}%",
                                style = MonoSmallStyle.copy(fontWeight = FontWeight.ExtraBold),
                                color = tagFg,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        sp.types.forEach { TypeBadge(it, compact = true) }
                        Text(
                            text = "${PokemonDatabase.translateAbilityToFr(rep.candidateMember.ability)} · ${PokemonDatabase.translateItemToFr(rep.candidateMember.item)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Text(
                        text = rep.rationaleFr,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textPrimary
                    )
                }
            }
        }

        Column(modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp)) {
            // Before / After numeric comparator strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                DeltaChip("DÉF", rep.beforeScores.defense, rep.afterScores.defense, deltaDef, Modifier.weight(1f))
                DeltaChip("OFF", rep.beforeScores.offense, rep.afterScores.offense, deltaOff, Modifier.weight(1f))
                DeltaChip("SYN", rep.beforeScores.synergy, rep.afterScores.synergy, deltaSyn, Modifier.weight(1f))
                DeltaChip(
                    label = "CRIT",
                    before = rep.criticalThreatsBefore,
                    after = rep.criticalThreatsAfter,
                    delta = deltaCrit,
                    modifier = Modifier.weight(1f),
                    invertPositive = true
                )
            }

            Spacer(Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .shadow(
                        elevation = 8.dp,
                        shape = PillShape,
                        ambientColor = ctaShadowColor.copy(alpha = 0.35f),
                        spotColor = ctaShadowColor.copy(alpha = 0.35f)
                    )
                    .clip(PillShape)
                    .background(Brush.horizontalGradient(ctaGradient))
                    .bounceClick(onClick = onApply),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 14.dp)
                ) {
                    Icon(
                        Icons.Default.SwapHoriz,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Remplacer ${rep.replaceMemberNameFr} par ${sp.nameFr}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun DeltaChip(
    label: String,
    before: Int,
    after: Int,
    delta: Int,
    modifier: Modifier = Modifier,
    invertPositive: Boolean = false
) {
    val colors = PokeMetaTheme.colors
    val isGood = if (invertPositive) delta < 0 else delta > 0
    val isBad = if (invertPositive) delta > 0 else delta < 0
    val deltaColor = when {
        isGood -> colors.legal
        isBad -> colors.critical
        else -> colors.textMuted
    }
    val chipBg = when {
        isGood -> colors.legalSoft.copy(alpha = 0.55f)
        isBad -> colors.criticalSoft.copy(alpha = 0.55f)
        else -> colors.surfaceSubtle
    }
    val borderCol = when {
        isGood -> colors.legal.copy(alpha = 0.35f)
        isBad -> colors.critical.copy(alpha = 0.35f)
        else -> colors.hairline
    }
    val prefix = if (delta > 0) "+" else ""
    Surface(
        modifier = modifier,
        shape = SoftChipShape,
        color = chipBg,
        border = BorderStroke(0.8.dp, borderCol)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
            Text(
                text = "$before→$after",
                style = MonoSmallStyle.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary
            )
            Text(
                text = if (delta == 0) "=" else "$prefix$delta",
                style = MonoSmallStyle.copy(fontWeight = FontWeight.ExtraBold),
                color = deltaColor
            )
        }
    }
}
