package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.model.PokemonType
import com.example.ui.components.PokemonSprite
import com.example.ui.theme.*
import com.example.viewmodel.AnalyzerUiState

@Composable
internal fun MetaIntelligenceScreen(
    state: AnalyzerUiState,
    onSelectRegulation: (String) -> Unit,
    onRefreshMeta: () -> Unit
) {
    val c = PokeMetaTheme.colors
    val meta = state.metaSyncMetadata
    val snapshot = meta.snapshot
    val allStats = remember(snapshot) {
        snapshot?.pokemonStats?.values?.sortedByDescending { it.usagePercent }.orEmpty()
    }

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Dominants, 1 = Tendances, 2 = Partenaires & Contres
    var selectedPeriodId by remember(snapshot?.formatId) { mutableStateOf<String?>(null) }
    var inspectedSlug by remember(snapshot?.formatId) { mutableStateOf(allStats.firstOrNull()?.slug) }

    val activePeriodUsage = remember(snapshot, selectedPeriodId) {
        if (selectedPeriodId == null) null
        else snapshot?.historicalPeriods?.firstOrNull { it.periodId == selectedPeriodId }?.usageBySlug
    }

    val displayedList = remember(allStats, activePeriodUsage) {
        if (activePeriodUsage == null) {
            allStats
        } else {
            allStats.mapNotNull { st ->
                val histUsage = activePeriodUsage[st.slug] ?: return@mapNotNull null
                st.copy(usagePercent = histUsage)
            }.sortedByDescending { it.usagePercent }
        }
    }

    val formatOptions = listOf(
        "champions_reg_md" to "Champions M-D",
        "vgc_reg_i" to "VGC Reg I",
        "vgc_reg_g" to "VGC Reg G",
        "vgc_reg_h" to "VGC Reg H",
        "smogon_ou" to "Smogon OU",
        "smogon_uu" to "Smogon UU",
        "bss_solo" to "BSS Solo"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("meta_intelligence_screen"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Source & Freshness transparent card
        item("source_header") {
            Surface(
                shape = BentoCardShape,
                color = c.surfaceCard,
                border = BorderStroke(1.dp, c.hairline)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                Modifier
                                    .size(9.dp)
                                    .background(if (meta.isLiveSynced) c.electricGreen else c.textMuted, CircleShape)
                            )
                            Text("Données sourcées Live Meta", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                        }
                        IconButton(
                            onClick = onRefreshMeta,
                            enabled = !state.isRefreshingMeta,
                            modifier = Modifier.testTag("meta_intel_refresh_btn")
                        ) {
                            if (state.isRefreshingMeta) {
                                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = c.electricGreen)
                            } else {
                                Icon(Icons.Outlined.Refresh, "Actualiser Live Meta", tint = c.electricGreen)
                            }
                        }
                    }
                    Text("Source : ${meta.sourceLabelFr}", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                    Text(
                        text = buildString {
                            if (meta.publicationDateLabelFr.isNotBlank()) append("${meta.publicationDateLabelFr} · ")
                            append(meta.lastUpdatedLabelFr)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = c.textMuted
                    )
                }
            }
        }

        // Format filter chips
        item("format_filter") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(formatOptions) { (regId, label) ->
                    FilterChip(
                        selected = state.activeRegulation.id == regId,
                        onClick = { onSelectRegulation(regId) },
                        label = { Text(label) },
                        modifier = Modifier.testTag("meta_filter_$regId")
                    )
                }
            }
        }

        // Historical period filter (only shown when real multi-month archives were fetched)
        val periods = snapshot?.historicalPeriods.orEmpty()
        if (periods.size > 1) {
            item("period_filter") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedPeriodId == null,
                            onClick = { selectedPeriodId = null },
                            label = { Text("Actuel (${periods.last().labelFr})") }
                        )
                    }
                    items(periods.dropLast(1).reversed()) { pt ->
                        FilterChip(
                            selected = selectedPeriodId == pt.periodId,
                            onClick = { selectedPeriodId = pt.periodId },
                            label = { Text(pt.labelFr) }
                        )
                    }
                }
            }
        }

        // View tabs
        item("view_tabs") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surfaceCard, PillShape)
                    .padding(4.dp)
            ) {
                listOf("Dominants", "Tendances", "Synergies & Contres").forEachIndexed { idx, label ->
                    val sel = selectedTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(PillShape)
                            .background(if (sel) c.textPrimary else androidx.compose.ui.graphics.Color.Transparent)
                            .clickable { selectedTab = idx }
                            .heightIn(min = 44.dp)
                            .testTag("meta_tab_$idx"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (sel) c.surfaceCard else c.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        when (selectedTab) {
            0 -> {
                items(displayedList.take(24), key = { "dom_${it.slug}" }) { st ->
                    val sp = PokemonDatabase.findBySlug(st.slug)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(BentoSubCardShape)
                            .clickable {
                                inspectedSlug = st.slug
                                selectedTab = 2
                            },
                        shape = BentoSubCardShape,
                        color = c.surfaceCard,
                        border = BorderStroke(1.dp, c.hairline)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (sp != null) {
                                PokemonSprite(
                                    sp.id, sp.nameFr, sp.types.firstOrNull() ?: PokemonType.NORMAL,
                                    state.spriteMode, false, size = 44.dp, clean = true
                                )
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(st.displayName, style = MaterialTheme.typography.titleSmall, color = c.textPrimary)
                                    Text("${st.usagePercent}%", style = MonoStatStyle, color = c.electricGreen)
                                }
                                LinearProgressIndicator(
                                    progress = { (st.usagePercent / 65.0).toFloat().coerceIn(0.02f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(PillShape),
                                    color = c.electricGreen,
                                    trackColor = c.surfaceMuted
                                )
                                val sub = buildString {
                                    st.topItems.firstOrNull()?.let { append(it.name) }
                                    st.topAbilities.firstOrNull()?.let {
                                        if (isNotEmpty()) append(" · ")
                                        append(it.name)
                                    }
                                }
                                if (sub.isNotBlank()) {
                                    Text(sub, style = MaterialTheme.typography.labelSmall, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                val withDeltas = allStats.filter { it.trendDelta != null }
                if (withDeltas.isEmpty()) {
                    item("no_trends") {
                        Surface(
                            shape = BentoCardShape,
                            color = c.surfaceCard,
                            border = BorderStroke(1.dp, c.hairline)
                        ) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Historique multi-périodes non publié pour ce format", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                                Text(
                                    "PokéMeta n'invente jamais de tendance. Les variations (+% / -%) s'affichent automatiquement dès que deux publications officielles Smogon/Showdown sont disponibles pour le format sélectionné.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.textSecondary
                                )
                            }
                        }
                    }
                } else {
                    val rising = withDeltas.filter { (it.trendDelta ?: 0.0) > 0.0 }.sortedByDescending { it.trendDelta }.take(10)
                    val falling = withDeltas.filter { (it.trendDelta ?: 0.0) < 0.0 }.sortedBy { it.trendDelta }.take(8)
                    item("rising_title") {
                        Text("Menaces émergentes (en hausse)", style = MaterialTheme.typography.titleMedium, color = c.electricGreen)
                    }
                    items(rising, key = { "rise_${it.slug}" }) { st ->
                        TrendRow(st, positive = true) { inspectedSlug = st.slug; selectedTab = 2 }
                    }
                    if (falling.isNotEmpty()) {
                        item("falling_title") {
                            Text("En recul sur la période", style = MaterialTheme.typography.titleMedium, color = c.critical)
                        }
                        items(falling, key = { "fall_${it.slug}" }) { st ->
                            TrendRow(st, positive = false) { inspectedSlug = st.slug; selectedTab = 2 }
                        }
                    }
                }
            }

            2 -> {
                item("picker_row") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(allStats.take(18), key = { "pick_${it.slug}" }) { st ->
                            FilterChip(
                                selected = st.slug == inspectedSlug,
                                onClick = { inspectedSlug = st.slug },
                                label = { Text(st.displayName) }
                            )
                        }
                    }
                }
                val selected = allStats.firstOrNull { it.slug == inspectedSlug } ?: allStats.firstOrNull()
                if (selected != null) {
                    item("detail_card") {
                        PokemonIntelDetailCard(selected)
                    }
                }
            }
        }
    }
}

@Composable
private fun TrendRow(st: LiveMetaPokemonStats, positive: Boolean, onClick: () -> Unit) {
    val c = PokeMetaTheme.colors
    val delta = st.trendDelta ?: 0.0
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(BentoSubCardShape)
            .clickable(onClick = onClick),
        shape = BentoSubCardShape,
        color = c.surfaceCard,
        border = BorderStroke(1.dp, c.hairline)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(st.displayName, style = MaterialTheme.typography.titleSmall, color = c.textPrimary)
                Text("Usage : ${st.usagePercent}% (préc. ${st.previousUsagePercent}%)", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
            }
            Text(
                text = if (delta >= 0) "+${delta}%" else "${delta}%",
                style = MonoStatStyle,
                color = if (positive) c.electricGreen else c.critical,
                modifier = Modifier
                    .background(if (positive) c.electricGreenSoft else c.criticalSoft, PillShape)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun PokemonIntelDetailCard(st: LiveMetaPokemonStats) {
    val c = PokeMetaTheme.colors
    Surface(
        shape = BentoCardShape,
        color = c.surfaceCard,
        border = BorderStroke(1.dp, c.hairline)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(st.displayName, style = MaterialTheme.typography.titleLarge, color = c.textPrimary)
                Text("${st.usagePercent}% usage", style = MonoStatStyle, color = c.electricGreen)
            }
            WeightedSection("Attaques les plus jouées", st.topMoves)
            WeightedSection("Objets fréquents", st.topItems)
            WeightedSection("Talents", st.topAbilities)
            WeightedSection("Partenaires fréquents", st.topTeammates)
            if (st.topChecksCounters.isNotEmpty()) {
                Text("Principaux contres & checks", style = MaterialTheme.typography.titleSmall, color = c.critical)
                st.topChecksCounters.forEach { counter ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(counter.displayName, style = MaterialTheme.typography.bodySmall, color = c.textPrimary)
                        Text("Indice ${counter.score}", style = MonoSmallStyle, color = c.textSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun WeightedSection(title: String, items: List<WeightedMetaItem>) {
    if (items.isEmpty()) return
    val c = PokeMetaTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = c.textPrimary)
        items.forEach { item ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(item.name, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                Text("${item.percent}%", style = MonoSmallStyle, color = c.textPrimary)
            }
        }
    }
}
