package com.example.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiAuditState
import com.example.ai.AiCoachService
import com.example.ai.AiTeamGenState
import com.example.ai.AiTeamValidator
import com.example.data.*
import com.example.engine.*
import com.example.model.*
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
    val snackbarMessage: String? = null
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
        lastAnalysisTab = if (tab == NavTab.TEAM || tab == NavTab.AI_COACH) lastAnalysisTab else tab
    )
}

class AnalyzerViewModel(application: Application) : AndroidViewModel(application) {

    private val storage = TeamStorageRepository(application.applicationContext)
    private val pokeApi = PokeApiRepository(application.applicationContext)
    private val regSync = RegulationSyncRepository(application.applicationContext)
    private val metaRepo = MetaRepository(application.applicationContext)
    private val aiCoach = AiCoachService()

    private val _uiState = MutableStateFlow(AnalyzerUiState())
    val uiState: StateFlow<AnalyzerUiState> = _uiState.asStateFlow()

    private var analysisJob: Job? = null
    private var moveHydrationJob: Job? = null
    private var aiAuditJob: Job? = null
    private var aiTeamGenJob: Job? = null
    private var metaSyncJob: Job? = null
    private var latestSyncedChampionsReg: RegulationRuleset? = null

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
            _uiState.update { state ->
                state.copy(
                    histories = histories,
                    libraryReady = true,
                    activeTeamId = initialTeamId,
                    teamName = initialTeamName,
                    members = initialMembers,
                    savedTeams = saved,
                    activeRegulation = if (draft != null) regulation else
                        saved.firstOrNull { it.id == initialTeamId }?.customRules ?: regulation,
                    customRegulation = customReg,
                    spriteMode = spritePrefs.first,
                    shinyEnabled = spritePrefs.second,
                    display = options,
                    isDarkTheme = options.appearance == Appearance.DARK
                )
            }
            // Compute initial analysis synchronously in background first, then trigger remote syncs without racing
            scheduleAnalysisAndDraftPersist(persistDraft = false)
            syncFullPokedex()
            syncChampionsRegulationOnLaunch()
            refreshMetaStats(forceRefresh = false)
        }
    }

    private fun syncChampionsRegulationOnLaunch() {
        viewModelScope.launch {
            val (updatedChampReg, status) = regSync.loadOrSyncChampionsRegulation(forceRemoteCheck = false)
            latestSyncedChampionsReg = updatedChampReg
            _uiState.update { state ->
                val updatedActive = when (state.activeRegulation.id) {
                    RegulationsCatalog.DEFAULT_REGULATION_ID -> updatedChampReg
                    "champions_reg_md_solo" -> resolveRegulation("champions_reg_md_solo", state.customRegulation)
                    else -> state.activeRegulation
                }
                state.copy(
                    activeRegulation = updatedActive,
                    regulationSyncStatus = status
                )
            }
            scheduleAnalysisAndDraftPersist(persistDraft = false)
        }
    }

    fun refreshChampionsRegulation() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshingRegulation = true) }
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
        }
    }

    fun refreshMetaStats(forceRefresh: Boolean = false) {
        metaSyncJob?.cancel()
        val reg = _uiState.value.activeRegulation
        metaSyncJob = viewModelScope.launch {
            val meta = metaRepo.loadMetaForRegulation(reg, forceRefresh = forceRefresh)
            _uiState.update { it.copy(metaSyncMetadata = meta) }
            scheduleAnalysisAndDraftPersist(persistDraft = false)
        }
    }

    private fun syncFullPokedex() {
        viewModelScope.launch {
            _uiState.update { it.copy(isPokedexSyncing = true) }
            val index = pokeApi.loadFullPokedexIndex()
            _uiState.update { it.copy(pokedexIndex = index, isPokedexSyncing = false) }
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
                        _uiState.update { it.copy(analysis = recomputed) }
                    }
                }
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
        viewModelScope.launch { storage.saveSpritePrefs(mode, _uiState.value.shinyEnabled) }
    }

    fun toggleShiny() {
        val next = !_uiState.value.shinyEnabled
        _uiState.update { it.copy(shinyEnabled = next) }
        viewModelScope.launch { storage.saveSpritePrefs(_uiState.value.spriteMode, next) }
    }

    fun configure(options: DisplayOptions) {
        _uiState.update { it.copy(display = options, isDarkTheme = options.appearance == Appearance.DARK) }
        viewModelScope.launch { storage.saveDisplayOptions(options) }
    }

    private fun updateLibrary(teams: List<SavedTeam>) {
        _uiState.update { it.copy(savedTeams = teams) }
        viewModelScope.launch { storage.saveTeams(teams) }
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
        viewModelScope.launch { storage.saveActiveRegulation(reg.id) }
        refreshMetaStats(forceRefresh = false)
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
            storage.saveCustomRegulation(fixed)
            storage.saveActiveRegulation("custom")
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
        viewModelScope.launch { storage.saveActiveRegulation(reg.id) }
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
        viewModelScope.launch { storage.saveTeams(nextList) }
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
        viewModelScope.launch { storage.saveTeams(nextList) }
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
        }
    }

    fun updateTeamMember(updated: TeamMember) {
        updateAndRecompute { state ->
            val list = state.members.map { if (it.uid == updated.uid) updated else it }
            state.copy(members = list, aiAuditState = AiAuditState.Idle)
        }
    }

    fun removeTeamMember(uid: String) {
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
        }
        return true
    }

    private fun applyImportedTeam(
        members: List<TeamMember>,
        unresolved: List<ImportUnresolvedEntry>
    ) {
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
        val (name, regId, members) = decoded
        val reg = resolveRegulation(regId, _uiState.value.customRegulation)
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
        return true
    }

    /**
     * Loads a community-published team into the user's active roster with its matching regulation.
     */
    fun loadCommunityTeam(title: String, regulationId: String, pokepaste: String) {
        val reg = resolveRegulation(regulationId, _uiState.value.customRegulation)
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingSpeciesDetail = true) }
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
            storage.saveActiveRegulation(reg.id)
            refreshMetaStats(forceRefresh = false)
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
            _uiState.update { it.copy(aiAuditState = AiAuditState.Loading) }
            try {
                val fullText = aiCoach.streamStrategicAudit(
                    deterministicReportJson = deterministicJson,
                    onStartAttempt = {
                        _uiState.update { it.copy(aiAuditState = AiAuditState.Loading) }
                    },
                    onChunkAccumulated = { partial ->
                        _uiState.update { it.copy(aiAuditState = AiAuditState.Streaming(partial)) }
                    }
                )
                if (fullText.isNotBlank()) {
                    _uiState.update { it.copy(aiAuditState = AiAuditState.Success(fullText)) }
                } else {
                    _uiState.update {
                        it.copy(aiAuditState = AiAuditState.Error("Gemini a renvoyé une réponse vide. Réessayez."))
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI Strategic Audit timed out", e)
                _uiState.update {
                    it.copy(aiAuditState = AiAuditState.Error("L'audit IA a expiré. L'analyse déterministe reste 100 % disponible ; réessayez dans un instant."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Strategic Audit failed", e)
                _uiState.update {
                    it.copy(
                        aiAuditState = AiAuditState.Error(
                            e.localizedMessage
                                ?: "Impossible de joindre le Coach Gemini. L'analyse déterministe reste 100 % opérationnelle."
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
                        speciesResolver = { slug -> pokeApi.getSpeciesDetails(slug) }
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
                    state.copy(
                        showWelcomeHub = false,
                        activeTab = NavTab.TEAM,
                        activeTeamId = "",
                        teamName = blueprint.teamName,
                        members = validated.members,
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
                            "La génération IA a expiré. Réessayez dans un instant."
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
                            e.localizedMessage ?: "Impossible de générer l'équipe avec Gemini."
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
}
