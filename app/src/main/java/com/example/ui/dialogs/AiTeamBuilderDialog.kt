package com.example.ui.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ai.AiTeamGenState
import com.example.ui.components.bounceClick
import com.example.ui.theme.*
import com.example.viewmodel.AnalyzerUiState

@Composable
fun AiTeamBuilderDialog(
    state: AnalyzerUiState,
    initialPrompt: String = "",
    onDismiss: () -> Unit,
    onGenerate: (String) -> Unit
) {
    val colors = PokeMetaTheme.colors
    var promptText by remember(initialPrompt) {
        mutableStateOf(
            initialPrompt.ifBlank { "Crée-moi une équipe pour contrer la meta actuelle" }
        )
    }

    val isLoading = state.aiTeamGenState is AiTeamGenState.Loading

    // Auto-close dialog as soon as Gemini finishes building and loading the team
    LaunchedEffect(state.aiTeamGenState) {
        if (state.aiTeamGenState is AiTeamGenState.Success) {
            onDismiss()
        }
    }

    val suggestions = listOf(
        "Contrer la meta actuelle" to "Crée-moi une équipe pour contrer la meta actuelle",
        "Distorsion (Trick Room)" to "Crée-moi une équipe Distorsion (Trick Room) avec un fort contrôle du terrain",
        "Hyper Offense" to "Crée-moi une équipe Hyper Offense très rapide avec Vent Arrière",
        "Météo Pluie / Soleil" to "Crée-moi une équipe Météo (Pluie ou Soleil) synergique et équilibrée"
    )

    Dialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .wrapContentHeight()
                .shadow(
                    elevation = 20.dp,
                    shape = BentoCardShape,
                    ambientColor = colors.mauve.copy(alpha = 0.45f),
                    spotColor = colors.mauve.copy(alpha = 0.40f)
                ),
            shape = BentoCardShape,
            color = colors.surfaceCard,
            border = BorderStroke(1.2.dp, colors.aiBorder)
        ) {
            Column {
                // Futuristic Cosmic-Violet AI Hero Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    colors.aiSurfaceStart,
                                    colors.aiSurfaceMid,
                                    colors.aiSurfaceEnd
                                )
                            )
                        )
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(Color(0xFFC084FC).copy(alpha = 0.30f), Color.Transparent),
                                center = Offset(size.width * 0.88f, size.height * 0.25f),
                                radius = size.width * 0.50f
                            )
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.08f),
                            radius = size.minDimension * 0.60f,
                            center = Offset(size.width * 0.90f, size.height * 0.25f),
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFFC084FC).copy(alpha = 0.26f),
                                border = BorderStroke(1.dp, Color(0xFFE9D5FF).copy(alpha = 0.45f)),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = Color(0xFFF3E8FF),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "Créateur d'équipe IA",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White
                                )
                                Text(
                                    text = "100 % légal · ${state.activeRegulation.nameFr}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.3.sp
                                    ),
                                    color = Color(0xFF6EE7B7)
                                )
                            }
                        }
                        Surface(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .bounceClick(enabled = !isLoading) { onDismiss() },
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.14f)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Fermer",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Décrivez le type d'équipe souhaité (archétype, Pokémon favori, objectif anti-meta…). L'IA génère les 6 Pokémon complets et lance immédiatement l'analyse.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )

                    // Quick prompt suggestions
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        suggestions.forEach { (label, full) ->
                            val selected = promptText.trim() == full
                            Surface(
                                modifier = Modifier
                                    .clip(PillShape)
                                    .bounceClick(enabled = !isLoading) { promptText = full },
                                shape = PillShape,
                                color = if (selected) colors.mauveSoft else colors.surfaceSubtle,
                                border = BorderStroke(
                                    width = if (selected) 1.2.dp else 0.9.dp,
                                    color = if (selected) colors.mauve else colors.hairline
                                )
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                                    ),
                                    color = if (selected) colors.mauveOnSoft else colors.textSecondary,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = promptText,
                        onValueChange = { promptText = it },
                        enabled = !isLoading,
                        minLines = 3,
                        maxLines = 5,
                        shape = BentoSubCardShape,
                        placeholder = {
                            Text(
                                text = "Ex : Crée-moi une équipe pour contrer la meta actuelle…",
                                color = colors.textMuted
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_team_prompt_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.mauve,
                            unfocusedBorderColor = colors.hairline,
                            focusedContainerColor = colors.surfaceSubtle,
                            unfocusedContainerColor = colors.surfaceSubtle,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary
                        )
                    )

                    // Loading / Error Feedback
                    when (val genState = state.aiTeamGenState) {
                        is AiTeamGenState.Loading -> {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = BentoSubCardShape,
                                color = colors.mauveSoft,
                                border = BorderStroke(1.dp, colors.mauve.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.5.dp,
                                        color = colors.mauve
                                    )
                                    Column {
                                        Text(
                                            text = "Composition IA en cours (${state.activeRegulation.shortName})…",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = colors.mauveOnSoft
                                        )
                                        Text(
                                            text = "Sélection de 6 Pokémon légaux, objets, spreads et attaques.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.mauveOnSoft.copy(alpha = 0.85f)
                                        )
                                    }
                                }
                            }
                        }

                        is AiTeamGenState.Error -> {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = BentoSubCardShape,
                                color = colors.criticalSoft,
                                border = BorderStroke(1.dp, colors.critical.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ErrorOutline,
                                        contentDescription = null,
                                        tint = colors.critical,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = genState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.critical
                                    )
                                }
                            }
                        }

                        else -> Unit
                    }

                    // Futuristic Cosmic-Violet Primary Generate CTA
                    val canGenerate = !isLoading && promptText.isNotBlank()
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .shadow(
                                elevation = if (canGenerate) 10.dp else 0.dp,
                                shape = PillShape,
                                ambientColor = colors.mauve.copy(alpha = 0.45f),
                                spotColor = colors.mauve.copy(alpha = 0.45f)
                            )
                            .clip(PillShape)
                            .background(
                                if (canGenerate) {
                                    Brush.horizontalGradient(
                                        listOf(colors.mauveDeep, colors.mauve, colors.mauveVivid)
                                    )
                                } else {
                                    Brush.horizontalGradient(listOf(colors.surfaceMuted, colors.surfaceMuted))
                                }
                            )
                            .bounceClick(enabled = canGenerate) { onGenerate(promptText) }
                            .testTag("btn_confirm_ai_team_gen"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = Color.White,
                                    strokeWidth = 2.2.dp
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Création en cours…",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            } else {
                                Icon(
                                    Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = if (canGenerate) Color.White else colors.textMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Générer mon équipe",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (canGenerate) Color.White else colors.textMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
