package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
            .testTag("welcome_hub_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Signature Deep-Emerald Esports Hero Banner
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = 14.dp,
                        shape = BentoCardShape,
                        ambientColor = colors.electricGreen.copy(alpha = 0.32f),
                        spotColor = colors.electricGreen.copy(alpha = 0.28f)
                    ),
                shape = BentoCardShape,
                color = Color(0xFF04402E),
                border = BorderStroke(1.2.dp, colors.electricGreenVivid.copy(alpha = 0.45f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF032D22),
                                    Color(0xFF055A42),
                                    Color(0xFF00A862)
                                )
                            )
                        )
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        // Stadium luminous ray
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(Color(0xFF2BFFAA).copy(alpha = 0.26f), Color.Transparent),
                                center = Offset(size.width * 0.90f, size.height * 0.15f),
                                radius = size.width * 0.60f
                            )
                        )
                        // Geometric Pokéball emblem watermark
                        val c = Offset(size.width * 0.88f, size.height * 0.65f)
                        val r = size.height * 0.62f
                        val wm = Color.White.copy(alpha = 0.08f)
                        drawCircle(wm, r, c, style = Stroke(12.dp.toPx()))
                        drawCircle(wm, r * 0.30f, c, style = Stroke(8.dp.toPx()))
                        drawLine(wm, Offset(c.x - r, c.y), Offset(c.x - r * 0.32f, c.y), 8.dp.toPx())
                    }

                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                shape = PillShape,
                                color = Color.Black.copy(alpha = 0.32f),
                                border = BorderStroke(1.dp, Color(0xFF6EE7B7).copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF2BFFAA))
                                    )
                                    Text(
                                        text = buildString {
                                            append(state.activeRegulation.shortName)
                                            if (state.activeRegulation.effectivePeriodFr.isNotBlank()) {
                                                append(" · ${state.activeRegulation.effectivePeriodFr}")
                                            }
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFFD1FAE5),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            if (state.activeRegulation.id.startsWith("champions_")) {
                                Surface(
                                    modifier = Modifier
                                        .clip(PillShape)
                                        .bounceClick(enabled = !state.isRefreshingRegulation) {
                                            onRefreshChampionsRegulation()
                                        },
                                    shape = PillShape,
                                    color = Color.White.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.30f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = "Synchroniser Champions",
                                            tint = Color.White,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = if (state.isRefreshingRegulation) "Sync…" else "MAJ",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = "Construisez une équipe prête pour le tournoi",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White
                        )
                        Text(
                            text = "Affinités 18 types, calculateur 16 rolls, Speed Tiers, Menaces Meta et Coach IA réunis dans un seul studio tactique.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f)
                        )

                        // Compact Pro Capability Strip
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HeroMetricPill("${state.pokedexIndex.size}+", "Formes", Modifier.weight(1f))
                            HeroMetricPill(
                                if (state.activeRegulation.useStatPoints) "66 SP" else "510 EV",
                                "Système",
                                Modifier.weight(1f)
                            )
                            HeroMetricPill(
                                if (state.activeRegulation.allowMega) "Méga ON" else "Téra ON",
                                "Mécanique",
                                Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // 2. Primary Action: Create Team from Scratch (Emerald Pro Card)
        item {
            PokeMetaBentoCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(BentoCardShape)
                    .bounceClick(onClick = onCreateEmptyTeam)
                    .testTag("hub_btn_create_empty"),
                borderColor = colors.electricGreen.copy(alpha = 0.45f),
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .shadow(8.dp, CircleShape, ambientColor = colors.electricGreen.copy(alpha = 0.45f))
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(listOf(colors.electricGreenDeep, colors.electricGreenVivid))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Créer une équipe",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "Créer une équipe de zéro",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "6 emplacements vides + Pokédex EN/FR avec filtres par types officiels.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = colors.electricGreenSoft,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = colors.electricGreenOnSoft,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // 3. Futuristic Violet AI Team Builder Card
        item {
            PokeMetaAiSurfaceCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(BentoCardShape)
                    .bounceClick { onOpenAiTeamBuilder(null) }
                    .testTag("hub_btn_ai_builder"),
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .shadow(10.dp, CircleShape, ambientColor = Color(0xFFC084FC).copy(alpha = 0.60f))
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(listOf(Color(0xFF7C3AED), Color(0xFFC084FC)))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "Générer avec l'IA",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Créer avec l'IA",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Surface(
                                shape = PillShape,
                                color = Color(0xFFC084FC).copy(alpha = 0.25f),
                                border = BorderStroke(0.8.dp, Color(0xFFE9D5FF).copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "STUDIO IA",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.6.sp
                                    ),
                                    color = Color(0xFFF3E8FF),
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "Compose 6 Pokémon 100 % légaux avec objets, SP/EVs et attaques vérifiées.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFE9D5FF).copy(alpha = 0.88f)
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = Color(0xFFE9D5FF),
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(Modifier.height(12.dp))

                val quickPrompts = listOf(
                    "Contrer la meta actuelle" to "Crée-moi une équipe pour contrer la meta actuelle",
                    "Distorsion (Trick Room)" to "Crée-moi une équipe Distorsion (Trick Room) solide et légale",
                    "Hyper Offense rapide" to "Crée-moi une équipe Hyper Offense rapide avec Vent Arrière"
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
                            color = Color.White.copy(alpha = 0.14f),
                            border = BorderStroke(0.9.dp, Color(0xFFE9D5FF).copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = "✦ $chipLabel",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }

        // 4. Compact Poképaste Import Button
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(PillShape)
                    .bounceClick(onClick = onOpenImportPokepaste)
                    .testTag("hub_btn_import_pokepaste"),
                shape = PillShape,
                color = colors.surfaceCard,
                border = BorderStroke(1.1.dp, colors.hairline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.SwapVert,
                        contentDescription = null,
                        tint = colors.electricGreen,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Importer un Poképaste Showdown (EN / FR)",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textPrimary
                    )
                }
            }
        }

        // 5. Preloaded & Saved Teams Gallery (Inspired by Pro Team Cards)
        if (state.savedTeams.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Équipes prêtes à analyser",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Surface(
                        shape = PillShape,
                        color = colors.electricGreenSoft
                    ) {
                        Text(
                            text = "${state.savedTeams.size} sauvegardées",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.electricGreenOnSoft,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            items(state.savedTeams, key = { it.id }) { saved ->
                PreloadedTeamPreviewCard(
                    team = saved,
                    state = state,
                    onClick = { onSelectPreloadedTeam(saved) }
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun HeroMetricPill(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = SoftChipShape,
        color = Color.Black.copy(alpha = 0.24f),
        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.16f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MonoStatStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.ExtraBold),
                color = Color(0xFF6EE7B7),
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                color = Color.White.copy(alpha = 0.78f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PreloadedTeamPreviewCard(
    team: SavedTeam,
    state: AnalyzerUiState,
    onClick: () -> Unit
) {
    val colors = PokeMetaTheme.colors
    val isAntiMeta = team.archetypeTag.equals("ANTI-META", ignoreCase = true)
    val leadType = team.members.firstOrNull()?.activeTypes?.firstOrNull()

    PokeMetaBentoCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(BentoCardShape)
            .bounceClick(onClick = onClick)
            .testTag("hub_preset_${team.id}"),
        borderColor = leadType?.color?.copy(alpha = 0.35f) ?: colors.hairline,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = team.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${team.members.size} Pokémon · ${team.regulationId.replace("_", " ").uppercase()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted
                )
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = PillShape,
                color = if (isAntiMeta) colors.mauve else colors.electricGreen
            ) {
                Text(
                    text = team.archetypeTag,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        if (team.members.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                team.members.take(6).forEach { m ->
                    val tColor = m.activeTypes.first().color
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(
                                        tColor.copy(alpha = if (colors.isDark) 0.34f else 0.24f),
                                        colors.surfaceSubtle
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        PokemonSprite(
                            pokemonId = m.activeSpriteId,
                            contentDescription = m.species.nameFr,
                            primaryType = m.activeTypes.first(),
                            spriteMode = state.spriteMode,
                            shiny = state.shinyEnabled,
                            size = 46.dp
                        )
                    }
                }
            }
        }
    }
}
