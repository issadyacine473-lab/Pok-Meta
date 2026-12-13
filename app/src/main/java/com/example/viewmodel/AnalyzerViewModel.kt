package com.example.viewmodel

import android.app.Application
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiAuditState
import com.example.ai.AiCoachService
import com.example.data.*
import com.example.engine.*
import com.example.model.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "AnalyzerViewModel"

data class AnalyzerUiState(
    val activeTab: NavTab = NavTab.TEAM,
    val activeTeamId: String = "",
    val teamName: String = "Nouvelle équipe",
    val ready: Boolean = false, val home: Boolean = true,
    val computing: Boolean = false, val importError: String? = null,
    val offline: Boolean = false, val storageError: String? = null,
    val opponentWind: Boolean = false, val terrain: Terrain = Terrain.NONE,
    val usageMessage:String="", val refreshing:Boolean=false, val threshold:Double=0.005,
    val generationNote:String="", val generated: SavedTeam? = null, val generating: Boolean = false,
    val members: List<TeamMember> = emptyList(),
    val savedTeams: List<SavedTeam> = emptyList(),
    val activeRegulation: RegulationRuleset = RegulationsCatalog.VGC_REG_I,
    val customRegulation: RegulationRuleset = RegulationsCatalog.DEFAULT_CUSTOM,
    val spriteMode: SpriteMode = SpriteMode.OFFICIAL_ARTWORK,
    val shinyEnabled: Boolean = false,
    val isDarkTheme: Boolean = false,
    val tailwindActive: Boolean = false,
    val trickRoomActive: Boolean = false,
    val weather: WeatherCondition = WeatherCondition.NONE,
    val selectedAffinityType: PokemonType? = null,
    val pokedexIndex: List<PokedexIndexEntry> = emptyList(),
    val isPokedexSyncing: Boolean = false,
    val isLoadingSpeciesDetail: Boolean = false,
    val analysis: FullCompetitiveAnalysis = ThreatAndRecommenderEngine.runFullAnalysis(
        emptyList(),
        RegulationsCatalog.VGC_REG_I
    ),
    val aiAuditState: AiAuditState = AiAuditState.Idle,
    val snackbarMessage: String? = null
)

class AnalyzerViewModel(application: Application) : AndroidViewModel(application) {

    private val storage = TeamStorageRepository(application.applicationContext)
    private val pokeApi = PokeApiRepository(application.applicationContext)
    private val aiCoach = AiCoachService()

    private val _uiState = MutableStateFlow(AnalyzerUiState())
    val uiState: StateFlow<AnalyzerUiState> = _uiState.asStateFlow()

    private var analysisJob: Job? = null
    private var auditJob: Job? = null
    private var generationJob: Job? = null
    private var detailJob: Job? = null
    private var history: AnalyzerUiState? = null
    private var epoch = 0L
    private val writes = Mutex()

    private fun AnalyzerUiState.draft() = SavedTeam(activeTeamId,teamName,activeRegulation.id,
        members=members,customRules=if (activeRegulation.isCustom) activeRegulation.toJsonString() else null)

    private fun persist(confirm: Boolean=false) {
        val state = uiState.value
        if (!state.ready) return
        viewModelScope.launch {
            writes.withLock {
                try {
                    withContext(Dispatchers.IO) { storage.saveSession(Session(state.savedTeams,state.draft())) }
                    _uiState.update { it.copy(storageError=null,snackbarMessage=if (confirm) "Équipe enregistrée." else it.snackbarMessage) }
                } catch (e: CancellationException) { throw e }
                catch (_: Exception) { _uiState.update { it.copy(storageError="Échec de l’écriture locale. Réessayez avant de fermer.") } }
            }
        }
    }

