package com.example

import android.content.Context
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import coil.Coil
import coil.ImageLoader
import coil.request.CachePolicy
import com.example.data.RegulationsCatalog
import com.example.data.TrainerAvatarCatalog
import com.example.model.TeamComment
import com.example.model.TeamPost
import com.example.model.TrainerProfile
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CommentsBottomSheet
import com.example.ui.screens.CommunityTeamPostCard
import com.example.ui.screens.ProfileScreen
import com.example.ui.theme.PokeMetaAppTheme
import com.example.viewmodel.CommunityDataState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xhdpi")
class CommunityAndAuthUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun disableNetworkCoil() {
        Coil.setImageLoader(
            ImageLoader.Builder(ApplicationProvider.getApplicationContext())
                .networkCachePolicy(CachePolicy.DISABLED)
                .build()
        )
    }

    @Test
    fun `google logo vector inflates and AuthScreen displays real logo inside Google CTA`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertNotNull(context.getDrawable(R.drawable.ic_google_logo))

        composeRule.setContent {
            PokeMetaAppTheme {
                AuthScreen(onContinueAsGuest = {})
            }
        }

        composeRule.onNodeWithTag("btn_google_sign_in").assertIsDisplayed()
        composeRule.onNodeWithTag("google_logo_icon", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Continuer avec Google").assertIsDisplayed()
    }

    @Test
    fun `community post card displays and triggers comments prompt`() {
        val post = TeamPost(
            id = "post_test_1",
            userId = "author_uid",
            authorName = "Cynthia",
            title = "Méga-Drattak Balance",
            description = "Lead solide contre la meta actuelle.",
            regulationId = "champions_reg_md",
            regulationShortName = "Champions M-D",
            archetypeTag = "META",
            pokemonIds = listOf(373, 445),
            pokemonNames = listOf("Drattak", "Carchacrok"),
            pokemonTypes = listOf("dragon", "dragon"),
            overallScore = 91,
            likesCount = 4,
            commentsCount = 1
        )

        var openedComments = false

        composeRule.setContent {
            PokeMetaAppTheme {
                CommunityTeamPostCard(
                    post = post,
                    isLiked = false,
                    isOwner = true,
                    onToggleLike = {},
                    onOpenComments = { openedComments = true },
                    onImportTeam = {},
                    onDeletePost = {}
                )
            }
        }

        composeRule.onNodeWithTag("btn_open_comments_prompt_post_test_1")
            .assertIsDisplayed()
            .performClick()
        composeRule.runOnIdle { assertTrue(openedComments) }
    }

    @Test
    fun `CommentsBottomSheet supports reply mention and send`() {
        val post = TeamPost(
            id = "post_test_1",
            userId = "author_uid",
            authorName = "Cynthia",
            title = "Méga-Drattak Balance",
            description = "Lead solide contre la meta actuelle.",
            regulationId = "champions_reg_md",
            regulationShortName = "Champions M-D",
            archetypeTag = "META",
            pokemonIds = listOf(373, 445),
            pokemonNames = listOf("Drattak", "Carchacrok"),
            pokemonTypes = listOf("dragon", "dragon"),
            overallScore = 91,
            likesCount = 4,
            commentsCount = 1
        )
        val existingComment = TeamComment(
            id = "cmt_1",
            postId = "post_test_1",
            userId = "other_uid",
            authorName = "Red",
            text = "Super compo !"
        )
        val currentProfile = TrainerProfile(
            id = "author_uid",
            userId = "author_uid",
            displayName = "Cynthia"
        )

        var sentPayload: String? = null

        composeRule.setContent {
            PokeMetaAppTheme {
                CommentsBottomSheet(
                    post = post,
                    commentsState = CommunityDataState.Success(listOf(existingComment)),
                    currentUserProfile = currentProfile,
                    currentUserId = "author_uid",
                    isSending = false,
                    onDismiss = {},
                    onSendComment = { text, clear ->
                        sentPayload = text
                        clear()
                    },
                    onDeleteComment = {}
                )
            }
        }

        composeRule.onNodeWithTag("comment_item_cmt_1").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_reply_comment_cmt_1").performClick()
        composeRule.onNodeWithText("Réponse à Red").assertIsDisplayed()
        composeRule.onNodeWithTag("input_comment_text").performTextInput("Merci Red !")
        composeRule.onNodeWithTag("btn_send_comment").performClick()

        composeRule.runOnIdle {
            assertEquals("@Red Merci Red !", sentPayload)
        }
    }

    @Test
    fun `TrainerAvatarCatalog validates HTTPS GIF URLs and exposes banner and GIF presets`() {
        assertEquals(
            "https://media.giphy.com/media/v1/pokemon.gif",
            TrainerAvatarCatalog.validateCustomHttpsGifUrl("  https://media.giphy.com/media/v1/pokemon.gif  ")
        )
        assertNull(TrainerAvatarCatalog.validateCustomHttpsGifUrl("http://media.giphy.com/insecure.gif"))
        assertNull(TrainerAvatarCatalog.validateCustomHttpsGifUrl("https://bad host.com/a.gif"))
        assertNull(TrainerAvatarCatalog.validateCustomHttpsGifUrl("https://localhost/a.gif"))
        assertTrue(TrainerAvatarCatalog.CURATED_POKEMON_GIF_AVATARS.isNotEmpty())
        assertTrue(TrainerAvatarCatalog.PRESET_BANNERS.isNotEmpty())
        assertTrue(TrainerAvatarCatalog.CURATED_GIF_BANNERS.isNotEmpty())
    }

    @Test
    fun `ProfileScreen renders banner above avatar and supports GIF avatar and GIF banner selection`() {
        val profile = TrainerProfile(
            id = "uid_1",
            userId = "uid_1",
            displayName = "Cynthia",
            trainerTitle = "Maître Champions M-D",
            bio = "Équipe test",
            avatarType = "trainer",
            avatarId = "cynthia",
            avatarUrl = TrainerAvatarCatalog.DEFAULT_TRAINER.url,
            bannerType = "preset",
            bannerId = TrainerAvatarCatalog.DEFAULT_BANNER.id,
            bannerUrl = "",
            favoriteFormat = RegulationsCatalog.CHAMPIONS_REG_MD.id
        )

        var savedAvatarType: String? = null
        var savedAvatarUrl: String? = null
        var savedBannerType: String? = null
        var savedBannerId: String? = null
        var savedBannerUrl: String? = null

        composeRule.setContent {
            PokeMetaAppTheme {
                ProfileScreen(
                    profileState = CommunityDataState.Success(profile),
                    feedState = CommunityDataState.Success(emptyList()),
                    likedPostIds = emptySet(),
                    currentUserId = "uid_1",
                    userEmail = "cynthia@example.com",
                    pokedexIndex = emptyList(),
                    isSavingProfile = false,
                    canPublishActiveTeam = false,
                    onSaveProfile = { _, _, _, avType, _, avUrl, _, bType, bId, bUrl, onDone ->
                        savedAvatarType = avType
                        savedAvatarUrl = avUrl
                        savedBannerType = bType
                        savedBannerId = bId
                        savedBannerUrl = bUrl
                        onDone()
                    },
                    onOpenPublishSheet = {},
                    onToggleLike = {},
                    onOpenComments = {},
                    onImportTeam = {},
                    onDeletePost = {},
                    onSignOut = {}
                )
            }
        }

        // Banner is positioned directly above the circular profile picture
        val bannerBounds = composeRule.onNodeWithTag("profile_banner_view").fetchSemanticsNode().boundsInRoot
        val avatarBounds = composeRule.onNodeWithTag("profile_avatar_button").fetchSemanticsNode().boundsInRoot
        assertTrue("Banner top (${bannerBounds.top}) should appear above avatar bottom (${avatarBounds.bottom})", bannerBounds.top < avatarBounds.top)
        composeRule.onNodeWithTag("btn_pick_banner").assertIsDisplayed()

        // Open Avatar Picker -> GIFs tab -> submit custom HTTPS GIF URL
        composeRule.onNodeWithTag("profile_avatar_button").performClick()
        composeRule.onNodeWithTag("avatar_tab_2").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("input_custom_avatar_gif_url")
            .performTextInput("https://media.giphy.com/media/v1/trainer-avatar.gif")
        composeRule.onNodeWithTag("btn_apply_custom_avatar_gif").performClick()

        composeRule.runOnIdle {
            assertEquals("custom_gif", savedAvatarType)
            assertEquals("https://media.giphy.com/media/v1/trainer-avatar.gif", savedAvatarUrl)
        }

        // Open Banner Picker -> GIFs animés tab -> select curated animated banner
        composeRule.onNodeWithTag("btn_pick_banner").performClick()
        composeRule.onNodeWithTag("banner_tab_1").assertIsDisplayed().performClick()
        val firstGifBanner = TrainerAvatarCatalog.CURATED_GIF_BANNERS.first()
        composeRule.onNodeWithTag("banner_gif_${firstGifBanner.id}").performClick()

        composeRule.runOnIdle {
            assertEquals("pokemon_gif", savedBannerType)
            assertEquals(firstGifBanner.id, savedBannerId)
            assertEquals(firstGifBanner.url, savedBannerUrl)
        }
    }

    @Test
    fun `CommentsBottomSheet renders and composes GIF and team correction proposals`() {
        val post = TeamPost(
            id = "post_corr_1",
            userId = "author_uid",
            authorName = "Cynthia",
            title = "Méga-Drattak Balance",
            description = "Lead solide.",
            regulationId = "champions_reg_md",
            regulationShortName = "Champions M-D",
            archetypeTag = "META",
            pokemonIds = listOf(373, 445),
            pokemonNames = listOf("Drattak", "Carchacrok"),
            pokemonTypes = listOf("dragon", "dragon"),
            overallScore = 91,
            likesCount = 2,
            commentsCount = 1
        )
        val existingRichComment = TeamComment(
            id = "cmt_rich_1",
            postId = "post_corr_1",
            userId = "other_uid",
            authorName = "Red",
            text = "Je te conseille Intimidation ici.",
            gifUrl = "https://play.pokemonshowdown.com/sprites/ani/incineroar.gif",
            correctionSummary = "Remplacer Carchacrok par Félinferno",
            correctionOutName = "Carchacrok",
            correctionOutId = 445,
            correctionInName = "Félinferno",
            correctionInId = 727
        )
        val currentProfile = TrainerProfile(
            id = "author_uid",
            userId = "author_uid",
            displayName = "Cynthia"
        )

        var appliedCommentId: String? = null
        var sentText: String? = null
        var sentGifUrl: String? = null
        var sentCorrection: com.example.model.CommentCorrectionDraft? = null

        composeRule.setContent {
            PokeMetaAppTheme {
                CommentsBottomSheet(
                    post = post,
                    commentsState = CommunityDataState.Success(listOf(existingRichComment)),
                    currentUserProfile = currentProfile,
                    currentUserId = "author_uid",
                    isSending = false,
                    onDismiss = {},
                    onDeleteComment = {},
                    onSendRichComment = { text, gifUrl, correction, clear ->
                        sentText = text
                        sentGifUrl = gifUrl
                        sentCorrection = correction
                        clear()
                    },
                    onApplyCorrection = { cmt -> appliedCommentId = cmt.id }
                )
            }
        }

        // Existing rich comment displays both GIF and Team Correction card + 1-tap apply CTA
        composeRule.onNodeWithTag("comment_gif_cmt_rich_1").assertIsDisplayed()
        composeRule.onNodeWithTag("comment_correction_cmt_rich_1").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_apply_comment_correction_cmt_rich_1").performClick()
        composeRule.runOnIdle { assertEquals("cmt_rich_1", appliedCommentId) }

        // Attach a custom GIF via CommentGifPickerDialog
        composeRule.onNodeWithTag("btn_comment_attach_gif").performClick()
        composeRule.onNodeWithTag("input_comment_custom_gif_url")
            .performTextInput("https://media.giphy.com/media/v1/gg.gif")
        composeRule.onNodeWithTag("btn_apply_comment_custom_gif").performClick()
        composeRule.onNodeWithTag("attached_comment_gif_preview").assertIsDisplayed()

        // Attach a Team Correction Proposal via TeamCorrectionProposalDialog
        composeRule.onNodeWithTag("btn_comment_attach_correction").performClick()
        composeRule.onNodeWithTag("correction_out_slot_1").performClick()
        composeRule.onNodeWithTag("correction_in_pick_727").performClick()
        composeRule.onNodeWithTag("btn_confirm_correction_proposal").performClick()
        composeRule.onNodeWithTag("attached_comment_correction_preview").assertIsDisplayed()

        // Send rich comment (even without extra text)
        composeRule.onNodeWithTag("btn_send_comment").performClick()
        composeRule.runOnIdle {
            assertEquals("", sentText)
            assertEquals("https://media.giphy.com/media/v1/gg.gif", sentGifUrl)
            assertNotNull(sentCorrection)
            assertEquals("Carchacrok", sentCorrection?.outName)
            assertEquals("Félinferno", sentCorrection?.inName)
            assertEquals(727, sentCorrection?.inId)
        }
    }

    @Test
    fun `Preferences displays unofficial fan-app disclaimer`() {
        composeRule.setContent {
            PokeMetaAppTheme {
                com.example.ui.components.Preferences(
                    state = com.example.viewmodel.AnalyzerUiState(),
                    configure = {},
                    onShiny = {},
                    onMode = {},
                    onProfile = null
                )
            }
        }

        composeRule.onNodeWithTag("settings_unofficial_disclaimer")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("non officielle", substring = true).assertIsDisplayed()
    }
}
