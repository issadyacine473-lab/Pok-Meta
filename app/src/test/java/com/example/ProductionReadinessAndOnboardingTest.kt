package com.example

import com.example.ai.AiTeamValidator
import com.example.ai.GeneratedMemberBlueprint
import com.example.ai.GeneratedTeamBlueprint
import com.example.data.ActiveDraftSnapshot
import com.example.data.PokemonDatabase
import com.example.data.RegulationsCatalog
import com.example.data.RemoteUserPreferences
import com.example.data.TeamHistory
import com.example.data.TeamStorageRepository
import com.example.data.TeamVersion
import com.example.engine.ValidationStatus
import com.example.model.AppThemeId
import com.example.model.Appearance
import com.example.model.NavTab
import com.example.model.SpriteMode
import com.example.pro.BillingPlan
import com.example.pro.EntitlementState
import com.example.pro.PlayBillingConfig
import com.example.pro.ProModule
import com.example.pro.ServerEntitlementSnapshot
import com.example.pro.SubscriptionStatus
import com.example.ui.components.analysisTabs
import com.example.ui.theme.ProThemes
import com.example.utils.SpriteResolver
import com.example.viewmodel.AnalyzerUiState
import com.example.viewmodel.OnboardingGateState
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM production-readiness & first-login personalization verification suite.
 */
class ProductionReadinessAndOnboardingTest {

    @Test
    fun productionBilling_isLive_hasZeroDevPreviewStatus_andValidatesServerOrPlayEntitlements() {
        assertTrue("Production Play Billing must be active", PlayBillingConfig.BILLING_LIVE_ENABLED)
        assertEquals("pokemeta_pro", PlayBillingConfig.PRODUCT_ID)
        assertEquals("monthly", PlayBillingConfig.MONTHLY_BASE_PLAN_ID)
        assertEquals("yearly", PlayBillingConfig.YEARLY_BASE_PLAN_ID)

        // Ensure no developer preview status exists in production enum
        val statusNames = SubscriptionStatus.entries.map { it.name }
        assertFalse("DEV_PREVIEW must not exist in production", statusNames.contains("DEV_PREVIEW"))

        // Default free user
        val free = EntitlementState()
        assertFalse(free.isPro)
        assertEquals(SubscriptionStatus.FREE, free.effectiveStatus)
        ProModule.entries.forEach { mod ->
            assertFalse("Free user should not unlock ${mod.name}", free.hasAccess(mod))
        }

        // Active Google Play Billing purchase unlocks all Pro modules
        val playPro = free.copy(
            playBillingSnapshot = ServerEntitlementSnapshot(
                isPro = true,
                planId = BillingPlan.YEARLY.planId,
                status = SubscriptionStatus.ACTIVE,
                source = "google_play"
            )
        )
        assertTrue(playPro.isPro)
        assertEquals(SubscriptionStatus.ACTIVE, playPro.effectiveStatus)
        ProModule.entries.forEach { mod ->
            assertTrue("Active Play subscriber must unlock ${mod.name}", playPro.hasAccess(mod))
        }

        // Active Firestore server-verified entitlement unlocks Pro across devices
        val serverPro = free.copy(
            serverSnapshot = ServerEntitlementSnapshot(
                isPro = true,
                planId = BillingPlan.MONTHLY.planId,
                status = SubscriptionStatus.GRACE_PERIOD,
                expiresAtEpochMs = System.currentTimeMillis() + 3_600_000L,
                source = "firestore"
            )
        )
        assertTrue(serverPro.isPro)
        assertEquals(SubscriptionStatus.GRACE_PERIOD, serverPro.effectiveStatus)

        // Expired entitlement cleanly reverts to Free
        val expired = free.copy(
            serverSnapshot = ServerEntitlementSnapshot(
                isPro = true,
                planId = BillingPlan.MONTHLY.planId,
                status = SubscriptionStatus.ACTIVE,
                expiresAtEpochMs = System.currentTimeMillis() - 60_000L,
                source = "firestore"
            )
        )
        assertFalse("Expired subscription must revert to Free", expired.isPro)
        assertEquals(SubscriptionStatus.EXPIRED, expired.effectiveStatus)
    }

