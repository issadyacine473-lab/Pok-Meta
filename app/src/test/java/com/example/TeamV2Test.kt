package com.example

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import coil.Coil
import coil.ImageLoader
import coil.request.CachePolicy
import com.example.data.DiscoveryCatalog
import com.example.data.RegulationsCatalog
import com.example.data.TeamStorageRepository
import com.example.engine.ThreatAndRecommenderEngine
import com.example.model.*
import com.example.ui.screens.*
import com.example.ui.theme.PokeMetaAppTheme
import com.example.viewmodel.AnalyzerUiState
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xhdpi")
class TeamV2Test {
    @get:Rule val ui = createComposeRule()
    private val source = TeamStorageRepository.defaultChampionsPreset()
    private val members = source.members
    private val saved = source.copy(id = "mine", savedScore = 77, coverUid = members[2].uid, pinned = true)

    @Before fun offline() {
        Coil.setImageLoader(ImageLoader.Builder(ApplicationProvider.getApplicationContext())
            .networkCachePolicy(CachePolicy.DISABLED).build())
    }

    @Test fun coverFollowsIdentityWhenReorderingAndSaving() {
        val reordered = members.moveMember(members[2].uid, 5)
        assertEquals(members[2], reordered.last())
        assertEquals(members.map { it.uid }.toSet(), reordered.map { it.uid }.toSet())
        val raw = TeamStorageRepository.serializeSavedTeamsToJson(listOf(saved.copy(members = reordered)))
        val restored = TeamStorageRepository.deserializeSavedTeamsFromJson(raw).single()
        assertTrue(restored.pinned)
        assertEquals(77, restored.savedScore)
        assertEquals(members[2].uid, restored.cover?.uid)
        assertEquals(members[0], saved.copy(members = members.take(2)).cover)
        assertSame(members, members.moveMember("missing", 2))
        assertSame(members, members.moveMember(members.first().uid, 6))
    }

    @Test fun olderTeamsStayReadableWithoutNewFields() {
        val json = JSONObject(TeamStorageRepository.serializeSavedTeamsToJson(listOf(saved)))
        val entry = json.getJSONArray("teams").getJSONObject(0)
        listOf("score", "pinned", "coverUid").forEach { entry.remove(it) }
        val restored = TeamStorageRepository.deserializeSavedTeamsFromJson(json.toString()).single()
        assertFalse(restored.pinned)
        assertNull(restored.savedScore)
        assertEquals(members.first().uid, restored.cover?.uid)
        assertEquals(members.size, restored.members.size)
    }

    @Test fun onlyOnePersonalTeamIsPinnedAndRemovingPinRestoresRecentOrder() {
        val other = saved.copy(id = "other", pinned = false, lastModifiedEpochMs = saved.lastModifiedEpochMs + 1)
        val library = listOf(other, saved, source)
        assertEquals(saved.id, TeamLibrary(library).personal.first().id)
        assertEquals(other.id, TeamLibrary(library.togglePin(saved.id)).personal.first().id)
        assertEquals(other.id, library.togglePin(other.id).single { it.pinned }.id)
        assertSame(library, library.togglePin(source.id))
    }

    @Test fun extraModelsHaveSixDistinctMembersAndAreNeverSavedByDefault() {
        val library = TeamLibrary(listOf(source))
        assertTrue(library.personal.isEmpty())
        assertTrue(DiscoveryCatalog.extra.all { team ->
            team.isExample && team.members.size == 6 && team.members.distinctBy { it.species.slug }.size == 6
        })
        assertTrue(library.search("Soleil", false, false).isEmpty())
        assertTrue(library.search("Soleil", false, true).any { it.name == "Soleil" })
    }

    private fun currentState() = AnalyzerUiState(
        libraryReady = true, members = members, activeTeamId = saved.id, savedTeams = listOf(saved),
        analysis = ThreatAndRecommenderEngine.runFullAnalysis(members, RegulationsCatalog.currentChampionsRegulation())
    )

    @Test fun localCoachOpensStatsWithoutNeedingCloudServices() {
        var training: TeamMember? = null
        val state = currentState()
        ui.setContent { PokeMetaAppTheme { AiCoachScreen(state, {}, {}, onTrain = { training = it }) } }
        ui.onNodeWithTag("btn_run_ai_audit").assertDoesNotExist()
        ui.onNodeWithTag("coach_TRAIN").performScrollTo().performClick()
        ui.onNodeWithTag("coach_action").performScrollTo().performClick()
        ui.runOnIdle { assertTrue(training in members) }
    }

    @Test fun coverageBreakdownUsesCurrentAnalysis() {
        val state = currentState()
        var type: PokemonType? = null
        ui.setContent { PokeMetaAppTheme { CoverageOverview(state) { type = it } } }
        val first = state.analysis.affinity.rows.maxBy { it.weakCount }.attackingType
        ui.onNodeWithTag("coverage_type_${first.id}").performClick()
        ui.runOnIdle { assertEquals(first, type) }
        ui.onNodeWithTag("coverage_IMMUNE").performClick().assertIsSelected()
        ui.runOnIdle { assertNull(type) }
    }
}
