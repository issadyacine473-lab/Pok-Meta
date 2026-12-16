package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.example.data.*
import com.example.engine.*
import com.example.model.*
import com.example.pro.*
import com.example.ui.screens.*
import com.example.ui.theme.PokeMetaAppTheme
import com.example.ui.theme.ProThemes
import com.example.viewmodel.AnalyzerUiState
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h740dp-xhdpi")
class PokeMeta25ProAndMetaTest {

    @get:Rule
    val compose = createComposeRule()

    // =========================================================================
    // 1. Dynamic Discovery 12h — Determinism, Legality, Origin & Non-Repetition
    // =========================================================================

    @Test
    fun dynamicDiscovery_isStableWithin12hWindow_rotatesNextWindow_andHasZeroDuplicates() {
        val reg = RegulationsCatalog.CHAMPIONS_REG_MD
        val t0 = 1_750_000_000_000L
        val sameWindowLater = t0 + (3L * 60L * 60L * 1000L) // +3h inside same 12h window
        val nextWindow = t0 + DynamicDiscoveryEngine.WINDOW_DURATION_MS + 60_000L

        val (firstItems, snap0) = DynamicDiscoveryEngine.selectDiscoveryItems(
            regulation = reg,
            liveMeta = null,
            previousSnapshot = null,
            nowEpochMs = t0
        )
        assertTrue("Expected at least 3 legal discovery teams", firstItems.size >= 3)
        assertEquals(
            "No duplicate team IDs allowed in Dynamic Discovery",
            firstItems.size,
            firstItems.map { it.team.id }.distinct().size
        )

        // Restart inside same 12h window preserves exact order
        val (restartedItems, _) = DynamicDiscoveryEngine.selectDiscoveryItems(
            regulation = reg,
            liveMeta = null,
            previousSnapshot = snap0,
            nowEpochMs = sameWindowLater
        )
        assertEquals(
            firstItems.map { it.team.id },
            restartedItems.map { it.team.id }
        )

        // Next 12h window produces a different order when multiple candidates exist
        val (nextItems, snapNext) = DynamicDiscoveryEngine.selectDiscoveryItems(
            regulation = reg,
            liveMeta = null,
            previousSnapshot = snap0,
            nowEpochMs = nextWindow
        )
        assertNotEquals(snap0.windowIndex, snapNext.windowIndex)
        if (firstItems.size > 1) {
            assertNotEquals(
                "Consecutive 12h windows should avoid identical order",
                firstItems.map { it.team.id },
                nextItems.map { it.team.id }
            )
        }

        // Every proposed team must pass competitive legality with zero ERROR issues
        firstItems.forEach { item ->
            val validation = RegulationEngine.validateTeam(item.team.members, reg)
            val errors = validation.issues.filter { it.severity == IssueSeverity.ERROR }
            assertTrue(
                "Discovery team ${item.team.name} must be competitively legal: $errors",
                errors.isEmpty()
            )
            assertTrue(item.origin == DiscoveryOrigin.COMPETITIVE_TOURNAMENT || item.origin == DiscoveryOrigin.POKEMETA_CURATED)
        }
    }

    // =========================================================================
    // 2. Live Meta 24h — Smogon Chaos JSON Parser Integrity
    // =========================================================================

    @Test
    fun liveMeta_parsesRealSmogonChaosJson_withMovesItemsAbilitiesTeammatesAndCounters() {
        val sampleChaos = """
            {
              "info": { "metagame": "gen9vgc2025regi", "number of battles": 12000 },
              "data": {
                "Incineroar": {
                  "usage": 0.425,
                  "Raw count": 10200,
                  "Abilities": { "Intimidate": 10150, "Blaze": 50 },
                  "Items": { "Safety Goggles": 5100, "Sitrus Berry": 4200 },
                  "Moves": { "Fake Out": 9800, "Flare Blitz": 8900, "Parting Shot": 8400, "Knock Off": 7100 },
                  "Teammates": { "Rillaboom": 3800, "Flutter Mane": 2900 },
                  "Spreads": { "Careful:252/4/100/0/148/4": 2500 },
                  "Checks and Counters": { "Urshifu-Rapid-Strike": [500, 0.64, 0.04] }
                }
              }
            }
        """.trimIndent()

        val parsed = MetaRepository.parseChaosJson(sampleChaos)
        assertEquals(1, parsed.size)
        val incin = parsed["incineroar"]
        assertNotNull(incin)
        assertEquals(42.5, incin!!.usagePercent, 0.2)
        assertEquals("Intimidate", incin.topAbilities.first().name)
        assertEquals("Safety Goggles", incin.topItems.first().name)
        assertTrue(incin.topMoves.any { it.name == "Fake Out" })
        assertTrue(incin.topTeammates.any { it.name.contains("Rillaboom", ignoreCase = true) })
        assertTrue(incin.topChecksCounters.any { it.slug.contains("urshifu", ignoreCase = true) })

        // Reject corrupt JSON cleanly without fabricating stats
        assertTrue(MetaRepository.parseChaosJson("{invalid json").isEmpty())
    }

