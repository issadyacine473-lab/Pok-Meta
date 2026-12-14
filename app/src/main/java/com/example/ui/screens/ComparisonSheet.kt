package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.PokemonDatabase
import com.example.engine.ReplacementCandidate
import com.example.engine.ThreatChange
import com.example.model.TeamMember
import com.example.ui.components.UberPrimaryButton
import com.example.ui.theme.*
import com.example.viewmodel.AnalyzerUiState

@Composable
internal fun SheetHeading(title: String, onDismiss: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
        IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, "Fermer") }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ComparisonSheet(
    current: TeamMember, suggestion: ReplacementCandidate, state: AnalyzerUiState,
    onDismiss: () -> Unit, onConfirm: () -> Unit
) {
    val c = PokeMetaTheme.colors
    val before = suggestion.beforeScores
    val after = suggestion.afterScores
    ModalBottomSheet(
        onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = c.surfaceCard, contentColor = c.textPrimary,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(.94f).testTag("comparison_sheet")) {
            SheetHeading("Comparaison", onDismiss)
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())
                .testTag("comparison_scroll").padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CompareMember(current, state, false, Modifier.weight(1f))
                    CompareMember(suggestion.candidateMember, state, true, Modifier.weight(1f))
                }
                Text(suggestion.rationaleFr, style = MaterialTheme.typography.bodyLarge)
                Column(Modifier.fillMaxWidth().background(c.surfaceSubtle, BentoSubCardShape)
                    .padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        listOf("Indicateur", "Avant", "Après", "Écart").forEachIndexed { i, label ->
                            Text(label, Modifier.weight(if (i == 0) 2.3f else 1f),
                                textAlign = if (i == 0) TextAlign.Start else TextAlign.Center,
                                style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                        }
                    }
                    StatRow("Défense", before.defense, after.defense)
                    StatRow("Attaque", before.offense, after.offense)
                    StatRow("Synergie", before.synergy, after.synergy)
                    StatRow("Menaces critiques", suggestion.criticalThreatsBefore, suggestion.criticalThreatsAfter, true)
                    HorizontalDivider(Modifier.padding(vertical = 5.dp), color = c.hairline)
                    StatRow("Score global", before.overall, after.overall)
                }
                val (better, worse) = suggestion.threatChanges.partition { it.improved }
                if (better.isEmpty() && worse.isEmpty()) {
                    Text("Aucun adversaire ne change de niveau de menace.", color = c.textSecondary)
                }
                ThreatSection("Mieux gérés", better)
                ThreatSection("Plus difficiles à gérer", worse)
                Text("Simulation en ${state.activeRegulation.shortName} avec tes conditions de combat. " +
                    "${suggestion.candidateMember.species.nameFr} apparaît dans " +
                    "${suggestion.usagePercent.toString().replace('.', ',')} % des équipes du jeu de données.",
                    style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
            }
            HorizontalDivider(color = c.hairline)
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                UberPrimaryButton("Remplacer dans le brouillon", onConfirm,
                    Modifier.fillMaxWidth().testTag("confirm_replacement"),
                    enabled = !state.isAnalyzing && !current.isLocked && current.uid == suggestion.replaceMemberUid)
                Text("Ta version actuelle sera conservée dans l’historique.", Modifier.padding(top = 6.dp),
                    style = MaterialTheme.typography.bodySmall, color = c.textSecondary, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun CompareMember(member: TeamMember, state: AnalyzerUiState, proposed: Boolean, modifier: Modifier) {
    val c = PokeMetaTheme.colors
    Column(modifier.background(if (proposed) c.electricGreenSoft else c.mauveSoft, BentoSubCardShape)
        .padding(horizontal = 6.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(if (proposed) "Proposé" else "Actuel", style = MaterialTheme.typography.labelLarge,
            color = if (proposed) c.electricGreenOnSoft else c.mauveOnSoft)
        MemberArt(member, state, 72)
        Text(member.species.nameFr, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Text(PokemonDatabase.translateItemToFr(member.item).ifBlank { "Sans objet" },
            style = MaterialTheme.typography.bodySmall, color = c.textSecondary, textAlign = TextAlign.Center)
    }
}

@Composable
private fun StatRow(label: String, before: Int, after: Int, fewerIsBetter: Boolean = false) {
    val c = PokeMetaTheme.colors
    val diff = after - before
    val good = if (fewerIsBetter) diff < 0 else diff > 0
    val bg = if (diff == 0) c.surfaceSubtle else if (good) c.electricGreenSoft else c.mauveSoft
    val ink = if (diff == 0) c.textSecondary else if (good) c.electricGreenOnSoft else c.mauveOnSoft
    Row(Modifier.fillMaxWidth().heightIn(min = 34.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(2.3f), style = MaterialTheme.typography.bodyMedium)
        Text(before.toString(), Modifier.weight(1f), textAlign = TextAlign.Center, color = c.textSecondary)
        Text(after.toString(), Modifier.weight(1f), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
        Text(when { diff > 0 -> "+$diff"; diff == 0 -> "="; else -> "−${-diff}" },
            modifier = Modifier.weight(1f).background(bg, PillShape).padding(vertical = 3.dp),
            textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium, color = ink)
    }
}

@Composable
private fun ThreatSection(title: String, changes: List<ThreatChange>) {
    if (changes.isEmpty()) return
    val c = PokeMetaTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium,
            color = if (changes.first().improved) c.electricGreen else c.mauve)
        changes.groupBy { it.reason }.forEach { (reason, group) ->
            Column(Modifier.fillMaxWidth().background(c.surfaceSubtle, BentoSubCardShape).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(reason, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                group.groupBy { it.before to it.after }.forEach { (levels, matches) ->
                    HorizontalDivider(color = c.hairline)
                    Text(matches.joinToString(", ") { it.name }, style = MaterialTheme.typography.titleSmall)
                    Text("${levels.first.labelFr} → ${levels.second.labelFr}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (group.first().improved) c.electricGreen else c.mauve)
                }
            }
        }
    }
}
