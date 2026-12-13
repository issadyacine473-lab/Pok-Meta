package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.TypeRowSummary
import com.example.model.PokemonType
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.AnalyzerUiState

@Composable
fun AffinitiesScreen(
    state: AnalyzerUiState,
    onSelectType: (PokemonType?) -> Unit,
    onToggleTera: (String) -> Unit,
    onToggleMega: (String) -> Unit
) {
    val colors = PokeMetaTheme.colors
    val affinity = state.analysis.affinity
    val members = state.members

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("affinities_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Live Tera / Mega Simulator Strip
        if (members.isNotEmpty()) {
            item {
                PokeMetaBentoCard(contentPadding = PaddingValues(14.dp)) {
                    Text(
                        text = "Simulateur Téra & Méga en temps réel",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.mauve
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        members.forEach { m ->
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                val teraSelected = m.simulateTera
                                Surface(
                                    modifier = Modifier
                                        .clip(PillShape)
                                        .clickable { onToggleTera(m.uid) },
                                    shape = PillShape,
                                    color = if (teraSelected) {
                                        m.teraType.color.copy(alpha = if (colors.isDark) 0.28f else 0.20f)
                                    } else {
                                        colors.surfaceSubtle
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Diamond,
                                            contentDescription = null,
                                            tint = if (teraSelected) m.teraType.color else colors.textMuted,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "${m.species.nameFr} · ${m.teraType.shortFr}",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (teraSelected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (teraSelected) colors.textPrimary else colors.textSecondary,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }

                                if (m.selectedMega != null && state.activeRegulation.allowMega) {
                                    val megaSelected = m.simulateMega
                                    Surface(
                                        modifier = Modifier
                                            .clip(PillShape)
                                            .clickable { onToggleMega(m.uid) },
                                        shape = PillShape,
                                        color = if (megaSelected) colors.mauveSoft else colors.surfaceSubtle
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Bolt,
                                                contentDescription = null,
                                                tint = if (megaSelected) colors.mauve else colors.textMuted,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "Méga",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (megaSelected) colors.mauveOnSoft else colors.textSecondary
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

        // 2. Critical Weaknesses Alert Banner (soft pastel)
        item {
            if (affinity.criticalWeaknesses.isNotEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = BentoCardShape,
                    color = colors.criticalSoft
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Default.WarningAmber,
                                contentDescription = null,
                                tint = colors.critical,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Faiblesses critiques détectées (${affinity.criticalWeaknesses.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.critical
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        affinity.criticalWeaknesses.forEach { cw ->
                            Text(
                                text = "• ${cw.attackingType.nameFr} : ${cw.weakCount} faibles (${cw.quadWeakCount} ×4) pour ${cw.resistCount + cw.immuneCount} switch-in résistant.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textPrimary,
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                        }
                    }
                }
            } else {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = BentoCardShape,
                    color = colors.legalSoft
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Default.Shield,
                            contentDescription = null,
                            tint = colors.legal,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Aucune faiblesse critique non couverte",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.electricGreenOnSoft
                            )
                            Text(
                                text = "Score Défense global : ${affinity.defenseScore}/100",
                                style = MonoSmallStyle,
                                color = colors.electricGreenOnSoft.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }
        }

        // 3. Interactive 18-Type Defensive Heatmap
        item {
            PokeMetaBentoCard(contentPadding = PaddingValues(14.dp)) {
                Text(
                    text = "Matrice défensive 18 types",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Talents (Lévitation, Torche, Absorb-Eau, Sel Purif…) & Ballon inclus • Touchez un type",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                Spacer(Modifier.height(12.dp))

                // Column header sprites
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Type",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                        modifier = Modifier.width(60.dp)
                    )
                    members.forEach { m ->
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            PokemonSprite(
                                pokemonId = m.activeSpriteId,
                                contentDescription = m.species.nameFr,
                                primaryType = m.activeTypes.first(),
                                spriteMode = state.spriteMode,
                                shiny = state.shinyEnabled,
                                size = 36.dp
                            )
                        }
                    }
                    Text(
                        text = "F/R",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(42.dp)
                    )
                }

                Spacer(Modifier.height(8.dp))
                HorizontalDivider(color = colors.hairline)
                Spacer(Modifier.height(6.dp))

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    affinity.rows.forEach { row ->
                        val isSelected = state.selectedAffinityType == row.attackingType
                        DefensiveHeatmapRow(
                            row = row,
                            isSelected = isSelected,
                            onClick = { onSelectType(row.attackingType) }
                        )
                        if (isSelected) {
                            SelectedTypeSpotlight(row = row, state = state)
                        }
                    }
                }
            }
        }

        // 4. Real 4-Move Offensive Coverage Panel
        item {
            val off = affinity.offensive
            PokeMetaBentoCard(contentPadding = PaddingValues(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Couverture offensive réelle",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "${off.physicalCount} Phy · ${off.specialCount} Spé · ${off.statusCount} Statut · ${off.stabMoveCount} STAB",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                    Surface(
                        shape = PillShape,
                        color = colors.electricGreenSoft
                    ) {
                        Text(
                            text = "${off.coverageScore}/100",
                            style = MonoStatStyle,
                            color = colors.electricGreenOnSoft,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                // 18-type SE grid (3 rows of 6)
                val allTypes = PokemonType.entries
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (r in 0 until 18 step 6) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            for (c in 0 until 6) {
                                val t = allTypes[r + c]
                                val count = off.superEffectiveCounts[t] ?: 0
                                val bg = when {
                                    count >= 2 -> colors.legalSoft
                                    count == 1 -> colors.surfaceSubtle
                                    else -> colors.criticalSoft
                                }
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = SoftChipShape,
                                    color = bg
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = t.shortFr,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = t.color
                                        )
                                        Text(
                                            text = "${count}×",
                                            style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                                            color = when {
                                                count == 0 -> colors.critical
                                                count >= 2 -> colors.electricGreenOnSoft
                                                else -> colors.textPrimary
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = colors.hairline)
                Spacer(Modifier.height(12.dp))

                Text(
                    text = "Résistances doubles-types clés",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.mauve
                )
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    off.dualTypeWalls.forEach { check ->
                        val (pillBg, pillFg) = when {
                            check.bestMultiplier >= 2.0 -> colors.legalSoft to colors.electricGreenOnSoft
                            check.bestMultiplier >= 1.0 -> colors.watchSoft to colors.watch
                            else -> colors.criticalSoft to colors.critical
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = check.labelFr,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = PillShape,
                                color = pillBg
                            ) {
                                Text(
                                    text = if (check.bestMultiplier >= 2.0) {
                                        "×${check.bestMultiplier.toInt()} (${check.bestMoveFr})"
                                    } else {
                                        "Max ×${formatMult(check.bestMultiplier)}"
                                    },
                                    style = MonoSmallStyle.copy(fontWeight = FontWeight.SemiBold),
                                    color = pillFg,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun DefensiveHeatmapRow(
    row: TypeRowSummary,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val colors = PokeMetaTheme.colors
    val rowBg = when {
        isSelected -> colors.mauveSoft
        row.isCriticalWeakness -> colors.criticalSoft.copy(alpha = 0.55f)
        else -> Color.Transparent
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SoftChipShape)
            .background(rowBg)
            .clickable(onClick = onClick)
            .padding(vertical = 5.dp, horizontal = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TypeBadge(type = row.attackingType, compact = true, modifier = Modifier.width(58.dp))

        row.multipliersBySlot.forEachIndexed { idx, mult ->
            val note = row.notesBySlot.getOrNull(idx)
            val (cellBg, cellFg) = when {
                mult == 0.0 -> colors.mauveSoft to colors.mauveOnSoft
                mult <= 0.25 -> colors.legalSoft to colors.electricGreenOnSoft
                mult < 1.0 -> colors.legalSoft.copy(alpha = 0.65f) to colors.electricGreenOnSoft
                mult >= 4.0 -> colors.criticalSoft to colors.critical
                mult > 1.0 -> colors.watchSoft to colors.watch
                else -> Color.Transparent to colors.textMuted
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 2.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(cellBg)
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (mult == 1.0) "·" else "×${formatMult(mult)}",
                        style = MonoSmallStyle.copy(
                            fontWeight = if (mult != 1.0) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 10.sp
                        ),
                        color = cellFg
                    )
                    if (note != null) {
                        Text(
                            text = note.take(6),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp),
                            color = colors.mauve,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Weak / Resist summary
        Row(
            modifier = Modifier.width(42.dp),
            horizontalArrangement = Arrangement.End
        ) {
            Text(
                text = "${row.weakCount}",
                style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                color = if (row.isCriticalWeakness) colors.critical else if (row.weakCount >= 2) colors.watch else colors.textSecondary
            )
            Text("/", style = MonoSmallStyle, color = colors.textMuted)
            Text(
                text = "${row.resistCount + row.immuneCount}",
                style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                color = if (row.resistCount + row.immuneCount >= 2) colors.legal else colors.textSecondary
            )
        }
    }
}

@Composable
private fun SelectedTypeSpotlight(row: TypeRowSummary, state: AnalyzerUiState) {
    val colors = PokeMetaTheme.colors
    val weakNames = mutableListOf<String>()
    val switchNames = mutableListOf<String>()
    state.members.forEachIndexed { i, m ->
        val mult = row.multipliersBySlot.getOrNull(i) ?: 1.0
        val note = row.notesBySlot.getOrNull(i)
        val suffix = if (note != null) " ($note)" else ""
        if (mult > 1.0) weakNames.add("${m.species.nameFr} ×${formatMult(mult)}$suffix")
        else if (mult < 1.0) switchNames.add("${m.species.nameFr} ×${formatMult(mult)}$suffix")
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        shape = BentoSubCardShape,
        color = colors.surfaceSubtle
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Focus ${row.attackingType.nameFr}",
                style = MaterialTheme.typography.titleSmall,
                color = row.attackingType.color
            )
            Text(
                text = "Faibles : ${weakNames.ifEmpty { listOf("Aucun") }.joinToString(", ")}",
                style = MaterialTheme.typography.bodySmall,
                color = if (weakNames.isNotEmpty()) colors.critical else colors.textSecondary
            )
            Text(
                text = "Switch-ins : ${switchNames.ifEmpty { listOf("Aucun switch-in résistant") }.joinToString(", ")}",
                style = MaterialTheme.typography.bodySmall,
                color = if (switchNames.isNotEmpty()) colors.legal else colors.watch
            )
        }
    }
}

private fun formatMult(m: Double): String = when (m) {
    0.0 -> "0"
    0.25 -> "¼"
    0.5 -> "½"
    1.0 -> "1"
    2.0 -> "2"
    4.0 -> "4"
    else -> String.format("%.2f", m)
}
