package com.example.ui.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.SubcomposeAsyncImage
import com.example.data.MoveCatalog
import com.example.data.PokemonDatabase
import com.example.engine.RegulationEngine
import com.example.engine.StatCalculationEngine
import com.example.model.*
import com.example.ui.components.LegalityBadge
import com.example.ui.components.PokemonSprite
import com.example.ui.components.PokemonTypeLogo
import com.example.ui.components.TypeBadge
import com.example.ui.components.UberPrimaryButton
import com.example.ui.components.UberSecondaryButton
import com.example.ui.components.bounceClick
import com.example.ui.theme.*
import com.example.ui.screens.MemberSections
import com.example.ui.screens.StatChart
import com.example.ui.screens.TeamBackdrop
import com.example.utils.SpriteResolver
import com.example.viewmodel.AnalyzerUiState

@Composable
fun PokedexPickerDialog(
    state: AnalyzerUiState,
    onDismiss: () -> Unit,
    onSelectSlug: (String) -> Unit
) {
    val colors = PokeMetaTheme.colors
    var query by remember { mutableStateOf("") }
    var legalOnly by remember { mutableStateOf(true) }
    var selectedTypeFilter by remember { mutableStateOf<PokemonType?>(null) }

    val filteredEntries = remember(state.pokedexIndex, query, legalOnly, selectedTypeFilter, state.activeRegulation) {
        val q = PokemonDatabase.normalizeKey(query)
        val numericQuery = query.trim().removePrefix("#").toIntOrNull()
        state.pokedexIndex.asSequence()
            .filter { entry ->
                val matchesQuery = q.isBlank() ||
                    (numericQuery != null && entry.id == numericQuery) ||
                    PokemonDatabase.normalizeKey(entry.nameFr).contains(q) ||
                    PokemonDatabase.normalizeKey(entry.nameEn).contains(q) ||
                    PokemonDatabase.normalizeKey(entry.slug).contains(q) ||
                    entry.types.any { PokemonDatabase.normalizeKey(it.nameFr).contains(q) }
                if (!matchesQuery) return@filter false
                if (selectedTypeFilter != null && selectedTypeFilter !in entry.types) return@filter false
                if (!legalOnly) return@filter true
                RegulationEngine.evaluateIndexEntry(entry, state.activeRegulation).isPlayable
            }
            .take(100)
            .toList()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.90f),
            shape = BentoCardShape,
            color = colors.canvasBg,
            border = BorderStroke(1.dp, colors.hairline)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Clean Uber header bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 12.dp, top = 14.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Pokédex",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp
                            ),
                            color = colors.textPrimary
                        )
                        Text(
                            text = "${state.pokedexIndex.size} formes · ${state.activeRegulation.shortName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceMuted)
                            .bounceClick(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Fermer",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Uber-style flat search bar
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = {
                        Text(
                            "Rechercher un Pokémon (FR, EN, #…)",
                            color = colors.textMuted,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null, tint = colors.textPrimary)
                    },
                    trailingIcon = if (query.isNotBlank()) {
                        {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Effacer", tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                            }
                        }
                    } else null,
                    singleLine = true,
                    shape = PillShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("pokedex_search_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.textPrimary,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = colors.surfaceMuted,
                        unfocusedContainerColor = colors.surfaceMuted,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    )
                )

                Spacer(Modifier.height(10.dp))

                // Real Type Emblem Filter Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .clip(PillShape)
                            .clickable { selectedTypeFilter = null },
                        shape = PillShape,
                        color = if (selectedTypeFilter == null) colors.buttonPrimaryBg else colors.surfaceMuted
                    ) {
                        Text(
                            text = "Tous",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (selectedTypeFilter == null) colors.buttonPrimaryFg else colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                    PokemonType.entries.forEach { t ->
                        val isSel = selectedTypeFilter == t
                        Surface(
                            modifier = Modifier
                                .clip(PillShape)
                                .clickable { selectedTypeFilter = if (isSel) null else t },
                            shape = PillShape,
                            color = if (isSel) colors.buttonPrimaryBg else colors.surfaceSubtle
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                PokemonTypeLogo(type = t, size = 15.dp, withBadgeCircle = true)
                                Text(
                                    text = t.shortFr,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (isSel) colors.buttonPrimaryFg else colors.textPrimary
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Uniquement légaux (${state.activeRegulation.shortName})",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = legalOnly,
                        onCheckedChange = { legalOnly = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = colors.electricGreen
                        )
                    )
                }

                HorizontalDivider(color = colors.hairline)

                if (state.isPokedexSyncing || state.isLoadingSpeciesDetail) {
                    LinearProgressIndicator(
                        color = colors.electricGreen,
                        trackColor = colors.surfaceMuted,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                    )
                }

                if (filteredEntries.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Text(
                                text = "Aucun Pokémon trouvé",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
                            UberSecondaryButton(
                                text = "Réinitialiser les filtres",
                                onClick = {
                                    query = ""
                                    selectedTypeFilter = null
                                    legalOnly = false
                                }
                            )
                        }
                    }
                } else {
                    LazyColumn(modifier = Modifier.weight(1f)) {
                        items(filteredEntries, key = { "${it.id}_${it.slug}" }) { entry ->
                            val legality = remember(entry, state.activeRegulation) {
                                RegulationEngine.evaluateIndexEntry(entry, state.activeRegulation)
                            }
                            val rowPrimaryType = entry.types.firstOrNull() ?: PokemonType.NORMAL
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectSlug(entry.slug) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        shape = BentoSubCardShape,
                                        color = colors.surfaceSubtle
                                    ) {
                                        PokemonSprite(
                                            pokemonId = entry.id,
                                            contentDescription = entry.nameFr,
                                            primaryType = rowPrimaryType,
                                            spriteMode = state.spriteMode,
                                            shiny = state.shinyEnabled,
                                            size = 54.dp
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (entry.nameFr != entry.nameEn) "${entry.nameFr} (${entry.nameEn})" else entry.nameFr,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = colors.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            LegalityBadge(status = legality.status)
                                        }
                                        if (entry.types.isNotEmpty()) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                entry.types.forEach { TypeBadge(it, compact = true) }
                                            }
                                        }
                                        if (!legality.isPlayable) {
                                            Text(
                                                text = legality.reasonFr,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.watch,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(
                                    color = colors.hairline,
                                    modifier = Modifier.padding(start = 82.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PokemonSlotEditorDialog(
    initialSection: Int = 0,
    member: TeamMember,
    state: AnalyzerUiState,
    onDismiss: () -> Unit,
    onChangeSpecies: () -> Unit,
    onSave: (TeamMember) -> Unit
) {
    val colors = PokeMetaTheme.colors
    var section by remember(member.uid) { mutableIntStateOf(initialSection.takeIf { it in 0..2 } ?: 0) }
    val useSp = state.activeRegulation.useStatPoints
    var item by remember(member.uid) { mutableStateOf(member.item) }
    var ability by remember(member.uid) { mutableStateOf(member.ability) }
    var teraType by remember(member.uid) { mutableStateOf(member.teraType) }
    var nature by remember(member.uid) { mutableStateOf(member.nature) }
    var evs by remember(member.uid) { mutableStateOf(member.evs) }
    var ivs by remember(member.uid) { mutableStateOf(member.ivs) }
    val initialSp = remember(member.uid) { member.effectiveSpSpread }
    var spSpread by remember(member.uid) { mutableStateOf(initialSp) }
    var moves by remember(member.uid) {
        val seed = member.moves.filter { it.isNotBlank() }.distinctBy { it.lowercase() }
        mutableStateOf(List(4) { i -> seed.getOrElse(i) { "" } })
    }

    var itemMenuOpen by remember { mutableStateOf(false) }
    var natureMenuOpen by remember { mutableStateOf(false) }
    var editingMoveSlot by remember { mutableStateOf<Int?>(null) }

    val previewMember = remember(member, item, ability, teraType, nature, evs, ivs, spSpread, moves, useSp) {
        val megaIndex = member.species.megaForms.indexOfFirst { it.megaStone.equals(item, true) }
        member.copy(
            selectedMegaIndex = megaIndex.takeIf { it >= 0 } ?: member.selectedMegaIndex,
            simulateMega = state.activeRegulation.allowMega && megaIndex >= 0,
            item = item,
            ability = ability,
            teraType = teraType,
            nature = nature,
            evs = evs,
            ivs = ivs,
            spSpread = if (useSp) spSpread else null,
            moves = moves
        )
    }
    val calcStats = remember(previewMember, state.activeRegulation) {
        StatCalculationEngine.calculateMemberStats(
            member = previewMember,
            level = state.activeRegulation.defaultLevel,
            useStatPoints = useSp
        )
    }

    val primaryType = member.species.types.firstOrNull() ?: PokemonType.NORMAL

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.91f),
            shape = BentoCardShape,
            color = colors.canvasBg,
            border = BorderStroke(1.dp, colors.hairline)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxWidth()) {
                    TeamBackdrop(member, Modifier.matchParentSize())
                    Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        PokemonSprite(member.activeSpriteId, member.species.nameFr, primaryType, state.spriteMode,
                            state.shinyEnabled || member.isShiny, size = 58.dp, clean = true)
                        Column(Modifier.weight(1f).padding(start = 8.dp)) {
                            Text(member.species.nameFr, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                            Text("Changer de Pokémon", Modifier.clickable(onClick = onChangeSpecies).heightIn(min = 40.dp)
                                .wrapContentHeight(), style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                        }
                        IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, "Fermer") }
                    }
                }
                MemberSections(section, { section = it }, editor = true)
                val pageScroll = key(section) { rememberScrollState() }
                Column(
                    Modifier.weight(1f).verticalScroll(pageScroll).padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (section == 0) {
                        // Ability chips
                        Text(
                            text = "Talent",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            member.species.abilities.forEach { ab ->
                                val selected = ability.equals(ab, ignoreCase = true)
                                Surface(
                                    modifier = Modifier
                                        .clip(PillShape)
                                        .clickable { ability = ab },
                                    shape = PillShape,
                                    color = if (selected) colors.buttonPrimaryBg else colors.surfaceMuted
                                ) {
                                    Text(
                                        text = PokemonDatabase.translateAbilityToFr(ab),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (selected) colors.buttonPrimaryFg else colors.textPrimary,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }

                        // Held item selector (opens searchable item picker dialog)
                        Text(
                            text = "Objet tenu",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(BentoSubCardShape)
                                .testTag("btn_open_item_picker")
                                .clickable { itemMenuOpen = true },
                            shape = BentoSubCardShape,
                            color = colors.surfaceMuted
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (item.isNotBlank()) {
                                    val itemSpriteUrl = remember(item) { SpriteResolver.resolveItemUrl(item) }
                                    if (itemSpriteUrl != null) {
                                        SubcomposeAsyncImage(
                                            model = itemSpriteUrl,
                                            contentDescription = null,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = if (item.isBlank()) "Rechercher un objet…" else "${PokemonDatabase.translateItemToFr(item)} ($item)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (item.isBlank()) colors.textMuted else colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    Icons.Default.Search,
                                    contentDescription = "Rechercher un objet",
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        // Nature selector
                        Text(
                            text = "Nature",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                        Box {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(BentoSubCardShape)
                                    .clickable { natureMenuOpen = true },
                                shape = BentoSubCardShape,
                                color = colors.surfaceMuted
                            ) {
                                val pStat = nature.plus
                                val mStat = nature.minus
                                val modText = if (pStat != null && mStat != null) {
                                    " (+${pStat.labelFr} / -${mStat.labelFr})"
                                } else " (Neutre)"
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 13.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${nature.nameFr}$modText",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                                }
                            }
                            DropdownMenu(
                                expanded = natureMenuOpen,
                                onDismissRequest = { natureMenuOpen = false },
                                containerColor = colors.surfaceCard,
                                modifier = Modifier.heightIn(max = 280.dp)
                            ) {
                                Nature.entries.forEach { nat ->
                                    val tag = if (nat.plus != null && nat.minus != null) " (+${nat.plus.labelFr}/-${nat.minus.labelFr})" else ""
                                    DropdownMenuItem(
                                        text = { Text("${nat.nameFr}$tag", color = colors.textPrimary) },
                                        onClick = { nature = nat; natureMenuOpen = false }
                                    )
                                }
                            }
                        }

                        // Tera-Type selector
                        if (state.activeRegulation.allowTera) {
                            Text(
                                text = "Type Téra",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PokemonType.entries.forEach { t ->
                                    val selected = teraType == t
                                    Surface(
                                        modifier = Modifier
                                            .clip(PillShape)
                                            .clickable { teraType = t },
                                        shape = PillShape,
                                        color = if (selected) colors.buttonPrimaryBg else colors.surfaceMuted
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            PokemonTypeLogo(type = t, size = 16.dp, withBadgeCircle = true)
                                            Text(
                                                text = t.nameFr,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = if (selected) colors.buttonPrimaryFg else colors.textPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }

                    }
                    if (section == 1) {
                        StatChart(previewMember, calcStats, useSp)
                        // Champions Stat Points (66 SP / 32 max) OR Classic EVs (510 / 252)
                        if (useSp) {
                            val spTotal = spSpread.total
                            val spOver = spTotal > state.activeRegulation.maxTotalSp
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Points de Stats ($spTotal/${state.activeRegulation.maxTotalSp} SP)",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (spOver) colors.critical else colors.textPrimary
                                )
                                Text(
                                    text = "IVs 31",
                                    style = MonoSmallStyle,
                                    color = colors.textMuted
                                )
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val spPresets = listOf(
                                    "Sweeper Phy" to StatSpread(2, 32, 0, 0, 0, 32),
                                    "Sweeper Spé" to StatSpread(2, 0, 0, 32, 0, 32),
                                    "Bulky Atk" to StatSpread(32, 32, 0, 0, 2, 0),
                                    "Bulky SpA" to StatSpread(32, 0, 2, 32, 0, 0),
                                    "Support Déf" to StatSpread(32, 0, 20, 0, 14, 0)
                                )
                                spPresets.forEach { (label, spread) ->
                                    Surface(
                                        modifier = Modifier
                                            .clip(PillShape)
                                            .clickable { spSpread = spread },
                                        shape = PillShape,
                                        color = colors.surfaceMuted
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.textPrimary,
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                            val spRows = listOf(
                                Triple("PV", spSpread.hp, calcStats.hp) to { v: Int -> spSpread = spSpread.copy(hp = v) },
                                Triple("Atk", spSpread.atk, calcStats.atk) to { v: Int -> spSpread = spSpread.copy(atk = v) },
                                Triple("Déf", spSpread.def, calcStats.def) to { v: Int -> spSpread = spSpread.copy(def = v) },
                                Triple("SpA", spSpread.spa, calcStats.spa) to { v: Int -> spSpread = spSpread.copy(spa = v) },
                                Triple("SpD", spSpread.spd, calcStats.spd) to { v: Int -> spSpread = spSpread.copy(spd = v) },
                                Triple("Vit", spSpread.spe, calcStats.spe) to { v: Int -> spSpread = spSpread.copy(spe = v) }
                            )
                            spRows.forEach { (info, setter) ->
                                val (label, currentSp, finalStat) = info
                                val otherSp = (spSpread.total - currentSp).coerceAtLeast(0)
                                val maxAllowed = (state.activeRegulation.maxTotalSp - otherSp)
                                    .coerceIn(0, state.activeRegulation.maxSingleSp)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary, modifier = Modifier.width(30.dp))
                                    Slider(
                                        value = currentSp.toFloat(),
                                        onValueChange = { setter(it.toInt().coerceIn(0, maxAllowed)) },
                                        valueRange = 0f..state.activeRegulation.maxSingleSp.toFloat(),
                                        modifier = Modifier.weight(1f),
                                        colors = SliderDefaults.colors(
                                            thumbColor = colors.textPrimary,
                                            activeTrackColor = colors.textPrimary,
                                            inactiveTrackColor = colors.surfaceMuted
                                        )
                                    )
                                    Text(
                                        text = "${currentSp}SP ($finalStat)",
                                        style = MonoSmallStyle,
                                        color = colors.textPrimary,
                                        modifier = Modifier.width(76.dp)
                                    )
                                }
                            }
                        } else {
                            val evOver = evs.total > 510
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Répartition EVs (${evs.total}/510)",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (evOver) colors.critical else colors.textPrimary
                                )
                                Text(
                                    text = "Vit ${calcStats.spe} · IV ${ivs.spe}",
                                    style = MonoSmallStyle,
                                    color = colors.electricGreen
                                )
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val presets = listOf(
                                    "Sweeper Phy" to StatSpread(4, 252, 0, 0, 0, 252),
                                    "Sweeper Spé" to StatSpread(4, 0, 0, 252, 0, 252),
                                    "Bulky Atk" to StatSpread(252, 252, 0, 0, 4, 0),
                                    "Bulky SpA" to StatSpread(252, 0, 4, 252, 0, 0),
                                    "Support Déf" to StatSpread(252, 0, 156, 0, 100, 0)
                                )
                                presets.forEach { (label, spread) ->
                                    Surface(
                                        modifier = Modifier
                                            .clip(PillShape)
                                            .clickable { evs = spread },
                                        shape = PillShape,
                                        color = colors.surfaceMuted
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.textPrimary,
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                            val evRows = listOf(
                                Triple("PV", evs.hp, calcStats.hp) to { v: Int -> evs = evs.copy(hp = v) },
                                Triple("Atk", evs.atk, calcStats.atk) to { v: Int -> evs = evs.copy(atk = v) },
                                Triple("Déf", evs.def, calcStats.def) to { v: Int -> evs = evs.copy(def = v) },
                                Triple("SpA", evs.spa, calcStats.spa) to { v: Int -> evs = evs.copy(spa = v) },
                                Triple("SpD", evs.spd, calcStats.spd) to { v: Int -> evs = evs.copy(spd = v) },
                                Triple("Vit", evs.spe, calcStats.spe) to { v: Int -> evs = evs.copy(spe = v) }
                            )
                            evRows.forEach { (info, setter) ->
                                val (label, currentEv, finalStat) = info
                                val otherEvs = (evs.total - currentEv).coerceAtLeast(0)
                                val maxAllowed = ((510 - otherEvs) / 4 * 4).coerceIn(0, 252)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary, modifier = Modifier.width(30.dp))
                                    Slider(
                                        value = currentEv.toFloat(),
                                        onValueChange = { v ->
                                            val snapped = ((v / 4f).toInt() * 4).coerceIn(0, maxAllowed)
                                            setter(snapped)
                                        },
                                        valueRange = 0f..252f,
                                        modifier = Modifier.weight(1f),
                                        colors = SliderDefaults.colors(
                                            thumbColor = colors.textPrimary,
                                            activeTrackColor = colors.textPrimary,
                                            inactiveTrackColor = colors.surfaceMuted
                                        )
                                    )
                                    Text(
                                        text = "${currentEv} ($finalStat)",
                                        style = MonoSmallStyle,
                                        color = colors.textPrimary,
                                        modifier = Modifier.width(74.dp)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("IV Vitesse : ${ivs.spe}", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                Surface(
                                    modifier = Modifier
                                        .clip(PillShape)
                                        .clickable { ivs = ivs.copy(spe = if (ivs.spe == 0) 31 else 0) },
                                    shape = PillShape,
                                    color = colors.surfaceMuted
                                ) {
                                    Text(
                                        text = if (ivs.spe == 0) "Passer à 31 IV" else "0 IV (Distorsion)",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.textPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                    }
                    if (section == 2) {
                        // 4 Moves selector
                        Text(
                            text = "Attaques (4)",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            moves.forEachIndexed { idx, mvName ->
                                val mv = PokemonDatabase.findMove(mvName)
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(BentoSubCardShape)
                                        .clickable { editingMoveSlot = idx },
                                    shape = BentoSubCardShape,
                                    color = colors.surfaceSubtle
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (mvName.isBlank()) "${idx + 1}. Choisir une attaque…" else "${idx + 1}. ${mv?.nameFr ?: mvName}",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = if (mvName.isBlank()) FontWeight.Normal else FontWeight.SemiBold
                                            ),
                                            color = if (mvName.isBlank()) colors.textMuted else colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (mv != null) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                TypeBadge(mv.type, compact = true)
                                                Text(
                                                    text = if (mv.power > 0) "${mv.category.shortFr} ${mv.power}" else mv.category.shortFr,
                                                    style = MonoSmallStyle,
                                                    color = colors.textSecondary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = colors.hairline)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    UberPrimaryButton(
                        text = "Enregistrer",
                        onClick = {
                            val cleanedMoves = moves.filter { it.isNotBlank() }.distinctBy { it.lowercase() }
                            val megaMatchIdx = if (state.activeRegulation.allowMega) {
                                member.species.megaForms.indexOfFirst { it.megaStone.equals(item, ignoreCase = true) }
                            } else -1
                            val syncedEvs = if (useSp && spSpread != initialSp) {
                                spSpread.toEvSpread()
                            } else evs
                            onSave(
                                member.copy(
                                    item = item,
                                    ability = ability,
                                    teraType = teraType,
                                    nature = nature,
                                    evs = syncedEvs,
                                    ivs = ivs,
                                    spSpread = if (useSp) spSpread else null,
                                    moves = cleanedMoves,
                                    selectedMegaIndex = if (megaMatchIdx >= 0) megaMatchIdx else member.selectedMegaIndex,
                                    simulateMega = if (megaMatchIdx >= 0) true else if (member.species.megaForms.isNotEmpty() && !member.species.megaForms.any { it.megaStone.equals(item, ignoreCase = true) }) false else member.simulateMega
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    // Searchable Held Item picker sub-dialog (all Pokémon Champions items + Mega Stones + Berries + Type Boosters)
    if (itemMenuOpen) {
        var itemQuery by remember { mutableStateOf("") }
        var selectedCategory by remember { mutableStateOf(PokemonDatabase.ItemCategory.ALL) }
        val speciesMegaStones = remember(member.species) {
            member.species.megaForms
                .mapNotNull { it.megaStone.takeIf { s -> s.isNotBlank() } }
                .distinctBy { PokemonDatabase.normalizeKey(it) }
        }
        val speciesMegaKeys = remember(speciesMegaStones) {
            speciesMegaStones.map { PokemonDatabase.normalizeKey(it) }.toSet()
        }
        val filteredItems = remember(itemQuery, selectedCategory, speciesMegaStones) {
            val q = PokemonDatabase.normalizeKey(itemQuery)
            val baseEntries = buildList {
                speciesMegaStones.forEach { stone ->
                    add(
                        PokemonDatabase.HeldItemEntry(
                            nameEn = stone,
                            nameFr = PokemonDatabase.translateItemToFr(stone),
                            category = PokemonDatabase.ItemCategory.MEGA_STONE
                        )
                    )
                }
                PokemonDatabase.ITEMS_ENTRIES.forEach { entry ->
                    if (PokemonDatabase.normalizeKey(entry.nameEn) !in speciesMegaKeys) {
                        add(entry)
                    }
                }
            }
            baseEntries.filter { entry ->
                val catMatch = selectedCategory == PokemonDatabase.ItemCategory.ALL || entry.category == selectedCategory
                val queryMatch = q.isBlank() ||
                    PokemonDatabase.normalizeKey(entry.nameFr).contains(q) ||
                    PokemonDatabase.normalizeKey(entry.nameEn).contains(q) ||
                    PokemonDatabase.normalizeKey(entry.category.labelFr).contains(q)
                catMatch && queryMatch
            }
        }

        AlertDialog(
            onDismissRequest = { itemMenuOpen = false },
            containerColor = colors.surfaceCard,
            shape = BentoCardShape,
            title = {
                Text(
                    text = "Choisir un objet",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
            },
            text = {
                Column(modifier = Modifier.heightIn(max = 420.dp)) {
                    OutlinedTextField(
                        value = itemQuery,
                        onValueChange = { itemQuery = it },
                        placeholder = { Text("Rechercher (FR ou EN)…", color = colors.textMuted) },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        trailingIcon = if (itemQuery.isNotEmpty()) {
                            {
                                IconButton(onClick = { itemQuery = "" }) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Effacer la recherche",
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        } else null,
                        singleLine = true,
                        shape = PillShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("item_picker_search_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.textPrimary,
                            unfocusedBorderColor = Color.Transparent,
                            focusedContainerColor = colors.surfaceMuted,
                            unfocusedContainerColor = colors.surfaceMuted,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary
                        )
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PokemonDatabase.ItemCategory.entries.forEach { cat ->
                            val selected = selectedCategory == cat
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 36.dp)
                                    .clip(PillShape)
                                    .testTag("item_cat_${cat.name.lowercase()}")
                                    .clickable { selectedCategory = cat },
                                shape = PillShape,
                                color = if (selected) colors.buttonPrimaryBg else colors.surfaceMuted
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = cat.labelFr,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (selected) colors.buttonPrimaryFg else colors.textPrimary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                    if (item.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp)
                                .clip(SoftChipShape)
                                .testTag("btn_clear_held_item")
                                .clickable {
                                    item = ""
                                    itemMenuOpen = false
                                },
                            shape = SoftChipShape,
                            color = colors.criticalSoft
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = colors.critical, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "Retirer l'objet tenu",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.critical
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    if (filteredItems.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Aucun objet trouvé",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textMuted
                            )
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.testTag("item_picker_list")
                        ) {
                            items(filteredItems, key = { it.nameEn }) { entry ->
                                val isSpeciesMega = PokemonDatabase.normalizeKey(entry.nameEn) in speciesMegaKeys
                                val isCurrent = entry.nameEn.equals(item, ignoreCase = true)
                                val spriteUrl = remember(entry.nameEn) { SpriteResolver.resolveItemUrl(entry.nameEn) }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clip(SoftChipShape)
                                        .background(if (isCurrent) colors.surfaceMuted else Color.Transparent)
                                        .clickable {
                                            item = entry.nameEn
                                            itemMenuOpen = false
                                        }
                                        .padding(vertical = 8.dp, horizontal = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (spriteUrl != null) {
                                        SubcomposeAsyncImage(
                                            model = spriteUrl,
                                            contentDescription = null,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    } else {
                                        Spacer(Modifier.size(24.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = entry.nameFr,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = if (isSpeciesMega || isCurrent) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (isSpeciesMega) colors.electricGreen else colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (isSpeciesMega) "${entry.nameEn} · Méga compatible" else "${entry.nameEn} · ${entry.category.labelFr}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSpeciesMega) colors.electricGreen else colors.textMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { itemMenuOpen = false }) {
                    Text("Fermer", color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    // Move picker sub-dialog (uses full MoveCatalog including hydrated PokéAPI moves, clear option & duplicate detection)
    val mvSlot = editingMoveSlot
    if (mvSlot != null) {
        var mvQuery by remember(mvSlot) { mutableStateOf("") }
        val otherEquippedKeys = remember(moves, mvSlot) {
            moves.mapIndexedNotNull { idx, mv ->
                if (idx != mvSlot && mv.isNotBlank()) PokemonDatabase.normalizeKey(mv) else null
            }.toSet()
        }
        val filteredMoves = remember(mvQuery, member.species) {
            val q = PokemonDatabase.normalizeKey(mvQuery)
            MoveCatalog.allKnownMoves()
                .filter { m ->
                    q.isBlank() ||
                        PokemonDatabase.normalizeKey(m.nameFr).contains(q) ||
                        PokemonDatabase.normalizeKey(m.nameEn).contains(q) ||
                        PokemonDatabase.normalizeKey(m.type.nameFr).contains(q)
                }
                .sortedByDescending { m ->
                    when (member.species.canLearnMove(m.nameEn)) {
                        true -> 2
                        null -> 1
                        false -> 0
                    }
                }
        }
        AlertDialog(
            onDismissRequest = { editingMoveSlot = null },
            containerColor = colors.surfaceCard,
            shape = BentoCardShape,
            title = {
                Text(
                    text = "Attaque #${mvSlot + 1}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
            },
            text = {
                Column(modifier = Modifier.heightIn(max = 380.dp)) {
                    OutlinedTextField(
                        value = mvQuery,
                        onValueChange = { mvQuery = it },
                        placeholder = { Text("Nom FR/EN ou type…", color = colors.textMuted) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(18.dp)) },
                        singleLine = true,
                        shape = PillShape,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.textPrimary,
                            unfocusedBorderColor = Color.Transparent,
                            focusedContainerColor = colors.surfaceMuted,
                            unfocusedContainerColor = colors.surfaceMuted,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary
                        )
                    )
                    if (moves.getOrNull(mvSlot).orEmpty().isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(SoftChipShape)
                                .clickable {
                                    moves = moves.toMutableList().apply { set(mvSlot, "") }
                                    editingMoveSlot = null
                                },
                            shape = SoftChipShape,
                            color = colors.criticalSoft
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = colors.critical, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "Effacer cet emplacement",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.critical
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        items(filteredMoves, key = { it.id }) { m ->
                            val learnable = member.species.canLearnMove(m.nameEn)
                            val alreadyEquipped = PokemonDatabase.normalizeKey(m.nameEn) in otherEquippedKeys
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(SoftChipShape)
                                    .clickable(enabled = !alreadyEquipped) {
                                        moves = moves.toMutableList().apply { set(mvSlot, m.nameEn) }
                                        editingMoveSlot = null
                                    }
                                    .padding(vertical = 8.dp, horizontal = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = m.nameFr,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        color = if (alreadyEquipped || learnable == false) colors.textMuted else colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = buildString {
                                            append(m.nameEn)
                                            if (alreadyEquipped) append(" · Déjà équipée")
                                            else if (learnable == true) append(" · Apprenable")
                                            else if (learnable == false) append(" · Hors movepool")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = when {
                                            alreadyEquipped -> colors.watch
                                            learnable == true -> colors.electricGreen
                                            else -> colors.textMuted
                                        }
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    TypeBadge(m.type, compact = true)
                                    Text(if (m.power > 0) "${m.power}" else "STA", style = MonoSmallStyle, color = colors.textSecondary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { editingMoveSlot = null }) {
                    Text("Fermer", color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }
}
