package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PokemonDatabase
import com.example.engine.*
import com.example.model.SavedTeam
import com.example.model.StatKey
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
    onDismissAiStrategy: () -> Unit,
    onRefreshChampionsRegulation: () -> Unit
) {
    val colors = PokeMetaTheme.colors
    var showIssuesDetail by remember { mutableStateOf(false) }
    val validation = state.analysis.validation

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("team_screen_list"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. 3-State High-Contrast Compliance Banner
        item {
            val (bannerBg, bannerFg, bannerBorder, statusIcon) = when (validation.status) {
                ValidationStatus.CONFORME -> Quadruple(
                    colors.legalSoft,
                    colors.electricGreenOnSoft,
                    colors.electricGreen.copy(alpha = 0.45f),
                    Icons.Default.CheckCircle
                )
                ValidationStatus.VERIFICATION_INCOMPLETE -> Quadruple(
                    colors.watchSoft,
                    colors.watch,
                    colors.watch.copy(alpha = 0.48f),
                    Icons.Default.WarningAmber
                )
                ValidationStatus.NON_CONFORME -> Quadruple(
                    colors.criticalSoft,
                    colors.critical,
                    colors.critical.copy(alpha = 0.50f),
                    Icons.Default.ErrorOutline
                )
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(BentoSubCardShape)
                    .clickable { showIssuesDetail = !showIssuesDetail }
                    .testTag("compliance_banner"),
                shape = BentoSubCardShape,
                color = bannerBg,
                border = BorderStroke(1.1.dp, bannerBorder)
            ) {
                Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Icon(
                            imageVector = statusIcon,
                            contentDescription = validation.summaryFr,
                            tint = bannerFg,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = validation.summaryFr,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = bannerFg
                            )
                            Text(
                                text = buildString {
                                    append(state.activeRegulation.descriptionFr)
                                    if (state.activeRegulation.effectivePeriodFr.isNotBlank()) {
                                        append(" · ")
                                        append(state.activeRegulation.effectivePeriodFr)
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = bannerFg.copy(alpha = 0.86f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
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
                                        modifier = Modifier.size(15.dp),
                                        strokeWidth = 2.dp,
                                        color = bannerFg
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = "Vérifier les mises à jour de la réglementation Champions",
                                        tint = bannerFg,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        if (validation.issues.isNotEmpty()) {
                            Icon(
                                imageVector = if (showIssuesDetail) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = "Détails conformité",
                                tint = bannerFg
                            )
                        }
                    }

                    if (state.activeRegulation.id.startsWith("champions_")) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${state.regulationSyncStatus.sourceLabelFr} · ${state.regulationSyncStatus.lastCheckedLabelFr}",
                            style = MaterialTheme.typography.labelSmall,
                            color = bannerFg.copy(alpha = 0.75f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    AnimatedVisibility(visible = showIssuesDetail && validation.issues.isNotEmpty()) {
                        Column {
                            Spacer(Modifier.height(8.dp))
                            HorizontalDivider(color = bannerFg.copy(alpha = 0.20f))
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
        }

        // 1a. Unresolved Poképaste Import Entries Warning
        if (state.lastImportUnresolved.isNotEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = BentoSubCardShape,
                    color = colors.watchSoft,
                    border = BorderStroke(1.dp, colors.watch.copy(alpha = 0.45f))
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

        // 1b. Futuristic Violet Gemini Strategy Summary Banner
        val aiStrategy = state.lastAiTeamStrategy
        if (!aiStrategy.isNullOrBlank()) {
            item {
                PokeMetaAiSurfaceCard(
                    shape = BentoSubCardShape,
                    contentPadding = PaddingValues(start = 14.dp, top = 11.dp, bottom = 11.dp, end = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = Color(0xFFE9D5FF),
                            modifier = Modifier.size(18.dp).padding(top = 2.dp)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "STRATÉGIE GÉNÉRÉE PAR L'IA",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.6.sp
                                ),
                                color = Color(0xFFD8B4FE)
                            )
                            Text(
                                text = aiStrategy,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.94f)
                            )
                        }
                        IconButton(onClick = onDismissAiStrategy, modifier = Modifier.size(30.dp)) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Fermer le résumé IA",
                                tint = Color(0xFFE9D5FF),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // 2. Esports Team Command Deck (Title + Score + 6-Slot Circular Avatar Strip + Actions)
        item {
            PokeMetaBentoCard(
                borderColor = colors.electricGreen.copy(alpha = 0.35f),
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ROSTER ACTIF · ${state.members.size}/6",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.7.sp
                            ),
                            color = colors.electricGreen
                        )
                        Text(
                            text = state.teamName,
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    // Expressive gradient Global Score Badge
                    Surface(
                        shape = SoftChipShape,
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                        modifier = Modifier.shadow(
                            elevation = 6.dp,
                            shape = SoftChipShape,
                            ambientColor = colors.electricGreen.copy(alpha = 0.38f)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .background(
                                    Brush.linearGradient(
                                        listOf(colors.electricGreenDeep, colors.electricGreen, colors.mauve)
                                    )
                                )
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "SCORE",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, letterSpacing = 0.6.sp),
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Text(
                                text = "${state.analysis.scores.overall}",
                                style = MonoLargeStyle.copy(fontSize = 18.sp),
                                color = Color.White
                            )
                        }
                    }
                }

                // 6-Pokémon Quick Circular Roster Strip (inspired by Pro Team Builder reference)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (slot in 0 until 6) {
                        val m = state.members.getOrNull(slot)
                        if (m != null) {
                            val tCol = m.activeTypes.first().color
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            listOf(
                                                tCol.copy(alpha = if (colors.isDark) 0.42f else 0.28f),
                                                colors.surfaceSubtle
                                            )
                                        )
                                    )
                                    .bounceClick { onEditMember(m) },
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    modifier = Modifier.matchParentSize(),
                                    shape = CircleShape,
                                    color = Color.Transparent,
                                    border = BorderStroke(1.4.dp, tCol.copy(alpha = 0.65f))
                                ) {}
                                PokemonSprite(
                                    pokemonId = m.activeSpriteId,
                                    contentDescription = m.species.nameFr,
                                    primaryType = m.activeTypes.first(),
                                    spriteMode = state.spriteMode,
                                    shiny = state.shinyEnabled,
                                    size = 44.dp
                                )
                            }
                        } else {
                            Surface(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .bounceClick(onClick = onOpenPokedexForAdd),
                                shape = CircleShape,
                                color = colors.surfaceSubtle,
                                border = BorderStroke(1.2.dp, colors.electricGreen.copy(alpha = 0.35f))
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Ajouter Pokémon",
                                        tint = colors.electricGreen,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Preset switcher pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    state.savedTeams.take(4).forEach { saved ->
                        val isSelected = saved.id == state.activeTeamId
                        val isAntiMeta = saved.archetypeTag == "ANTI-META"
                        val activeBrush = if (isAntiMeta) {
                            Brush.horizontalGradient(listOf(colors.mauveDeep, colors.mauve))
                        } else {
                            Brush.horizontalGradient(listOf(colors.electricGreenDeep, colors.electricGreen))
                        }
                        Surface(
                            modifier = Modifier
                                .clip(PillShape)
                                .bounceClick { onLoadSavedTeam(saved) },
                            shape = PillShape,
                            color = if (isSelected) Color.Transparent else colors.surfaceSubtle,
                            border = BorderStroke(1.dp, if (isSelected) Color.Transparent else colors.hairline)
                        ) {
                            Text(
                                text = "${saved.archetypeTag} · ${saved.name.substringBefore("—").trim()}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isSelected) Color.White else colors.textSecondary,
                                maxLines = 1,
                                modifier = Modifier
                                    .then(if (isSelected) Modifier.background(activeBrush) else Modifier)
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Distinctive Action Strip (Violet AI pill + Emerald/Slate tactical actions)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    SoftActionPill(Icons.Default.AutoAwesome, "Créer avec IA", "btn_team_ai_builder", onOpenAiTeamBuilder, isAiHighlight = true)
                    SoftActionPill(Icons.Default.AddCircleOutline, "Nouvelle", "btn_new_empty_team", onStartNewEmptyTeam)
                    SoftActionPill(Icons.Default.SwapVert, "Poképaste", "btn_pokepaste", onOpenImportExport)
                    SoftActionPill(Icons.Default.BookmarkAdd, "Sauvegarder", "btn_save_team", onOpenSaveTeam)
                    SoftActionPill(Icons.Default.FolderOpen, "Mes Équipes (${state.savedTeams.size})", "btn_saved_teams", onOpenSavedTeamsList)
                    SoftActionPill(Icons.Default.Share, "Partager", "btn_share_team", onOpenShare)
                    SoftActionPill(Icons.Default.Tune, "Règles JSON", "btn_custom_rules", onOpenCustomRuleset)
                }
            }
        }

        // 3. Elemental Pokémon Showcase Cards (or Rich Empty State)
        if (state.members.isEmpty()) {
            item {
                PokeMetaBentoCard(
                    borderColor = colors.electricGreen.copy(alpha = 0.40f),
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Votre équipe est prête (0/6)",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Ajoutez vos Pokémon un par un depuis le Pokédex ou lancez le Studio IA pour composer une équipe 100 % légale en ${state.activeRegulation.shortName}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                        AddPokemonOpenButton(onClick = onOpenPokedexForAdd)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(PillShape)
                                .bounceClick(onClick = onOpenAiTeamBuilder),
                            shape = PillShape,
                            color = Color.Transparent
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.horizontalGradient(listOf(colors.mauveDeep, colors.mauve, colors.mauveVivid))
                                    )
                                    .padding(vertical = 13.dp, horizontal = 16.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Générer une équipe avec l'IA",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        } else {
            item {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val twoColumns = maxWidth >= 640.dp
                    val totalItems = (state.members.size + if (state.members.size < 6) 1 else 0).coerceAtMost(6)

                    if (twoColumns) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            for (rowStart in 0 until totalItems step 2) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    for (col in 0..1) {
                                        val idx = rowStart + col
                                        Box(modifier = Modifier.weight(1f)) {
                                            if (idx < state.members.size) {
                                                val member = state.members[idx]
                                                ElementalPokemonCard(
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
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            state.members.forEachIndexed { idx, member ->
                                ElementalPokemonCard(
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

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun SoftActionPill(
    icon: ImageVector,
    label: String,
    testTag: String,
    onClick: () -> Unit,
    isAiHighlight: Boolean = false
) {
    val colors = PokeMetaTheme.colors
    Surface(
        modifier = Modifier
            .clip(PillShape)
            .bounceClick(onClick = onClick)
            .testTag(testTag),
        shape = PillShape,
        color = if (isAiHighlight) Color.Transparent else colors.surfaceSubtle,
        border = BorderStroke(
            1.dp,
            if (isAiHighlight) colors.mauveVivid.copy(alpha = 0.65f) else colors.hairline
        )
    ) {
        Row(
            modifier = Modifier
                .then(
                    if (isAiHighlight) {
                        Modifier.background(
                            Brush.horizontalGradient(listOf(colors.mauveDeep, colors.mauve))
                        )
                    } else Modifier
                )
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isAiHighlight) Color.White else colors.electricGreen,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (isAiHighlight) FontWeight.Bold else FontWeight.SemiBold
                ),
                color = if (isAiHighlight) Color.White else colors.textPrimary,
                maxLines = 1
            )
        }
    }
}

/**
 * Signature PokéMeta Elemental Showcase Card:
 * - Rich saturated type-gradient hero header with flowing light waves, large 112.dp sprite & prominent name
 * - Structured tactical lower deck: 2×2 official-logo move grid, exact 6-stat bar (with nature ▲/▼ + SP/EV),
 *   animated Speed gauge, Tera/Mega toggles, and Lock/Edit/Remove controls.
 */
@Composable
private fun ElementalPokemonCard(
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
    val primaryType = activeTypes.first()
    val secondaryType = activeTypes.getOrNull(1)
    val heroGradient = remember(primaryType, secondaryType, colors.isDark) {
        elementalCardGradient(primaryType, secondaryType, colors.isDark)
    }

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
            .shadow(
                elevation = if (colors.isDark) 8.dp else 12.dp,
                shape = BentoCardShape,
                ambientColor = primaryType.color.copy(alpha = if (colors.isDark) 0.42f else 0.30f),
                spotColor = primaryType.color.copy(alpha = if (colors.isDark) 0.38f else 0.26f)
            )
            .clip(BentoCardShape)
            .clickable(onClick = onEdit)
            .testTag("team_slot_${slotIndex + 1}"),
        shape = BentoCardShape,
        color = colors.surfaceCard,
        border = BorderStroke(1.2.dp, primaryType.color.copy(alpha = if (colors.isDark) 0.50f else 0.38f))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // === TOP ELEMENTAL HERO BANNER ===
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.linearGradient(heroGradient))
            ) {
                // Organic luminous wave + geometric Pokéball sheen behind sprite
                Canvas(modifier = Modifier.matchParentSize()) {
                    // Flowing light ribbon
                    val wave = Path().apply {
                        moveTo(0f, size.height * 0.78f)
                        quadraticTo(
                            size.width * 0.35f, size.height * 0.30f,
                            size.width * 0.72f, size.height * 0.62f
                        )
                        quadraticTo(
                            size.width * 0.88f, size.height * 0.74f,
                            size.width, size.height * 0.28f
                        )
                        lineTo(size.width, size.height)
                        lineTo(0f, size.height)
                        close()
                    }
                    drawPath(
                        path = wave,
                        brush = Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.16f),
                                Color.White.copy(alpha = 0.03f)
                            )
                        )
                    )
                    // Soft radial studio spotlight behind sprite
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color.White.copy(alpha = 0.30f), Color.Transparent),
                            center = Offset(size.width * 0.18f, size.height * 0.50f),
                            radius = size.height * 0.80f
                        )
                    )
                    // Subtle oversized Pokéball rim on top-right
                    val wmC = Offset(size.width * 0.92f, size.height * 0.22f)
                    val wmR = size.height * 0.54f
                    val wmCol = Color.White.copy(alpha = 0.10f)
                    drawCircle(wmCol, wmR, wmC, style = Stroke(8.dp.toPx()))
                    drawCircle(wmCol, wmR * 0.28f, wmC, style = Stroke(5.dp.toPx()))
                }

                // Dex Number watermark top-right
                Text(
                    text = dexNumber,
                    style = MonoLargeStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.ExtraBold),
                    color = Color.White.copy(alpha = 0.55f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 10.dp, end = 14.dp)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // LARGE Commanding Sprite integrated into the elemental stage
                    PokemonSprite(
                        pokemonId = member.activeSpriteId,
                        contentDescription = displayName,
                        primaryType = primaryType,
                        spriteMode = state.spriteMode,
                        shiny = state.shinyEnabled,
                        size = 112.dp,
                        heldItem = member.item.takeIf { it.isNotBlank() },
                        showWatermark = true,
                        onVibrantBackground = true
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        // Bold prominent Pokémon Name
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.4).sp
                            ),
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(end = 34.dp)
                        )

                        // High-contrast Types Pills with Official Logos
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            activeTypes.forEach { TypeBadge(type = it, compact = false, onVibrantSurface = true) }
                        }

                        // Legality + Tactical Role pills
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (legality != null) {
                                LegalityBadge(
                                    status = legality.status,
                                    restrictedCounter = restrictedCounter,
                                    onVibrantSurface = true
                                )
                            }
                            roles.firstOrNull()?.let { role ->
                                Surface(
                                    shape = PillShape,
                                    color = Color.White.copy(alpha = 0.22f),
                                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.35f))
                                ) {
                                    Text(
                                        text = role.labelFr,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        // Ability & Held Item crisp frosted tag
                        val abilityFr = PokemonDatabase.translateAbilityToFr(member.activeAbility)
                        val itemFr = if (member.item.isBlank()) "Sans objet" else PokemonDatabase.translateItemToFr(member.item)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.Black.copy(alpha = 0.26f)
                        ) {
                            Text(
                                text = "$abilityFr · $itemFr",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White.copy(alpha = 0.94f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // === LOWER PRO TACTICAL DECK (Tight, Rich, Zero Wasted Space) ===
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 2×2 Moves Grid with Real Official Type Logos + Power Badge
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
                                        shape = SoftChipShape,
                                        color = mvColor.copy(alpha = if (colors.isDark) 0.14f else 0.09f),
                                        border = BorderStroke(0.9.dp, mvColor.copy(alpha = if (colors.isDark) 0.36f else 0.26f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                                color = colors.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (mv != null) {
                                                Text(
                                                    text = if (mv.power > 0) "${mv.power}" else "STA",
                                                    style = MonoSmallStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                                    color = if (colors.isDark) mvColor.lighten(0.28f) else mvColor.darken(0.22f)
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

                // 6-Stat Pro Telemetry Strip (inspired by Pro Team Detail reference!)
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
                    shape = SoftChipShape,
                    color = colors.surfaceSubtle,
                    border = BorderStroke(0.8.dp, colors.hairline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 7.dp),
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
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = if (isPlus) colors.electricGreen else if (isMinus) colors.critical else colors.textPrimary
                                )
                                Text(
                                    text = if (useSp) "${invVal}SP" else "$invVal",
                                    style = MonoSmallStyle.copy(fontSize = 9.sp),
                                    color = if (invVal > 0) colors.mauve else colors.textMuted
                                )
                            }
                        }
                    }
                }

                // Expressive Gradient Speed Bar + Budget Counter
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "VIT $effSpeed",
                        style = MonoSmallStyle.copy(fontWeight = FontWeight.ExtraBold),
                        color = colors.electricGreen
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(8.dp)
                            .clip(PillShape)
                            .background(colors.surfaceMuted)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(animSpeedRatio)
                                .clip(PillShape)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(primaryType.color, colors.electricGreenVivid)
                                    )
                                )
                        )
                    }
                    Text(
                        text = if (useSp) {
                            "SP ${member.effectiveSpSpread.total}/${state.activeRegulation.maxTotalSp}"
                        } else {
                            "Nv.${state.activeRegulation.defaultLevel}"
                        },
                        style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                        color = colors.textSecondary
                    )
                }

                // Footer Controls: Tera / Mega Toggles + Lock / Edit / Remove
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
                                color = if (active) member.teraType.color else colors.surfaceSubtle,
                                border = BorderStroke(
                                    1.dp,
                                    if (active) Color.White.copy(alpha = 0.40f) else member.teraType.color.copy(alpha = 0.45f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    PokemonTypeLogo(
                                        type = member.teraType,
                                        size = 16.dp,
                                        withBadgeCircle = !active,
                                        iconTint = Color.White
                                    )
                                    Text(
                                        text = "Téra ${member.teraType.nameFr}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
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
                                color = if (active) colors.mauve else colors.surfaceSubtle,
                                border = BorderStroke(
                                    1.dp,
                                    if (active) colors.mauveVivid else colors.mauve.copy(alpha = 0.45f)
                                )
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
                                    contentDescription = if (member.isLocked) "Déverrouiller $displayName" else "Verrouiller $displayName contre remplacement",
                                    tint = if (member.isLocked) colors.electricGreen else colors.textMuted,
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
                            color = colors.mauveSoft
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.Edit,
                                    contentDescription = "Éditer $displayName",
                                    tint = colors.mauve,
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
                            color = colors.criticalSoft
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
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
private fun AddPokemonOpenButton(onClick: () -> Unit) {
    val colors = PokeMetaTheme.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 8.dp,
                shape = PillShape,
                ambientColor = colors.electricGreen.copy(alpha = 0.35f)
            )
            .clip(PillShape)
            .bounceClick(onClick = onClick)
            .testTag("btn_add_pokemon_slot"),
        shape = PillShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(listOf(colors.electricGreenDeep, colors.electricGreen, colors.electricGreenVivid))
                )
                .padding(vertical = 14.dp, horizontal = 16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.AddCircle,
                contentDescription = "Ajouter un Pokémon",
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Ajouter un Pokémon (Pokédex intégral EN/FR)",
                style = MaterialTheme.typography.titleSmall,
                color = Color.White
            )
        }
    }
}
