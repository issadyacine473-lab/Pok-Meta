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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.example.model.SavedTeam
import com.example.data.TeamStorageRepository
import com.example.engine.Generation
import com.example.engine.ShowdownParser
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
    var examples by remember { mutableStateOf(false) }
    var generation by remember { mutableStateOf(false) }
    var request by remember { mutableStateOf("") }
    var showCustomRulesetDialog by remember { mutableStateOf(false) }
    var regDropdownOpen by remember { mutableStateOf(false) }

    BackHandler(enabled=state.ready && !state.home && state.activeTab==NavTab.TEAM) { viewModel.home() }
    // BackHandler returns to Team tab from any secondary tab
    BackHandler(enabled = state.activeTab != NavTab.TEAM) {
        viewModel.selectTab(NavTab.TEAM)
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
                        .background(colors.canvasBg.copy(alpha = 0.94f))
                        .statusBarsPadding()
                ) {
                    // Row 1: Minimalist PokéMeta Brand + Regulation Pill + Light/Dark Toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            PokeMetaLogoMark(size = 28.dp)
                            Text(
                                text = "PokéMeta",
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.4).sp
                                ),
                                color = colors.textPrimary,
                                maxLines = 1
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Clean cream Regulation Pill
                            Box {
                                Surface(
                                    modifier = Modifier
                                        .shadow(
                                            elevation = if (colors.isDark) 1.dp else 4.dp,
                                            shape = PillShape,
                                            ambientColor = Color(0xFF17161D).copy(alpha = 0.08f)
                                        )
                                        .clip(PillShape)
                                        .clickable(enabled=state.ready) { regDropdownOpen = true }
                                        .testTag("regulation_selector"),
                                    shape = PillShape,
                                    color = colors.surfaceCard
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 13.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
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
                                            tint = colors.mauve,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                DropdownMenu(
                                    expanded = regDropdownOpen,
                                    onDismissRequest = { regDropdownOpen = false },
                                    modifier = Modifier.width(248.dp)
                                ) {
                                    RegulationsCatalog.ALL_PRESETS.forEach { preset ->
                                        val isSel = preset.id == state.activeRegulation.id
                                        DropdownMenuItem(
                                            text = {
                                                Column {
                                                    Text(
                                                        text = preset.nameFr,
                                                        color = if (isSel) colors.mauve else colors.textPrimary,
                                                        style = MaterialTheme.typography.titleSmall
                                                    )
                                                    Text(
                                                        text = "${preset.formatFamily} · Nv.${preset.defaultLevel}" +
                                                            if (preset.allowMega) " · Méga ON" else "",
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

                            // Discreet Light / Soft Dark Theme Toggle
                            Surface(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(PillShape)
                                    .clickable { viewModel.toggleDarkTheme() }
                                    .testTag("toggle_theme"),
                                shape = PillShape,
                                color = colors.surfaceCard
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (state.isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                                        contentDescription = if (state.isDarkTheme) "Passer en mode clair" else "Passer en mode sombre",
                                        tint = if (state.isDarkTheme) colors.electricGreen else colors.mauve,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Row 2: Discreet Segmented Sprite Mode Selector (Artwork / HOME 3D / HD-2D) + Shiny Pill
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 10.dp),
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
                            color = colors.surfaceMuted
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
                                        color = if (selected) colors.surfaceCard else Color.Transparent
                                    ) {
                                        Text(
                                            text = mode.labelFr,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (selected) colors.textPrimary else colors.textSecondary,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Discreet Shiny Pill Toggle
                        Surface(
                            modifier = Modifier
                                .clip(PillShape)
                                .clickable { viewModel.toggleShiny() }
                                .testTag("toggle_shiny"),
                            shape = PillShape,
                            color = if (state.shinyEnabled) colors.mauveSoft else colors.surfaceMuted
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Default.AutoAwesome,
                                    contentDescription = "Mode Shiny",
                                    tint = if (state.shinyEnabled) colors.mauve else colors.textSecondary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Shiny",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (state.shinyEnabled) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (state.shinyEnabled) colors.mauveOnSoft else colors.textSecondary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    // Row 3: Smooth Rounded-Full Horizontal Navigation Pills (never clipped on edges)
                    if(!state.home && state.ready) PokeMetaTabBar(
                        activeTab = state.activeTab,
                        onSelectTab = viewModel::selectTab
                    )
                    Spacer(Modifier.height(6.dp))
                }
            },
            contentWindowInsets = WindowInsets.navigationBars
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if(!state.ready) {
                    if(state.storageError==null) CircularProgressIndicator(Modifier.align(Alignment.Center))
                    else TextButton(onClick=viewModel::retryStorage,modifier=Modifier.align(Alignment.Center)) { Text(state.storageError.orEmpty()+" Réessayer") }
                } else if(state.home) {
                    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                        Text("PokéMeta",style=MaterialTheme.typography.headlineSmall,color=colors.textPrimary)
                        Text(state.activeRegulation.nameFr,color=colors.mauve)
                        Text(state.activeRegulation.descriptionFr,color=colors.textSecondary)
                        TextButton(onClick={regDropdownOpen=true}){Text("Choisir le jeu et le format")}
                        if(state.members.isNotEmpty() || state.activeTeamId.isNotEmpty()) Button(onClick=viewModel::resume){Text("Reprendre · "+state.teamName)}
                        Button(onClick=viewModel::createTeam){Text("Créer une équipe")}
                        FilledTonalButton(onClick={generation=true}){Text("Générer une équipe avec l’IA")}
                        TextButton(onClick={showImportExport=true}){Text("Importer une équipe")}
                        TextButton(onClick={examples=false;showSavedTeamsDialog=true}){Text("Mes équipes")}
                        TextButton(onClick={examples=true;showSavedTeamsDialog=true}){Text("Explorer les équipes exemples")}
                        if(state.offline)TextButton(onClick=viewModel::syncFullPokedex){Text("Pokédex local · Réessayer la synchronisation")}
                    }
                } else if(state.computing && state.activeTab!=NavTab.TEAM) {
                    CircularProgressIndicator(Modifier.align(Alignment.Center))
                } else AnimatedContent(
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
                            onToggleTera = viewModel::toggleSimulateTera,
                            onToggleMega = viewModel::toggleSimulateMega,
                            onLoadSavedTeam = viewModel::loadSavedTeam,
                            onOpenImportExport = { showImportExport = true },
                            onOpenShare = { showShareDialog = true },
                            onOpenSaveTeam = { showSaveDialog = true },
                            onOpenSavedTeamsList = { examples=false;showSavedTeamsDialog = true }, onHome=viewModel::home, onUndo=viewModel::undo, onDuplicate=viewModel::duplicate,
                            onOpenCustomRuleset = { showCustomRulesetDialog = true }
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
                            onToggleTrickRoom = viewModel::toggleTrickRoom,
                            onSelectWeather = viewModel::setWeather, onTerrain=viewModel::cycleTerrain, onOpponentWind=viewModel::toggleOpponentWind
                        )

                        NavTab.THREATS -> ThreatsScreen(state = state,onRefresh={viewModel.refreshUsage()},onCoverage=viewModel::changeCoverage)

                        NavTab.RECOMMENDATIONS -> RecommendationsScreen(
                            state = state,
                            onApplyMicroAdjustment = viewModel::applyMicroAdjustment,
                            onApplyReplacement = viewModel::applyReplacement
                        )

                        NavTab.AI_COACH -> AiCoachScreen(
                            state = state,
                            onRunAudit = viewModel::runAiStrategicAudit
                        )
                    }
                }

                if(state.storageError!=null && state.ready) TextButton(onClick=viewModel::retryStorage){Text(state.storageError.orEmpty()+" Réessayer")}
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

    if(generation){
        val team=state.generated
        val eligible=team!=null && Generation.eligible(team,state.activeRegulation) && !state.generating
        AlertDialog(onDismissRequest={generation=false;viewModel.cancelGeneration()},containerColor=colors.surfaceCard,
            title={Text("Équipe IA · "+state.activeRegulation.shortName)},
            text={ Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(request,{request=it},label={Text("Stratégie et contraintes")},placeholder={Text("Autour de Zoroark…")})
                Text(state.generationNote)
                Button(enabled=!state.generating && request.isNotBlank() && !state.computing,onClick={viewModel.generate(request)}) {
                    Text(if(team==null)"Générer" else "Autre stratégie")
                }
                if(team!=null){
                    team.members.forEachIndexed { i,m ->
                        Text(ShowdownParser.exportPokepaste(listOf(m),state.activeRegulation.champions),style=MaterialTheme.typography.bodySmall)
                        TextButton(enabled=!state.generating && !m.locked,onClick={viewModel.generate(request,i)}) { Text("Régénérer ce membre") }
                    }
                    if(!eligible)Text("Aperçu uniquement. La validation locale doit être complète pour appliquer cette équipe.")
                    if(eligible)TextButton(onClick={viewModel.applyGenerated(true);generation=false}){ Text("Enregistrer comme nouvelle équipe") }
                }
            } },confirmButton={TextButton(enabled=eligible,onClick={viewModel.applyGenerated(false);generation=false}){Text("Appliquer")}},
            dismissButton={TextButton(onClick={generation=false;viewModel.cancelGeneration()}){Text("Fermer")}})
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
            error=state.importError, onImport = viewModel::importPokepaste
        )
    }

    if (showShareDialog) {
        ShareTeamDialog(
            shareLink = viewModel.generateShareLink(),
            pokepaste = viewModel.exportPokepaste(),
            onDismiss = { showShareDialog = false },
            error=state.importError, onImportLink = viewModel::importShareLink
        )
    }

    if (showSaveDialog) {
        SaveTeamDialog(
            initialName = state.teamName,
            onDismiss = { showSaveDialog = false },
            onCopy=viewModel::saveCurrentTeamAs, onSave = viewModel::saveCurrentTeam
        )
    }

    if (showSavedTeamsDialog) {
        SavedTeamsListDialog(
            teams = if(examples) TeamStorageRepository.defaultPreloadedTeams() else state.savedTeams,
            current=SavedTeam(name=state.teamName,regulationId=state.activeRegulation.id,members=state.members),
            activeTeamId = state.activeTeamId,
            onDismiss = { showSavedTeamsDialog = false },
            onSelect = viewModel::loadSavedTeam,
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
            .padding(horizontal = 16.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        NavTab.entries.forEach { tab ->
            val selected = tab == activeTab
            val icon = when (tab) {
                NavTab.TEAM -> Icons.Default.Groups
                NavTab.AFFINITIES -> Icons.Default.GridView
                NavTab.SPEED -> Icons.Default.Speed
                NavTab.THREATS -> Icons.Default.CrisisAlert
                NavTab.RECOMMENDATIONS -> Icons.Default.AutoFixHigh
                NavTab.AI_COACH -> Icons.Default.Psychology
            }
            val activeBg = if (tab == NavTab.AI_COACH) colors.mauve else colors.electricGreen
            val activeFg = if (tab == NavTab.AI_COACH) {
                Color.White
            } else {
                if (colors.isDark) Color(0xFF062113) else Color.White
            }

            Surface(
                modifier = Modifier
                    .clip(PillShape)
                    .clickable { onSelectTab(tab) }
                    .testTag("nav_tab_${tab.name.lowercase()}"),
                shape = PillShape,
                color = if (selected) activeBg else colors.surfaceCard
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = tab.labelFr,
                        tint = if (selected) activeFg else colors.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = tab.labelFr,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (selected) activeFg else colors.textSecondary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Visible
                    )
                }
            }
        }
    }
}