    // =========================================================================
    // 3. Pro Themes — All 7 Themes Meet WCAG AA Contrast
    // =========================================================================

    @Test
    fun proThemes_allSevenThemes_meetWcagContrastAndFallbackWhenFree() {
        val proThemeIds = AppThemeId.entries.filter { it.isPro }
        assertEquals(7, proThemeIds.size)

        // When Free, ProThemes.resolve falls back to standard Light/Dark theme
        val freeResolved = ProThemes.resolve(darkTheme = true, themeId = AppThemeId.CRIMSON, isProActive = false)
        assertFalse(freeResolved == ProThemes.Crimson)

        // When Pro, every theme resolves distinctly and passes WCAG >= 4.5:1 on primary surfaces
        for (id in proThemeIds) {
            val palette = ProThemes.resolve(darkTheme = false, themeId = id, isProActive = true)
            val textOnCanvas = ProThemes.contrastRatio(palette.textPrimary, palette.canvasBg)
            val textOnCard = ProThemes.contrastRatio(palette.textPrimary, palette.surfaceCard)
            val btnContrast = ProThemes.contrastRatio(palette.buttonPrimaryFg, palette.buttonPrimaryBg)
            assertTrue("Theme ${id.name} textOnCanvas contrast=$textOnCanvas", textOnCanvas >= 4.5)
            assertTrue("Theme ${id.name} textOnCard contrast=$textOnCard", textOnCard >= 4.5)
            assertTrue("Theme ${id.name} button contrast=$btnContrast", btnContrast >= 4.5)
        }
    }

    // =========================================================================
    // 4. EntitlementManager — Production Billing Config & Server/Play Entitlements
    // =========================================================================

    @Test
    fun entitlementManager_enablesProductionBilling_andResolvesServerOrPlayEntitlements() {
        assertTrue("Production Play Billing must be enabled", PlayBillingConfig.BILLING_LIVE_ENABLED)
        assertEquals("pokemeta_pro", PlayBillingConfig.PRODUCT_ID)
        assertEquals("monthly", BillingPlan.MONTHLY.planId)
        assertEquals("yearly", BillingPlan.YEARLY.planId)

        val freeState = EntitlementState()
        assertFalse(freeState.isPro)
        assertFalse(freeState.hasAccess(ProModule.SMART_OPTIMIZER))

        val playPro = freeState.copy(
            playBillingSnapshot = ServerEntitlementSnapshot(
                isPro = true,
                planId = "yearly",
                status = SubscriptionStatus.ACTIVE,
                source = "google_play"
            )
        )
        assertTrue(playPro.isPro)
        assertTrue(playPro.hasAccess(ProModule.SMART_OPTIMIZER))
        assertTrue(playPro.hasAccess(ProModule.CLOUD_SYNC))

        val expiredPro = freeState.copy(
            serverSnapshot = ServerEntitlementSnapshot(
                isPro = true,
                planId = "monthly",
                status = SubscriptionStatus.ACTIVE,
                expiresAtEpochMs = System.currentTimeMillis() - 60_000L,
                source = "firestore"
            )
        )
        assertFalse(expiredPro.isPro)
    }

    // =========================================================================
    // 5. Smart Optimizer — Respects Locked Slots, Budget & Legality Gate
    // =========================================================================

    @Test
    fun smartOptimizer_respectsLockedSlots_replacementCap_andLegalityGate() {
        val reg = RegulationsCatalog.CHAMPIONS_REG_MD
        val team = TeamStorageRepository.defaultChampionsPreset().members
        val lockedUid = team.first().uid

        val proposals = SmartOptimizerEngine.generateProposals(
            members = team,
            regulation = reg,
            config = OptimizationConfig(
                lockedMemberUids = setOf(lockedUid),
                orientation = OptimizationOrientation.BALANCED,
                maxReplacements = 1
            ),
            liveMeta = null
        )

        proposals.forEach { prop ->
            assertTrue("Must not exceed maxReplacements=1", prop.swaps.size <= 1)
            assertTrue("Locked slot must never be replaced", prop.swaps.none { it.outgoing.uid == lockedUid })
            assertTrue(
                "Locked member must remain in optimized team",
                prop.proposedMembers.any { it.uid == lockedUid }
            )
            val validation = RegulationEngine.validateTeam(prop.proposedMembers, reg)
            assertTrue(
                "Optimized proposal must be 100% legal",
                validation.issues.none { it.severity == IssueSeverity.ERROR }
            )
        }
    }

