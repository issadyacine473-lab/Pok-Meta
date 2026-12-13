package com.example.ui.dialogs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.*
import com.example.engine.RegulationEngine
import com.example.model.*
import com.example.ui.components.LegalityBadge
import com.example.ui.components.PokemonSprite
import com.example.ui.components.TypeBadge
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

    val filteredEntries by produceState<List<PokedexIndexEntry>>(emptyList(),state.pokedexIndex,query,legalOnly,state.activeRegulation) {
        val only=legalOnly
        val input=query
        value=kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
        val q = PokemonDatabase.normalizeKey(input)
        state.pokedexIndex.asSequence()
            .filter { entry ->
                val matchesQuery=Catalog.matches(entry,q)
                if (!matchesQuery) return@filter false
                if (!only) return@filter true
                RegulationEngine.evaluateIndexEntry(entry, state.activeRegulation).isPlayable
            }

            .toList()
        }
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
                            text = "Pokédex (FR / EN)",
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
                    placeholder = { Text("Nom, n°, type, talent, gen9, forme…", color = colors.textMuted) },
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Filtrer par règlement (${state.activeRegulation.shortName})",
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
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(BentoSubCardShape)
                                .clickable { onSelectSlug(entry.slug) },
                            shape = BentoSubCardShape,
                            color = colors.surfaceSubtle
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PokemonSprite(
                                    pokemonId = entry.id,
                                    contentDescription = entry.nameFr,
                                    primaryType = entry.types.firstOrNull() ?: PokemonType.GRASS,
                                    spriteMode = state.spriteMode,
                                    shiny = state.shinyEnabled,
                                    size = 50.dp
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (entry.nameFr != entry.nameEn) "${entry.nameFr} (${entry.nameEn})" else entry.nameFr,
                                            style = MaterialTheme.typography.titleSmall,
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
                                            "${legality.reasonFr} Autres formats possibles : ${legality.allowedInOtherFormats.take(3).joinToString(", ").ifBlank { "Custom" }}"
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

@Composable
fun PokemonSlotEditorDialog(
    member: TeamMember,
    state: AnalyzerUiState,
    onDismiss: () -> Unit,
    onChangeSpecies: () -> Unit,
    onSave: (TeamMember) -> Unit
) {
    val colors = PokeMetaTheme.colors
    var item by remember(member.uid) { mutableStateOf(member.item) }
    var ability by remember(member.uid) { mutableStateOf(member.ability) }
    var teraType by remember(member.uid) { mutableStateOf(member.teraType) }
    var nature by remember(member.uid) { mutableStateOf(member.nature) }
    var evs by remember(member.uid) { mutableStateOf(member.evs) }
    var moves by remember(member.uid) {
        mutableStateOf(
            List(4) { i -> member.moves.getOrElse(i) { "" } }
        )
    }

    var nickname by remember(member.uid) { mutableStateOf(member.nickname) }
    var shiny by remember(member.uid) { mutableStateOf(member.shiny) }
    var gender by remember(member.uid) { mutableStateOf(member.gender) }
    var ivs by remember(member.uid) { mutableStateOf(member.ivs) }
    var points by remember(member.uid) { mutableStateOf(member.points) }
    var locked by remember(member.uid) { mutableStateOf(member.locked) }
    var lockItem by remember(member.uid) { mutableStateOf(member.lockItem) }
    var lockMoves by remember(member.uid) { mutableStateOf(member.lockMoves) }
    val reg=state.activeRegulation
    var itemMenuOpen by remember { mutableStateOf(false) }
    var natureMenuOpen by remember { mutableStateOf(false) }
    var editingMoveSlot by remember { mutableStateOf<Int?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.90f),
            shape = BentoCardShape,
            color = colors.surfaceCard
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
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
                            primaryType = member.species.types.first(),
                            spriteMode = state.spriteMode,
                            shiny = state.shinyEnabled,
                            size = 52.dp,
                            heldItem = item.takeIf { it.isNotBlank() }
                        )
                        Column {
                            Text(
                                text = member.species.nameFr,
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "BST ${member.species.baseStats.bst} · Base Vit ${member.species.baseStats.spe}",
                                style = MonoSmallStyle,
                                color = colors.mauve
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = onChangeSpecies) {
                            Text("Changer", color = colors.mauve)
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Fermer", tint = colors.textSecondary)
                        }
                    }
                }

                HorizontalDivider(color = colors.hairline, modifier = Modifier.padding(vertical = 10.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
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

                    OutlinedTextField(nickname,{ if(it.length<=30 && it.none { c -> c in "@()" }) nickname=it },
                        label={ Text("Surnom") }, singleLine=true)
                    Row(Modifier.horizontalScroll(rememberScrollState())) {
                        TextButton(onClick={ shiny=!shiny }) { Text(if(shiny)"Chromatique ✓" else "Chromatique") }
                        TextButton(onClick={ gender=when(gender){ "M"->"F"; "F"->""; else->"M" } }) { Text("Sexe "+gender.ifBlank { "—" }) }
                    }
                    Row(Modifier.horizontalScroll(rememberScrollState())) {
                        TextButton(onClick={ locked=!locked }) { Text(if(locked)"Membre verrouillé" else "Verrouiller le membre") }
                        TextButton(onClick={ lockItem=!lockItem }) { Text(if(lockItem)"Objet verrouillé" else "Verrouiller l’objet") }
                        TextButton(onClick={ lockMoves=!lockMoves }) { Text(if(lockMoves)"Attaques verrouillées" else "Verrouiller les attaques") }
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
                            Catalog.items.filter { if(reg.champions) it.champions else !reg.requireGen9Dex || it.sv }.forEach { option ->
                                val en=option.en
                                val fr=option.fr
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

                    if(reg.allowTera) {
                    // Tera-Type selector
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
                                Text(
                                    text = t.nameFr,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) colors.textPrimary else colors.textSecondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    }
                    if (!reg.champions) {
                    // Quick EV presets + Speed EV slider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Répartition EVs (${evs.total}/510)", style = MaterialTheme.typography.labelMedium, color = colors.mauve)
                        Text("Vit EV : ${evs.spe}", style = MonoStatStyle, color = colors.electricGreen)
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
                    Slider(
                        value = evs.spe.coerceIn(0,252).toFloat(),
                        onValueChange = { v ->
                            val snapped = ((v / 4f).toInt() * 4).coerceIn(0, 252)
                            evs = evs.copy(spe = snapped.coerceAtMost((510-evs.total+evs.spe).coerceAtLeast(0)))
                        },
                        valueRange = 0f..252f,
                        colors = SliderDefaults.colors(
                            thumbColor = colors.electricGreen,
                            activeTrackColor = colors.electricGreen,
                            inactiveTrackColor = colors.surfaceMuted
                        )
                    )

                    }
                    Text(if(reg.champions) "Points : "+points.total+"/66" else "EV et IV", color=colors.mauve)
                    StatKey.entries.forEachIndexed { index,stat ->
                        val spread=if(reg.champions) points else evs
                        val n=spread.values()[index]
                        Text(stat.labelFr+" · "+n+if(reg.champions) "" else " EV · "+ivs.values()[index]+" IV",color=colors.textPrimary)
                        Slider(value=n.toFloat(),onValueChange={ v ->
                            val max=if(reg.champions)32 else 252
                            val allowed=((if(reg.champions)66 else 510)-spread.total+n).coerceIn(0,max)
                            val a=spread.values().toMutableList()
                            a[index]=v.toInt().coerceIn(0,allowed)
                            if(reg.champions)points=a.spread() else evs=a.spread()
                        },valueRange=if(reg.champions) 0f..32f else 0f..252f)
                        if(!reg.champions) Slider(value=ivs.values()[index].toFloat(),onValueChange={ v ->
                            ivs=ivs.values().toMutableList().apply { set(index,v.toInt()) }.spread()
                        },valueRange=0f..31f,steps=30)
                    }
                    // 4 Moves selector
                    Text("4 Attaques équipées", style = MaterialTheme.typography.labelMedium, color = colors.mauve)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        moves.forEachIndexed { idx, mvName ->
                            val mv = Catalog.move(mvName,reg)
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

                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        onSave(
                            member.copy(
                                item = item,
                                ability = ability,
                                teraType = teraType,
                                nature = nature,
                                evs = evs,
                                moves = moves.filter { it.isNotBlank() }, nickname=nickname,shiny=shiny,gender=gender,
                                ivs=ivs,points=points,locked=locked,lockItem=lockItem,lockMoves=lockMoves,
                                simulateMega=member.simulateMega && Catalog.mega(member.species,item)!=null
                            )
                        )
                    },
                    shape = PillShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.electricGreen,
                        contentColor = if (colors.isDark) Color(0xFF062113) else Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Text("Enregistrer le Pokémon", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }

    // Move picker sub-dialog
    val mvSlot = editingMoveSlot
    if (mvSlot != null) {
        var mvQuery by remember { mutableStateOf("") }
        val filteredMoves = remember(mvQuery,moves,reg) {
            val q = PokemonDatabase.normalizeKey(mvQuery)
            PokemonDatabase.MOVES.mapNotNull { Catalog.move(it.nameEn,reg) }.filter { m ->
                if (m.nameEn in moves.filterIndexed { i,_ -> i!=mvSlot }) return@filter false
                if (Catalog.learnable(member.species,m.nameEn,reg)!=true) return@filter false
                q.isBlank() ||
                    PokemonDatabase.normalizeKey(m.nameFr).contains(q) ||
                    PokemonDatabase.normalizeKey(m.nameEn).contains(q) ||
                    PokemonDatabase.normalizeKey(m.type.nameFr).contains(q)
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
                    TextButton(onClick={ moves=moves.toMutableList().apply { set(mvSlot,"") }; editingMoveSlot=null }) { Text("Retirer l’attaque") }
                    if(filteredMoves.isEmpty()) Text("Aucune attaque vérifiée pour cette recherche et ce règlement.")
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(filteredMoves, key = { it.id }) { m ->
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
                                    Text(m.nameFr, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                    Text(m.nameEn, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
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
