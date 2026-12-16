package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MetaDataset
import com.example.data.PokemonDatabase
import com.example.engine.*
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.AnalyzerUiState

@Composable
internal fun MemberSheet(
    member: TeamMember, state: AnalyzerUiState, section: Int, onSection: (Int) -> Unit,
    onEdit: () -> Unit, onShiny: () -> Unit, onLock: () -> Unit, onRemove: () -> Unit,
    onTera: () -> Unit, onMega: () -> Unit, onReplaceSpecies: () -> Unit = {}
) {
    val c = PokeMetaTheme.colors
    val current = member.activeTypes.firstOrNull() ?: PokemonType.NORMAL
    val title = member.activeMegaForm?.nameFr?.takeIf { member.simulateMega } ?: member.species.nameFr
    val rules = state.activeRegulation
    val sp = rules.useStatPoints
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val scale by animateFloatAsState(if (entered || !state.display.animations) 1f else .78f,
        animationSpec = tween(220), label = "art")
    Column(Modifier.fillMaxWidth().clip(BentoCardShape).background(c.surfaceCard).testTag("member_sheet")) {
        Box(Modifier.fillMaxWidth()) {
            TeamBackdrop(member, Modifier.matchParentSize())
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(top = 12.dp, bottom = 36.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Text("#${member.species.id.toString().padStart(3, '0')}   ·   Niv. ${rules.defaultLevel}",
                    style = MaterialTheme.typography.labelLarge, color = c.textPrimary)
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    PokemonSprite(member.activeSpriteId, title, current, state.spriteMode, state.shinyEnabled || member.isShiny,
                        Modifier.fillMaxWidth(.65f).graphicsLayer { scaleX = scale; scaleY = scale },
                        size = 180.dp, clean = true)
                    Column(Modifier.align(Alignment.CenterStart), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(onClick = onShiny, modifier = Modifier.testTag("member_shiny")
                            .background(if (member.isShiny) c.textPrimary else c.surfaceCard.copy(alpha = .8f), CircleShape)) {
                            Icon(Icons.Default.AutoAwesome, if (member.isShiny) "Désactiver le chromatique" else "Activer le chromatique",
                                tint = if (member.isShiny) c.surfaceCard else c.textPrimary)
                        }
                        IconButton(onClick = onLock, modifier = Modifier.background(c.surfaceCard.copy(alpha = .8f), CircleShape)) {
                            Icon(if (member.isLocked) Icons.Default.Lock else Icons.Outlined.LockOpen,
                                if (member.isLocked) "Déverrouiller" else "Verrouiller", tint = c.textPrimary)
                        }
                    }
                    Column(Modifier.align(Alignment.CenterEnd), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(onClick = onEdit, modifier = Modifier.testTag("member_edit").background(c.textPrimary, CircleShape)) {
                            Icon(Icons.Outlined.Edit, "Modifier $title", tint = c.surfaceCard)
                        }
                        if (rules.allowMega && member.activeMegaForm != null) {
                            IconButton(onClick = onMega, modifier = Modifier.testTag("member_mega")
                                .background(if (member.simulateMega) c.textPrimary else c.surfaceCard.copy(alpha = .8f), CircleShape)) {
                                Icon(Icons.Outlined.Diamond, if (member.simulateMega) "Forme normale" else "Méga-Évoluer",
                                    tint = if (member.simulateMega) c.surfaceCard else c.textPrimary)
                            }
                        }
                    }
                }
                Text(title, style = MaterialTheme.typography.headlineMedium, fontSize = 25.sp,
                    textAlign = TextAlign.Center, color = c.textPrimary)
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    member.activeTypes.forEach { TypeBadge(it, onVibrantSurface = true) }
                }
            }
            Box(Modifier.fillMaxWidth().height(22.dp).align(Alignment.BottomCenter)
                .background(c.surfaceCard, androidx.compose.foundation.shape.RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)))
        }
        MemberSections(section, onSection)
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when (section) {
                0 -> {
                    InfoLine("Talent", PokemonDatabase.translateAbilityToFr(member.activeAbility))
                    InfoLine("Objet", PokemonDatabase.translateItemToFr(member.item).ifBlank { "Sans objet" })
                    InfoLine("Nature", member.nature.nameFr)
                    state.analysis.validation.slotStatuses[member.uid]?.let { legality ->
                        if (legality.isPlayable) {
                            LegalityBadge(
                                legality.status,
                                restrictedCounter = if (legality.status == LegalityStatus.RESTRICTED)
                                    "${state.analysis.validation.restrictedCount}/${rules.maxRestricted}" else null
                            )
                        } else {
                            Surface(
                                modifier = Modifier.fillMaxWidth().testTag("member_illegal_notice"),
                                shape = BentoSubCardShape,
                                color = c.surfaceSubtle,
                                border = BorderStroke(1.dp, c.critical.copy(alpha = 0.35f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        LegalityBadge(legality.status)
                                        Text(
                                            text = legality.reasonFr,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = c.textPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (legality.allowedInOtherFormats.isNotEmpty()) {
                                        Text(
                                            text = "Autorisé en : ${legality.allowedInOtherFormats.take(3).joinToString(" · ")}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = c.textSecondary
                                        )
                                    }
                                    UberPrimaryButton(
                                        text = "Remplacer par un Pokémon légal",
                                        onClick = onReplaceSpecies,
                                        modifier = Modifier.fillMaxWidth().testTag("btn_replace_illegal_member")
                                    )
                                }
                            }
                        }
                    }
                    if (rules.allowTera) {
                        FilterChip(member.simulateTera, onTera, label = { Text("Téra ${member.teraType.nameFr}") })
                    }
                }
                1 -> {
                    val calculated = remember(member, rules) {
                        StatCalculationEngine.calculateMemberStats(member, rules.defaultLevel, sp)
                    }
                    StatChart(member, calculated, sp)
                    val speed = state.analysis.speed.entries.find { it.id == "team_${member.uid}" }
                    if (speed != null && !state.isAnalyzing) InfoLine("Vitesse en jeu", speed.effectiveSpeed.toString())
                }
                2 -> repeat(4) { slot ->
                    val name = member.moves.getOrNull(slot).orEmpty()
                    val move = PokemonDatabase.findMove(name)
                    Column(Modifier.fillMaxWidth().clip(BentoSubCardShape).background(c.canvasBg)
                        .clickable(onClick = onEdit).heightIn(min = 48.dp).padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(move?.nameFr ?: name.ifBlank { "+ Ajouter une capacité" }, Modifier.weight(1f),
                                style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                            if (move != null) TypeBadge(move.type)
                        }
                        if (move != null) {
                            val power = if (move.power > 0) move.power.toString() else "—"
                            val accuracy = if (move.accuracy > 0) "${move.accuracy} %" else "—"
                            Text("${move.category.labelFr} · Puiss. $power · Préc. $accuracy · ${move.pp} PP",
                                style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                        }
                    }
                }
                else -> MemberStrategy(member, state)
            }
            HorizontalDivider(color = c.hairline)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onEdit, modifier = Modifier.weight(1f)) {
                    Text(
                        when (section) { 1 -> "Ajuster les stats"; 2 -> "Changer les capacités"; else -> "Modifier le Pokémon" },
                        color = c.textPrimary
                    )
                }
                IconButton(onClick = onRemove) {
                    Icon(Icons.Outlined.Delete, "Retirer $title", tint = c.textPrimary)
                }
            }
        }
    }
}

