package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.model.NavTab
import com.example.model.PokemonType
import com.example.model.TeamMember
import com.example.ui.components.PokemonSprite
import com.example.data.MetaDataset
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
    onOpenAiTeamBuilder: () -> Unit,
    cloudAvailable: Boolean = false,
    onNavigate: (NavTab) -> Unit = {},
    onTrain: (TeamMember) -> Unit = {}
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
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF241842),
                Color(0xFF5633AB), Color(0xFF7956D9))), BentoCardShape).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Default.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(28.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Coach IA", color = Color.White, style = MaterialTheme.typography.headlineMedium)
                        val isProCoach = state.entitlement.hasAccess(com.example.pro.ProModule.AI_COACH_PRO)
                        Text(
                            text = if (isProCoach) {
                                "Pro · Live Meta & Radar · ${state.aiQuotaStatus.usedToday}/${state.aiQuotaStatus.dailyLimit} aujourd'hui"
                            } else {
                                "Quota quotidien : ${state.aiQuotaStatus.usedToday}/${state.aiQuotaStatus.dailyLimit}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                    IconButton(onClick = { showJsonPayload = !showJsonPayload }) {
                        Icon(Icons.Default.DataObject, "Données JSON", tint = Color.White)
                    }
                }
                if (state.members.isNotEmpty()) {
                    Text(state.teamName, style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Row(Modifier.fillMaxWidth().background(Color.White.copy(alpha = .92f), BentoSubCardShape)
                        .padding(vertical = 5.dp)) {
                        repeat(6) { i ->
                            val member = state.members.getOrNull(i)
                            Box(Modifier.weight(1f).height(46.dp), contentAlignment = Alignment.Center) {
                                if (member != null) PokemonSprite(member.activeSpriteId, member.species.nameFr,
                                    member.activeTypes.firstOrNull() ?: PokemonType.NORMAL, state.spriteMode,
                                    member.isShiny || state.shinyEnabled, size = 46.dp, clean = true)
                                else Icon(Icons.Default.Add, "Place libre", tint = Color.DarkGray)
                            }
                        }
                    }
                }
                if (cloudAvailable) {
                    val loading = state.aiAuditState is AiAuditState.Loading || state.aiAuditState is AiAuditState.Streaming
                    Button(onClick = onRunAudit, enabled = !loading && state.members.isNotEmpty() && !state.isAnalyzing,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_run_ai_audit"),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black)) {
                        Text(if (loading) "Analyse en cours…" else "Lancer l’audit IA")
                    }
                    TextButton(onClick = onOpenAiTeamBuilder, modifier = Modifier.fillMaxWidth()
                        .testTag("btn_open_ai_team_builder_from_coach")) { Text("Générer une équipe", color = Color.White) }
                } else {
                    Text("Mode local · L’IA en ligne est indisponible. Les conseils ci-dessous sont calculés sur ton appareil.",
                        style = MaterialTheme.typography.bodyMedium, color = Color.White)
                }
            }
        }
        if (state.members.isEmpty()) {
            item {
                Button(
                    onClick = { onNavigate(NavTab.TEAM) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = UberButtonShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.buttonPrimaryBg,
                        contentColor = colors.buttonPrimaryFg
                    )
                ) {
                    Text("Composer mon équipe")
                }
            }
        } else if (state.isAnalyzing) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text(
                        text = "Calcul de l’analyse déterministe en cours…",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                }
            }
        } else {
            item { LocalAdvice(state, onNavigate, onTrain) }
        }

        // 2. Optional JSON Payload Inspector
        if (showJsonPayload) {
            item {
                PokeMetaBentoCard(
                    contentPadding = PaddingValues(14.dp),
                    borderColor = colors.hairline
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.DataObject,
                            contentDescription = null,
                            tint = colors.textPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Données JSON",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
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
                        borderColor = colors.hairline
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
                            if (cloudAvailable && state.members.isNotEmpty() && !state.isAnalyzing) {
                                TextButton(
                                    onClick = onRunAudit,
                                    modifier = Modifier.testTag("btn_retry_ai_audit")
                                ) {
                                    Text("Réessayer l'audit IA", color = colors.critical, fontWeight = FontWeight.Bold)
                                }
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
                color = colors.surfaceElevated,
                border = BorderStroke(0.8.dp, colors.hairline)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = colors.textPrimary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = if (isStreaming) "En cours…" else "Audit",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary
                    )
                }
            }
            if (isStreaming) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = colors.textPrimary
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
                            color = colors.textPrimary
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
                                color = colors.textPrimary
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

private enum class Question(val label: String, val destination: NavTab) {
    TEAM("Analyser mon équipe", NavTab.AFFINITIES),
    WEAK("Identifier mes faiblesses", NavTab.AFFINITIES),
    ROLES("Améliorer mes synergies", NavTab.SPEED),
    TRAIN("Optimiser mes répartitions", NavTab.TEAM),
    SWAP("Étudier un remplacement", NavTab.RECOMMENDATIONS)
}

@Composable
private fun LocalAdvice(state: AnalyzerUiState, onNavigate: (NavTab) -> Unit, onTrain: (TeamMember) -> Unit) {
    val c = PokeMetaTheme.colors
    val analysis = state.analysis
    val scores = analysis.scores
    var selected by rememberSaveable(state.activeTeamId) { mutableStateOf(Question.TEAM) }
    val member = state.members.find { it.uid == analysis.weakestLinkUid } ?: state.members.first()
    val swap = (analysis.metaReplacements + analysis.antiMetaReplacements)
        .maxByOrNull { it.afterScores.overall - it.beforeScores.overall }
    val response = when (selected) {
        Question.TEAM -> {
            val mainWeakness = analysis.affinity.rows.maxByOrNull { it.weakCount }?.takeIf { it.weakCount > 0 }
            val focus = if (mainWeakness == null) "Aucune faiblesse identifiée." else {
                val backups = mainWeakness.resistCount + mainWeakness.immuneCount
                "${mainWeakness.attackingType.nameFr} · ${mainWeakness.weakCount} sur ${state.members.size} sont vulnérables. " +
                    when (backups) {
                        0 -> "Aucun partenaire ne résiste à ce type."
                        1 -> "Un seul partenaire résiste ou est immunisé."
                        else -> "$backups partenaires résistent ou sont immunisés."
                    }
            }
            "Score de ${scores.overall}/100 · ${analysis.validation.summaryFr}\n\n$focus"
        }
        Question.WEAK -> analysis.affinity.rows.filter { it.weakCount > 0 }
            .sortedByDescending { it.weakCount }.take(3).joinToString("\n\n") { row ->
                val targets = state.members.filterIndexed { index, _ ->
                    (row.multipliersBySlot.getOrNull(index) ?: 0.0) > 1.0
                }.joinToString(", ") { it.species.nameFr }
                "${row.attackingType.nameFr} · $targets"
            }.ifBlank { "Aucune faiblesse identifiée." }
        Question.ROLES -> "Synergie · ${scores.synergy}/100\n${scores.explanations.synergyFr}\n\n" +
            analysis.speed.teamRolesCovered.joinToString(" · ") { it.labelFr }
        Question.TRAIN -> {
            val sp = state.activeRegulation.useStatPoints
            val used = if (sp) member.effectiveSpSpread.total else member.evs.total
            val max = if (sp) state.activeRegulation.maxTotalSp else 510
            val reference = MetaDataset.ALL_META_ENTRIES.firstOrNull { it.slug == member.activeSlug }
            val spread = reference?.evs?.let { if (sp) it.toChampionsSp() else it }
            "${member.species.nameFr} · $used/$max ${if (sp) "SP" else "EV"} utilisés." +
                (spread?.let { "\n\nRépartition de référence (PV / Atk / Déf / Atk Spé / Déf Spé / Vit)\n${it.valuesList().joinToString(" / ")}" }
                    ?: "\nVérifie les statistiques et les points disponibles avant de modifier la répartition.")
        }
        Question.SWAP -> if (swap == null) "Aucun remplacement compatible proposé pour cette composition."
            else "${swap.replaceMemberNameFr} → ${swap.candidateMember.species.nameFr}\n" +
                "Score · ${swap.beforeScores.overall} → ${swap.afterScores.overall}\n\n${swap.rationaleFr}"
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Conseils locaux", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(vertical = 4.dp))
        Column(Modifier.fillMaxWidth().background(c.surfaceCard, BentoCardShape).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(selected.label, Modifier.align(Alignment.End).background(c.surfaceElevated, RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp), style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
            Text(response, style = MaterialTheme.typography.bodyLarge, color = c.textPrimary)
            TextButton(onClick = {
                if (selected == Question.TRAIN) onTrain(member) else onNavigate(selected.destination)
            }, modifier = Modifier.testTag("coach_action")) {
                Text(when (selected) {
                    Question.TRAIN -> "Ajuster les stats"
                    Question.SWAP -> "Comparer les options"
                    Question.ROLES -> "Voir les rôles et vitesses"
                    else -> "Explorer les affinités"
                }, color = c.textPrimary)
            }
        }
        Question.entries.filterNot { it == selected }.forEach { question ->
            Row(Modifier.fillMaxWidth().clip(BentoSubCardShape).background(c.surfaceCard)
                .bounceClick { selected = question }.testTag("coach_${question.name}")
                .heightIn(min = 54.dp).padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(when(question) {
                    Question.TEAM -> Icons.Default.Groups
                    Question.WEAK -> Icons.Default.Shield
                    Question.ROLES -> Icons.Default.Hub
                    Question.TRAIN -> Icons.Default.Tune
                    Question.SWAP -> Icons.Default.SwapHoriz
                }, null, tint = c.textPrimary)
                Text(question.label, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Icon(Icons.Default.ChevronRight, null, tint = c.textSecondary)
            }
        }
    }
}
