package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.FlipCameraAndroid
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.SpeedTierEntry
import com.example.engine.TeamRole
import com.example.model.WeatherCondition
import com.example.ui.components.PokeMetaBentoCard
import com.example.ui.components.PokemonSprite
import com.example.ui.theme.*
import com.example.viewmodel.AnalyzerUiState

@Composable
fun SpeedTiersScreen(
    state: AnalyzerUiState,
    onToggleTailwind: () -> Unit,
    onToggleTrickRoom: () -> Unit,
    onOpponentWind: () -> Unit, onTerrain: () -> Unit,
    onSelectWeather: (WeatherCondition) -> Unit
) {
    val colors = PokeMetaTheme.colors
    val speed = state.analysis.speed
    val maxSpeed = (speed.entries.maxOfOrNull { it.effectiveSpeed } ?: 250).coerceAtLeast(150)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("speed_tiers_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Interactive Field Conditions Bento Card
        item {
            PokeMetaBentoCard(contentPadding = PaddingValues(16.dp)) {
                Text(
                    text = "Modificateurs de terrain (Nv. ${state.activeRegulation.defaultLevel})",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    TextButton(onClick=onOpponentWind) { Text("Vent adverse "+if(state.opponentWind)"✓" else "—") }
                    TextButton(onClick=onTerrain) { Text("Champ · "+state.terrain.fr) }
                }
                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Tailwind Pill Toggle
                    val twActive = state.tailwindActive
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(PillShape)
                            .clickable(onClick = onToggleTailwind)
                            .testTag("toggle_tailwind"),
                        shape = PillShape,
                        color = if (twActive) colors.electricGreen else colors.surfaceSubtle
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Air,
                                contentDescription = null,
                                tint = if (twActive) {
                                    if (colors.isDark) Color(0xFF062113) else Color.White
                                } else colors.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Vent Arrière ×2",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (twActive) FontWeight.Bold else FontWeight.SemiBold
                                ),
                                color = if (twActive) {
                                    if (colors.isDark) Color(0xFF062113) else Color.White
                                } else colors.textPrimary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    // Trick Room Pill Toggle (Mauve)
                    val trActive = state.trickRoomActive
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(PillShape)
                            .clickable(onClick = onToggleTrickRoom)
                            .testTag("toggle_trick_room"),
                        shape = PillShape,
                        color = if (trActive) colors.mauve else colors.surfaceSubtle
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.FlipCameraAndroid,
                                contentDescription = null,
                                tint = if (trActive) Color.White else colors.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Distorsion",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (trActive) FontWeight.Bold else FontWeight.SemiBold
                                ),
                                color = if (trActive) Color.White else colors.textPrimary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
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
                        tint = colors.textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    WeatherCondition.entries.forEach { cond ->
                        val sel = state.weather == cond
                        Surface(
                            modifier = Modifier
                                .clip(PillShape)
                                .clickable { onSelectWeather(cond) },
                            shape = PillShape,
                            color = if (sel) colors.electricGreenSoft else colors.surfaceSubtle
                        ) {
                            Text(
                                text = cond.labelFr,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (sel) colors.electricGreenOnSoft else colors.textSecondary,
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
                    text = "Rôles tactiques détectés",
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
                    TeamRole.entries.forEach { role ->
                        val present = role in speed.teamRolesCovered
                        Surface(
                            shape = PillShape,
                            color = if (present) colors.legalSoft else colors.surfaceSubtle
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
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (state.trickRoomActive) {
                        "Échelle vitesse (Distorsion ↑)"
                    } else {
                        "Speed Tiers · ${state.activeRegulation.shortName}"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                Surface(
                    shape = PillShape,
                    color = colors.electricGreenSoft
                ) {
                    Text(
                        text = "Votre équipe",
                        style = MaterialTheme.typography.labelSmall,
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
    val barRatio = (entry.effectiveSpeed.toFloat() / maxSpeed).coerceIn(0.06f, 1f)
    val cardBg = if (entry.isUserTeam) colors.surfaceCard else colors.surfaceCard.copy(alpha = 0.72f)

    PokeMetaBentoCard(
        containerColor = cardBg,
        shape = BentoSubCardShape,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PokemonSprite(
                pokemonId = entry.pokemonId,
                contentDescription = entry.nameFr,
                primaryType = entry.types.first(),
                spriteMode = state.spriteMode,
                shiny = entry.isUserTeam && state.shinyEnabled,
                size = 46.dp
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
                            fontWeight = if (entry.isUserTeam) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (entry.isUserTeam) colors.textPrimary else colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${entry.effectiveSpeed}",
                        style = MonoStatStyle.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold),
                        color = if (entry.isUserTeam) colors.electricGreen else colors.mauve
                    )
                }

                // Smooth pill speed bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(PillShape)
                        .background(colors.surfaceMuted)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(barRatio)
                            .clip(PillShape)
                            .background(
                                if (entry.isUserTeam) colors.electricGreen else colors.mauve.copy(alpha = 0.55f)
                            )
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