    private fun loadInitialState() {
        viewModelScope.launch {
            try {
                val session = withContext(Dispatchers.IO) {
                    Catalog.species.size
                    PokemonDatabase.MOVES.size
                    storage.loadSession()
                }
                val (regId,custom,prefs) = storage.loadPreferences()
                val dark = storage.loadDarkThemeEnabled()
                val draft = session.draft
                val savedCustom = draft?.customRules?.let { RegulationRuleset.fromJsonString(it,custom) } ?: custom
                val reg = RegulationsCatalog.findById(draft?.regulationId ?: regId,savedCustom)
                recompute(false) { it.copy(ready=true,home=draft==null,activeTeamId=draft?.id.orEmpty(),
                    teamName=draft?.name ?: "Nouvelle équipe",members=draft?.members.orEmpty(),
                    savedTeams=session.teams,activeRegulation=reg,customRegulation=savedCustom,
                    spriteMode=prefs.first,shinyEnabled=prefs.second,isDarkTheme=dark,storageError=null) }
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { _uiState.update { it.copy(storageError="Lecture ou migration impossible. Données originales conservées, écriture suspendue.") } }
        }
    }
    fun retryStorage() { if (!uiState.value.ready) loadInitialState() else persist(true) }
    fun syncFullPokedex() {
        if (uiState.value.isPokedexSyncing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isPokedexSyncing=true) }
            try {
                val local = withContext(Dispatchers.Default) { PokemonDatabase.embeddedIndexEntries() }
                _uiState.update { it.copy(pokedexIndex=local) }
                pokeApi.retry()
                val index = pokeApi.loadFullPokedexIndex()
                _uiState.update { it.copy(pokedexIndex=index,offline=pokeApi.offline) }
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { _uiState.update { it.copy(offline=true) } }
            finally { _uiState.update { it.copy(isPokedexSyncing=false) } }
        }
    }

    private val usage=UsageSync(application.applicationContext)
    private var syncJob:Job?=null
    private var currentFormat=""
    init {
        loadInitialState()
        syncFullPokedex()
    }

    fun changeCoverage() {
        UsageStore.threshold=if(uiState.value.threshold==0.005)0.02 else 0.005
        recompute(false) { it.copy(threshold=UsageStore.threshold) }
    }
    fun refreshUsage(force:Boolean=true) {
        val id=uiState.value.activeRegulation.id
        currentFormat=id
        syncJob?.cancel()
        _uiState.update { it.copy(usageMessage="",refreshing=false) }
        if(id !in UsageStore.formats)return
        syncJob=viewModelScope.launch {
            do {
                _uiState.update { it.copy(refreshing=true) }
                val error=try { usage.sync(id,force);"" }
                catch(e:CancellationException){throw e}
                catch(_:Exception){"Actualisation impossible. Dernières données locales conservées."}
                if(id!=uiState.value.activeRegulation.id)return@launch
                recompute(false) { it.copy(refreshing=false,usageMessage=error) }
                delay(7*86400000L)
            } while(isActive)
        }
    }

    private fun recompute(record: Boolean=true, transform: (AnalyzerUiState) -> AnalyzerUiState) {
        val old = uiState.value
        if (record && !old.ready) return
        if (record) history = old.copy(generated=null)
        val token = ++epoch
        auditJob?.cancel(); generationJob?.cancel(); analysisJob?.cancel()
        val next = transform(old).copy(computing=true,aiAuditState=AiAuditState.Idle,importError=null,
            generated=null,generating=false,isLoadingSpeciesDetail=false)
        _uiState.value = next
        if (record) persist()
        if(currentFormat!=next.activeRegulation.id)refreshUsage(false)
        analysisJob = viewModelScope.launch {
            delay(120)
            try {
                val result = withContext(Dispatchers.Default) {
                    ThreatAndRecommenderEngine.runFullAnalysis(next.members,next.activeRegulation,
                        next.tailwindActive,next.trickRoomActive,next.weather,next.opponentWind,next.terrain,reserve=next.savedTeams.filter { it.regulationId==next.activeRegulation.id }.flatMap { it.members })
                }
                if (token==epoch) _uiState.update { it.copy(analysis=result,computing=false) }
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) {
                if (token==epoch) _uiState.update { it.copy(computing=false,
                    analysis=ThreatAndRecommenderEngine.runFullAnalysis(emptyList(),next.activeRegulation),
                    snackbarMessage="Calcul incomplet. Vérifiez les données de l’équipe.") }
            }
        }
    }
    fun undo() {
        val old = history ?: return
        history = null
        recompute(false) { it.copy(activeTeamId=old.activeTeamId,teamName=old.teamName,members=old.members,
            activeRegulation=old.activeRegulation,customRegulation=old.customRegulation,savedTeams=old.savedTeams,
            tailwindActive=old.tailwindActive,trickRoomActive=old.trickRoomActive,weather=old.weather,
            terrain=old.terrain,opponentWind=old.opponentWind,home=false) }
        persist()
    }
    fun home() { _uiState.update { it.copy(home=true) } }
    fun resume() { _uiState.update { it.copy(home=false) } }
    fun createTeam() { recompute { it.copy(home=false,activeTab=NavTab.TEAM,activeTeamId="",members=emptyList(),teamName="Nouvelle équipe") } }
    fun toggleOpponentWind() = recompute { it.copy(opponentWind=!it.opponentWind) }
    fun cycleTerrain() = recompute { it.copy(terrain=Terrain.entries[(it.terrain.ordinal+1)%Terrain.entries.size]) }

