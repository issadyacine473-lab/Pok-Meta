package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PokemonDatabase
import com.example.engine.IssueSeverity
import com.example.engine.LegalityStatus
import com.example.engine.SpeedEngine
import com.example.model.SavedTeam
import com.example.model.TeamMember
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.AnalyzerUiState

@Composable
fun TeamScreen(
    state: AnalyzerUiState,
    onOpenPokedexForAdd: () -> Unit,
    onEditMember: (TeamMember) -> Unit,
    onRemoveMember: (String) -> Unit,
    onToggleTera: (String) -> Unit,
    onToggleMega: (String) -> Unit,
    onLoadSavedTeam: (SavedTeam) -> Unit,
    onOpenImportExport: () -> Unit,
    onOpenShare: () -> Unit,
    onOpenSaveTeam: () -> Unit,
    onHome:()->Unit, onUndo:()->Unit, onDuplicate:()->Unit,
    onOpenSavedTeamsList: () -> Unit,
    onOpenCustomRuleset: () -> Unit
) {
    val colors = PokeMetaTheme.colors
    var showIssuesDetail by remember { mutableStateOf(false) }
    val validation = state.analysis.validation

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("team_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Soft Pastel Compliance Banner (no neon borders)
        item {
            val isOk = validation.isCompliant
            val bannerBg = if (state.computing || validation.compliance==com.example.engine.Compliance.UNKNOWN) colors.watchSoft else if (isOk) colors.legalSoft else colors.criticalSoft
            val bannerFg = if (state.computing || validation.compliance==com.example.engine.Compliance.UNKNOWN) colors.watch else if (isOk) colors.electricGreenOnSoft else colors.critical

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(BentoSubCardShape)
                    .clickable { showIssuesDetail = !showIssuesDetail }
                    .testTag("compliance_banner"),
                shape = BentoSubCardShape,
                color = bannerBg
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (isOk) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                            contentDescription = if (isOk) "Conforme" else "Erreur de conformité",
                            tint = bannerFg,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if(state.computing) "Analyse en cours…" else validation.summaryFr,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = bannerFg
                            )
                            Text(
                                text = state.activeRegulation.descriptionFr,
                                style = MaterialTheme.typography.bodySmall,
                                color = bannerFg.copy(alpha = 0.82f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (validation.issues.isNotEmpty()) {
                            Icon(
                                imageVector = if (showIssuesDetail) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = "Détails conformité",
                                tint = bannerFg
                            )
                        }
                    }

                    if (showIssuesDetail && validation.issues.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        HorizontalDivider(color = bannerFg.copy(alpha = 0.18f))
                        Spacer(Modifier.height(6.dp))
                        validation.issues.forEach { issue ->
                            val issueColor = if (issue.severity == IssueSeverity.ERROR) colors.critical else colors.watch
                            Row(
                                modifier = Modifier.padding(vertical = 3.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (issue.severity == IssueSeverity.ERROR) Icons.Default.Cancel else Icons.Default.WarningAmber,
                                    contentDescription = null,
                                    tint = issueColor,
                                    modifier = Modifier.size(15.dp).padding(top = 2.dp)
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

        // 2. Airy Bento Team Switcher & Toolbar (META / ANTI-META + clean actions)
        item {
            PokeMetaBentoCard(contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ÉQUIPE ACTIVE",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.mauve
                        )
                        Text(
                            text = state.teamName,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = PillShape,
                        color = colors.mauveSoft
                    ) {
                        Text(
                            text = if(state.computing)"Calcul…" else "Score ${state.analysis.scores.overall}",
                            style = MonoStatStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                            color = colors.mauveOnSoft,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    TextButton(onClick=onHome){Text("Accueil")}
                    TextButton(onClick=onDuplicate){Text("Dupliquer")}
                    TextButton(onClick=onUndo){Text("Annuler la modification")}
                }
                // Preset switcher (META / ANTI-META / Saved) without truncation
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.savedTeams.take(4).forEach { saved ->
                        val isSelected = saved.id == state.activeTeamId
                        val chipBg = when {
                            isSelected && saved.archetypeTag == "ANTI-META" -> colors.mauve
                            isSelected -> colors.electricGreen
                            else -> colors.surfaceMuted
                        }
                        val chipFg = if (isSelected) Color.White else colors.textSecondary
                        Surface(
                            modifier = Modifier
                                .clip(PillShape)
                                .clickable { onLoadSavedTeam(saved) },
                            shape = PillShape,
                            color = chipBg
                        ) {
                            Text(
                                text = "${saved.archetypeTag} · ${saved.name.substringBefore("—").trim()}",
                                style = MaterialTheme.typography.labelMedium,
                                color = chipFg,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Clean borderless action pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SoftActionPill(Icons.Default.SwapVert, "Poképaste", "btn_pokepaste", onOpenImportExport)
                    SoftActionPill(Icons.Default.BookmarkAdd, "Sauvegarder", "btn_save_team", onOpenSaveTeam)
                    SoftActionPill(Icons.Default.FolderOpen, "Mes Équipes (${state.savedTeams.size})", "btn_saved_teams", onOpenSavedTeamsList)
                    SoftActionPill(Icons.Default.Share, "Partager", "btn_share_team", onOpenShare)
                    SoftActionPill(Icons.Default.Tune, "Règles JSON", "btn_custom_rules", onOpenCustomRuleset)
                }
            }
        }

        // 3. Open Sprite-First Stage — NO cards around Pokémon! Just crisp sprites directly on the warm beige canvas
        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val twoColumns = maxWidth >= 620.dp
                val totalItems = (state.members.size + if (state.members.size < 6) 1 else 0).coerceAtMost(6)

                if (twoColumns) {
                    Column(verticalArrangement = Arrangement.spacedBy(22.dp)) {
                        for (rowStart in 0 until totalItems step 2) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(20.dp)
                            ) {
                                for (col in 0..1) {
                                    val idx = rowStart + col
                                    Box(modifier = Modifier.weight(1f)) {
                                        if (idx < state.members.size) {
                                            val member = state.members[idx]
                                            OpenSpritePokemonRow(
                                                slotIndex = idx,
                                                member = member,
                                                state = state,
                                                onEdit = { onEditMember(member) },
                                                onRemove = { onRemoveMember(member.uid) },
                                                onToggleTera = { onToggleTera(member.uid) },
                                                onToggleMega = { onToggleMega(member.uid) }
                                            )
                                        } else if (idx == state.members.size && state.members.size < 6) {
                                            AddPokemonOpenButton(onClick = onOpenPokedexForAdd)
                                        }
                                    }
                                }
                            }
                            if (rowStart + 2 < totalItems) {
                                HorizontalDivider(color = colors.hairline)
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                        state.members.forEachIndexed { idx, member ->
                            OpenSpritePokemonRow(
                                slotIndex = idx,
                                member = member,
                                state = state,
                                onEdit = { onEditMember(member) },
                                onRemove = { onRemoveMember(member.uid) },
                                onToggleTera = { onToggleTera(member.uid) },
                                onToggleMega = { onToggleMega(member.uid) }
                            )
                            if (idx < state.members.lastIndex || state.members.size < 6) {
                                HorizontalDivider(
                                    color = colors.hairline,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )
                            }
                        }
                        if (state.members.size < 6) {
                            AddPokemonOpenButton(onClick = onOpenPokedexForAdd)
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun SoftActionPill(
    icon: ImageVector,
    label: String,
    testTag: String,
    onClick: () -> Unit
) {
    val colors = PokeMetaTheme.colors
    Surface(
        modifier = Modifier
            .clip(PillShape)
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = PillShape,
        color = colors.surfaceMuted
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.mauve,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textPrimary,
                maxLines = 1
            )
        }
    }
}

/**
 * Borderless, card-free Pokémon showcase directly on the editorial beige canvas:
 * Large sprite with subtle ground shadow + full untruncated name + 2×2 moves grid + Speed bar.
 */
@Composable
private fun OpenSpritePokemonRow(
    slotIndex: Int,
    member: TeamMember,
    state: AnalyzerUiState,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
    onToggleTera: () -> Unit,
    onToggleMega: () -> Unit
) {
    val colors = PokeMetaTheme.colors
    val primaryType = member.activeTypes.firstOrNull() ?: member.species.types.first()
    val legality = state.analysis.validation.slotStatuses[member.uid]
    val restrictedCounter = if (legality?.status == LegalityStatus.RESTRICTED) {
        "${state.analysis.validation.restrictedCount}/${state.activeRegulation.maxRestricted}"
    } else null

    val effSpeed=com.example.engine.TurnOrder.speed(member,com.example.engine.BattleContext(state.activeRegulation,
        state.weather,state.terrain,state.trickRoomActive,com.example.engine.Side(wind=state.tailwindActive))).first
    val roles = state.analysis.speed.rolesByMemberUid[member.uid].orEmpty()
    val speedRatio = (effSpeed / (if (state.activeRegulation.defaultLevel == 100) 450f else 240f)).coerceIn(0.08f, 1f)

    val displayName = if (member.simulateMega && member.selectedMega != null) {
        requireNotNull(member.selectedMega).nameFr
    } else {
        member.species.nameFr
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(BentoSubCardShape)
            .clickable(onClick = onEdit)
            .padding(vertical = 4.dp)
            .testTag("team_slot_${slotIndex + 1}"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top Hero Row: Big floating Sprite + Full Name & Badges (zero cramming!)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            PokemonSprite(
                pokemonId = member.activeSpriteId,
                contentDescription = displayName,
                primaryType = primaryType,
                spriteMode = state.spriteMode,
                shiny = state.shinyEnabled || member.shiny,
                size = 96.dp,
                heldItem = member.item.takeIf { it.isNotBlank() },
                showWatermark = true
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                // Full Pokémon name on its own clean row so long names like "Sylveroy Cavalier du Froid" never truncate
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                // Legality pill + role pill cleanly underneath
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (legality != null) {
                        LegalityBadge(status = legality.status, restrictedCounter = restrictedCounter)
                    }
                    roles.firstOrNull()?.let { role ->
                        Surface(
                            shape = PillShape,
                            color = colors.electricGreenSoft
                        ) {
                            Text(
                                text = role.labelFr,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.electricGreenOnSoft,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                // Types pills
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    member.activeTypes.forEach { TypeBadge(type = it, compact = false) }
                }

                // Ability & Held Item
                val abilityFr = PokemonDatabase.translateAbilityToFr(member.activeAbility)
                val itemFr = if (member.item.isBlank()) "Sans objet" else PokemonDatabase.translateItemToFr(member.item)
                Text(
                    text = "$abilityFr · $itemFr",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // 2×2 Moves Grid (solid soft pills, colored type dot, zero "..." truncation!)
        val moveList = member.moves.take(4)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (r in 0 until moveList.size step 2) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (c in 0..1) {
                        val mvIdx = r + c
                        if (mvIdx < moveList.size) {
                            val mvName = moveList[mvIdx]
                            val mv = PokemonDatabase.findMove(mvName)
                            val mvColor = mv?.type?.color ?: colors.mauve
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = SoftChipShape,
                                color = colors.surfaceCard
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(mvColor)
                                    )
                                    Text(
                                        text = mv?.nameFr ?: mvName,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Speed Bar + Tera / Mega Toggles + Edit / Delete
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "VIT $effSpeed",
                style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                color = colors.electricGreen
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(6.dp)
                    .clip(PillShape)
                    .background(colors.surfaceMuted)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(speedRatio)
                        .clip(PillShape)
                        .background(colors.electricGreen)
                )
            }
            Text(
                text = "Nv.${state.activeRegulation.defaultLevel}",
                style = MonoSmallStyle,
                color = colors.textMuted
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (state.activeRegulation.allowTera) {
                    val active = member.simulateTera
                    Surface(
                        modifier = Modifier
                            .clip(PillShape)
                            .clickable(onClick = onToggleTera),
                        shape = PillShape,
                        color = if (active) member.teraType.color else colors.surfaceMuted
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                Icons.Default.Diamond,
                                contentDescription = "Simuler Téra",
                                tint = if (active) Color.White else member.teraType.color,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Téra ${member.teraType.nameFr}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (active) Color.White else colors.textPrimary
                            )
                        }
                    }
                }

                if (member.selectedMega != null && state.activeRegulation.allowMega) {
                    val active = member.simulateMega
                    Surface(
                        modifier = Modifier
                            .clip(PillShape)
                            .clickable(onClick = onToggleMega),
                        shape = PillShape,
                        color = if (active) colors.mauve else colors.surfaceMuted
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Default.Bolt,
                                contentDescription = "Simuler Méga",
                                tint = if (active) Color.White else colors.mauve,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Méga",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (active) Color.White else colors.textPrimary
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = onEdit, modifier = Modifier.size(38.dp)) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = "Éditer $displayName",
                        tint = colors.mauve,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onRemove, modifier = Modifier.size(38.dp)) {
                    Icon(
                        Icons.Default.DeleteOutline,
                        contentDescription = "Retirer $displayName",
                        tint = colors.critical.copy(alpha = 0.85f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AddPokemonOpenButton(onClick: () -> Unit) {
    val colors = PokeMetaTheme.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(PillShape)
            .clickable(onClick = onClick)
            .testTag("btn_add_pokemon_slot"),
        shape = PillShape,
        color = colors.electricGreenSoft
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.AddCircle,
                contentDescription = "Ajouter un Pokémon",
                tint = colors.electricGreen,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Ajouter un Pokémon (Pokédex intégral EN/FR)",
                style = MaterialTheme.typography.titleSmall,
                color = colors.electricGreenOnSoft
            )
        }
    }
}