@Composable
internal fun MemberSections(section: Int, onSection: (Int) -> Unit, editor: Boolean = false) {
    val c = PokeMetaTheme.colors
    val labels = if (editor) listOf("Détails", "Statistiques", "Capacités")
        else listOf("Détails", "Stats", "Capacités", "Stratégie")
    Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp).selectableGroup()) {
        labels.forEachIndexed { index, label ->
            val selected = section == index
            Column(Modifier.weight(if (label.length >= 8) 1.26f else 1f)
                .selectable(selected, role = Role.Tab) { onSection(index) }
                .testTag(if (editor) "edit_$index" else "member_tab_$index"),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Text(label, Modifier.heightIn(min = 46.dp).wrapContentHeight(), textAlign = TextAlign.Center,
                    color = if (selected) c.textPrimary else c.textSecondary,
                    style = MaterialTheme.typography.labelMedium, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                Spacer(Modifier.fillMaxWidth(.78f).height(2.dp).background(if (selected) c.textPrimary else Color.Transparent))
            }
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, Modifier.weight(.42f), style = MaterialTheme.typography.bodyLarge, color = PokeMetaTheme.colors.textSecondary)
        Text(value, Modifier.weight(.58f), style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.End, color = PokeMetaTheme.colors.textPrimary)
    }
}

