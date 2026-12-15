package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.example.ai.AiCoachService
import com.example.ai.AiTeamValidator
import com.example.ai.GeneratedMemberBlueprint
import com.example.ai.GeneratedTeamBlueprint
import com.example.data.PokemonDatabase
import com.example.data.RegulationsCatalog
import com.example.data.TeamStorageRepository
import com.example.engine.ThreatAndRecommenderEngine
import com.example.model.BaseStats
import com.example.model.PokemonSpecies
import com.example.model.TeamMember
import com.example.ui.screens.AffinitiesScreen
import com.example.ui.screens.RecommendationsScreen
import com.example.ui.screens.SpeedTiersScreen
import com.example.ui.screens.ThreatsScreen
import com.example.ui.theme.PokeMetaAppTheme
import com.example.utils.SpriteResolver
import com.example.viewmodel.AnalyzerUiState
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.UnknownHostException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h740dp-xhdpi")
class AnalysisLoadingAndAiSyncTest {

    @get:Rule
    val compose = createComposeRule()

    private fun loadingStateWithPreset(): AnalyzerUiState {
        val preset = TeamStorageRepository.defaultChampionsPreset()
        return AnalyzerUiState(
            libraryReady = true,
            teamName = preset.name,
            members = preset.members,
            activeRegulation = RegulationsCatalog.CHAMPIONS_REG_MD,
            isAnalyzing = true,
            // Deliberately stale empty analysis while isAnalyzing == true
            analysis = ThreatAndRecommenderEngine.runFullAnalysis(
                emptyList(),
                RegulationsCatalog.CHAMPIONS_REG_MD
            )
        )
    }

    @Test
    fun analysisTabs_renderLoadingCardWhileAnalyzingInsteadOfBlankScreen() {
        val state = loadingStateWithPreset()

        compose.setContent {
            PokeMetaAppTheme {
                AffinitiesScreen(
                    state = state,
                    onSelectType = {},
                    onToggleTera = {},
                    onToggleMega = {}
                )
            }
        }
        compose.onNodeWithTag("affinities_screen").assertIsDisplayed()
        compose.onNodeWithTag("analysis_loading_card").assertIsDisplayed()
        compose.onNodeWithText("Analyse de l’équipe en cours…").assertIsDisplayed()
    }

    @Test
    fun speedTiersAndThreatsAndRecommendations_renderLoadingCardWhileAnalyzing() {
        val state = loadingStateWithPreset()

        compose.setContent {
            PokeMetaAppTheme {
                SpeedTiersScreen(
                    state = state,
                    onToggleTailwind = {},
                    onToggleOpponentTailwind = {},
                    onToggleTrickRoom = {},
                    onSelectWeather = {},
                    onSelectTerrain = {}
                )
            }
        }
        compose.onNodeWithTag("speed_tiers_screen").assertIsDisplayed()
        compose.onNodeWithTag("analysis_loading_card").assertIsDisplayed()
    }

    @Test
    fun threatsScreen_rendersLoadingCardWhileAnalyzing() {
        val state = loadingStateWithPreset()
        compose.setContent {
            PokeMetaAppTheme {
                ThreatsScreen(state = state, onRefreshMetaStats = {})
            }
        }
        compose.onNodeWithTag("threats_screen").assertIsDisplayed()
        compose.onNodeWithTag("analysis_loading_card").assertIsDisplayed()
    }

    @Test
    fun recommendationsScreen_rendersLoadingCardWhileAnalyzingAndHandlesEmptyTypes() {
        val emptyTypeSpecies = PokemonSpecies(
            id = 0,
            slug = "custom-mon",
            showdownName = "Custom-Mon",
            nameEn = "Custom Mon",
            nameFr = "Pokémon Test",
            types = emptyList(),
            baseStats = BaseStats(80, 80, 80, 80, 80, 80),
            abilities = listOf("Levitate"),
            notableMoves = listOf("Protect")
        )
        val member = TeamMember(
            species = emptyTypeSpecies,
            ability = "Levitate",
            moves = listOf("Protect")
        )
        val state = AnalyzerUiState(
            libraryReady = true,
            teamName = "Test",
            members = listOf(member),
            isAnalyzing = true,
            analysis = ThreatAndRecommenderEngine.runFullAnalysis(
                emptyList(),
                RegulationsCatalog.CHAMPIONS_REG_MD
            )
        )

        compose.setContent {
            PokeMetaAppTheme {
                RecommendationsScreen(
                    state = state,
                    onApplyMicroAdjustment = {},
                    onApplyReplacement = {}
                )
            }
        }
        compose.onNodeWithTag("recommendations_screen").assertIsDisplayed()
        compose.onNodeWithTag("analysis_loading_card").assertIsDisplayed()
    }

