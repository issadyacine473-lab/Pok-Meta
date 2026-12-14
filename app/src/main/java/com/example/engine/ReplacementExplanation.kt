package com.example.engine

import kotlin.math.abs

/** Match by dataset id, not by rank. A trial can change the ordering of the entire list. */
data class ThreatChange(
    val name: String,
    val before: ThreatSeverity,
    val after: ThreatSeverity,
    val reason: String
) {
    val improved get() = after.ordinal > before.ordinal
}

internal fun compareThreats(
    baseline: Map<String, ThreatAssessment>,
    trial: List<ThreatAssessment>
): List<ThreatChange> = trial.mapNotNull { next ->
    val prev = baseline[next.entry.slug] ?: return@mapNotNull null
    if (prev.severity == next.severity) return@mapNotNull null
    val added = (next.reliableSwitchIns - prev.reliableSwitchIns.toSet()).firstOrNull()
    val removed = (prev.reliableSwitchIns - next.reliableSwitchIns.toSet()).firstOrNull()
    val reason = when {
        next.severity.ordinal > prev.severity.ordinal && added != null ->
            "$added peut entrer en jeu et encaisser les attaques."
        next.severity.ordinal < prev.severity.ordinal && removed != null ->
            "$removed ne peut plus prendre le relais."
        next.outspeedsCount != prev.outspeedsCount ->
            "L’adversaire agit avant ${next.outspeedsCount} de tes Pokémon au lieu de ${prev.outspeedsCount}."
        next.superEffectiveHitsOnTeam != prev.superEffectiveHitsOnTeam ->
            "Les attaques super efficaces touchent ${next.superEffectiveHitsOnTeam} de tes Pokémon au lieu de ${prev.superEffectiveHitsOnTeam}."
        else -> "Danger estimé de ${prev.threatScore} à ${next.threatScore} sur 100."
    }
    ThreatChange(next.species.nameFr, prev.severity, next.severity, reason)
}.sortedByDescending { abs(it.before.ordinal - it.after.ordinal) }

/** Present one benefit and one cost. Never infer a win rate from the usage percentage. */
internal fun replacementSummary(before: TeamScores, after: TeamScores, from: Int, to: Int): String {
    val differences = listOf(
        "en défense" to after.defense - before.defense,
        "en attaque" to after.offense - before.offense,
        "en synergie" to after.synergy - before.synergy
    )
    fun points(label: String, delta: Int): String {
        val count = abs(delta)
        return "tu ${if (delta > 0) "gagnes" else "perds"} $count point${if (count == 1) "" else "s"} $label"
    }
    val gain = differences.maxBy { it.second }.takeIf { it.second > 0 }
    val loss = differences.minBy { it.second }.takeIf { it.second < 0 }
    val threats = "tu passes de $from à $to menace${if (to == 1) "" else "s"} critique${if (to == 1) "" else "s"}"
    val benefit = when {
        to < from -> threats
        gain != null -> points(gain.first, gain.second)
        else -> null
    }
    val cost = when {
        to > from -> threats
        loss != null -> points(loss.first, loss.second)
        else -> null
    }
    val phrase = when {
        benefit != null && cost != null -> "$benefit, mais $cost"
        benefit != null -> benefit
        cost != null -> cost
        else -> "les trois scores et le nombre de menaces critiques restent identiques"
    }
    return phrase.replaceFirstChar { it.uppercase() } + "."
}
