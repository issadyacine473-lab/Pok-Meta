package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.example.engine.*
import com.example.model.PokemonType
import com.example.model.SavedTeam
import com.example.model.StatKey
import com.example.model.TeamMember
import com.example.model.isExample
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.AnalyzerUiState

@Composable
fun TeamScreen(
    state: AnalyzerUiState,
    onOpenPokedexForAdd: () -> Unit,
    onEditMember: (TeamMember) -> Unit,
    onRemoveMember: (String) -> Unit,
    onToggleLock: (String) -> Unit,
    onToggleTera: (String) -> Unit,
    onToggleMega: (String) -> Unit,
    onLoadSavedTeam: (SavedTeam) -> Unit,
    onOpenImportExport: () -> Unit,
    onOpenShare: () -> Unit,
    onOpenSaveTeam: () -> Unit,
    onOpenSavedTeamsList: () -> Unit,
    onOpenCustomRuleset: () -> Unit,
    onStartNewEmptyTeam: () -> Unit,
    onOpenAiTeamBuilder: () -> Unit,
    onOpenPublishTeam: () -> Unit,
    onDismissAiStrategy: () -> Unit,
    onRefreshChampionsRegulation: () -> Unit
) {
    val colors = PokeMetaTheme.colors
    var showIssuesDetail by rememberSaveable { mutableStateOf(false) }
    val validation = state.analysis.validation

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBg)
            .testTag("team_screen_list"),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // 1. Uber-style Team Header Block (Title + Score + 6-Slot Avatar Strip + Actions + Status)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header Row: Team Name + Crisp Score Pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = state.teamName,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.4).sp
                            ),
                            color = colors.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${state.members.size}/6 Pokémon · ${state.activeRegulation.nameFr}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Surface(
                        shape = BentoSubCardShape,
                        color = colors.electricGreenSoft
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "${state.analysis.scores.overall}",
                                style = MonoLargeStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
                                color = colors.electricGreenOnSoft
                            )
                            Text(
                                text = "SCORE",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.5.sp),
                                color = colors.electricGreenOnSoft.copy(alpha = 0.80f)
                            )
                        }
                    }
                }

                // 6-Slot Clean Circular Roster Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (slot in 0 until 6) {
                        val m = state.members.getOrNull(slot)
                        if (m != null) {
                            val primarySlotType = m.activeTypes.firstOrNull() ?: PokemonType.NORMAL
                            Surface(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .bounceClick { onEditMember(m) },
                                shape = CircleShape,
                                color = colors.surfaceSubtle,
                                border = BorderStroke(1.dp, colors.hairline)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    PokemonSprite(
                                        pokemonId = m.activeSpriteId,
                                        contentDescription = m.species.nameFr,
                                        primaryType = primarySlotType,
                                        spriteMode = state.spriteMode,
                                        shiny = state.shinyEnabled,
                                        size = 44.dp
                                    )
                                }
                            }
                        } else {
                            Surface(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .bounceClick(onClick = onOpenPokedexForAdd),
                                shape = CircleShape,
                                color = colors.surfaceSubtle,
                                border = BorderStroke(1.dp, colors.hairline)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Ajouter Pokémon",
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Compact Status Pill (4 clean states: CONFORME, EMPTY, VERIFICATION_INCOMPLETE, NON_CONFORME)
                val (bannerBg, bannerFg, statusIcon) = when (validation.status) {
                    ValidationStatus.CONFORME -> Triple(
                        colors.legalSoft,
                        colors.electricGreenOnSoft,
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
                                        .size(32.dp)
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

                // Horizontal Uber Action Pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    UberActionPill(
                        icon = Icons.Default.AutoAwesome,
                        label = "IA",
                        testTag = "btn_team_ai_builder",
                        containerColor = colors.buttonPrimaryBg,
                        contentColor = colors.buttonPrimaryFg,
                        onClick = onOpenAiTeamBuilder
                    )
                    if (state.members.isNotEmpty()) {
                        UberActionPill(
                            icon = Icons.Default.Publish,
                            label = "Publier",
                            testTag = "btn_team_publish",
                            containerColor = colors.electricGreenSoft,
                            contentColor = colors.electricGreenOnSoft,
                            onClick = onOpenPublishTeam
                        )
                    }
                    UberActionPill(Icons.Default.AddCircleOutline, "Nouvelle", "btn_new_empty_team", onClick = onStartNewEmptyTeam)
                    UberActionPill(Icons.Default.SwapVert, "Poképaste", "btn_pokepaste", onClick = onOpenImportExport)
                    UberActionPill(Icons.Default.BookmarkAdd, "Sauvegarder", "btn_save_team", onClick = onOpenSaveTeam)
                    UberActionPill(Icons.Default.FolderOpen, "Équipes (${state.savedTeams.count { !it.isExample }})", "btn_saved_teams", onClick = onOpenSavedTeamsList)
                    UberActionPill(Icons.Default.Share, "Partager", "btn_share_team", onClick = onOpenShare)
                    UberActionPill(Icons.Default.Tune, "Règles", "btn_custom_rules", onClick = onOpenCustomRuleset)
                }

                // Saved Team Quick Switcher Strip
                if (state.savedTeams.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        state.savedTeams.take(4).forEach { saved ->
                            val isSelected = saved.id == state.activeTeamId
                            Surface(
                                modifier = Modifier
                                    .clip(PillShape)
                                    .clickable { onLoadSavedTeam(saved) },
                                shape = PillShape,
                                color = if (isSelected) colors.textPrimary else colors.surfaceSubtle
                            ) {
                                Text(
                                    text = saved.name.substringBefore("—").trim(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (isSelected) colors.canvasBg else colors.textSecondary,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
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
        item { UberSectionDivider() }

        // 2. Roster Cards or Clean Empty State
        if (state.members.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Aucun Pokémon",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary
                    )
                    AddPokemonOpenButton(onClick = onOpenPokedexForAdd)
                    UberSecondaryButton(
                        text = "Générer avec l'IA",
                        leadingIcon = Icons.Default.AutoAwesome,
                        onClick = onOpenAiTeamBuilder,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else {
            item {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    val twoColumns = maxWidth >= 640.dp
                    val totalItems = (state.members.size + if (state.members.size < 6) 1 else 0).coerceAtMost(6)

                    if (twoColumns) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            for (rowStart in 0 until totalItems step 2) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    for (col in 0..1) {
                                        val idx = rowStart + col
                                        Box(modifier = Modifier.weight(1f)) {
                                            if (idx < state.members.size) {
                                                val member = state.members[idx]
                                                UberPokemonRosterCard(
                                                    slotIndex = idx,
                                                    member = member,
                                                    state = state,
                                                    onEdit = { onEditMember(member) },
                                                    onRemove = { onRemoveMember(member.uid) },
                                                    onToggleLock = { onToggleLock(member.uid) },
                                                    onToggleTera = { onToggleTera(member.uid) },
                                                    onToggleMega = { onToggleMega(member.uid) }
                                                )
                                            } else if (idx == state.members.size && state.members.size < 6) {
                                                AddPokemonOpenButton(onClick = onOpenPokedexForAdd)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            state.members.forEachIndexed { idx, member ->
                                UberPokemonRosterCard(
                                    slotIndex = idx,
                                    member = member,
                                    state = state,
                                    onEdit = { onEditMember(member) },
                                    onRemove = { onRemoveMember(member.uid) },
                                    onToggleLock = { onToggleLock(member.uid) },
                                    onToggleTera = { onToggleTera(member.uid) },
                                    onToggleMega = { onToggleMega(member.uid) }
                                )
                            }
                            if (state.members.size < 6) {
                                AddPokemonOpenButton(onClick = onOpenPokedexForAdd)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UberActionPill(
    icon: ImageVector,
    label: String,
    testTag: String,
    containerColor: Color = PokeMetaTheme.colors.surfaceSubtle,
    contentColor: Color = PokeMetaTheme.colors.textPrimary,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(PillShape)
            .bounceClick(onClick = onClick)
            .testTag(testTag),
        shape = PillShape,
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

/**
 * Uber Base × Pro Official Pokémon Roster Card:
 * - Clean white/obsidian 16.dp container with 1.dp hairline border
 * - Studio-lit sprite on a softly type-tinted 14.dp pedestal + bold Pokémon name + official TypeBadges + Legality
 * - 2×2 flat #F6F6F6 move tiles with official type emblems and right-aligned power
 * - Crisp 6-column tabular stat bar with ▲/▼ nature highlight + SP/EV
 * - Flat 6.dp speed progress bar + Tera/Mega pills + Lock/Edit/Remove circular actions
 */
@Composable
private fun UberPokemonRosterCard(
    slotIndex: Int,
    member: TeamMember,
    state: AnalyzerUiState,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
    onToggleLock: () -> Unit,
    onToggleTera: () -> Unit,
    onToggleMega: () -> Unit
) {
    val colors = PokeMetaTheme.colors
    val activeTypes = member.activeTypes.ifEmpty { member.species.types }
    val primaryType = activeTypes.firstOrNull() ?: PokemonType.NORMAL

    val legality = state.analysis.validation.slotStatuses[member.uid]
    val restrictedCounter = if (legality?.status == LegalityStatus.RESTRICTED) {
        "${state.analysis.validation.restrictedCount}/${state.activeRegulation.maxRestricted}"
    } else null

    val (effSpeed, _) = SpeedEngine.calculateEffectiveSpeed(
        member = member,
        context = state.analysis.battleContext
    )
    val calcStats = remember(member, state.activeRegulation) {
        StatCalculationEngine.calculateMemberStats(
            member = member,
            level = state.activeRegulation.defaultLevel,
            useStatPoints = state.activeRegulation.useStatPoints
        )
    }
    val roles = state.analysis.speed.rolesByMemberUid[member.uid].orEmpty()
    val targetSpeedRatio = (effSpeed / (if (state.activeRegulation.defaultLevel == 100) 450f else 240f)).coerceIn(0.08f, 1f)
    val animSpeedRatio by animateFloatAsState(
        targetValue = targetSpeedRatio,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
        label = "speedRatio_${member.uid}"
    )

    val displayName = if (member.simulateMega && member.activeMegaForm != null) {
        member.activeMegaForm!!.nameFr
    } else {
        member.species.nameFr
    }
    val dexNumber = "#${member.species.id.toString().padStart(3, '0')}"

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(BentoCardShape)
            .clickable(onClick = onEdit)
            .testTag("team_slot_${slotIndex + 1}"),
        shape = BentoCardShape,
        color = colors.surfaceCard,
        border = BorderStroke(1.dp, colors.hairline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // === TOP IDENTITY ROW ===
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .clip(BentoCardShape)
                        .background(colors.surfaceSubtle),
                    contentAlignment = Alignment.Center
                ) {
                    PokemonSprite(
                        pokemonId = member.activeSpriteId,
                        contentDescription = displayName,
                        primaryType = primaryType,
                        spriteMode = state.spriteMode,
                        shiny = state.shinyEnabled,
                        size = 82.dp,
                        heldItem = member.item.takeIf { it.isNotBlank() }
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.3).sp
                            ),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = dexNumber,
                            style = MonoSmallStyle.copy(fontWeight = FontWeight.Medium),
                            color = colors.textMuted
                        )
                    }

                    // Official Type Badges
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        activeTypes.forEach { TypeBadge(type = it, compact = false) }
                    }

                    // Talent & Held Item single crisp line
                    val abilityFr = PokemonDatabase.translateAbilityToFr(member.activeAbility)
                    val itemFr = if (member.item.isBlank()) "Sans objet" else PokemonDatabase.translateItemToFr(member.item)
                    Text(
                        text = "$abilityFr · $itemFr",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    // Legality + Role pills
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (legality != null) {
                            LegalityBadge(
                                status = legality.status,
                                restrictedCounter = restrictedCounter
                            )
                        }
                        roles.firstOrNull()?.let { role ->
                            Surface(
                                shape = PillShape,
                                color = colors.surfaceSubtle
                            ) {
                                Text(
                                    text = role.labelFr,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = colors.hairline, thickness = 1.dp)

            // === 2×2 CLEAN UBER MOVE MENU GRID ===
            val moveList = member.moves.take(4)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (r in 0 until moveList.size step 2) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        for (c in 0..1) {
                            val mvIdx = r + c
                            if (mvIdx < moveList.size) {
                                val mvName = moveList[mvIdx]
                                val mv = PokemonDatabase.findMove(mvName)
                                val mvColor = mv?.type?.color ?: colors.mauve
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    color = colors.surfaceSubtle
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        if (mv != null) {
                                            PokemonTypeLogo(
                                                type = mv.type,
                                                size = 18.dp,
                                                withBadgeCircle = true
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(mvColor)
                                            )
                                        }
                                        Text(
                                            text = mv?.nameFr ?: mvName,
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (mv != null) {
                                            Text(
                                                text = if (mv.power > 0) "${mv.power}" else "STA",
                                                style = MonoSmallStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                                                color = colors.textSecondary
                                            )
                                        }
                                    }
                                }
                            } else {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // === 6-STAT TABULAR STRIP ===
            val useSp = state.activeRegulation.useStatPoints
            val invest = if (useSp) member.effectiveSpSpread else member.evs
            val statColumns = listOf(
                Triple(StatKey.HP, calcStats.hp, invest.hp),
                Triple(StatKey.ATK, calcStats.atk, invest.atk),
                Triple(StatKey.DEF, calcStats.def, invest.def),
                Triple(StatKey.SPA, calcStats.spa, invest.spa),
                Triple(StatKey.SPD, calcStats.spd, invest.spd),
                Triple(StatKey.SPE, calcStats.spe, invest.spe)
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = colors.surfaceSubtle
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    statColumns.forEach { (key, finalVal, invVal) ->
                        val isPlus = member.nature.plus == key
                        val isMinus = member.nature.minus == key
                        val labelCol = when {
                            isPlus -> colors.electricGreen
                            isMinus -> colors.critical
                            else -> colors.textMuted
                        }
                        val arrow = when {
                            isPlus -> "▲"
                            isMinus -> "▼"
                            else -> ""
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "${key.labelFr}$arrow",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = labelCol,
                                maxLines = 1
                            )
                            Text(
                                text = "$finalVal",
                                style = MonoStatStyle.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (isPlus) colors.electricGreen else if (isMinus) colors.critical else colors.textPrimary
                            )
                            Text(
                                text = if (useSp) "${invVal}SP" else "$invVal",
                                style = MonoSmallStyle.copy(fontSize = 9.sp),
                                color = if (invVal > 0) colors.textSecondary else colors.textMuted
                            )
                        }
                    }
                }
            }

            // === CLEAN 6.DP SPEED BAR ===
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "VIT $effSpeed",
                    style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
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
                            .fillMaxWidth(animSpeedRatio)
                            .clip(PillShape)
                            .background(colors.electricGreen)
                    )
                }
                Text(
                    text = if (useSp) {
                        "SP ${member.effectiveSpSpread.total}/${state.activeRegulation.maxTotalSp}"
                    } else {
                        "Nv.${state.activeRegulation.defaultLevel}"
                    },
                    style = MonoSmallStyle.copy(fontWeight = FontWeight.Medium),
                    color = colors.textSecondary
                )
            }

            // === FOOTER CONTROLS ===
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    if (state.activeRegulation.allowTera) {
                        val active = member.simulateTera
                        Surface(
                            modifier = Modifier
                                .clip(PillShape)
                                .bounceClick(onClick = onToggleTera),
                            shape = PillShape,
                            color = if (active) member.teraType.color else colors.surfaceSubtle
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                PokemonTypeLogo(
                                    type = member.teraType,
                                    size = 15.dp,
                                    withBadgeCircle = !active,
                                    iconTint = Color.White
                                )
                                Text(
                                    text = "Téra ${member.teraType.nameFr}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (active) Color.White else colors.textPrimary
                                )
                            }
                        }
                    }

                    if (member.activeMegaForm != null && state.activeRegulation.allowMega) {
                        val active = member.simulateMega
                        Surface(
                            modifier = Modifier
                                .clip(PillShape)
                                .bounceClick(onClick = onToggleMega),
                            shape = PillShape,
                            color = if (active) colors.mauve else colors.surfaceSubtle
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
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (active) Color.White else colors.textPrimary
                                )
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .bounceClick(onClick = onToggleLock),
                        shape = CircleShape,
                        color = if (member.isLocked) colors.electricGreenSoft else colors.surfaceSubtle
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (member.isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                                contentDescription = if (member.isLocked) "Déverrouiller $displayName" else "Verrouiller $displayName",
                                tint = if (member.isLocked) colors.electricGreenOnSoft else colors.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .bounceClick(onClick = onEdit),
                        shape = CircleShape,
                        color = colors.surfaceSubtle
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = "Éditer $displayName",
                                tint = colors.textPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .bounceClick(onClick = onRemove),
                        shape = CircleShape,
                        color = colors.surfaceSubtle
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.DeleteOutline,
                                contentDescription = "Retirer $displayName",
                                tint = colors.critical,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddPokemonOpenButton(onClick: () -> Unit) {
    UberPrimaryButton(
        text = "Ajouter un Pokémon",
        leadingIcon = Icons.Default.Add,
        onClick = onClick,
        height = 52.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("btn_add_pokemon_slot")
    )
}
