package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.engine.*
import com.example.model.*
import com.example.ui.theme.*
import com.example.viewmodel.AnalyzerUiState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun MatchupLabScreen(state: AnalyzerUiState) {
    val c = PokeMetaTheme.colors
    var modeTeamVsTeam by remember { mutableStateOf(false) }
    var weather by remember { mutableStateOf(state.weather) }
    var terrain by remember { mutableStateOf(state.terrain) }
    var myTailwind by remember { mutableStateOf(state.tailwindActive) }
    var oppTailwind by remember { mutableStateOf(state.opponentTailwindActive) }
    var trickRoom by remember { mutableStateOf(state.trickRoomActive) }
    var attackerBurned by remember { mutableStateOf(false) }

    val myTeam = state.members
    val opponentTeams = remember(state.savedTeams, state.discoveryItems) {
        (state.savedTeams.filter { it.id != state.activeTeamId && it.members.isNotEmpty() } +
            state.discoveryItems.map { it.team }).distinctBy { it.id }
    }
    var selectedOppTeamIndex by remember { mutableIntStateOf(0) }
    val activeOppTeam = opponentTeams.getOrNull(selectedOppTeamIndex)

    val metaOpponents = remember(state.activeRegulation) {
        MetaDataset.legalThreatsFor(state.activeRegulation).take(16).mapNotNull { entry ->
            val baseSlug = entry.slug.removeSuffix("-mega-x").removeSuffix("-mega-y").removeSuffix("-mega")
            val sp = PokemonDatabase.findBySlug(entry.slug) ?: PokemonDatabase.findBySlug(baseSlug) ?: return@mapNotNull null
            TeamMember(
                uid = "opp_${entry.slug}",
                species = sp,
                item = entry.item,
                ability = entry.ability,
                level = state.activeRegulation.defaultLevel,
                teraType = entry.teraType,
                nature = entry.nature,
                evs = entry.evs,
                spSpread = if (state.activeRegulation.useStatPoints) entry.evs.toChampionsSp() else null,
                moves = entry.moves
            )
        }
    }

    var mySlotIdx by remember { mutableIntStateOf(0) }
    var oppSlotIdx by remember { mutableIntStateOf(0) }

    val scenario = remember(weather, terrain, myTailwind, oppTailwind, trickRoom, attackerBurned, state.activeRegulation.isDoubles) {
        MatchupScenario(
            weather = weather,
            terrain = terrain,
            attackerTailwind = myTailwind,
            defenderTailwind = oppTailwind,
            trickRoom = trickRoom,
            attackerBurned = attackerBurned,
            isDoubles = state.activeRegulation.isDoubles
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("matchup_lab_screen"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (myTeam.isEmpty()) {
            item("empty") {
                Surface(shape = BentoCardShape, color = c.surfaceCard, border = BorderStroke(1.dp, c.hairline)) {
                    Text(
                        "Ajoutez au moins un Pokémon dans votre équipe pour utiliser Matchup Lab.",
                        Modifier.padding(16.dp),
                        color = c.textSecondary
                    )
                }
            }
            return@LazyColumn
        }

        // Mode toggle: 1v1 vs Team vs Team
        item("mode_toggle") {
            Row(
                Modifier.fillMaxWidth().background(c.surfaceCard, PillShape).padding(4.dp)
            ) {
                listOf(false to "Pokémon vs Pokémon", true to "Équipe vs Équipe").forEach { (isTeamMode, label) ->
                    val sel = modeTeamVsTeam == isTeamMode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(PillShape)
                            .background(if (sel) c.textPrimary else androidx.compose.ui.graphics.Color.Transparent)
                            .clickable { modeTeamVsTeam = isTeamMode }
                            .heightIn(min = 44.dp)
                            .testTag(if (isTeamMode) "matchup_mode_team" else "matchup_mode_1v1"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, style = MaterialTheme.typography.labelLarge, color = if (sel) c.surfaceCard else c.textPrimary)
                    }
                }
            }
        }

        // Battle Scenario Controls (Weather, Terrain, Speed Control, Burn)
        item("scenario_controls") {
            Surface(shape = BentoCardShape, color = c.surfaceCard, border = BorderStroke(1.dp, c.hairline)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Conditions de terrain (${state.activeRegulation.shortName})", style = MaterialTheme.typography.titleSmall, color = c.textPrimary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(WeatherCondition.entries) { w ->
                            FilterChip(selected = weather == w, onClick = { weather = w }, label = { Text(w.labelFr) })
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(TerrainCondition.entries) { t ->
                            FilterChip(selected = terrain == t, onClick = { terrain = t }, label = { Text(t.labelFr) })
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item { FilterChip(selected = myTailwind, onClick = { myTailwind = !myTailwind }, label = { Text("Vent Arrière (Moi)") }) }
                        item { FilterChip(selected = oppTailwind, onClick = { oppTailwind = !oppTailwind }, label = { Text("Vent Arrière (Adv)") }) }
                        item { FilterChip(selected = trickRoom, onClick = { trickRoom = !trickRoom }, label = { Text("Distorsion") }) }
                        item { FilterChip(selected = attackerBurned, onClick = { attackerBurned = !attackerBurned }, label = { Text("Brûlure") }) }
                    }
                }
            }
        }

        if (!modeTeamVsTeam) {
            val attacker = myTeam[mySlotIdx.coerceIn(myTeam.indices)]
            val defender = metaOpponents.getOrNull(oppSlotIdx.coerceIn(0, (metaOpponents.size - 1).coerceAtLeast(0)))
            item("selectors_1v1") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Mon Pokémon", style = MaterialTheme.typography.labelLarge, color = c.textPrimary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(myTeam.indices.toList()) { idx ->
                            FilterChip(
                                selected = mySlotIdx == idx,
                                onClick = { mySlotIdx = idx },
                                label = { Text(myTeam[idx].species.nameFr) }
                            )
                        }
                    }
                    Text("Adversaire du métagame (Estimation méta)", style = MaterialTheme.typography.labelLarge, color = c.textPrimary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(metaOpponents.indices.toList()) { idx ->
                            FilterChip(
                                selected = oppSlotIdx == idx,
                                onClick = { oppSlotIdx = idx },
                                label = { Text(metaOpponents[idx].species.nameFr) }
                            )
                        }
                    }
                }
            }
            if (defender != null) {
                item("matchup_1v1_result") {
                    val report = remember(attacker, defender, scenario, state.activeRegulation) {
                        ProAnalyticsEngine.evaluatePokemonMatchup(
                            attacker = attacker,
                            defender = defender,
                            regulation = state.activeRegulation,
                            scenario = scenario,
                            precision = CalculationPrecision.META_ESTIMATION
                        )
                    }
                    Surface(shape = BentoCardShape, color = c.surfaceCard, border = BorderStroke(1.dp, c.hairline)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("${attacker.species.nameFr} vs ${defender.species.nameFr}", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                                Text(
                                    text = report.precision.labelFr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.mauveOnSoft,
                                    modifier = Modifier.background(c.mauveSoft, PillShape).padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Text(report.speedVerdictFr, style = MaterialTheme.typography.bodyMedium, color = c.electricGreen)
                            HorizontalDivider(color = c.hairline)
                            Text("Vos attaques sur ${defender.species.nameFr}", style = MaterialTheme.typography.titleSmall, color = c.textPrimary)
                            report.attackerMoves.forEach { dmg -> DamageRow(dmg) }
                            HorizontalDivider(color = c.hairline)
                            Text("Riposte de ${defender.species.nameFr}", style = MaterialTheme.typography.titleSmall, color = c.critical)
                            report.defenderMoves.forEach { dmg -> DamageRow(dmg) }
                            HorizontalDivider(color = c.hairline)
                            report.fieldNotesFr.forEach { note ->
                                Text("• $note", style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                            }
                        }
                    }
                }
            }
        } else if (activeOppTeam != null) {
            item("opp_team_selector") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Équipe adverse (Calcul exact sur sets complets)", style = MaterialTheme.typography.labelLarge, color = c.textPrimary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(opponentTeams.indices.toList()) { idx ->
                            FilterChip(
                                selected = selectedOppTeamIndex == idx,
                                onClick = { selectedOppTeamIndex = idx },
                                label = { Text(opponentTeams[idx].name, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }
                }
            }
            item("team_matrix") {
                val matrix = remember(myTeam, activeOppTeam, scenario, state.activeRegulation) {
                    ProAnalyticsEngine.computeTeamMatchupMatrix(
                        myTeam = myTeam,
                        oppTeam = activeOppTeam.members,
                        regulation = state.activeRegulation,
                        scenario = scenario,
                        precision = CalculationPrecision.EXACT
                    )
                }
                Surface(shape = BentoCardShape, color = c.surfaceCard, border = BorderStroke(1.dp, c.hairline)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Matrice de confrontations", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                            Text(
                                CalculationPrecision.EXACT.labelFr,
                                style = MaterialTheme.typography.labelSmall,
                                color = c.electricGreenOnSoft,
                                modifier = Modifier.background(c.electricGreenSoft, PillShape).padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            "Pression déterministe (-2 à +2) issue des calculs de dégâts et de l'ordre de vitesse — aucune probabilité de victoire inventée.",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary
                        )
                        Column(Modifier.horizontalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Spacer(Modifier.width(86.dp))
                                activeOppTeam.members.forEach { opp ->
                                    Text(
                                        opp.species.nameFr.take(8),
                                        modifier = Modifier.width(64.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.textSecondary,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1
                                    )
                                }
                            }
                            matrix.forEach { row ->
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        row.first().myMember.species.nameFr.take(10),
                                        modifier = Modifier.width(86.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.textPrimary,
                                        maxLines = 1
                                    )
                                    row.forEach { cell ->
                                        val bg = when {
                                            cell.pressureIndex >= 2 -> c.electricGreen.copy(alpha = 0.28f)
                                            cell.pressureIndex == 1 -> c.electricGreenSoft
                                            cell.pressureIndex == -1 -> c.criticalSoft
                                            cell.pressureIndex <= -2 -> c.critical.copy(alpha = 0.28f)
                                            else -> c.surfaceElevated
                                        }
                                        val fg = when {
                                            cell.pressureIndex > 0 -> c.electricGreen
                                            cell.pressureIndex < 0 -> c.critical
                                            else -> c.textSecondary
                                        }
                                        Column(
                                            modifier = Modifier
                                                .width(64.dp)
                                                .background(bg, SoftChipShape)
                                                .padding(vertical = 5.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = if (cell.pressureIndex > 0) "+${cell.pressureIndex}" else "${cell.pressureIndex}",
                                                style = MonoSmallStyle,
                                                color = fg
                                            )
                                            Text(
                                                text = "${cell.myBestPct.toInt()}%",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = c.textSecondary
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
}

@Composable
private fun DamageRow(dmg: DamageCalcResult) {
    val c = PokeMetaTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(c.surfaceElevated, SoftChipShape)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("${dmg.moveName} (${dmg.moveType.nameFr})", style = MaterialTheme.typography.titleSmall, color = c.textPrimary)
            Text("${dmg.minPercent}%–${dmg.maxPercent}%", style = MonoStatStyle, color = if (dmg.maxPercent >= 100.0) c.electricGreen else c.textPrimary)
        }
        Text("${dmg.koSummaryFr} · ${dmg.categoryFr}", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
        if (dmg.modifiersAppliedFr.isNotEmpty()) {
            Text(dmg.modifiersAppliedFr.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = c.textMuted)
        }
    }
}

@Composable
internal fun AdvancedAnalyticsScreen(state: AnalyzerUiState) {
    val c = PokeMetaTheme.colors
    val report = remember(state.members, state.analysis) {
        ProAnalyticsEngine.computeAdvancedAnalytics(state.members, state.analysis)
    }

    val compareCandidates = remember(state.savedTeams, state.activeTeamId) {
        state.savedTeams.filter { it.id != state.activeTeamId && it.members.isNotEmpty() }
    }
    var compareIndex by remember { mutableIntStateOf(0) }
    val compareTeam = compareCandidates.getOrNull(compareIndex)
    val comparison = remember(state.members, compareTeam, state.activeRegulation, state.metaSyncMetadata.snapshot) {
        if (state.members.isNotEmpty() && compareTeam != null) {
            ProAnalyticsEngine.compareTeams(
                teamAName = state.teamName,
                teamAMembers = state.members,
                teamBName = compareTeam.name,
                teamBMembers = compareTeam.members,
                regulation = state.activeRegulation,
                liveMeta = state.metaSyncMetadata.snapshot
            )
        } else null
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("advanced_analytics_screen"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (state.members.isEmpty()) {
            item("empty") {
                Surface(shape = BentoCardShape, color = c.surfaceCard, border = BorderStroke(1.dp, c.hairline)) {
                    Text("Ajoutez des Pokémon pour visualiser les graphiques radar et cartes thermiques.", Modifier.padding(16.dp), color = c.textSecondary)
                }
            }
            return@LazyColumn
        }

        // 1) Radar Chart (Vector Canvas)
        item("radar_card") {
            Surface(shape = BentoCardShape, color = c.surfaceCard, border = BorderStroke(1.dp, c.hairline)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Radar stratégique (6 axes reproductibles)", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                    RadarPolygonChart(
                        axes = report.radarAxes,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .testTag("advanced_radar_canvas")
                    )
                    report.radarAxes.chunked(2).forEach { pair ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { axis ->
                                Column(
                                    Modifier
                                        .weight(1f)
                                        .background(c.surfaceElevated, SoftChipShape)
                                        .padding(10.dp)
                                ) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(axis.labelFr, style = MaterialTheme.typography.labelLarge, color = c.textPrimary)
                                        Text("${axis.score}/100", style = MonoStatStyle, color = c.electricGreen)
                                    }
                                    Text(axis.formulaFr, style = MaterialTheme.typography.labelSmall, color = c.textMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2) Offensive/Defensive 18-Type Heatmap
        item("heatmap_card") {
            Surface(shape = BentoCardShape, color = c.surfaceCard, border = BorderStroke(1.dp, c.hairline)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Carte thermique (18 types)", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                        Text("Off ${report.offensiveCoveragePercent}% · Déf ${report.defensiveSafetyPercent}%", style = MonoSmallStyle, color = c.electricGreen)
                    }
                    report.heatmap.chunked(3).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { cell ->
                                val danger = cell.weakCount >= 3 && (cell.resistCount + cell.immuneCount) == 0
                                val safe = cell.weakCount == 0 || (cell.resistCount + cell.immuneCount) > cell.weakCount
                                val bg = when {
                                    danger -> c.criticalSoft
                                    safe -> c.electricGreenSoft
                                    else -> c.surfaceElevated
                                }
                                Column(
                                    Modifier
                                        .weight(1f)
                                        .background(bg, SoftChipShape)
                                        .padding(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(cell.type.nameFr, style = MaterialTheme.typography.labelMedium, color = c.textPrimary, maxLines = 1)
                                    Text("F:${cell.weakCount} R:${cell.resistCount + cell.immuneCount}", style = MonoSmallStyle, color = if (danger) c.critical else c.textSecondary)
                                    Text("SE:${cell.superEffectiveCoverage}", style = MaterialTheme.typography.labelSmall, color = if (cell.superEffectiveCoverage > 0) c.electricGreen else c.textMuted)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3) Speed Profile & Role Distribution
        item("speed_and_roles") {
            Surface(shape = BentoCardShape, color = c.surfaceCard, border = BorderStroke(1.dp, c.hairline)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Profil de vitesse & répartition des rôles", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                    val maxSpd = (report.speedProfile.maxOfOrNull { it.effectiveSpeed } ?: 200).coerceAtLeast(100)
                    report.speedProfile.forEach { entry ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(entry.nameFr, Modifier.width(104.dp), style = MaterialTheme.typography.bodySmall, color = c.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            LinearProgressIndicator(
                                progress = { (entry.effectiveSpeed.toFloat() / maxSpd).coerceIn(0.05f, 1f) },
                                modifier = Modifier.weight(1f).height(7.dp).clip(PillShape),
                                color = c.electricGreen,
                                trackColor = c.surfaceMuted
                            )
                            Text("${entry.effectiveSpeed}", style = MonoSmallStyle, color = c.textPrimary)
                        }
                    }
                    HorizontalDivider(color = c.hairline)
                    report.roles.forEach { role ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${role.roleFr} (${role.count})", style = MaterialTheme.typography.titleSmall, color = c.textPrimary)
                            Text(role.membersFr.joinToString(", "), style = MaterialTheme.typography.bodySmall, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // 4) Team Comparison
        if (comparison != null) {
            item("team_comparison") {
                Surface(shape = BentoCardShape, color = c.surfaceCard, border = BorderStroke(1.dp, c.hairline)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Comparaison d'équipes", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(compareCandidates.indices.toList()) { idx ->
                                FilterChip(
                                    selected = compareIndex == idx,
                                    onClick = { compareIndex = idx },
                                    label = { Text(compareCandidates[idx].name, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                )
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${comparison.teamAName} (${comparison.overallA})", style = MaterialTheme.typography.labelLarge, color = c.electricGreen, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${comparison.teamBName} (${comparison.overallB})", style = MaterialTheme.typography.labelLarge, color = c.mauve, modifier = Modifier.weight(1f), textAlign = TextAlign.End, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        comparison.axisComparisons.forEach { (axis, scoreA, scoreB) ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("$scoreA", style = MonoStatStyle, color = if (scoreA >= scoreB) c.electricGreen else c.textSecondary)
                                Text(axis, style = MaterialTheme.typography.bodySmall, color = c.textPrimary)
                                Text("$scoreB", style = MonoStatStyle, color = if (scoreB > scoreA) c.mauve else c.textSecondary)
                            }
                        }
                    }
                }
            }
        }

        // 5) Reproducible Methodology Notes
        item("methodology") {
            Surface(shape = BentoSubCardShape, color = c.surfaceElevated, border = BorderStroke(1.dp, c.hairline)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Méthodologie & reproductibilité", style = MaterialTheme.typography.titleSmall, color = c.textPrimary)
                    report.methodologyNotesFr.forEach { note ->
                        Text("• $note", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun RadarPolygonChart(
    axes: List<RadarAxis>,
    modifier: Modifier = Modifier
) {
    val c = PokeMetaTheme.colors
    if (axes.size < 3) return
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val radius = (minOf(size.width, size.height) * 0.40f)
        val count = axes.size

        // Concentric grid rings (25%, 50%, 75%, 100%)
        listOf(0.25f, 0.50f, 0.75f, 1.0f).forEach { factor ->
            val ringPath = Path()
            for (i in 0 until count) {
                val angle = (2.0 * PI * i / count) - PI / 2.0
                val x = cx + (radius * factor * cos(angle)).toFloat()
                val y = cy + (radius * factor * sin(angle)).toFloat()
                if (i == 0) ringPath.moveTo(x, y) else ringPath.lineTo(x, y)
            }
            ringPath.close()
            drawPath(ringPath, color = c.hairline, style = Stroke(width = 1.dp.toPx()))
        }

        // Spokes
        for (i in 0 until count) {
            val angle = (2.0 * PI * i / count) - PI / 2.0
            val x = cx + (radius * cos(angle)).toFloat()
            val y = cy + (radius * sin(angle)).toFloat()
            drawLine(c.hairline, Offset(cx, cy), Offset(x, y), strokeWidth = 1.dp.toPx())
        }

        // Data polygon
        val dataPath = Path()
        val points = mutableListOf<Offset>()
        for (i in 0 until count) {
            val factor = (axes[i].score / 100f).coerceIn(0.05f, 1f)
            val angle = (2.0 * PI * i / count) - PI / 2.0
            val pt = Offset(
                cx + (radius * factor * cos(angle)).toFloat(),
                cy + (radius * factor * sin(angle)).toFloat()
            )
            points.add(pt)
            if (i == 0) dataPath.moveTo(pt.x, pt.y) else dataPath.lineTo(pt.x, pt.y)
        }
        dataPath.close()
        drawPath(dataPath, color = c.electricGreen.copy(alpha = 0.24f))
        drawPath(dataPath, color = c.electricGreen, style = Stroke(width = 2.5.dp.toPx()))
        points.forEach { pt ->
            drawCircle(color = c.electricGreen, radius = 4.dp.toPx(), center = pt)
        }
    }
}
