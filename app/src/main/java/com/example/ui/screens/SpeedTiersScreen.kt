package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.FlipCameraAndroid
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.sp
import com.example.engine.SpeedTierEntry
import com.example.engine.TeamRole
import com.example.model.PokemonType
import com.example.model.TerrainCondition
import com.example.model.WeatherCondition
import com.example.ui.components.PokeMetaBentoCard
import com.example.ui.components.PokemonSprite
import com.example.ui.components.bounceClick
import com.example.ui.theme.*
import com.example.viewmodel.AnalyzerUiState

@Composable
fun SpeedTiersScreen(
    state: AnalyzerUiState,
    onToggleTailwind: () -> Unit,
    onToggleOpponentTailwind: () -> Unit,
    onToggleTrickRoom: () -> Unit,
    onSelectWeather: (WeatherCondition) -> Unit,
    onSelectTerrain: (TerrainCondition) -> Unit
) {
    val colors = PokeMetaTheme.colors
    val speed = state.analysis.speed
    val maxSpeed = (speed.entries.maxOfOrNull { it.effectiveSpeed } ?: 250).coerceAtLeast(150)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("speed_tiers_screen"),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (state.members.isEmpty()) {
            emptyAnalysis()
            return@LazyColumn
        }
        if (state.isAnalyzing && state.analysis.speed.rolesByMemberUid.keys != state.members.map { it.uid }.toSet()) {
            analysisLoadingCard("Calcul des vitesses et des rôles tactiques…")
            return@LazyColumn
        }
        item("speed_order") { SpeedOverview(state) }
        // 1. Interactive Field Conditions Esports Deck
        item {
            PokeMetaBentoCard(
                contentPadding = PaddingValues(15.dp),
                borderColor = colors.borderGlow
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Terrain",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = colors.textPrimary
                    )
                    Surface(
                        shape = PillShape,
                        color = colors.electricGreenSoft,
                        border = BorderStroke(0.8.dp, colors.electricGreen.copy(alpha = 0.40f))
                    ) {
                        Text(
                            text = "Nv. ${state.activeRegulation.defaultLevel}",
                            style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                            color = colors.electricGreenOnSoft,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val twActive = state.tailwindActive
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(UberButtonShape)
                            .bounceClick(onClick = onToggleTailwind)
                            .testTag("toggle_tailwind"),
                        shape = UberButtonShape,
                        color = if (twActive) colors.buttonPrimaryBg else colors.surfaceMuted
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Air,
                                contentDescription = null,
                                tint = if (twActive) colors.buttonPrimaryFg else colors.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Vent Arrière ×2",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (twActive) FontWeight.Bold else FontWeight.SemiBold
                                ),
                                color = if (twActive) colors.buttonPrimaryFg else colors.textPrimary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    val trActive = state.trickRoomActive
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(UberButtonShape)
                            .bounceClick(onClick = onToggleTrickRoom)
                            .testTag("toggle_trick_room"),
                        shape = UberButtonShape,
                        color = if (trActive) colors.buttonPrimaryBg else colors.surfaceMuted
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.FlipCameraAndroid,
                                contentDescription = null,
                                tint = if (trActive) colors.buttonPrimaryFg else colors.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Distorsion",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (trActive) FontWeight.Bold else FontWeight.SemiBold
                                ),
                                color = if (trActive) colors.buttonPrimaryFg else colors.textPrimary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                // Opponent Tailwind toggle pill
                val oppTw = state.opponentTailwindActive
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(PillShape)
                        .bounceClick(onClick = onToggleOpponentTailwind)
                        .testTag("toggle_opponent_tailwind"),
                    shape = PillShape,
                    color = if (oppTw) colors.watchSoft else colors.surfaceSubtle,
                    border = BorderStroke(
                        width = if (oppTw) 1.2.dp else 0.9.dp,
                        color = if (oppTw) colors.watch else colors.hairline
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Air,
                            contentDescription = null,
                            tint = if (oppTw) colors.watch else colors.textSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (oppTw) "Vent Arrière adverse · ×2" else "Vent Arrière adverse",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (oppTw) FontWeight.ExtraBold else FontWeight.SemiBold
                            ),
                            color = if (oppTw) colors.watch else colors.textSecondary
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.WbSunny,
                        contentDescription = "Météo",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    WeatherCondition.entries.forEach { cond ->
                        val sel = state.weather == cond
                        Surface(
                            modifier = Modifier
                                .clip(PillShape)
                                .bounceClick { onSelectWeather(cond) },
                            shape = PillShape,
                            color = if (sel) colors.buttonPrimaryBg else colors.surfaceMuted
                        ) {
                            Text(
                                text = cond.labelFr,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (sel) colors.buttonPrimaryFg else colors.textPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(9.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Grass,
                        contentDescription = "Champ",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    TerrainCondition.entries.forEach { terr ->
                        val sel = state.terrain == terr
                        Surface(
                            modifier = Modifier
                                .clip(PillShape)
                                .bounceClick { onSelectTerrain(terr) },
                            shape = PillShape,
                            color = if (sel) colors.buttonPrimaryBg else colors.surfaceMuted
                        ) {
                            Text(
                                text = terr.labelFr,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (sel) colors.buttonPrimaryFg else colors.textPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }

        // 2. Detected Team Roles Coverage
        item {
            PokeMetaBentoCard(contentPadding = PaddingValues(14.dp)) {
                Text(
                    text = "RÔLES",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.6.sp
                    ),
                    color = colors.mauve
                )
                Spacer(Modifier.height(9.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    TeamRole.entries.forEach { role ->
                        val present = role in speed.teamRolesCovered
                        Surface(
                            shape = PillShape,
                            color = if (present) colors.legalSoft else colors.surfaceSubtle,
                            border = BorderStroke(
                                0.8.dp,
                                if (present) colors.legal.copy(alpha = 0.45f) else colors.hairline
                            )
                        ) {
                            Text(
                                text = (if (present) "✓ " else "— ") + role.labelFr,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (present) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (present) colors.electricGreenOnSoft else colors.textMuted,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // 3. Speed Ladder Title
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (state.trickRoomActive) {
                        "Échelle vitesse (Distorsion ↑)"
                    } else {
                        "Speed Tiers · ${state.activeRegulation.shortName}"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    modifier = Modifier.weight(1f), color = colors.textPrimary
                )
                Surface(
                    shape = PillShape,
                    color = colors.electricGreenSoft
                ) {
                    Text(
                        text = "Votre équipe",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.electricGreenOnSoft,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // 4. Unified Speed Ladder Rows
        items(speed.entries, key = { it.id }) { entry ->
            SpeedLadderRow(
                entry = entry,
                maxSpeed = maxSpeed,
                state = state
            )
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun SpeedLadderRow(
    entry: SpeedTierEntry,
    maxSpeed: Int,
    state: AnalyzerUiState
) {
    val colors = PokeMetaTheme.colors
    val primaryType = entry.types.firstOrNull() ?: PokemonType.NORMAL
    val targetRatio = (entry.effectiveSpeed.toFloat() / maxSpeed).coerceIn(0.06f, 1f)
    val animatedRatio by animateFloatAsState(
        targetValue = targetRatio,
        animationSpec = if (state.display.animations) spring(stiffness = Spring.StiffnessLow) else androidx.compose.animation.core.snap(),
        label = "speedBarRatio"
    )
    val cardBg = if (entry.isUserTeam) colors.electricGreenSoft.copy(alpha = if (colors.isDark) 0.55f else 0.45f) else colors.surfaceCard
    val cardBorder = if (entry.isUserTeam) colors.electricGreen.copy(alpha = 0.45f) else colors.hairline

    PokeMetaBentoCard(
        containerColor = cardBg,
        borderColor = cardBorder,
        shape = BentoSubCardShape,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            PokemonSprite(
                pokemonId = entry.pokemonId,
                contentDescription = entry.nameFr,
                primaryType = primaryType,
                spriteMode = state.spriteMode,
                shiny = entry.isUserTeam && state.shinyEnabled,
                size = 50.dp
            )

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = entry.nameFr,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = if (entry.isUserTeam) FontWeight.Bold else FontWeight.SemiBold
                        ),
                        color = if (entry.isUserTeam) colors.textPrimary else colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(6.dp))
                    Surface(
                        shape = PillShape,
                        color = if (entry.isUserTeam) colors.electricGreen else colors.surfaceSubtle
                    ) {
                        Text(
                            text = "${entry.effectiveSpeed}",
                            style = MonoStatStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                            color = if (entry.isUserTeam) Color.White else colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(PillShape)
                        .background(colors.surfaceMuted)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(animatedRatio)
                            .clip(PillShape)
                            .background(if (entry.isUserTeam) colors.electricGreen else colors.textMuted)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Base ${entry.baseSpeed} · ${entry.subtitleFr}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (entry.modifierTags.isNotEmpty()) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = entry.modifierTags.joinToString(" · "),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (entry.isUserTeam) colors.electricGreen else colors.mauve,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
