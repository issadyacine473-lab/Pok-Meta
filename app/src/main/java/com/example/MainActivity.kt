package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.configureAppCheck
import com.example.data.CommunityRepository
import com.example.data.TrainerAvatarCatalog
import com.example.firebase.authStateFlow
import com.example.firebase.signOutUser
import com.example.model.NavTab
import com.example.model.TeamMember
import com.example.ui.components.*
import com.example.ui.dialogs.*
import com.example.ui.screens.*
import com.example.ui.theme.*
import com.example.viewmodel.AnalyzerViewModel
import com.example.viewmodel.CommunityDataState
import com.example.viewmodel.CommunityViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )

        val deepLinkTeamCode = intent?.dataString?.takeIf {
            it.startsWith("pokemeta://team", ignoreCase = true) ||
                it.startsWith("emeraldnav://team", ignoreCase = true)
        }

        setContent {
            val analyzerViewModel: AnalyzerViewModel = viewModel()
            val state by analyzerViewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(deepLinkTeamCode) {
                if (!deepLinkTeamCode.isNullOrBlank()) {
                    analyzerViewModel.importShareLink(deepLinkTeamCode)
                }
            }

            LaunchedEffect(state.isDarkTheme) {
                val style = if (state.isDarkTheme) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    )
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            // Root Auth State: Firestore ViewModels are ONLY mounted when signedInUser != null
            val currentUser by remember {
                Firebase.auth.authStateFlow()
            }.collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

            var isGuestMode by rememberSaveable { mutableStateOf(false) }

            LaunchedEffect(currentUser) {
                if (currentUser != null) {
                    isGuestMode = false
                }
            }

            PokeMetaAppTheme(darkTheme = state.isDarkTheme) {
                val signedInUser = currentUser
                AnimatedContent(
                    targetState = when {
                        signedInUser != null -> "auth_${signedInUser.uid}"
                        isGuestMode -> "guest"
                        else -> "login"
                    },
                    transitionSpec = {
                        fadeIn(tween(240)) togetherWith fadeOut(tween(180))
                    },
                    label = "rootAuthGate"
                ) { modeKey ->
                    when {
                        modeKey == "login" -> {
                            AuthScreen(onContinueAsGuest = { isGuestMode = true })
                        }

                        signedInUser != null -> {
                            key(signedInUser.uid) {
                                PokeMetaAuthenticatedShell(
                                    currentUser = signedInUser,
                                    analyzerViewModel = analyzerViewModel
                                )
                            }
                        }

                        else -> {
                            // Pure local Guest Mode — zero Firestore instances or listeners created
                            PokeMetaWorkspaceShell(
                                currentUser = null,
                                communityViewModel = null,
                                analyzerViewModel = analyzerViewModel
                            )
                        }
                    }
                }
            }
        }
    }
}

private enum class InstagramDestination(val order: Int) {
    HOME(0), TEAM(1), ANALYSIS(2), PROFILE(3)
}

@Composable
private fun PokeMetaAuthenticatedShell(
    currentUser: FirebaseUser,
    analyzerViewModel: AnalyzerViewModel
) {
    val context = LocalContext.current
    val communityViewModel: CommunityViewModel = viewModel(
        key = currentUser.uid,
        factory = viewModelFactory {
            initializer {
                val dbId = context.getString(R.string.firestore_database_id)
                val firestore = FirebaseFirestore.getInstance(dbId)
                CommunityViewModel(
                    repository = CommunityRepository(firestore, currentUser.uid),
                    currentUserId = currentUser.uid,
                    defaultDisplayName = currentUser.displayName.orEmpty()
                )
            }
        }
    )

    PokeMetaWorkspaceShell(
        currentUser = currentUser,
        communityViewModel = communityViewModel,
        analyzerViewModel = analyzerViewModel
    )
}

