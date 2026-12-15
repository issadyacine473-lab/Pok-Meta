package com.example.data

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private val Context.pokeMetaDataStore by preferencesDataStore(
    name = "emerald_nav_prefs",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() }
)

data class ActiveDraftSnapshot(
    val activeTeamId: String,
    val activeTeamName: String,
    val regulationId: String,
    val members: List<TeamMember>,
    val customRules: RegulationRuleset? = null
)

class TeamStorageRepository(private val context: Context) {

    private object Keys {
        fun history(teamId: String) = stringPreferencesKey("team_history_v1_" + teamId)
        val SAVED_TEAMS_JSON_V1 = stringPreferencesKey("saved_teams_json_v1")
        val SAVED_TEAMS_JSON_V2 = stringPreferencesKey("saved_teams_json_v2")
        val ACTIVE_DRAFT_JSON_V2 = stringPreferencesKey("active_draft_json_v2")
        val ACTIVE_REGULATION_ID_V2 = stringPreferencesKey("active_regulation_id_v2")
        val CUSTOM_REGULATION_JSON = stringPreferencesKey("custom_regulation_json")
        val SPRITE_MODE = stringPreferencesKey("sprite_mode_v2")
        val SHINY_ENABLED = booleanPreferencesKey("shiny_enabled")
        val LOGO = stringPreferencesKey("logo_style")
        val APPEARANCE = stringPreferencesKey("appearance")
        val ANIMATIONS = booleanPreferencesKey("animations")
        val HAPTICS = booleanPreferencesKey("haptics")
        val DEFAULT_FORMAT = stringPreferencesKey("default_format")
        val DARK_THEME_ENABLED = booleanPreferencesKey("dark_theme_enabled")
        val PRO_THEME_ID = stringPreferencesKey("pro_theme_id_v1")
        val DEV_PRO_OVERRIDE = booleanPreferencesKey("dev_pro_override_v1")
        val PRO_FEATURE_FLAGS = stringPreferencesKey("pro_feature_flags_v1")
        val DISCOVERY_WINDOW_JSON = stringPreferencesKey("discovery_window_v1")
    }

    suspend fun loadSavedTeams(): List<SavedTeam> {
        val prefs = context.pokeMetaDataStore.data.first()
        val rawV2 = prefs[Keys.SAVED_TEAMS_JSON_V2]
        if (!rawV2.isNullOrBlank()) {
            val parsed = deserializeSavedTeamsFromJson(rawV2)
            if (parsed.isNotEmpty()) {
                // Ensure the default Pokémon Champions M-D preset is available for existing installs
                val hasChampions = parsed.any { it.id == CHAMPIONS_PRESET_ID }
                return if (hasChampions) parsed else listOf(defaultChampionsPreset()) + parsed
            }
        }
        val rawV1 = prefs[Keys.SAVED_TEAMS_JSON_V1]
        if (!rawV1.isNullOrBlank()) {
            val migrated = deserializeSavedTeamsFromJson(rawV1)
            if (migrated.isNotEmpty()) {
                val withChampions = if (migrated.any { it.id == CHAMPIONS_PRESET_ID }) migrated
                else listOf(defaultChampionsPreset()) + migrated
                saveTeams(withChampions)
                return withChampions
            }
        }
        val defaults = defaultPreloadedTeams()
        saveTeams(defaults)
        return defaults
    }

    suspend fun saveTeams(teams: List<SavedTeam>) {
        val json = serializeSavedTeamsToJson(teams)
        context.pokeMetaDataStore.edit { it[Keys.SAVED_TEAMS_JSON_V2] = json }
    }

    suspend fun loadActiveDraft(): ActiveDraftSnapshot? {
        val prefs = context.pokeMetaDataStore.data.first()
        val raw = prefs[Keys.ACTIVE_DRAFT_JSON_V2] ?: return null
        return deserializeDraftSnapshot(raw)
    }

    suspend fun saveActiveDraft(snapshot: ActiveDraftSnapshot?) {
        context.pokeMetaDataStore.edit { prefs ->
            if (snapshot == null) {
                prefs.remove(Keys.ACTIVE_DRAFT_JSON_V2)
            } else {
                prefs[Keys.ACTIVE_DRAFT_JSON_V2] = serializeDraftSnapshot(snapshot)
            }
        }
    }

    suspend fun loadHistories(teamIds: Set<String>): Map<String, List<TeamVersion>> = withContext(Dispatchers.Default) {
        val prefs = context.pokeMetaDataStore.data.first()
        buildMap {
            for (id in teamIds) {
                val raw = prefs[Keys.history(id)] ?: continue
                val versions = TeamHistory.decode(id, raw)
                if (versions.isNotEmpty()) put(id, versions)
            }
        }
    }

