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
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.PokemonDatabase
import com.example.engine.RegulationEngine
import com.example.engine.StatCalculationEngine
import com.example.model.*
import com.example.ui.components.LegalityBadge
import com.example.ui.components.PokemonSprite
import com.example.ui.components.PokemonTypeLogo
import com.example.ui.components.TypeBadge
import com.example.ui.components.bounceClick
import com.example.ui.theme.*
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
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.88f),
            shape = BentoCardShape,
            color = colors.surfaceCard
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Pokédex intégral (EN / FR)",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "${state.pokedexIndex.size} formes indexées · ${state.activeRegulation.shortName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.mauve
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Fermer", tint = colors.textSecondary)
                    }
                }

                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Rechercher (Rayquaza, Drattak, Ogerpon, Mega…)", color = colors.textMuted) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = colors.electricGreen) },
                    singleLine = true,
                    shape = PillShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pokedex_search_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.electricGreen,
                        unfocusedBorderColor = colors.hairline,
                        focusedContainerColor = colors.surfaceSubtle,
                        unfocusedContainerColor = colors.surfaceSubtle,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    )
                )

                Spacer(Modifier.height(8.dp))

                // Real Type Emblem Filter Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .clip(PillShape)
                            .clickable { selectedTypeFilter = null },
                        shape = PillShape,
                        color = if (selectedTypeFilter == null) colors.mauve else colors.surfaceSubtle
                    ) {
                        Text(
                            text = "Tous",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (selectedTypeFilter == null) Color.White else colors.textSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    PokemonType.entries.forEach { t ->
                        val isSel = selectedTypeFilter == t
                        Surface(
                            modifier = Modifier
                                .clip(PillShape)
                                .clickable { selectedTypeFilter = if (isSel) null else t },
                            shape = PillShape,
                            color = if (isSel) t.color.copy(alpha = 0.24f) else colors.surfaceSubtle
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                PokemonTypeLogo(type = t, size = 15.dp, withBadgeCircle = true)
                                Text(
                                    text = t.shortFr,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (isSel) colors.textPrimary else colors.textSecondary
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Uniquement légaux (${state.activeRegulation.shortName})",
                        style = MaterialTheme.typography.bodySmall,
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

                Spacer(Modifier.height(8.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredEntries, key = { "${it.id}_${it.slug}" }) { entry ->
                        val legality = remember(entry, state.activeRegulation) {
                            RegulationEngine.evaluateIndexEntry(entry, state.activeRegulation)
                        }
                        val rowPrimaryType = entry.types.firstOrNull() ?: PokemonType.GRASS
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(BentoSubCardShape)
                                .bounceClick(pressedScale = 0.985f) { onSelectSlug(entry.slug) },
                            shape = BentoSubCardShape,
                            color = colors.surfaceElevated,
                            border = BorderStroke(0.9.dp, rowPrimaryType.color.copy(alpha = 0.34f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                rowPrimaryType.color.copy(alpha = if (colors.isDark) 0.20f else 0.12f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    PokemonSprite(
                                        pokemonId = entry.id,
                                        contentDescription = entry.nameFr,
                                        primaryType = rowPrimaryType,
                                        spriteMode = state.spriteMode,
                                        shiny = state.shinyEnabled,
                                        size = 56.dp,
                                        showWatermark = true
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (entry.nameFr != entry.nameEn) "${entry.nameFr} (${entry.nameEn})" else entry.nameFr,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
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
                                        Text(
                                            text = if (!legality.isPlayable) {
                                                "${legality.reasonFr} Autorisé en : ${legality.allowedInOtherFormats.take(3).joinToString(", ").ifBlank { "Custom" }}"
                                            } else {
                                                "Formats : ${legality.allowedInOtherFormats.take(4).joinToString(", ")}"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (legality.isPlayable) colors.textMuted else colors.watch,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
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
}

@Composable
fun PokemonSlotEditorDialog(
    member: TeamMember,
    state: AnalyzerUiState,
    onDismiss: () -> Unit,
    onChangeSpecies: () -> Unit,
    onSave: (TeamMember) -> Unit
) {
    val colors = PokeMetaTheme.colors
    val useSp = state.activeRegulation.useStatPoints
    var item by remember(member.uid) { mutableStateOf(member.item) }
    var ability by remember(member.uid) { mutableStateOf(member.ability) }
    var teraType by remember(member.uid) { mutableStateOf(member.teraType) }
    var nature by remember(member.uid) { mutableStateOf(member.nature) }
    var evs by remember(member.uid) { mutableStateOf(member.evs) }
    var ivs by remember(member.uid) { mutableStateOf(member.ivs) }
    var spSpread by remember(member.uid) { mutableStateOf(member.effectiveSpSpread) }
    var moves by remember(member.uid) {
        mutableStateOf(
            List(4) { i -> member.moves.getOrElse(i) { member.species.notableMoves.getOrElse(i) { "Protect" } } }
        )
    }

    var itemMenuOpen by remember { mutableStateOf(false) }
    var natureMenuOpen by remember { mutableStateOf(false) }
    var editingMoveSlot by remember { mutableStateOf<Int?>(null) }

    val previewMember = remember(member, item, ability, teraType, nature, evs, ivs, spSpread, moves) {
        member.copy(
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

    val primaryType = member.species.types.first()
    val secondaryType = member.species.types.getOrNull(1)
    val heroGradient = remember(primaryType, secondaryType, colors.isDark) {
        elementalCardGradient(primaryType, secondaryType, colors.isDark)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.90f),
            shape = BentoCardShape,
            color = colors.surfaceCard,
            border = BorderStroke(1.1.dp, primaryType.color.copy(alpha = 0.45f))
        ) {
            Column {
                // Vibrant Elemental Hero Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(heroGradient))
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            PokemonSprite(
                                pokemonId = member.species.id,
                                contentDescription = member.species.nameFr,
                                primaryType = primaryType,
                                spriteMode = state.spriteMode,
                                shiny = state.shinyEnabled,
                                size = 68.dp,
                                heldItem = item.takeIf { it.isNotBlank() },
                                showWatermark = true,
                                onVibrantBackground = true
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = member.species.nameFr,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    member.species.types.forEach {
                                        TypeBadge(it, compact = true, onVibrantSurface = true)
                                    }
                                }
                                Text(
                                    text = "BST ${member.species.baseStats.bst} · Base Vit ${member.species.baseStats.spe}",
                                    style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                            }
                        }
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .bounceClick(onClick = onDismiss),
                                shape = CircleShape,
                                color = Color(0xFF0A1218).copy(alpha = 0.35f)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Fermer",
                                        tint = Color.White,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                            Surface(
                                modifier = Modifier
                                    .clip(PillShape)
                                    .bounceClick(onClick = onChangeSpecies),
                                shape = PillShape,
                                color = Color(0xFF0A1218).copy(alpha = 0.42f),
                                border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.35f))
                            ) {
                                Text(
                                    text = "Changer",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Ability chips
                    Text("Talent", style = MaterialTheme.typography.labelMedium, color = colors.mauve)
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
                                color = if (selected) colors.electricGreenSoft else colors.surfaceSubtle
                            ) {
                                Text(
                                    text = PokemonDatabase.translateAbilityToFr(ab),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) colors.electricGreenOnSoft else colors.textSecondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    // Held item selector
                    Text("Objet tenu", style = MaterialTheme.typography.labelMedium, color = colors.mauve)
                    Box {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(BentoSubCardShape)
                                .clickable { itemMenuOpen = true },
                            shape = BentoSubCardShape,
                            color = colors.surfaceSubtle
                        ) {
                            Text(
                                text = if (item.isBlank()) "Aucun objet" else "${PokemonDatabase.translateItemToFr(item)} ($item)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = itemMenuOpen,
                            onDismissRequest = { itemMenuOpen = false },
                            modifier = Modifier.heightIn(max = 280.dp)
                        ) {
                            DropdownMenuItem(
                                text = { Text("Aucun objet") },
                                onClick = { item = ""; itemMenuOpen = false }
                            )
                            PokemonDatabase.ITEMS_CATALOG.forEach { (en, fr) ->
                                DropdownMenuItem(
                                    text = { Text("$fr ($en)") },
                                    onClick = { item = en; itemMenuOpen = false }
                                )
                            }
                        }
                    }

                    // Nature selector
                    Text("Nature", style = MaterialTheme.typography.labelMedium, color = colors.mauve)
                    Box {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(BentoSubCardShape)
                                .clickable { natureMenuOpen = true },
                            shape = BentoSubCardShape,
                            color = colors.surfaceSubtle
                        ) {
                            val pStat = nature.plus
                            val mStat = nature.minus
                            val modText = if (pStat != null && mStat != null) {
                                " (+${pStat.labelFr} / -${mStat.labelFr})"
                            } else " (Neutre)"
                            Text(
                                text = "${nature.nameFr}$modText",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = natureMenuOpen,
                            onDismissRequest = { natureMenuOpen = false },
                            modifier = Modifier.heightIn(max = 280.dp)
                        ) {
                            Nature.entries.forEach { nat ->
                                val tag = if (nat.plus != null && nat.minus != null) " (+${nat.plus.labelFr}/-${nat.minus.labelFr})" else ""
                                DropdownMenuItem(
                                    text = { Text("${nat.nameFr}$tag") },
                                    onClick = { nature = nat; natureMenuOpen = false }
                                )
                            }
                        }
                    }

                    // Tera-Type selector with real official PokemonTypeLogo
                    if (state.activeRegulation.allowTera) {
                        Text("Type Téra", style = MaterialTheme.typography.labelMedium, color = colors.mauve)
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
                                    color = if (selected) {
                                        t.color.copy(alpha = if (colors.isDark) 0.30f else 0.22f)
                                    } else colors.surfaceSubtle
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
                                            color = if (selected) colors.textPrimary else colors.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Champions Stat Points (66 SP / 32 max) OR Classic EVs (510 / 252) + Live Calculated Stats
                    if (useSp) {
                        val spTotal = spSpread.total
                        val spOver = spTotal > state.activeRegulation.maxTotalSp
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Points de Stats Champions ($spTotal/${state.activeRegulation.maxTotalSp} SP)",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (spOver) colors.critical else colors.mauve
                            )
                            Text(
                                text = "IVs fixes 31",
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
                                    color = colors.surfaceSubtle
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary, modifier = Modifier.width(30.dp))
                                Slider(
                                    value = currentSp.toFloat(),
                                    onValueChange = { setter(it.toInt().coerceIn(0, state.activeRegulation.maxSingleSp)) },
                                    valueRange = 0f..state.activeRegulation.maxSingleSp.toFloat(),
                                    modifier = Modifier.weight(1f),
                                    colors = SliderDefaults.colors(
                                        thumbColor = colors.electricGreen,
                                        activeTrackColor = colors.electricGreen,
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
                                style = MaterialTheme.typography.labelMedium,
                                color = if (evOver) colors.critical else colors.mauve
                            )
                            Text(
                                text = "Vit : ${calcStats.spe} (EV ${evs.spe} · IV ${ivs.spe})",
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
                                    color = colors.surfaceSubtle
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textPrimary,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                        // Live stats summary strip
                        Text(
                            text = "Stats Nv.${state.activeRegulation.defaultLevel} : PV ${calcStats.hp} · Atk ${calcStats.atk} · Déf ${calcStats.def} · SpA ${calcStats.spa} · SpD ${calcStats.spd} · Vit ${calcStats.spe}",
                            style = MonoSmallStyle,
                            color = colors.textSecondary
                        )
                        Slider(
                            value = evs.spe.toFloat(),
                            onValueChange = { v ->
                                val snapped = ((v / 4f).toInt() * 4).coerceIn(0, 252)
                                evs = evs.copy(spe = snapped)
                            },
                            valueRange = 0f..252f,
                            colors = SliderDefaults.colors(
                                thumbColor = colors.electricGreen,
                                activeTrackColor = colors.electricGreen,
                                inactiveTrackColor = colors.surfaceMuted
                            )
                        )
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
                                color = colors.surfaceSubtle
                            ) {
                                Text(
                                    text = if (ivs.spe == 0) "Passer à 31 IV" else "0 IV (Distorsion)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.mauve,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    // 4 Moves selector
                    Text("4 Attaques équipées", style = MaterialTheme.typography.labelMedium, color = colors.mauve)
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
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${idx + 1}. ${mv?.nameFr ?: mvName}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textPrimary,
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

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .height(48.dp)
                        .shadow(
                            elevation = 8.dp,
                            shape = PillShape,
                            ambientColor = colors.electricGreen.copy(alpha = 0.40f)
                        )
                        .clip(PillShape)
                        .background(
                            Brush.horizontalGradient(listOf(colors.electricGreenDeep, colors.electricGreen))
                        )
                        .bounceClick {
                            onSave(
                                member.copy(
                                    item = item,
                                    ability = ability,
                                    teraType = teraType,
                                    nature = nature,
                                    evs = evs,
                                    ivs = ivs,
                                    spSpread = if (useSp) spSpread else member.spSpread,
                                    moves = moves
                                )
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Enregistrer le Pokémon",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }
        }
    }

    // Move picker sub-dialog (prioritizes learnable moves first!)
    val mvSlot = editingMoveSlot
    if (mvSlot != null) {
        var mvQuery by remember { mutableStateOf("") }
        val filteredMoves = remember(mvQuery, member.species) {
            val q = PokemonDatabase.normalizeKey(mvQuery)
            PokemonDatabase.MOVES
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
            title = { Text("Choisir l'attaque #${mvSlot + 1}", color = colors.textPrimary) },
            text = {
                Column(modifier = Modifier.heightIn(max = 360.dp)) {
                    OutlinedTextField(
                        value = mvQuery,
                        onValueChange = { mvQuery = it },
                        placeholder = { Text("Nom FR/EN ou type…", color = colors.textMuted) },
                        singleLine = true,
                        shape = PillShape,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(filteredMoves, key = { it.id }) { m ->
                            val learnable = member.species.canLearnMove(m.nameEn)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(SoftChipShape)
                                    .clickable {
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
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (learnable == false) colors.textMuted else colors.textPrimary
                                    )
                                    Text(
                                        text = buildString {
                                            append(m.nameEn)
                                            if (learnable == true) append(" · Apprenable")
                                            else if (learnable == false) append(" · Non apprise")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (learnable == true) colors.electricGreenOnSoft else colors.textMuted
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
                    Text("Fermer", color = colors.mauve)
                }
            }
        )
    }
}