    @Test
    fun onboardingLatiasSprites_resolveDistinctHttpsAssetsForAllThreeStyles() {
        val latias = PokemonDatabase.findBySlug("latias")
        assertNotNull("Latias must exist in embedded Pokédex", latias)
        assertEquals(380, latias!!.id)

        val primaryUrls = SpriteMode.entries.associateWith { mode ->
            val urls = SpriteResolver.resolvePokemonUrls(latias.id, mode, shiny = false)
            assertTrue("Style ${mode.name} must return at least one URL for Latias", urls.isNotEmpty())
            assertTrue(
                "All Latias sprite URLs must be HTTPS",
                urls.all { it.startsWith("https://") }
            )
            urls.first()
        }

        assertEquals(3, SpriteMode.entries.size)
        assertEquals(
            "HD-2D, HOME 3D, and Official Artwork must point to 3 visually distinct assets for Latias",
            3,
            primaryUrls.values.distinct().size
        )
        assertNotEquals(primaryUrls[SpriteMode.HD_2D], primaryUrls[SpriteMode.HOME_3D])
        assertNotEquals(primaryUrls[SpriteMode.HOME_3D], primaryUrls[SpriteMode.OFFICIAL_ARTWORK])
    }

    @Test
    fun onboardingStateAndRemotePreferences_protectLegacyUsersAndSupportResume() {
        val newAccountDefaults = RemoteUserPreferences()
        assertFalse(newAccountDefaults.onboardingCompleted)
        assertFalse(newAccountDefaults.isLegacyExistingUser)
        assertEquals(0, newAccountDefaults.onboardingStep)

        val resumedMidFlow = RemoteUserPreferences(
            appearance = Appearance.DARK,
            spriteMode = SpriteMode.HOME_3D,
            onboardingCompleted = false,
            onboardingStep = 1,
            isLegacyExistingUser = false
        )
        assertFalse(resumedMidFlow.onboardingCompleted)
        assertEquals(1, resumedMidFlow.onboardingStep)

        val legacyExistingAccount = RemoteUserPreferences(
            appearance = Appearance.LIGHT,
            proTheme = AppThemeId.DEFAULT,
            onboardingCompleted = true,
            onboardingStep = 2,
            isLegacyExistingUser = true
        )
        assertTrue(legacyExistingAccount.onboardingCompleted)
        assertTrue(legacyExistingAccount.isLegacyExistingUser)

        val gateStep1: OnboardingGateState = OnboardingGateState.NeedsOnboarding(step = 1)
        assertTrue(gateStep1 is OnboardingGateState.NeedsOnboarding)
        assertEquals(1, (gateStep1 as OnboardingGateState.NeedsOnboarding).step)
    }

    @Test
    fun proThemesAndTeamHistory_meetWcagAndNeverDeleteUserDataOnFreeFallback() {
        val proThemes = AppThemeId.entries.filter { it.isPro }
        assertEquals(7, proThemes.size)
        proThemes.forEach { id ->
            val palette = ProThemes.resolve(darkTheme = false, themeId = id, isProActive = true)
            assertTrue(ProThemes.contrastRatio(palette.textPrimary, palette.canvasBg) >= 4.5)
            assertTrue(ProThemes.contrastRatio(palette.buttonPrimaryFg, palette.buttonPrimaryBg) >= 4.5)
        }

        val preset = TeamStorageRepository.defaultChampionsPreset()
        val draft = ActiveDraftSnapshot(preset.id, preset.name, preset.regulationId, preset.members)
        var history = emptyList<TeamVersion>()
        repeat(6) { i ->
            history = TeamHistory.prepend(
                TeamVersion(label = "V${i + 1}", draft = draft, isFavorite = i == 0),
                history,
                limit = TeamHistory.PRO_LIMIT
            )
        }
        assertEquals(6, history.size)
        assertTrue(history.any { it.isFavorite })
        assertTrue("Free fallback reverts theme safely", ProThemes.resolve(darkTheme = true, themeId = AppThemeId.CRIMSON, isProActive = false) != ProThemes.Crimson)
    }