@Composable
private fun PokeMetaWorkspaceShell(
    currentUser: FirebaseUser?,
    communityViewModel: CommunityViewModel?,
    analyzerViewModel: AnalyzerViewModel
) {
    val context = LocalContext.current
    val colors = PokeMetaTheme.colors
    val isGuest = currentUser == null || communityViewModel == null
    val state by analyzerViewModel.uiState.collectAsStateWithLifecycle()

    val profileState = communityViewModel?.profileState?.collectAsStateWithLifecycle()?.value
    val feedState = communityViewModel?.feedState?.collectAsStateWithLifecycle()?.value
    val likedPostIds = communityViewModel?.likedPostIds?.collectAsStateWithLifecycle()?.value ?: emptySet()
    val selectedCommentsPost = communityViewModel?.selectedCommentsPost?.collectAsStateWithLifecycle()?.value
    val activeCommentsState = communityViewModel?.activeCommentsState?.collectAsStateWithLifecycle()?.value
    val isSavingProfile = communityViewModel?.isSavingProfile?.collectAsStateWithLifecycle()?.value ?: false
    val isPublishing = communityViewModel?.isPublishing?.collectAsStateWithLifecycle()?.value ?: false
    val isSendingComment = communityViewModel?.isSendingComment?.collectAsStateWithLifecycle()?.value ?: false
    val communityFeedback = communityViewModel?.feedbackMessage?.collectAsStateWithLifecycle()?.value

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var showProfileTab by remember { mutableStateOf(false) }
    var showCommunityFeedInHome by remember { mutableStateOf(false) }
    var lastAnalysisSubTab by remember { mutableStateOf(NavTab.AFFINITIES) }

    LaunchedEffect(state.activeTab) {
        if (state.activeTab in ANALYSIS_SUB_TABS) {
            lastAnalysisSubTab = state.activeTab
        }
    }

    // Dialog & sheet states
    var showCreateSheet by remember { mutableStateOf(false) }
    var showPublishDialog by remember { mutableStateOf(false) }
    var showPokedexPicker by remember { mutableStateOf(false) }
    var replaceSlotIndex by remember { mutableStateOf<Int?>(null) }
    var editingMember by remember { mutableStateOf<TeamMember?>(null) }
    var showImportExport by remember { mutableStateOf(false) }
    var showShareDialog by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showSavedTeamsDialog by remember { mutableStateOf(false) }
    var showCustomRulesetDialog by remember { mutableStateOf(false) }
    var showAiTeamBuilder by remember { mutableStateOf(false) }
    var aiBuilderInitialPrompt by remember { mutableStateOf("") }

    val currentDestination = when {
        showProfileTab -> InstagramDestination.PROFILE
        state.showWelcomeHub -> InstagramDestination.HOME
        state.activeTab == NavTab.TEAM -> InstagramDestination.TEAM
        else -> InstagramDestination.ANALYSIS
    }

    val selectedBottomSlot = when (currentDestination) {
        InstagramDestination.HOME -> 0
        InstagramDestination.TEAM -> 1
        InstagramDestination.ANALYSIS -> 3
        InstagramDestination.PROFILE -> 4
    }

    fun requestPublish() {
        if (isGuest) {
            showProfileTab = true
        } else {
            showPublishDialog = true
        }
    }

    BackHandler(enabled = currentDestination != InstagramDestination.HOME || showCommunityFeedInHome) {
        when {
            showProfileTab -> showProfileTab = false
            currentDestination == InstagramDestination.HOME && showCommunityFeedInHome -> showCommunityFeedInHome = false
            currentDestination != InstagramDestination.TEAM && currentDestination != InstagramDestination.HOME -> {
                analyzerViewModel.selectTab(NavTab.TEAM)
            }
            else -> analyzerViewModel.openWelcomeHub()
        }
    }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            analyzerViewModel.clearSnackbar()
        }
    }

    LaunchedEffect(communityFeedback) {
        val msg = communityFeedback
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            communityViewModel?.clearFeedback()
        }
    }

    val activeProfile = (profileState as? CommunityDataState.Success)?.data
    val avatarType = activeProfile?.avatarType ?: "trainer"
    val avatarUrl = activeProfile?.avatarUrl ?: TrainerAvatarCatalog.DEFAULT_TRAINER.url

    PokeMetaCanvasBackground {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = colors.textPrimary,
                        contentColor = colors.surfaceCard,
                        actionColor = colors.electricGreenVivid,
                        shape = BentoSubCardShape
                    )
                }
            },
            topBar = {
                InstagramTopBar(
                    state = state,
                    onTapBrand = {
                        showProfileTab = false
                        analyzerViewModel.openWelcomeHub()
                    },
                    onOpenAiCoach = {
                        showProfileTab = false
                        analyzerViewModel.selectTab(NavTab.AI_COACH)
                    },
                    onSelectRegulation = analyzerViewModel::selectRegulation,
                    onOpenCustomRuleset = { showCustomRulesetDialog = true },
                    onSetSpriteMode = analyzerViewModel::setSpriteMode,
                    onToggleShiny = analyzerViewModel::toggleShiny,
                    onToggleDarkTheme = analyzerViewModel::toggleDarkTheme
                )
            },
            bottomBar = {
                InstagramBottomNavBar(
                    selectedSlot = selectedBottomSlot,
                    hasLegalityIssues = state.members.isNotEmpty() && !state.analysis.validation.isCompliant,
                    isGuest = isGuest,
                    profileAvatarType = avatarType,
                    profileAvatarUrl = avatarUrl,
                    onSelectHome = {
                        showProfileTab = false
                        analyzerViewModel.openWelcomeHub()
                    },
                    onSelectTeam = {
                        showProfileTab = false
                        analyzerViewModel.selectTab(NavTab.TEAM)
                    },
                    onOpenCreateSheet = { showCreateSheet = true },
                    onSelectAnalysis = {
                        showProfileTab = false
                        analyzerViewModel.selectTab(lastAnalysisSubTab)
                    },
                    onSelectProfile = { showProfileTab = true }
                )
            },
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // Smooth iOS-inspired directional spring transition between root destinations
                AnimatedContent(
                    targetState = currentDestination,
                    transitionSpec = {
                        val forward = targetState.order >= initialState.order
                        val slideSpec = spring<IntOffset>(
                            dampingRatio = 0.88f,
                            stiffness = Spring.StiffnessMediumLow
                        )
                        val offsetFraction = 0.06f
                        if (forward) {
                            (slideInHorizontally(slideSpec) { (it * offsetFraction).toInt() } +
                                fadeIn(tween(210))) togetherWith
                                (slideOutHorizontally(slideSpec) { -(it * offsetFraction).toInt() } +
                                    fadeOut(tween(150)))
                        } else {
                            (slideInHorizontally(slideSpec) { -(it * offsetFraction).toInt() } +
                                fadeIn(tween(210))) togetherWith
                                (slideOutHorizontally(slideSpec) { (it * offsetFraction).toInt() } +
                                    fadeOut(tween(150)))
                        }
                    },
                    label = "iosRootTransition"
                ) { dest ->
                    when (dest) {
                        InstagramDestination.HOME -> Column(modifier = Modifier.fillMaxSize()) {
                            InstagramHomeModeBar(
                                showCommunityFeed = showCommunityFeedInHome,
                                onSelectCommunity = { showCommunityFeedInHome = true },
                                onSelectStudio = { showCommunityFeedInHome = false }
                            )
                            AnimatedContent(
                                targetState = showCommunityFeedInHome,
                                transitionSpec = {
                                    val slideSpec = spring<IntOffset>(
                                        dampingRatio = 0.88f,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                    val delta = 0.05f
                                    if (targetState) {
                                        (slideInHorizontally(slideSpec) { -(it * delta).toInt() } +
                                            fadeIn(tween(190))) togetherWith
                                            (slideOutHorizontally(slideSpec) { (it * delta).toInt() } +
                                                fadeOut(tween(140)))
                                    } else {
                                        (slideInHorizontally(slideSpec) { (it * delta).toInt() } +
                                            fadeIn(tween(190))) togetherWith
                                            (slideOutHorizontally(slideSpec) { -(it * delta).toInt() } +
                                                fadeOut(tween(140)))
                                    }
                                },
                                label = "homeSubModeTransition",
                                modifier = Modifier.weight(1f)
                            ) { showingCommunity ->
                                if (showingCommunity) {
                                    if (isGuest || feedState == null || currentUser == null || communityViewModel == null) {
                                        GuestAccountPromptCard(title = "Communauté")
                                    } else {
                                        CommunityFeedScreen(
                                            feedState = feedState,
                                            likedPostIds = likedPostIds,
                                            currentUserId = currentUser.uid,
                                            canPublishActiveTeam = state.members.isNotEmpty(),
                                            spriteMode = state.spriteMode,
                                            onOpenPublishSheet = { showPublishDialog = true },
                                            onToggleLike = communityViewModel::toggleLike,
                                            onOpenComments = communityViewModel::openCommentsFor,
                                            onImportTeam = { post ->
                                                showProfileTab = false
                                                analyzerViewModel.loadCommunityTeam(
                                                    title = post.title,
                                                    regulationId = post.regulationId,
                                                    pokepaste = post.pokepaste
                                                )
                                            },
                                            onDeletePost = communityViewModel::deletePost
                                        )
                                    }
                                } else {
                                    WelcomeHubScreen(
                                        state = state,
                                        onCreateEmptyTeam = { analyzerViewModel.startNewEmptyTeam() },
                                        onOpenAiTeamBuilder = { prefill ->
                                            aiBuilderInitialPrompt = prefill.orEmpty()
                                            analyzerViewModel.clearAiTeamGenState()
                                            showAiTeamBuilder = true
                                        },
                                        onOpenImportPokepaste = { showImportExport = true },
                                        onSelectPreloadedTeam = { analyzerViewModel.loadSavedTeam(it) },
                                        onRefreshChampionsRegulation = { analyzerViewModel.refreshChampionsRegulation() }
                                    )
                                }
                            }
                        }

                        InstagramDestination.TEAM -> TeamScreen(
                            state = state,
                            onOpenPokedexForAdd = {
                                replaceSlotIndex = null
                                showPokedexPicker = true
                            },
                            onEditMember = { editingMember = it },
                            onRemoveMember = analyzerViewModel::removeTeamMember,
                            onToggleLock = analyzerViewModel::toggleMemberLock,
                            onToggleTera = analyzerViewModel::toggleSimulateTera,
                            onToggleMega = analyzerViewModel::toggleSimulateMega,
                            onLoadSavedTeam = analyzerViewModel::loadSavedTeam,
                            onOpenImportExport = { showImportExport = true },
                            onOpenShare = { showShareDialog = true },
                            onOpenSaveTeam = { showSaveDialog = true },
                            onOpenSavedTeamsList = { showSavedTeamsDialog = true },
                            onOpenCustomRuleset = { showCustomRulesetDialog = true },
                            onStartNewEmptyTeam = { analyzerViewModel.startNewEmptyTeam() },
                            onOpenAiTeamBuilder = {
                                aiBuilderInitialPrompt = ""
                                analyzerViewModel.clearAiTeamGenState()
                                showAiTeamBuilder = true
                            },
                            onOpenPublishTeam = { requestPublish() },
                            onDismissAiStrategy = { analyzerViewModel.dismissAiStrategyBanner() },
                            onRefreshChampionsRegulation = { analyzerViewModel.refreshChampionsRegulation() }
                        )

                        InstagramDestination.ANALYSIS -> {
                            val initialPage = ANALYSIS_SUB_TABS.indexOf(state.activeTab).coerceAtLeast(0)
                            val pagerState = rememberPagerState(
                                initialPage = initialPage,
                                pageCount = { ANALYSIS_SUB_TABS.size }
                            )

                            // Sync user horizontal swipes back into ViewModel state without racing programmatic tab taps
                            LaunchedEffect(pagerState) {
                                snapshotFlow { pagerState.settledPage }
                                    .distinctUntilChanged()
                                    .drop(1)
                                    .collect { settled ->
                                        val targetTab = ANALYSIS_SUB_TABS[settled]
                                        if (analyzerViewModel.uiState.value.activeTab != targetTab) {
                                            analyzerViewModel.selectTab(targetTab)
                                        }
                                    }
                            }

                            // Single-source programmatic scroll when activeTab changes (from sub-tab tap or top bar)
                            LaunchedEffect(state.activeTab) {
                                val idx = ANALYSIS_SUB_TABS.indexOf(state.activeTab)
                                if (idx >= 0 && pagerState.currentPage != idx) {
                                    pagerState.animateScrollToPage(
                                        page = idx,
                                        animationSpec = spring(
                                            dampingRatio = 0.86f,
                                            stiffness = Spring.StiffnessMediumLow
                                        )
                                    )
                                }
                            }

                            Column(modifier = Modifier.fillMaxSize()) {
                                InstagramAnalysisSubTabBar(
                                    activeTab = ANALYSIS_SUB_TABS[pagerState.targetPage.coerceIn(0, ANALYSIS_SUB_TABS.lastIndex)],
                                    onSelectTab = { tab ->
                                        analyzerViewModel.selectTab(tab)
                                    }
                                )

                                HorizontalPager(
                                    state = pagerState,
                                    beyondViewportPageCount = 1,
                                    modifier = Modifier.weight(1f)
                                ) { page ->
                                    when (ANALYSIS_SUB_TABS[page]) {
                                        NavTab.AFFINITIES -> AffinitiesScreen(
                                            state = state,
                                            onSelectType = analyzerViewModel::selectAffinityType,
                                            onToggleTera = analyzerViewModel::toggleSimulateTera,
                                            onToggleMega = analyzerViewModel::toggleSimulateMega
                                        )

                                        NavTab.SPEED -> SpeedTiersScreen(
                                            state = state,
                                            onToggleTailwind = analyzerViewModel::toggleTailwind,
                                            onToggleOpponentTailwind = analyzerViewModel::toggleOpponentTailwind,
                                            onToggleTrickRoom = analyzerViewModel::toggleTrickRoom,
                                            onSelectWeather = analyzerViewModel::setWeather,
                                            onSelectTerrain = analyzerViewModel::setTerrain
                                        )

                                        NavTab.THREATS -> ThreatsScreen(
                                            state = state,
                                            onRefreshMetaStats = { analyzerViewModel.refreshMetaStats(forceRefresh = true) }
                                        )

                                        NavTab.RECOMMENDATIONS -> RecommendationsScreen(
                                            state = state,
                                            onApplyMicroAdjustment = analyzerViewModel::applyMicroAdjustment,
                                            onApplyReplacement = analyzerViewModel::applyReplacement
                                        )

                                        NavTab.AI_COACH -> AiCoachScreen(
                                            state = state,
                                            onRunAudit = analyzerViewModel::runAiStrategicAudit,
                                            onOpenAiTeamBuilder = {
                                                aiBuilderInitialPrompt = ""
                                                analyzerViewModel.clearAiTeamGenState()
                                                showAiTeamBuilder = true
                                            }
                                        )

                                        else -> Unit
                                    }
                                }
                            }
                        }

                        InstagramDestination.PROFILE -> {
                            if (isGuest || profileState == null || feedState == null || currentUser == null || communityViewModel == null) {
                                GuestAccountPromptCard(title = "Profil Dresseur")
                            } else {
                                ProfileScreen(
                                    profileState = profileState,
                                    feedState = feedState,
                                    likedPostIds = likedPostIds,
                                    currentUserId = currentUser.uid,
                                    userEmail = currentUser.email,
                                    pokedexIndex = state.pokedexIndex,
                                    spriteMode = state.spriteMode,
                                    isSavingProfile = isSavingProfile,
                                    canPublishActiveTeam = state.members.isNotEmpty(),
                                    onSaveProfile = { name, title, bio, avType, avId, avUrl, format, onDone ->
                                        communityViewModel.saveProfile(
                                            displayName = name,
                                            trainerTitle = title,
                                            bio = bio,
                                            avatarType = avType,
                                            avatarId = avId,
                                            avatarUrl = avUrl,
                                            favoriteFormat = format,
                                            onComplete = onDone
                                        )
                                    },
                                    onOpenPublishSheet = { showPublishDialog = true },
                                    onToggleLike = communityViewModel::toggleLike,
                                    onOpenComments = communityViewModel::openCommentsFor,
                                    onImportTeam = { post ->
                                        showProfileTab = false
                                        analyzerViewModel.loadCommunityTeam(
                                            title = post.title,
                                            regulationId = post.regulationId,
                                            pokepaste = post.pokepaste
                                        )
                                    },
                                    onDeletePost = communityViewModel::deletePost,
                                    onSignOut = {
                                        coroutineScope.launch { signOutUser(context) }
                                    }
                                )
                            }
                        }
                    }
                }

                if (state.isLoadingSpeciesDetail) {
                    LinearProgressIndicator(
                        color = colors.electricGreen,
                        trackColor = colors.surfaceMuted,
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                    )
                }
            }
        }
    }

    // Create & Publish Bottom Sheet
    if (showCreateSheet) {
        InstagramCreateSheet(
            canAddPokemonToCurrentTeam = state.members.size < 6,
            canPublishActiveTeam = state.members.isNotEmpty(),
            regulationShortName = state.activeRegulation.shortName,
            onDismiss = { showCreateSheet = false },
            onPublishActiveTeam = { requestPublish() },
            onCreateEmptyTeam = {
                showProfileTab = false
                analyzerViewModel.startNewEmptyTeam()
            },
            onOpenAiTeamBuilder = {
                aiBuilderInitialPrompt = ""
                analyzerViewModel.clearAiTeamGenState()
                showAiTeamBuilder = true
            },
            onAddPokemonToTeam = {
                showProfileTab = false
                analyzerViewModel.selectTab(NavTab.TEAM)
                replaceSlotIndex = null
                showPokedexPicker = true
            },
            onImportPokepaste = { showImportExport = true }
        )
    }

    // Community Publish Team Dialog (only when authenticated)
    if (showPublishDialog && !isGuest && communityViewModel != null) {
        PublishTeamDialog(
            initialTitle = state.teamName,
            members = state.members,
            regulationShortName = state.activeRegulation.shortName,
            overallScore = state.analysis.scores.overall,
            spriteMode = state.spriteMode,
            isPublishing = isPublishing,
            onDismiss = { showPublishDialog = false },
            onPublish = { title, desc, archetype ->
                communityViewModel.publishCurrentTeam(
                    title = title,
                    description = desc,
                    archetypeTag = archetype,
                    members = state.members,
                    regulation = state.activeRegulation,
                    overallScore = state.analysis.scores.overall,
                    onPublished = {
                        showPublishDialog = false
                        showProfileTab = false
                        showCommunityFeedInHome = true
                        analyzerViewModel.openWelcomeHub()
                    }
                )
            }
        )
    }

    // Community Comments Sheet (only when authenticated)
    if (!isGuest && currentUser != null && communityViewModel != null && selectedCommentsPost != null && activeCommentsState != null) {
        CommentsBottomSheet(
            post = selectedCommentsPost,
            commentsState = activeCommentsState,
            currentUserProfile = communityViewModel.currentProfileOrDefault(),
            currentUserId = currentUser.uid,
            isSending = isSendingComment,
            onDismiss = communityViewModel::closeComments,
            onSendComment = { text, onSent ->
                communityViewModel.postComment(selectedCommentsPost.id, text, onSent)
            },
            onDeleteComment = { commentId ->
                communityViewModel.deleteComment(selectedCommentsPost.id, commentId)
            }
        )
    }

    // Standard Tactical Dialogs
    if (showPokedexPicker) {
        PokedexPickerDialog(
            state = state,
            onDismiss = { showPokedexPicker = false },
            onSelectSlug = { slug ->
                showPokedexPicker = false
                analyzerViewModel.addOrReplacePokemonBySlug(slug, replaceSlotIndex)
            }
        )
    }

    editingMember?.let { member ->
        val slotIdx = state.members.indexOfFirst { it.uid == member.uid }.takeIf { it >= 0 }
        PokemonSlotEditorDialog(
            member = member,
            state = state,
            onDismiss = { editingMember = null },
            onChangeSpecies = {
                editingMember = null
                replaceSlotIndex = slotIdx
                showPokedexPicker = true
            },
            onSave = { updated ->
                analyzerViewModel.updateTeamMember(updated)
                editingMember = null
            }
        )
    }

    if (showImportExport) {
        ShowdownImportExportDialog(
            currentExportText = analyzerViewModel.exportPokepaste(),
            onDismiss = { showImportExport = false },
            onImport = { raw ->
                showProfileTab = false
                analyzerViewModel.importPokepaste(raw)
            }
        )
    }

    if (showShareDialog) {
        ShareTeamDialog(
            shareLink = analyzerViewModel.generateShareLink(),
            pokepaste = analyzerViewModel.exportPokepaste(),
            onDismiss = { showShareDialog = false },
            onImportLink = { code ->
                showProfileTab = false
                analyzerViewModel.importShareLink(code)
            }
        )
    }

    if (showSaveDialog) {
        SaveTeamDialog(
            initialName = state.teamName,
            canOverwriteExisting = state.activeTeamId.isNotBlank() && !state.activeTeamId.startsWith("preset_"),
            onDismiss = { showSaveDialog = false },
            onSave = { name, asCopy -> analyzerViewModel.saveCurrentTeamAs(name, asCopy) }
        )
    }

    if (showSavedTeamsDialog) {
        SavedTeamsListDialog(
            teams = state.savedTeams,
            activeTeamId = state.activeTeamId,
            onDismiss = { showSavedTeamsDialog = false },
            onSelect = { team ->
                showProfileTab = false
                analyzerViewModel.loadSavedTeam(team)
            },
            onDuplicate = analyzerViewModel::duplicateSavedTeam,
            onRename = analyzerViewModel::renameSavedTeam,
            onDelete = analyzerViewModel::deleteSavedTeam
        )
    }

    if (showCustomRulesetDialog) {
        CustomRulesetDialog(
            currentCustom = state.customRegulation,
            onDismiss = { showCustomRulesetDialog = false },
            onApply = analyzerViewModel::updateCustomRegulation
        )
    }

    if (showAiTeamBuilder) {
        AiTeamBuilderDialog(
            state = state,
            initialPrompt = aiBuilderInitialPrompt,
            onDismiss = {
                showAiTeamBuilder = false
                analyzerViewModel.clearAiTeamGenState()
            },
            onGenerate = { prompt ->
                showProfileTab = false
                analyzerViewModel.generateTeamWithAi(prompt)
            }
        )
    }
}
