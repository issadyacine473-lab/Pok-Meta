package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.*
import com.example.model.PokemonType
import com.example.model.TeamMember
import com.example.pro.ProModule
import com.example.ui.components.PokemonSprite
import com.example.ui.theme.*
import com.example.viewmodel.AnalyzerUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ProDestination(val titleFr: String, val module: ProModule?) {
    HUB("PokéMeta Pro", null),
    SUBSCRIPTION("Offre PokéMeta Pro", null),
    SMART_OPTIMIZER("Smart Optimizer", ProModule.SMART_OPTIMIZER),
    META_INTELLIGENCE("Meta Intelligence", ProModule.META_INTELLIGENCE),
    MATCHUP_LAB("Matchup Lab", ProModule.MATCHUP_LAB),
    ADVANCED_ANALYTICS("Advanced Analytics", ProModule.ADVANCED_ANALYTICS),
    TOURNAMENT_MODE("Tournament Mode", ProModule.TOURNAMENT_MODE),
    TEAM_EVOLUTION("Team Evolution", ProModule.TEAM_EVOLUTION),
    CLOUD_SYNC("Cloud Sync", ProModule.CLOUD_SYNC)
}

@Composable
internal fun ProHubScreen(
    state: AnalyzerUiState,
    onNavigate: (ProDestination) -> Unit,
    onOpenAiCoach: () -> Unit,
    onOpenPreferences: () -> Unit
) {
    val c = PokeMetaTheme.colors
    val entitlement = state.entitlement

    val cards = listOf(
        Triple(ProDestination.SMART_OPTIMIZER, Icons.Outlined.AutoFixHigh, "Optimisation auto d'équipe"),
        Triple(ProDestination.META_INTELLIGENCE, Icons.Outlined.Insights, "Usage, tendances & contres"),
        Triple(ProDestination.MATCHUP_LAB, Icons.AutoMirrored.Outlined.CompareArrows, "Matrice & calculs de dégâts"),
        Triple(ProDestination.ADVANCED_ANALYTICS, Icons.Outlined.Radar, "Radar, heatmap & vitesse"),
        Triple(ProDestination.TOURNAMENT_MODE, Icons.Outlined.EmojiEvents, "Dossiers & suivi de rondes"),
        Triple(ProDestination.TEAM_EVOLUTION, Icons.Outlined.Timeline, "Historique, favoris & scores"),
        Triple(ProDestination.CLOUD_SYNC, Icons.Outlined.CloudSync, "Sync Firebase multi-appareils")
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("pro_hub_screen"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item("pro_status_banner") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(BentoCardShape)
                    .clickable { onNavigate(ProDestination.SUBSCRIPTION) }
                    .testTag("pro_hub_subscription_card"),
                shape = BentoCardShape,
                color = c.surfaceCard,
                border = BorderStroke(1.dp, c.hairline)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(c.surfaceElevated, BentoSubCardShape)
                            .border(1.dp, c.hairline, BentoSubCardShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Outlined.WorkspacePremium,
                            contentDescription = "Logo PokéMeta Pro",
                            tint = c.proGold
                        )
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "PokéMeta Pro",
                                style = MaterialTheme.typography.titleMedium,
                                color = c.textPrimary
                            )
                            if (entitlement.isPro) {
                                Text(
                                    text = "ACTIF",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.electricGreenOnSoft,
                                    modifier = Modifier
                                        .background(c.electricGreenSoft, PillShape)
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = if (entitlement.isPro) {
                                entitlement.effectiveStatus.labelFr
                            } else {
                                "La stratégie sans limites."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = c.textPrimary)
                }
            }
        }

        // Discreet Live Meta status strip
        item("live_meta_strip") {
            Surface(
                shape = BentoSubCardShape,
                color = c.surfaceCard,
                border = BorderStroke(1.dp, c.hairline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        Modifier
                            .size(7.dp)
                            .background(
                                if (state.metaSyncMetadata.isLiveSynced) c.electricGreen else c.textMuted,
                                CircleShape
                            )
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = "Live Meta · ${state.activeRegulation.shortName}",
                            style = MaterialTheme.typography.labelLarge,
                            color = c.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${state.metaSyncMetadata.sourceLabelFr} · ${state.metaSyncMetadata.lastUpdatedLabelFr}",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = if (state.metaSyncMetadata.isLiveSynced) "Synchronisé" else "Gratuit",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.textSecondary
                    )
                }
            }
        }

        items(cards, key = { it.first.name }) { (dest, icon, subtitle) ->
            val mod = dest.module
            val unlocked = mod == null || entitlement.hasAccess(mod)
            val flagDisabled = mod != null && !entitlement.isModuleEnabled(mod)
            ProModuleRowCard(
                title = dest.titleFr,
                subtitle = if (flagDisabled) "Désactivé (Préférences)" else subtitle,
                icon = icon,
                unlocked = unlocked,
                tag = "pro_hub_card_${dest.name.lowercase()}",
                onClick = {
                    if (unlocked) onNavigate(dest) else onNavigate(ProDestination.SUBSCRIPTION)
                }
            )
        }

        item("ai_and_themes_shortcuts") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(BentoSubCardShape)
                        .clickable(onClick = onOpenAiCoach)
                        .testTag("pro_hub_ai_coach"),
                    shape = BentoSubCardShape,
                    color = c.surfaceCard,
                    border = BorderStroke(1.dp, c.hairline)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Outlined.AutoAwesome, null, tint = c.textPrimary)
                        Text("AI Coach Pro", style = MaterialTheme.typography.titleSmall, color = c.textPrimary)
                        Text("Contexte Live Meta", style = MaterialTheme.typography.bodySmall, color = c.textSecondary, maxLines = 1)
                    }
                }
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(BentoSubCardShape)
                        .clickable(onClick = onOpenPreferences)
                        .testTag("pro_hub_themes"),
                    shape = BentoSubCardShape,
                    color = c.surfaceCard,
                    border = BorderStroke(1.dp, c.hairline)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Outlined.Palette, null, tint = c.textPrimary)
                        Text("7 Thèmes Pro", style = MaterialTheme.typography.titleSmall, color = c.textPrimary)
                        Text("Personnalisation", style = MaterialTheme.typography.bodySmall, color = c.textSecondary, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProModuleRowCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    unlocked: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    val c = PokeMetaTheme.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(BentoSubCardShape)
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = BentoSubCardShape,
        color = c.surfaceCard,
        border = BorderStroke(1.dp, c.hairline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(c.surfaceElevated, BentoSubCardShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (unlocked) c.textPrimary else c.textSecondary
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                    if (!unlocked) {
                        Text(
                            text = "PRO",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.textSecondary,
                            modifier = Modifier
                                .background(c.surfaceMuted, PillShape)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = if (unlocked) Icons.AutoMirrored.Filled.ArrowForward else Icons.Default.Lock,
                contentDescription = null,
                tint = if (unlocked) c.textPrimary else c.textMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
internal fun SmartOptimizerScreen(
    state: AnalyzerUiState,
    onApplyProposal: (OptimizerProposal) -> Unit,
    onBackToTeam: () -> Unit
) {
    val c = PokeMetaTheme.colors
    val scope = rememberCoroutineScope()

    var lockedUids by remember(state.members) {
        mutableStateOf(state.members.filter { it.isLocked }.map { it.uid }.toSet())
    }
    var orientation by remember { mutableStateOf(OptimizationOrientation.BALANCED) }
    var maxReplacements by remember { mutableIntStateOf(2) }
    var isRunning by remember { mutableStateOf(false) }
    var proposals by remember { mutableStateOf<List<OptimizerProposal>>(emptyList()) }
    var hasSearched by remember { mutableStateOf(false) }
    var pendingConfirm by remember { mutableStateOf<OptimizerProposal?>(null) }

    val unlockedCount = state.members.count { it.uid !in lockedUids }

    fun runOptimizer() {
        if (state.members.isEmpty() || unlockedCount == 0) return
        scope.launch {
            isRunning = true
            val result = withContext(Dispatchers.Default) {
                SmartOptimizerEngine.generateProposals(
                    members = state.members,
                    regulation = state.activeRegulation,
                    config = OptimizationConfig(
                        lockedMemberUids = lockedUids,
                        orientation = orientation,
                        maxReplacements = maxReplacements.coerceAtMost(unlockedCount)
                    ),
                    liveMeta = state.metaSyncMetadata.snapshot,
                    battleContext = state.analysis.battleContext
                )
            }
            proposals = result
            hasSearched = true
            isRunning = false
        }
    }

    pendingConfirm?.let { proposal ->
        AlertDialog(
            onDismissRequest = { pendingConfirm = null },
            title = { Text("Appliquer cette optimisation ?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Les ${proposal.swaps.size} changement(s) seront appliqués à « ${state.teamName} » (${state.activeRegulation.shortName}). Un point de restauration est automatiquement conservé dans l'historique."
                    )
                    proposal.swaps.forEach { sw ->
                        Text(
                            "• Slot ${sw.slotIndex + 1} : ${sw.outgoing.species.nameFr} → ${sw.incoming.species.nameFr}",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textPrimary
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val chosen = proposal
                        pendingConfirm = null
                        onApplyProposal(chosen)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.buttonPrimaryBg,
                        contentColor = c.buttonPrimaryFg
                    ),
                    modifier = Modifier.testTag("optimizer_confirm_apply")
                ) { Text("Confirmer et appliquer") }
            },
            dismissButton = {
                TextButton(onClick = { pendingConfirm = null }) { Text("Annuler", color = c.textSecondary) }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("smart_optimizer_screen"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (state.members.isEmpty()) {
            item("empty_team") {
                Surface(
                    shape = BentoCardShape,
                    color = c.surfaceCard,
                    border = BorderStroke(1.dp, c.hairline)
                ) {
                    Column(
                        Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Ajoutez d'abord des Pokémon à votre équipe", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                        Text("Smart Optimizer analyse votre composition actuelle dans ${state.activeRegulation.shortName} pour proposer des alternatives 100 % légales.", style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                        Button(
                            onClick = onBackToTeam,
                            shape = UberButtonShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = c.buttonPrimaryBg,
                                contentColor = c.buttonPrimaryFg
                            )
                        ) { Text("Ouvrir l'éditeur d'équipe") }
                    }
                }
            }
            return@LazyColumn
        }

        // 1) Lock Pokémon slots
        item("locks") {
            Surface(
                shape = BentoCardShape,
                color = c.surfaceCard,
                border = BorderStroke(1.dp, c.hairline)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("1. Verrouiller les Pokémon à conserver", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                        Text("${lockedUids.size}/${state.members.size}", style = MonoStatStyle, color = c.textPrimary)
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.members.indices.toList()) { idx ->
                            val m = state.members[idx]
                            val locked = m.uid in lockedUids
                            Column(
                                modifier = Modifier
                                    .width(86.dp)
                                    .clip(BentoSubCardShape)
                                    .background(if (locked) c.surfaceCard else c.surfaceElevated)
                                    .border(
                                        if (locked) 1.5.dp else 1.dp,
                                        if (locked) c.textPrimary else c.hairline,
                                        BentoSubCardShape
                                    )
                                    .clickable {
                                        lockedUids = if (locked) lockedUids - m.uid else lockedUids + m.uid
                                    }
                                    .testTag("optimizer_lock_slot_$idx")
                                    .padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (locked) Icons.Default.Lock else Icons.Default.LockOpen,
                                    contentDescription = if (locked) "Verrouillé" else "Libre",
                                    tint = if (locked) c.textPrimary else c.textMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                                PokemonSprite(
                                    pokemonId = m.activeSpriteId,
                                    contentDescription = m.species.nameFr,
                                    primaryType = m.activeTypes.firstOrNull() ?: PokemonType.NORMAL,
                                    spriteMode = state.spriteMode,
                                    shiny = state.shinyEnabled || m.isShiny,
                                    size = 44.dp,
                                    clean = true
                                )
                                Text(
                                    text = m.species.nameFr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2) Strategic Orientation & Replacement Budget
        item("controls") {
            Surface(
                shape = BentoCardShape,
                color = c.surfaceCard,
                border = BorderStroke(1.dp, c.hairline)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("2. Orientation stratégique", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(OptimizationOrientation.entries) { opt ->
                            val selected = opt == orientation
                            FilterChip(
                                selected = selected,
                                onClick = { orientation = opt },
                                label = { Text(opt.labelFr) },
                                modifier = Modifier.testTag("optimizer_orientation_${opt.name.lowercase()}")
                            )
                        }
                    }
                    Text(orientation.descriptionFr, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)

                    HorizontalDivider(color = c.hairline)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("3. Remplacements maximum", style = MaterialTheme.typography.titleSmall, color = c.textPrimary)
                            Text("$unlockedCount slot(s) déverrouillé(s)", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(1, 2, 3).forEach { count ->
                                val selected = maxReplacements == count
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(PillShape)
                                        .background(if (selected) c.buttonPrimaryBg else c.surfaceElevated)
                                        .clickable { maxReplacements = count }
                                        .testTag("optimizer_max_swaps_$count"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$count",
                                        style = MonoStatStyle,
                                        color = if (selected) c.buttonPrimaryFg else c.textPrimary
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = { runOptimizer() },
                        enabled = !isRunning && unlockedCount > 0,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("btn_run_smart_optimizer"),
                        shape = UberButtonShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = c.buttonPrimaryBg,
                            contentColor = c.buttonPrimaryFg
                        )
                    ) {
                        if (isRunning) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = c.buttonPrimaryFg)
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(if (isRunning) "Analyse des combinaisons légales…" else "Générer des optimisations")
                    }
                }
            }
        }

        // 3) Proposals before/after comparison
        if (hasSearched && proposals.isEmpty() && !isRunning) {
            item("no_proposals") {
                Surface(
                    shape = BentoSubCardShape,
                    color = c.surfaceCard,
                    border = BorderStroke(1.dp, c.hairline)
                ) {
                    Text(
                        text = "Votre équipe est déjà très bien calibrée pour cette orientation avec ces verrous. Essayez une autre orientation ou déverrouillez un slot supplémentaire.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textSecondary,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }

        items(proposals, key = { it.id }) { proposal ->
            OptimizerProposalCard(
                proposal = proposal,
                state = state,
                onRequestApply = { pendingConfirm = proposal }
            )
        }
    }
}

@Composable
private fun OptimizerProposalCard(
    proposal: OptimizerProposal,
    state: AnalyzerUiState,
    onRequestApply: () -> Unit
) {
    val c = PokeMetaTheme.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("optimizer_proposal_${proposal.id}"),
        shape = BentoCardShape,
        color = c.surfaceCard,
        border = BorderStroke(1.dp, c.hairline)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(proposal.titleFr, style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                    Text(proposal.subtitleFr, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                }
                val deltaText = if (proposal.overallDelta >= 0) "+${proposal.overallDelta}" else "${proposal.overallDelta}"
                Text(
                    text = "${proposal.beforeScores.overall} → ${proposal.afterScores.overall} ($deltaText)",
                    style = MonoStatStyle,
                    color = if (proposal.overallDelta >= 0) c.electricGreen else c.critical,
                    modifier = Modifier
                        .background(
                            if (proposal.overallDelta >= 0) c.electricGreenSoft else c.criticalSoft,
                            PillShape
                        )
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }

            // Before/After KPI deltas
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DeltaChip("Défense", proposal.defenseDelta, Modifier.weight(1f))
                DeltaChip("Offense", proposal.offenseDelta, Modifier.weight(1f))
                DeltaChip("Synergie", proposal.synergyDelta, Modifier.weight(1f))
                DeltaChip("Critiques", proposal.criticalThreatsBefore - proposal.criticalThreatsAfter, Modifier.weight(1f))
            }

            // Swaps list
            proposal.swaps.forEach { sw ->
                Surface(
                    shape = BentoSubCardShape,
                    color = c.surfaceElevated
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PokemonSprite(
                            sw.outgoing.activeSpriteId, sw.outgoing.species.nameFr,
                            sw.outgoing.activeTypes.firstOrNull() ?: PokemonType.NORMAL,
                            state.spriteMode, false, size = 38.dp, clean = true
                        )
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, null, Modifier.size(16.dp), tint = c.textSecondary)
                        PokemonSprite(
                            sw.incoming.activeSpriteId, sw.incoming.species.nameFr,
                            sw.incoming.activeTypes.firstOrNull() ?: PokemonType.NORMAL,
                            state.spriteMode, false, size = 42.dp, clean = true
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                "${sw.outgoing.species.nameFr} → ${sw.incoming.species.nameFr}",
                                style = MaterialTheme.typography.titleSmall,
                                color = c.textPrimary
                            )
                            Text(
                                "${sw.incoming.item.ifBlank { "Sans objet" }} · ${sw.incoming.ability}",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.textSecondary
                            )
                        }
                    }
                }
            }

            // Gains, Tradeoffs & Justifications
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Gains", style = MaterialTheme.typography.labelLarge, color = c.textPrimary)
                proposal.gainsFr.forEach { Text("+ $it", style = MaterialTheme.typography.bodySmall, color = c.textSecondary) }
                Spacer(Modifier.height(4.dp))
                Text("Compromis", style = MaterialTheme.typography.labelLarge, color = c.textPrimary)
                proposal.tradeoffsFr.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall, color = c.textSecondary) }
                Spacer(Modifier.height(4.dp))
                Text("Justifications", style = MaterialTheme.typography.labelLarge, color = c.textPrimary)
                proposal.justificationsFr.forEach { Text("— $it", style = MaterialTheme.typography.bodySmall, color = c.textSecondary) }
            }

            Button(
                onClick = onRequestApply,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("optimizer_apply_${proposal.id}"),
                shape = UberButtonShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = c.buttonPrimaryBg,
                    contentColor = c.buttonPrimaryFg
                )
            ) {
                Icon(Icons.Default.CheckCircle, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Appliquer cette optimisation")
            }
        }
    }
}

@Composable
private fun DeltaChip(label: String, delta: Int, modifier: Modifier = Modifier) {
    val c = PokeMetaTheme.colors
    val color = when {
        delta > 0 -> c.electricGreen
        delta < 0 -> c.critical
        else -> c.textSecondary
    }
    Column(
        modifier = modifier
            .background(c.surfaceElevated, SoftChipShape)
            .padding(vertical = 6.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = c.textSecondary, maxLines = 1)
        Text(
            text = if (delta > 0) "+$delta" else "$delta",
            style = MonoStatStyle,
            color = color
        )
    }
}
