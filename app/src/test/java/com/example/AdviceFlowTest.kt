package com.example

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.test.core.app.ApplicationProvider
import coil.Coil
import coil.ImageLoader
import coil.request.CachePolicy
import com.example.data.TeamStorageRepository
import com.example.model.NavTab
import com.example.ui.theme.PokeMetaAppTheme
import com.example.viewmodel.AnalyzerViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w320dp-h640dp-xhdpi")
class AdviceFlowTest {
    @get:Rule val compose = createComposeRule()

    @Test fun compareCancelConfirmAndRestoreFromTeamTab() {
        Coil.setImageLoader(ImageLoader.Builder(ApplicationProvider.getApplicationContext())
            .networkCachePolicy(CachePolicy.DISABLED).build())
        lateinit var vm: AnalyzerViewModel
        compose.setContent {
            vm = viewModel()
            PokeMetaAppTheme(darkTheme = true) { PokeMetaApp(vm) }
        }
        // Fetch semantics to let Robolectric drain main-thread work posted by DataStore.
        compose.waitUntil(30000) { compose.onAllNodesWithTag("nav_home").fetchSemanticsNodes().isNotEmpty() }
        val example = TeamStorageRepository.defaultChampionsPreset()
        compose.runOnIdle {
            vm.createFromTemplate(example)
            vm.selectTab(NavTab.RECOMMENDATIONS)
        }
        compose.waitUntil(45000) {
            compose.onAllNodesWithTag("recommendations_screen").fetchSemanticsNodes()
            val state = vm.uiState.value
            !state.isAnalyzing && state.analysis.metaReplacements.isNotEmpty()
        }
        val rec = vm.uiState.value.analysis.metaReplacements.first()
        val tag = "compare_${rec.candidateMember.species.slug}"
        compose.onNodeWithTag(tag).performScrollTo().performClick()
        compose.onNodeWithTag("confirm_replacement").assertIsDisplayed().performClick()
        compose.waitUntil(10000) { compose.onAllNodesWithText("Annuler").fetchSemanticsNodes().isNotEmpty() }
        assertEquals(1, vm.uiState.value.history.size)
        val changed = vm.uiState.value.members
        assertNotEquals(example.members, changed)
        compose.onNodeWithText("Annuler").performClick()
        compose.onNodeWithTag("confirm_restore").assertIsDisplayed()
        compose.onNodeWithText("Annuler").performClick()
        compose.runOnIdle { assertEquals(changed, vm.uiState.value.members) }

        compose.onNodeWithTag("nav_tab_team").performClick()
        compose.onNodeWithTag("open_history").performClick()
        val id = vm.uiState.value.history.first().id
        compose.onNodeWithTag("version_$id").performClick()
        compose.onNodeWithTag("confirm_restore").performClick()
        compose.runOnIdle {
            assertEquals(example.members, vm.uiState.value.members)
            assertEquals(changed, vm.uiState.value.history.first().draft.members)
        }
    }
}
