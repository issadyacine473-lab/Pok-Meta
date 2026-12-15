package com.example.data

/**
 * Weighted stat entry sourced strictly from real competitive usage data (Smogon Chaos / Showdown).
 */
data class WeightedMetaItem(
    val name: String,
    val percent: Double
)

/**
 * Sourced counter/check record parsed from Smogon Chaos "Checks and Counters" field.
 */
data class MetaCounterEntry(
    val slug: String,
    val displayName: String,
    val score: Double
)

/**
 * Full per-Pokémon Live Meta intelligence record for a format.
 * Null trendDelta means no previous publication month was available — never invented.
 */
data class LiveMetaPokemonStats(
    val slug: String,
    val displayName: String,
    val usagePercent: Double,
    val previousUsagePercent: Double? = null,
    val topMoves: List<WeightedMetaItem> = emptyList(),
    val topItems: List<WeightedMetaItem> = emptyList(),
    val topAbilities: List<WeightedMetaItem> = emptyList(),
    val topTeammates: List<WeightedMetaItem> = emptyList(),
    val topChecksCounters: List<MetaCounterEntry> = emptyList(),
    val topSpreads: List<WeightedMetaItem> = emptyList()
) {
    val trendDelta: Double?
        get() = previousUsagePercent?.let { ((usagePercent - it) * 10.0).toInt() / 10.0 }
}

/**
 * Versioned historical point for a single published period (e.g. "2026-10", "2026-11").
 */
data class LiveMetaPeriodPoint(
    val periodId: String,
    val labelFr: String,
    val usageBySlug: Map<String, Double>
)

/**
 * Complete validated Live Meta snapshot feeding Discovery, Analyzer, Optimizer, Meta Intelligence & AI Coach.
 */
data class LiveMetaSnapshot(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val formatId: String,
    val smogonKey: String?,
    val sourceLabelFr: String,
    val sourceUrl: String,
    val publicationPeriod: String,
    val publicationDateLabelFr: String,
    val lastSyncedEpochMs: Long,
    val lastSyncedLabelFr: String,
    val isLiveSynced: Boolean,
    val pokemonStats: Map<String, LiveMetaPokemonStats> = emptyMap(),
    val historicalPeriods: List<LiveMetaPeriodPoint> = emptyList()
) {
    val usageOverrides: Map<String, Double>
        get() = pokemonStats.mapValues { it.value.usagePercent }

    companion object {
        const val CURRENT_SCHEMA_VERSION = 2
    }
}
