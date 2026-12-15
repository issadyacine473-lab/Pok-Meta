package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DiscoveryItem
import com.example.data.DiscoveryOrigin
import com.example.data.DynamicDiscoveryEngine
import com.example.data.RegulationsCatalog
import com.example.data.styleLabel
import com.example.data.TeamStorageRepository
import com.example.model.*
import com.example.ui.components.FormatLogo
import com.example.ui.components.PokemonSprite
import com.example.ui.components.bounceClick
import com.example.ui.theme.*
import com.example.viewmodel.AnalyzerUiState

private val HomeCardShape = RoundedCornerShape(24.dp)
private val HomeInsetShape = RoundedCornerShape(16.dp)

internal enum class TeamAction(val label: String, val icon: ImageVector) {
    OPEN("Modifier", Icons.Outlined.Edit),
    PIN("Épingler", Icons.Outlined.PushPin),
    COVER("Choisir la couverture", Icons.Outlined.Image),
    ANALYZE("Analyser", Icons.Outlined.Analytics),
    RENAME("Renommer", Icons.Outlined.DriveFileRenameOutline),
    COPY("Dupliquer", Icons.Outlined.ContentCopy),
    SHARE("Partager", Icons.Outlined.Share),
    DELETE("Supprimer", Icons.Outlined.Delete)
}

internal enum class Shortcut(val title: String, val icon: ImageVector, val tag: String) {
    NEW("Nouvelle", Icons.Default.Add, "hub_btn_create_empty"),
    AI("Générer", Icons.Default.AutoAwesome, "hub_btn_ai_builder"),
    IMPORT("Importer", Icons.Outlined.FileDownload, "hub_btn_import_pokepaste"),
    RULES("Règles", Icons.AutoMirrored.Outlined.MenuBook, "hub_btn_rules")
}

