package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.RegulationsCatalog
import com.example.engine.*
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.AnalyzerUiState
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
fun TeamScreen(
    state: AnalyzerUiState,
    onOpenPokedexForAdd: () -> Unit,
    onEditMember: (TeamMember, Int) -> Unit,
    onUpdate: (TeamMember) -> Unit,
    onMove: (String, Int) -> Unit,
    onRemoveMember: (String) -> Unit,
    onToggleLock: (String) -> Unit,
    onToggleTera: (String) -> Unit,
    onToggleMega: (String) -> Unit,
    onOpenImportExport: () -> Unit,
    onOpenShare: () -> Unit,
    onOpenSaveTeam: () -> Unit,
    onOpenSavedTeamsList: () -> Unit,
    onOpenCustomRuleset: () -> Unit,
    onStartNewEmptyTeam: () -> Unit,
    onOpenAiTeamBuilder: () -> Unit,
    onOpenPublishTeam: (() -> Unit)?,
    onDismissAiStrategy: () -> Unit,
    onRefreshChampionsRegulation: () -> Unit,
    onOpenHistory: () -> Unit = {},
    onReplaceMemberSlot: (Int) -> Unit = {},
    onAdaptTeamToFormat: () -> Unit = {},
    onSelectRegulation: (String) -> Unit = {}
) {
    val colors = PokeMetaTheme.colors
    var showIssuesDetail by rememberSaveable { mutableStateOf(false) }
    val validation = state.analysis.validation

    var selected by rememberSaveable { mutableStateOf("") }
    val member = state.members.find { it.uid == selected } ?: state.members.firstOrNull()
    var section by rememberSaveable { mutableIntStateOf(0) }
    var menu by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf<TeamMember?>(null) }
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val rules = state.activeRegulation
    LazyColumn(
        state = list,
        modifier = Modifier.fillMaxSize().testTag("team_screen_list"),
        contentPadding = PaddingValues(bottom = 26.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item("team_title") {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 6.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).clip(BentoSubCardShape).clickable(onClick = onOpenSaveTeam)
                    .heightIn(min = 48.dp), verticalArrangement = Arrangement.Center) {
                    Text(state.teamName, style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(buildString {
                        append(rules.shortName)
                        if (state.members.isNotEmpty() && !state.isAnalyzing) append(" · ${state.analysis.scores.overall}/100")
                        if (state.hasUnsavedChanges) append(" · Brouillon")
                    }, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                }
                HistoryButton(onOpenHistory)
                IconButton(modifier = Modifier.testTag("btn_save_team"),
                    onClick = onOpenSaveTeam, enabled = state.members.isNotEmpty()) {
                    Icon(Icons.Outlined.BookmarkAdd, "Sauvegarder")
                }
                Box {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreHoriz, "Actions de l’équipe") }
                    DropdownMenu(menu, { menu = false }) {
                        val actions = listOfNotNull(
                            Triple("Mes équipes", "btn_saved_teams", onOpenSavedTeamsList),
                            Triple("Nouvelle équipe", "btn_new_empty_team", onStartNewEmptyTeam),
                            Triple("Poképaste", "btn_pokepaste", onOpenImportExport),
                            if (member != null) Triple("Partager", "btn_share_team", onOpenShare) else null,
                            if (member != null && onOpenPublishTeam != null) Triple("Publier", "btn_team_publish", onOpenPublishTeam) else null,
                            Triple("Règles personnalisées", "btn_custom_rules", onOpenCustomRuleset),
                            Triple("Générer avec l’IA", "btn_team_ai_builder", onOpenAiTeamBuilder)
                        )
                        actions.forEach { (label, tag, action) ->
                            DropdownMenuItem(text = { Text(label) }, modifier = Modifier.testTag(tag),
                                onClick = { menu = false; action() })
                        }
                    }
                }
            }
        }
        stickyHeader(key = "team_roster") {
            Roster(state, member?.uid, { id, target -> selected = id; onMove(id, target) }, onOpenPokedexForAdd) {
                selected = it
                if (list.firstVisibleItemIndex > 0) scope.launch { list.scrollToItem(1) }
            }
        }
        if (validation.status == ValidationStatus.NON_CONFORME) {
            item("non_compliant_alert") {
                val bestCompatible = validation.compatibleRegulationIds.firstOrNull()?.let { id ->
                    RegulationsCatalog.findById(id, state.customRegulation)
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("compliance_banner"),
                    shape = BentoSubCardShape,
                    color = colors.surfaceCard,
                    border = BorderStroke(1.dp, colors.critical.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ErrorOutline,
                                contentDescription = validation.summaryFr,
                                tint = colors.critical,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Équipe non conforme · ${rules.shortName}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${validation.errorCount} problème${if (validation.errorCount > 1) "s" else ""} détecté${if (validation.errorCount > 1) "s" else ""} · Touche une ligne pour corriger",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary
                                )
                            }
                        }
                        HorizontalDivider(color = colors.hairline)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            validation.issues.filter { it.severity == IssueSeverity.ERROR }.forEach { issue ->
                                val targetMember = state.members.getOrNull(issue.slotIndex)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(SoftChipShape)
                                        .then(
                                            if (targetMember != null) {
                                                Modifier.clickable {
                                                    selected = targetMember.uid
                                                    section = 0
                                                }
                                            } else Modifier
                                        )
                                        .heightIn(min = 48.dp)
                                        .padding(horizontal = 6.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Cancel,
                                        contentDescription = null,
                                        tint = colors.critical,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = issue.messageFr,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (targetMember != null) {
                                        Icon(
                                            imageVector = Icons.Default.ChevronRight,
                                            contentDescription = "Voir ${targetMember.species.nameFr}",
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            UberPrimaryButton(
                                text = "Adapter l'équipe à ${rules.shortName}",
                                onClick = onAdaptTeamToFormat,
                                modifier = Modifier.fillMaxWidth().testTag("btn_adapt_team_format"),
                                leadingIcon = Icons.Default.AutoFixHigh
                            )
                            if (bestCompatible != null) {
                                UberSecondaryButton(
                                    text = "Passer en ${bestCompatible.shortName}",
                                    onClick = { onSelectRegulation(bestCompatible.id) },
                                    modifier = Modifier.fillMaxWidth().testTag("btn_switch_compatible_format")
                                )
                            }
                        }
                    }
                }
            }
        }
        item("team_detail") {
            Box(Modifier.padding(horizontal = 16.dp)) {
                if (member == null) {
                    Column(Modifier.fillMaxWidth().background(colors.surfaceCard, BentoCardShape).padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Choisis ton premier Pokémon", style = MaterialTheme.typography.headlineMedium)
                        UberPrimaryButton("Ouvrir le Pokédex", onOpenPokedexForAdd, Modifier.fillMaxWidth(),
                            leadingIcon = Icons.Default.Add)
                        TextButton(onClick = onOpenImportExport) { Text("Importer un Poképaste", color = colors.textPrimary) }
                    }
                } else {
                    Crossfade(member.uid, animationSpec = tween(if (state.display.animations) 180 else 0),
                        label = "selected_member") { uid ->
                        state.members.firstOrNull { it.uid == uid }?.let { current ->
                            MemberSheet(current, state, section, { section = it },
                                onEdit = { onEditMember(current, section) },
                                onShiny = { onUpdate(current.copy(isShiny = !current.isShiny)) },
                                onLock = { onToggleLock(current.uid) }, onRemove = { removing = current },
                                onTera = { onToggleTera(current.uid) }, onMega = { onToggleMega(current.uid) },
                                onReplaceSpecies = {
                                    val idx = state.members.indexOfFirst { it.uid == current.uid }
                                    if (idx >= 0) onReplaceMemberSlot(idx)
                                })
                        }
                    }
                }
            }
        }
        if (validation.status != ValidationStatus.NON_CONFORME) {
        item("rules") {
            Column(Modifier.padding(horizontal = 16.dp)) {

                val (bannerBg, bannerFg, statusIcon) = when (validation.status) {
                    ValidationStatus.CONFORME -> Triple(
                        colors.surfaceCard,
                        colors.textPrimary,
                        Icons.Default.CheckCircle
                    )
                    ValidationStatus.EMPTY -> Triple(
                        colors.surfaceSubtle,
                        colors.textSecondary,
                        Icons.Default.RadioButtonUnchecked
                    )
                    ValidationStatus.VERIFICATION_INCOMPLETE -> Triple(
                        colors.watchSoft,
                        colors.watch,
                        Icons.Default.Info
                    )
                    ValidationStatus.NON_CONFORME -> Triple(
                        colors.criticalSoft,
                        colors.critical,
                        Icons.Default.ErrorOutline
                    )
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(BentoSubCardShape)
                        .clickable { if (validation.issues.isNotEmpty()) showIssuesDetail = !showIssuesDetail }
                        .testTag("compliance_banner"),
                    shape = BentoSubCardShape,
                    color = bannerBg
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = statusIcon,
                                contentDescription = validation.summaryFr,
                                tint = bannerFg,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = validation.summaryFr,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = bannerFg,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (state.activeRegulation.id.startsWith("champions_")) {
                                    Text(
                                        text = "${state.regulationSyncStatus.sourceLabelFr} · ${state.regulationSyncStatus.lastCheckedLabelFr}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = bannerFg.copy(alpha = 0.78f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (state.activeRegulation.id.startsWith("champions_")) {
                                IconButton(
                                    onClick = onRefreshChampionsRegulation,
                                    enabled = !state.isRefreshingRegulation,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("btn_refresh_champions_reg")
                                ) {
                                    if (state.isRefreshingRegulation) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(14.dp),
                                            strokeWidth = 2.dp,
                                            color = bannerFg
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = "Synchroniser Champions",
                                            tint = bannerFg,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }
                            }
                            if (validation.issues.isNotEmpty()) {
                                Icon(
                                    imageVector = if (showIssuesDetail) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = "Détails",
                                    tint = bannerFg,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        AnimatedVisibility(visible = showIssuesDetail && validation.issues.isNotEmpty()) {
                            Column(modifier = Modifier.padding(top = 8.dp)) {
                                HorizontalDivider(color = bannerFg.copy(alpha = 0.16f))
                                Spacer(Modifier.height(6.dp))
                                validation.issues.forEach { issue ->
                                    val issueColor = if (issue.severity == IssueSeverity.ERROR) colors.critical else colors.watch
                                    Row(
                                        modifier = Modifier.padding(vertical = 3.dp),
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (issue.severity == IssueSeverity.ERROR) Icons.Default.Cancel else Icons.Default.Info,
                                            contentDescription = null,
                                            tint = issueColor,
                                            modifier = Modifier.size(14.dp).padding(top = 2.dp)
                                        )
                                        Text(
                                            text = issue.messageFr,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = issueColor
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
        // Unresolved Poképaste entries alert (only when present)
        if (state.lastImportUnresolved.isNotEmpty()) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    shape = BentoSubCardShape,
                    color = colors.watchSoft
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${state.lastImportUnresolved.size} entrée(s) Poképaste non résolue(s)",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.watch
                        )
                        state.lastImportUnresolved.forEach { u ->
                            Text(
                                text = "• ${u.rawName} : ${u.reasonFr}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textPrimary
                            )
                        }
                    }
                }
            }
        }

        // Compact AI Strategy Banner (only after AI generation)
        val aiStrategy = state.lastAiTeamStrategy
        if (!aiStrategy.isNullOrBlank()) {
            item {
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    PokeMetaAiSurfaceCard(
                        shape = BentoSubCardShape,
                        contentPadding = PaddingValues(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = Color(0xFFD8B4FE),
                                modifier = Modifier.size(17.dp).padding(top = 2.dp)
                            )
                            Text(
                                text = aiStrategy,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.94f),
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onDismissAiStrategy, modifier = Modifier.size(28.dp)) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Fermer",
                                    tint = Color.White.copy(alpha = 0.72f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Crisp Uber 8.dp Section Band
    }

    removing?.let { target ->
        AlertDialog(
            onDismissRequest = { removing = null }, title = { Text("Retirer ${target.species.nameFr} ?") },
            text = { Text("La composition du brouillon sera modifiée.") },
            confirmButton = { TextButton(onClick = { removing = null; onRemoveMember(target.uid) }) {
                Text("Retirer", color = colors.critical)
            } },
            dismissButton = { TextButton(onClick = { removing = null }) { Text("Annuler", color = colors.textSecondary) } }
        )
    }
}

@Composable
private fun Roster(
    state: AnalyzerUiState, selected: String?, onMove: (String, Int) -> Unit,
    onAdd: () -> Unit, onSelect: (String) -> Unit
) {
    val c = PokeMetaTheme.colors
    val members = state.members
    val haptic = LocalHapticFeedback.current
    var dragged by remember(members) { mutableIntStateOf(-1) }
    var distance by remember(members) { mutableFloatStateOf(0f) }
    var target by remember(members) { mutableIntStateOf(-1) }
    Row(Modifier.fillMaxWidth().background(c.canvasBg).padding(horizontal = 12.dp, vertical = 4.dp)
        .background(c.surfaceCard, BentoSubCardShape).padding(vertical = 5.dp, horizontal = 3.dp)) {
        repeat(6) { index ->
            val m = members.getOrNull(index)
            val active = m != null && m.uid == selected
            val slotLegality = m?.let { state.analysis.validation.slotStatuses[it.uid] }
            val hasSlotError = m != null && (
                (slotLegality != null && !slotLegality.isPlayable) ||
                    state.analysis.validation.issues.any { it.slotIndex == index && it.severity == IssueSeverity.ERROR }
            )
            val fill = when {
                index == target -> c.electricGreenSoft
                active -> m.activeTypes.firstOrNull()?.coverColor?.copy(alpha = .21f) ?: c.surfaceMuted
                hasSlotError -> c.criticalSoft.copy(alpha = 0.7f)
                else -> Color.Transparent
            }
            if (m == null) {
                IconButton(onClick = onAdd, modifier = Modifier.weight(1f).height(58.dp)) {
                    Icon(Icons.Filled.Add, "Ajouter à la place ${index + 1}", Modifier.size(26.dp)
                        .background(c.surfaceMuted, CircleShape).padding(5.dp), tint = c.textSecondary)
                }
            } else {
                Box(Modifier.weight(1f).height(58.dp).zIndex(if (dragged == index) 1f else 0f)
                    .graphicsLayer {
                        if (dragged == index) { translationX = distance; scaleX = 1.15f; scaleY = 1.15f }
                    }.background(fill, BentoSubCardShape)
                    .semantics {
                        customActions = listOfNotNull(
                            if (index > 0) CustomAccessibilityAction("Déplacer à gauche") { onMove(m.uid, index - 1); true } else null,
                            if (index < members.lastIndex) CustomAccessibilityAction("Déplacer à droite") { onMove(m.uid, index + 1); true } else null
                        )
                    }
                    .pointerInput(m.uid, index, members.size, state.display.haptics) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = {
                                dragged = index
                                target = index
                                if (state.display.haptics) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            },
                            onDragCancel = { dragged = -1; target = -1; distance = 0f },
                            onDragEnd = {
                                val to = target
                                dragged = -1
                                target = -1
                                distance = 0f
                                if (to != index && to in members.indices) onMove(m.uid, to)
                            }
                        ) { change, delta ->
                            change.consume()
                            distance = (distance + delta.x).coerceIn(-index * size.width.toFloat(),
                                (members.lastIndex - index) * size.width.toFloat())
                            target = (index + (distance / size.width).roundToInt()).coerceIn(members.indices)
                        }
                    }.selectable(active) { onSelect(m.uid) }.testTag("team_slot_${index + 1}"),
                    contentAlignment = Alignment.Center) {
                    PokemonSprite(m.activeSpriteId, m.species.nameFr, m.activeTypes.firstOrNull() ?: PokemonType.NORMAL,
                        state.spriteMode, state.shinyEnabled || m.isShiny, size = 49.dp, clean = true,
                        heldItem = m.item.takeIf { it.isNotBlank() })
                    if (hasSlotError) {
                        Icon(
                            Icons.Filled.Error,
                            "Hors format ou non conforme",
                            Modifier.align(Alignment.TopStart).padding(2.dp).size(14.dp),
                            tint = c.critical
                        )
                    } else if (m.isLocked) {
                        Icon(Icons.Filled.Lock, "Verrouillé", Modifier.align(Alignment.TopStart).size(14.dp), tint = c.textPrimary)
                    }
                    if (m.isShiny || m.simulateMega || m.simulateTera) {
                        Icon(if (m.isShiny) Icons.Filled.AutoAwesome else Icons.Filled.Diamond,
                            when { m.isShiny -> "Chromatique"; m.simulateMega -> "Méga"; else -> "Téra" },
                            Modifier.align(Alignment.TopEnd).size(14.dp), tint = c.mauve)
                    }
                    if (active) Spacer(Modifier.align(Alignment.BottomCenter).size(18.dp, 3.dp).background(c.textPrimary, PillShape))
                }
            }
        }
    }
}