    @Test
    fun navigationSwap_placesCoachIaInsideAnalyseAndProfileInBottomBar() {
        assertTrue("AI_COACH must be an Analyse sub-tab", NavTab.AI_COACH in analysisTabs)
        assertFalse("PROFILE must not be an Analyse sub-tab", NavTab.PROFILE in analysisTabs)
        assertEquals(5, analysisTabs.size)

        val initial = AnalyzerUiState()
        val onCoach = initial.navigateTo(NavTab.AI_COACH)
        assertEquals(NavTab.AI_COACH, onCoach.activeTab)
        assertEquals(NavTab.AI_COACH, onCoach.lastAnalysisTab)

        val onProfile = onCoach.navigateTo(NavTab.PROFILE)
        assertEquals(NavTab.PROFILE, onProfile.activeTab)
        assertEquals(
            "Opening Profile must preserve lastAnalysisTab",
            NavTab.AI_COACH,
            onProfile.lastAnalysisTab
        )
        assertFalse(
            "PRO_HUB must not be exposed while PokéMeta Pro is disabled",
            com.example.ui.components.Panel.entries.any { it.name == "PRO_HUB" }
        )
    }

    @Test
    fun championsHeldItemsCatalog_containsCompleteItemsBerriesTypeBoostersAndMegaStonesWithSprites() {
        val entries = PokemonDatabase.ITEMS_ENTRIES
        assertTrue("Catalog must contain at least 180 competitive items", entries.size >= 180)
        assertEquals(
            "No duplicate English item names allowed",
            entries.size,
            entries.map { PokemonDatabase.normalizeKey(it.nameEn) }.distinct().size
        )

        val requiredItems = listOf(
            "Focus Sash", "Choice Scarf", "Leftovers", "White Herb", "Quick Claw",
            "Clear Amulet", "Covert Cloak", "Eject Button", "Room Service", "Ability Shield",
            "Sitrus Berry", "Lum Berry", "Babiri Berry", "Yache Berry", "Occa Berry", "Salac Berry",
            "Fairy Feather", "Magnet", "Mystic Water", "Silk Scarf",
            "Heatranite", "Latiasite", "Latiosite", "Tatsugirite", "Dragonitite",
            "Baxcaliburite", "Glimmorite", "Golisopodite", "Salamencite", "Kangaskhanite"
        )
        requiredItems.forEach { expected ->
            assertTrue(
                "Missing Pokémon Champions item: $expected",
                entries.any { it.nameEn.equals(expected, ignoreCase = true) }
            )
        }

        // French -> English normalization & sprite URL resolution
        assertEquals("Focus Sash", PokemonDatabase.normalizeItemToEn("Ceinture Force"))
        assertEquals("Babiri Berry", PokemonDatabase.normalizeItemToEn("Baie Babiri"))
        assertEquals("Dragonitite", PokemonDatabase.normalizeItemToEn("Dracolossite"))
        assertEquals(
            "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/items/babiri-berry.png",
            SpriteResolver.resolveItemUrl("Baie Babiri")
        )
        assertEquals(
            "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/items/fairy-feather.png",
            SpriteResolver.resolveItemUrl("Plume Féérique")
        )
    }

