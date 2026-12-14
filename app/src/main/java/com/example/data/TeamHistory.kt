package com.example.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** A restore point contains only the roster and format. It never embeds earlier history. */
data class TeamVersion(
    val label: String,
    val draft: ActiveDraftSnapshot,
    val id: String = UUID.randomUUID().toString(),
    val timestamp: Long = System.currentTimeMillis()
)

internal object TeamHistory {
    const val LIMIT = 5

    fun prepend(version: TeamVersion, previous: List<TeamVersion>): List<TeamVersion> =
        listOf(version) + previous.take(LIMIT - 1)

    fun encode(history: List<TeamVersion>): String = JSONArray().apply {
        for (v in history.take(LIMIT)) {
            put(JSONObject().apply {
                put("id", v.id)
                put("at", v.timestamp)
                put("label", v.label)
                put("draft", JSONObject(TeamStorageRepository.serializeDraftSnapshot(v.draft)))
            })
        }
    }.toString()

    fun decode(ownerId: String, raw: String): List<TeamVersion> {
        val versions = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        return (0 until minOf(versions.length(), LIMIT)).mapNotNull { index ->
            // A damaged version cannot replace a complete team with a partial one.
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
                TeamVersion(obj.getString("label"), draft, obj.getString("id"), obj.getLong("at"))
            }.getOrNull()
        }.distinctBy { it.id }
    }
}
