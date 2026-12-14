package com.example

import android.content.Context
import android.graphics.drawable.AdaptiveIconDrawable
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.example.data.TeamStorageRepository
import com.example.model.Appearance
import com.example.model.DisplayOptions
import com.example.model.LogoStyle
import com.example.ui.components.CreateOptions
import com.example.ui.components.PokeMetaHeader
import com.example.ui.components.Preferences
import com.example.ui.theme.PokeMetaAppTheme
import com.example.viewmodel.AnalyzerUiState
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w320dp-h640dp-xhdpi")
class BrandTest {
    @get:Rule val ui = createComposeRule()

    @Test fun logoUpdatesHeaderAndHomeActionInBothThemes() {
        var options by mutableStateOf(DisplayOptions())
        var home = false
        ui.setContent {
            PokeMetaAppTheme(options.appearance == Appearance.DARK, options) {
                Column {
                    val state = AnalyzerUiState(display = options)
                    PokeMetaHeader(state, { home = true }, {}, {})
                    Preferences(state, { options = it }, {}, {}, null)
                }
            }
        }
        ui.onNodeWithTag("logo_ORIGINAL").assertIsSelected()
        for (logo in listOf(LogoStyle.LIME, LogoStyle.SEPIA, LogoStyle.ORIGINAL)) {
            ui.onNodeWithTag("logo_${logo.name}").performClick().assertIsSelected()
            ui.onNodeWithTag("crest_${logo.name}", useUnmergedTree = true).assertIsDisplayed()
            ui.onNodeWithTag("toggle_theme").performClick().assertIsSelected()
            ui.onNodeWithTag("logo_${logo.name}").assertIsSelected()
        }
        ui.onNodeWithContentDescription("PokéMeta").performClick()
        ui.runOnIdle { assertTrue(home) }
    }

    @Test fun logoSurvivesReopeningStorageWithOtherPreferencesIntact() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = TeamStorageRepository(context)
        val previous = repo.loadDisplayOptions()
        try {
            LogoStyle.entries.forEach { style ->
                val options = DisplayOptions(Appearance.DARK, false, false, "custom", style)
                repo.saveDisplayOptions(options)
                assertEquals(options, TeamStorageRepository(context).loadDisplayOptions())
            }
        } finally {
            repo.saveDisplayOptions(previous)
        }
    }

    @Test fun adaptiveIconsContainSeparateMonochromeArtwork() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        for (id in listOf(R.mipmap.ic_launcher, R.mipmap.ic_launcher_round)) {
            val icon = context.getDrawable(id) as AdaptiveIconDrawable
            assertNotNull(icon.foreground)
            assertNotNull(icon.monochrome)
        }
    }

    @Test fun creationPanelKeepsOfflineActionsAvailable() {
        val actions = mutableListOf<String>()
        ui.setContent {
            PokeMetaAppTheme {
                CreateOptions({ actions.add("new") }, {}, { actions.add("import") },
                    { actions.add("template") }, null, null, cloudAvailable = false)
            }
        }
        ui.onNodeWithText("Indisponible dans cette version").assertIsDisplayed()
        listOf("Équipe vierge", "Partir d’un modèle", "Importer").forEach {
            ui.onNodeWithText(it).performClick()
        }
        ui.runOnIdle { assertEquals(listOf("new", "template", "import"), actions) }
    }
}
