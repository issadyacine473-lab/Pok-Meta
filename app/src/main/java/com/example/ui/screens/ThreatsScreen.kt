package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import androidx.compose.ui.unit.sp
import com.example.data.PokemonDatabase
import com.example.engine.ThreatAssessment
import com.example.engine.ThreatSeverity
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.AnalyzerUiState
import kotlin.math.roundToInt

@Composable
fun ThreatsScreen(
    state: AnalyzerUiState,
    onRefreshMetaStats: () -> Unit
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
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Esports Competitive Profile Radar & Scores
        item {
            PokeMetaBentoCard(
                contentPadding = PaddingValues(16.dp),
                borderColor = colors.borderGlow
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "PROFIL COMPÉTITIF",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.7.sp
                            ),
                            color = colors.electricGreen
                        )
                        Text(
                            text = state.activeRegulation.nameFr,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .shadow(
                                elevation = 8.dp,
                                shape = BentoSubCardShape,
                                ambientColor = (if (scores.overall >= 75) colors.electricGreen else colors.mauve).copy(alpha = 0.35f)
                            )
                            .clip(BentoSubCardShape)
                            .background(
                                Brush.linearGradient(
                                    if (scores.overall >= 75) {
                                        listOf(colors.electricGreenDeep, colors.electricGreen)
                                    } else {
                                        listOf(colors.mauveDeep, colors.mauve)
                                    }
                                )
                            )
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "GLOBAL",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    letterSpacing = 0.6.sp
                                ),
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Text(
                                text = "${scores.overall}/100",
                                style = MonoLargeStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.ExtraBold),
                                color = Color.White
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
                    if (scores.explanations.defenseFr.isNotBlank()) {
                        Text(scores.explanations.defenseFr, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    }
                    PokeMetaStatGauge("Offense (4 attaques)", scores.offense, accentColor = colors.mauve)
                    PokeMetaStatGauge("Synergie & Rôles", scores.synergy, accentColor = colors.electricGreen)
                    PokeMetaStatGauge("Indice Meta (Top Core)", scores.metaIndex, accentColor = colors.mauve)
                    PokeMetaStatGauge("Indice Anti-Meta (Punition Top 15)", scores.antiMetaIndex, accentColor = colors.electricGreenVivid)
                    if (scores.explanations.overallFr.isNotBlank()) {
                        Surface(
                            shape = SoftChipShape,
                            color = colors.surfaceSubtle,
                            border = BorderStroke(0.8.dp, colors.hairline)
                        ) {
                            Text(
                                text = scores.explanations.overallFr,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }

        // 2. Archetype Matchup Matrix with Expressive Progress Strips
        item {
            PokeMetaBentoCard(contentPadding = PaddingValues(16.dp)) {
                Text(
                    text = "Matchups par archétype",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = colors.textPrimary
                )
                Spacer(Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                    analysis.archetypeMatchups.forEachIndexed { idx, mu ->
                        val (accentColor, pillBg, pillFg) = when {
                            mu.score >= 68 -> Triple(colors.legal, colors.legalSoft, colors.electricGreenOnSoft)
                            mu.score >= 48 -> Triple(colors.watch, colors.watchSoft, colors.watch)
                            else -> Triple(colors.critical, colors.criticalSoft, colors.critical)
                        }
                        val ratio by animateFloatAsState(
                            targetValue = (mu.score / 100f).coerceIn(0.06f, 1f),
                            animationSpec = spring(stiffness = Spring.StiffnessLow),
                            label = "archetypeRatio"
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = mu.archetype.labelFr,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.textPrimary
                                )
                                Surface(
                                    shape = PillShape,
                                    color = pillBg,
                                    border = BorderStroke(0.8.dp, accentColor.copy(alpha = 0.40f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = mu.verdictFr,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = pillFg
                                        )
                                        Text(
                                            text = "${mu.score}%",
                                            style = MonoSmallStyle.copy(fontWeight = FontWeight.ExtraBold),
                                            color = pillFg
                                        )
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(PillShape)
                                    .background(colors.surfaceMuted)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(ratio)
                                        .clip(PillShape)
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(accentColor.darken(0.10f), accentColor.lighten(0.18f))
                                            )
                                        )
                                )
                            }
                            Text(
                                text = mu.detailFr,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                            if (idx < analysis.archetypeMatchups.lastIndex) {
                                HorizontalDivider(
                                    color = colors.hairline,
                                    modifier = Modifier.padding(top = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Threat Filter Bar + Live Meta Provenance
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Menaces ${state.activeRegulation.shortName} (100 % légales)",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = colors.textPrimary
                        )
                        Text(
                            text = "${state.metaSyncMetadata.sourceLabelFr} · ${state.metaSyncMetadata.lastUpdatedLabelFr}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .bounceClick(onClick = onRefreshMetaStats),
                        shape = CircleShape,
                        color = colors.surfaceCard,
                        border = BorderStroke(1.dp, colors.mauve.copy(alpha = 0.40f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Actualiser les statistiques Meta",
                                tint = colors.mauve,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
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
                        activeFg = if (colors.isDark) Color(0xFF042216) else Color.White,
                        onClick = { selectedFilter = ThreatSeverity.HANDLED }
                    )
                }
            }
        }

        // 4. Elemental-Accented Threat Cards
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
            .then(
                if (selected) Modifier.shadow(6.dp, PillShape, ambientColor = activeBg.copy(alpha = 0.40f))
                else Modifier
            )
            .clip(PillShape)
            .bounceClick(onClick = onClick),
        shape = PillShape,
        color = if (selected) activeBg else colors.surfaceCard,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) activeBg else colors.hairline
        )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
            ),
            color = if (selected) activeFg else colors.textSecondary,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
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
    val primaryType = threat.species.types.first()
    val secondaryType = threat.species.types.getOrNull(1)
    val (severityAccent, badgeFg, badgeBg) = when (threat.severity) {
        ThreatSeverity.CRITICAL -> Triple(colors.critical, colors.critical, colors.criticalSoft)
        ThreatSeverity.WATCH -> Triple(colors.watch, colors.watch, colors.watchSoft)
        ThreatSeverity.HANDLED -> Triple(colors.legal, colors.electricGreenOnSoft, colors.legalSoft)
    }

    PokeMetaBentoCard(
        shape = BentoCardShape,
        borderColor = if (threat.severity == ThreatSeverity.CRITICAL) {
            colors.critical.copy(alpha = 0.45f)
        } else {
            primaryType.color.copy(alpha = 0.34f)
        },
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(BentoCardShape)
            .bounceClick(pressedScale = 0.985f, onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            primaryType.color.copy(alpha = if (colors.isDark) 0.22f else 0.12f),
                            (secondaryType?.color ?: primaryType.color).copy(alpha = if (colors.isDark) 0.06f else 0.03f),
                            Color.Transparent
                        )
                    )
                )
        ) {
            // Left vertical elemental accent bar
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(4.5.dp)
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(primaryType.color, secondaryType?.color ?: severityAccent)
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 12.dp, top = 12.dp, bottom = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PokemonSprite(
                        pokemonId = threat.species.id,
                        contentDescription = threat.species.nameFr,
                        primaryType = primaryType,
                        spriteMode = state.spriteMode,
                        shiny = false,
                        size = 66.dp,
                        heldItem = threat.entry.item,
                        showWatermark = true
                    )

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = threat.species.nameFr,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(6.dp))
                            Surface(
                                shape = PillShape,
                                color = badgeBg,
                                border = BorderStroke(0.9.dp, severityAccent.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "${threat.severity.labelFr} · ${threat.threatScore}",
                                    style = MonoSmallStyle.copy(fontWeight = FontWeight.ExtraBold),
                                    color = badgeFg,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            threat.species.types.forEach { TypeBadge(it, compact = true) }
                            Text(
                                text = "${threat.entry.usagePercent}% · ${threat.entry.archetype.labelFr}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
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

                AnimatedVisibility(
                    visible = expanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column {
                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider(color = colors.hairline)
                        Spacer(Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = SoftChipShape,
                                color = colors.surfaceSubtle,
                                border = BorderStroke(0.8.dp, colors.hairline),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = buildString {
                                        append("${PokemonDatabase.translateItemToFr(threat.entry.item)} · ${PokemonDatabase.translateAbilityToFr(threat.entry.ability)}")
                                        if (state.activeRegulation.allowTera) append(" · Téra ${threat.entry.teraType.nameFr}")
                                        append(" · Vit. ${threat.threatSpeed}")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }

                            if (threat.maxDamagePercentOnTeam > 0.0) {
                                Surface(
                                    shape = SoftChipShape,
                                    color = colors.criticalSoft,
                                    border = BorderStroke(0.9.dp, colors.critical.copy(alpha = 0.45f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Whatshot,
                                            contentDescription = null,
                                            tint = colors.critical,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "${threat.maxDamagePercentOnTeam.roundToInt()}%",
                                            style = MonoSmallStyle.copy(fontWeight = FontWeight.ExtraBold),
                                            color = colors.critical
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = buildString {
                                append("Attaques : ${threat.entry.moves.joinToString(" / ") { PokemonDatabase.findMove(it)?.nameFr ?: it }}")
                                threat.mostThreatenedSlotFr?.let { append(" · Cible la plus exposée : $it") }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            shape = SoftChipShape,
                            color = colors.electricGreenSoft,
                            border = BorderStroke(0.9.dp, colors.electricGreen.copy(alpha = 0.40f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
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
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.electricGreenOnSoft
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
