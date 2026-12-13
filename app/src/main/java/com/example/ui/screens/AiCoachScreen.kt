package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiAuditState
import com.example.ui.components.PokeMetaAiSurfaceCard
import com.example.ui.components.PokeMetaBentoCard
import com.example.ui.components.bounceClick
import com.example.ui.theme.*
import com.example.viewmodel.AnalyzerUiState

@Composable
fun AiCoachScreen(
    state: AnalyzerUiState,
    onRunAudit: () -> Unit,
    onOpenAiTeamBuilder: () -> Unit
) {
    val colors = PokeMetaTheme.colors
    var showJsonPayload by remember { mutableStateOf(false) }
    val jsonReport = remember(state.members, state.activeRegulation, state.analysis) {
        state.analysis.toDeterministicJsonReport(state.members)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("ai_coach_screen"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Futuristic Cosmic-Violet AI Coach Flagship Hero Card
        item {
            PokeMetaAiSurfaceCard(contentPadding = PaddingValues(18.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = PillShape,
                        color = Color(0xFFC084FC).copy(alpha = 0.24f),
                        border = BorderStroke(1.dp, Color(0xFFE9D5FF).copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = Color(0xFFF3E8FF),
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "COACH STRATÉGIQUE IA",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.6.sp
                                ),
                                color = Color(0xFFF3E8FF)
                            )
                        }
                    }

                    Surface(
                        shape = PillShape,
                        color = Color(0xFF00DF82).copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, Color(0xFF6EE7B7).copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = state.activeRegulation.shortName,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFFA7F3D0),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text = "Audit tactique sur vos données déterministes",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 26.sp
                    ),
                    color = Color.White
                )

                Spacer(Modifier.height(6.dp))

                Text(
                    text = "Synthétise le rapport chiffré (affinités, Speed Tiers, Top Menaces) pour générer des techs Anti-Meta 100 % légales, répartitions ciblées et plans de leads.",
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                    color = Color(0xFFE9D5FF).copy(alpha = 0.90f)
                )

                Spacer(Modifier.height(14.dp))

                // Primary Luminous Violet Audit CTA + JSON Inspector button
                val isLoading = state.aiAuditState is AiAuditState.Loading
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .shadow(
                                elevation = 12.dp,
                                shape = PillShape,
                                ambientColor = Color(0xFFA855F7).copy(alpha = 0.55f),
                                spotColor = Color(0xFFA855F7).copy(alpha = 0.55f)
                            )
                            .clip(PillShape)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFF7C3AED), Color(0xFFA855F7), Color(0xFFC084FC))
                                )
                            )
                            .bounceClick(enabled = !isLoading, onClick = onRunAudit)
                            .testTag("btn_run_ai_audit"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = Color.White,
                                    strokeWidth = 2.2.dp
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Analyse tactique en cours…",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            } else {
                                Icon(
                                    Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Lancer l'Audit Stratégique IA",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .bounceClick { showJsonPayload = !showJsonPayload },
                        shape = CircleShape,
                        color = if (showJsonPayload) Color(0xFFA855F7).copy(alpha = 0.40f) else Color.White.copy(alpha = 0.14f),
                        border = BorderStroke(
                            1.dp,
                            if (showJsonPayload) Color(0xFFE9D5FF) else Color.White.copy(alpha = 0.28f)
                        )
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.DataObject,
                                contentDescription = "Voir JSON déterministe",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Secondary Futuristic Team Builder CTA
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clip(PillShape)
                        .bounceClick(onClick = onOpenAiTeamBuilder)
                        .testTag("btn_open_ai_team_builder_from_coach"),
                    shape = PillShape,
                    color = Color.White.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, Color(0xFFE9D5FF).copy(alpha = 0.42f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Default.AddCircleOutline,
                            contentDescription = null,
                            tint = Color(0xFFF3E8FF),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Générer une nouvelle équipe (ex : contrer la meta)",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }
            }
        }

        // 2. Optional Deterministic JSON Preview
        if (showJsonPayload) {
            item {
                PokeMetaBentoCard(
                    contentPadding = PaddingValues(14.dp),
                    borderColor = colors.mauve.copy(alpha = 0.45f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.DataObject,
                            contentDescription = null,
                            tint = colors.mauve,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Rapport JSON déterministe envoyé au Coach",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.mauve
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = SoftChipShape,
                        color = colors.surfaceSubtle,
                        border = BorderStroke(0.8.dp, colors.hairline)
                    ) {
                        Text(
                            text = jsonReport,
                            style = MonoSmallStyle.copy(fontSize = 10.sp),
                            color = colors.textSecondary,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }

        // 3. AI Output State Rendering
        item {
            when (val audit = state.aiAuditState) {
                is AiAuditState.Idle -> {
                    PokeMetaBentoCard(
                        contentPadding = PaddingValues(16.dp),
                        borderColor = colors.mauve.copy(alpha = 0.30f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = colors.mauveSoft,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.Psychology,
                                        contentDescription = null,
                                        tint = colors.mauve,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Ce que le Coach PokéMeta va auditer",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            AuditMissionStep(
                                number = "01",
                                text = "Diagnostic complet contre Hyper Offense, Balance, Distorsion, Météo & Stall."
                            )
                            AuditMissionStep(
                                number = "02",
                                text = "Ajustements 100 % légaux en ${state.activeRegulation.shortName} (Téra/Méga, techs surprises, EVs/SP ciblés)."
                            )
                            AuditMissionStep(
                                number = "03",
                                text = "Plans de jeu & leads conseillés contre les 3 menaces critiques détectées par le moteur."
                            )
                        }
                    }
                }

                is AiAuditState.Loading -> {
                    PokeMetaBentoCard(
                        contentPadding = PaddingValues(16.dp),
                        borderColor = colors.mauve.copy(alpha = 0.50f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = colors.mauveSoft,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(
                                        color = colors.mauve,
                                        strokeWidth = 2.6.dp,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Transmission du rapport déterministe…",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = "Calcul des leads, techs Anti-Meta et répartitions légales en cours.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }
                }

                is AiAuditState.Streaming -> {
                    AuditMarkdownCard(text = audit.text, isStreaming = true)
                }

                is AiAuditState.Success -> {
                    AuditMarkdownCard(text = audit.text, isStreaming = false)
                }

                is AiAuditState.Error -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = BentoCardShape,
                        color = colors.criticalSoft,
                        border = BorderStroke(1.dp, colors.critical.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.CloudOff, contentDescription = null, tint = colors.critical)
                                Text(
                                    text = "Coach IA temporairement indisponible",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.critical
                                )
                            }
                            Text(
                                text = audit.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "Tous les onglets déterministes (Affinités, Speed Tiers, Menaces Meta, Remplaçants Avant/Après) restent 100 % fonctionnels hors ligne.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun AuditMissionStep(number: String, text: String) {
    val colors = PokeMetaTheme.colors
    Surface(
        shape = SoftChipShape,
        color = colors.surfaceSubtle,
        border = BorderStroke(0.8.dp, colors.mauve.copy(alpha = 0.20f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = PillShape,
                color = colors.mauveSoft
            ) {
                Text(
                    text = number,
                    style = MonoSmallStyle.copy(fontWeight = FontWeight.ExtraBold),
                    color = colors.mauveOnSoft,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun AuditMarkdownCard(
    text: String,
    isStreaming: Boolean
) {
    val colors = PokeMetaTheme.colors
    PokeMetaBentoCard(
        contentPadding = PaddingValues(16.dp),
        borderColor = if (isStreaming) colors.mauve.copy(alpha = 0.55f) else colors.electricGreen.copy(alpha = 0.45f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = PillShape,
                color = if (isStreaming) colors.mauveSoft else colors.electricGreenSoft,
                border = BorderStroke(
                    0.8.dp,
                    if (isStreaming) colors.mauve.copy(alpha = 0.45f) else colors.electricGreen.copy(alpha = 0.45f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = if (isStreaming) colors.mauveOnSoft else colors.electricGreenOnSoft,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = if (isStreaming) "Audit IA en direct…" else "Rapport stratégique PokéMeta",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isStreaming) colors.mauveOnSoft else colors.electricGreenOnSoft
                    )
                }
            }
            if (isStreaming) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = colors.mauve
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        val lines = remember(text) { text.lines() }
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            lines.forEach { rawLine ->
                val line = rawLine.trim()
                when {
                    line.isEmpty() -> Spacer(Modifier.height(3.dp))
                    line.startsWith("###") || line.startsWith("##") -> {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = line.trimStart('#', ' ').replace("**", ""),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = colors.mauve
                        )
                    }
                    line.startsWith("- ") || line.startsWith("* ") -> {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(start = 4.dp)
                        ) {
                            Text(
                                text = "▸",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.electricGreen
                            )
                            Text(
                                text = line.drop(2).replace("**", ""),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    else -> {
                        Text(
                            text = line.replace("**", ""),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary
                        )
                    }
                }
            }
        }
    }
}
