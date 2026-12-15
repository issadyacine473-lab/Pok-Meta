package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.*
import com.example.engine.*
import com.example.model.*
import com.example.viewmodel.*
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdviceHistoryTest {
    private val demo = TeamStorageRepository.defaultChampionsPreset().copy(id = "first")
    private val rules = RegulationsCatalog.currentChampionsRegulation()
    private val start by lazy {
        AnalyzerUiState(libraryReady = true, activeTeamId = demo.id, teamName = demo.name,
            activeRegulation = rules, savedTeams = listOf(demo), members = demo.members,
            analysis = ThreatAndRecommenderEngine.runFullAnalysis(demo.members, rules))
    }

    @Test fun simulationExplainsBothGainsAndCostsUsingActualRules() {
        val initial = start.analysis
        val candidates = initial.metaReplacements + initial.antiMetaReplacements
        assertTrue(candidates.isNotEmpty())
        for (rec in candidates) {
            val trial = start.withReplacement(rec)
            val computed = ThreatAndRecommenderEngine.runFullAnalysis(trial.members, rules, initial.battleContext)
            assertEquals(computed.scores, rec.afterScores)
            val old = initial.threats.associateBy { it.entry.slug }
            val changed = computed.threats.filter { old.getValue(it.entry.slug).severity != it.severity }
            assertEquals(changed.map { it.species.nameFr }.sorted(), rec.threatChanges.map { it.name }.sorted())
            assertTrue(rec.threatChanges.all { it.before != it.after && it.reason.isNotBlank() })
        }
        val scores = initial.scores.copy(offense = 100, defense = 84)
        val message = replacementSummary(scores, scores.copy(offense = 99, defense = 87), 12, 8)
        assertTrue(message.contains("12 à 8 menaces critiques"))
        assertTrue(message.contains("perds 1 point en attaque"))
        assertFalse(replacementSummary(scores, scores, 3, 3).contains("gagnes"))
        assertTrue(replacementSummary(scores, scores.copy(defense = 88), 1, 2).contains("mais"))
    }

    @Test fun equalCriticalTotalsCanStillChangeIndividualMatchups() {
        val first = start.analysis.threats[0].copy(severity = ThreatSeverity.CRITICAL)
        val second = start.analysis.threats[1].copy(severity = ThreatSeverity.HANDLED)
        val before = listOf(first, second).associateBy { it.entry.slug }
        val changes = compareThreats(before, listOf(second.copy(severity = ThreatSeverity.CRITICAL),
            first.copy(severity = ThreatSeverity.WATCH)))
        assertEquals(first.species.nameFr, changes.single { it.improved }.name)
        assertEquals(second.species.nameFr, changes.single { !it.improved }.name)
    }

    @Test fun undoRestoresEntireTeamAndCanItselfBeUndone() {
        val candidate = start.analysis.metaReplacements.first()
        val changed = start.withReplacement(candidate)
        assertEquals(1, changed.history.size)
        assertEquals(changed.history.first().id, changed.undoVersionId)
        val edited = changed.copy(teamName = "Autre nom", activeRegulation = RegulationsCatalog.VGC_REG_H,
            members = changed.members.reversed().map {
                if (it.uid == candidate.candidateMember.uid) it else it.copy(isLocked = true, nickname = "Autre", item = "")
            })
        val restored = edited.withRestoredVersion(changed.history.first().id, RegulationsCatalog::findById)
        assertEquals(start.draftSnapshot(), restored.draftSnapshot())
        assertFalse(restored.hasUnsavedChanges)
        assertEquals(start.savedTeams, restored.savedTeams)
        assertEquals(2, restored.history.size)
        assertEquals(edited.draftSnapshot(),
            restored.withRestoredVersion(restored.history.first().id, RegulationsCatalog::findById).draftSnapshot())
        assertSame(restored, restored.withRestoredVersion("unknown", RegulationsCatalog::findById))
    }

    @Test fun ignoresStaleLockedAndDuplicateActions() {
        val candidate = start.analysis.metaReplacements.first()
        val locked = start.copy(members = start.members.map { it.copy(isLocked = true) })
        assertSame(locked, locked.withReplacement(candidate))
        val busy = start.copy(isAnalyzing = true)
        assertSame(busy, busy.withReplacement(candidate))
        val changed = start.withReplacement(candidate)
        assertSame(changed, changed.withReplacement(candidate))
        val adjustment = start.analysis.microAdjustments.first()
        val adjusted = start.withAdjustment(adjustment)
        assertEquals(1, adjusted.history.size)
        assertSame(adjusted, adjusted.withAdjustment(adjustment))
        assertSame(locked, locked.withAdjustment(adjustment))
    }

    @Test fun versionsSurviveRepositoryRecreationAndStayIsolated() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = TeamStorageRepository(context)
        val custom = RegulationsCatalog.DEFAULT_CUSTOM.copy(shortName = "Maison", defaultLevel = 75)
        val draft = start.copy(activeRegulation = custom, members = start.members.mapIndexed { i, member ->
            if (i == 0) member.copy(isLocked = true, nickname = "Chef", isShiny = true) else member
        }).draftSnapshot()
        var history = emptyList<TeamVersion>()
        repeat(7) { n -> history = TeamHistory.prepend(TeamVersion("Étape $n", draft), history) }
        assertEquals(5, history.size)
        repo.saveWorkspace(draft, history)
        val other = draft.copy(activeTeamId = "second", activeTeamName = "Autre")
        repo.saveWorkspace(other, listOf(TeamVersion("Autre version", other)))
        val reopened = TeamStorageRepository(context)
        val histories = reopened.loadHistories(setOf("first", "second"))
        assertEquals(listOf("Étape 6", "Étape 5", "Étape 4", "Étape 3", "Étape 2"),
            histories.getValue("first").map { it.label })
        assertEquals(history, histories["first"])
        assertEquals(other, reopened.loadActiveDraft())
        assertEquals(other, histories["second"]?.single()?.draft)
        assertTrue(TeamHistory.decode("second", TeamHistory.encode(history)).isEmpty())
        reopened.saveWorkspace(other, null, deletedId = "first")
        assertEquals(setOf("second"), reopened.loadHistories(setOf("first", "second")).keys)
    }

    @Test fun corruptVersionIsSkippedWithoutReplacingTheRestOfTheRoster() {
        val valid = TeamVersion("Intacte", start.draftSnapshot())
        val bad = TeamVersion("Incomplète", start.draftSnapshot())
        val json = JSONArray(TeamHistory.encode(listOf(bad, valid)))
        json.getJSONObject(0).getJSONObject("draft").getJSONArray("members").put(2, JSONObject())
        assertEquals(listOf(valid), TeamHistory.decode(demo.id, json.toString()))
        assertTrue(TeamHistory.decode(demo.id, "incomplet").isEmpty())
    }

    @Test fun oldDraftAndLibraryOpenWithNoHistory() = runBlocking {
        val storage = TeamStorageRepository(ApplicationProvider.getApplicationContext())
        val draft = start.draftSnapshot()
        storage.saveActiveDraft(draft)
        storage.saveTeams(listOf(demo))
        assertEquals(draft, storage.loadActiveDraft())
        assertEquals(demo, storage.loadSavedTeams().single { it.id == demo.id })
        assertTrue(storage.loadHistories(setOf(demo.id)).isEmpty())
    }

    @Test fun firstSaveAndCopiesDoNotShareHistoryOrChangeExistingTeams() {
        val draft = start.copy(activeTeamId = "").withReplacement(start.analysis.metaReplacements.first())
        val saved = draft.copy(activeTeamId = "saved", histories = draft.historyForSave("saved"))
        assertEquals(setOf("saved"), saved.histories.keys)
        val other = saved.copy(activeTeamId = "new", histories = saved.historyForSave("new"))
        assertEquals("new", other.history.single().draft.activeTeamId)
        assertEquals("saved", other.histories.getValue("saved").single().draft.activeTeamId)
        assertEquals(demo.members, other.history.first().draft.members)
        assertTrue(other.copy(activeTeamId = "third").history.isEmpty())
    }
}
