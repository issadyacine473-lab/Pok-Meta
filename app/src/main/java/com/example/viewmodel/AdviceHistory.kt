package com.example.viewmodel

import com.example.ai.AiAuditState
import com.example.data.ActiveDraftSnapshot
import com.example.data.RegulationRuleset
import com.example.data.TeamHistory
import com.example.data.TeamVersion
import com.example.engine.AdjustmentKind
import com.example.engine.MicroAdjustment
import com.example.engine.ReplacementCandidate
import com.example.model.PokemonType
import com.example.model.TeamMember

internal fun AnalyzerUiState.draftSnapshot() = ActiveDraftSnapshot(
    activeTeamId, teamName, activeRegulation.id, members,
    activeRegulation.takeIf { it.id == "custom" }
)

internal fun AnalyzerUiState.historyForSave(targetId: String): Map<String, List<TeamVersion>> {
    val retained = histories - ""
    if (activeTeamId == targetId || history.isEmpty()) return retained
    // Saving a new copy keeps its own independent restore points.
    return retained + (targetId to history.map { it.copy(draft = it.draft.copy(activeTeamId = targetId)) })
}

private fun AnalyzerUiState.recordChange(
    label: String,
    message: String,
    next: AnalyzerUiState
): AnalyzerUiState {
    if (next.draftSnapshot() == draftSnapshot()) return this
    val version = TeamVersion(
        label = label,
        draft = draftSnapshot(),
        overallScore = analysis.scores.overall.takeIf { members.isNotEmpty() }
    )
    val maxLimit = if (entitlement.hasAccess(com.example.pro.ProModule.TEAM_EVOLUTION)) {
        TeamHistory.PRO_LIMIT
    } else {
        TeamHistory.LIMIT
    }
    return next.copy(
        histories = histories + (activeTeamId to TeamHistory.prepend(version, history, maxLimit)),
        undoVersionId = version.id,
        aiAuditState = AiAuditState.Idle,
        snackbarMessage = message
    )
}

internal fun AnalyzerUiState.withReplacement(candidate: ReplacementCandidate): AnalyzerUiState {
    if (isAnalyzing || (candidate !in analysis.metaReplacements && candidate !in analysis.antiMetaReplacements)) return this
    val source = members.singleOrNull { it.uid == candidate.replaceMemberUid && !it.isLocked } ?: return this
    val replacement = candidate.candidateMember
    return recordChange(
        "${source.species.nameFr} → ${replacement.species.nameFr}",
        "${source.species.nameFr} remplacé par ${replacement.species.nameFr}.",
        copy(members = members.map { if (it.uid == source.uid) replacement else it })
    )
}

internal fun AnalyzerUiState.withAdjustment(adj: MicroAdjustment): AnalyzerUiState {
    if (isAnalyzing || adj !in analysis.microAdjustments) return this
    val member = members.singleOrNull { it.uid == adj.memberUid && !it.isLocked } ?: return this
    val updated: TeamMember = when (adj.kind) {
        AdjustmentKind.TERA_TYPE -> member.copy(teraType = PokemonType.fromString(adj.newValue) ?: return this)
        AdjustmentKind.ITEM -> member.copy(item = adj.newValue)
        AdjustmentKind.MOVE -> {
            if (member.moves.any { it.equals(adj.newValue, ignoreCase = true) }) return this
            val moves = member.moves.toMutableList()
            if (moves.size < 4) moves.add(adj.newValue)
            else moves[adj.replaceMoveIndex.coerceIn(moves.indices)] = adj.newValue
            member.copy(moves = moves)
        }
    }
    return recordChange(adj.titleFr, "Ajustement appliqué · ${adj.titleFr}",
        copy(members = members.map { if (it.uid == member.uid) updated else it }))
}

internal fun AnalyzerUiState.withRestoredVersion(
    versionId: String,
    resolve: (String, RegulationRuleset) -> RegulationRuleset
): AnalyzerUiState {
    val version = history.firstOrNull { it.id == versionId && it.draft.activeTeamId == activeTeamId } ?: return this
    val target = version.draft
    return recordChange(
        "Avant la restauration", "Version restaurée dans le brouillon.",
        copy(
            teamName = target.activeTeamName,
            members = target.members,
            activeRegulation = target.customRules ?: resolve(target.regulationId, customRegulation),
            lastAiTeamStrategy = null, lastImportUnresolved = emptyList()
        )
    )
}
