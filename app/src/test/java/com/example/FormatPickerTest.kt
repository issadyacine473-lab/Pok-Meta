package com.example

import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.data.RegulationsCatalog
import com.example.ui.components.*
import com.example.ui.theme.PokeMetaAppTheme
import com.example.viewmodel.AnalyzerUiState
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xhdpi")
class FormatPickerTest {
    @get:Rule val ui = createComposeRule()

    @Test fun allFamiliesHaveDistinctEmblemsAndPreserveFormatIds() {
        var state by mutableStateOf(AnalyzerUiState())
        val actions = mutableListOf<String>()
        ui.setContent {
            PokeMetaAppTheme {
                RegulationOptions(state, {}, onSelect = { id ->
                    actions.add(id)
                    state = state.copy(activeRegulation = RegulationsCatalog.findById(id))
                }, onCustom = { actions.add("edit") })
            }
        }
        assertEquals(6, FormatFamily.entries.map { it.logo }.distinct().size)
        for (family in FormatFamily.entries) {
            ui.onNodeWithTag("format_logo_$family", useUnmergedTree = true).assertIsDisplayed()
        }
        for (format in RegulationsCatalog.ALL_PRESETS) {
            val item = ui.onNodeWithTag("format_${format.id}")
            item.assertIsDisplayed().performClick()
            if (!format.isCustom) item.assertIsSelected()
        }
        ui.runOnIdle {
            assertEquals(RegulationsCatalog.ALL_PRESETS.map { if (it.isCustom) "edit" else it.id }, actions)
        }
    }

    @Test @Config(qualifiers = "w320dp-h640dp-xhdpi")
    fun compactRulesAreOptionalAndRefreshDoesNotChangeSelection() {
        var refreshCount = 0
        var state by mutableStateOf(AnalyzerUiState(activeRegulation = RegulationsCatalog.CHAMPIONS_REG_MD_SOLO))
        ui.setContent {
            PokeMetaAppTheme(darkTheme = true) {
                RegulationOptions(state, {
                    refreshCount++
                    state = state.copy(isRefreshingRegulation = true)
                }, { fail("Unexpected selection") }, { fail("Unexpected custom editor") })
            }
        }
        ui.onNodeWithText("Points de stats").assertDoesNotExist()
        ui.onNodeWithTag("format_rules").performClick()
        ui.onNodeWithText("Solo 3v3 · Niv. 50").assertIsDisplayed()
        ui.onNodeWithText("66 SP · 32 par stat").assertIsDisplayed()
        ui.onNodeWithTag("refresh_champions").performScrollTo().performClick().assertIsNotEnabled()
        ui.onNodeWithTag("format_back").performScrollTo().performClick()
        ui.onNodeWithTag("format_champions_reg_md_solo").assertIsSelected()
        ui.onNodeWithTag("format_smogon_natdex").performScrollTo().assertIsDisplayed()
        ui.onNodeWithTag("format_custom").performScrollTo().assertIsDisplayed()
        ui.runOnIdle { assertEquals(1, refreshCount) }
    }

    @Test fun preferencesOnlyChangeTheDefault() {
        var state by mutableStateOf(AnalyzerUiState())
        val current = state.activeRegulation
        ui.setContent {
            PokeMetaAppTheme {
                Preferences(state, { state = state.copy(display = it) }, {}, {}, null)
            }
        }
        ui.onNodeWithTag("format_vgc_reg_g").performScrollTo().performClick().assertIsSelected()
        ui.runOnIdle {
            assertEquals("vgc_reg_g", state.display.defaultFormatId)
            assertEquals(current, state.activeRegulation)
        }
        ui.onNodeWithText("Format en cours").performScrollTo().performClick()
        ui.runOnIdle { assertNull(state.display.defaultFormatId) }
    }
}
