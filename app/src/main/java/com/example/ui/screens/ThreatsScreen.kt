package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PokemonDatabase
import com.example.engine.ThreatAssessment
import com.example.engine.ThreatSeverity
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.AnalyzerUiState

@Composable
fun ThreatsScreen(
    state: AnalyzerUiState, onRefresh:()->Unit, onCoverage:()->Unit
) {
    val colors = PokeMetaTheme.colors
    val analysis = state.analysis
    val scores = analysis.scores
    var selectedFilter by remember { mutableStateOf<ThreatSeverity?>(null) }
    var expandedSlug by remember { mutableStateOf<String?>(null) }

    val filteredThreats = remember(analysis.threats, selectedFilter) {
        if (selectedFilter == null) analysis.threats
        else analysis.threats.filter { it.severity == selectedFilter }
    }

    val critCount = analysis.threats.count { it.severity == ThreatSeverity.CRITICAL }
    val watchCount = analysis.threats.count { it.severity == ThreatSeverity.WATCH }
    val okCount = analysis.threats.count { it.severity == ThreatSeverity.HANDLED }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("threats_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            val reference=com.example.data.UsageStore.read(state.activeRegulation.id)
            Column {
                Text(reference?.summary() ?: if(state.activeRegulation.champions)
                    "Aucune statistique d’usage M-D vérifiée. Les comparaisons de méta sont indisponibles."
                    else "Exemples manuels historiques, sans taux d’utilisation vérifié.",color=colors.textSecondary)
                if(reference!=null){
                    Text(state.usageMessage,color=colors.watch)
                    Row {
                        TextButton(onClick=onRefresh,enabled=!state.refreshing){ Text(if(state.refreshing)"Actualisation…" else "Actualiser") }
                        TextButton(onClick=onCoverage){Text("Seuil "+state.threshold*100+" %")}
                    }
                }
                Text("Indices heuristiques sur 100. Moyenne de la défense, de la couverture, des rôles et des réponses si disponibles. Aucun pronostic de victoire.",color=colors.textSecondary)
                Text("Dégâts à PV pleins, attaques réussies sans soins ni dégâts résiduels. Les talents météo et baisses de stats doivent être actifs dans le contexte.", color=colors.textSecondary)
                Text(analysis.explain(state.members),color=colors.textSecondary)
            }
        }
        item { Duel(state) }
        // 1. Radar Chart + 5 Computed Competitive Scores (/100)
        item {
            PokeMetaBentoCard(contentPadding = PaddingValues(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Profil compétitif",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.mauve
                        )
                        Text(
                            text = state.activeRegulation.nameFr,
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = BentoSubCardShape,
                        color = if (scores.overall >= 75) colors.electricGreenSoft else colors.mauveSoft
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Global",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                            Text(
                                text = "${scores.overall}/100",
                                style = MonoLargeStyle.copy(fontSize = 18.sp),
                                color = if (scores.overall >= 75) colors.electricGreenOnSoft else colors.mauveOnSoft
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                PokeMetaRadarChart(
                    axes = listOf(
                        "Défense" to scores.defense,
                        "Offense" to scores.offense,
                        "Synergie" to scores.synergy,
                        "Anti-Meta" to scores.antiMetaIndex,
                        "Meta" to scores.metaIndex
                    )
                )

                Spacer(Modifier.height(12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PokeMetaStatGauge("Défense & Switch-ins", scores.defense, accentColor = colors.electricGreen)
                    PokeMetaStatGauge("Offense (4 attaques)", scores.offense, accentColor = colors.mauve)
                    PokeMetaStatGauge("Synergie & Rôles", scores.synergy, accentColor = colors.electricGreen)
                    PokeMetaStatGauge("Présence dans les références", scores.metaIndex, accentColor = colors.mauve)
                    PokeMetaStatGauge("Réponses aux menaces", scores.antiMetaIndex, accentColor = colors.electricGreenVivid)
                }
            }
        }

        // 2. Archetype Matchup Matrix
        item {
            PokeMetaBentoCard(contentPadding = PaddingValues(16.dp)) {
                Text(
                    text = "Matchups par archétype",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                Spacer(Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    analysis.archetypeMatchups.forEachIndexed { idx, mu ->
                        val (pillBg, pillFg) = when {
                            mu.score >= 68 -> colors.legalSoft to colors.electricGreenOnSoft
                            mu.score >= 48 -> colors.watchSoft to colors.watch
                            else -> colors.criticalSoft to colors.critical
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = mu.archetype.labelFr,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.textPrimary
                                )
                                Surface(
                                    shape = PillShape,
                                    color = pillBg
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = mu.verdictFr,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = pillFg
                                        )
                                        Text(
                                            text = "${mu.score}/100",
                                            style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                                            color = pillFg
                                        )
                                    }
                                }
                            }
                            Text(
                                text = mu.detailFr,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                            if (idx < analysis.archetypeMatchups.lastIndex) {
                                HorizontalDivider(
                                    color = colors.hairline,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Threat Filter Bar
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Menaces ${state.activeRegulation.shortName}",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThreatFilterPill(
                        label = "Toutes (${analysis.threats.size})",
                        selected = selectedFilter == null,
                        activeBg = colors.textPrimary,
                        activeFg = colors.surfaceCard,
                        onClick = { selectedFilter = null }
                    )
                    ThreatFilterPill(
                        label = "Critiques ($critCount)",
                        selected = selectedFilter == ThreatSeverity.CRITICAL,
                        activeBg = colors.critical,
                        activeFg = Color.White,
                        onClick = { selectedFilter = ThreatSeverity.CRITICAL }
                    )
                    ThreatFilterPill(
                        label = "À surveiller ($watchCount)",
                        selected = selectedFilter == ThreatSeverity.WATCH,
                        activeBg = colors.watch,
                        activeFg = Color.White,
                        onClick = { selectedFilter = ThreatSeverity.WATCH }
                    )
                    ThreatFilterPill(
                        label = "Gérées ($okCount)",
                        selected = selectedFilter == ThreatSeverity.HANDLED,
                        activeBg = colors.electricGreen,
                        activeFg = if (colors.isDark) Color(0xFF062113) else Color.White,
                        onClick = { selectedFilter = ThreatSeverity.HANDLED }
                    )
                }
            }
        }

        // 4. Threat Cards
        items(filteredThreats, key = { it.entry.slug }) { threat ->
            val expanded = expandedSlug == threat.entry.slug
            ThreatCard(
                threat = threat,
                state = state,
                expanded = expanded,
                onClick = { expandedSlug = if (expanded) null else threat.entry.slug }
            )
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun ThreatFilterPill(
    label: String,
    selected: Boolean,
    activeBg: Color,
    activeFg: Color,
    onClick: () -> Unit
) {
    val colors = PokeMetaTheme.colors
    Surface(
        modifier = Modifier
            .clip(PillShape)
            .clickable(onClick = onClick),
        shape = PillShape,
        color = if (selected) activeBg else colors.surfaceCard
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) activeFg else colors.textSecondary,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun ThreatCard(
    threat: ThreatAssessment,
    state: AnalyzerUiState,
    expanded: Boolean,
    onClick: () -> Unit
) {
    val colors = PokeMetaTheme.colors
    val (badgeFg, badgeBg) = when (threat.severity) {
        ThreatSeverity.CRITICAL -> colors.critical to colors.criticalSoft
        ThreatSeverity.WATCH -> colors.watch to colors.watchSoft
        ThreatSeverity.HANDLED -> colors.electricGreenOnSoft to colors.legalSoft
    }

    PokeMetaBentoCard(
        shape = BentoCardShape,
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(BentoCardShape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PokemonSprite(
                pokemonId = threat.species.id,
                contentDescription = threat.species.nameFr,
                primaryType = threat.species.types.first(),
                spriteMode = state.spriteMode,
                shiny = false,
                size = 58.dp,
                heldItem = threat.entry.item
            )

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = threat.species.nameFr,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(6.dp))
                    Surface(
                        shape = PillShape,
                        color = badgeBg
                    ) {
                        Text(
                            text = "${threat.severity.labelFr} · ${threat.threatScore}",
                            style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                            color = badgeFg,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    threat.species.types.forEach { TypeBadge(it, compact = true) }
                    Text(
                        text = if(threat.entry.archetype==com.example.data.MetaArchetype.UNCLASSIFIED) "%.2f %%".format(threat.entry.usagePercent) else "Exemple · "+threat.entry.archetype.labelFr,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.mauve,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = threat.justificationFr,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = if (expanded) 5 else 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = "Détails menace",
                tint = colors.textMuted
            )
        }

        if (expanded) {
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = colors.hairline)
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Set standard : ${PokemonDatabase.translateItemToFr(threat.entry.item)} · ${PokemonDatabase.translateAbilityToFr(threat.entry.ability)} · Téra ${threat.entry.teraType.nameFr} · Vit. ${threat.threatSpeed}",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textPrimary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Attaques : ${threat.entry.moves.joinToString(" / ") { PokemonDatabase.findMove(it)?.nameFr ?: it }}",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = SoftChipShape,
                color = colors.electricGreenSoft
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Default.Shield,
                        contentDescription = null,
                        tint = colors.electricGreenOnSoft,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Revenge killers : ${threat.revengeKillers.ifEmpty { listOf("Aucun direct") }.joinToString(", ")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.electricGreenOnSoft
                    )
                }
            }
        }
    }
}