    // DataStore commits the draft and its restore points in a single transaction.
    // The empty key is reserved for the one unsaved draft. Never reuse it across imports.
    suspend fun saveWorkspace(
        snapshot: ActiveDraftSnapshot,
        history: List<TeamVersion>?,
        library: List<SavedTeam>? = null,
        deletedId: String? = null
    ) {
        context.pokeMetaDataStore.edit { prefs ->
            val owner = snapshot.activeTeamId
            prefs[Keys.ACTIVE_DRAFT_JSON_V2] = serializeDraftSnapshot(snapshot)
            if (owner.isNotEmpty()) prefs.remove(Keys.history(""))
            if (history != null) {
                if (history.isEmpty()) prefs.remove(Keys.history(owner))
                else prefs[Keys.history(owner)] = TeamHistory.encode(history)
            }
            if (library != null) prefs[Keys.SAVED_TEAMS_JSON_V2] = serializeSavedTeamsToJson(library)
            if (deletedId != null) prefs.remove(Keys.history(deletedId))
        }
    }

    suspend fun loadPreferences(): Triple<String, RegulationRuleset, Pair<SpriteMode, Boolean>> {
        val prefs = context.pokeMetaDataStore.data.first()
        // Default directly to the current Pokémon Champions regulation (Reg M-D)
        val regId = prefs[Keys.ACTIVE_REGULATION_ID_V2] ?: RegulationsCatalog.DEFAULT_REGULATION_ID
        val customJson = prefs[Keys.CUSTOM_REGULATION_JSON]
        val customReg = if (!customJson.isNullOrBlank()) {
            RegulationRuleset.fromJsonString(customJson, RegulationsCatalog.DEFAULT_CUSTOM)
                ?: RegulationsCatalog.DEFAULT_CUSTOM
        } else {
            RegulationsCatalog.DEFAULT_CUSTOM
        }
        val mode = prefs[Keys.SPRITE_MODE]?.let { name ->
            SpriteMode.entries.firstOrNull { it.name == name }
        } ?: SpriteMode.OFFICIAL_ARTWORK
        val shiny = prefs[Keys.SHINY_ENABLED] ?: false
        return Triple(regId, customReg, mode to shiny)
    }

    suspend fun loadDisplayOptions(): DisplayOptions {
        val prefs = context.pokeMetaDataStore.data.first()
        val legacy = prefs[Keys.DARK_THEME_ENABLED]?.let { if (it) Appearance.DARK else Appearance.LIGHT }
        val proTheme = prefs[Keys.PRO_THEME_ID]?.let { name ->
            AppThemeId.entries.firstOrNull { it.name == name }
        } ?: AppThemeId.DEFAULT
        return DisplayOptions(
            logo = LogoStyle.entries.find { it.name == prefs[Keys.LOGO] } ?: LogoStyle.ORIGINAL,
            appearance = Appearance.entries.find { it.name == prefs[Keys.APPEARANCE] } ?: legacy ?: Appearance.SYSTEM,
            animations = prefs[Keys.ANIMATIONS] ?: true,
            haptics = prefs[Keys.HAPTICS] ?: true,
            defaultFormatId = prefs[Keys.DEFAULT_FORMAT],
            proTheme = proTheme
        )
    }

    suspend fun saveDisplayOptions(options: DisplayOptions) {
        context.pokeMetaDataStore.edit {
            it[Keys.LOGO] = options.logo.name
            it[Keys.APPEARANCE] = options.appearance.name
            it[Keys.ANIMATIONS] = options.animations
            it[Keys.HAPTICS] = options.haptics
            it[Keys.PRO_THEME_ID] = options.proTheme.name
            if (options.defaultFormatId == null) it.remove(Keys.DEFAULT_FORMAT)
            else it[Keys.DEFAULT_FORMAT] = options.defaultFormatId
        }
    }

    suspend fun loadDevProOverride(): Boolean {
        val prefs = context.pokeMetaDataStore.data.first()
        return prefs[Keys.DEV_PRO_OVERRIDE] ?: false
    }

    suspend fun saveDevProOverride(enabled: Boolean) {
        context.pokeMetaDataStore.edit { it[Keys.DEV_PRO_OVERRIDE] = enabled }
    }

    suspend fun loadProFeatureFlags(): Map<com.example.pro.ProModule, Boolean> {
        val prefs = context.pokeMetaDataStore.data.first()
        return com.example.pro.PlayBillingFacade.decodeFlags(prefs[Keys.PRO_FEATURE_FLAGS])
    }