    @Test
    fun spriteResolver_returnsEmptyUrlsForNonPositiveId() {
        assertTrue(
            SpriteResolver.resolvePokemonUrls(0, com.example.model.SpriteMode.OFFICIAL_ARTWORK, false).isEmpty()
        )
        assertTrue(
            SpriteResolver.resolvePokemonUrls(-5, com.example.model.SpriteMode.HD_2D, true).isEmpty()
        )
        assertTrue(
            SpriteResolver.resolvePokemonUrls(149, com.example.model.SpriteMode.OFFICIAL_ARTWORK, false).isNotEmpty()
        )
    }

    @Test
    fun normalizeItemToEn_stripsNoneAndAucunSoItemClauseDoesNotTrigger() = runBlocking {
        assertEquals("", PokemonDatabase.normalizeItemToEn("None"))
        assertEquals("", PokemonDatabase.normalizeItemToEn("Aucun"))
        assertEquals("", PokemonDatabase.normalizeItemToEn("Sans objet"))

        val blueprint = GeneratedTeamBlueprint(
            teamName = "Test",
            strategySummary = "Test",
            members = listOf("salamence", "latias", "incineroar", "gardevoir", "gengar", "scizor").map { slug ->
                val sp = requireNotNull(PokemonDatabase.findBySlugOrName(slug))
                GeneratedMemberBlueprint(
                    speciesSlug = slug,
                    item = "None",
                    ability = sp.abilities.first(),
                    teraType = sp.types.first().nameEn,
                    nature = "Timid",
                    evHp = 2,
                    evAtk = 0,
                    evDef = 0,
                    evSpa = 32,
                    evSpd = 0,
                    evSpe = 32,
                    moves = sp.notableMoves.take(4)
                )
            }
        )
        val result = AiTeamValidator.validateBlueprint(
            blueprint = blueprint,
            regulation = RegulationsCatalog.CHAMPIONS_REG_MD,
            speciesResolver = { PokemonDatabase.findBySlugOrName(it) }
        )
        assertTrue("Expected valid team without false Item Clause error: ${result.rejectionReasonsFr}", result.isAccepted)
    }

    @Test
    fun aiCoachService_stripsMarkdownFencesAndFormatsErrorsInFrench() {
        val fenced = """
            ```json
            {
              "teamName": "Soleil Tactique",
              "strategySummary": "Plan agressif.",
              "members": [
                {
                  "speciesSlug": "charizard",
                  "item": "Charizardite Y",
                  "ability": "Blaze",
                  "teraType": "Fire",
                  "nature": "Timid",
                  "evHp": 2,
                  "evAtk": 0,
                  "evDef": 0,
                  "evSpa": 32,
                  "evSpd": 0,
                  "evSpe": 32,
                  "moves": ["Heat Wave", "Solar Beam", "Air Slash", "Protect"]
                }
              ]
            }
            ```
        """.trimIndent()
        val parsed = AiCoachService().parseTeamBlueprintJson(fenced)
        assertEquals("Soleil Tactique", parsed.teamName)
        assertEquals(1, parsed.members.size)
        assertEquals("charizard", parsed.members.first().speciesSlug)

        val appCheckMsg = AiCoachService.formatAiErrorFr(
            IllegalStateException("HTTP 403 App Check token invalid"),
            isTeamGeneration = false
        )
        assertTrue(appCheckMsg.contains("App Check", ignoreCase = true))

        val networkMsg = AiCoachService.formatAiErrorFr(
            UnknownHostException("firebase.googleapis.com"),
            isTeamGeneration = true
        )
        assertTrue(networkMsg.contains("réseau", ignoreCase = true))

        val quotaMsg = AiCoachService.formatAiErrorFr(
            IllegalStateException("HTTP 429 RESOURCE_EXHAUSTED quota exceeded"),
            isTeamGeneration = false
        )
        assertTrue(quotaMsg.contains("requêtes", ignoreCase = true))
    }

    @Test
    fun threatAndRecommenderEngine_completesFullVgcTeamAnalysisQuicklyWithValidResults() {
        val preset = TeamStorageRepository.defaultChampionsPreset()
        // Warm up catalogs before measuring steady-state analysis latency
        val warmup = ThreatAndRecommenderEngine.runFullAnalysis(
            preset.members,
            RegulationsCatalog.VGC_REG_I
        )
        assertTrue(warmup.threats.isNotEmpty())

        val startNs = System.nanoTime()
        val result = ThreatAndRecommenderEngine.runFullAnalysis(
            preset.members,
            RegulationsCatalog.VGC_REG_I
        )
        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L

        assertTrue("Expected full VGC Reg I analysis < 1500ms, took ${elapsedMs}ms", elapsedMs < 1500L)
        assertTrue(result.scores.overall in 1..100)
        assertTrue(result.threats.isNotEmpty())
        assertTrue(result.speed.entries.isNotEmpty())
        assertTrue(result.metaReplacements.isNotEmpty() || result.antiMetaReplacements.isNotEmpty())
    }
}
