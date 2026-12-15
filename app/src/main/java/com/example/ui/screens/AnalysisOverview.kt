package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.*
import com.example.model.*
import com.example.ui.components.PokemonSprite
import com.example.ui.components.PokemonTypeLogo
import com.example.ui.theme.*
import com.example.viewmodel.AnalyzerUiState

internal fun LazyListScope.emptyAnalysis() {
    item {
        Column(Modifier.fillMaxWidth().background(PokeMetaTheme.colors.surfaceCard, BentoCardShape).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Outlined.Analytics, null, Modifier.size(36.dp), tint = PokeMetaTheme.colors.electricGreen)
            Text("Ton équipe à la loupe", style = MaterialTheme.typography.headlineMedium)
            Text("Ajoute un Pokémon dans Équipe ou choisis un modèle dans Créer pour obtenir une analyse.",
                color = PokeMetaTheme.colors.textSecondary)
        }
    }
}

internal fun LazyListScope.analysisLoadingCard(
    subtitle: String = "Calcul des affinités, vitesses et menaces…"
) {
    item("analysis_loading") {
        val c = PokeMetaTheme.colors
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(c.surfaceCard, BentoCardShape)
                .padding(20.dp)
                .testTag("analysis_loading_card"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            CircularProgressIndicator(
                color = c.electricGreen,
                strokeWidth = 2.6.dp,
                modifier = Modifier.size(24.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Analyse de l’équipe en cours…",
                    style = MaterialTheme.typography.titleMedium,
                    color = c.textPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary
                )
            }
        }
    }
}

private enum class Lens(val label: String) {
    WEAK("Faiblesses"), RESIST("Résistances"), IMMUNE("Immunités");

    fun count(row: TypeRowSummary) = when (this) {
        WEAK -> row.weakCount
        RESIST -> row.resistCount
        IMMUNE -> row.immuneCount
    }

    fun matches(multiplier: Double) = when (this) {
        WEAK -> multiplier > 1
        RESIST -> multiplier > 0 && multiplier < 1
        IMMUNE -> multiplier == 0.0
    }
}

@Composable
internal fun CoverageOverview(state: AnalyzerUiState, onType: (PokemonType?) -> Unit) {
    val c = PokeMetaTheme.colors
    val analysis = state.analysis
    val scores = analysis.scores
    var lens by rememberSaveable { mutableStateOf(Lens.WEAK) }
    var all by rememberSaveable { mutableStateOf(false) }
    val barColor = when (lens) {
        Lens.WEAK -> c.mauve
        Lens.RESIST -> c.electricGreen
        Lens.IMMUNE -> c.textPrimary
    }
    val ordered = remember(analysis.affinity, lens) {
        analysis.affinity.rows.sortedByDescending(lens::count).filter { lens.count(it) > 0 }
    }
    Column(Modifier.fillMaxWidth().background(c.surfaceCard, BentoCardShape).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Vue d’ensemble", style = MaterialTheme.typography.headlineMedium)
                Text(state.teamName, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text("${scores.overall}/100", Modifier.background(c.electricGreenSoft, PillShape)
                .padding(horizontal = 12.dp, vertical = 7.dp), style = MaterialTheme.typography.titleMedium, color = c.electricGreenOnSoft)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(Triple("Défense", scores.defense, c.electricGreen), Triple("Attaque", scores.offense, c.textPrimary),
                Triple("Synergie", scores.synergy, c.mauve)).forEach { (name, value, color) ->
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(name, style = MaterialTheme.typography.labelLarge, color = c.textSecondary)
                    Text("$value", style = MaterialTheme.typography.titleLarge)
                    MetricBar(value / 100f, color, Modifier.fillMaxWidth())
                }
            }
        }
        Row(Modifier.fillMaxWidth().selectableGroup().background(c.canvasBg, BentoSubCardShape).padding(3.dp)) {
            Lens.entries.forEach { option ->
                val selected = lens == option
                Text(option.label, Modifier.weight(if (option == Lens.RESIST) 1.14f else 1f)
                    .clip(BentoSubCardShape).background(if (selected) c.textPrimary else Color.Transparent)
                    .selectable(selected, role = Role.Tab) {
                        lens = option
                        all = false
                        onType(null)
                    }.testTag("coverage_$option").heightIn(min = 48.dp).wrapContentHeight(),
                    color = if (selected) c.surfaceCard else c.textSecondary,
                    style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
            }
        }
        if (ordered.isEmpty()) Text("Aucun type dans cette catégorie.", color = c.textSecondary)
        val visible = if (all) ordered else ordered.take(3)
        Column {
            visible.forEach { row ->
                val type = row.attackingType
                val open = state.selectedAffinityType == type
                val count = lens.count(row)
                Row(Modifier.fillMaxWidth().clip(BentoSubCardShape).clickable { onType(type) }
                    .testTag("coverage_type_${type.id}").heightIn(min = 48.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    PokemonTypeLogo(type, size = 25.dp, withBadgeCircle = true)
                    Text(type.nameFr, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                    MetricBar(count.toFloat() / state.members.size.coerceAtLeast(1), barColor, Modifier.weight(1.05f))
                    Text("$count/${state.members.size}", style = MaterialTheme.typography.labelLarge)
                    Icon(if (open) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        if (open) "Réduire" else "Voir les Pokémon", Modifier.size(18.dp), tint = c.textSecondary)
                }
                if (open) {
                    state.members.forEachIndexed { index, member ->
                        val factor = row.multipliersBySlot.getOrNull(index) ?: 1.0
                        if (lens.matches(factor)) {
                            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PokemonSprite(member.activeSpriteId, member.species.nameFr,
                                    member.activeTypes.firstOrNull() ?: PokemonType.NORMAL, state.spriteMode,
                                    member.isShiny || state.shinyEnabled, size = 42.dp, clean = true)
                                Text(member.species.nameFr, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                Text("×${factor.toString().removeSuffix(".0").replace('.', ',')}", style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }
            }
            if (ordered.size > 3) TextButton(onClick = { all = !all }, modifier = Modifier.fillMaxWidth()) {
                Text(if (all) "Réduire" else "Afficher les ${ordered.size} types")
            }
        }
    }
}

@Composable
internal fun SpeedOverview(state: AnalyzerUiState) {
    val c = PokeMetaTheme.colors
    val entries = state.analysis.speed.entries.filter { it.isUserTeam }
    val max = entries.maxOfOrNull { it.effectiveSpeed }?.coerceAtLeast(1) ?: 1
    Column(Modifier.fillMaxWidth().background(c.surfaceCard, BentoCardShape).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(if (state.trickRoomActive) "Sous Distorsion" else "Ordre de vitesse",
            style = MaterialTheme.typography.headlineMedium)
        Text("À priorité égale", style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
        entries.forEach { entry ->
            val owner = state.members.find { "team_${it.uid}" == entry.id }
            val type = entry.types.firstOrNull() ?: PokemonType.NORMAL
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                PokemonSprite(entry.pokemonId, entry.nameFr, type, state.spriteMode,
                    state.shinyEnabled || owner?.isShiny == true, size = 40.dp, clean = true)
                Text(entry.nameFr, Modifier.weight(1.1f), maxLines = 2, overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelLarge)
                MetricBar(entry.effectiveSpeed.toFloat() / max, c.mauve, Modifier.weight(1f))
                Text("${entry.effectiveSpeed}", Modifier.width(36.dp), textAlign = TextAlign.End,
                    style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