    suspend fun saveProFeatureFlags(flags: Map<com.example.pro.ProModule, Boolean>) {
        context.pokeMetaDataStore.edit {
            it[Keys.PRO_FEATURE_FLAGS] = com.example.pro.PlayBillingFacade.encodeFlags(flags)
        }
    }

    suspend fun loadDiscoveryWindowSnapshot(): DiscoveryWindowSnapshot? {
        val prefs = context.pokeMetaDataStore.data.first()
        val raw = prefs[Keys.DISCOVERY_WINDOW_JSON] ?: return null
        return runCatching {
            val obj = JSONObject(raw)
            val idsArr = obj.optJSONArray("ids") ?: JSONArray()
            val ids = (0 until idsArr.length()).mapNotNull { idsArr.optString(it).takeIf(String::isNotBlank) }
            DiscoveryWindowSnapshot(
                windowIndex = obj.getLong("windowIndex"),
                regulationId = obj.getString("regulationId"),
                orderedTeamIds = ids
            )
        }.getOrNull()
    }

    suspend fun saveDiscoveryWindowSnapshot(snapshot: DiscoveryWindowSnapshot) {
        val json = JSONObject().apply {
            put("windowIndex", snapshot.windowIndex)
            put("regulationId", snapshot.regulationId)
            put("ids", JSONArray(snapshot.orderedTeamIds))
        }.toString()
        context.pokeMetaDataStore.edit { it[Keys.DISCOVERY_WINDOW_JSON] = json }
    }

    suspend fun saveActiveRegulation(regulationId: String) {
        context.pokeMetaDataStore.edit { it[Keys.ACTIVE_REGULATION_ID_V2] = regulationId }
    }

    suspend fun saveCustomRegulation(custom: RegulationRuleset) {
        context.pokeMetaDataStore.edit { it[Keys.CUSTOM_REGULATION_JSON] = custom.toJsonString() }
    }

    suspend fun saveSpritePrefs(mode: SpriteMode, shiny: Boolean) {
        context.pokeMetaDataStore.edit {
            it[Keys.SPRITE_MODE] = mode.name
            it[Keys.SHINY_ENABLED] = shiny
        }
    }

