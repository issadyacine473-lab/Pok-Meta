package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.configureAppCheck
import com.example.data.CloudSyncRepository
import com.example.data.CommunityRepository
import com.example.engine.ShowdownParser
import com.example.firebase.authStateFlow
import com.example.firebase.signOutUser
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.dialogs.*
import com.example.ui.screens.*
import com.example.ui.theme.*
import com.example.viewmodel.AnalyzerViewModel
import com.example.viewmodel.CommunityViewModel
import com.example.viewmodel.OnboardingGateState
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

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

        val deepLinkTeamCode = intent?.takeIf { it.action == Intent.ACTION_VIEW }
            ?.dataString?.takeIf(ShowdownParser::isTeamLink)

        setContent {
            val analyzerViewModel: AnalyzerViewModel = viewModel()
            val state by analyzerViewModel.uiState.collectAsStateWithLifecycle()

            val dark = when (state.display.appearance) {
                Appearance.SYSTEM -> androidx.compose.foundation.isSystemInDarkTheme()
                Appearance.LIGHT -> false
                Appearance.DARK -> true
            }
            var linkHandled by rememberSaveable { mutableStateOf(false) }
            val pendingLink = deepLinkTeamCode?.takeIf { !linkHandled && state.libraryReady }
            if (pendingLink != null) {
                AlertDialog(
                    onDismissRequest = { linkHandled = true },
                    title = { Text("Importer cette équipe ?") },
                    text = {
                        Text(if (state.hasUnsavedChanges) {
                            "Cette équipe provient d’un lien externe. L’import remplacera ton brouillon actuel."
                        } else {
                            "Cette équipe provient d’un lien externe. Elle sera ouverte dans un nouveau brouillon."
                        })
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            linkHandled = true
                            analyzerViewModel.importShareLink(pendingLink)
                        }) { Text("Importer") }
                    },
                    dismissButton = { TextButton(onClick = { linkHandled = true }) { Text("Annuler") } }
                )
            }

            LaunchedEffect(dark) {
                val style = if (dark) {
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
            val auth = remember {
                runCatching {
                    if (FirebaseApp.getApps(this@MainActivity).isNotEmpty()) Firebase.auth else null
                }.getOrNull()
            }
            if (auth == null) {
                // A local Android build or emulator without Play/Firebase config runs directly offline.
                PokeMetaAppTheme(
                    darkTheme = dark,
                    options = state.display,
                    isProActive = false
                ) { PokeMetaApp(analyzerViewModel) }
                return@setContent
            }
            val initialUser = remember(auth) { runCatching { auth.currentUser }.getOrNull() }
            val currentUser by remember(auth) {
                auth.authStateFlow()
            }.collectAsStateWithLifecycle(initialValue = initialUser)

            var isGuestMode by rememberSaveable { mutableStateOf(false) }

            LaunchedEffect(currentUser) {
                if (currentUser != null) {
                    isGuestMode = false
                } else {
                    analyzerViewModel.onUserSignedOut()
                }
            }

            PokeMetaAppTheme(
                darkTheme = dark,
                options = state.display,
                isProActive = false
            ) {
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
                            PokeMetaApp(
                                currentUser = null,
                                communityViewModel = null,
                                viewModel = analyzerViewModel,
                                hasFirebase = true
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PokeMetaAuthenticatedShell(
    currentUser: FirebaseUser,
    analyzerViewModel: AnalyzerViewModel
) {
    val context = LocalContext.current
    val firestore = remember(currentUser.uid) {
        val dbId = context.getString(R.string.firestore_database_id)
        FirebaseFirestore.getInstance(dbId)
    }
    val cloudSyncRepository = remember(currentUser.uid, firestore) {
        CloudSyncRepository(firestore, currentUser.uid)
    }

    // Load user's synced preferences & first-login personalization state
    LaunchedEffect(currentUser.uid, cloudSyncRepository) {
        analyzerViewModel.onUserSignedIn(currentUser.uid, cloudSyncRepository)
    }

    val state by analyzerViewModel.uiState.collectAsStateWithLifecycle()
    val colors = PokeMetaTheme.colors

    AnimatedContent(
        targetState = when {
            state.syncedAccountUid != currentUser.uid -> "loading"
            state.onboardingState is OnboardingGateState.Loading -> "loading"
            state.onboardingState is OnboardingGateState.NeedsOnboarding -> "onboarding"
            else -> "app"
        },
        transitionSpec = {
            fadeIn(tween(if (state.display.animations) 220 else 0)) togetherWith
                fadeOut(tween(if (state.display.animations) 160 else 0))
        },
        label = "authenticatedOnboardingGate"
    ) { gateKey ->
        when (gateKey) {
            "loading" -> {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = colors.canvasBg
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(28.dp),
                                strokeWidth = 2.5.dp,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "Chargement de ton espace…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }

            "onboarding" -> {
                val step = (state.onboardingState as? OnboardingGateState.NeedsOnboarding)?.step ?: 0
                FirstLoginOnboardingScreen(
                    currentStep = step,
                    selectedAppearance = state.display.appearance,
                    selectedSpriteMode = state.spriteMode,
                    isSaving = state.isCompletingOnboarding,
                    onSelectAppearance = { mode ->
                        analyzerViewModel.configure(
                            state.display.copy(
                                appearance = mode,
                                proTheme = AppThemeId.DEFAULT
                            )
                        )
                    },
                    onSelectSpriteMode = analyzerViewModel::setSpriteMode,
                    onStepChange = analyzerViewModel::updateOnboardingStep,
                    onComplete = analyzerViewModel::completeFirstLoginOnboarding
                )
            }

            else -> {
                val communityViewModel: CommunityViewModel = viewModel(
                    key = currentUser.uid,
                    factory = viewModelFactory {
                        initializer {
                            CommunityViewModel(
                                repository = CommunityRepository(firestore, currentUser.uid),
                                currentUserId = currentUser.uid,
                                defaultDisplayName = currentUser.displayName.orEmpty()
                            )
                        }
                    }
                )
                PokeMetaApp(
                    currentUser = currentUser,
                    communityViewModel = communityViewModel,
                    cloudSyncRepository = cloudSyncRepository,
                    viewModel = analyzerViewModel,
                    hasFirebase = true
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PokeMetaApp(
    viewModel: AnalyzerViewModel = viewModel(),
    currentUser: FirebaseUser? = null,
    communityViewModel: CommunityViewModel? = null,
    cloudSyncRepository: CloudSyncRepository? = null,
    hasFirebase: Boolean = false
) {
    val colors = PokeMetaTheme.colors
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val context = LocalContext.current
    val isGuest = currentUser == null || communityViewModel == null
    val coroutineScope = rememberCoroutineScope()
    var showPublishDialog by remember { mutableStateOf(false) }
    val profileState = communityViewModel?.profileState?.collectAsStateWithLifecycle()?.value
    val feedState = communityViewModel?.feedState?.collectAsStateWithLifecycle()?.value
    val likedPostIds = communityViewModel?.likedPostIds?.collectAsStateWithLifecycle()?.value ?: emptySet()
    val selectedCommentsPost = communityViewModel?.selectedCommentsPost?.collectAsStateWithLifecycle()?.value
    val activeCommentsState = communityViewModel?.activeCommentsState?.collectAsStateWithLifecycle()?.value
    val isSavingProfile = communityViewModel?.isSavingProfile?.collectAsStateWithLifecycle()?.value ?: false
    val isPublishing = communityViewModel?.isPublishing?.collectAsStateWithLifecycle()?.value ?: false
    val isSendingComment = communityViewModel?.isSendingComment?.collectAsStateWithLifecycle()?.value ?: false
    val communityFeedback = communityViewModel?.feedbackMessage?.collectAsStateWithLifecycle()?.value

    LaunchedEffect(communityFeedback) {
        val msg = communityFeedback
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            communityViewModel.clearFeedback()
        }
    }

    // Modal dialog states
    var showPokedexPicker by remember { mutableStateOf(false) }
    var replaceSlotIndex by remember { mutableStateOf<Int?>(null) }
    var editSection by remember { mutableIntStateOf(0) }
    var editingMember by remember { mutableStateOf<TeamMember?>(null) }
    var showImportExport by remember { mutableStateOf(false) }
    var showShareDialog by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showCustomRulesetDialog by remember { mutableStateOf(false) }
    var showAiTeamBuilder by remember { mutableStateOf(false) }
    var showAiUnavailable by remember { mutableStateOf(false) }
    var panel by rememberSaveable { mutableStateOf<Panel?>(null) }
    var isDeletingAccount by remember { mutableStateOf(false) }
    var editingTeam by remember { mutableStateOf<Pair<TeamAction, SavedTeam>?>(null) }
    var coverFor by remember { mutableStateOf<SavedTeam?>(null) }
    var sharingTeam by remember { mutableStateOf<SavedTeam?>(null) }
    var pendingReplacement by remember { mutableStateOf<(() -> Unit)?>(null) }
    var historyOpen by rememberSaveable(state.activeTeamId) { mutableStateOf(false) }
    var restoreId by rememberSaveable(state.activeTeamId) { mutableStateOf<String?>(null) }
    val screenStates = rememberSaveableStateHolder()
    val library = remember(state.savedTeams) { TeamLibrary(state.savedTeams) }
    val homeList = rememberLazyListState()

    fun openHome() {
        if (!state.showWelcomeHub) {
            viewModel.openWelcomeHub()
        } else {
            coroutineScope.launch {
                if (state.display.animations) homeList.animateScrollToItem(0)
                else homeList.scrollToItem(0)
            }
        }
    }

    fun replaceEditor(action: () -> Unit) {
        if (state.hasUnsavedChanges) pendingReplacement = action else action()
    }

    fun openPost(post: TeamPost) {
        replaceEditor {
            panel = null
            viewModel.loadCommunityTeam(post.title, post.regulationId, post.pokepaste)
        }
    }

    fun requestPublish() {
        if (isGuest) {
            panel = null
            viewModel.selectTab(NavTab.PROFILE)
        } else {
            showPublishDialog = true
        }
    }

    fun openTeam(team: SavedTeam, analyze: Boolean = false) {
        if (team.id == state.activeTeamId) {
            viewModel.selectTab(if (analyze) state.lastAnalysisTab else NavTab.TEAM)
        } else {
            replaceEditor {
                viewModel.loadSavedTeam(team)
                if (analyze) viewModel.selectTab(state.lastAnalysisTab)
            }
        }
    }

    fun teamAction(action: TeamAction, team: SavedTeam) {
        val template = panel == Panel.TEMPLATES
        if (action == TeamAction.OPEN || action == TeamAction.ANALYZE) panel = null
        when (action) {
            TeamAction.PIN -> viewModel.pin(team.id)
            TeamAction.COVER -> coverFor = team
            TeamAction.ANALYZE -> openTeam(team, true)
            TeamAction.OPEN -> if (template || team.isExample) replaceEditor { viewModel.createFromTemplate(team) } else openTeam(team)
            TeamAction.COPY -> viewModel.duplicateSavedTeam(team.id)
            TeamAction.DELETE, TeamAction.RENAME -> editingTeam = action to team
            TeamAction.SHARE -> {
                sharingTeam = team
                showShareDialog = true
            }
        }
    }

    fun shortcut(action: Shortcut) {
        panel = null
        when (action) {
            Shortcut.NEW -> replaceEditor { viewModel.startNewEmptyTeam() }
            Shortcut.AI -> if (!hasFirebase) {
                showAiUnavailable = true
            } else {
                viewModel.clearAiTeamGenState()
                showAiTeamBuilder = true
            }
            Shortcut.IMPORT -> showImportExport = true
            Shortcut.RULES -> panel = Panel.RULES
        }
    }

    // BackHandler: secondary tab -> TEAM tab -> Welcome Hub
    BackHandler(enabled = !state.showWelcomeHub) {
        if (state.activeTab != NavTab.TEAM) {
            viewModel.selectTab(NavTab.TEAM)
        } else {
            viewModel.openWelcomeHub()
        }
    }

    LaunchedEffect(state.snackbarMessage, state.undoVersionId) {
        val msg = state.snackbarMessage ?: return@LaunchedEffect
        val versionId = state.undoVersionId
        val result = snackbarHostState.showSnackbar(
            message = msg,
            actionLabel = if (versionId != null) "Annuler" else null,
            duration = if (versionId != null) SnackbarDuration.Long else SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed && versionId != null) restoreId = versionId
        viewModel.clearSnackbar()
    }

    if (historyOpen) {
        TeamHistorySheet(state, onDismiss = { historyOpen = false }, onSelect = { restoreId = it })
    }
    state.history.firstOrNull { it.id == restoreId }?.let { version ->
        RestoreTeamDialog(state, version, onDismiss = { restoreId = null }) {
            restoreId = null
            historyOpen = false
            viewModel.restoreVersion(version.id)
        }
    }

    Scaffold(
        containerColor = colors.canvasBg,
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (state.libraryReady) {
                PokeMetaHeader(
                    state = state,
                    onHome = ::openHome,
                    onPanel = { panel = it },
                    onTab = viewModel::selectTab,
                    onCommunity = if (hasFirebase) ({ panel = Panel.COMMUNITY }) else null
                )
            }
        },
        bottomBar = {
            if (state.libraryReady) PokeMetaBottomBar(state, ::openHome, viewModel::selectTab) {
                panel = Panel.CREATE
            }
        }
    ) { innerPadding ->
        Box(Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding)
            .wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = 760.dp).fillMaxWidth()) {
            Crossfade(
                targetState = when {
                    state.showWelcomeHub -> null
                    state.activeTab in analysisTabs -> NavTab.AFFINITIES
                    else -> state.activeTab
                },
                animationSpec = tween(if (state.display.animations) 190 else 0), label = "destination"
            ) { tab ->
                screenStates.SaveableStateProvider(tab?.name ?: "home") {
                    when (tab) {
                        null -> WelcomeHubScreen(
                            state, library, ::teamAction, ::shortcut,
                            listState = homeList,
                            onAll = { panel = Panel.LIBRARY },
                            onCreate = { panel = Panel.CREATE },
                            onResume = { viewModel.selectTab(NavTab.TEAM) },
                            onTemplates = { panel = Panel.TEMPLATES },
                            onCommunity = if (hasFirebase) ({ panel = Panel.COMMUNITY }) else null
                        )
                        NavTab.TEAM -> TeamScreen(
                            state = state,
                            onOpenPokedexForAdd = {
                                replaceSlotIndex = null
                                showPokedexPicker = true
                            },
                            onEditMember = { member, page -> editingMember = member; editSection = page },
                            onUpdate = viewModel::updateTeamMember,
                            onMove = viewModel::reorder,
                            onRemoveMember = viewModel::removeTeamMember,
                            onToggleLock = viewModel::toggleMemberLock,
                            onToggleTera = viewModel::toggleSimulateTera,
                            onToggleMega = viewModel::toggleSimulateMega,
                            onOpenImportExport = { showImportExport = true },
                            onOpenShare = { showShareDialog = true },
                            onOpenSaveTeam = { showSaveDialog = true },
                            onOpenHistory = { historyOpen = true },
                            onOpenSavedTeamsList = { panel = Panel.LIBRARY },
                            onOpenCustomRuleset = { showCustomRulesetDialog = true },
                            onStartNewEmptyTeam = { shortcut(Shortcut.NEW) },
                            onOpenAiTeamBuilder = { shortcut(Shortcut.AI) },
                            onOpenPublishTeam = if (hasFirebase) ::requestPublish else null,
                            onDismissAiStrategy = { viewModel.dismissAiStrategyBanner() },
                            onRefreshChampionsRegulation = { viewModel.refreshChampionsRegulation() },
                            onReplaceMemberSlot = { idx ->
                                replaceSlotIndex = idx
                                showPokedexPicker = true
                            },
                            onAdaptTeamToFormat = { viewModel.adaptCurrentTeamToActiveRegulation() },
                            onSelectRegulation = { viewModel.selectRegulation(it) }
                        )

                        NavTab.AFFINITIES, NavTab.SPEED, NavTab.THREATS, NavTab.RECOMMENDATIONS, NavTab.AI_COACH -> {
                            val tabs = analysisTabs.keys.toList()
                            val initialPage = tabs.indexOf(state.activeTab).coerceAtLeast(0)
                            val pagerState = rememberPagerState(
                                initialPage = initialPage,
                                pageCount = { tabs.size }
                            )

                            // Sync user horizontal swipes back into ViewModel state without racing programmatic tab taps
                            LaunchedEffect(pagerState) {
                                snapshotFlow { pagerState.settledPage }
                                    .distinctUntilChanged()
                                    .drop(1)
                                    .collect { settled ->
                                        val targetTab = tabs[settled]
                                        val current = viewModel.uiState.value
                                        if (!current.showWelcomeHub && current.activeTab in tabs && current.activeTab != targetTab) {
                                            viewModel.selectTab(targetTab)
                                        }
                                    }
                            }

                            // Single-source programmatic scroll when activeTab changes (from sub-tab tap or top bar)
                            LaunchedEffect(state.activeTab) {
                                val idx = tabs.indexOf(state.activeTab)
                                if (idx >= 0 && pagerState.currentPage != idx) {
                                    if (!state.display.animations) pagerState.scrollToPage(idx)
                                    else pagerState.animateScrollToPage(
                                        page = idx,
                                        animationSpec = spring(
                                            dampingRatio = 0.86f,
                                            stiffness = Spring.StiffnessMediumLow
                                        )
                                    )
                                }
                            }

                            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { index ->
                                when (tabs[index]) {
                                    NavTab.AFFINITIES -> AffinitiesScreen(
                                        state = state,
                                        onSelectType = viewModel::selectAffinityType,
                                        onToggleTera = viewModel::toggleSimulateTera,
                                        onToggleMega = viewModel::toggleSimulateMega
                                    )

                                    NavTab.SPEED -> SpeedTiersScreen(
                                        state = state,
                                        onToggleTailwind = viewModel::toggleTailwind,
                                        onToggleOpponentTailwind = viewModel::toggleOpponentTailwind,
                                        onToggleTrickRoom = viewModel::toggleTrickRoom,
                                        onSelectWeather = viewModel::setWeather,
                                        onSelectTerrain = viewModel::setTerrain
                                    )

                                    NavTab.THREATS -> ThreatsScreen(
                                        state = state,
                                        onRefreshMetaStats = { viewModel.refreshMetaStats(forceRefresh = true) }
                                    )

                                    NavTab.RECOMMENDATIONS -> RecommendationsScreen(
                                        state = state,
                                        onApplyMicroAdjustment = viewModel::applyMicroAdjustment,
                                        onOpenHistory = { historyOpen = true },
                                        onApplyReplacement = viewModel::applyReplacement
                                    )

                                    NavTab.AI_COACH -> AiCoachScreen(
                                        state = state,
                                        cloudAvailable = hasFirebase,
                                        onNavigate = viewModel::selectTab,
                                        onTrain = { editSection = 1; editingMember = it },
                                        onRunAudit = {
                                            if (hasFirebase) viewModel.runAiStrategicAudit() else showAiUnavailable = true
                                        },
                                        onOpenAiTeamBuilder = { shortcut(Shortcut.AI) }
                                    )

                                    else -> Unit
                                }
                            }
                        }

                        NavTab.PROFILE -> {
                            if (!hasFirebase) {
                                Text(
                                    "Le profil et le partage public nécessitent une configuration Firebase.",
                                    Modifier.padding(24.dp),
                                    color = colors.textPrimary
                                )
                            } else if (isGuest || profileState == null || feedState == null) {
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
                                    onSaveProfile = { name, title, bio, avType, avId, avUrl, format, bType, bId, bUrl, onDone ->
                                        communityViewModel.saveProfile(
                                            displayName = name,
                                            trainerTitle = title,
                                            bio = bio,
                                            avatarType = avType,
                                            avatarId = avId,
                                            avatarUrl = avUrl,
                                            favoriteFormat = format,
                                            bannerType = bType,
                                            bannerId = bId,
                                            bannerUrl = bUrl,
                                            onComplete = onDone
                                        )
                                    },
                                    onOpenPublishSheet = { showPublishDialog = true },
                                    onToggleLike = communityViewModel::toggleLike,
                                    onOpenComments = communityViewModel::openCommentsFor,
                                    onImportTeam = ::openPost,
                                    onDeletePost = communityViewModel::deletePost,
                                    onSignOut = {
                                        coroutineScope.launch { signOutUser(context) }
                                    }
                                )
                            }
                        }
                    }
                }
            }
            if (state.isLoadingSpeciesDetail || (state.isAnalyzing && !state.showWelcomeHub && state.activeTab in analysisTabs)) {
                LinearProgressIndicator(color = colors.electricGreen, trackColor = colors.surfaceMuted,
                    modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter))
            }
        }
    }

    if (panel == Panel.COMMUNITY) {
        BackHandler { panel = null }
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = colors.canvasBg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = colors.canvasBg,
                        titleContentColor = colors.textPrimary,
                        navigationIconContentColor = colors.textPrimary,
                        actionIconContentColor = colors.textPrimary
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = { panel = null },
                            modifier = Modifier.testTag("btn_close_community_panel")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Retour"
                            )
                        }
                    },
                    title = {
                        Text(
                            text = "Communauté",
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    actions = {
                        if (hasFirebase) {
                            IconButton(
                                onClick = {
                                    panel = null
                                    viewModel.selectTab(NavTab.PROFILE)
                                },
                                modifier = Modifier.testTag("btn_switch_to_profile")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Person,
                                    contentDescription = "Mon profil"
                                )
                            }
                        }
                    }
                )
                HorizontalDivider(color = colors.hairline)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .wrapContentWidth(Alignment.CenterHorizontally)
                        .widthIn(max = 760.dp)
                        .fillMaxWidth()
                ) {
                    if (isGuest || feedState == null) {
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
                            onImportTeam = ::openPost,
                            onDeletePost = communityViewModel::deletePost,
                            onReportPost = communityViewModel::reportPost,
                            onBlockUser = communityViewModel::blockUser
                        )
                    }
                }
            }
        }
    } else if (panel == Panel.LEGAL) {
        BackHandler { panel = null }
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = colors.canvasBg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = colors.canvasBg,
                        titleContentColor = colors.textPrimary,
                        navigationIconContentColor = colors.textPrimary,
                        actionIconContentColor = colors.textPrimary
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = { panel = null },
                            modifier = Modifier.testTag("btn_close_legal_panel")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Retour"
                            )
                        }
                    },
                    title = {
                        Text(
                            text = "Mentions légales & données",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                )
                HorizontalDivider(color = colors.hairline)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .wrapContentWidth(Alignment.CenterHorizontally)
                        .widthIn(max = 760.dp)
                        .fillMaxWidth()
                ) {
                    LegalAndCreditsScreen(
                        isSignedIn = currentUser != null,
                        isDeletingAccount = isDeletingAccount,
                        onExportPersonalDataJson = viewModel::exportPersonalDataJson,
                        onDeleteAccount = {
                            if (currentUser == null || isDeletingAccount) return@LegalAndCreditsScreen
                            coroutineScope.launch {
                                isDeletingAccount = true
                                cloudSyncRepository?.deleteAllPrivateUserData()
                                val authDeleteOk = runCatching {
                                    currentUser.delete().await()
                                }.isSuccess
                                if (!authDeleteOk) {
                                    signOutUser(context)
                                }
                                isDeletingAccount = false
                                panel = null
                                viewModel.showFeedback("Données cloud supprimées et session fermée.")
                            }
                        },
                        onFeedback = viewModel::showFeedback
                    )
                }
            }
        }
    } else {
        panel?.let { current ->
            ModalBottomSheet(
                onDismissRequest = { panel = null },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = colors.canvasBg, contentColor = colors.textPrimary
            ) {
                when (current) {
                    Panel.CREATE -> CreateOptions(
                        cloudAvailable = hasFirebase,
                        onNew = { shortcut(Shortcut.NEW) }, onGenerate = { shortcut(Shortcut.AI) },
                        onImport = { shortcut(Shortcut.IMPORT) }, onTemplate = { panel = Panel.TEMPLATES },
                        onAdd = if (state.members.size < 6) ({
                            panel = null
                            viewModel.selectTab(NavTab.TEAM)
                            replaceSlotIndex = null
                            showPokedexPicker = true
                        }) else null,
                        onPublish = if (hasFirebase && state.members.isNotEmpty()) (::requestPublish) else null
                    )
                    Panel.PREFERENCES -> Preferences(
                        state = state,
                        configure = viewModel::configure,
                        onShiny = viewModel::toggleShiny,
                        onMode = viewModel::setSpriteMode,
                        onProfile = if (hasFirebase) ({
                            panel = null
                            viewModel.selectTab(NavTab.PROFILE)
                        }) else null,
                        onOpenLegal = { panel = Panel.LEGAL }
                    )
                    Panel.RULES -> RegulationOptions(
                        state, viewModel::refreshChampionsRegulation,
                        onSelect = { panel = null; viewModel.selectRegulation(it) },
                        onCustom = { panel = null; showCustomRulesetDialog = true }
                    )
                    Panel.LIBRARY, Panel.TEMPLATES -> TeamLibraryPanel(
                        library, state, current == Panel.TEMPLATES, ::teamAction
                    )
                    Panel.COMMUNITY, Panel.PROFILE, Panel.LEGAL -> Unit
                }
            }
        }
    }

    coverFor?.let { team ->
        CoverPicker(team, state, onDismiss = { coverFor = null }) { uid ->
            viewModel.chooseCover(team.id, uid)
            coverFor = null
        }
    }

    editingTeam?.let { (action, team) ->
        TeamEditDialog(action, team, { editingTeam = null }, viewModel::renameSavedTeam, viewModel::deleteSavedTeam)
    }

    // Community Publish Team Dialog (only when authenticated)
    if (showPublishDialog && !isGuest) {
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
                        panel = Panel.COMMUNITY
                        viewModel.openWelcomeHub()
                    }
                )
            }
        )
    }

    // Community Comments Sheet (only when authenticated)
    if (!isGuest && selectedCommentsPost != null && activeCommentsState != null) {
        CommentsBottomSheet(
            post = selectedCommentsPost,
            commentsState = activeCommentsState,
            currentUserProfile = communityViewModel.currentProfileOrDefault(),
            currentUserId = currentUser.uid,
            isSending = isSendingComment,
            onDismiss = communityViewModel::closeComments,
            onSendComment = { text, onSent ->
                communityViewModel.postComment(selectedCommentsPost.id, text, onSent = onSent)
            },
            onDeleteComment = { commentId ->
                communityViewModel.deleteComment(selectedCommentsPost.id, commentId)
            },
            pokedexIndex = state.pokedexIndex,
            spriteMode = state.spriteMode,
            activeTeamPokepaste = viewModel.exportPokepaste(),
            onSendRichComment = { text, gifUrl, correction, onSent ->
                communityViewModel.postComment(
                    postId = selectedCommentsPost.id,
                    text = text,
                    gifUrl = gifUrl,
                    correction = correction,
                    onSent = onSent
                )
            },
            onApplyCorrection = { comment ->
                val targetPost = selectedCommentsPost
                replaceEditor {
                    communityViewModel.closeComments()
                    panel = null
                    viewModel.applyCommunityCommentCorrection(targetPost, comment)
                }
            }
        )
    }

    // Dialogs
    if (showPokedexPicker) {
        PokedexPickerDialog(
            state = state,
            onDismiss = { showPokedexPicker = false },
            onSelectSlug = { slug ->
                showPokedexPicker = false
                viewModel.addOrReplacePokemonBySlug(slug, replaceSlotIndex)
            }
        )
    }

    editingMember?.let { member ->
        val slotIdx = state.members.indexOfFirst { it.uid == member.uid }.takeIf { it >= 0 }
        PokemonSlotEditorDialog(
            initialSection = editSection,
            member = member,
            state = state,
            onDismiss = { editingMember = null },
            onChangeSpecies = {
                editingMember = null
                replaceSlotIndex = slotIdx
                showPokedexPicker = true
            },
            onSave = { updated ->
                viewModel.updateTeamMember(updated)
                editingMember = null
            }
        )
    }

    if (showImportExport) {
        ShowdownImportExportDialog(
            currentExportText = viewModel.exportPokepaste(),
            onDismiss = { showImportExport = false },
            onImport = { text, complete ->
                replaceEditor { complete(viewModel.importPokepaste(text)) }
            }
        )
    }

    if (showShareDialog) {
        ShareTeamDialog(
            shareLink = viewModel.generateShareLink(sharingTeam),
            pokepaste = viewModel.exportPokepaste(sharingTeam),
            onDismiss = { showShareDialog = false; sharingTeam = null },
            onImportLink = { code, complete ->
                replaceEditor {
                    val success = viewModel.importShareLink(code)
                    if (success) panel = null
                    complete(success)
                }
            }
        )
    }

    if (showSaveDialog) {
        SaveTeamDialog(
            initialName = state.teamName,
            canOverwriteExisting = state.activeTeamId.isNotBlank() && !state.activeTeamId.startsWith("preset_"),
            onDismiss = { showSaveDialog = false },
            onSave = { name, asCopy -> viewModel.saveCurrentTeamAs(name, asCopy) }
        )
    }

    if (showCustomRulesetDialog) {
        CustomRulesetDialog(
            currentCustom = state.customRegulation,
            onDismiss = { showCustomRulesetDialog = false },
            onApply = viewModel::updateCustomRegulation
        )
    }

    if (showAiTeamBuilder) {
        AiTeamBuilderDialog(
            state = state,
            onDismiss = {
                showAiTeamBuilder = false
                viewModel.clearAiTeamGenState()
            },
            onGenerate = { prompt ->
                if (hasFirebase) viewModel.generateTeamWithAi(prompt)
                else showAiUnavailable = true
            }
        )
    }

    if (showAiUnavailable) {
        AlertDialog(
            onDismissRequest = { showAiUnavailable = false },
            title = { Text("IA indisponible dans cette version") },
            text = { Text("La génération et le coach ont besoin de Firebase. Tu peux toujours créer, importer et analyser tes équipes sur cet appareil.") },
            confirmButton = {
                TextButton(onClick = { showAiUnavailable = false }) { Text("Compris") }
            }
        )
    }

    pendingReplacement?.let { replace ->
        AlertDialog(
            onDismissRequest = { pendingReplacement = null },
            title = { Text("Remplacer le brouillon ?") },
            text = { Text("Les modifications non enregistrées de « ${state.teamName} » seront perdues.") },
            confirmButton = {
                TextButton(onClick = { pendingReplacement = null; replace() }) { Text("Continuer") }
            },
            dismissButton = {
                TextButton(onClick = { pendingReplacement = null }) { Text("Annuler") }
            }
        )
    }
}