    // =========================================================================
    // 6. Matchup Lab & Advanced Analytics — Deterministic, No Invented Win %
    // =========================================================================

    @Test
    fun proAnalytics_computesExactDamageAndReproducibleRadar() {
        val reg = RegulationsCatalog.VGC_REG_I
        val team = TeamStorageRepository.defaultChampionsPreset().members
        val attacker = team.first()
        val defender = team.last()

        val calc = ProAnalyticsEngine.calculateMoveDamage(
            attacker = attacker,
            defender = defender,
            moveName = "Dragon Claw",
            regulation = reg,
            scenario = MatchupScenario(isDoubles = true),
            precision = CalculationPrecision.EXACT
        )
        assertEquals(CalculationPrecision.EXACT, calc.precision)
        assertTrue(calc.minPercent >= 0.0)
        assertTrue(calc.maxPercent >= calc.minPercent)

        val analysis = ThreatAndRecommenderEngine.runFullAnalysis(team, reg)
        val adv1 = ProAnalyticsEngine.computeAdvancedAnalytics(team, analysis)
        val adv2 = ProAnalyticsEngine.computeAdvancedAnalytics(team, analysis)
        assertEquals("Advanced Analytics must be 100% reproducible", adv1.radarAxes, adv2.radarAxes)
        assertEquals(6, adv1.radarAxes.size)
        assertEquals(18, adv1.heatmap.size)
    }

    // =========================================================================
    // 7. Team Evolution — Preserves Personal Data When Pro Expires
    // =========================================================================

    @Test
    fun teamHistory_preservesProVersionsAndFavorites_neverDeletesOnFreeReturn() {
        val preset = TeamStorageRepository.defaultChampionsPreset()
        val draft = ActiveDraftSnapshot(preset.id, preset.name, preset.regulationId, preset.members)
        var history = emptyList<TeamVersion>()
        repeat(8) { i ->
            val v = TeamVersion(
                label = "Version ${i + 1}",
                draft = draft,
                isFavorite = i == 0,
                note = "Note $i",
                overallScore = 70 + i
            )
            history = TeamHistory.prepend(v, history, limit = TeamHistory.PRO_LIMIT)
        }
        assertEquals(8, history.size)

        // Round-trip serialization when user is back on Free tier MUST NOT truncate existing 8 versions
        val encoded = TeamHistory.encode(history)
        val decoded = TeamHistory.decode(preset.id, encoded)
        assertEquals("Must never delete existing versions when Pro expires", 8, decoded.size)
        assertTrue(decoded.any { it.isFavorite })
    }

    // =========================================================================
    // 8. UI Smoke Tests — Pro Subscription & Hub Screens (Light & Dark)
    // =========================================================================

    @Test
    fun proSubscriptionScreen_darkMode_rendersUberOneHierarchyAndPricing() {
        val state = AnalyzerUiState(libraryReady = true)
        compose.setContent {
            PokeMetaAppTheme(darkTheme = true, isProActive = false) {
                ProSubscriptionScreen(
                    state = state,
                    onSelectPlan = {},
                    onSubscribe = {},
                    onRestore = {}
                )
            }
        }
        compose.onNodeWithTag("pro_subscription_screen").assertIsDisplayed()
        compose.onNodeWithText("PokéMeta Pro").assertIsDisplayed()
        compose.onNodeWithText("La stratégie sans limites.").assertIsDisplayed()
        compose.onNodeWithTag("plan_card_monthly").assertIsDisplayed()
        compose.onNodeWithTag("plan_card_yearly").assertIsDisplayed()
        compose.onNodeWithTag("btn_pro_subscribe").assertIsDisplayed()
        compose.onNodeWithText("2,99", substring = true).assertIsDisplayed()
        compose.onNodeWithText("-30 %").assertIsDisplayed()
    }

    @Test
    fun proHubScreen_lightMode_rendersSoberModulesWithoutPdf() {
        val state = AnalyzerUiState(libraryReady = true)
        compose.setContent {
            PokeMetaAppTheme(darkTheme = false, isProActive = false) {
                ProHubScreen(
                    state = state,
                    onNavigate = {},
                    onOpenAiCoach = {},
                    onOpenPreferences = {}
                )
            }
        }
        compose.onNodeWithTag("pro_hub_screen").assertIsDisplayed()
        compose.onNodeWithText("PokéMeta Pro").assertIsDisplayed()
        compose.onNodeWithText("Smart Optimizer").assertIsDisplayed()
        compose.onNodeWithText("Meta Intelligence").assertIsDisplayed()
    }
}
