package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.theme.*
import com.example.viewmodel.AnalyzerUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun TournamentModeScreen(
    state: AnalyzerUiState,
    dossiers: List<TournamentDossier>,
    onCreateDossier: (title: String, dateLabel: String) -> Unit,
    onUpdateDossier: (TournamentDossier) -> Unit,
    onDeleteDossier: (String) -> Unit
) {
    val c = PokeMetaTheme.colors
    var selectedId by remember(dossiers) { mutableStateOf(dossiers.firstOrNull()?.id) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showAddRoundDialog by remember { mutableStateOf(false) }

    val selected = dossiers.firstOrNull { it.id == selectedId }

    if (showCreateDialog) {
        var title by remember { mutableStateOf("") }
        var dateLabel by remember {
            mutableStateOf(SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE).format(Date()))
        }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Nouveau dossier de tournoi") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Nom du tournoi (ex. Régional Lille)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("tournament_input_title")
                    )
                    OutlinedTextField(
                        value = dateLabel,
                        onValueChange = { dateLabel = it },
                        label = { Text("Date") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "Équipe liée : ${state.teamName} (${state.activeRegulation.shortName})",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = title.trim().ifBlank { "Tournoi ${state.activeRegulation.shortName}" }
                        onCreateDossier(clean, dateLabel.trim())
                        showCreateDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = c.buttonPrimaryBg, contentColor = c.buttonPrimaryFg),
                    modifier = Modifier.testTag("tournament_confirm_create")
                ) { Text("Créer") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Annuler", color = c.textSecondary) }
            }
        )
    }

    if (showAddRoundDialog && selected != null) {
        var opponent by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        var outcome by remember { mutableStateOf(RoundOutcome.WIN) }
        AlertDialog(
            onDismissRequest = { showAddRoundDialog = false },
            title = { Text("Saisir un résultat de ronde") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = opponent,
                        onValueChange = { opponent = it },
                        label = { Text("Adversaire / Archétype (ex. Miraidon Balance)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("round_input_opponent")
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        RoundOutcome.entries.forEach { o ->
                            FilterChip(
                                selected = outcome == o,
                                onClick = { outcome = o },
                                label = { Text(o.labelFr) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notes tactiques (leads, points clés)") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val nextRound = TournamentRoundResult(
                            roundNumber = selected.rounds.size + 1,
                            opponentLabel = opponent.trim().ifBlank { "Ronde ${selected.rounds.size + 1}" },
                            outcome = outcome,
                            notes = notes.trim()
                        )
                        onUpdateDossier(
                            selected.copy(
                                rounds = selected.rounds + nextRound,
                                updatedAtEpochMs = System.currentTimeMillis()
                            )
                        )
                        showAddRoundDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = c.buttonPrimaryBg, contentColor = c.buttonPrimaryFg),
                    modifier = Modifier.testTag("round_confirm_save")
                ) { Text("Enregistrer") }
            },
            dismissButton = {
                TextButton(onClick = { showAddRoundDialog = false }) { Text("Annuler", color = c.textSecondary) }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("tournament_mode_screen"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item("header_actions") {
            Button(
                onClick = { showCreateDialog = true },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_new_tournament_dossier"),
                shape = UberButtonShape,
                colors = ButtonDefaults.buttonColors(containerColor = c.buttonPrimaryBg, contentColor = c.buttonPrimaryFg)
            ) {
                Icon(Icons.Outlined.Add, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Nouveau dossier")
            }
        }

        if (dossiers.isEmpty()) {
            item("empty_tournaments") {
                Surface(shape = BentoCardShape, color = c.surfaceCard, border = BorderStroke(1.dp, c.hairline)) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Préparez vos compétitions sans rien oublier", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                        Text(
                            "Créez un dossier de tournoi pour centraliser vos notes de matchups, votre checklist de légalité et vos résultats saisis manuellement.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.textSecondary
                        )
                    }
                }
            }
            return@LazyColumn
        }

        // Dossier selector chips
        item("dossier_selector") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                dossiers.take(5).forEach { d ->
                    FilterChip(
                        selected = d.id == selected?.id,
                        onClick = { selectedId = d.id },
                        label = { Text(d.title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }
            }
        }

        if (selected != null) {
            // Performance summary card
            item("perf_summary") {
                Surface(shape = BentoCardShape, color = c.surfaceCard, border = BorderStroke(1.dp, c.hairline)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(selected.title, style = MaterialTheme.typography.titleLarge, color = c.textPrimary)
                                Text("${selected.eventDateLabel} · ${selected.teamName}", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                            }
                            IconButton(onClick = { onDeleteDossier(selected.id) }) {
                                Icon(Icons.Outlined.Delete, "Supprimer le dossier", tint = c.textPrimary)
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TournamentKpi("Bilan", "${selected.wins}V - ${selected.losses}D - ${selected.draws}N", Modifier.weight(1.2f))
                            TournamentKpi("Taux V.", "${selected.winRatePercent}%", Modifier.weight(0.8f))
                            TournamentKpi("Rondes", "${selected.rounds.size}", Modifier.weight(0.7f))
                        }
                    }
                }
            }

            // Checklist
            item("checklist_card") {
                Surface(shape = BentoCardShape, color = c.surfaceCard, border = BorderStroke(1.dp, c.hairline)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val doneCount = selected.checklist.count { it.checked }
                        Text("Checklist pré-tournoi ($doneCount/${selected.checklist.size})", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                        selected.checklist.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(SoftChipShape)
                                    .clickable {
                                        val nextChecklist = selected.checklist.map {
                                            if (it.id == item.id) it.copy(checked = !it.checked) else it
                                        }
                                        onUpdateDossier(selected.copy(checklist = nextChecklist, updatedAtEpochMs = System.currentTimeMillis()))
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Checkbox(checked = item.checked, onCheckedChange = null)
                                Text(item.labelFr, style = MaterialTheme.typography.bodySmall, color = c.textPrimary)
                            }
                        }
                    }
                }
            }

            // Tactical & Matchup Prep Notes
            item("notes_card") {
                var generalNotes by remember(selected.id) { mutableStateOf(selected.generalNotes) }
                var matchupNotes by remember(selected.id) { mutableStateOf(selected.matchupPrepNotes) }
                Surface(shape = BentoCardShape, color = c.surfaceCard, border = BorderStroke(1.dp, c.hairline)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Notes & préparation des confrontations", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                        OutlinedTextField(
                            value = matchupNotes,
                            onValueChange = { matchupNotes = it },
                            label = { Text("Plans de jeu par matchup (leads, Tera/Méga)") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 3
                        )
                        OutlinedTextField(
                            value = generalNotes,
                            onValueChange = { generalNotes = it },
                            label = { Text("Notes générales de tournoi") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2
                        )
                        Button(
                            onClick = {
                                onUpdateDossier(
                                    selected.copy(
                                        generalNotes = generalNotes,
                                        matchupPrepNotes = matchupNotes,
                                        updatedAtEpochMs = System.currentTimeMillis()
                                    )
                                )
                            },
                            shape = UberButtonShape,
                            colors = ButtonDefaults.buttonColors(containerColor = c.buttonPrimaryBg, contentColor = c.buttonPrimaryFg),
                            modifier = Modifier.align(Alignment.End)
                        ) { Text("Sauvegarder les notes") }
                    }
                }
            }

            // Manual Rounds Log
            item("rounds_header") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Rondes enregistrées (${selected.rounds.size})", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                    TextButton(onClick = { showAddRoundDialog = true }, modifier = Modifier.testTag("btn_add_round")) {
                        Icon(Icons.Outlined.Add, null, Modifier.size(16.dp), tint = c.textPrimary)
                        Spacer(Modifier.width(4.dp))
                        Text("Ajouter une ronde", color = c.textPrimary)
                    }
                }
            }

            items(selected.rounds, key = { it.id }) { round ->
                val badgeColor = when (round.outcome) {
                    RoundOutcome.WIN -> c.electricGreen
                    RoundOutcome.LOSS -> c.critical
                    RoundOutcome.DRAW -> c.mauve
                }
                Surface(shape = BentoSubCardShape, color = c.surfaceCard, border = BorderStroke(1.dp, c.hairline)) {
                    Row(
                        Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            Modifier.size(34.dp).background(badgeColor.copy(alpha = 0.18f), SoftChipShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(round.outcome.code, style = MonoStatStyle, color = badgeColor)
                        }
                        Column(Modifier.weight(1f)) {
                            Text("Ronde ${round.roundNumber} · ${round.opponentLabel}", style = MaterialTheme.typography.titleSmall, color = c.textPrimary)
                            if (round.notes.isNotBlank()) {
                                Text(round.notes, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TournamentKpi(label: String, value: String, modifier: Modifier = Modifier) {
    val c = PokeMetaTheme.colors
    Column(
        modifier = modifier.background(c.surfaceElevated, SoftChipShape).padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
        Text(value, style = MonoStatStyle, color = c.textPrimary)
    }
}

@Composable
internal fun TeamEvolutionScreen(
    state: AnalyzerUiState,
    onSaveSnapshotNow: (label: String, note: String) -> Unit,
    onToggleFavorite: (versionId: String) -> Unit,
    onEditVersionMeta: (versionId: String, newLabel: String, newNote: String) -> Unit,
    onRestoreVersion: (versionId: String) -> Unit
) {
    val c = PokeMetaTheme.colors
    val versions = state.history
    var favoritesOnly by remember { mutableStateOf(false) }
    var showSnapshotDialog by remember { mutableStateOf(false) }
    var editingVersion by remember { mutableStateOf<TeamVersion?>(null) }
    var compareIds by remember { mutableStateOf<Pair<String?, String?>>(null to null) }
    val fmt = remember { SimpleDateFormat("dd/MM HH:mm", Locale.FRANCE) }

    val visibleVersions = remember(versions, favoritesOnly) {
        if (favoritesOnly) versions.filter { it.isFavorite } else versions
    }

    if (showSnapshotDialog) {
        var label by remember { mutableStateOf("Version v${versions.size + 1}") }
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSnapshotDialog = false },
            title = { Text("Enregistrer une version") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Nom de la version") }, singleLine = true)
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note d'évolution (pourquoi ce changement ?)") }, minLines = 2)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveSnapshotNow(label.trim().ifBlank { "Snapshot" }, note.trim())
                        showSnapshotDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = c.buttonPrimaryBg, contentColor = c.buttonPrimaryFg)
                ) { Text("Enregistrer") }
            },
            dismissButton = { TextButton(onClick = { showSnapshotDialog = false }) { Text("Annuler", color = c.textSecondary) } }
        )
    }

    editingVersion?.let { ver ->
        var label by remember(ver.id) { mutableStateOf(ver.label) }
        var note by remember(ver.id) { mutableStateOf(ver.note) }
        AlertDialog(
            onDismissRequest = { editingVersion = null },
            title = { Text("Modifier la version") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Nom") }, singleLine = true)
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note tactique") }, minLines = 2)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onEditVersionMeta(ver.id, label.trim().ifBlank { ver.label }, note.trim())
                        editingVersion = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = c.buttonPrimaryBg, contentColor = c.buttonPrimaryFg)
                ) { Text("Valider") }
            },
            dismissButton = { TextButton(onClick = { editingVersion = null }) { Text("Annuler", color = c.textSecondary) } }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("team_evolution_screen"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item("evo_header") {
            Surface(shape = BentoCardShape, color = c.surfaceCard, border = BorderStroke(1.dp, c.hairline)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Team Evolution · ${state.teamName}", style = MaterialTheme.typography.titleMedium, color = c.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${versions.size} version(s) sauvegardée(s) · Aucune donnée supprimée à l'expiration", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { showSnapshotDialog = true },
                            modifier = Modifier.weight(1f).testTag("btn_save_evolution_snapshot"),
                            shape = UberButtonShape,
                            colors = ButtonDefaults.buttonColors(containerColor = c.buttonPrimaryBg, contentColor = c.buttonPrimaryFg)
                        ) { Text("Créer un jalon") }
                        FilterChip(
                            selected = favoritesOnly,
                            onClick = { favoritesOnly = !favoritesOnly },
                            label = { Text("Favoris") }
                        )
                    }
                }
            }
        }

        // Score Evolution Line Chart
        val scoredPoints = versions.reversed().mapNotNull { v -> v.overallScore?.let { v.label to it } }
        if (scoredPoints.size >= 2) {
            item("score_chart") {
                Surface(shape = BentoCardShape, color = c.surfaceCard, border = BorderStroke(1.dp, c.hairline)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Évolution du score global", style = MaterialTheme.typography.titleSmall, color = c.textPrimary)
                        Canvas(Modifier.fillMaxWidth().height(120.dp)) {
                            val pad = 16.dp.toPx()
                            val w = size.width - pad * 2
                            val h = size.height - pad * 2
                            val path = Path()
                            scoredPoints.forEachIndexed { i, (_, score) ->
                                val x = pad + (w * i / (scoredPoints.size - 1).coerceAtLeast(1))
                                val y = pad + h * (1f - (score.coerceIn(0, 100) / 100f))
                                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                drawCircle(c.electricGreen, 4.dp.toPx(), Offset(x, y))
                            }
                            drawPath(path, c.electricGreen, style = Stroke(width = 2.5.dp.toPx()))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${scoredPoints.first().first} (${scoredPoints.first().second})", style = MonoSmallStyle, color = c.textSecondary)
                            Text("${scoredPoints.last().first} (${scoredPoints.last().second})", style = MonoSmallStyle, color = c.textPrimary)
                        }
                    }
                }
            }
        }

        // Side-by-side comparison if 2 versions chosen
        val vA = versions.firstOrNull { it.id == compareIds.first }
        val vB = versions.firstOrNull { it.id == compareIds.second }
        if (vA != null && vB != null) {
            item("diff_card") {
                val slugsA = vA.draft.members.map { it.species.nameFr }.toSet()
                val slugsB = vB.draft.members.map { it.species.nameFr }.toSet()
                val added = slugsB - slugsA
                val removed = slugsA - slugsB
                Surface(shape = BentoCardShape, color = c.surfaceCard, border = BorderStroke(1.dp, c.hairline)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Comparaison : ${vA.label} → ${vB.label}", style = MaterialTheme.typography.titleSmall, color = c.textPrimary)
                            TextButton(onClick = { compareIds = null to null }) { Text("Fermer", color = c.textSecondary) }
                        }
                        if (added.isNotEmpty()) Text("+ Ajoutés : ${added.joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = c.electricGreen)
                        if (removed.isNotEmpty()) Text("- Retirés : ${removed.joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = c.critical)
                        if (added.isEmpty() && removed.isEmpty()) Text("Mêmes 6 Pokémon (ajustements de sets / objets / spreads).", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                    }
                }
            }
        }

        if (visibleVersions.isEmpty()) {
            item("empty_history") {
                Surface(shape = BentoSubCardShape, color = c.surfaceCard, border = BorderStroke(1.dp, c.hairline)) {
                    Text(
                        "Aucun jalon dans cette vue. Sauvegardez une version pour suivre l'évolution de votre équipe.",
                        Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textSecondary
                    )
                }
            }
        }

        items(visibleVersions, key = { it.id }) { ver ->
            val selectedForCompare = ver.id == compareIds.first || ver.id == compareIds.second
            Surface(
                shape = BentoSubCardShape,
                color = c.surfaceCard,
                border = BorderStroke(if (selectedForCompare) 1.5.dp else 1.dp, if (selectedForCompare) c.textPrimary else c.hairline)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(ver.label, style = MaterialTheme.typography.titleSmall, color = c.textPrimary)
                            Text(
                                buildString {
                                    append(fmt.format(Date(ver.timestamp)))
                                    ver.overallScore?.let { append(" · Score $it/100") }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = c.textMuted
                            )
                        }
                        IconButton(onClick = { onToggleFavorite(ver.id) }) {
                            Icon(
                                imageVector = if (ver.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                contentDescription = "Favori",
                                tint = if (ver.isFavorite) c.proGold else c.textMuted
                            )
                        }
                        IconButton(onClick = { editingVersion = ver }) {
                            Icon(Icons.Outlined.Edit, "Renommer / note", tint = c.textSecondary)
                        }
                    }
                    if (ver.note.isNotBlank()) {
                        Text(ver.note, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                    }
                    Text(
                        ver.draft.members.joinToString(" · ") { it.species.nameFr },
                        style = MaterialTheme.typography.labelSmall,
                        color = c.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                compareIds = when {
                                    compareIds.first == null -> ver.id to null
                                    compareIds.first == ver.id -> null to compareIds.second
                                    else -> compareIds.first to ver.id
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = UberButtonShape,
                            border = BorderStroke(1.dp, c.hairline),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = c.textPrimary)
                        ) { Text(if (selectedForCompare) "Sélectionnée" else "Comparer") }
                        Button(
                            onClick = { onRestoreVersion(ver.id) },
                            modifier = Modifier.weight(1f),
                            shape = UberButtonShape,
                            colors = ButtonDefaults.buttonColors(containerColor = c.buttonPrimaryBg, contentColor = c.buttonPrimaryFg)
                        ) { Text("Restaurer") }
                    }
                }
            }
        }
    }
}
