package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.PokemonType
import com.example.model.SavedTeam
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.AnalyzerUiState

@Composable
fun WelcomeHubScreen(
    state: AnalyzerUiState,
    onCreateEmptyTeam: () -> Unit,
    onOpenAiTeamBuilder: (String?) -> Unit,
    onOpenImportPokepaste: () -> Unit,
    onSelectPreloadedTeam: (SavedTeam) -> Unit,
    onRefreshChampionsRegulation: () -> Unit
) {
    val colors = PokeMetaTheme.colors

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBg)
            .testTag("welcome_hub_screen"),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // 1. Authentic Uber Rider "Where to?" Search Pill + "Suggestions" 4-Tile Grid + Quick Chips + Black Promo Card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Iconic Uber "Where to?" Pill Bar
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(PillShape)
                        .bounceClick(haptic = true) { onOpenAiTeamBuilder(null) }
                        .testTag("hub_btn_ai_builder"),
                    shape = PillShape,
                    color = colors.surfaceMuted
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 16.dp, end = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Générer avec l'IA",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Générer une équipe…",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                letterSpacing = (-0.2).sp
                            ),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(26.dp)
                                .background(colors.hairline)
                        )
                        Surface(
                            shape = PillShape,
                            color = colors.surfaceCard
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = colors.mauve,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "IA",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = colors.textPrimary
                                )
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }

                // Uber "Suggestions" 4-Tile Flat Grid with Signature Top Promo Tags
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    UberSectionHeader(title = "Suggestions")

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        UberSuggestionTile(
                            icon = Icons.Default.Add,
                            label = "Nouvelle",
                            badgeText = null,
                            badgeColor = colors.electricGreen,
                            testTag = "hub_btn_create_empty",
                            modifier = Modifier.weight(1f),
                            onClick = onCreateEmptyTeam
                        )
                        UberSuggestionTile(
                            icon = Icons.Default.AutoAwesome,
                            label = "Générer",
                            badgeText = "IA",
                            badgeColor = colors.mauve,
                            testTag = "hub_btn_ai_shortcut",
                            modifier = Modifier.weight(1f),
                            onClick = { onOpenAiTeamBuilder(null) }
                        )
                        UberSuggestionTile(
                            icon = Icons.Default.SwapVert,
                            label = "Poképaste",
                            badgeText = null,
                            badgeColor = colors.electricGreen,
                            testTag = "hub_btn_import_pokepaste",
                            modifier = Modifier.weight(1f),
                            onClick = onOpenImportPokepaste
                        )
                        UberSuggestionTile(
                            icon = Icons.Default.Refresh,
                            label = if (state.isRefreshingRegulation) "Sync…" else "Règles",
                            badgeText = "Live",
                            badgeColor = colors.electricGreen,
                            testTag = "hub_btn_sync_reg",
                            enabled = !state.isRefreshingRegulation,
                            modifier = Modifier.weight(1f),
                            onClick = onRefreshChampionsRegulation
                        )
                    }
                }

                // Uber Eats Horizontal Quick-Prompt Filter Pills
                val quickPrompts = listOf(
                    "Contrer la meta" to "Crée-moi une équipe pour contrer la meta actuelle",
                    "Distorsion" to "Crée-moi une équipe Distorsion (Trick Room) solide et légale",
                    "Hyper Offense" to "Crée-moi une équipe Hyper Offense rapide avec Vent Arrière"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickPrompts.forEach { (chipLabel, fullPrompt) ->
                        Surface(
                            modifier = Modifier
                                .clip(PillShape)
                                .clickable { onOpenAiTeamBuilder(fullPrompt) },
                            shape = PillShape,
                            color = colors.surfaceMuted
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = colors.mauve,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = chipLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                // Authentic Uber Black Promo Banner Card (Active Regulation Live Status)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(BentoCardShape)
                        .bounceClick(enabled = !state.isRefreshingRegulation, haptic = true) {
                            onRefreshChampionsRegulation()
                        },
                    shape = BentoCardShape,
                    color = if (colors.isDark) colors.surfaceCard else Color(0xFF000000),
                    border = if (colors.isDark) BorderStroke(1.dp, colors.hairline) else null
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(colors.electricGreenVivid)
                                )
                                Text(
                                    text = state.activeRegulation.effectivePeriodFr.ifBlank { "En direct" },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.2.sp
                                    ),
                                    color = colors.electricGreenVivid
                                )
                            }
                            Text(
                                text = state.activeRegulation.nameFr,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp
                                ),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val metaLine = buildString {
                                append(if (state.activeRegulation.useStatPoints) "66 SP" else "510 EV")
                                append(" · ")
                                append(if (state.activeRegulation.allowMega) "Méga" else "Téra")
                                append(" · ")
                                append("${state.pokedexIndex.size}+ formes")
                            }
                            Text(
                                text = metaLine,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            if (state.isRefreshingRegulation) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.Black
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "Synchroniser",
                                    tint = Color.Black,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Full-bleed Uber Eats 8.dp section band
        item { UberSectionDivider() }

        // 5. Saved Teams Feed (Authentic Uber Eats Store-Card Layout)
        if (state.savedTeams.isNotEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)
                ) {
                    UberSectionHeader(
                        title = "Équipes",
                        trailing = {
                            Surface(
                                shape = PillShape,
                                color = colors.surfaceMuted
                            ) {
                                Text(
                                    text = "${state.savedTeams.size}",
                                    style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                                    color = colors.textPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    )
                }
            }

            items(state.savedTeams, key = { it.id }) { saved ->
                UberTeamStoreCard(
                    team = saved,
                    state = state,
                    onClick = { onSelectPreloadedTeam(saved) }
                )
            }
        }
    }
}

