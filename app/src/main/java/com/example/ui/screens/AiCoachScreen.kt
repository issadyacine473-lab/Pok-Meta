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
import androidx.compose.runtime.saveable.rememberSaveable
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
    var showJsonPayload by rememberSaveable { mutableStateOf(false) }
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
        // 1. Sleek Uber Obsidian AI Coach Deck
        item {
            PokeMetaAiSurfaceCard(contentPadding = PaddingValues(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = Color(0xFFD8B4FE),
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Coach IA",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }

                    Surface(
                        shape = PillShape,
                        color = Color.White.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = state.activeRegulation.shortName,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White.copy(alpha = 0.90f),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                val isLoading = state.aiAuditState is AiAuditState.Loading
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onRunAudit,
                        enabled = !isLoading,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("btn_run_ai_audit"),
                        shape = UberButtonShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color.Black,
                            disabledContainerColor = Color.White.copy(alpha = 0.20f),
                            disabledContentColor = Color.White.copy(alpha = 0.65f)
                        ),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = Color.Black,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Analyse…",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        } else {
                            Icon(
                                Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = colors.mauve,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Analyser l'équipe",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(BentoSubCardShape)
                            .bounceClick(haptic = true) { showJsonPayload = !showJsonPayload },
                        shape = BentoSubCardShape,
                        color = if (showJsonPayload) colors.mauve else Color.White.copy(alpha = 0.12f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.DataObject,
                                contentDescription = "Données JSON",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clip(BentoSubCardShape)
                        .bounceClick(haptic = true, onClick = onOpenAiTeamBuilder)
                        .testTag("btn_open_ai_team_builder_from_coach"),
                    shape = BentoSubCardShape,
                    color = Color.White.copy(alpha = 0.12f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Default.AddCircleOutline,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Générer une équipe",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White
                        )
                    }
                }
            }
        }

        // 2. Optional JSON Payload Inspector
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
                            text = "Données JSON",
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

        // 3. AI Audit Output
        item {
            when (val audit = state.aiAuditState) {
                is AiAuditState.Idle -> Unit

                is AiAuditState.Loading -> {
                    PokeMetaBentoCard(
                        contentPadding = PaddingValues(16.dp),
                        borderColor = colors.mauve.copy(alpha = 0.45f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                color = colors.mauve,
                                strokeWidth = 2.4.dp,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Analyse en cours…",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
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
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.CloudOff, contentDescription = null, tint = colors.critical)
                                Text(
                                    text = "Service indisponible",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.critical
                                )
                            }
                            Text(
                                text = audit.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textPrimary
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
private fun AuditMarkdownCard(
    text: String,
    isStreaming: Boolean
) {
    val colors = PokeMetaTheme.colors
    PokeMetaBentoCard(
        contentPadding = PaddingValues(16.dp)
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
                        text = if (isStreaming) "En cours…" else "Audit",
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