@Composable
internal fun WelcomeHubScreen(
    state: AnalyzerUiState,
    library: TeamLibrary,
    onAction: (TeamAction, SavedTeam) -> Unit,
    onShortcut: (Shortcut) -> Unit,
    onAll: () -> Unit,
    onCreate: () -> Unit,
    onResume: () -> Unit,
    onCommunity: (() -> Unit)? = null,
    onTemplates: (() -> Unit)? = null,
    listState: LazyListState = rememberLazyListState()
) {
    val c = PokeMetaTheme.colors
    val teams = library.personal
    LazyColumn(
        Modifier.fillMaxSize().testTag("welcome_hub_screen"),
        state = listState,
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item("title") {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Mes équipes", Modifier.weight(1f), color = c.textPrimary,
                    style = MaterialTheme.typography.displaySmall, fontSize = 29.sp)
                if (onCommunity != null) {
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(PillShape)
                            .bounceClick(onClick = onCommunity)
                            .testTag("hub_btn_community"),
                        shape = PillShape,
                        color = c.surfaceCard
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Outlined.Forum, contentDescription = null, tint = c.textPrimary, modifier = Modifier.size(18.dp))
                            Text("Communauté", style = MaterialTheme.typography.labelLarge, color = c.textPrimary)
                        }
                    }
                }
                if (teams.isNotEmpty()) {
                    IconButton(onClick = onAll, modifier = Modifier.testTag("hub_library")) {
                        Icon(Icons.Outlined.Search, "Rechercher et trier mes équipes", tint = c.textPrimary)
                    }
                }
            }
        }
        if (!state.libraryReady) {
            items(3) { i ->
                Spacer(Modifier.fillMaxWidth().height(if (i == 0) 216.dp else 120.dp)
                    .background(c.surfaceMuted, HomeCardShape))
            }
            return@LazyColumn
        }
        if (teams.isEmpty()) {
            if (!state.hasUnsavedChanges) item("empty") {
                EmptyLibrary(state, library.examples.firstOrNull()?.members?.lastOrNull(), onCreate)
            }
        }
        items(teams, key = { "team_${it.id}" }, contentType = { "team" }) { team ->
            TeamCard(team, state, featured = team.id == teams.first().id, onAction = onAction)
        }
        if (state.hasUnsavedChanges) {
            item("draft") {
                Row(Modifier.fillMaxWidth().clip(HomeInsetShape).background(c.surfaceCard)
                    .bounceClick(onClick = onResume).padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Outlined.Edit, null, tint = c.textPrimary)
                    Column(Modifier.weight(1f)) {
                        Text("Reprendre le brouillon", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                        Text(state.teamName, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Icon(Icons.Default.ChevronRight, null, tint = c.textPrimary)
                }
            }
        }
        if (teams.isEmpty() && !state.hasUnsavedChanges) item("start_actions") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf(Shortcut.IMPORT, Shortcut.RULES).forEach { action ->
                    Row(Modifier.weight(1f).clip(HomeInsetShape).background(c.surfaceCard)
                        .bounceClick { onShortcut(action) }.testTag(action.tag).heightIn(min = 60.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically) {
                        Icon(action.icon, null, tint = c.textPrimary)
                        Text(action.title, style = MaterialTheme.typography.labelLarge, color = c.textPrimary)
                    }
                }
            }
        }
        if (teams.isNotEmpty() || state.hasUnsavedChanges) item("quick") {
            SectionTitle("Actions rapides")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Shortcut.entries.forEach { action ->
                    val ai = action == Shortcut.AI
                    Column(Modifier.weight(1f).clip(HomeInsetShape).bounceClick { onShortcut(action) }
                        .testTag(action.tag).padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(54.dp).background(if (ai) c.mauveSoft else c.surfaceCard,
                            RoundedCornerShape(18.dp)), contentAlignment = Alignment.Center) {
                            Icon(action.icon, null, Modifier.size(26.dp),
                                tint = if (ai) c.mauveOnSoft else c.textPrimary)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(action.title, style = MaterialTheme.typography.labelLarge,
                            textAlign = TextAlign.Center, color = c.textPrimary)
                    }
                }
            }
        }
        val discoverEntries = state.discoveryItems.ifEmpty {
            library.discover.map { team ->
                DynamicDiscoveryEngine.originForTeamId(team.id) ?: DiscoveryItem(
                    team = team,
                    categoryFr = when (team.archetypeTag) {
                        "META" -> "Méta"
                        "ANTI-META" -> "Anti-méta"
                        "CHAMPIONS M-D" -> "Méga-Évolution"
                        else -> team.archetypeTag
                    },
                    origin = DiscoveryOrigin.POKEMETA_CURATED,
                    originDetailFr = "Composition PokéMeta",
                    supportedRegulationIds = setOf(team.regulationId)
                )
            }
        }
        if (discoverEntries.isNotEmpty()) {
            item("discover") {
                Column(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        SectionTitle("Découvrir")
                        if (onTemplates != null) TextButton(onClick = onTemplates) { Text("Tout voir") }
                    }
                    Row(
                        modifier = Modifier.padding(bottom = 4.dp).testTag("discover_live_meta_caption"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            Modifier
                                .size(7.dp)
                                .background(
                                    if (state.metaSyncMetadata.isLiveSynced) c.electricGreen else c.textMuted,
                                    CircleShape
                                )
                        )
                        Text(
                            text = buildString {
                                append("Rotation 12h · ")
                                append(state.activeRegulation.shortName)
                                if (state.metaSyncMetadata.publicationDateLabelFr.isNotBlank()) {
                                    append(" · ")
                                    append(state.metaSyncMetadata.publicationDateLabelFr)
                                }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = c.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            items(discoverEntries, key = { "example_${it.team.id}" }, contentType = { "example" }) { entry ->
                ExampleCard(entry, state) { onAction(TeamAction.OPEN, entry.team) }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, Modifier.padding(top = 14.dp, bottom = 12.dp), style = MaterialTheme.typography.headlineSmall,
        fontSize = 20.sp, color = PokeMetaTheme.colors.textPrimary)
}

@Composable
internal fun TeamBackdrop(lead: TeamMember?, modifier: Modifier) {
    val type = lead?.activeTypes?.firstOrNull() ?: PokemonType.GRASS
    val dark = PokeMetaTheme.colors.isDark
    val gradient = remember(type, dark) {
        val base = type.coverColor
        val accent = shiftElementalAccent(type)
        // Keep the text side bright (or deep in night mode), including on Electric and Dark teams.
        if (dark) listOf(base.darken(.78f), accent.darken(.46f))
        else listOf(base.lighten(.82f), base.lighten(.57f), lerpColor(base, accent, .54f).lighten(.08f))
    }
    Canvas(modifier.background(Brush.horizontalGradient(gradient))) {
        val center = Offset(size.width * .79f, size.height * .42f)
        val r = size.width * .26f
        val ink = Color.White.copy(alpha = if (dark) .08f else .24f)
        val stroke = Stroke(width = r * .12f)
        rotate(-22f, center) {
            drawCircle(ink, r, center, style = stroke)
            drawCircle(ink, r * .28f, center, style = stroke)
            for (sign in listOf(-1, 1)) {
                drawLine(ink, center + Offset(sign * r * .34f, 0f),
                    center + Offset(sign * r * .94f, 0f), strokeWidth = stroke.width)
            }
        }
    }
}

@Composable
private fun Artwork(member: TeamMember, state: AnalyzerUiState, size: Dp, modifier: Modifier = Modifier) {
    PokemonSprite(
        member.activeSpriteId, member.species.nameFr,
        member.activeTypes.firstOrNull() ?: PokemonType.NORMAL,
        state.spriteMode, state.shinyEnabled || member.isShiny, modifier, size, clean = true
    )
}

@Composable
private fun Lineup(team: SavedTeam, state: AnalyzerUiState, featured: Boolean) {
    val c = PokeMetaTheme.colors
    Row(
        Modifier.fillMaxWidth().testTag("lineup_${team.id}")
            .background(if (featured) c.surfaceCard.copy(alpha = .85f) else Color.Transparent, HomeInsetShape)
            .padding(horizontal = 4.dp, vertical = if (featured) 6.dp else 0.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(6) { slot ->
            val member = team.members.getOrNull(slot)
            Box(Modifier.weight(1f).height(50.dp).testTag("slot_${team.id}_$slot"),
                contentAlignment = Alignment.Center) {
                if (member != null) {
                    Artwork(member, state, 50.dp)
                } else {
                    Icon(Icons.Outlined.Add, "Place ${slot + 1} libre",
                        Modifier.size(26.dp).background(c.surfaceMuted, CircleShape).padding(5.dp), tint = c.textSecondary)
                }
            }
        }
    }
}

@Composable
internal fun TeamCard(
    team: SavedTeam,
    state: AnalyzerUiState,
    featured: Boolean = false,
    asTemplate: Boolean = false,
    onAction: (TeamAction, SavedTeam) -> Unit
) {
    val c = PokeMetaTheme.colors
    val lead = team.cover
    val style = remember(team) { team.styleLabel() }
    val score = if (team.id == state.activeTeamId && !state.isAnalyzing && !state.hasUnsavedChanges &&
        state.members.isNotEmpty()) state.analysis.scores.overall else team.savedScore
    val format = RegulationsCatalog.findById(team.regulationId, state.customRegulation).shortName
    Box(
        Modifier.fillMaxWidth().clip(HomeCardShape).background(c.surfaceCard)
            .bounceClick(pressedScale = .98f) { onAction(TeamAction.OPEN, team) }
            .testTag("team_${team.id}")
    ) {
        if (featured) TeamBackdrop(lead, Modifier.matchParentSize())
        Column(Modifier.padding(12.dp)) {
            Box(Modifier.fillMaxWidth()) {
                if (featured && lead != null) {
                    Artwork(lead, state, 166.dp, Modifier.align(Alignment.CenterEnd)
                        .padding(top = 20.dp).fillMaxWidth(.48f))
                }
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    if (featured) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Row(Modifier.clip(PillShape).bounceClick(haptic = true) { onAction(TeamAction.PIN, team) }
                                .testTag("pin_${team.id}").heightIn(min = 48.dp).padding(start = 4.dp, end = 12.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Icon(if (team.pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                    if (team.pinned) "Désépingler" else "Épingler", Modifier.size(17.dp), tint = c.textPrimary)
                                Text(if (team.pinned) "Épinglée" else "Épingler", style = MaterialTheme.typography.labelLarge,
                                    color = c.textPrimary)
                            }
                            if (score != null) {
                                Text("$score/100", Modifier.background(c.surfaceCard.copy(alpha = .8f), PillShape)
                                    .padding(horizontal = 10.dp, vertical = 4.dp), color = c.textPrimary, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                    Column(Modifier.fillMaxWidth(if (featured && lead != null) .54f else 1f)
                        .padding(start = 5.dp, end = if (featured) 2.dp else 58.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(team.name, style = if (featured) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge,
                            fontSize = if (featured) 23.sp else 18.sp,
                            color = c.textPrimary, maxLines = if (featured) 3 else 2, overflow = TextOverflow.Ellipsis)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            FormatLogo(team.regulationId, Modifier.size(16.dp))
                            Text(if (featured) format else "$format · $style", color = if (featured) c.textPrimary else c.textSecondary,
                                style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        if (featured) Text(style, color = c.textPrimary, style = MaterialTheme.typography.bodyMedium)
                        if (featured) {
                            Row(Modifier.padding(top = 6.dp).background(c.textPrimary, PillShape)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Text("Reprendre", style = MaterialTheme.typography.labelLarge, color = c.surfaceCard)
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, null,
                                    Modifier.padding(start = 5.dp).size(16.dp), tint = c.surfaceCard)
                            }
                        }
                    }
                }
                if (!asTemplate) {
                    Box(Modifier.align(Alignment.TopEnd)) { TeamMenu(team, featured, onAction) }
                } else {
                    Icon(Icons.Default.ChevronRight, null, Modifier.align(Alignment.CenterEnd), tint = c.textSecondary)
                }
                if (!featured && !asTemplate && score != null) {
                    Text("$score/100", Modifier.align(Alignment.TopEnd).padding(top = 39.dp, end = 2.dp),
                        style = MaterialTheme.typography.labelMedium, color = c.electricGreenOnSoft)
                }
            }
            Spacer(Modifier.height(if (featured) 14.dp else 10.dp))
            Lineup(team, state, featured)
        }
    }
}

@Composable
private fun TeamMenu(team: SavedTeam, featured: Boolean, onAction: (TeamAction, SavedTeam) -> Unit) {
    val c = PokeMetaTheme.colors
    var expanded by remember { mutableStateOf(false) }
    IconButton(onClick = { expanded = true }, modifier = Modifier.testTag("team_menu_${team.id}")) {
        Icon(Icons.Default.MoreHoriz, "Options de ${team.name}",
            Modifier.size(34.dp).background(c.surfaceCard.copy(alpha = if (featured) .85f else 1f), CircleShape)
                .padding(6.dp), tint = c.textPrimary)
    }
    DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
        TeamAction.entries.forEach { action ->
            val tint = if (action == TeamAction.DELETE) c.critical else c.textPrimary
            DropdownMenuItem(
                text = { Text(if (action == TeamAction.PIN && team.pinned) "Désépingler" else action.label, color = tint) },
                leadingIcon = { Icon(action.icon, null, tint = tint) },
                onClick = { expanded = false; onAction(action, team) }
            )
        }
    }
}

@Composable
private fun EmptyLibrary(state: AnalyzerUiState, lead: TeamMember?, onCreate: () -> Unit) {
    val c = PokeMetaTheme.colors
    Box(Modifier.fillMaxWidth().clip(HomeCardShape).bounceClick(onClick = onCreate)
        .testTag("first_team")) {
        TeamBackdrop(lead, Modifier.matchParentSize())
        if (lead != null) {
            Artwork(lead, state, 168.dp, Modifier.align(Alignment.CenterEnd).fillMaxWidth(.44f))
        }
        Column(Modifier.fillMaxWidth(.56f).padding(start = 18.dp, end = 6.dp, top = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Crée ta première équipe", style = MaterialTheme.typography.headlineMedium, color = c.textPrimary)
            Row(Modifier.background(c.textPrimary, PillShape).padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Add, null, Modifier.size(18.dp), tint = c.surfaceCard)
                Text("Créer", Modifier.padding(start = 6.dp), style = MaterialTheme.typography.labelLarge, color = c.surfaceCard)
            }
        }
    }
}

@Composable
private fun ExampleCard(entry: DiscoveryItem, state: AnalyzerUiState, onClick: () -> Unit) {
    val c = PokeMetaTheme.colors
    val team = entry.team
    val lead = team.cover
    Box(Modifier.fillMaxWidth().heightIn(min = 132.dp).clip(HomeCardShape)
        .bounceClick(onClick = onClick).testTag("hub_preset_${team.id}")) {
        TeamBackdrop(lead, Modifier.matchParentSize())
        if (lead != null) Artwork(lead, state, 112.dp, Modifier.align(Alignment.CenterEnd)
            .fillMaxWidth(.42f).padding(end = 8.dp))
        Column(Modifier.align(Alignment.CenterStart).fillMaxWidth(.58f)
            .padding(start = 16.dp, end = 4.dp, top = 14.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = entry.categoryFr,
                    style = MaterialTheme.typography.labelMedium,
                    color = c.textPrimary
                )
                Text(
                    text = entry.origin.badgeFr,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = if (entry.origin == DiscoveryOrigin.COMPETITIVE_TOURNAMENT) c.electricGreenOnSoft else c.textPrimary,
                    modifier = Modifier
                        .background(
                            if (entry.origin == DiscoveryOrigin.COMPETITIVE_TOURNAMENT) {
                                c.electricGreenSoft.copy(alpha = 0.85f)
                            } else {
                                c.surfaceCard.copy(alpha = 0.72f)
                            },
                            PillShape
                        )
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
            Text(team.members.take(2).joinToString(" + ") { it.species.nameFr }.ifBlank { team.name },
                style = MaterialTheme.typography.titleMedium, color = c.textPrimary, maxLines = 3,
                overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("Essayer", style = MaterialTheme.typography.labelLarge, color = c.textPrimary)
                Icon(Icons.AutoMirrored.Filled.ArrowForward, null, Modifier.size(17.dp), tint = c.textPrimary)
            }
        }
    }
}

@Preview(widthDp = 390, heightDp = 740, showBackground = true)
@Preview(widthDp = 320, heightDp = 640, showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HomePreview() {
    val dark = androidx.compose.foundation.isSystemInDarkTheme()
    val examples = TeamStorageRepository.defaultPreloadedTeams()
    val teams = examples.mapIndexed { i, t ->
        t.copy(id = "local_$i", name = listOf("Drattak & Latias", "Hyper Offense", "Distorsion")[i],
            lastModifiedEpochMs = 3L - i)
    } + examples
    PokeMetaAppTheme(dark) {
        Surface(color = PokeMetaTheme.colors.canvasBg) {
            WelcomeHubScreen(AnalyzerUiState(libraryReady = true, savedTeams = teams, isDarkTheme = dark),
                TeamLibrary(teams), { _, _ -> }, {}, {}, {}, {})
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CoverPicker(team: SavedTeam, state: AnalyzerUiState, onDismiss: () -> Unit, onSelect: (String) -> Unit) {
    val c = PokeMetaTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = c.canvasBg, contentColor = c.textPrimary
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
            .padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Pokémon de couverture", style = MaterialTheme.typography.headlineMedium)
            Text("Choisis le Pokémon à afficher sur l’accueil pour « ${team.name} ».",
                style = MaterialTheme.typography.bodyLarge, color = c.textSecondary)
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                team.members.chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { member ->
                            val chosen = team.cover?.uid == member.uid
                            Box(Modifier.weight(1f).clip(HomeInsetShape).background(c.surfaceCard)
                                .then(if (chosen) Modifier.border(2.dp, c.textPrimary, HomeInsetShape) else Modifier)
                                .selectable(chosen, role = Role.RadioButton) { onSelect(member.uid) }) {
                                Column(Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally) {
                                    Artwork(member, state, 78.dp)
                                    Text(member.species.nameFr, color = c.textPrimary, textAlign = TextAlign.Center,
                                        style = MaterialTheme.typography.labelMedium)
                                }
                                if (chosen) Icon(Icons.Default.CheckCircle, null,
                                    Modifier.align(Alignment.TopEnd).padding(7.dp).size(18.dp))
                            }
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("Annuler") }
        }
    }
}
