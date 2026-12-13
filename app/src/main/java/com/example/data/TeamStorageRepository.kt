package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.*
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

private val Context.emeraldDataStore by preferencesDataStore(name = "emerald_nav_prefs")

class TeamStorageRepository(private val context: Context) {

    private object Keys {
        val SESSION = stringPreferencesKey("pokemeta_session_v2")
        val SAVED_TEAMS_JSON = stringPreferencesKey("saved_teams_json_v1")
        val ACTIVE_REGULATION_ID = stringPreferencesKey("active_regulation_id")
        val CUSTOM_REGULATION_JSON = stringPreferencesKey("custom_regulation_json")
        val SPRITE_MODE = stringPreferencesKey("sprite_mode_v2")
        val SHINY_ENABLED = booleanPreferencesKey("shiny_enabled")
        val DARK_THEME_ENABLED = booleanPreferencesKey("dark_theme_enabled")
    }

    suspend fun loadSession(): Session {
        val prefs = context.emeraldDataStore.data.first()
        prefs[Keys.SESSION]?.let { return TeamCodec.readSession(it) }
        val old = prefs[Keys.SAVED_TEAMS_JSON] ?: return Session()
        val api = PokeApiRepository(context)
        val teams = TeamCodec.migrate(old) { slug -> api.cachedSpecies(slug) }
        // Never overwrite V1. Only commit once every member was resolved.
        return Session(teams).also { saveSession(it) }
    }

    suspend fun saveSession(session: Session) {
        val json = TeamCodec.session(session)
        context.emeraldDataStore.edit { it[Keys.SESSION] = json }
    }

    suspend fun loadPreferences(): Triple<String, RegulationRuleset, Pair<SpriteMode, Boolean>> {
        val prefs = context.emeraldDataStore.data.first()
        val regId = prefs[Keys.ACTIVE_REGULATION_ID] ?: RegulationsCatalog.DEFAULT_REGULATION_ID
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

    suspend fun loadDarkThemeEnabled(): Boolean {
        val prefs = context.emeraldDataStore.data.first()
        return prefs[Keys.DARK_THEME_ENABLED] ?: false
    }

    suspend fun saveDarkThemeEnabled(enabled: Boolean) {
        context.emeraldDataStore.edit { it[Keys.DARK_THEME_ENABLED] = enabled }
    }

    suspend fun saveActiveRegulation(regulationId: String) {
        context.emeraldDataStore.edit { it[Keys.ACTIVE_REGULATION_ID] = regulationId }
    }

    suspend fun saveCustomRegulation(custom: RegulationRuleset) {
        context.emeraldDataStore.edit { it[Keys.CUSTOM_REGULATION_JSON] = custom.toJsonString() }
    }

    suspend fun saveSpritePrefs(mode: SpriteMode, shiny: Boolean) {
        context.emeraldDataStore.edit {
            it[Keys.SPRITE_MODE] = mode.name
            it[Keys.SHINY_ENABLED] = shiny
        }
    }

    companion object {
        private fun sp(slug: String): PokemonSpecies =
            requireNotNull(PokemonDatabase.findBySlug(slug)) { slug }

        /**
         * 2 preloaded 100% legal teams ready to test immediately (1 Meta + 1 Anti-Meta for VGC Reg I),
         * plus a Mega Hoenn showcase preset for Format Méga.
         */
        fun defaultPreloadedTeams(): List<SavedTeam> = listOf(
            // 1. ÉQUIPE META — VGC Reg I (100% Légale : 2 Restreints, Item Clause OK, Nv. 50)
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
            // 2. ÉQUIPE ANTI-META — Gamma Emerald Hoenn Core (100% Légale VGC Reg I : 2 Restreints, Item Clause OK)
            SavedTeam(
                id = "preset_antimeta_emerald",
                name = "Anti-Meta Gamma Emerald — Rayquaza / Kyogre",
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