    fun selectTab(tab: NavTab) {
        _uiState.update { it.copy(activeTab = tab) }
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

    fun toggleDarkTheme() {
        val next = !_uiState.value.isDarkTheme
        _uiState.update { it.copy(isDarkTheme = next) }
        viewModelScope.launch { storage.saveDarkThemeEnabled(next) }
    }

    fun selectRegulation(regulationId: String) {
        val custom = _uiState.value.customRegulation
        val reg = RegulationsCatalog.findById(regulationId, custom)
        recompute { state ->
            // Auto-adjust default team levels if switching between Lv.50 and Lv.100 formats
            val updatedMembers = state.members.map { it.copy(simulateMega=it.simulateMega && reg.allowMega,simulateTera=it.simulateTera && reg.allowTera) }
            state.copy(
                activeRegulation = reg,
                members = updatedMembers,
                aiAuditState = AiAuditState.Idle
            )
        }
        viewModelScope.launch { storage.saveActiveRegulation(reg.id) }
    }

    fun updateCustomRegulation(updatedCustom: RegulationRuleset) {
        val fixed = updatedCustom.copy(id = "custom", isCustom = true)
        recompute { state ->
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

    fun loadSavedTeam(team: SavedTeam) {
        val custom = team.customRules?.let { RegulationRuleset.fromJsonString(it,RegulationsCatalog.DEFAULT_CUSTOM) } ?: uiState.value.customRegulation
        val reg = RegulationsCatalog.findById(team.regulationId, custom)
        recompute { state ->
            state.copy(
                activeTeamId = team.id, customRegulation=custom, home=false, activeTab=NavTab.TEAM,
                teamName = team.name,
                members = team.members,
                activeRegulation = reg,
                aiAuditState = AiAuditState.Idle,
                snackbarMessage = "Équipe chargée : ${team.name}"
            )
        }
        viewModelScope.launch { storage.saveActiveRegulation(reg.id) }
    }

    fun saveCurrentTeamAs(name: String) = save(name,true)
    fun saveCurrentTeam(name: String) = save(name,false)
    fun duplicate() = save(uiState.value.teamName+" (copie)",true)
    private fun save(name: String, copy: Boolean) {
        val state=uiState.value
        if (!state.ready) return
        val session=Session(state.savedTeams).save(state.draft().copy(name=name.trim().ifBlank { "Mon équipe" }),copy)
        val saved=requireNotNull(session.draft)
        _uiState.update { it.copy(activeTeamId=saved.id,teamName=saved.name,savedTeams=session.teams) }
        persist(true)
    }
    fun deleteSavedTeam(teamId: String) {
        recompute { it.copy(savedTeams=it.savedTeams.filterNot { t -> t.id==teamId },
            activeTeamId=if (it.activeTeamId==teamId) "" else it.activeTeamId) }
    }

    fun addOrReplacePokemonBySlug(slug: String, replaceIndex: Int? = null) {
        detailJob?.cancel()
        val token=epoch
        detailJob=viewModelScope.launch {
            _uiState.update { it.copy(isLoadingSpeciesDetail = true) }
            val selected = try { pokeApi.getSpeciesDetails(slug) } catch(e: CancellationException){ throw e } catch(_: Exception){ null }
            if (token!=epoch) return@launch
            val mega = selected?.takeIf { it.category==SpeciesCategory.MEGA }
            val species = if(mega!=null) Catalog.resolve(mega.baseSpeciesKey) else selected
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
            val metaPreset = MetaDataset.ALL_META_ENTRIES.firstOrNull { example ->
                !reg.champions && example.slug == species.slug && example.ability in species.abilities &&
                    example.moves.all { Catalog.learnable(species,it,reg)==true } &&
                    Catalog.item(example.item)?.sv==true
            }
            val newMember = TeamMember(
                species = species,
                item = mega?.requiredItem ?: metaPreset?.item ?: "",
                simulateMega = mega!=null && reg.allowMega && uiState.value.members.none { it.simulateMega },
                ability = metaPreset?.ability ?: species.abilities.firstOrNull().orEmpty(),
                level = reg.defaultLevel,
                teraType = metaPreset?.teraType ?: species.types.firstOrNull() ?: PokemonType.NORMAL,
                nature = metaPreset?.nature ?: if (species.baseStats.atk >= species.baseStats.spa) Nature.JOLLY else Nature.TIMID,
                evs = metaPreset?.evs ?: if (species.baseStats.atk >= species.baseStats.spa) {
                    StatSpread(4, 252, 0, 0, 0, 252)
                } else {
                    StatSpread(4, 0, 0, 252, 0, 252)
                },
                moves = if(mega?.catalogKey=="rayquazamega") listOf("Dragon Ascent") else metaPreset?.moves.orEmpty()
            )

            recompute { state ->
                val list = state.members.toMutableList()
                if (replaceIndex != null && replaceIndex in list.indices) {
                    list[replaceIndex] = newMember
                } else if (list.size < 6) {
                    list.add(newMember)
                }
                state.copy(
                    members = list,
                    isLoadingSpeciesDetail = false,
                    aiAuditState = AiAuditState.Idle,
                    snackbarMessage = "${species.nameFr} ajouté à l'équipe."
                )
            }
        }
    }

    fun updateTeamMember(updated: TeamMember) {
        recompute { state ->
            val list = state.members.map { if (it.uid == updated.uid) updated else it }
            state.copy(members = list, aiAuditState = AiAuditState.Idle)
        }
    }

    fun removeTeamMember(uid: String) {
        recompute { state ->
            state.copy(
                members = state.members.filterNot { it.uid == uid },
                aiAuditState = AiAuditState.Idle
            )
        }
    }

    fun toggleSimulateTera(uid: String) {
        recompute { state ->
            val list = state.members.map { m ->
                if (m.uid == uid && state.activeRegulation.allowTera) m.copy(simulateTera = !m.simulateTera,simulateMega=false) else m.copy(simulateTera=false)
            }
            state.copy(members = list)
        }
    }

    fun toggleSimulateMega(uid: String) {
        recompute { state ->
            val list = state.members.map { m ->
                if (m.uid == uid && m.selectedMega != null && state.activeRegulation.allowMega) m.copy(simulateMega = !m.simulateMega,simulateTera=false) else m.copy(simulateMega=false)
            }
            state.copy(members = list)
        }
    }

    fun toggleTailwind() {
        recompute { it.copy(tailwindActive = !it.tailwindActive) }
    }

    fun toggleTrickRoom() {
        recompute { it.copy(trickRoomActive = !it.trickRoomActive) }
    }

    fun setWeather(weather: WeatherCondition) {
        recompute { it.copy(weather = weather) }
    }

    fun selectAffinityType(type: PokemonType?) {
        _uiState.update { state ->
            state.copy(selectedAffinityType = if (state.selectedAffinityType == type) null else type)
        }
    }

    private fun importFailure(reason: String): Boolean {
        _uiState.update { it.copy(importError=reason) }
        return false
    }
    fun importPokepaste(rawText: String): Boolean {
        val reg=uiState.value.activeRegulation
        val parsed=ShowdownParser.inspect(rawText,reg.defaultLevel,reg.champions)
        if (parsed.errors.isNotEmpty()) return importFailure(parsed.errors.joinToString("\n"))
        loadSavedTeam(SavedTeam(id="",name="Import Showdown",regulationId=reg.id,members=parsed.members))
        return true
    }
    fun exportPokepaste(): String = ShowdownParser.exportPokepaste(uiState.value.members,uiState.value.activeRegulation.champions)
    fun generateShareLink(): String = uiState.value.run { ShowdownParser.encodeShareLink(teamName,activeRegulation.id,members,draft().customRules) }
    fun importShareLink(code: String): Boolean {
        val team = ShowdownParser.decodeShareLink(code) ?: return importFailure("Lien illisible ou fiche inconnue. Vérifiez le code et le Pokédex.")
        if (RegulationsCatalog.ALL_PRESETS.none { it.id==team.regulationId }) return importFailure("Règlement inconnu : "+team.regulationId)
        val missing=team.members.flatMap { m -> m.moves.filter { PokemonDatabase.findMove(it)==null }.map { m.species.nameFr+" : "+it } }
        if (missing.isNotEmpty()) return importFailure("Attaques inconnues : "+missing.joinToString())
        loadSavedTeam(team.copy(id=""))
        return true
    }

    fun applyMicroAdjustment(adj: MicroAdjustment) {
        if (uiState.value.computing || adj !in uiState.value.analysis.microAdjustments) return
        recompute { state ->
            val updated = state.members.map { m ->
                if (m.uid != adj.memberUid) return@map m
                when (adj.kind) {
                    AdjustmentKind.TERA_TYPE -> {
                        val t = PokemonType.fromString(adj.newValue) ?: m.teraType
                        m.copy(teraType = t)
                    }
                    AdjustmentKind.ITEM -> m.copy(item = adj.newValue)
                    AdjustmentKind.MOVE -> {
                        val list = m.moves.toMutableList()
                        if (adj.replaceMoveIndex in list.indices) list[adj.replaceMoveIndex]=adj.newValue
                        else if (list.size < 4) list.add(adj.newValue)
                        m.copy(moves = list)
                    }
                }
            }
            if(!RegulationEngine.validateTeam(updated,state.activeRegulation).isCompliant)
                return@recompute state.copy(snackbarMessage="Changement refusé par le règlement.")
            state.copy(
                members = updated,
                aiAuditState = AiAuditState.Idle,
                snackbarMessage = "Ajustement appliqué : ${adj.titleFr}"
            )
        }
    }

    fun applyReplacement(candidate: ReplacementCandidate) {
        val current=uiState.value
        if (current.computing || candidate !in current.analysis.metaReplacements + current.analysis.antiMetaReplacements) return
        recompute { state ->
            val list = state.members.map { m ->
                if (m.uid == candidate.replaceMemberUid) candidate.candidateMember else m
            }
            if(!RegulationEngine.validateTeam(list,state.activeRegulation).isCompliant)
                return@recompute state.copy(snackbarMessage="Remplacement refusé par le règlement.")
            state.copy(
                members = list,
                aiAuditState = AiAuditState.Idle,
                snackbarMessage = "${candidate.replaceMemberNameFr} remplacé par ${candidate.candidateMember.species.nameFr}."
            )
        }
    }

    fun generate(request:String,slot:Int?=null) {
        val state=uiState.value
        if(state.computing || !state.ready || request.isBlank())return
        generationJob?.cancel()
        val token=epoch
        val reg=state.activeRegulation
        val old=if(slot==null)state.members else state.generated?.members?.mapIndexed { i,m -> m.copy(locked=i!=slot || m.locked) } ?: return
        generationJob=viewModelScope.launch {
            _uiState.update { it.copy(generating=true,generationNote="Génération et contrôle local…") }
            try {
                val prompt=withContext(Dispatchers.Default) { Generation.instructions(reg)+"\n"+request+
                    "\nConserver les membres verrouillés : "+old.filter { it.locked || it.lockItem || it.lockMoves }.joinToString { it.species.nameEn }+
                    "\nÉquipe initiale : "+ShowdownParser.exportPokepaste(old,reg.champions)+"\n"+state.analysis.toDeterministicJsonReport(state.members) }
                var correction=""
                var best:SavedTeam?=null
                var bestScore=-1
                repeat(2) {
                    val raw=try { aiCoach.generateTeam(prompt+correction) }
                    catch (e:TimeoutCancellationException){if(best!=null)return@repeat else throw e}
                    catch (e:CancellationException){throw e}
                    catch (e:Exception){if(best!=null)return@repeat else throw e}
                    ensureActive()
                    val candidate=withContext(Dispatchers.Default) {
                        runCatching { Generation.decode(raw,reg,old,request) }
                    }
                    if(candidate.isFailure) {
                        correction="\nCorrige la proposition. "+candidate.exceptionOrNull()?.message.orEmpty().take(700)
                    } else {
                        val team=candidate.getOrThrow()
                        val score=withContext(Dispatchers.Default) {
                            ThreatAndRecommenderEngine.runFullAnalysis(team.members,reg,state.tailwindActive,state.trickRoomActive,
                                state.weather,state.opponentWind,state.terrain,false).scores.overall
                        }
                        if(score>bestScore){best=team;bestScore=score}
                        correction="\nPropose une autre stratégie respectant les contraintes."
                    }
                }
                if(token!=epoch)return@launch
                val team=best?.let { candidate ->
                    if(slot==null)candidate else candidate.copy(members=candidate.members.map { m ->
                        val retained=state.generated?.members?.find { it.uid==m.uid }
                        if(retained!=null) m.copy(locked=retained.locked) else m
                    })
                }
                val message=if(team==null)"Aucune proposition cohérente après deux tentatives."
                    else RegulationEngine.validateTeam(team.members,reg).summaryFr+" · "+state.analysis.scores.overall+" → "+bestScore
                _uiState.update { it.copy(generated=team,generating=false,generationNote=message) }
            } catch(e:TimeoutCancellationException){
                _uiState.update { it.copy(generating=false,generationNote="Délai dépassé. Réessayez.") }
            } catch(e:CancellationException){ throw e }
            catch(e:Exception) {
                _uiState.update { it.copy(generating=false,generationNote=if(e is com.google.firebase.ai.type.QuotaExceededException)
                    "Quota Gemini atteint. Réessayez plus tard." else "Service Gemini indisponible. Vérifiez la connexion et Firebase.") }
            }
        }
    }
    fun applyGenerated(saveNew:Boolean) {
        val team=uiState.value.generated ?: return
        if(!Generation.eligible(team,uiState.value.activeRegulation))return
        loadSavedTeam(team.copy(id=""))
        if(saveNew)saveCurrentTeamAs(team.name)
    }
    fun cancelGeneration() {
        generationJob?.cancel()
        _uiState.update { it.copy(generating=false,generationNote="",generated=null) }
    }

    fun runAiStrategicAudit() {
        val state = _uiState.value
        if (state.members.isEmpty()) {
            _uiState.update { it.copy(snackbarMessage = "Ajoutez au moins un Pokémon avant l'audit IA.") }
            return
        }

        if (state.computing) return
        auditJob?.cancel()
        val token=epoch
        auditJob=viewModelScope.launch {
            val deterministicJson=withContext(Dispatchers.Default) { state.analysis.toDeterministicJsonReport(state.members) }
            _uiState.update { it.copy(aiAuditState = AiAuditState.Loading) }
            try {
                val fullText = aiCoach.streamStrategicAudit(
                    deterministicReportJson = deterministicJson,
                    onStartAttempt = { if (token==epoch)
                        _uiState.update { it.copy(aiAuditState = AiAuditState.Loading) }
                    },
                    onChunkAccumulated = { partial -> if (token==epoch)
                        _uiState.update { it.copy(aiAuditState = AiAuditState.Streaming(partial)) }
                    }
                )
                if (token!=epoch) return@launch
                if (fullText.isNotBlank()) {
                    _uiState.update { it.copy(aiAuditState = AiAuditState.Success(fullText)) }
                } else {
                    _uiState.update {
                        it.copy(aiAuditState = AiAuditState.Error("Gemini a renvoyé une réponse vide. Réessayez."))
                    }
                }
            } catch (e: TimeoutCancellationException) {

                _uiState.update {
                    it.copy(aiAuditState = AiAuditState.Error("L'audit IA a expiré. L'analyse déterministe reste disponible hors ligne. réessayez dans un instant."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {

                _uiState.update {
                    it.copy(
                        aiAuditState = AiAuditState.Error(
                            "Impossible de joindre le Coach Gemini. L'analyse déterministe reste accessible hors ligne."
                        )
                    )
                }
            }
        }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }
}
