package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.data.RegulationsCatalog
import com.example.model.NavTab
import com.example.model.SpriteMode
import com.example.model.TeamMember
import com.example.ui.components.PokeMetaCanvasBackground
import com.example.ui.components.PokeMetaLogoMark
import com.example.ui.components.bounceClick
import com.example.ui.dialogs.*
import com.example.ui.screens.*
import com.example.ui.theme.*
import com.example.viewmodel.AnalyzerViewModel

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

        setContent {
            val viewModel: AnalyzerViewModel = viewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()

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

            PokeMetaAppTheme(darkTheme = state.isDarkTheme) {
                PokeMetaApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun PokeMetaApp(
    viewModel: AnalyzerViewModel = viewModel()
) {
    val colors = PokeMetaTheme.colors
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    // Modal dialog states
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
    var regDropdownOpen by remember { mutableStateOf(false) }

    // BackHandler: secondary tab -> TEAM tab -> Welcome Hub
    BackHandler(enabled = !state.showWelcomeHub) {
        if (state.activeTab != NavTab.TEAM) {
            viewModel.selectTab(NavTab.TEAM)
        } else {
            viewModel.openWelcomeHub()
        }
    }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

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
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    colors.surfaceCard.copy(alpha = if (colors.isDark) 0.96f else 0.94f),
                                    colors.canvasBg.copy(alpha = 0.90f)
                                )
                            )
                        )
                        .statusBarsPadding()
                ) {
                    // Row 1: Signature PokéMeta Pro Brand + Regulation Pill + Light/Dark Toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(PillShape)
                                .clickable(enabled = !state.showWelcomeHub) { viewModel.openWelcomeHub() }
                                .padding(vertical = 2.dp)
                                .testTag("header_brand_home")
                        ) {
                            PokeMetaLogoMark(size = 32.dp)
                            Column {
                                Text(
                                    text = buildAnnotatedString {
                                        withStyle(SpanStyle(color = colors.textPrimary, fontWeight = FontWeight.ExtraBold)) {
                                            append("Poké")
                                        }
                                        withStyle(SpanStyle(color = colors.electricGreen, fontWeight = FontWeight.ExtraBold)) {
                                            append("Meta")
                                        }
                                    },
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        letterSpacing = (-0.5).sp
                                    ),
                                    maxLines = 1
                                )
                                Text(
                                    text = if (state.showWelcomeHub) "PRO STRATEGY HUB" else "← Accueil & Création",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.5.sp,
                                        letterSpacing = 0.6.sp
                                    ),
                                    color = if (state.showWelcomeHub) colors.electricGreenDeep else colors.mauve,
                                    maxLines = 1
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // High-contrast Regulation Pill with live emerald dot
                            Box {
                                Surface(
                                    modifier = Modifier
                                        .shadow(
                                            elevation = if (colors.isDark) 4.dp else 6.dp,
                                            shape = PillShape,
                                            ambientColor = colors.electricGreen.copy(alpha = 0.25f)
                                        )
                                        .clip(PillShape)
                                        .bounceClick { regDropdownOpen = true }
                                        .testTag("regulation_selector"),
                                    shape = PillShape,
                                    color = colors.surfaceCard,
                                    border = BorderStroke(1.1.dp, colors.electricGreen.copy(alpha = 0.45f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 10.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(colors.electricGreenVivid)
                                        )
                                        Text(
                                            text = state.activeRegulation.shortName,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        Icon(
                                            Icons.Default.KeyboardArrowDown,
                                            contentDescription = "Changer la réglementation",
                                            tint = colors.electricGreen,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }

                                DropdownMenu(
                                    expanded = regDropdownOpen,
                                    onDismissRequest = { regDropdownOpen = false },
                                    modifier = Modifier.width(260.dp)
                                ) {
                                    RegulationsCatalog.ALL_PRESETS.forEach { preset ->
                                        val isSel = preset.id == state.activeRegulation.id
                                        DropdownMenuItem(
                                            text = {
                                                Column {
                                                    Text(
                                                        text = preset.nameFr,
                                                        color = if (isSel) colors.electricGreen else colors.textPrimary,
                                                        style = MaterialTheme.typography.titleSmall
                                                    )
                                                    Text(
                                                        text = buildString {
                                                            append("${preset.formatFamily} · Nv.${preset.defaultLevel}")
                                                            if (preset.useStatPoints) append(" · SP ${preset.maxTotalSp}")
                                                            if (preset.allowMega) append(" · Méga ON")
                                                            if (preset.effectivePeriodFr.isNotBlank()) append(" · ${preset.effectivePeriodFr}")
                                                        },
                                                        color = colors.textSecondary,
                                                        style = MaterialTheme.typography.labelSmall
                                                    )
                                                }
                                            },
                                            onClick = {
                                                regDropdownOpen = false
                                                if (preset.isCustom) {
                                                    showCustomRulesetDialog = true
                                                } else {
                                                    viewModel.selectRegulation(preset.id)
                                                }
                                            }
                                        )
                                    }
                                }
                            }

                            // Crisp Light / Esports Dark Theme Toggle
                            Surface(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(PillShape)
                                    .bounceClick { viewModel.toggleDarkTheme() }
                                    .testTag("toggle_theme"),
                                shape = PillShape,
                                color = colors.surfaceCard,
                                border = BorderStroke(1.dp, colors.hairline)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (state.isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                                        contentDescription = if (state.isDarkTheme) "Passer en mode clair" else "Passer en mode sombre",
                                        tint = if (state.isDarkTheme) colors.electricGreenVivid else colors.mauve,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (!state.showWelcomeHub) {
                        // Row 2: Crisp Segmented Sprite Mode Selector + Shiny Toggle
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val orderedModes = listOf(
                                SpriteMode.OFFICIAL_ARTWORK,
                                SpriteMode.HOME_3D,
                                SpriteMode.HD_2D
                            )
                            Surface(
                                shape = PillShape,
                                color = colors.surfaceMuted,
                                border = BorderStroke(0.8.dp, colors.hairline)
                            ) {
                                Row(
                                    modifier = Modifier.padding(3.dp),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    orderedModes.forEach { mode ->
                                        val selected = state.spriteMode == mode
                                        Surface(
                                            modifier = Modifier
                                                .clip(PillShape)
                                                .clickable { viewModel.setSpriteMode(mode) }
                                                .testTag("sprite_mode_${mode.name.lowercase()}"),
                                            shape = PillShape,
                                            color = if (selected) colors.surfaceCard else Color.Transparent,
                                            shadowElevation = if (selected) 2.dp else 0.dp
                                        ) {
                                            Text(
                                                text = mode.labelFr,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = if (selected) colors.electricGreen else colors.textSecondary,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Luminous Shiny Toggle
                            Surface(
                                modifier = Modifier
                                    .clip(PillShape)
                                    .bounceClick { viewModel.toggleShiny() }
                                    .testTag("toggle_shiny"),
                                shape = PillShape,
                                color = if (state.shinyEnabled) colors.mauve else colors.surfaceCard,
                                border = BorderStroke(
                                    1.dp,
                                    if (state.shinyEnabled) colors.mauveVivid else colors.hairline
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Default.AutoAwesome,
                                        contentDescription = "Mode Shiny",
                                        tint = if (state.shinyEnabled) Color.White else colors.mauve,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "Shiny",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (state.shinyEnabled) FontWeight.Bold else FontWeight.SemiBold
                                        ),
                                        color = if (state.shinyEnabled) Color.White else colors.textSecondary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }

                        // Row 3: Distinctive Esports Gradient Navigation Pills
                        PokeMetaTabBar(
                            activeTab = state.activeTab,
                            onSelectTab = viewModel::selectTab
                        )
                        Spacer(Modifier.height(6.dp))
                    }
                    HorizontalDivider(color = colors.electricGreen.copy(alpha = 0.22f))
                }
            },
            contentWindowInsets = WindowInsets.navigationBars
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (state.showWelcomeHub) {
                    WelcomeHubScreen(
                        state = state,
                        onCreateEmptyTeam = { viewModel.startNewEmptyTeam() },
                        onOpenAiTeamBuilder = { prefill ->
                            aiBuilderInitialPrompt = prefill.orEmpty()
                            viewModel.clearAiTeamGenState()
                            showAiTeamBuilder = true
                        },
                        onOpenImportPokepaste = { showImportExport = true },
                        onSelectPreloadedTeam = { viewModel.loadSavedTeam(it) },
                        onRefreshChampionsRegulation = { viewModel.refreshChampionsRegulation() }
                    )
                } else {
                    AnimatedContent(
                        targetState = state.activeTab,
                        transitionSpec = {
                            fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                        },
                        label = "pokeMetaContent"
                    ) { tab ->
                        when (tab) {
                            NavTab.TEAM -> TeamScreen(
                                state = state,
                                onOpenPokedexForAdd = {
                                    replaceSlotIndex = null
                                    showPokedexPicker = true
                                },
                                onEditMember = { editingMember = it },
                                onRemoveMember = viewModel::removeTeamMember,
                                onToggleLock = viewModel::toggleMemberLock,
                                onToggleTera = viewModel::toggleSimulateTera,
                                onToggleMega = viewModel::toggleSimulateMega,
                                onLoadSavedTeam = viewModel::loadSavedTeam,
                                onOpenImportExport = { showImportExport = true },
                                onOpenShare = { showShareDialog = true },
                                onOpenSaveTeam = { showSaveDialog = true },
                                onOpenSavedTeamsList = { showSavedTeamsDialog = true },
                                onOpenCustomRuleset = { showCustomRulesetDialog = true },
                                onStartNewEmptyTeam = { viewModel.startNewEmptyTeam() },
                                onOpenAiTeamBuilder = {
                                    aiBuilderInitialPrompt = ""
                                    viewModel.clearAiTeamGenState()
                                    showAiTeamBuilder = true
                                },
                                onDismissAiStrategy = { viewModel.dismissAiStrategyBanner() },
                                onRefreshChampionsRegulation = { viewModel.refreshChampionsRegulation() }
                            )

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
                                onApplyReplacement = viewModel::applyReplacement
                            )

                            NavTab.AI_COACH -> AiCoachScreen(
                                state = state,
                                onRunAudit = viewModel::runAiStrategicAudit,
                                onOpenAiTeamBuilder = {
                                    aiBuilderInitialPrompt = ""
                                    viewModel.clearAiTeamGenState()
                                    showAiTeamBuilder = true
                                }
                            )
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
            onImport = viewModel::importPokepaste
        )
    }

    if (showShareDialog) {
        ShareTeamDialog(
            shareLink = viewModel.generateShareLink(),
            pokepaste = viewModel.exportPokepaste(),
            onDismiss = { showShareDialog = false },
            onImportLink = viewModel::importShareLink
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

    if (showSavedTeamsDialog) {
        SavedTeamsListDialog(
            teams = state.savedTeams,
            activeTeamId = state.activeTeamId,
            onDismiss = { showSavedTeamsDialog = false },
            onSelect = viewModel::loadSavedTeam,
            onDuplicate = viewModel::duplicateSavedTeam,
            onRename = viewModel::renameSavedTeam,
            onDelete = viewModel::deleteSavedTeam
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
            initialPrompt = aiBuilderInitialPrompt,
            onDismiss = {
                showAiTeamBuilder = false
                viewModel.clearAiTeamGenState()
            },
            onGenerate = { prompt ->
                viewModel.generateTeamWithAi(prompt)
            }
        )
    }
}

@Composable
private fun PokeMetaTabBar(
    activeTab: NavTab,
    onSelectTab: (NavTab) -> Unit
) {
    val colors = PokeMetaTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        NavTab.entries.forEach { tab ->
            val selected = tab == activeTab
            val isAi = tab == NavTab.AI_COACH
            val icon = when (tab) {
                NavTab.TEAM -> Icons.Default.Groups
                NavTab.AFFINITIES -> Icons.Default.GridView
                NavTab.SPEED -> Icons.Default.Speed
                NavTab.THREATS -> Icons.Default.CrisisAlert
                NavTab.RECOMMENDATIONS -> Icons.Default.AutoFixHigh
                NavTab.AI_COACH -> Icons.Default.AutoAwesome
            }
            val activeBrush = if (isAi) {
                Brush.horizontalGradient(listOf(colors.mauveDeep, colors.mauve, colors.mauveVivid))
            } else {
                Brush.horizontalGradient(listOf(colors.electricGreenDeep, colors.electricGreen, colors.electricGreenVivid))
            }
            val glowColor = if (isAi) colors.mauve else colors.electricGreen
            val activeFg = Color.White

            Surface(
                modifier = Modifier
                    .then(
                        if (selected) {
                            Modifier.shadow(
                                elevation = 8.dp,
                                shape = PillShape,
                                ambientColor = glowColor.copy(alpha = 0.50f),
                                spotColor = glowColor.copy(alpha = 0.45f)
                            )
                        } else Modifier
                    )
                    .clip(PillShape)
                    .bounceClick(pressedScale = 0.95f) { onSelectTab(tab) }
                    .testTag("nav_tab_${tab.name.lowercase()}"),
                shape = PillShape,
                color = if (selected) Color.Transparent else colors.surfaceCard,
                border = if (selected) {
                    BorderStroke(1.dp, Color.White.copy(alpha = 0.30f))
                } else {
                    BorderStroke(1.dp, if (isAi) colors.mauve.copy(alpha = 0.30f) else colors.hairline)
                }
            ) {
                Row(
                    modifier = Modifier
                        .then(if (selected) Modifier.background(activeBrush) else Modifier)
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = tab.labelFr,
                        tint = when {
                            selected -> activeFg
                            isAi -> colors.mauve
                            else -> colors.textSecondary
                        },
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = tab.labelFr,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                        ),
                        color = when {
                            selected -> activeFg
                            isAi -> colors.mauve
                            else -> colors.textPrimary
                        },
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Visible
                    )
                }
            }
        }
    }
}
