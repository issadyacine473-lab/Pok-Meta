package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.PokemonDatabase
import com.example.engine.MicroAdjustment
import com.example.engine.ReplacementCandidate
import com.example.model.TeamMember
import com.example.ui.components.FormatLogo
import com.example.ui.components.PokemonSprite
import com.example.ui.theme.*
import com.example.viewmodel.AnalyzerUiState

@Composable
fun RecommendationsScreen(
    state: AnalyzerUiState,
    onApplyMicroAdjustment: (MicroAdjustment) -> Unit,
    onApplyReplacement: (ReplacementCandidate) -> Unit,
    onOpenHistory: () -> Unit = {}
) {
    val c = PokeMetaTheme.colors
    val analysis = state.analysis
    val source = state.members.find { it.uid == analysis.weakestLinkUid }
    val candidates = analysis.metaReplacements + analysis.antiMetaReplacements
    // Re-resolve a visible suggestion after a background refresh. Never apply an old simulation.
    var selected by remember(state.members, state.activeRegulation) { mutableStateOf<String?>(null) }
    val selectedCandidate = candidates.find { it.candidateMember.species.slug == selected }
    if (source != null && selectedCandidate != null) {
        ComparisonSheet(source, selectedCandidate, state, onDismiss = { selected = null }) {
            selected = null
            onApplyReplacement(selectedCandidate)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("recommendations_screen"),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item("focus") {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (source != null) {
                    MemberArt(source, state, 56)
                    Column(Modifier.weight(1f)) {
                        Text("À renforcer", color = c.textSecondary, style = MaterialTheme.typography.labelLarge)
                        Text(source.species.nameFr, color = c.textPrimary, style = MaterialTheme.typography.headlineSmall)
                    }
                } else {
                    Text("Conseils", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                }
                HistoryButton(onOpenHistory, Modifier.background(c.surfaceCard, PillShape))
            }
            if (source != null) {
                Text(analysis.weakestLinkReasonFr.orEmpty(), Modifier.padding(top = 6.dp),
                    color = c.textSecondary, style = MaterialTheme.typography.bodyMedium)
            }
        }
        if (state.members.isEmpty()) {
            emptyAnalysis()
            return@LazyColumn
        }
        if (state.isAnalyzing && (source == null || state.analysis.speed.rolesByMemberUid.keys != state.members.map { it.uid }.toSet())) {
            analysisLoadingCard("Recherche des meilleurs remplaçants…")
            return@LazyColumn
        }
        if (candidates.isEmpty() && analysis.microAdjustments.isEmpty()) {
            item {
                Text(if (state.members.all { it.isLocked }) "Déverrouille un Pokémon pour obtenir des conseils."
                    else "Aucun changement proposé pour cette équipe.", color = c.textSecondary)
            }
        }
        if (analysis.metaReplacements.isNotEmpty()) {
            item("meta") {
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Remplaçants méta", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                    FormatLogo(state.activeRegulation.id, Modifier.size(20.dp))
                    Text(state.activeRegulation.shortName, Modifier.padding(start = 5.dp),
                        color = c.textSecondary, style = MaterialTheme.typography.labelMedium)
                }
            }
            items(analysis.metaReplacements, key = { "meta_${it.candidateMember.species.slug}" }) { item ->
                ReplacementCard(item, state) { selected = item.candidateMember.species.slug }
            }
        }
        if (analysis.microAdjustments.isNotEmpty()) {
            item("adjustments") {
                Text("Ajustements", Modifier.padding(top = 6.dp), style = MaterialTheme.typography.titleLarge)
                Column(Modifier.padding(top = 10.dp).background(c.surfaceCard, BentoCardShape).padding(16.dp)) {
                    analysis.microAdjustments.forEachIndexed { index, adj ->
                        if (index != 0) HorizontalDivider(Modifier.padding(vertical = 10.dp), color = c.hairline)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(adj.titleFr, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                            TextButton(onClick = { onApplyMicroAdjustment(adj) },
                                enabled = !state.isAnalyzing && state.members.any { it.uid == adj.memberUid && !it.isLocked }) {
                                Text("Appliquer", color = c.textPrimary)
                            }
                        }
                        Text(adj.rationaleFr, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                    }
                }
            }
        }
        if (analysis.antiMetaReplacements.isNotEmpty()) {
            item("anti") {
                Text("Choix anti-méta", Modifier.padding(top = 6.dp), style = MaterialTheme.typography.titleLarge)
            }
            items(analysis.antiMetaReplacements, key = { "anti_${it.candidateMember.species.slug}" }) { item ->
                ReplacementCard(item, state) { selected = item.candidateMember.species.slug }
            }
        }
    }
}

@Composable
internal fun MemberArt(member: TeamMember, state: AnalyzerUiState, size: Int) {
    PokemonSprite(
        member.activeSpriteId, member.species.nameFr,
        member.activeTypes.firstOrNull() ?: com.example.model.PokemonType.NORMAL,
        state.spriteMode, state.shinyEnabled || member.isShiny, size = size.dp, clean = true
    )
}

@Composable
private fun ReplacementCard(rep: ReplacementCandidate, state: AnalyzerUiState, onDetails: () -> Unit) {
    val c = PokeMetaTheme.colors
    val member = rep.candidateMember
    Column(Modifier.fillMaxWidth().clip(BentoCardShape).background(c.surfaceCard)
        .clickable(onClickLabel = "Voir les détails", onClick = onDetails)
        .testTag("compare_${member.species.slug}").padding(horizontal = 16.dp, vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MemberArt(member, state, 68)
            Column(Modifier.weight(1f)) {
                Text(member.species.nameFr, style = MaterialTheme.typography.titleLarge, color = c.textPrimary)
                Text(listOf(PokemonDatabase.translateAbilityToFr(member.ability),
                    PokemonDatabase.translateItemToFr(member.item)).filter { it.isNotBlank() }.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
            }
        }
        Text(rep.rationaleFr, Modifier.padding(top = 6.dp, bottom = 12.dp), color = c.textPrimary,
            style = MaterialTheme.typography.bodyLarge)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val (metric, delta) = listOf(
                "Défense" to rep.afterScores.defense - rep.beforeScores.defense,
                "Attaque" to rep.afterScores.offense - rep.beforeScores.offense,
                "Synergie" to rep.afterScores.synergy - rep.beforeScores.synergy,
                "Score" to rep.afterScores.overall - rep.beforeScores.overall
            ).maxBy { it.second }
            if (delta != 0) {
                val improved = delta > 0
                Text("$metric ${if (improved) "+" else "−"}${kotlin.math.abs(delta)}",
                    modifier = Modifier.background(if (improved) c.electricGreenSoft else c.mauveSoft, PillShape)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    color = if (improved) c.electricGreenOnSoft else c.mauveOnSoft,
                    style = MaterialTheme.typography.labelMedium)
            }
            Spacer(Modifier.weight(1f))
            Text("Voir les détails", color = c.textPrimary, fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelLarge)
            Icon(Icons.AutoMirrored.Filled.ArrowForward, null, Modifier.size(18.dp), tint = c.textPrimary)
        }
    }
}
