package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiAuditState
import com.example.ui.components.PokeMetaBentoCard
import com.example.ui.components.PokeMetaLogoMark
import com.example.ui.theme.*
import com.example.viewmodel.AnalyzerUiState

@Composable
fun AiCoachScreen(
    state: AnalyzerUiState,
    onRunAudit: () -> Unit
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
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Clean Editorial PokéMeta AI Coach Hero Card (Beige + Mauve + Electric Green)
        item {
            PokeMetaBentoCard(contentPadding = PaddingValues(0.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(BentoCardShape)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    colors.surfaceCard,
                                    colors.mauveSoft.copy(alpha = if (colors.isDark) 0.45f else 0.55f),
                                    colors.electricGreenSoft.copy(alpha = if (colors.isDark) 0.35f else 0.45f)
                                )
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PokeMetaLogoMark(size = 24.dp)
                            Surface(
                                shape = PillShape,
                                color = colors.mauveSoft
                            ) {
                                Text(
                                    text = "Coach Stratégique IA",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.mauveOnSoft,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Surface(
                                shape = PillShape,
                                color = colors.electricGreenSoft
                            ) {
                                Text(
                                    text = state.activeRegulation.shortName,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.electricGreenOnSoft,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Text(
                            text = "Audit stratégique basé sur vos données calculées",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Analyse le rapport déterministe vérifié (affinités, Speed Tiers, Top Menaces) pour proposer des techs Anti-Meta à vérifier et plans de jeu.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
            }
        }

        // 2. Primary Action Button + Deterministic JSON Inspector Toggle
        item {
            val btnContentColor = if (colors.isDark) Color(0xFF062113) else Color.White
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onRunAudit,
                    enabled = state.aiAuditState !is AiAuditState.Loading,
                    shape = PillShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.electricGreen,
                        contentColor = btnContentColor
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("btn_run_ai_audit")
                ) {
                    if (state.aiAuditState is AiAuditState.Loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = btnContentColor,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Analyse tactique en cours…", style = MaterialTheme.typography.labelLarge)
                    } else {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Lancer l'Audit Stratégique IA", style = MaterialTheme.typography.labelLarge)
                    }
                }

                FilledTonalIconButton(
                    onClick = { showJsonPayload = !showJsonPayload },
                    shape = PillShape,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = if (showJsonPayload) colors.mauveSoft else colors.surfaceCard,
                        contentColor = if (showJsonPayload) colors.mauveOnSoft else colors.textSecondary
                    ),
                    modifier = Modifier.size(50.dp)
                ) {
                    Icon(Icons.Default.DataObject, contentDescription = "Voir JSON déterministe")
                }
            }
        }

        // 3. Optional Deterministic JSON Preview
        if (showJsonPayload) {
            item {
                PokeMetaBentoCard(contentPadding = PaddingValues(14.dp)) {
                    Text(
                        text = "Rapport JSON déterministe envoyé au Coach",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.mauve
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = jsonReport,
                        style = MonoSmallStyle.copy(fontSize = 10.sp),
                        color = colors.textSecondary
                    )
                }
            }
        }

        // 4. AI Output State Rendering
        item {
            when (val audit = state.aiAuditState) {
                is AiAuditState.Idle -> {
                    PokeMetaBentoCard(contentPadding = PaddingValues(16.dp)) {
                        Text(
                            text = "Ce que le Coach PokéMeta va auditer",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary
                        )
                        Spacer(Modifier.height(10.dp))
                        AuditBullet("1. Diagnostic des matchups contre Hyper Offense, Balance, Distorsion, Météo & Stall.")
                        AuditBullet("2. Ajustements fins à vérifier en ${state.activeRegulation.shortName} (Téra-Types, attaques surprises, EVs ciblés).")
                        AuditBullet("3. Plans de jeu & leads conseillés contre les 3 menaces critiques détectées par le moteur.")
                    }
                }

                is AiAuditState.Loading -> {
                    PokeMetaBentoCard(contentPadding = PaddingValues(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                color = colors.mauve,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(24.dp)
                            )
                            Column {
                                Text(
                                    text = "Transmission du rapport déterministe…",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = "Préparation des leads, techs Anti-Meta et répartitions légales.",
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
                        color = colors.criticalSoft
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.CloudOff, contentDescription = null, tint = colors.critical)
                                Text(
                                    text = "Coach IA temporairement indisponible",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.critical
                                )
                            }
                            Text(
                                text = audit.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "Tous les onglets déterministes (Affinités, Speed Tiers, Menaces Meta, Remplaçants Avant/Après) restent accessibles hors ligne.",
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
private fun AuditBullet(text: String) {
    val colors = PokeMetaTheme.colors
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = colors.textSecondary,
        modifier = Modifier.padding(vertical = 3.dp)
    )
}

@Composable
private fun AuditMarkdownCard(
    text: String,
    isStreaming: Boolean
) {
    val colors = PokeMetaTheme.colors
    PokeMetaBentoCard(contentPadding = PaddingValues(18.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = PillShape,
                color = if (isStreaming) colors.mauveSoft else colors.electricGreenSoft
            ) {
                Text(
                    text = if (isStreaming) "Audit en cours…" else "Rapport stratégique PokéMeta",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isStreaming) colors.mauveOnSoft else colors.electricGreenOnSoft,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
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
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.mauve
                        )
                    }
                    line.startsWith("- ") || line.startsWith("* ") -> {
                        Text(
                            text = "• " + line.drop(2).replace("**", ""),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary,
                            modifier = Modifier.padding(start = 6.dp)
                        )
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
