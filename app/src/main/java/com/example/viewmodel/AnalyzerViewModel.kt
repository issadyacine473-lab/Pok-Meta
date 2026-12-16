package com.example.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiAuditState
import com.example.ai.AiCoachQuotaManager
import com.example.ai.AiCoachService
import com.example.ai.AiQuotaStatus
import com.example.ai.AiTeamGenState
import com.example.ai.AiTeamValidator
import com.example.data.*
import com.example.engine.*
import com.example.model.*
import com.example.pro.*
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

private const val TAG = "AnalyzerViewModel"

sealed class OnboardingGateState {
    data object Loading : OnboardingGateState()
    data class NeedsOnboarding(val step: Int = 0) : OnboardingGateState()
    data object Completed : OnboardingGateState()
}

data class AnalyzerUiState(
    val libraryReady: Boolean = false,
    val lastAnalysisTab: NavTab = NavTab.AFFINITIES,
    val showWelcomeHub: Boolean = true,
    val activeTab: NavTab = NavTab.TEAM,
    val activeTeamId: String = "",
    val teamName: String = "Champions Reg M-D — Méga-Drattak / Latias",
    val members: List<TeamMember> = emptyList(),
    val savedTeams: List<SavedTeam> = emptyList(),
    val activeRegulation: RegulationRuleset = RegulationsCatalog.currentChampionsRegulation(),
    val customRegulation: RegulationRuleset = RegulationsCatalog.DEFAULT_CUSTOM,
    val regulationSyncStatus: RegulationSyncStatus = RegulationSyncStatus(
        activeVersion = RegulationsCatalog.CHAMPIONS_REG_MD.version,
        effectivePeriodFr = RegulationsCatalog.CHAMPIONS_REG_MD.effectivePeriodFr,
        sourceLabelFr = RegulationsCatalog.CHAMPIONS_REG_MD.sourceFr,
        lastCheckedLabelFr = "Vérification au démarrage…",
        isLiveSynced = false
    ),
    val metaSyncMetadata: MetaSyncMetadata = MetaSyncMetadata(
        formatId = RegulationsCatalog.DEFAULT_REGULATION_ID,
        sourceLabelFr = "Dataset de référence embarqué (Champions M-D)",
        lastUpdatedLabelFr = "Version ${RegulationsCatalog.CHAMPIONS_REG_MD.version}",
        isLiveSynced = false
    ),
    val isRefreshingRegulation: Boolean = false,
    val isRefreshingMeta: Boolean = false,
    val spriteMode: SpriteMode = SpriteMode.OFFICIAL_ARTWORK,
    val shinyEnabled: Boolean = false,
    val isDarkTheme: Boolean = false,
    val display: DisplayOptions = DisplayOptions(),
    val tailwindActive: Boolean = false,
    val opponentTailwindActive: Boolean = false,
    val trickRoomActive: Boolean = false,
    val weather: WeatherCondition = WeatherCondition.NONE,
    val terrain: TerrainCondition = TerrainCondition.NONE,
    val selectedAffinityType: PokemonType? = null,
    val pokedexIndex: List<PokedexIndexEntry> = PokemonDatabase.embeddedIndexEntries(),
    val isPokedexSyncing: Boolean = false,
    val isLoadingSpeciesDetail: Boolean = false,
    val isAnalyzing: Boolean = false,
    val analysis: FullCompetitiveAnalysis = ThreatAndRecommenderEngine.runFullAnalysis(
        emptyList(),
        RegulationsCatalog.currentChampionsRegulation()
    ),
    val lastImportUnresolved: List<ImportUnresolvedEntry> = emptyList(),
    val aiAuditState: AiAuditState = AiAuditState.Idle,
    val aiTeamGenState: AiTeamGenState = AiTeamGenState.Idle,
    val lastAiTeamStrategy: String? = null,
    val histories: Map<String, List<TeamVersion>> = emptyMap(),
    val undoVersionId: String? = null,
    val snackbarMessage: String? = null,
    val entitlement: EntitlementState = EntitlementState(),
    val discoveryItems: List<DiscoveryItem> = emptyList(),
    val tournamentDossiers: List<TournamentDossier> = emptyList(),
    val aiQuotaStatus: AiQuotaStatus = AiQuotaStatus(0, AiCoachQuotaManager.FREE_DAILY_LIMIT, false),
    val cloudSyncSummary: CloudSyncSummary = CloudSyncSummary(),
    val syncedAccountUid: String? = null,
    val onboardingState: OnboardingGateState = OnboardingGateState.Completed,
    val isCompletingOnboarding: Boolean = false
) {
    val history: List<TeamVersion> get() = histories[activeTeamId].orEmpty()

    val hasUnsavedChanges: Boolean
        get() {
            val saved = savedTeams.firstOrNull { it.id == activeTeamId } ?: return members.isNotEmpty()
            return saved.members != members || saved.name != teamName || saved.regulationId != activeRegulation.id ||
                (activeRegulation.id == "custom" && (saved.customRules ?: customRegulation) != activeRegulation)
        }

    fun navigateTo(tab: NavTab) = copy(
        showWelcomeHub = false,
        activeTab = tab,
        lastAnalysisTab = if (tab == NavTab.TEAM || tab == NavTab.PROFILE) lastAnalysisTab else tab
    )
}

class AnalyzerViewModel(application: Application) : AndroidViewModel(application) {

    private val storage = TeamStorageRepository(application.applicationContext)
    private val pokeApi = PokeApiRepository(application.applicationContext)
    private val regSync = RegulationSyncRepository(application.applicationContext)
    private val metaRepo = MetaRepository(application.applicationContext)
    private val aiCoach = AiCoachService()
    private val tournamentRepo = TournamentRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(AnalyzerUiState())
    val uiState: StateFlow<AnalyzerUiState> = _uiState.asStateFlow()

    private var analysisJob: Job? = null
    private var moveHydrationJob: Job? = null
    private var aiAuditJob: Job? = null
    private var aiTeamGenJob: Job? = null
    private var metaSyncJob: Job? = null
    private var sessionLoadJob: Job? = null
    private var activeCloudSync: Pair<String, CloudSyncRepository>? = null
    private var latestSyncedChampionsReg: RegulationRuleset? = null
    private var lastDiscoverySnapshot: DiscoveryWindowSnapshot? = null

    init {
        initializeWorkspace()
    }

    private fun resolveRegulation(regulationId: String, custom: RegulationRuleset): RegulationRuleset {
        val synced = latestSyncedChampionsReg
        if (synced != null) {
            if (regulationId == RegulationsCatalog.DEFAULT_REGULATION_ID) return synced
            if (regulationId == "champions_reg_md_solo") {
                return synced.copy(
                    id = "champions_reg_md_solo",
                    nameFr = synced.nameFr.replace("(Duo)", "(Solo)"),
                    shortName = "${synced.shortName} Solo",
                    isDoubles = false
                )
            }
        }
        return RegulationsCatalog.findById(regulationId, custom)
    }

