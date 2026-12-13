package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Targeted Micro-Adjustments
        item {
            PokeMetaBentoCard(contentPadding = PaddingValues(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.AutoFixHigh,
                        contentDescription = null,
                        tint = colors.electricGreen,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Micro-ajustements ciblés",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                }
                Spacer(Modifier.height(10.dp))

                if (analysis.microAdjustments.isEmpty()) {
                    Text(
                        text = "Aucune amélioration validée. Vérifiez le règlement et les données manquantes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        analysis.microAdjustments.forEach { adj ->
                            Surface(
                                shape = BentoSubCardShape,
                                color = colors.surfaceSubtle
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
                                        Text(
                                            text = adj.kind.labelFr,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.mauve
                                        )
                                        Text(
                                            text = adj.titleFr,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = adj.rationaleFr,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = { onApplyMicroAdjustment(adj) },
                                        shape = PillShape,
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = colors.electricGreenSoft,
                                            contentColor = colors.electricGreenOnSoft
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("Appliquer", style = MaterialTheme.typography.labelMedium)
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
                    color = colors.watchSoft
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Default.WarningAmber,
                            contentDescription = null,
                            tint = colors.watch,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Maillon faible : ${analysis.weakestLinkNameFr}",
                                style = MaterialTheme.typography.titleSmall,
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
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Remplacements possibles",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                Surface(shape = PillShape, color = colors.mauveSoft) {
                    Text(
                        text = "Validation locale · ${state.activeRegulation.shortName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.mauveOnSoft,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
        if(analysis.metaReplacements.isEmpty()) item { Text("Aucun remplacement vérifié et avantageux. Les autres équipes sauvegardées dans le même format servent de réserve.",color=colors.textSecondary) }
        items(analysis.metaReplacements, key = { "meta_${it.candidateMember.species.slug}" }) { rep ->
            ReplacementCard(
                rep = rep,
                state = state,
                onApply = { onApplyReplacement(rep) }
            )
        }

        if(analysis.antiMetaReplacements.isNotEmpty()) item {
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Alternatives anti-méta",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                Surface(shape = PillShape, color = colors.electricGreenSoft) {
                    Text(
                        text = "Références",
                        style = MaterialTheme.typography.labelSmall,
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
    val accentBg = if (rep.isAntiMeta) colors.electricGreen else colors.mauve
    val accentFg = if (rep.isAntiMeta) {
        if (colors.isDark) Color(0xFF062113) else Color.White
    } else Color.White
    val tagBg = if (rep.isAntiMeta) colors.electricGreenSoft else colors.mauveSoft
    val tagFg = if (rep.isAntiMeta) colors.electricGreenOnSoft else colors.mauveOnSoft
    val sp = rep.candidateMember.species

    val deltaDef = rep.afterScores.defense - rep.beforeScores.defense
    val deltaOff = rep.afterScores.offense - rep.beforeScores.offense
    val deltaSyn = rep.afterScores.synergy - rep.beforeScores.synergy
    val deltaCrit = rep.criticalThreatsAfter - rep.criticalThreatsBefore

    PokeMetaBentoCard(contentPadding = PaddingValues(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PokemonSprite(
                pokemonId = sp.id,
                contentDescription = sp.nameFr,
                primaryType = sp.types.first(),
                spriteMode = state.spriteMode,
                shiny = state.shinyEnabled,
                size = 62.dp,
                heldItem = rep.candidateMember.item
            )

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = sp.nameFr,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(6.dp))
                    Surface(shape = PillShape, color = tagBg) {
                        Text(
                            text = "Comparaison",
                            style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                            color = tagFg,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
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

        Spacer(Modifier.height(12.dp))

        // Before / After numeric comparator strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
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

        Button(
            onClick = onApply,
            shape = PillShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = accentBg,
                contentColor = accentFg
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
        ) {
            Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = "Remplacer ${rep.replaceMemberNameFr} par ${sp.nameFr}",
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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
    val prefix = if (delta > 0) "+" else ""
    Surface(
        modifier = modifier,
        shape = SoftChipShape,
        color = colors.surfaceSubtle
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
            Text(
                text = "$before→$after",
                style = MonoSmallStyle,
                color = colors.textPrimary
            )
            Text(
                text = if (delta == 0) "=" else "$prefix$delta",
                style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                color = deltaColor
            )
        }
    }
}
