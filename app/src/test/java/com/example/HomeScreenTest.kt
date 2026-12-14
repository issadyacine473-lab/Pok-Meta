package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import coil.Coil
import coil.ImageLoader
import coil.request.CachePolicy
import com.example.data.TeamStorageRepository
import com.example.model.NavTab
import com.example.model.TeamLibrary
import com.example.ui.components.PokeMetaBottomBar
import com.example.ui.components.PokeMetaHeader
import com.example.ui.screens.TeamAction
import com.example.ui.screens.TeamCard
import com.example.ui.screens.WelcomeHubScreen
import com.example.ui.theme.PokeMetaAppTheme
import com.example.viewmodel.AnalyzerUiState
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xhdpi")
class HomeScreenTest {
    @get:Rule val compose = createComposeRule()

    private val examples = TeamStorageRepository.defaultPreloadedTeams()
    private val recent = examples[0].copy(id = "new", name = "Zénith", lastModifiedEpochMs = 30)
    private val older = examples[1].copy(id = "old", name = "Alpha", lastModifiedEpochMs = 10)
    private val teams = examples + listOf(older, recent)

    @Before fun offline() {
        Coil.setImageLoader(ImageLoader.Builder(ApplicationProvider.getApplicationContext())
            .networkCachePolicy(CachePolicy.DISABLED).build())
    }

    @Test fun examplesAreSeparateAndSearchMatchesSpeciesAndNames() {
        val library = TeamLibrary(teams)
        assertEquals(examples, library.examples)
        assertEquals(listOf(recent, older), library.personal)
        assertEquals(listOf(older, recent), library.search("", byName = true, includeExamples = false))
        assertEquals(listOf(recent), library.search("  draTTAK ", false, false))
        assertEquals(listOf(older), library.search("ALPHA", false, false))
        assertEquals(2, library.search("salamence", false, true).size)
    }

    @Test fun homeShowsSixSlotsAndOpensTheSelectedTeam() {
        var opened = ""
        val state = AnalyzerUiState(libraryReady = true, savedTeams = teams)
        compose.setContent {
            PokeMetaAppTheme {
                Scaffold(
                    topBar = { PokeMetaHeader(state, {}, {}, {}) },
                    bottomBar = { PokeMetaBottomBar(state, {}, {}, {}) }
                ) { padding ->
                    Box(Modifier.padding(padding)) {
                        WelcomeHubScreen(state, TeamLibrary(teams),
                            { action, team -> if (action == TeamAction.OPEN) opened = team.id },
                            {}, {}, {}, {})
                    }
                }
            }
        }
        for (id in listOf("new", "old")) {
            for (slot in 0..5) {
                compose.onNodeWithTag("slot_${id}_$slot", useUnmergedTree = true).assertIsDisplayed()
            }
        }
        compose.onNodeWithTag("team_old").performClick()
        compose.runOnIdle { assertEquals(older.id, opened) }
    }

    @Test @Config(qualifiers = "w320dp-h640dp-xhdpi")
    fun emptyLibraryNeverLabelsAPresetAsPersonal() {
        var create = false
        compose.setContent {
            PokeMetaAppTheme(darkTheme = true) {
                WelcomeHubScreen(AnalyzerUiState(libraryReady = true, savedTeams = examples),
                    TeamLibrary(examples), { _, _ -> }, {}, {}, { create = true }, {})
            }
        }
        compose.onNodeWithTag("team_${examples.first().id}").assertDoesNotExist()
        compose.onNodeWithTag("first_team").assertIsDisplayed().performClick()
        compose.runOnIdle { assertTrue(create) }
    }

    @Test @Config(qualifiers = "w320dp-h640dp-xhdpi")
    fun incompleteTeamKeepsSixSlotsAndMenuDoesNotOpenEditor() {
        val partial = recent.copy(name = "Nom de tournoi très long ".repeat(6), members = recent.members.take(2))
        var selected: TeamAction? = null
        val state = AnalyzerUiState(libraryReady = true, savedTeams = listOf(partial), isDarkTheme = true)
        compose.setContent {
            PokeMetaAppTheme(darkTheme = true) {
                TeamCard(partial, state, featured = true) { action, _ -> selected = action }
            }
        }
        compose.onNodeWithContentDescription("Place 6 libre", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("team_menu_new").performClick()
        compose.runOnIdle { assertNull(selected) }
        compose.onNodeWithText("Partager").performClick()
        compose.runOnIdle { assertEquals(TeamAction.SHARE, selected) }
    }

    @Test fun navigationResumesTheAnalysisAndPreservesAnEditedTeam() {
        var state by mutableStateOf(AnalyzerUiState(
            libraryReady = true, savedTeams = teams, members = recent.members.dropLast(1),
            activeTeamId = recent.id, teamName = recent.name
        ))
        var create = false
        compose.setContent {
            PokeMetaAppTheme {
                PokeMetaBottomBar(state, { state = state.copy(showWelcomeHub = true) },
                    { state = state.navigateTo(it) }, { create = true })
            }
        }
        compose.onNodeWithTag("nav_analysis").performClick()
        compose.runOnIdle {
            assertEquals(NavTab.AFFINITIES, state.activeTab)
            assertFalse(state.showWelcomeHub)
            state = state.navigateTo(NavTab.THREATS)
        }
        for (tag in listOf("nav_tab_ai_coach", "nav_home", "nav_tab_team", "nav_analysis")) {
            compose.onNodeWithTag(tag).performClick().assertIsSelected()
        }
        compose.onNodeWithTag("nav_create").performClick()
        compose.runOnIdle {
            assertTrue(create)
            assertTrue(state.hasUnsavedChanges)
            assertEquals(NavTab.THREATS, state.activeTab)
            assertEquals(recent.members.dropLast(1), state.members)
        }
    }
}