/**
 * Iconic Uber Rider "Suggestions" square tile with optional floating top promo badge.
 */
@Composable
private fun UberSuggestionTile(
    icon: ImageVector,
    label: String,
    badgeText: String?,
    badgeColor: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val colors = PokeMetaTheme.colors
    Box(
        modifier = modifier.padding(top = 8.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(BentoCardShape)
                .bounceClick(enabled = enabled, haptic = true, onClick = onClick)
                .testTag(testTag),
            shape = BentoCardShape,
            color = colors.surfaceSubtle
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp, bottom = 12.dp, start = 4.dp, end = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = colors.textPrimary,
                    modifier = Modifier.size(26.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.5.sp
                    ),
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (badgeText != null) {
            Surface(
                modifier = Modifier.offset(y = (-8).dp),
                shape = PillShape,
                color = badgeColor
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp
                    ),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
    }
}

/**
 * Authentic Uber Eats Store Card:
 * Rounded-12dp #F3F3F3 photo showcase with top-left promo/archetype tag,
 * bold 16.sp title left + Uber Eats circular rating-style count badge right, muted subtitle, hairline divider.
 */
@Composable
private fun UberTeamStoreCard(
    team: SavedTeam,
    state: AnalyzerUiState,
    onClick: () -> Unit
) {
    val colors = PokeMetaTheme.colors
    val isAntiMeta = team.archetypeTag.equals("ANTI-META", ignoreCase = true)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("hub_preset_${team.id}"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Uber Eats Store Image Banner Frame
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = BentoCardShape,
            color = colors.surfaceSubtle
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Top-left Uber Eats green/violet pill badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = SoftChipShape,
                        color = if (isAntiMeta) colors.mauve else colors.electricGreen
                    ) {
                        Text(
                            text = team.archetypeTag,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            ),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = team.regulationId.replace("_", " ").uppercase(),
                        style = MonoSmallStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                        color = colors.textMuted
                    )
                }

                if (team.members.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        team.members.take(6).forEach { m ->
                            val primaryType = m.activeTypes.firstOrNull() ?: PokemonType.NORMAL
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.surfaceCard),
                                contentAlignment = Alignment.Center
                            ) {
                                PokemonSprite(
                                    pokemonId = m.activeSpriteId,
                                    contentDescription = m.species.nameFr,
                                    primaryType = primaryType,
                                    spriteMode = state.spriteMode,
                                    shiny = state.shinyEnabled,
                                    size = 44.dp
                                )
                            }
                        }
                    }
                }
            }
        }

        // Uber Eats Store Title + Circular Count/Rating Badge Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = team.name,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    ),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = team.members.take(4).joinToString(" · ") { it.species.nameFr }.ifBlank { "Équipe vide" },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceMuted),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${team.members.size}/6",
                    style = MonoSmallStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
            }
        }

        HorizontalDivider(color = colors.hairline, thickness = 1.dp)
    }
}