    private fun initializeWorkspace() {
        viewModelScope.launch {
            try {
                val (regId, customReg, spritePrefs) = storage.loadPreferences()
                val options = storage.loadDisplayOptions()
                val saved = storage.loadSavedTeams()
                val draft = storage.loadActiveDraft()
                val regulation = draft?.customRules ?: resolveRegulation(
                    draft?.regulationId?.takeIf { it.isNotBlank() } ?: regId,
                    customReg
                )

                val initialTeamId: String
                val initialTeamName: String
                val initialMembers: List<TeamMember>

                if (draft != null) {
                    initialTeamId = draft.activeTeamId
                    initialTeamName = draft.activeTeamName
                    initialMembers = draft.members
                } else {
                    val recent = TeamLibrary(saved).personal.firstOrNull { it.regulationId == regulation.id }
                    initialTeamId = recent?.id.orEmpty()
                    initialTeamName = recent?.name ?: "Nouvelle équipe"
                    initialMembers = recent?.members.orEmpty()
                }

                val histories = storage.loadHistories(saved.map { it.id }.toSet() + initialTeamId)
                val persistedDiscovery = storage.loadDiscoveryWindowSnapshot()
                val dossiers = runCatching { tournamentRepo.loadAll() }.getOrDefault(emptyList())
                val effectiveReg = if (draft != null) regulation else
                    saved.firstOrNull { it.id == initialTeamId }?.customRules ?: regulation
                val (initialDiscovery, nextDiscoverySnap) = DynamicDiscoveryEngine.selectDiscoveryItems(
                    regulation = effectiveReg,
                    liveMeta = null,
                    previousSnapshot = persistedDiscovery
                )
                lastDiscoverySnapshot = nextDiscoverySnap
                if (nextDiscoverySnap != persistedDiscovery) {
                    runCatching { storage.saveDiscoveryWindowSnapshot(nextDiscoverySnap) }
                }
                val sanitizedOptions = options.copy(proTheme = AppThemeId.DEFAULT)

                _uiState.update { state ->
                    state.copy(
                        histories = histories,
                        libraryReady = true,
                        activeTeamId = initialTeamId,
                        teamName = initialTeamName,
                        members = initialMembers,
                        savedTeams = saved,
                        activeRegulation = effectiveReg,
                        customRegulation = customReg,
                        spriteMode = spritePrefs.first,
                        shinyEnabled = spritePrefs.second,
                        display = sanitizedOptions,
                        isDarkTheme = sanitizedOptions.appearance == Appearance.DARK,
                        discoveryItems = initialDiscovery,
                        tournamentDossiers = dossiers
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to initialize workspace, falling back to local defaults", e)
                val fallbackTeams = runCatching { TeamStorageRepository.defaultPreloadedTeams() }.getOrDefault(emptyList())
                _uiState.update { state ->
                    state.copy(
                        libraryReady = true,
                        savedTeams = state.savedTeams.ifEmpty { fallbackTeams }
                    )
                }
            }
            // Compute initial analysis in background first, then trigger remote syncs without racing
            scheduleAnalysisAndDraftPersist(persistDraft = false)
            syncFullPokedex()
            syncChampionsRegulationOnLaunch()
            refreshMetaStats(forceRefresh = false)
        }
    }

    private fun syncChampionsRegulationOnLaunch() {
        viewModelScope.launch {
            try {
                val (updatedChampReg, status) = regSync.loadOrSyncChampionsRegulation(forceRemoteCheck = false)
                latestSyncedChampionsReg = updatedChampReg
                var activeRegChanged = false
                _uiState.update { state ->
                    val updatedActive = when (state.activeRegulation.id) {
                        RegulationsCatalog.DEFAULT_REGULATION_ID -> updatedChampReg
                        "champions_reg_md_solo" -> resolveRegulation("champions_reg_md_solo", state.customRegulation)
                        else -> state.activeRegulation
                    }
                    activeRegChanged = updatedActive != state.activeRegulation
                    state.copy(
                        activeRegulation = updatedActive,
                        regulationSyncStatus = status
                    )
                }
                if (activeRegChanged) {
                    scheduleAnalysisAndDraftPersist(persistDraft = false)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Champions regulation launch sync skipped", e)
            }
        }
    }

    fun refreshChampionsRegulation() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshingRegulation = true) }
            try {
                val (updatedChampReg, status) = regSync.loadOrSyncChampionsRegulation(forceRemoteCheck = true)
                latestSyncedChampionsReg = updatedChampReg
                _uiState.update { state ->
                    val updatedActive = when (state.activeRegulation.id) {
                        RegulationsCatalog.DEFAULT_REGULATION_ID -> updatedChampReg
                        "champions_reg_md_solo" -> resolveRegulation("champions_reg_md_solo", state.customRegulation)
                        else -> state.activeRegulation
                    }
                    state.copy(
                        activeRegulation = updatedActive,
                        regulationSyncStatus = status,
                        isRefreshingRegulation = false,
                        snackbarMessage = if (status.isLiveSynced) {
                            "Règlement Champions synchronisé (${status.activeVersion})"
                        } else {
                            "Règlement Champions actif (${status.activeVersion})"
                        }
                    )
                }
                scheduleAnalysisAndDraftPersist(persistDraft = false)
                refreshMetaStats(forceRefresh = true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Champions regulation refresh failed", e)
                _uiState.update {
                    it.copy(
                        isRefreshingRegulation = false,
                        snackbarMessage = "Synchronisation indisponible hors ligne."
                    )
                }
            }
        }
    }

    fun refreshMetaStats(forceRefresh: Boolean = false) {
        metaSyncJob?.cancel()
        val reg = _uiState.value.activeRegulation
        metaSyncJob = viewModelScope.launch {
            if (forceRefresh) {
                _uiState.update { it.copy(isRefreshingMeta = true) }
            }
            try {
                val beforeMeta = _uiState.value.metaSyncMetadata
                val meta = metaRepo.loadMetaForRegulation(reg, forceRefresh = forceRefresh)
                val overridesChanged = meta.formatId != beforeMeta.formatId ||
                    meta.liveUsageOverrides != beforeMeta.liveUsageOverrides
                val (nextDiscovery, nextSnap) = DynamicDiscoveryEngine.selectDiscoveryItems(
                    regulation = reg,
                    liveMeta = meta.snapshot,
                    previousSnapshot = lastDiscoverySnapshot
                )
                lastDiscoverySnapshot = nextSnap
                runCatching { storage.saveDiscoveryWindowSnapshot(nextSnap) }

                _uiState.update { state ->
                    state.copy(
                        metaSyncMetadata = meta,
                        discoveryItems = nextDiscovery,
                        isRefreshingMeta = false,
                        snackbarMessage = if (forceRefresh) {
                            if (meta.isLiveSynced) "Statistiques Meta actualisées (${meta.sourceLabelFr})"
                            else "${meta.sourceLabelFr} actif"
                        } else state.snackbarMessage
                    )
                }
                if (overridesChanged) {
                    scheduleAnalysisAndDraftPersist(persistDraft = false)
                }
            } catch (e: CancellationException) {
                _uiState.update { it.copy(isRefreshingMeta = false) }
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Meta stats refresh skipped", e)
                _uiState.update { state ->
                    state.copy(
                        isRefreshingMeta = false,
                        snackbarMessage = if (forceRefresh) {
                            "Actualisation Meta indisponible hors ligne."
                        } else state.snackbarMessage
                    )
                }
            }
        }
    }