@Composable
internal fun StatChart(member: TeamMember, stats: CalculatedStats, sp: Boolean) {
    val c = PokeMetaTheme.colors
    val points = (if (sp) member.effectiveSpSpread else member.evs).valuesList()
    val max = StatKey.entries.maxOf { stats.get(it) }.coerceAtLeast(1)
    StatKey.entries.forEachIndexed { i, key ->
        val value = stats.get(key)
        val sign = when (key) { member.nature.plus -> "↑"; member.nature.minus -> "↓"; else -> "" }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("${key.labelFr}$sign", Modifier.width(64.dp), style = MaterialTheme.typography.labelLarge, color = c.textSecondary)
            MetricBar(value.toFloat() / max, c.textPrimary, Modifier.weight(1f))
            Text("$value", Modifier.width(34.dp), textAlign = TextAlign.End, style = MaterialTheme.typography.titleMedium)
            Text("${points[i]} ${if (sp) "SP" else "EV"}", Modifier.width(50.dp), textAlign = TextAlign.End,
                style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
        }
    }
}

@Composable
internal fun MetricBar(fraction: Float, color: Color, modifier: Modifier = Modifier) {
    val animate = LocalDisplay.current.animations
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val value by animateFloatAsState(if (animate && !entered) 0f else fraction.coerceIn(0f, 1f),
        tween(if (animate) 250 else 0), label = "gauge")
    Box(modifier.height(8.dp).background(PokeMetaTheme.colors.surfaceMuted, PillShape)) {
        Box(Modifier.fillMaxWidth(value).fillMaxHeight().background(color, PillShape))
    }
}

@Composable
private fun MemberStrategy(member: TeamMember, state: AnalyzerUiState) {
    val analysis = state.analysis
    val c = PokeMetaTheme.colors
    val slot = state.members.indexOfFirst { it.uid == member.uid }
    val roles = analysis.speed.rolesByMemberUid[member.uid].orEmpty()
    if (roles.isNotEmpty()) InfoLine("Rôles", roles.joinToString(" · ") { it.labelFr })
    val example = MetaDataset.ALL_META_ENTRIES.firstOrNull { it.slug == member.activeSlug }
    if (example != null) InfoLine("Objet type", PokemonDatabase.translateItemToFr(example.item))
    Text("Relais défensifs", style = MaterialTheme.typography.titleMedium)
    if (state.isAnalyzing) {
        LinearProgressIndicator(Modifier.fillMaxWidth())
        return
    }
    val rows = analysis.affinity.rows.filter { (it.multipliersBySlot.getOrNull(slot) ?: 0.0) > 1.0 }
    if (rows.isEmpty()) Text("Aucune faiblesse identifiée.", color = c.textSecondary)
    rows.forEach { row ->
        val answers = state.members.filterIndexed { index, _ ->
            (row.multipliersBySlot.getOrNull(index) ?: 1.0) < 1.0
        }.joinToString(", ") { it.species.nameFr }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TypeBadge(row.attackingType)
            Text(answers.ifBlank { "Aucune résistance" }, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium,
                color = if (answers.isBlank()) c.critical else c.textPrimary)
        }
    }
    analysis.microAdjustments.filter { it.memberUid == member.uid }.forEach {
        Text(it.titleFr, style = MaterialTheme.typography.titleMedium)
        Text(it.rationaleFr, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
    }
}