    @Test
    fun aiTeamValidator_sanitizesCommonLlmSlipsAndAdaptsChampionsTeamCleanly() = runBlocking {
        val regMd = RegulationsCatalog.currentChampionsRegulation()
        // Intentionally inject typical mobile LLM slips:
        // - "salamence-mega" with Mega ability "Aerilate" and SP sum > 66
        // - duplicate "Sitrus Berry" violating Item Clause
        // - out-of-format species "amoonguss" in slot 6
        val messyBlueprint = GeneratedTeamBlueprint(
            teamName = "Équipe Test Mobile",
            strategySummary = "Test auto-réparation",
            members = listOf(
                GeneratedMemberBlueprint("salamence-mega", "", "Aerilate", "Flying", "Timid", 4, 0, 0, 32, 0, 32, listOf("Hyper Voice", "Draco Meteor", "Protect", "Tailwind")),
                GeneratedMemberBlueprint("incineroar", "Sitrus Berry", "Intimidate", "Grass", "Careful", 32, 0, 16, 0, 18, 0, listOf("Fake Out", "Flare Blitz", "Parting Shot", "Knock Off")),
                GeneratedMemberBlueprint("rillaboom", "Sitrus Berry", "Grassy Surge", "Fire", "Adamant", 32, 32, 0, 0, 2, 0, listOf("Fake Out", "Grassy Glide", "Wood Hammer", "U-turn")),
                GeneratedMemberBlueprint("latias", "Latiasite", "Levitate", "Steel", "Timid", 32, 0, 0, 2, 0, 32, listOf("Mist Ball", "Tailwind", "Recover", "Protect")),
                GeneratedMemberBlueprint("heatran", "Heatranite", "Flash Fire", "Grass", "Modest", 32, 0, 0, 32, 2, 0, listOf("Heat Wave", "Earth Power", "Flash Cannon", "Protect")),
                GeneratedMemberBlueprint("amoonguss", "Rocky Helmet", "Regenerator", "Water", "Bold", 32, 0, 20, 0, 14, 0, listOf("Spore", "Rage Powder", "Pollen Puff", "Protect"))
            )
        )

        // Attempt 1 (strict species check): rejects amoonguss while sanitizing Salamence & duplicate items
        val attempt1 = AiTeamValidator.validateBlueprint(
            blueprint = messyBlueprint,
            regulation = regMd,
            speciesResolver = { slug -> PokemonDatabase.findBySlug(slug) },
            allowAutoAdapt = false
        )
        assertFalse("Attempt 1 must reject out-of-format Amoonguss", attempt1.isAccepted)
        val sanitizedSalamence = attempt1.members.first { it.species.slug == "salamence" }
        assertEquals("Salamencite", sanitizedSalamence.item)
        assertTrue(sanitizedSalamence.species.abilities.contains(sanitizedSalamence.ability))
        assertTrue((sanitizedSalamence.spSpread?.total ?: 0) <= regMd.maxTotalSp)

        // Attempt 2 (auto-adapt enabled): guarantees a 100% legal 6-mon Champions Reg M-D team
        val attempt2 = AiTeamValidator.validateBlueprint(
            blueprint = messyBlueprint,
            regulation = regMd,
            speciesResolver = { slug -> PokemonDatabase.findBySlug(slug) },
            allowAutoAdapt = true
        )
        assertTrue("Attempt 2 must produce a fully legal Champions M-D team: ${attempt2.rejectionReasonsFr}", attempt2.isAccepted)
        assertEquals(6, attempt2.members.size)
        assertNotEquals(ValidationStatus.NON_CONFORME, attempt2.validationReport?.status)
        assertFalse("Amoonguss must be replaced", attempt2.members.any { it.species.slug == "amoonguss" })
    }

    @Test
    fun externalGifResolver_normalizesGiphyImgurHttpAndExtractsTenorHtmlMediaUrls() {
        // Giphy share page -> direct playable CDN gif
        assertEquals(
            "https://media.giphy.com/media/U2nN0ridM4lXy/giphy.gif",
            com.example.utils.ExternalGifResolver.normalizeDirectCandidate(
                "https://giphy.com/gifs/pokemon-pikachu-U2nN0ridM4lXy"
            )
        )
        // Giphy embed & signed media URL -> canonical short URL (always <= 500 chars for Firestore)
        assertEquals(
            "https://media.giphy.com/media/abc123XYZ/giphy.gif",
            com.example.utils.ExternalGifResolver.normalizeDirectCandidate(
                "https://media2.giphy.com/media/v1.Y2lkPTc5MGI3NjEx/abc123XYZ/200.gif?cid=123&rid=200.gif"
            )
        )
        // Imgur page & .gifv -> direct .gif
        assertEquals(
            "https://i.imgur.com/AbCd123.gif",
            com.example.utils.ExternalGifResolver.normalizeDirectCandidate("https://imgur.com/AbCd123")
        )
        assertEquals(
            "https://i.imgur.com/AbCd123.gif",
            com.example.utils.ExternalGifResolver.normalizeDirectCandidate("http://i.imgur.com/AbCd123.gifv")
        )
        // Share text wrapping a URL + http upgrade
        assertEquals(
            "https://example.com/latias.gif",
            com.example.utils.ExternalGifResolver.normalizeDirectCandidate("Regarde ça http://example.com/latias.gif")
        )
        // Tenor HTML share page -> direct media1.tenor.com animated .gif extraction
        val tenorHtml = """
            <html><head>
            <meta property="og:image" content="https://media1.tenor.com/m/abc123AAAAC/latias-mega.gif" />
            </head><body></body></html>
        """.trimIndent()
        assertEquals(
            "https://media1.tenor.com/m/abc123AAAAC/latias-mega.gif",
            com.example.utils.ExternalGifResolver.extractMediaUrlFromHtml(tenorHtml, "https://tenor.com/view/latias-12345")
        )
    }
}
