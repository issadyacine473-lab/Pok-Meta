package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.CompareArrows
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
    onToggleMega: (String) -> Unit,
    onOpenProDestination: ((ProDestination) -> Unit)? = null
) {
    val colors = PokeMetaTheme.colors
    val affinity = state.analysis.affinity
    val members = state.members

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("affinities_screen"),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (state.members.isEmpty()) {
            emptyAnalysis()
            return@LazyColumn
        }
        if (state.isAnalyzing && state.analysis.speed.rolesByMemberUid.keys != state.members.map { it.uid }.toSet()) {
            analysisLoadingCard("Calcul de la matrice défensive et couverture…")
            return@LazyColumn
        }
        item("coverage_overview") { CoverageOverview(state, onSelectType) }
        if (onOpenProDestination != null) {
            item("pro_analysis_shortcuts") {
                val shortcuts = listOf(
                    Triple(ProDestination.SMART_OPTIMIZER, "Optimizer", Icons.Outlined.AutoFixHigh),
                    Triple(ProDestination.ADVANCED_ANALYTICS, "Radar Pro", Icons.Outlined.Radar),
                    Triple(ProDestination.MATCHUP_LAB, "Matchup Lab", Icons.Outlined.CompareArrows),
                    Triple(ProDestination.META_INTELLIGENCE, "Meta Intel", Icons.Outlined.Insights),
                    Triple(ProDestination.PRO_REPORTS, "PDF A4", Icons.Outlined.PictureAsPdf)
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Outlined.WorkspacePremium, null, Modifier.size(16.dp), tint = colors.electricGreen)
                            Text(
                                text = "Outils PokéMeta Pro",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
                        }
                        Text(
                            text = if (state.entitlement.isPro) "PRO ACTIF" else "DÉCOUVRIR",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.electricGreen
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        shortcuts.forEach { (dest, label, icon) ->
                            val unlocked = dest.module == null || state.entitlement.hasAccess(dest.module)
                            Surface(
                                modifier = Modifier
                                    .clip(PillShape)
                                    .clickable { onOpenProDestination(dest) }
                                    .testTag("analysis_shortcut_${dest.name.lowercase()}"),
                                shape = PillShape,
                                color = if (unlocked) colors.electricGreenSoft else colors.surfaceCard,
                                border = BorderStroke(
                                    1.dp,
                                    if (unlocked) colors.electricGreen.copy(alpha = 0.55f) else colors.hairline
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (unlocked) colors.electricGreen else colors.textSecondary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (unlocked) colors.electricGreenOnSoft else colors.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        // 1. Live Tera / Mega Simulator Strip
        val hasSimulatable = members.any {
            state.activeRegulation.allowTera || (state.activeRegulation.allowMega && it.activeMegaForm != null)
        }
        if (members.isNotEmpty() && hasSimulatable) {
            item {
                PokeMetaBentoCard(
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Text(
                        text = when {
                            state.activeRegulation.allowTera && state.activeRegulation.allowMega -> "TÉRA & MÉGA"
                            state.activeRegulation.allowMega -> "MÉGA"
                            else -> "TÉRA"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        ),
                        color = colors.textSecondary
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
                                if (state.activeRegulation.allowTera) {
                                    val teraSelected = m.simulateTera
                                    Surface(
                                        modifier = Modifier
                                            .clip(PillShape)
                                            .bounceClick { onToggleTera(m.uid) },
                                        shape = PillShape,
                                        color = if (teraSelected) {
                                            m.teraType.color.copy(alpha = if (colors.isDark) 0.34f else 0.22f)
                                        } else {
                                            colors.surfaceSubtle
                                        },
                                        border = BorderStroke(
                                            width = if (teraSelected) 1.3.dp else 0.9.dp,
                                            color = if (teraSelected) m.teraType.color else colors.hairline
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            PokemonTypeLogo(
                                                type = m.teraType,
                                                size = 17.dp,
                                                withBadgeCircle = true
                                            )
                                            Text(
                                                text = "${m.species.nameFr} · ${m.teraType.shortFr}",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = if (teraSelected) FontWeight.Bold else FontWeight.SemiBold
                                                ),
                                                color = if (teraSelected) colors.textPrimary else colors.textSecondary,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }

                                if (state.activeRegulation.allowMega && m.activeMegaForm != null) {
                                    val megaSelected = m.simulateMega
                                    Surface(
                                        modifier = Modifier
                                            .clip(PillShape)
                                            .bounceClick { onToggleMega(m.uid) },
                                        shape = PillShape,
                                        color = if (megaSelected) colors.mauveSoft else colors.surfaceSubtle,
                                        border = BorderStroke(
                                            width = if (megaSelected) 1.3.dp else 0.9.dp,
                                            color = if (megaSelected) colors.mauve else colors.hairline
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Bolt,
                                                contentDescription = null,
                                                tint = if (megaSelected) colors.mauve else colors.textMuted,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "${m.species.nameFr} Méga",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = if (megaSelected) FontWeight.Bold else FontWeight.SemiBold
                                                ),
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

        // 2. Critical Weaknesses / Solid Shield Alert Banner
        item {
            if (affinity.criticalWeaknesses.isNotEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = BentoCardShape,
                    color = colors.criticalSoft,
                    border = BorderStroke(1.2.dp, colors.critical.copy(alpha = 0.48f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = colors.critical.copy(alpha = 0.18f),
                                modifier = Modifier.size(32.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.WarningAmber,
                                        contentDescription = null,
                                        tint = colors.critical,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Faiblesses critiques détectées (${affinity.criticalWeaknesses.size})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = colors.critical
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        affinity.criticalWeaknesses.forEach { cw ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(vertical = 2.dp)
                            ) {
                                PokemonTypeLogo(
                                    type = cw.attackingType,
                                    size = 16.dp,
                                    withBadgeCircle = true
                                )
                                Text(
                                    text = "${cw.attackingType.nameFr} : ${cw.weakCount} faibles (${cw.quadWeakCount} ×4) · ${cw.resistCount + cw.immuneCount} switch-in résistant.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textPrimary
                                )
                            }
                        }
                    }
                }
            } else {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = BentoCardShape,
                    color = colors.legalSoft,
                    border = BorderStroke(1.2.dp, colors.legal.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colors.legal.copy(alpha = 0.20f),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.Shield,
                                    contentDescription = null,
                                    tint = colors.legal,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        Text(
                            text = "Aucune faiblesse critique",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = colors.electricGreenOnSoft,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = PillShape,
                            color = colors.electricGreen
                        ) {
                            Text(
                                text = "${affinity.defenseScore}/100",
                                style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }

        // 3. Interactive 18-Type Defensive Heatmap
        item {
            PokeMetaBentoCard(
                contentPadding = PaddingValues(13.dp),
                borderColor = colors.hairline
            ) {
                Text(
                    text = "Matrice défensive",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = colors.textPrimary
                )
                Spacer(Modifier.height(10.dp))

                // Column header sprites
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "TYPE",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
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
                                primaryType = m.activeTypes.firstOrNull() ?: PokemonType.NORMAL,
                                spriteMode = state.spriteMode,
                                shiny = state.shinyEnabled,
                                size = 38.dp
                            )
                        }
                    }
                    Text(
                        text = "F/R",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.textMuted,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(42.dp)
                    )
                }

                Spacer(Modifier.height(7.dp))
                HorizontalDivider(color = colors.hairline)
                Spacer(Modifier.height(6.dp))

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    affinity.rows.forEach { row ->
                        val isSelected = state.selectedAffinityType == row.attackingType
                        DefensiveHeatmapRow(
                            row = row,
                            isSelected = isSelected,
                            onClick = { onSelectType(row.attackingType) }
                        )
                        AnimatedVisibility(
                            visible = isSelected,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            SelectedTypeSpotlight(row = row, state = state)
                        }
                    }
                }
            }
        }

        // 4. Real 4-Move Offensive Coverage Panel
        item {
            val off = affinity.offensive
            PokeMetaBentoCard(
                contentPadding = PaddingValues(15.dp),
                borderColor = colors.borderGlow
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Offense",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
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
                            style = MonoStatStyle.copy(fontWeight = FontWeight.Bold),
                            color = colors.electricGreenOnSoft,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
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
                                val (bg, borderCol) = when {
                                    count >= 2 -> colors.legalSoft to colors.legal.copy(alpha = 0.42f)
                                    count == 1 -> colors.surfaceSubtle to colors.hairline
                                    else -> colors.criticalSoft to colors.critical.copy(alpha = 0.42f)
                                }
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = SoftChipShape,
                                    color = bg,
                                    border = BorderStroke(0.9.dp, borderCol)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        PokemonTypeLogo(
                                            type = t,
                                            size = 21.dp,
                                            withBadgeCircle = true
                                        )
                                        Text(
                                            text = t.shortFr,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 8.5.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = colors.textSecondary
                                        )
                                        Text(
                                            text = "${count}×",
                                            style = MonoSmallStyle.copy(fontWeight = FontWeight.ExtraBold),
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
                    text = "DOUBLES-TYPES CLÉS",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    ),
                    color = colors.textSecondary
                )
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    off.dualTypeWalls.forEach { check ->
                        val (accent, pillBg, pillFg) = when {
                            check.bestMultiplier >= 2.0 -> Triple(colors.legal, colors.legalSoft, colors.electricGreenOnSoft)
                            check.bestMultiplier >= 1.0 -> Triple(colors.watch, colors.watchSoft, colors.watch)
                            else -> Triple(colors.critical, colors.criticalSoft, colors.critical)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = check.labelFr,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = PillShape,
                                color = pillBg,
                                border = BorderStroke(0.8.dp, accent.copy(alpha = 0.42f))
                            ) {
                                Text(
                                    text = if (check.bestMultiplier >= 2.0) {
                                        "×${check.bestMultiplier.toInt()} (${check.bestMoveFr})"
                                    } else {
                                        "Max ×${formatMult(check.bestMultiplier)}"
                                    },
                                    style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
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
            .then(
                if (isSelected) Modifier.border(1.dp, colors.mauve.copy(alpha = 0.50f), SoftChipShape)
                else Modifier
            )
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TypeBadge(type = row.attackingType, compact = true, modifier = Modifier.width(58.dp))

        row.multipliersBySlot.forEachIndexed { idx, mult ->
            val note = row.notesBySlot.getOrNull(idx)
            val (cellBg, cellFg, cellBorder) = when {
                mult == 0.0 -> Triple(colors.textPrimary, colors.surfaceCard, Color.Transparent)
                mult <= 0.25 -> Triple(colors.legalSoft, colors.electricGreenOnSoft, colors.legal.copy(alpha = 0.45f))
                mult < 1.0 -> Triple(colors.legalSoft.copy(alpha = 0.65f), colors.electricGreenOnSoft, colors.legal.copy(alpha = 0.25f))
                mult >= 4.0 -> Triple(colors.criticalSoft, colors.critical, colors.critical.copy(alpha = 0.55f))
                mult > 1.0 -> Triple(colors.watchSoft, colors.watch, colors.watch.copy(alpha = 0.40f))
                else -> Triple(Color.Transparent, colors.textMuted, Color.Transparent)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 2.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(cellBg)
                    .then(
                        if (cellBorder != Color.Transparent) {
                            Modifier.border(0.7.dp, cellBorder, RoundedCornerShape(8.dp))
                        } else Modifier
                    )
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (mult == 1.0) "·" else "×${formatMult(mult)}",
                        style = MonoSmallStyle.copy(
                            fontWeight = if (mult != 1.0) FontWeight.ExtraBold else FontWeight.Normal,
                            fontSize = 10.sp
                        ),
                        color = cellFg
                    )
                    if (note != null) {
                        Text(
                            text = note.take(6),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp),
                            color = if (mult == 0.0) colors.surfaceCard else colors.mauve,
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
                style = MonoSmallStyle.copy(fontWeight = FontWeight.ExtraBold),
                color = if (row.isCriticalWeakness) colors.critical else if (row.weakCount >= 2) colors.watch else colors.textSecondary
            )
            Text("/", style = MonoSmallStyle, color = colors.textMuted)
            Text(
                text = "${row.resistCount + row.immuneCount}",
                style = MonoSmallStyle.copy(fontWeight = FontWeight.ExtraBold),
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
        color = colors.surfaceSubtle,
        border = BorderStroke(1.dp, row.attackingType.color.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PokemonTypeLogo(
                    type = row.attackingType,
                    size = 19.dp,
                    withBadgeCircle = true
                )
                Text(
                    text = "Focus ${row.attackingType.nameFr}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = row.attackingType.color
                )
            }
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
