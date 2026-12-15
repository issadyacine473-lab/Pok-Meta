package com.example.data

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private val Context.tournamentDataStore by preferencesDataStore(
    name = "pokemeta_tournaments_v1",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() }
)

enum class RoundOutcome(val labelFr: String, val code: String) {
    WIN("Victoire", "V"),
    LOSS("Défaite", "D"),
    DRAW("Égalité", "N")
}

data class TournamentChecklistItem(
    val id: String = UUID.randomUUID().toString(),
    val labelFr: String,
    val checked: Boolean = false
)

data class TournamentRoundResult(
    val id: String = UUID.randomUUID().toString(),
    val roundNumber: Int,
    val opponentLabel: String,
    val outcome: RoundOutcome,
    val notes: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

data class TournamentDossier(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val eventDateLabel: String,
    val regulationId: String,
    val teamName: String,
    val generalNotes: String = "",
    val matchupPrepNotes: String = "",
    val checklist: List<TournamentChecklistItem> = defaultChecklist(),
    val rounds: List<TournamentRoundResult> = emptyList(),
    val updatedAtEpochMs: Long = System.currentTimeMillis()
) {
    val wins: Int get() = rounds.count { it.outcome == RoundOutcome.WIN }
    val losses: Int get() = rounds.count { it.outcome == RoundOutcome.LOSS }
    val draws: Int get() = rounds.count { it.outcome == RoundOutcome.DRAW }
    val winRatePercent: Int
        get() = if (rounds.isEmpty()) 0 else ((wins * 100.0) / rounds.size).toInt()

    companion object {
        fun defaultChecklist(): List<TournamentChecklistItem> = listOf(
            TournamentChecklistItem(labelFr = "Vérifier la légalité complète dans le format officiel"),
            TournamentChecklistItem(labelFr = "Contrôler les objets uniques (Item Clause) et talents"),
            TournamentChecklistItem(labelFr = "Valider les paliers de vitesse (Vent Arrière / Distorsion)"),
            TournamentChecklistItem(labelFr = "Préparer les leads contre le Top 3 menaces Live Meta"),
            TournamentChecklistItem(labelFr = "Exporter la fiche d'équipe / rapport PDF hors ligne")
        )
    }
}

class TournamentRepository(private val context: Context) {

    private val KEY_DOSSIERS = stringPreferencesKey("dossiers_json_v1")

    suspend fun loadAll(): List<TournamentDossier> {
        val raw = context.tournamentDataStore.data.first()[KEY_DOSSIERS] ?: return emptyList()
        return decodeList(raw)
    }

    suspend fun saveAll(dossiers: List<TournamentDossier>) {
        val raw = encodeList(dossiers)
        context.tournamentDataStore.edit { it[KEY_DOSSIERS] = raw }
    }

    companion object {
        fun encodeDossier(d: TournamentDossier): JSONObject = JSONObject().apply {
            put("id", d.id)
            put("title", d.title)
            put("eventDateLabel", d.eventDateLabel)
            put("regulationId", d.regulationId)
            put("teamName", d.teamName)
            put("generalNotes", d.generalNotes)
            put("matchupPrepNotes", d.matchupPrepNotes)
            put("updatedAtEpochMs", d.updatedAtEpochMs)
            put("checklist", JSONArray().apply {
                d.checklist.forEach { item ->
                    put(JSONObject().apply {
                        put("id", item.id)
                        put("labelFr", item.labelFr)
                        put("checked", item.checked)
                    })
                }
            })
            put("rounds", JSONArray().apply {
                d.rounds.forEach { r ->
                    put(JSONObject().apply {
                        put("id", r.id)
                        put("roundNumber", r.roundNumber)
                        put("opponentLabel", r.opponentLabel)
                        put("outcome", r.outcome.name)
                        put("notes", r.notes)
                        put("timestamp", r.timestamp)
                    })
                }
            })
        }

        fun decodeDossier(obj: JSONObject): TournamentDossier? {
            val id = obj.optString("id").takeIf { it.isNotBlank() } ?: return null
            val title = obj.optString("title").takeIf { it.isNotBlank() } ?: return null
            val checkArr = obj.optJSONArray("checklist")
            val checklist = if (checkArr != null) {
                (0 until checkArr.length()).mapNotNull { i ->
                    val o = checkArr.optJSONObject(i) ?: return@mapNotNull null
                    TournamentChecklistItem(
                        id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                        labelFr = o.optString("labelFr"),
                        checked = o.optBoolean("checked", false)
                    )
                }
            } else TournamentDossier.defaultChecklist()

            val roundsArr = obj.optJSONArray("rounds")
            val rounds = if (roundsArr != null) {
                (0 until roundsArr.length()).mapNotNull { i ->
                    val o = roundsArr.optJSONObject(i) ?: return@mapNotNull null
                    val outcome = runCatching { RoundOutcome.valueOf(o.optString("outcome")) }
                        .getOrDefault(RoundOutcome.WIN)
                    TournamentRoundResult(
                        id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                        roundNumber = o.optInt("roundNumber", i + 1),
                        opponentLabel = o.optString("opponentLabel", "Adversaire"),
                        outcome = outcome,
                        notes = o.optString("notes", ""),
                        timestamp = o.optLong("timestamp", System.currentTimeMillis())
                    )
                }
            } else emptyList()

            return TournamentDossier(
                id = id,
                title = title,
                eventDateLabel = obj.optString("eventDateLabel", ""),
                regulationId = obj.optString("regulationId", RegulationsCatalog.DEFAULT_REGULATION_ID),
                teamName = obj.optString("teamName", ""),
                generalNotes = obj.optString("generalNotes", ""),
                matchupPrepNotes = obj.optString("matchupPrepNotes", ""),
                checklist = checklist,
                rounds = rounds,
                updatedAtEpochMs = obj.optLong("updatedAtEpochMs", System.currentTimeMillis())
            )
        }

        fun encodeList(dossiers: List<TournamentDossier>): String = JSONArray().apply {
            dossiers.forEach { put(encodeDossier(it)) }
        }.toString()

        fun decodeList(raw: String): List<TournamentDossier> {
            val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
            return (0 until arr.length()).mapNotNull { i ->
                arr.optJSONObject(i)?.let(::decodeDossier)
            }
        }
    }
}