    private fun syncFullPokedex() {
        viewModelScope.launch {
            _uiState.update { it.copy(isPokedexSyncing = true) }
            try {
                val index = pokeApi.loadFullPokedexIndex()
                _uiState.update { it.copy(pokedexIndex = index, isPokedexSyncing = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Full Pokedex sync skipped", e)
                _uiState.update { it.copy(isPokedexSyncing = false) }
            }
        }
    }

    /**
     * Applies a state mutation synchronously and recomputes full competitive analysis
     * off the Main thread on [Dispatchers.Default], cancelling any stale in-flight analysis.
     */
    private fun updateAndRecompute(
        persistDraft: Boolean = true,
        newDraft: Boolean = false,
        transform: (AnalyzerUiState) -> AnalyzerUiState
    ) {
        _uiState.update { current ->
            val next = transform(current)
            when {
                newDraft -> next.copy(histories = next.histories - "", undoVersionId = null)
                next.activeTeamId != current.activeTeamId -> next.copy(undoVersionId = null)
                else -> next
            }
        }
        scheduleAnalysisAndDraftPersist(persistDraft = persistDraft, historyChanged = newDraft)
    }

    private fun scheduleAnalysisAndDraftPersist(persistDraft: Boolean, historyChanged: Boolean = false) {
        val snapshot = _uiState.value
        // An analysis refresh must not cancel an editor save.
        if (persistDraft) persistEditor(snapshot, historyChanged)
        moveHydrationJob?.cancel()
        analysisJob?.cancel()
        analysisJob = viewModelScope.launch {
            _uiState.update { it.copy(isAnalyzing = true) }
            try {
                val context = BattleContext.fromRegulation(
                    regulation = snapshot.activeRegulation,
                    userTailwind = snapshot.tailwindActive,
                    trickRoomActive = snapshot.trickRoomActive,
                    weather = snapshot.weather,
                    terrain = snapshot.terrain,
                    opponentTailwind = snapshot.opponentTailwindActive
                )
                val overrides = if (snapshot.metaSyncMetadata.formatId == snapshot.activeRegulation.id) {
                    snapshot.metaSyncMetadata.liveUsageOverrides
                } else emptyMap()

                val computed = withContext(Dispatchers.Default) {
                    ThreatAndRecommenderEngine.runFullAnalysis(
                        members = snapshot.members,
                        regulation = snapshot.activeRegulation,
                        battleContext = context,
                        liveUsageOverrides = overrides
                    )
                }
                _uiState.update { it.copy(analysis = computed, isAnalyzing = false) }

                val unknownMoves = snapshot.members
                    .flatMap { it.moves }
                    .distinct()
                    .filter { MoveCatalog.findMove(it) == null }
                if (unknownMoves.isNotEmpty()) {
                    moveHydrationJob?.cancel()
                    moveHydrationJob = viewModelScope.launch {
                        try {
                            val hydrated = pokeApi.ensureMovesRegistered(unknownMoves)
                            if (hydrated) {
                                val latest = _uiState.value
                                val latestContext = BattleContext.fromRegulation(
                                    regulation = latest.activeRegulation,
                                    userTailwind = latest.tailwindActive,
                                    trickRoomActive = latest.trickRoomActive,
                                    weather = latest.weather,
                                    terrain = latest.terrain,
                                    opponentTailwind = latest.opponentTailwindActive
                                )
                                val latestOverrides = if (latest.metaSyncMetadata.formatId == latest.activeRegulation.id) {
                                    latest.metaSyncMetadata.liveUsageOverrides
                                } else emptyMap()
                                val recomputed = withContext(Dispatchers.Default) {
                                    ThreatAndRecommenderEngine.runFullAnalysis(
                                        members = latest.members,
                                        regulation = latest.activeRegulation,
                                        battleContext = latestContext,
                                        liveUsageOverrides = latestOverrides
                                    )
                                }
                                _uiState.update { current ->
                                    if (current.members == latest.members && current.activeRegulation == latest.activeRegulation) {
                                        current.copy(analysis = recomputed)
                                    } else current
                                }
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            Log.w(TAG, "Move hydration skipped", e)
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Analysis failed", e)
                _uiState.update { it.copy(isAnalyzing = false) }
            }
        }
    }

    private fun persistEditor(
        snapshot: AnalyzerUiState,
        historyChanged: Boolean = false,
        includeLibrary: Boolean = false,
        deletedId: String? = null
    ) {
        viewModelScope.launch {
            try {
                storage.saveWorkspace(
                    snapshot.draftSnapshot(), snapshot.history.takeIf { historyChanged },
                    snapshot.savedTeams.takeIf { includeLibrary }, deletedId
                )
            } catch (_: java.io.IOException) {
                _uiState.update { it.copy(undoVersionId = null,
                    snackbarMessage = "Enregistrement impossible. Vérifie l’espace disponible.") }
            }
        }
    }

    fun selectTab(tab: NavTab) {
        _uiState.update { it.navigateTo(tab) }
    }

    fun openWelcomeHub() {
        _uiState.update { it.copy(showWelcomeHub = true) }
    }

    fun startNewEmptyTeam() {
        val current = _uiState.value
        val rules = current.display.defaultFormatId?.let { resolveRegulation(it, current.customRegulation) }
            ?: current.activeRegulation
        aiAuditJob?.cancel()
        updateAndRecompute(newDraft = true) { state ->
            state.copy(
                showWelcomeHub = false,
                activeTab = NavTab.TEAM,
                activeTeamId = "",
                activeRegulation = rules,
                teamName = "Nouvelle équipe ${rules.shortName}",
                members = emptyList(),
                lastAiTeamStrategy = null,
                lastImportUnresolved = emptyList(),
                aiAuditState = AiAuditState.Idle,
                snackbarMessage = null
            )
        }
    }

    fun setSpriteMode(mode: SpriteMode) {
        _uiState.update { it.copy(spriteMode = mode) }
        viewModelScope.launch {
            runCatching { storage.saveSpritePrefs(mode, _uiState.value.shinyEnabled) }
            syncPreferencesToCloud()
        }
    }

    fun toggleShiny() {
        val next = !_uiState.value.shinyEnabled
        _uiState.update { it.copy(shinyEnabled = next) }
        viewModelScope.launch { runCatching { storage.saveSpritePrefs(_uiState.value.spriteMode, next) } }
    }

    fun configure(options: DisplayOptions) {
        _uiState.update { it.copy(display = options, isDarkTheme = options.appearance == Appearance.DARK) }
        viewModelScope.launch {
            runCatching { storage.saveDisplayOptions(options) }
            syncPreferencesToCloud()
        }
    }

    // =========================================================================
    // Account Session, Cross-Device Preferences & First-Login Personalization
    // =========================================================================

    fun onUserSignedIn(uid: String, cloudSyncRepository: CloudSyncRepository) {
        if (activeCloudSync?.first == uid &&
            _uiState.value.syncedAccountUid == uid &&
            _uiState.value.onboardingState != OnboardingGateState.Loading
        ) {
            return
        }
        sessionLoadJob?.cancel()
        activeCloudSync = uid to cloudSyncRepository
        _uiState.update {
            it.copy(
                syncedAccountUid = uid,
                onboardingState = OnboardingGateState.Loading,
                isCompletingOnboarding = false
            )
        }

        sessionLoadJob = viewModelScope.launch {
            try {
                val (localCompleted, localStep) = runCatching {
                    storage.loadAccountOnboarding(uid)
                }.getOrDefault(false to 0)

                val remoteResult = cloudSyncRepository.loadRemotePreferences()
                val remote = remoteResult.getOrNull()

                if (remote != null) {
                    val current = _uiState.value
                    val nextDisplay = current.display.copy(
                        appearance = remote.appearance ?: current.display.appearance,
                        proTheme = AppThemeId.DEFAULT,
                        defaultFormatId = remote.defaultFormatId ?: current.display.defaultFormatId
                    )
                    val nextSprite = remote.spriteMode ?: current.spriteMode
                    _uiState.update { state ->
                        state.copy(
                            display = nextDisplay,
                            isDarkTheme = nextDisplay.appearance == Appearance.DARK,
                            spriteMode = nextSprite
                        )
                    }
                    runCatching {
                        storage.saveDisplayOptions(nextDisplay)
                        storage.saveSpritePrefs(nextSprite, _uiState.value.shinyEnabled)
                    }
                }

                // When Firestore responds cleanly, cloud preferences are authoritative across devices
                // (also self-heals any stale local completed flag if preferences/main was never saved).
                val isCompleted = if (remoteResult.isSuccess) {
                    remote?.onboardingCompleted == true || remote?.isLegacyExistingUser == true
                } else {
                    localCompleted
                }

                if (isCompleted) {
                    runCatching { storage.saveAccountOnboarding(uid, completed = true, step = 2) }
                    _uiState.update { it.copy(onboardingState = OnboardingGateState.Completed) }
                } else {
                    val resumeStep = when {
                        remote != null -> remote.onboardingStep.coerceIn(0, 2)
                        !localCompleted -> localStep.coerceIn(0, 2)
                        else -> 0
                    }
                    runCatching { storage.saveAccountOnboarding(uid, completed = false, step = resumeStep) }
                    _uiState.update { it.copy(onboardingState = OnboardingGateState.NeedsOnboarding(resumeStep)) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Account preference sync fell back to local state", e)
                val (localCompleted, localStep) = runCatching {
                    storage.loadAccountOnboarding(uid)
                }.getOrDefault(false to 0)
                _uiState.update {
                    it.copy(
                        onboardingState = if (localCompleted) OnboardingGateState.Completed
                        else OnboardingGateState.NeedsOnboarding(localStep.coerceIn(0, 2))
                    )
                }
            }
        }
    }

    fun onUserSignedOut() {
        sessionLoadJob?.cancel()
        sessionLoadJob = null
        activeCloudSync = null
        _uiState.update { state ->
            state.copy(
                entitlement = state.entitlement.copy(serverSnapshot = ServerEntitlementSnapshot()),
                cloudSyncSummary = CloudSyncSummary(),
                syncedAccountUid = null,
                onboardingState = OnboardingGateState.Completed,
                isCompletingOnboarding = false
            )
        }
    }

    fun updateOnboardingStep(step: Int) {
        val safeStep = step.coerceIn(0, 2)
        _uiState.update { it.copy(onboardingState = OnboardingGateState.NeedsOnboarding(safeStep)) }
        val (uid, _) = activeCloudSync ?: return
        viewModelScope.launch {
            runCatching { storage.saveAccountOnboarding(uid, completed = false, step = safeStep) }
            syncPreferencesToCloud(onboardingCompleted = false, onboardingStep = safeStep)
        }
    }

    fun completeFirstLoginOnboarding() {
        val snapshot = _uiState.value
        if (snapshot.isCompletingOnboarding) return
        _uiState.update { it.copy(isCompletingOnboarding = true) }
        viewModelScope.launch {
            val session = activeCloudSync
            runCatching {
                storage.saveDisplayOptions(snapshot.display)
                storage.saveSpritePrefs(snapshot.spriteMode, snapshot.shinyEnabled)
                if (session != null) {
                    storage.saveAccountOnboarding(session.first, completed = true, step = 2)
                }
            }
            if (session != null) {
                runCatching {
                    session.second.saveUserPreferences(
                        appearance = snapshot.display.appearance,
                        proTheme = snapshot.display.proTheme,
                        spriteMode = snapshot.spriteMode,
                        defaultFormatId = snapshot.display.defaultFormatId,
                        onboardingCompleted = true,
                        onboardingStep = 2
                    )
                }
            }
            _uiState.update {
                it.copy(
                    isCompletingOnboarding = false,
                    onboardingState = OnboardingGateState.Completed,
                    showWelcomeHub = true
                )
            }
        }
    }

    private suspend fun syncPreferencesToCloud(
        onboardingCompleted: Boolean? = null,
        onboardingStep: Int? = null
    ) {
        val session = activeCloudSync ?: return
        val snapshot = _uiState.value
        val resolvedCompleted = onboardingCompleted ?: (snapshot.onboardingState is OnboardingGateState.Completed)
        val resolvedStep = onboardingStep ?: when (val gate = snapshot.onboardingState) {
            is OnboardingGateState.NeedsOnboarding -> gate.step
            is OnboardingGateState.Completed -> 2
            is OnboardingGateState.Loading -> return
        }
        runCatching {
            session.second.saveUserPreferences(
                appearance = snapshot.display.appearance,
                proTheme = snapshot.display.proTheme,
                spriteMode = snapshot.spriteMode,
                defaultFormatId = snapshot.display.defaultFormatId,
                onboardingCompleted = resolvedCompleted,
                onboardingStep = resolvedStep
            )
        }
    }

    private fun updateLibrary(teams: List<SavedTeam>) {
        _uiState.update { it.copy(savedTeams = teams) }
        viewModelScope.launch { runCatching { storage.saveTeams(teams) } }
    }

    fun pin(id: String) = updateLibrary(_uiState.value.savedTeams.togglePin(id))

    fun chooseCover(teamId: String, uid: String) {
        updateLibrary(_uiState.value.savedTeams.map { team ->
            if (team.id == teamId && !team.isExample && team.members.any { it.uid == uid })
                team.copy(coverUid = uid) else team
        })
    }

    fun reorder(uid: String, target: Int) {
        val next = _uiState.value.members.moveMember(uid, target)
        if (next !== _uiState.value.members) updateAndRecompute { it.copy(members = next) }
    }

    fun selectRegulation(regulationId: String) {
        aiAuditJob?.cancel()
        aiTeamGenJob?.cancel()
        val custom = _uiState.value.customRegulation
        val reg = resolveRegulation(regulationId, custom)
        updateAndRecompute { state ->
            val updatedMembers = state.members.map { m ->
                m.copy(
                    level = reg.defaultLevel,
                    simulateTera = if (reg.allowTera) m.simulateTera else false,
                    simulateMega = if (reg.allowMega) m.simulateMega else false
                )
            }
            state.copy(
                activeRegulation = reg,
                members = updatedMembers,
                aiAuditState = AiAuditState.Idle
            )
        }
        viewModelScope.launch {
            runCatching { storage.saveActiveRegulation(reg.id) }
            val (nextDiscovery, nextSnap) = DynamicDiscoveryEngine.selectDiscoveryItems(
                regulation = reg,
                liveMeta = _uiState.value.metaSyncMetadata.snapshot?.takeIf { it.formatId == reg.id },
                previousSnapshot = lastDiscoverySnapshot
            )
            lastDiscoverySnapshot = nextSnap
            runCatching { storage.saveDiscoveryWindowSnapshot(nextSnap) }
            _uiState.update { it.copy(discoveryItems = nextDiscovery) }
        }
        refreshMetaStats(forceRefresh = false)
    }

    fun adaptCurrentTeamToActiveRegulation() {
        val state = _uiState.value
        if (state.members.isEmpty()) return
        val reg = state.activeRegulation
        val (adapted, changes) = RegulationEngine.adaptTeamToRegulation(state.members, reg)
        if (changes.isEmpty() && adapted == state.members) {
            _uiState.update { it.copy(snackbarMessage = "L'équipe est déjà conforme à ${reg.shortName}.") }
            return
        }
        val summary = if (changes.isNotEmpty()) {
            "Adaptée à ${reg.shortName} : ${changes.take(2).joinToString(", ")}" +
                if (changes.size > 2) " (+${changes.size - 2})" else ""
        } else {
            "Équipe adaptée à ${reg.shortName}."
        }
        aiAuditJob?.cancel()
        updateAndRecompute { current ->
            current.copy(
                members = adapted,
                aiAuditState = AiAuditState.Idle,
                snackbarMessage = summary
            )
        }
    }

    fun updateCustomRegulation(updatedCustom: RegulationRuleset) {
        aiAuditJob?.cancel()
        val fixed = updatedCustom.copy(id = "custom", isCustom = true)
        updateAndRecompute { state ->
            state.copy(
                customRegulation = fixed,
                activeRegulation = fixed,
                aiAuditState = AiAuditState.Idle,
                snackbarMessage = "Règlement personnalisé appliqué."
            )
        }
        viewModelScope.launch {
            runCatching {
                storage.saveCustomRegulation(fixed)
                storage.saveActiveRegulation("custom")
            }
        }
    }

    fun createFromTemplate(team: SavedTeam) {
        loadSavedTeam(team.copy(id = "", name = "${team.name} (copie)"))
    }

    fun loadSavedTeam(team: SavedTeam) {
        aiAuditJob?.cancel()
        val reg = team.customRules ?: resolveRegulation(team.regulationId, _uiState.value.customRegulation)
        updateAndRecompute(newDraft = team.id.isBlank()) { state ->
            state.copy(
                showWelcomeHub = false,
                activeTab = NavTab.TEAM,
                activeTeamId = team.id,
                teamName = team.name,
                members = team.members,
                activeRegulation = reg,
                lastAiTeamStrategy = null,
                lastImportUnresolved = emptyList(),
                aiAuditState = AiAuditState.Idle,
                snackbarMessage = "Équipe chargée : ${team.name}"
            )
        }
        viewModelScope.launch { runCatching { storage.saveActiveRegulation(reg.id) } }
        refreshMetaStats(forceRefresh = false)
    }

    fun saveCurrentTeamAs(name: String, forceNewCopy: Boolean = false) {
        val state = _uiState.value
        if (state.members.isEmpty()) {
            _uiState.update { it.copy(snackbarMessage = "Ajoute un Pokémon avant de sauvegarder.") }
            return
        }
        val cleanName = name.trim().ifBlank { "Équipe ${state.activeRegulation.shortName}" }
        val existingIdx = state.savedTeams.indexOfFirst { it.id == state.activeTeamId }
        val reuseExisting = !forceNewCopy && existingIdx >= 0 && !state.activeTeamId.startsWith("preset_")
        val targetId = if (reuseExisting) state.activeTeamId else UUID.randomUUID().toString()

        val previous = state.savedTeams.getOrNull(existingIdx)
        val teamObj = SavedTeam(
            customRules = state.activeRegulation.takeIf { it.id == "custom" },
            pinned = reuseExisting && previous?.pinned == true,
            coverUid = previous?.coverUid?.takeIf { id -> state.members.any { it.uid == id } },
            savedScore = state.analysis.scores.overall.takeIf { state.members.isNotEmpty() && !state.isAnalyzing },
            id = targetId,
            name = cleanName,
            regulationId = state.activeRegulation.id,
            archetypeTag = if (state.activeRegulation.useStatPoints) "CHAMPIONS M-D"
            else if (state.analysis.scores.antiMetaIndex >= state.analysis.scores.metaIndex) "ANTI-META"
            else "META",
            members = state.members,
            lastModifiedEpochMs = System.currentTimeMillis()
        )
        val nextList = state.savedTeams.toMutableList().apply {
            val idx = indexOfFirst { it.id == teamObj.id }
            if (idx >= 0) set(idx, teamObj) else add(0, teamObj)
        }
        _uiState.update {
            it.copy(
                activeTeamId = teamObj.id,
                histories = it.historyForSave(targetId),
                undoVersionId = null,
                teamName = cleanName,
                savedTeams = nextList,
                snackbarMessage = if (forceNewCopy) "Copie enregistrée : $cleanName" else "Équipe sauvegardée localement."
            )
        }
        persistEditor(_uiState.value, historyChanged = true, includeLibrary = true)
    }

    fun duplicateSavedTeam(teamId: String) {
        val state = _uiState.value
        val source = state.savedTeams.firstOrNull { it.id == teamId } ?: return
        val copies = source.members.map { it.copy(uid = UUID.randomUUID().toString()) }
        val copy = source.copy(
            pinned = false,
            coverUid = copies.getOrNull(source.members.indexOfFirst { it.uid == source.coverUid })?.uid,
            id = UUID.randomUUID().toString(),
            name = "${source.name} (copie)",
            members = copies,
            lastModifiedEpochMs = System.currentTimeMillis()
        )
        val nextList = listOf(copy) + state.savedTeams
        _uiState.update {
            it.copy(
                savedTeams = nextList,
                snackbarMessage = "Équipe dupliquée : ${copy.name}"
            )
        }
        viewModelScope.launch { runCatching { storage.saveTeams(nextList) } }
    }

    fun renameSavedTeam(teamId: String, newName: String) {
        val clean = newName.trim()
        if (clean.isBlank()) return
        val state = _uiState.value
        val nextList = state.savedTeams.map { t ->
            if (t.id == teamId) t.copy(name = clean, lastModifiedEpochMs = System.currentTimeMillis()) else t
        }
        _uiState.update {
            it.copy(
                savedTeams = nextList,
                teamName = if (it.activeTeamId == teamId) clean else it.teamName,
                snackbarMessage = "Équipe renommée en « $clean »."
            )
        }
        viewModelScope.launch { runCatching { storage.saveTeams(nextList) } }
        if (_uiState.value.activeTeamId == teamId) persistEditor(_uiState.value)
    }

    fun deleteSavedTeam(teamId: String) {
        val wasActive = _uiState.value.activeTeamId == teamId
        val nextList = _uiState.value.savedTeams.filterNot { it.id == teamId }
        _uiState.update { state ->
            state.copy(
                savedTeams = nextList,
                activeTeamId = if (wasActive) "" else state.activeTeamId,
                histories = if (wasActive) state.histories - teamId - "" else state.histories - teamId,
                undoVersionId = null,
                snackbarMessage = "Équipe supprimée."
            )
        }
        persistEditor(_uiState.value, historyChanged = wasActive, includeLibrary = true, deletedId = teamId)
    }

    fun addOrReplacePokemonBySlug(slug: String, replaceIndex: Int? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingSpeciesDetail = true) }
            try {
                val species = pokeApi.getSpeciesDetails(slug)
                if (species == null) {
                    _uiState.update {
                        it.copy(
                            isLoadingSpeciesDetail = false,
                            snackbarMessage = "Impossible de charger les données de $slug."
                        )
                    }
                    return@launch
                }
                val reg = _uiState.value.activeRegulation
                val metaPreset = MetaDataset.ALL_META_ENTRIES.firstOrNull { it.slug == species.slug }
                val baseEvs = metaPreset?.evs ?: if (species.baseStats.atk >= species.baseStats.spa) {
                    StatSpread(4, 252, 0, 0, 0, 252)
                } else {
                    StatSpread(4, 0, 0, 252, 0, 252)
                }
                val fallbackMoves = species.notableMoves
                    .ifEmpty {
                        species.learnset
                            .mapNotNull { slugKey -> MoveCatalog.findMove(slugKey)?.nameEn }
                            .take(4)
                    }
                    .take(4)
                val resolvedMoves = metaPreset?.moves
                    ?.filter { species.canLearnMove(it) != false }
                    ?.take(4)
                    ?.ifEmpty { fallbackMoves }
                    ?: fallbackMoves

                val newMember = TeamMember(
                    species = species,
                    item = metaPreset?.item ?: "",
                    ability = metaPreset?.ability ?: species.abilities.firstOrNull().orEmpty(),
                    level = reg.defaultLevel,
                    teraType = metaPreset?.teraType ?: species.types.firstOrNull() ?: PokemonType.NORMAL,
                    nature = metaPreset?.nature ?: if (species.baseStats.atk >= species.baseStats.spa) Nature.JOLLY else Nature.TIMID,
                    evs = baseEvs,
                    spSpread = if (reg.useStatPoints) baseEvs.toChampionsSp() else null,
                    moves = resolvedMoves
                )

                aiAuditJob?.cancel()
                updateAndRecompute { state ->
                    val list = state.members.toMutableList()
                    val message: String
                    if (replaceIndex != null && replaceIndex in list.indices) {
                        list[replaceIndex] = newMember
                        message = "${species.nameFr} remplace le slot ${replaceIndex + 1}."
                    } else if (list.size < 6) {
                        list.add(newMember)
                        message = "${species.nameFr} ajouté à l'équipe."
                    } else {
                        message = "Équipe complète (6/6). Touchez un Pokémon pour le remplacer."
                    }
                    state.copy(
                        members = list,
                        isLoadingSpeciesDetail = false,
                        aiAuditState = AiAuditState.Idle,
                        snackbarMessage = message
                    )
                }
            } catch (e: CancellationException) {
                _uiState.update { it.copy(isLoadingSpeciesDetail = false) }
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Failed to load species details for $slug", e)
                _uiState.update {
                    it.copy(
                        isLoadingSpeciesDetail = false,
                        snackbarMessage = "Erreur de chargement pour $slug."
                    )
                }
            }
        }
    }

    fun updateTeamMember(updated: TeamMember) {
        aiAuditJob?.cancel()
        updateAndRecompute { state ->
            val list = state.members.map { if (it.uid == updated.uid) updated else it }
            state.copy(members = list, aiAuditState = AiAuditState.Idle)
        }
    }

    fun removeTeamMember(uid: String) {
        aiAuditJob?.cancel()
        updateAndRecompute { state ->
            state.copy(
                members = state.members.filterNot { it.uid == uid },
                aiAuditState = AiAuditState.Idle
            )
        }
    }

    fun toggleMemberLock(uid: String) {
        updateAndRecompute { state ->
            val list = state.members.map { m ->
                if (m.uid == uid) m.copy(isLocked = !m.isLocked) else m
            }
            state.copy(members = list)
        }
    }

    fun toggleSimulateTera(uid: String) {
        updateAndRecompute { state ->
            val list = state.members.map { m ->
                if (m.uid == uid) m.copy(simulateTera = !m.simulateTera) else m
            }
            state.copy(members = list)
        }
    }

    fun toggleSimulateMega(uid: String) {
        updateAndRecompute { state ->
            val list = state.members.map { m ->
                if (m.uid == uid && m.activeMegaForm != null) m.copy(simulateMega = !m.simulateMega) else m
            }
            state.copy(members = list)
        }
    }

    fun toggleTailwind() {
        updateAndRecompute(persistDraft = false) { it.copy(tailwindActive = !it.tailwindActive) }
    }

    fun toggleOpponentTailwind() {
        updateAndRecompute(persistDraft = false) { it.copy(opponentTailwindActive = !it.opponentTailwindActive) }
    }

    fun toggleTrickRoom() {
        updateAndRecompute(persistDraft = false) { it.copy(trickRoomActive = !it.trickRoomActive) }
    }

    fun setWeather(weather: WeatherCondition) {
        updateAndRecompute(persistDraft = false) { it.copy(weather = weather) }
    }

    fun setTerrain(terrain: TerrainCondition) {
        updateAndRecompute(persistDraft = false) { it.copy(terrain = terrain) }
    }

    fun selectAffinityType(type: PokemonType?) {
        _uiState.update { state ->
            state.copy(selectedAffinityType = if (state.selectedAffinityType == type) null else type)
        }
    }

    /**
     * Imports a Showdown Poképaste safely as a NEW draft (never overwrites an existing saved team!).
     * Resolves cached species synchronously and attempts remote PokéAPI lookup for any unresolved blocks.
     */
    fun importPokepaste(rawText: String): Boolean {
        val defaultLevel = _uiState.value.activeRegulation.defaultLevel
        val initialResult = ShowdownParser.parsePokepasteDetailed(
            rawText = rawText,
            defaultLevel = defaultLevel,
            speciesResolver = { pokeApi.findCachedSpeciesSync(it) }
        )

        if (initialResult.members.isEmpty() && initialResult.unresolvedEntries.isEmpty()) {
            _uiState.update { it.copy(snackbarMessage = "Aucun Pokémon reconnu dans ce Poképaste.") }
            return false
        }

        if (initialResult.unresolvedEntries.isEmpty()) {
            applyImportedTeam(initialResult.members, emptyList())
            return true
        }

        // Resolve remaining species asynchronously via PokéAPI without silently dropping anything
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingSpeciesDetail = true) }
            try {
                val resolvedMap = mutableMapOf<String, PokemonSpecies>()
                for (entry in initialResult.unresolvedEntries) {
                    pokeApi.getSpeciesDetails(entry.rawName)?.let { sp ->
                        resolvedMap[entry.rawName.lowercase()] = sp
                    }
                }
                val finalResult = ShowdownParser.parsePokepasteDetailed(
                    rawText = rawText,
                    defaultLevel = defaultLevel,
                    speciesResolver = { name ->
                        pokeApi.findCachedSpeciesSync(name) ?: resolvedMap[name.lowercase()]
                    }
                )
                _uiState.update { it.copy(isLoadingSpeciesDetail = false) }
                if (finalResult.members.isEmpty()) {
                    _uiState.update {
                        it.copy(
                            lastImportUnresolved = finalResult.unresolvedEntries,
                            snackbarMessage = "Import impossible : ${finalResult.unresolvedEntries.size} espèce(s) non reconnue(s)."
                        )
                    }
                } else {
                    applyImportedTeam(finalResult.members, finalResult.unresolvedEntries)
                }
            } catch (e: CancellationException) {
                _uiState.update { it.copy(isLoadingSpeciesDetail = false) }
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Pokepaste async species resolution failed", e)
                _uiState.update {
                    it.copy(
                        isLoadingSpeciesDetail = false,
                        snackbarMessage = "Erreur réseau lors de l'import Showdown."
                    )
                }
            }
        }
        return true
    }

    private fun applyImportedTeam(
        members: List<TeamMember>,
        unresolved: List<ImportUnresolvedEntry>
    ) {
        aiAuditJob?.cancel()
        val msg = if (unresolved.isEmpty()) {
            "${members.size} Pokémon importés dans un nouveau brouillon."
        } else {
            "${members.size} Pokémon importés • ${unresolved.size} non résolu(s) : ${unresolved.joinToString { it.rawName }}"
        }
        updateAndRecompute(newDraft = true) { state ->
            state.copy(
                showWelcomeHub = false,
                activeTab = NavTab.TEAM,
                activeTeamId = "", // NEVER overwrite an existing saved team!
                teamName = "Import Showdown (${members.size} Pokémon)",
                members = members,
                lastImportUnresolved = unresolved,
                lastAiTeamStrategy = null,
                aiAuditState = AiAuditState.Idle,
                snackbarMessage = msg
            )
        }
    }

    fun exportPokepaste(team: SavedTeam? = null): String {
        val state = _uiState.value
        val rules = team?.let { resolveRegulation(it.regulationId, state.customRegulation) }
            ?: state.activeRegulation
        return ShowdownParser.exportPokepaste(
            members = team?.members ?: state.members,
            useStatPoints = rules.useStatPoints,
            includeTeraType = rules.allowTera
        )
    }

    fun generateShareLink(team: SavedTeam? = null): String = ShowdownParser.encodeShareLink(
        teamName = team?.name ?: _uiState.value.teamName,
        regulationId = team?.regulationId ?: _uiState.value.activeRegulation.id,
        members = team?.members ?: _uiState.value.members
    )

    fun importShareLink(code: String): Boolean {
        val decoded = ShowdownParser.decodeShareLink(code)
        if (decoded == null) {
            _uiState.update { it.copy(snackbarMessage = "Lien de partage invalide ou corrompu.") }
            return false
        }
        aiAuditJob?.cancel()
        val (name, regId, members) = decoded
        val reg = resolveRegulation(regId, _uiState.value.customRegulation)
        val regChanged = reg.id != _uiState.value.activeRegulation.id
        updateAndRecompute(newDraft = true) { state ->
            state.copy(
                showWelcomeHub = false,
                activeTab = NavTab.TEAM,
                activeTeamId = "", // Always load shared link as a new draft
                teamName = name,
                activeRegulation = reg,
                members = members,
                lastImportUnresolved = emptyList(),
                aiAuditState = AiAuditState.Idle,
                snackbarMessage = "Équipe partagée chargée : $name"
            )
        }
        if (regChanged) {
            viewModelScope.launch { runCatching { storage.saveActiveRegulation(reg.id) } }
            refreshMetaStats(forceRefresh = false)
        }
        return true
    }

    /**
     * Loads a community-published team into the user's active roster with its matching regulation.
     */
    fun loadCommunityTeam(title: String, regulationId: String, pokepaste: String) {
        val reg = resolveRegulation(regulationId, _uiState.value.customRegulation)
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingSpeciesDetail = true) }
            try {
                val initial = ShowdownParser.parsePokepasteDetailed(
                    rawText = pokepaste,
                    defaultLevel = reg.defaultLevel,
                    speciesResolver = { pokeApi.findCachedSpeciesSync(it) }
                )
                val resolvedMap = mutableMapOf<String, PokemonSpecies>()
                for (entry in initial.unresolvedEntries) {
                    pokeApi.getSpeciesDetails(entry.rawName)?.let { sp ->
                        resolvedMap[entry.rawName.lowercase()] = sp
                    }
                }
                val finalResult = if (initial.unresolvedEntries.isEmpty()) initial else {
                    ShowdownParser.parsePokepasteDetailed(
                        rawText = pokepaste,
                        defaultLevel = reg.defaultLevel,
                        speciesResolver = { name ->
                            pokeApi.findCachedSpeciesSync(name) ?: resolvedMap[name.lowercase()]
                        }
                    )
                }
                if (finalResult.members.isEmpty()) {
                    _uiState.update {
                        it.copy(
                            isLoadingSpeciesDetail = false,
                            snackbarMessage = "Impossible d'importer cette équipe communautaire."
                        )
                    }
                    return@launch
                }
                aiAuditJob?.cancel()
                updateAndRecompute(newDraft = true) { state ->
                    state.copy(
                        showWelcomeHub = false,
                        activeTab = NavTab.TEAM,
                        activeTeamId = "",
                        teamName = title.ifBlank { "Équipe communauté" },
                        activeRegulation = reg,
                        members = finalResult.members,
                        isLoadingSpeciesDetail = false,
                        lastImportUnresolved = finalResult.unresolvedEntries,
                        lastAiTeamStrategy = null,
                        aiAuditState = AiAuditState.Idle,
                        snackbarMessage = "Équipe chargée : $title"
                    )
                }
                runCatching { storage.saveActiveRegulation(reg.id) }
                refreshMetaStats(forceRefresh = false)
            } catch (e: CancellationException) {
                _uiState.update { it.copy(isLoadingSpeciesDetail = false) }
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Community team import failed", e)
                _uiState.update {
                    it.copy(
                        isLoadingSpeciesDetail = false,
                        snackbarMessage = "Erreur lors du chargement de l'équipe communautaire."
                    )
                }
            }
        }
    }

    /**
     * Applies a community comment's correction proposal (corrected Poképaste or Pokémon swap)
     * onto the post's team and opens it directly in the editor/analyzer.
     */
    fun applyCommunityCommentCorrection(post: TeamPost, comment: TeamComment) {
        if (comment.correctionPokepaste.isNotBlank()) {
            val label = "${post.title.ifBlank { "Équipe" }} (corrigée)"
            loadCommunityTeam(label, post.regulationId, comment.correctionPokepaste)
            return
        }
        val reg = resolveRegulation(post.regulationId, _uiState.value.customRegulation)
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingSpeciesDetail = true) }
            try {
                val parsed = ShowdownParser.parsePokepasteDetailed(
                    rawText = post.pokepaste,
                    defaultLevel = reg.defaultLevel,
                    speciesResolver = { pokeApi.findCachedSpeciesSync(it) }
                )
                val resolvedMap = mutableMapOf<String, PokemonSpecies>()
                for (entry in parsed.unresolvedEntries) {
                    pokeApi.getSpeciesDetails(entry.rawName)?.let { sp ->
                        resolvedMap[entry.rawName.lowercase()] = sp
                    }
                }
                val baseMembers = (if (parsed.unresolvedEntries.isEmpty()) parsed else {
                    ShowdownParser.parsePokepasteDetailed(
                        rawText = post.pokepaste,
                        defaultLevel = reg.defaultLevel,
                        speciesResolver = { name ->
                            pokeApi.findCachedSpeciesSync(name) ?: resolvedMap[name.lowercase()]
                        }
                    )
                }).members.toMutableList()

                val inQuery = when {
                    comment.correctionInId > 0 -> {
                        _uiState.value.pokedexIndex.firstOrNull { it.id == comment.correctionInId }?.slug
                            ?: PokemonDatabase.EMBEDDED_SPECIES.firstOrNull { it.id == comment.correctionInId }?.slug
                            ?: comment.correctionInId.toString()
                    }
                    comment.correctionInName.isNotBlank() -> {
                        val key = PokemonDatabase.normalizeKey(comment.correctionInName)
                        _uiState.value.pokedexIndex.firstOrNull {
                            PokemonDatabase.normalizeKey(it.nameFr) == key ||
                                PokemonDatabase.normalizeKey(it.nameEn) == key ||
                                PokemonDatabase.normalizeKey(it.slug) == key
                        }?.slug ?: comment.correctionInName
                    }
                    else -> null
                }

                val replacementSpecies = inQuery?.let { q ->
                    pokeApi.findCachedSpeciesSync(q) ?: pokeApi.getSpeciesDetails(q)
                }

                if (replacementSpecies == null) {
                    _uiState.update {
                        it.copy(
                            isLoadingSpeciesDetail = false,
                            snackbarMessage = "Impossible de résoudre le Pokémon proposé."
                        )
                    }
                    return@launch
                }

                val metaPreset = MetaDataset.ALL_META_ENTRIES.firstOrNull { it.slug == replacementSpecies.slug }
                val baseEvs = metaPreset?.evs ?: if (replacementSpecies.baseStats.atk >= replacementSpecies.baseStats.spa) {
                    StatSpread(4, 252, 0, 0, 0, 252)
                } else {
                    StatSpread(4, 0, 0, 252, 0, 252)
                }
                val fallbackMoves = replacementSpecies.notableMoves
                    .ifEmpty {
                        replacementSpecies.learnset
                            .mapNotNull { slugKey -> MoveCatalog.findMove(slugKey)?.nameEn }
                            .take(4)
                    }
                    .take(4)
                val resolvedMoves = metaPreset?.moves
                    ?.filter { replacementSpecies.canLearnMove(it) != false }
                    ?.take(4)
                    ?.ifEmpty { fallbackMoves }
                    ?: fallbackMoves
                val newMember = TeamMember(
                    species = replacementSpecies,
                    item = metaPreset?.item ?: "",
                    ability = metaPreset?.ability ?: replacementSpecies.abilities.firstOrNull().orEmpty(),
                    level = reg.defaultLevel,
                    teraType = metaPreset?.teraType ?: replacementSpecies.types.firstOrNull() ?: PokemonType.NORMAL,
                    nature = metaPreset?.nature
                        ?: if (replacementSpecies.baseStats.atk >= replacementSpecies.baseStats.spa) Nature.JOLLY else Nature.TIMID,
                    evs = baseEvs,
                    spSpread = if (reg.useStatPoints) baseEvs.toChampionsSp() else null,
                    moves = resolvedMoves
                )

                val outKey = PokemonDatabase.normalizeKey(comment.correctionOutName)
                val replaceIdx = baseMembers.indexOfFirst { m ->
                    (comment.correctionOutId > 0 && (m.activeSpriteId == comment.correctionOutId || m.species.id == comment.correctionOutId)) ||
                        (outKey.isNotBlank() && (
                            PokemonDatabase.normalizeKey(m.species.nameFr) == outKey ||
                                PokemonDatabase.normalizeKey(m.species.nameEn) == outKey
                            ))
                }
                if (replaceIdx >= 0) {
                    baseMembers[replaceIdx] = newMember
                } else if (baseMembers.size < 6) {
                    baseMembers.add(newMember)
                } else {
                    baseMembers[baseMembers.lastIndex] = newMember
                }

                aiAuditJob?.cancel()
                updateAndRecompute(newDraft = true) { state ->
                    state.copy(
                        showWelcomeHub = false,
                        activeTab = NavTab.TEAM,
                        activeTeamId = "",
                        teamName = "${post.title.ifBlank { "Équipe" }} (${replacementSpecies.nameFr})",
                        activeRegulation = reg,
                        members = baseMembers,
                        isLoadingSpeciesDetail = false,
                        lastAiTeamStrategy = null,
                        aiAuditState = AiAuditState.Idle,
                        snackbarMessage = "Correction appliquée : ${replacementSpecies.nameFr}"
                    )
                }
                runCatching { storage.saveActiveRegulation(reg.id) }
                refreshMetaStats(forceRefresh = false)
            } catch (e: CancellationException) {
                _uiState.update { it.copy(isLoadingSpeciesDetail = false) }
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Comment correction apply failed", e)
                _uiState.update {
                    it.copy(
                        isLoadingSpeciesDetail = false,
                        snackbarMessage = "Erreur lors de l'application de la correction."
                    )
                }
            }
        }
    }

    /**
     * Applies a micro-adjustment safely: NEVER pads with duplicate "Protect" moves!
     */
    private fun commitAdvice(transform: (AnalyzerUiState) -> AnalyzerUiState) {
        val current = _uiState.value
        val next = transform(current)
        if (next === current) return
        aiAuditJob?.cancel()
        _uiState.value = next
        scheduleAnalysisAndDraftPersist(persistDraft = true, historyChanged = true)
        if (current.activeRegulation != next.activeRegulation) refreshMetaStats(forceRefresh = false)
    }

    fun applyMicroAdjustment(adj: MicroAdjustment) = commitAdvice { it.withAdjustment(adj) }

    fun applyReplacement(candidate: ReplacementCandidate) = commitAdvice { it.withReplacement(candidate) }

    fun restoreVersion(id: String) = commitAdvice { it.withRestoredVersion(id, ::resolveRegulation) }

    fun runAiStrategicAudit() {
        val state = _uiState.value
        if (state.members.isEmpty()) {
            _uiState.update { it.copy(snackbarMessage = "Ajoutez au moins un Pokémon avant l'audit IA.") }
            return
        }

        val deterministicJson = state.analysis.toDeterministicJsonReport(state.members)
        aiAuditJob?.cancel()
        aiAuditJob = viewModelScope.launch {
            val contextSupplement = withContext(Dispatchers.Default) {
                val adv = ProAnalyticsEngine.computeAdvancedAnalytics(state.members, state.analysis)
                val radarSummary = adv.radarAxes.joinToString(", ") { "${it.labelFr}=${it.score}/100" }
                val metaSource = "${state.metaSyncMetadata.sourceLabelFr} (${state.metaSyncMetadata.lastUpdatedLabelFr})"
                "Radar 6 axes : $radarSummary | Polyvalence : ${adv.versatilityScore}/100 | " +
                    "Faiblesses critiques : ${state.analysis.affinity.criticalWeaknesses.size} | Live Meta : $metaSource"
            }

            _uiState.update { it.copy(aiAuditState = AiAuditState.Loading) }
            try {
                val fullText = aiCoach.streamStrategicAudit(
                    deterministicReportJson = deterministicJson,
                    proContextSupplement = contextSupplement,
                    onStartAttempt = {
                        _uiState.update { it.copy(aiAuditState = AiAuditState.Loading) }
                    },
                    onChunkAccumulated = { partial ->
                        _uiState.update { it.copy(aiAuditState = AiAuditState.Streaming(partial)) }
                    }
                )
                if (fullText.isNotBlank()) {
                    _uiState.update {
                        it.copy(aiAuditState = AiAuditState.Success(fullText))
                    }
                } else {
                    _uiState.update {
                        it.copy(aiAuditState = AiAuditState.Error("Gemini a renvoyé une réponse vide. Réessayez."))
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI Strategic Audit timed out", e)
                _uiState.update {
                    it.copy(aiAuditState = AiAuditState.Error(AiCoachService.formatAiErrorFr(e, isTeamGeneration = false)))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Strategic Audit failed", e)
                _uiState.update {
                    it.copy(
                        aiAuditState = AiAuditState.Error(
                            AiCoachService.formatAiErrorFr(e, isTeamGeneration = false)
                        )
                    )
                }
            }
        }
    }

    /**
     * Generates a competitive team with Gemini behind a strict deterministic validation gate
     * + 1 bounded repair retry feeding exact [RegulationEngine] errors back to Gemini.
     */
    fun generateTeamWithAi(userPrompt: String) {
        val cleanPrompt = userPrompt.trim().ifBlank { "Crée-moi une équipe équilibrée pour contrer la meta actuelle" }
        val activeReg = _uiState.value.activeRegulation

        aiTeamGenJob?.cancel()
        aiTeamGenJob = viewModelScope.launch {
            _uiState.update { it.copy(aiTeamGenState = AiTeamGenState.Loading) }
            try {
                var feedback = emptyList<String>()
                var acceptedResult: Pair<com.example.ai.GeneratedTeamBlueprint, com.example.ai.AiTeamValidationResult>? = null
                var lastRejectionReasons = emptyList<String>()

                for (attempt in 1..2) {
                    val blueprint = aiCoach.generateCompetitiveTeam(
                        userPrompt = cleanPrompt,
                        regulation = activeReg,
                        correctionFeedback = feedback
                    )
                    val validationResult = AiTeamValidator.validateBlueprint(
                        blueprint = blueprint,
                        regulation = activeReg,
                        speciesResolver = { slug ->
                            pokeApi.findCachedSpeciesSync(slug) ?: pokeApi.getSpeciesDetails(slug)
                        },
                        allowAutoAdapt = attempt == 2
                    )
                    if (validationResult.isAccepted) {
                        acceptedResult = blueprint to validationResult
                        break
                    } else {
                        lastRejectionReasons = validationResult.rejectionReasonsFr
                        feedback = validationResult.rejectionReasonsFr
                    }
                }

                if (acceptedResult == null) {
                    val detail = lastRejectionReasons.take(3).joinToString(" • ")
                    _uiState.update {
                        it.copy(
                            aiTeamGenState = AiTeamGenState.Error(
                                "Équipe IA rejetée par le validateur ${activeReg.shortName} : $detail"
                            )
                        )
                    }
                    return@launch
                }

                val (blueprint, validated) = acceptedResult
                updateAndRecompute(newDraft = true) { state ->
                    val preservedHistories = if (state.members.isNotEmpty() && state.hasUnsavedChanges) {
                        val beforeVersion = TeamVersion(
                            label = "Avant génération IA",
                            draft = state.draftSnapshot(),
                            overallScore = state.analysis.scores.overall
                        )
                        val key = state.activeTeamId
                        val currentList = state.histories[key].orEmpty()
                        state.histories + (key to (listOf(beforeVersion) + currentList).take(TeamHistory.LIMIT))
                    } else state.histories
                    state.copy(
                        showWelcomeHub = false,
                        activeTab = NavTab.TEAM,
                        activeTeamId = "",
                        teamName = blueprint.teamName,
                        members = validated.members,
                        histories = preservedHistories,
                        lastAiTeamStrategy = blueprint.strategySummary.takeIf { it.isNotBlank() },
                        lastImportUnresolved = emptyList(),
                        aiAuditState = AiAuditState.Idle,
                        aiTeamGenState = AiTeamGenState.Success(
                            teamName = blueprint.teamName,
                            strategySummary = blueprint.strategySummary
                        ),
                        snackbarMessage = "Équipe IA validée (${activeReg.shortName}) : ${blueprint.teamName}"
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI Team Generation timed out", e)
                _uiState.update {
                    it.copy(
                        aiTeamGenState = AiTeamGenState.Error(
                            AiCoachService.formatAiErrorFr(e, isTeamGeneration = true)
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Team Generation failed", e)
                _uiState.update {
                    it.copy(
                        aiTeamGenState = AiTeamGenState.Error(
                            AiCoachService.formatAiErrorFr(e, isTeamGeneration = true)
                        )
                    )
                }
            }
        }
    }

    fun clearAiTeamGenState() {
        _uiState.update { it.copy(aiTeamGenState = AiTeamGenState.Idle) }
    }

    fun dismissAiStrategyBanner() {
        _uiState.update { it.copy(lastAiTeamStrategy = null) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null, undoVersionId = null) }
    }

    fun showFeedback(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun applySmartOptimizerProposal(proposal: OptimizerProposal) {
        commitAdvice { state ->
            val maxLimit = if (state.entitlement.hasAccess(ProModule.TEAM_EVOLUTION)) {
                TeamHistory.PRO_LIMIT
            } else TeamHistory.LIMIT
            val beforeVersion = TeamVersion(
                label = "Avant Smart Optimizer (${proposal.orientation.labelFr})",
                draft = state.draftSnapshot(),
                overallScore = state.analysis.scores.overall
            )
            state.copy(
                members = proposal.proposedMembers,
                histories = state.histories + (state.activeTeamId to TeamHistory.prepend(beforeVersion, state.history, maxLimit)),
                undoVersionId = beforeVersion.id,
                aiAuditState = AiAuditState.Idle,
                snackbarMessage = "Smart Optimizer appliqué : ${proposal.beforeScores.overall} → ${proposal.afterScores.overall}/100"
            )
        }
    }

    // =========================================================================
    // PokéMeta 2.5 — Tournament Mode & Team Evolution
    // =========================================================================

    fun createTournamentDossier(title: String, dateLabel: String) {
        val state = _uiState.value
        val dossier = TournamentDossier(
            title = title.trim().ifBlank { "Tournoi" },
            eventDateLabel = dateLabel.trim().ifBlank { "À définir" },
            regulationId = state.activeRegulation.id,
            teamName = state.teamName
        )
        val next = listOf(dossier) + state.tournamentDossiers
        _uiState.update {
            it.copy(
                tournamentDossiers = next,
                snackbarMessage = "Dossier de tournoi créé : ${dossier.title}"
            )
        }
        viewModelScope.launch { runCatching { tournamentRepo.saveAll(next) } }
    }

    fun updateTournamentDossier(updated: TournamentDossier) {
        val stamped = updated.copy(updatedAtEpochMs = System.currentTimeMillis())
        val next = _uiState.value.tournamentDossiers.map { if (it.id == stamped.id) stamped else it }
        _uiState.update { it.copy(tournamentDossiers = next) }
        viewModelScope.launch { runCatching { tournamentRepo.saveAll(next) } }
    }

    fun deleteTournamentDossier(dossierId: String) {
        val next = _uiState.value.tournamentDossiers.filterNot { it.id == dossierId }
        _uiState.update {
            it.copy(
                tournamentDossiers = next,
                snackbarMessage = "Dossier de tournoi supprimé."
            )
        }
        viewModelScope.launch { runCatching { tournamentRepo.saveAll(next) } }
    }

    fun saveEvolutionSnapshot(label: String, note: String) {
        val state = _uiState.value
        if (state.members.isEmpty()) {
            showFeedback("Ajoutez un Pokémon avant d'enregistrer une version.")
            return
        }
        val maxLimit = if (state.entitlement.hasAccess(ProModule.TEAM_EVOLUTION)) {
            TeamHistory.PRO_LIMIT
        } else TeamHistory.LIMIT
        val version = TeamVersion(
            label = label.trim().ifBlank { "Version" },
            draft = state.draftSnapshot(),
            note = note.trim(),
            overallScore = state.analysis.scores.overall
        )
        val nextHistories = state.histories + (state.activeTeamId to TeamHistory.prepend(version, state.history, maxLimit))
        _uiState.update {
            it.copy(
                histories = nextHistories,
                snackbarMessage = "Version « ${version.label} » enregistrée."
            )
        }
        persistEditor(_uiState.value, historyChanged = true)
    }

    fun toggleVersionFavorite(versionId: String) {
        val state = _uiState.value
        val updatedList = state.history.map { v ->
            if (v.id == versionId) v.copy(isFavorite = !v.isFavorite) else v
        }
        _uiState.update { it.copy(histories = it.histories + (it.activeTeamId to updatedList)) }
        persistEditor(_uiState.value, historyChanged = true)
    }

    fun updateVersionMeta(versionId: String, newLabel: String, newNote: String) {
        val state = _uiState.value
        val updatedList = state.history.map { v ->
            if (v.id == versionId) v.copy(label = newLabel.trim().ifBlank { v.label }, note = newNote.trim()) else v
        }
        _uiState.update {
            it.copy(
                histories = it.histories + (it.activeTeamId to updatedList),
                snackbarMessage = "Version mise à jour."
            )
        }
        persistEditor(_uiState.value, historyChanged = true)
    }

    // =========================================================================
    // PokéMeta 2.5 — Cloud Sync State & Personal Data Export (JSON)
    // =========================================================================

    fun setCloudSyncSummary(summary: CloudSyncSummary) {
        _uiState.update { it.copy(cloudSyncSummary = summary) }
    }

    fun applySyncedWorkspace(
        teams: List<SavedTeam>,
        dossiers: List<TournamentDossier>,
        summary: CloudSyncSummary
    ) {
        _uiState.update {
            it.copy(
                savedTeams = teams,
                tournamentDossiers = dossiers,
                cloudSyncSummary = summary,
                snackbarMessage = summary.statusMessageFr
            )
        }
        viewModelScope.launch {
            runCatching { storage.saveTeams(teams) }
            runCatching { tournamentRepo.saveAll(dossiers) }
        }
    }

    fun applyResolvedConflictTeams(conflictTeamId: String, resolvedTeams: List<SavedTeam>) {
        val current = _uiState.value
        val nextList = current.savedTeams.toMutableList()
        for (team in resolvedTeams) {
            val idx = nextList.indexOfFirst { it.id == team.id }
            if (idx >= 0) nextList[idx] = team else nextList.add(0, team)
        }
        val remaining = current.cloudSyncSummary.conflicts.filterNot { it.teamId == conflictTeamId }
        val updatedSummary = current.cloudSyncSummary.copy(
            conflicts = remaining,
            statusMessageFr = if (remaining.isEmpty()) "Tous les conflits sont résolus." else "${remaining.size} conflit(s) restant(s)."
        )
        _uiState.update {
            it.copy(
                savedTeams = nextList,
                cloudSyncSummary = updatedSummary,
                snackbarMessage = "Conflit résolu avec succès."
            )
        }
        viewModelScope.launch { runCatching { storage.saveTeams(nextList) } }
    }

    fun exportPersonalDataJson(): String {
        val state = _uiState.value
        val root = JSONObject().apply {
            put("appVersion", "2.5")
            put("exportedAtEpochMs", System.currentTimeMillis())
            put("activeFormatId", state.activeRegulation.id)
            put(
                "savedTeams",
                JSONObject(
                    TeamStorageRepository.serializeSavedTeamsToJson(
                        state.savedTeams.filterNot { it.isExample }
                    )
                )
            )
            val historiesObj = JSONObject()
            state.histories.forEach { (teamId, versions) ->
                historiesObj.put(teamId.ifBlank { "draft" }, JSONArray(TeamHistory.encode(versions)))
            }
            put("histories", historiesObj)
            put("tournamentDossiers", JSONArray(TournamentRepository.encodeList(state.tournamentDossiers)))
        }
        return root.toString(2)
    }
}