    companion object {
        const val CHAMPIONS_PRESET_ID = "preset_champions_reg_md"

        fun serializeSpeciesSnapshot(sp: PokemonSpecies): JSONObject {
            val obj = JSONObject()
            obj.put("id", sp.id)
            obj.put("slug", sp.slug)
            obj.put("showdownName", sp.showdownName)
            obj.put("nameEn", sp.nameEn)
            obj.put("nameFr", sp.nameFr)
            obj.put("types", JSONArray(sp.types.map { it.id }))
            obj.put(
                "baseStats",
                JSONArray(
                    listOf(
                        sp.baseStats.hp, sp.baseStats.atk, sp.baseStats.def,
                        sp.baseStats.spa, sp.baseStats.spd, sp.baseStats.spe
                    )
                )
            )
            obj.put("abilities", JSONArray(sp.abilities))
            obj.put("notableMoves", JSONArray(sp.notableMoves))
            if (sp.learnset.isNotEmpty()) {
                obj.put("learnset", JSONArray(sp.learnset.toList()))
            }
            obj.put("category", sp.category.name)
            obj.put("baseSpeciesKey", sp.baseSpeciesKey)
            obj.put("inGen9Dex", sp.inGen9Dex)
            obj.put("isFromRemoteApi", sp.isFromRemoteApi)
            obj.put("isLearnsetComplete", sp.isLearnsetComplete)
            obj.put("isDataComplete", sp.isDataComplete)
            obj.put("generation", sp.generation)
            obj.put("weightKg", sp.weightKg)
            if (sp.megaForms.isNotEmpty()) {
                val mArr = JSONArray()
                sp.megaForms.forEach { mf ->
                    val mo = JSONObject()
                    mo.put("megaSlug", mf.megaSlug)
                    mo.put("megaId", mf.megaId)
                    mo.put("nameFr", mf.nameFr)
                    mo.put("nameEn", mf.nameEn)
                    mo.put("megaStone", mf.megaStone)
                    mo.put("types", JSONArray(mf.types.map { it.id }))
                    mo.put(
                        "baseStats",
                        JSONArray(
                            listOf(
                                mf.baseStats.hp, mf.baseStats.atk, mf.baseStats.def,
                                mf.baseStats.spa, mf.baseStats.spd, mf.baseStats.spe
                            )
                        )
                    )
                    mo.put("ability", mf.ability)
                    mArr.put(mo)
                }
                obj.put("megaForms", mArr)
            }
            return obj
        }

        fun deserializeSpeciesSnapshot(obj: JSONObject?): PokemonSpecies? {
            if (obj == null) return null
            val slug = obj.optString("slug").takeIf { it.isNotBlank() } ?: return null
            val embedded = PokemonDatabase.findBySlug(slug)
            val typesArr = obj.optJSONArray("types")
            val types = if (typesArr != null) {
                (0 until typesArr.length()).mapNotNull { PokemonType.fromString(typesArr.optString(it)) }
            } else emptyList()
            val statsArr = obj.optJSONArray("baseStats")
            val baseStats = if (statsArr != null && statsArr.length() == 6) {
                BaseStats(
                    hp = statsArr.optInt(0),
                    atk = statsArr.optInt(1),
                    def = statsArr.optInt(2),
                    spa = statsArr.optInt(3),
                    spd = statsArr.optInt(4),
                    spe = statsArr.optInt(5)
                )
            } else embedded?.baseStats ?: return null

            val abilitiesArr = obj.optJSONArray("abilities")
            val abilities = if (abilitiesArr != null) {
                (0 until abilitiesArr.length()).mapNotNull { abilitiesArr.optString(it).takeIf(String::isNotBlank) }
            } else embedded?.abilities.orEmpty()

            val notableArr = obj.optJSONArray("notableMoves")
            val notableMoves = if (notableArr != null) {
                (0 until notableArr.length()).mapNotNull { notableArr.optString(it).takeIf(String::isNotBlank) }
            } else embedded?.notableMoves.orEmpty()

            val learnsetArr = obj.optJSONArray("learnset")
            val learnset = if (learnsetArr != null) {
                (0 until learnsetArr.length()).mapNotNull { learnsetArr.optString(it).takeIf(String::isNotBlank) }.toSet()
            } else embedded?.learnset.orEmpty()

            val megaForms = mutableListOf<MegaFormInfo>()
            val megaArr = obj.optJSONArray("megaForms")
            if (megaArr != null) {
                for (k in 0 until megaArr.length()) {
                    val mo = megaArr.optJSONObject(k) ?: continue
                    val mTypesArr = mo.optJSONArray("types")
                    val mTypes = if (mTypesArr != null) {
                        (0 until mTypesArr.length()).mapNotNull { PokemonType.fromString(mTypesArr.optString(it)) }
                    } else emptyList()
                    val mStatsArr = mo.optJSONArray("baseStats")
                    if (mStatsArr != null && mStatsArr.length() == 6 && mTypes.isNotEmpty()) {
                        megaForms.add(
                            MegaFormInfo(
                                megaSlug = mo.optString("megaSlug"),
                                megaId = mo.optInt("megaId"),
                                nameFr = mo.optString("nameFr"),
                                nameEn = mo.optString("nameEn"),
                                megaStone = mo.optString("megaStone"),
                                types = mTypes,
                                baseStats = BaseStats(
                                    mStatsArr.optInt(0), mStatsArr.optInt(1), mStatsArr.optInt(2),
                                    mStatsArr.optInt(3), mStatsArr.optInt(4), mStatsArr.optInt(5)
                                ),
                                ability = mo.optString("ability")
                            )
                        )
                    }
                }
            }
            val resolvedMegas = megaForms.ifEmpty { embedded?.megaForms.orEmpty() }
            val cat = runCatching { SpeciesCategory.valueOf(obj.optString("category")) }
                .getOrElse { embedded?.category ?: SpeciesCategory.NORMAL }
            val id = obj.optInt("id", embedded?.id ?: 1)
            val derivedKey = obj.optString("baseSpeciesKey").takeIf { it.isNotBlank() }
                ?: CanonicalSpeciesKey.derive(slug)

            return PokemonSpecies(
                id = id,
                slug = slug,
                showdownName = obj.optString("showdownName").ifBlank { embedded?.showdownName ?: slug },
                nameEn = obj.optString("nameEn").ifBlank { embedded?.nameEn ?: slug },
                nameFr = obj.optString("nameFr").ifBlank { embedded?.nameFr ?: obj.optString("nameEn", slug) },
                types = types.ifEmpty { embedded?.types ?: listOf(PokemonType.NORMAL) },
                baseStats = baseStats,
                abilities = abilities,
                notableMoves = notableMoves,
                category = cat,
                baseSpeciesKey = derivedKey,
                inGen9Dex = obj.optBoolean("inGen9Dex", embedded?.inGen9Dex ?: true),
                megaForm = resolvedMegas.firstOrNull(),
                megaForms = resolvedMegas,
                isFromRemoteApi = obj.optBoolean("isFromRemoteApi", embedded == null),
                learnset = learnset,
                isLearnsetComplete = obj.optBoolean("isLearnsetComplete", learnset.isNotEmpty()),
                isDataComplete = obj.optBoolean("isDataComplete", types.isNotEmpty()),
                generation = obj.optInt("generation", CanonicalSpeciesKey.inferGeneration(id, slug)),
                weightKg = obj.optDouble("weightKg", embedded?.weightKg ?: 60.0)
            )
        }

        fun serializeMember(m: TeamMember): JSONObject {
            val mo = JSONObject()
            mo.put("uid", m.uid)
            mo.put("slug", m.species.slug)
            mo.put("speciesSnapshot", serializeSpeciesSnapshot(m.species))
            mo.put("nickname", m.nickname)
            mo.put("gender", m.gender)
            mo.put("isShiny", m.isShiny)
            mo.put("item", m.item)
            mo.put("ability", m.ability)
            mo.put("level", m.level)
            mo.put("teraType", m.teraType.id)
            mo.put("nature", m.nature.nameEn)
            mo.put("evs", JSONArray(m.evs.valuesList()))
            m.spSpread?.let { mo.put("spSpread", JSONArray(it.valuesList())) }
            mo.put("ivs", JSONArray(m.ivs.valuesList()))
            mo.put("moves", JSONArray(m.moves))
            mo.put("simulateTera", m.simulateTera)
            mo.put("simulateMega", m.simulateMega)
            mo.put("selectedMegaIndex", m.selectedMegaIndex)
            mo.put("isLocked", m.isLocked)
            return mo
        }

        fun deserializeMember(mo: JSONObject): TeamMember? {
            val slug = mo.optString("slug")
            val sp = deserializeSpeciesSnapshot(mo.optJSONObject("speciesSnapshot"))
                ?: PokemonDatabase.findBySlug(slug)
                ?: return null
            val evA = mo.optJSONArray("evs")
            val spA = mo.optJSONArray("spSpread")
            val ivA = mo.optJSONArray("ivs")
            val mvA = mo.optJSONArray("moves")
            val moves = if (mvA != null) {
                (0 until mvA.length()).mapNotNull { mvA.optString(it).takeIf(String::isNotBlank) }
            } else sp.notableMoves.take(4)

            return TeamMember(
                uid = mo.optString("uid").ifBlank { UUID.randomUUID().toString() },
                species = sp,
                nickname = mo.optString("nickname", ""),
                gender = mo.optString("gender", ""),
                isShiny = mo.optBoolean("isShiny", false),
                item = mo.optString("item", ""),
                ability = mo.optString("ability", sp.abilities.firstOrNull().orEmpty()),
                level = mo.optInt("level", 50),
                teraType = PokemonType.fromString(mo.optString("teraType"))
                    ?: sp.types.firstOrNull() ?: PokemonType.NORMAL,
                nature = Nature.fromString(mo.optString("nature")),
                evs = if (evA != null && evA.length() == 6) StatSpread(
                    evA.optInt(0), evA.optInt(1), evA.optInt(2),
                    evA.optInt(3), evA.optInt(4), evA.optInt(5)
                ) else StatSpread.ZERO_EVS,
                spSpread = if (spA != null && spA.length() == 6) StatSpread(
                    spA.optInt(0), spA.optInt(1), spA.optInt(2),
                    spA.optInt(3), spA.optInt(4), spA.optInt(5)
                ) else null,
                ivs = if (ivA != null && ivA.length() == 6) StatSpread(
                    ivA.optInt(0, 31), ivA.optInt(1, 31), ivA.optInt(2, 31),
                    ivA.optInt(3, 31), ivA.optInt(4, 31), ivA.optInt(5, 31)
                ) else StatSpread.PERFECT_IVS,
                moves = moves,
                simulateTera = mo.optBoolean("simulateTera", false),
                simulateMega = mo.optBoolean("simulateMega", false),
                selectedMegaIndex = mo.optInt("selectedMegaIndex", 0),
                isLocked = mo.optBoolean("isLocked", false)
            )
        }

        fun serializeSavedTeamsToJson(teams: List<SavedTeam>): String {
            val root = JSONObject()
            root.put("schemaVersion", 2)
            val arr = JSONArray()
            teams.forEach { team ->
                val obj = JSONObject()
                obj.put("id", team.id)
                obj.put("name", team.name)
                obj.put("regulationId", team.regulationId)
                team.customRules?.let { obj.put("customRules", it.toJsonString()) }
                obj.put("archetypeTag", team.archetypeTag)
                obj.put("pinned", team.pinned)
                obj.put("coverUid", team.coverUid)
                obj.put("score", team.savedScore)
                obj.put("lastModifiedEpochMs", team.lastModifiedEpochMs)
                val mArr = JSONArray()
                team.members.forEach { m -> mArr.put(serializeMember(m)) }
                obj.put("members", mArr)
                arr.put(obj)
            }
            root.put("teams", arr)
            return root.toString()
        }

        fun deserializeSavedTeamsFromJson(raw: String): List<SavedTeam> {
            return try {
                val trimmed = raw.trim()
                val arr: JSONArray = if (trimmed.startsWith("{")) {
                    JSONObject(trimmed).optJSONArray("teams") ?: JSONArray()
                } else {
                    JSONArray(trimmed)
                }
                (0 until arr.length()).mapNotNull { i ->
                    val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                    val mArr = obj.optJSONArray("members") ?: JSONArray()
                    val members = (0 until mArr.length()).mapNotNull { j ->
                        val mo = mArr.optJSONObject(j) ?: return@mapNotNull null
                        deserializeMember(mo)
                    }
                    if (members.isEmpty()) return@mapNotNull null
                    SavedTeam(
                        id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                        name = obj.optString("name", "Équipe"),
                        regulationId = obj.optString("regulationId", RegulationsCatalog.DEFAULT_REGULATION_ID),
                        customRules = readCustomRules(obj),
                        archetypeTag = obj.optString("archetypeTag", "Custom"),
                        members = members,
                        pinned = obj.optBoolean("pinned"),
                        coverUid = obj.optString("coverUid").takeIf { id -> members.any { it.uid == id } },
                        savedScore = obj.optInt("score", -1).takeIf { it in 0..100 },
                        lastModifiedEpochMs = obj.optLong("lastModifiedEpochMs", System.currentTimeMillis())
                    )
                }
            } catch (_: Exception) {
                emptyList()
            }
        }

        private fun readCustomRules(obj: JSONObject): RegulationRuleset? =
            if (obj.optString("regulationId") == "custom" && obj.has("customRules")) {
                RegulationRuleset.fromJsonString(obj.optString("customRules"), RegulationsCatalog.DEFAULT_CUSTOM)
            } else null

        fun serializeDraftSnapshot(snapshot: ActiveDraftSnapshot): String {
            val obj = JSONObject()
            obj.put("schemaVersion", 2)
            obj.put("activeTeamId", snapshot.activeTeamId)
            obj.put("activeTeamName", snapshot.activeTeamName)
            obj.put("regulationId", snapshot.regulationId)
            snapshot.customRules?.let { obj.put("customRules", it.toJsonString()) }
            val mArr = JSONArray()
            snapshot.members.forEach { mArr.put(serializeMember(it)) }
            obj.put("members", mArr)
            return obj.toString()
        }

        fun deserializeDraftSnapshot(raw: String): ActiveDraftSnapshot? {
            return try {
                val obj = JSONObject(raw)
                val mArr = obj.optJSONArray("members") ?: JSONArray()
                val members = (0 until mArr.length()).mapNotNull { j ->
                    val mo = mArr.optJSONObject(j) ?: return@mapNotNull null
                    deserializeMember(mo)
                }
                ActiveDraftSnapshot(
                    activeTeamId = obj.optString("activeTeamId", ""),
                    customRules = readCustomRules(obj),
                    activeTeamName = obj.optString("activeTeamName", "Nouvelle équipe"),
                    regulationId = obj.optString("regulationId", RegulationsCatalog.DEFAULT_REGULATION_ID),
                    members = members
                )
            } catch (_: Exception) {
                null
            }
        }

        private fun sp(slug: String): PokemonSpecies =
            PokemonDatabase.findBySlug(slug) ?: PokemonDatabase.EMBEDDED_SPECIES.first()

        fun defaultChampionsPreset(): SavedTeam = SavedTeam(
            id = CHAMPIONS_PRESET_ID,
            name = "Champions Reg M-D — Méga-Drattak / Latias",
            regulationId = RegulationsCatalog.DEFAULT_REGULATION_ID,
            archetypeTag = "CHAMPIONS M-D",
            members = listOf(
                TeamMember(
                    uid = "champ_1",
                    species = sp("salamence"),
                    item = "Salamencite",
                    ability = "Intimidate",
                    level = 50,
                    teraType = PokemonType.DRAGON,
                    nature = Nature.JOLLY,
                    evs = StatSpread(4, 252, 0, 0, 0, 252),
                    spSpread = StatSpread(2, 32, 0, 0, 0, 32),
                    moves = listOf("Double-Edge", "Dragon Dance", "Earthquake", "Protect"),
                    simulateMega = true
                ),
                TeamMember(
                    uid = "champ_2",
                    species = sp("latias"),
                    item = "Covert Cloak",
                    ability = "Levitate",
                    level = 50,
                    teraType = PokemonType.PSYCHIC,
                    nature = Nature.TIMID,
                    evs = StatSpread(252, 0, 4, 0, 0, 252),
                    spSpread = StatSpread(32, 0, 2, 0, 0, 32),
                    moves = listOf("Mist Ball", "Tailwind", "Ice Beam", "Recover")
                ),
                TeamMember(
                    uid = "champ_3",
                    species = sp("heatran"),
                    item = "Leftovers",
                    ability = "Flash Fire",
                    level = 50,
                    teraType = PokemonType.FIRE,
                    nature = Nature.MODEST,
                    evs = StatSpread(252, 0, 0, 252, 4, 0),
                    spSpread = StatSpread(32, 0, 0, 32, 2, 0),
                    moves = listOf("Heat Wave", "Earth Power", "Flash Cannon", "Protect")
                ),
                TeamMember(
                    uid = "champ_4",
                    species = sp("incineroar"),
                    item = "Safety Goggles",
                    ability = "Intimidate",
                    level = 50,
                    teraType = PokemonType.FIRE,
                    nature = Nature.CAREFUL,
                    evs = StatSpread(244, 4, 156, 0, 92, 12),
                    spSpread = StatSpread(31, 1, 20, 0, 12, 2),
                    moves = listOf("Fake Out", "Flare Blitz", "Knock Off", "Parting Shot")
                ),
                TeamMember(
                    uid = "champ_5",
                    species = sp("rillaboom"),
                    item = "Assault Vest",
                    ability = "Grassy Surge",
                    level = 50,
                    teraType = PokemonType.GRASS,
                    nature = Nature.ADAMANT,
                    evs = StatSpread(252, 252, 0, 0, 4, 0),
                    spSpread = StatSpread(32, 32, 0, 0, 2, 0),
                    moves = listOf("Fake Out", "Grassy Glide", "Wood Hammer", "U-turn")
                ),
                TeamMember(
                    uid = "champ_6",
                    species = sp("primarina"),
                    item = "Life Orb",
                    ability = "Liquid Voice",
                    level = 50,
                    teraType = PokemonType.WATER,
                    nature = Nature.MODEST,
                    evs = StatSpread(252, 0, 0, 252, 4, 0),
                    spSpread = StatSpread(32, 0, 0, 32, 2, 0),
                    moves = listOf("Hyper Voice", "Moonblast", "Icy Wind", "Protect")
                )
            )
        )

        /**
         * Preloaded 100% legal teams:
         * 1) Pokémon Champions Reg M-D (current default regulation)
         * 2) Meta VGC Reg I
         * 3) Anti-Meta VGC Reg I
         */
        fun defaultPreloadedTeams(): List<SavedTeam> = listOf(
            defaultChampionsPreset(),
            SavedTeam(
                id = "preset_meta_reg_i",
                name = "Meta VGC Reg I — Core Miraidon / Sylveroy",
                regulationId = "vgc_reg_i",
                archetypeTag = "META",
                members = listOf(
                    TeamMember(
                        uid = "meta_1",
                        species = sp("miraidon"),
                        item = "Choice Specs",
                        ability = "Hadron Engine",
                        level = 50,
                        teraType = PokemonType.FAIRY,
                        nature = Nature.TIMID,
                        evs = StatSpread(4, 0, 0, 252, 0, 252),
                        moves = listOf("Electro Drift", "Draco Meteor", "Volt Switch", "Dazzling Gleam")
                    ),
                    TeamMember(
                        uid = "meta_2",
                        species = sp("calyrex-ice"),
                        item = "Clear Amulet",
                        ability = "As One (Glastrier)",
                        level = 50,
                        teraType = PokemonType.FIRE,
                        nature = Nature.BRAVE,
                        evs = StatSpread(252, 252, 0, 0, 4, 0),
                        ivs = StatSpread(31, 31, 31, 31, 31, 0),
                        moves = listOf("Glacial Lance", "High Horsepower", "Trick Room", "Protect")
                    ),
                    TeamMember(
                        uid = "meta_3",
                        species = sp("urshifu-rapid-strike"),
                        item = "Choice Scarf",
                        ability = "Unseen Fist",
                        level = 50,
                        teraType = PokemonType.WATER,
                        nature = Nature.ADAMANT,
                        evs = StatSpread(4, 252, 0, 0, 0, 252),
                        moves = listOf("Surging Strikes", "Close Combat", "Aqua Jet", "U-turn")
                    ),
                    TeamMember(
                        uid = "meta_4",
                        species = sp("incineroar"),
                        item = "Safety Goggles",
                        ability = "Intimidate",
                        level = 50,
                        teraType = PokemonType.GHOST,
                        nature = Nature.CAREFUL,
                        evs = StatSpread(244, 4, 156, 0, 92, 12),
                        moves = listOf("Fake Out", "Flare Blitz", "Knock Off", "Parting Shot")
                    ),
                    TeamMember(
                        uid = "meta_5",
                        species = sp("whimsicott"),
                        item = "Covert Cloak",
                        ability = "Prankster",
                        level = 50,
                        teraType = PokemonType.DARK,
                        nature = Nature.TIMID,
                        evs = StatSpread(252, 0, 4, 0, 0, 252),
                        moves = listOf("Tailwind", "Moonblast", "Encore", "Light Screen")
                    ),
                    TeamMember(
                        uid = "meta_6",
                        species = sp("amoonguss"),
                        item = "Rocky Helmet",
                        ability = "Regenerator",
                        level = 50,
                        teraType = PokemonType.WATER,
                        nature = Nature.RELAXED,
                        evs = StatSpread(236, 0, 156, 0, 116, 0),
                        ivs = StatSpread(31, 31, 31, 31, 31, 0),
                        moves = listOf("Spore", "Rage Powder", "Pollen Puff", "Protect")
                    )
                )
            ),
            SavedTeam(
                id = "preset_antimeta_emerald",
                name = "Anti-Meta VGC Reg I — Rayquaza / Kyogre",
                regulationId = "vgc_reg_i",
                archetypeTag = "ANTI-META",
                members = listOf(
                    TeamMember(
                        uid = "anti_1",
                        species = sp("rayquaza"),
                        item = "Clear Amulet",
                        ability = "Air Lock",
                        level = 50,
                        teraType = PokemonType.NORMAL,
                        nature = Nature.ADAMANT,
                        evs = StatSpread(4, 252, 0, 0, 0, 252),
                        moves = listOf("Dragon Ascent", "Extreme Speed", "Swords Dance", "Protect")
                    ),
                    TeamMember(
                        uid = "anti_2",
                        species = sp("kyogre"),
                        item = "Mystic Water",
                        ability = "Drizzle",
                        level = 50,
                        teraType = PokemonType.GRASS,
                        nature = Nature.MODEST,
                        evs = StatSpread(108, 0, 4, 252, 4, 140),
                        moves = listOf("Water Spout", "Origin Pulse", "Ice Beam", "Protect")
                    ),
                    TeamMember(
                        uid = "anti_3",
                        species = sp("archaludon"),
                        item = "Assault Vest",
                        ability = "Stamina",
                        level = 50,
                        teraType = PokemonType.FAIRY,
                        nature = Nature.MODEST,
                        evs = StatSpread(252, 0, 4, 156, 92, 4),
                        moves = listOf("Electro Shot", "Flash Cannon", "Body Press", "Draco Meteor")
                    ),
                    TeamMember(
                        uid = "anti_4",
                        species = sp("raichu"),
                        item = "Focus Sash",
                        ability = "Lightning Rod",
                        level = 50,
                        teraType = PokemonType.FLYING,
                        nature = Nature.TIMID,
                        evs = StatSpread(4, 0, 0, 252, 0, 252),
                        moves = listOf("Fake Out", "Nuzzle", "Volt Switch", "Encore")
                    ),
                    TeamMember(
                        uid = "anti_5",
                        species = sp("farigiraf"),
                        item = "Sitrus Berry",
                        ability = "Armor Tail",
                        level = 50,
                        teraType = PokemonType.WATER,
                        nature = Nature.BOLD,
                        evs = StatSpread(252, 0, 164, 0, 92, 0),
                        moves = listOf("Psychic Noise", "Dazzling Gleam", "Trick Room", "Helping Hand")
                    ),
                    TeamMember(
                        uid = "anti_6",
                        species = sp("landorus"),
                        item = "Life Orb",
                        ability = "Sheer Force",
                        level = 50,
                        teraType = PokemonType.POISON,
                        nature = Nature.TIMID,
                        evs = StatSpread(4, 0, 0, 252, 0, 252),
                        moves = listOf("Earth Power", "Sludge Bomb", "Sandsear Storm", "Protect")
                    )
                )
            )
        )
    }
}
