package com.example.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * A restore point contains only the roster and format plus optional Team Evolution metadata
 * (favorite flag, user note, recorded overall score). Never embeds earlier history.
 */
data class TeamVersion(
    val label: String,
    val draft: ActiveDraftSnapshot,
    val id: String = UUID.randomUUID().toString(),
    val timestamp: Long = System.currentTimeMillis(),
    val isFavorite: Boolean = false,
    val note: String = "",
    val overallScore: Int? = null
)

object TeamHistory {
    const val LIMIT = 5
    const val PRO_LIMIT = 30

    /**
     * Prepends a new snapshot while respecting the active tier cap.
     * Existing favorite versions are preserved and older data is NEVER deleted on read.
     */
    fun prepend(
        version: TeamVersion,
        previous: List<TeamVersion>,
        limit: Int = LIMIT
    ): List<TeamVersion> {
        val maxKeep = limit.coerceAtLeast(LIMIT)
        val combined = listOf(version) + previous
        if (combined.size <= maxKeep) return combined
        val favorites = combined.filter { it.isFavorite }
        val nonFavorites = combined.filterNot { it.isFavorite }
        val keptNonFav = nonFavorites.take((maxKeep - favorites.size).coerceAtLeast(1))
        return (favorites + keptNonFav)
            .distinctBy { it.id }
            .sortedByDescending { it.timestamp }
    }

    fun encode(history: List<TeamVersion>, limit: Int = PRO_LIMIT): String = JSONArray().apply {
        val cap = maxOf(limit, history.size.coerceAtMost(PRO_LIMIT))
        for (v in history.take(cap)) {
            put(JSONObject().apply {
                put("id", v.id)
                put("at", v.timestamp)
                put("label", v.label)
                put("favorite", v.isFavorite)
                put("note", v.note)
                v.overallScore?.let { put("score", it) }
                put("draft", JSONObject(TeamStorageRepository.serializeDraftSnapshot(v.draft)))
            })
        }
    }.toString()

    /**
     * Always decodes up to PRO_LIMIT so personal versions saved while Pro are NEVER lost
     * if a subscription expires or toggles back to Free.
     */
    fun decode(ownerId: String, raw: String): List<TeamVersion> {
        val versions = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        return (0 until minOf(versions.length(), PRO_LIMIT)).mapNotNull { index ->
            runCatching {
                val obj = versions.getJSONObject(index)
                val source = obj.getJSONObject("draft")
                val members = source.getJSONArray("members")
                require(members.length() in 0..6)
                val draft = requireNotNull(TeamStorageRepository.deserializeDraftSnapshot(source.toString()))
                require(draft.activeTeamId == ownerId && draft.members.size == members.length())
                require(draft.members.map { it.uid }.distinct().size == members.length())
                require(draft.regulationId.isNotBlank())
                require(!source.has("customRules") || draft.customRules != null)
                val score = if (obj.has("score")) obj.optInt("score", -1).takeIf { it in 0..100 } else null
                TeamVersion(
                    label = obj.getString("label"),
                    draft = draft,
                    id = obj.getString("id"),
                    timestamp = obj.getLong("at"),
                    isFavorite = obj.optBoolean("favorite", false),
                    note = obj.optString("note", ""),
                    overallScore = score
                )
            }.getOrNull()
        }.distinctBy { it.id }
    }
}
