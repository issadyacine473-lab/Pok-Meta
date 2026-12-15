package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.RegulationsCatalog
import com.example.data.TeamVersion
import com.example.ui.components.FormatLogo
import com.example.ui.theme.*
import com.example.viewmodel.AnalyzerUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun HistoryButton(onOpen: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(onClick = onOpen, modifier = modifier.testTag("open_history")) {
        Icon(Icons.Outlined.History, "Historique de l’équipe", tint = PokeMetaTheme.colors.textPrimary)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TeamHistorySheet(
    state: AnalyzerUiState, onDismiss: () -> Unit, onSelect: (String) -> Unit
) {
    val c = PokeMetaTheme.colors
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = c.canvasBg, contentColor = c.textPrimary) {
        SheetHeading("Historique", onDismiss)
        Text("Chaque version montre « ${state.teamName} » avant le changement indiqué. Les 5 plus récentes sont conservées sur cet appareil.",
            Modifier.padding(horizontal = 20.dp, vertical = 6.dp), color = c.textSecondary,
            style = MaterialTheme.typography.bodyMedium)
        LazyColumn(Modifier.fillMaxWidth().weight(1f, fill = false).testTag("team_history"),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (state.history.isEmpty()) {
                item {
                    Text("Applique un conseil pour conserver ta première version ici.",
                        Modifier.fillMaxWidth().background(c.surfaceCard, BentoSubCardShape).padding(18.dp))
                }
            }
            items(state.history, key = { it.id }) { version ->
                Column(Modifier.fillMaxWidth().clip(BentoSubCardShape).background(c.surfaceCard)
                    .clickable(onClickLabel = "Restaurer cette version") { onSelect(version.id) }
                    .testTag("version_${version.id}").padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(version.label, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Restaurer", tint = c.mauve)
                    }
                    VersionPreview(state, version)
                }
            }
        }
    }
}

@Composable
private fun VersionPreview(state: AnalyzerUiState, version: TeamVersion) {
    val c = PokeMetaTheme.colors
    val draft = version.draft
    val rules = draft.customRules ?: RegulationsCatalog.findById(draft.regulationId, state.customRegulation)
    val date = SimpleDateFormat("d MMM 'à' HH:mm", Locale.FRANCE).format(Date(version.timestamp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        FormatLogo(rules.id, Modifier.size(17.dp))
        Text("${rules.shortName} · $date", Modifier.padding(start = 6.dp),
            style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
    }
    if (draft.members.isEmpty()) {
        Text("Équipe vide", color = c.textSecondary)
    } else {
        Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
            repeat(6) { index ->
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    draft.members.getOrNull(index)?.let { MemberArt(it, state, 46) }
                }
            }
        }
    }
}

@Composable
internal fun RestoreTeamDialog(
    state: AnalyzerUiState, version: TeamVersion, onDismiss: () -> Unit, onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PokeMetaTheme.colors.surfaceCard,
        title = { Text("Restaurer cette version ?") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                VersionPreview(state, version)
                Text("Toute l’équipe retrouvera son état précédent, y compris les autres Pokémon que tu as modifiés depuis.")
                Text("Ton brouillon actuel sera conservé dans l’historique.", color = PokeMetaTheme.colors.mauve)
            }
        },
        confirmButton = {
            Button(onClick = onConfirm, modifier = Modifier.testTag("confirm_restore")) { Text("Restaurer") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } }
    )
}
