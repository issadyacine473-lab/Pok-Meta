package com.example.ui.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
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
    val focusManager = LocalFocusManager.current
    var promptText by remember(initialPrompt) {
        mutableStateOf(
            initialPrompt.ifBlank { "Crée-moi une équipe pour contrer la meta actuelle" }
        )
    }

    val isLoading = state.aiTeamGenState is AiTeamGenState.Loading

    LaunchedEffect(state.aiTeamGenState) {
        if (state.aiTeamGenState is AiTeamGenState.Success) {
            onDismiss()
        }
    }

    val suggestions = listOf(
        "Contrer la meta" to "Crée-moi une équipe pour contrer la meta actuelle",
        "Distorsion" to "Crée-moi une équipe Distorsion (Trick Room) avec un fort contrôle du terrain",
        "Hyper Offense" to "Crée-moi une équipe Hyper Offense très rapide avec Vent Arrière",
        "Pluie / Soleil" to "Crée-moi une équipe Météo (Pluie ou Soleil) synergique et équilibrée"
    )

    Dialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .padding(horizontal = 14.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .wrapContentHeight(),
                shape = BentoCardShape,
                color = colors.canvasBg,
                border = BorderStroke(1.dp, colors.hairline)
            ) {
                Column {
                    // Sleek Uber Black Header
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (colors.isDark) colors.surfaceCard else Color(0xFF000000))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 18.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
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
                                    color = colors.mauve,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "Générateur IA",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 20.sp
                                        ),
                                        color = Color.White
                                    )
                                    Text(
                                        text = state.activeRegulation.nameFr,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.electricGreenVivid
                                    )
                                }
                            }
                            IconButton(
                                onClick = { if (!isLoading) onDismiss() },
                                enabled = !isLoading,
                                modifier = Modifier.testTag("btn_close_ai_team_builder")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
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
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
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
                                    color = if (selected) colors.buttonPrimaryBg else colors.surfaceMuted
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                                        ),
                                        color = if (selected) colors.buttonPrimaryFg else colors.textPrimary,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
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
                                focusedBorderColor = colors.textPrimary,
                                unfocusedBorderColor = Color.Transparent,
                                focusedContainerColor = colors.surfaceMuted,
                                unfocusedContainerColor = colors.surfaceMuted,
                                focusedTextColor = colors.textPrimary,
                                unfocusedTextColor = colors.textPrimary
                            )
                        )

                        if (state.hasUnsavedChanges && state.members.isNotEmpty() && !isLoading) {
                            Text(
                                text = "L'équipe générée ouvrira un nouveau brouillon. L'équipe actuelle est conservée dans l'historique.",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }

                        when (val genState = state.aiTeamGenState) {
                            is AiTeamGenState.Loading -> {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = BentoSubCardShape,
                                    color = colors.surfaceSubtle
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.2.dp,
                                            color = colors.mauve
                                        )
                                        Text(
                                            text = "Génération et validation (${state.activeRegulation.shortName})…",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.textPrimary
                                        )
                                    }
                                }
                            }

                            is AiTeamGenState.Error -> {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = BentoSubCardShape,
                                    color = colors.criticalSoft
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

                        val canGenerate = !isLoading && promptText.isNotBlank()
                        Button(
                            onClick = {
                                focusManager.clearFocus()
                                onGenerate(promptText)
                            },
                            enabled = canGenerate,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("btn_confirm_ai_team_gen"),
                            shape = UberButtonShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.buttonPrimaryBg,
                                contentColor = colors.buttonPrimaryFg,
                                disabledContainerColor = colors.surfaceMuted,
                                disabledContentColor = colors.textMuted
                            ),
                            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp)
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = colors.buttonPrimaryFg,
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Création…",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            } else {
                                Icon(
                                    Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Générer l'équipe",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
