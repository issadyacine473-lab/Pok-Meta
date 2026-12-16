package com.example.data

import org.json.JSONArray
import org.json.JSONObject

data class RegulationRuleset(
    val id: String,
    val nameFr: String,
    val shortName: String,
    val descriptionFr: String,
    val formatFamily: String, // "Pokémon Champions", "VGC / BSS", "Smogon", "Personnalisé"
    val isDoubles: Boolean,
    val defaultLevel: Int,
    val speciesClause: Boolean = true,
    val itemClause: Boolean = true,
    val maxRestricted: Int = 0,
    val allowSubLegendaries: Boolean = true,
    val allowParadox: Boolean = true,
    val allowMythical: Boolean = false,
    val allowMega: Boolean = false,
    val allowTera: Boolean = true,
    val requireGen9Dex: Boolean = true,
    val useStatPoints: Boolean = false, // Pokémon Champions SP system (66 total, 32 max/stat, fixed 31 IVs)
    val maxTotalSp: Int = 66,
    val maxSingleSp: Int = 32,
    val fixedIvs: Int? = null,
    val version: String = "2026.12",
    val effectivePeriodFr: String = "",
    val sourceFr: String = "Règles embarquées",
    val isOfficialRosterVerified: Boolean = true,
    val allowedSpecies: Set<String> = emptySet(), // Non-empty = curated official roster whitelist (e.g. Pokémon Champions)
    val allowedSubLegendaries: Set<String> = emptySet(), // Non-empty = curated whitelist of sub-legendaries
    val bannedSpecies: Set<String> = emptySet(),
    val bannedItems: Set<String> = emptySet(),
    val bannedMoves: Set<String> = emptySet(),
    val isCustom: Boolean = false
) {
    fun toJsonString(): String {
        val obj = JSONObject()
        obj.put("id", id)
        obj.put("nameFr", nameFr)
        obj.put("shortName", shortName)
        obj.put("descriptionFr", descriptionFr)
        obj.put("formatFamily", formatFamily)
        obj.put("isDoubles", isDoubles)
        obj.put("defaultLevel", defaultLevel)
        obj.put("speciesClause", speciesClause)
        obj.put("itemClause", itemClause)
        obj.put("maxRestricted", maxRestricted)
        obj.put("allowSubLegendaries", allowSubLegendaries)
        obj.put("allowParadox", allowParadox)
        obj.put("allowMythical", allowMythical)
        obj.put("allowMega", allowMega)
        obj.put("allowTera", allowTera)
        obj.put("requireGen9Dex", requireGen9Dex)
        obj.put("useStatPoints", useStatPoints)
        obj.put("maxTotalSp", maxTotalSp)
        obj.put("maxSingleSp", maxSingleSp)
        if (fixedIvs != null) obj.put("fixedIvs", fixedIvs)
        obj.put("version", version)
        obj.put("effectivePeriodFr", effectivePeriodFr)
        obj.put("sourceFr", sourceFr)
        obj.put("isOfficialRosterVerified", isOfficialRosterVerified)
        if (allowedSpecies.isNotEmpty()) {
            obj.put("allowedSpecies", JSONArray(allowedSpecies.toList()))
        }
        obj.put("allowedSubLegendaries", JSONArray(allowedSubLegendaries.toList()))
        obj.put("bannedSpecies", JSONArray(bannedSpecies.toList()))
        obj.put("bannedItems", JSONArray(bannedItems.toList()))
        obj.put("bannedMoves", JSONArray(bannedMoves.toList()))
        return obj.toString(2)
    }

    companion object {
        fun fromJsonString(json: String, fallback: RegulationRuleset, forceCustomId: Boolean = true): RegulationRuleset? {
            return try {
                val obj = JSONObject(json)
                fun readSet(key: String): Set<String> {
                    val arr = obj.optJSONArray(key) ?: return emptySet()
                    return (0 until arr.length()).mapNotNull { arr.optString(it).takeIf(String::isNotBlank) }.toSet()
                }
                val parsedId = if (forceCustomId) "custom" else obj.optString("id", fallback.id)
                val parsedAllowedSpecies = readSet("allowedSpecies")
                RegulationRuleset(
                    id = parsedId,
                    nameFr = obj.optString("nameFr", fallback.nameFr),
                    shortName = obj.optString("shortName", if (forceCustomId) "Custom" else fallback.shortName),
                    descriptionFr = obj.optString("descriptionFr", fallback.descriptionFr),
                    formatFamily = obj.optString("formatFamily", if (forceCustomId) "Personnalisé" else fallback.formatFamily),
                    isDoubles = obj.optBoolean("isDoubles", fallback.isDoubles),
                    defaultLevel = obj.optInt("defaultLevel", fallback.defaultLevel).coerceIn(1, 100),
                    speciesClause = obj.optBoolean("speciesClause", true),
                    itemClause = obj.optBoolean("itemClause", fallback.itemClause),
                    maxRestricted = obj.optInt("maxRestricted", fallback.maxRestricted).coerceIn(0, 6),
                    allowSubLegendaries = obj.optBoolean("allowSubLegendaries", fallback.allowSubLegendaries),
                    allowParadox = obj.optBoolean("allowParadox", fallback.allowParadox),
                    allowMythical = obj.optBoolean("allowMythical", fallback.allowMythical),
                    allowMega = obj.optBoolean("allowMega", fallback.allowMega),
                    allowTera = obj.optBoolean("allowTera", fallback.allowTera),
                    requireGen9Dex = obj.optBoolean("requireGen9Dex", fallback.requireGen9Dex),
                    useStatPoints = obj.optBoolean("useStatPoints", fallback.useStatPoints),
                    maxTotalSp = obj.optInt("maxTotalSp", fallback.maxTotalSp).coerceIn(0, 252),
                    maxSingleSp = obj.optInt("maxSingleSp", fallback.maxSingleSp).coerceIn(0, 66),
                    fixedIvs = if (obj.has("fixedIvs") && !obj.isNull("fixedIvs")) obj.optInt("fixedIvs", 31) else fallback.fixedIvs,
                    version = obj.optString("version", fallback.version),
                    effectivePeriodFr = obj.optString("effectivePeriodFr", fallback.effectivePeriodFr),
                    sourceFr = obj.optString("sourceFr", fallback.sourceFr),
                    isOfficialRosterVerified = obj.optBoolean("isOfficialRosterVerified", fallback.isOfficialRosterVerified),
                    allowedSpecies = parsedAllowedSpecies.ifEmpty { if (forceCustomId) emptySet() else fallback.allowedSpecies },
                    allowedSubLegendaries = readSet("allowedSubLegendaries").ifEmpty { fallback.allowedSubLegendaries },
                    bannedSpecies = readSet("bannedSpecies"),
                    bannedItems = readSet("bannedItems").ifEmpty { if (forceCustomId) emptySet() else fallback.bannedItems },
                    bannedMoves = readSet("bannedMoves"),
                    isCustom = forceCustomId
                )
            } catch (_: Exception) {
                null
            }
        }
    }
}

object RegulationsCatalog {
    /**
     * Current active Pokémon Champions competitive regulation (default on launch).
     * Automatically updatable via [RegulationSyncRepository] whenever a new Champions set launches.
     */
    const val DEFAULT_REGULATION_ID = "champions_reg_md"

    val CHAMPIONS_MD_SUB_LEGENDARIES: Set<String> = setOf(
        "heatran", "heatran-mega", "latias", "latios", "latias-mega", "latios-mega",
        "regirock", "regice", "registeel", "regigigas", "regieleki", "regidrago",
        "cobalion", "terrakion", "virizion"
    )

    /**
     * Verified Pokémon Champions Regulation M-D playable species roster (cumulative M-A + M-B + M-C + M-D).
     * Excludes species absent from Pokémon Champions (e.g. Galarian Weezing, Amoonguss, Ursaluna/Bloodmoon,
     * Gastrodon, Clodsire, Lapras, Dachsbun, and NFE Pokémon such as Porygon2/Murkrow/Clefairy).
     * Dynamically refreshed from Pokémon Showdown's official `data/mods/champions/formats-data.ts` when online.
     */
    val CHAMPIONS_MD_ALLOWED_SPECIES: Set<String> = CHAMPIONS_MD_SUB_LEGENDARIES + setOf(
        // Kanto
        "venusaur", "venusaur-mega",
        "charizard", "charizard-mega-x", "charizard-mega-y",
        "blastoise", "blastoise-mega",
        "beedrill", "beedrill-mega",
        "pidgeot", "pidgeot-mega",
        "arbok", "pikachu", "raichu", "raichu-alola",
        "clefable",
        "ninetales", "ninetales-alola",
        "vileplume",
        "arcanine", "arcanine-hisui",
        "alakazam", "alakazam-mega",
        "machamp", "victreebel",
        "slowbro", "slowbro-mega", "slowbro-galar",
        "gengar", "gengar-mega",
        "kangaskhan", "kangaskhan-mega",
        "starmie",
        "pinsir", "pinsir-mega",
        "tauros", "tauros-paldea-combat-breed", "tauros-paldea-blaze-breed", "tauros-paldea-aqua-breed",
        "gyarados", "gyarados-mega",
        "ditto", "vaporeon", "jolteon", "flareon",
        "aerodactyl", "aerodactyl-mega",
        "snorlax",
        "dragonite", "dragonite-mega",
        // Johto
        "meganium", "typhlosion", "typhlosion-hisui", "feraligatr",
        "ariados",
        "ampharos", "ampharos-mega",
        "azumarill", "politoed", "espeon", "umbreon",
        "slowking", "slowking-galar",
        "forretress",
        "steelix", "steelix-mega",
        "qwilfish", "qwilfish-hisui",
        "scizor", "scizor-mega",
        "heracross", "heracross-mega",
        "skarmory",
        "houndoom", "houndoom-mega",
        "kingdra", "smeargle", "blissey",
        "tyranitar", "tyranitar-mega",
        // Hoenn
        "sceptile", "sceptile-mega",
        "blaziken", "blaziken-mega",
        "swampert", "swampert-mega",
        "pelipper",
        "gardevoir", "gardevoir-mega",
        "sableye", "sableye-mega",
        "mawile", "mawile-mega",
        "aggron", "aggron-mega",
        "medicham", "medicham-mega",
        "manectric", "manectric-mega",
        "sharpedo", "sharpedo-mega",
        "camerupt", "camerupt-mega",
        "torkoal", "grumpig", "flygon",
        "altaria", "altaria-mega",
        "zangoose", "seviper", "milotic", "kecleon",
        "banette", "banette-mega",
        "absol", "absol-mega",
        "glalie", "glalie-mega",
        "salamence", "salamence-mega",
        "metagross", "metagross-mega",
        // Sinnoh
        "torterra", "infernape", "empoleon",
        "staraptor", "roserade",
        "lopunny", "lopunny-mega",
        "garchomp", "garchomp-mega",
        "lucario", "lucario-mega",
        "hippowdon",
        "abomasnow", "abomasnow-mega",
        "weavile", "magnezone", "rhyperior", "electivire", "magmortar",
        "togekiss", "leafeon", "glaceon", "gliscor", "mamoswine",
        "porygon-z",
        "gallade", "gallade-mega",
        "froslass",
        "rotom", "rotom-heat", "rotom-wash", "rotom-frost", "rotom-fan", "rotom-mow",
        // Unova
        "serperior", "emboar", "samurott", "samurott-hisui",
        "musharna", "excadrill",
        "audino", "audino-mega",
        "conkeldurr", "scolipede",
        "whimsicott", "lilligant", "lilligant-hisui",
        "krookodile", "scrafty", "cofagrigus",
        "zoroark", "zoroark-hisui",
        "gothitelle", "reuniclus", "eelektross", "chandelure",
        "haxorus", "cryogonal", "mienshao", "hydreigon", "volcarona",
        // Kalos
        "chesnaught", "delphox", "greninja", "greninja-battle-bond",
        "talonflame", "vivillon", "pyroar", "florges",
        "meowstic-male", "meowstic-female", "aegislash-shield",
        "malamar", "barbaracle", "dragalge", "clawitzer", "heliolisk",
        "hawlucha", "sylveon", "goodra", "goodra-hisui",
        "klefki", "trevenant", "avalugg", "avalugg-hisui", "noivern",
        // Alola
        "decidueye", "decidueye-hisui", "incineroar", "primarina",
        "vikavolt", "ribombee",
        "lycanroc-midday", "lycanroc-midnight", "lycanroc-dusk",
        "toxapex", "mudsdale", "araquanid", "salazzle", "tsareena",
        "comfey", "oranguru", "golisopod", "golisopod-mega",
        "mimikyu", "drampa", "kommo-o",
        // Galar & Hisui
        "rillaboom", "cinderace", "inteleon",
        "corviknight", "drednaw", "coalossal",
        "toxtricity-amped", "toxtricity-low-key",
        "hatterene", "grimmsnarl", "alcremie", "falinks", "frosmoth",
        "indeedee-male", "indeedee-female", "indeedee-f", "indeedee-m",
        "duraludon", "dragapult",
        "wyrdeer", "kleavor", "basculegion-male", "basculegion-female",
        "sneasler", "overqwil",
        // Paldea
        "meowscarada", "skeledirge", "quaquaval",
        "maushold", "garganacl", "armarouge", "ceruledge",
        "bellibolt", "kilowattrel", "grafaiai", "scovillain",
        "espathra", "tinkaton", "palafin", "orthworm",
        "glimmora", "glimmora-mega", "houndstone", "flamigo", "cetitan",
        "dondozo",
        "tatsugiri", "tatsugiri-curly", "tatsugiri-droopy", "tatsugiri-stretchy", "tatsugiri-mega",
        "annihilape", "farigiraf", "kingambit",
        "baxcalibur", "baxcalibur-mega",
        "gholdengo", "sinistcha", "archaludon", "hydrapple"
    )

    val CHAMPIONS_MD_BANNED_ITEMS: Set<String> = setOf("eviolite")

    val CHAMPIONS_REG_MD = RegulationRuleset(
        id = "champions_reg_md",
        nameFr = "Pokémon Champions — Règlement M-D (Duo)",
        shortName = "Champions M-D",
        descriptionFr = "Règlement actuel Pokémon Champions (2 déc. 2026 – 3 mars 2027) : Duo Nv. 50, Stat Points (66 SP max / 32 par stat), Méga-Évolution ON, Téra OFF, sans Restreints ni Paradoxes, roster officiel M-D (évolutions finales + Heatran, Latias/Latios, Regis, Lames de la Justice).",
        formatFamily = "Pokémon Champions",
        isDoubles = true,
        defaultLevel = 50,
        speciesClause = true,
        itemClause = true,
        maxRestricted = 0,
        allowSubLegendaries = true,
        allowParadox = false,
        allowMythical = false,
        allowMega = true,
        allowTera = false,
        requireGen9Dex = false,
        useStatPoints = true,
        maxTotalSp = 66,
        maxSingleSp = 32,
        fixedIvs = 31,
        version = "M-D (2026.12)",
        effectivePeriodFr = "2 déc. 2026 – 3 mars 2027",
        sourceFr = "Pokémon Champions Officiel — Règlement M-D",
        isOfficialRosterVerified = true,
        allowedSpecies = CHAMPIONS_MD_ALLOWED_SPECIES,
        allowedSubLegendaries = CHAMPIONS_MD_SUB_LEGENDARIES,
        bannedSpecies = setOf("rayquaza-mega", "mewtwo-mega-x", "mewtwo-mega-y"),
        bannedItems = CHAMPIONS_MD_BANNED_ITEMS
    )

    val CHAMPIONS_REG_MD_SOLO = RegulationRuleset(
        id = "champions_reg_md_solo",
        nameFr = "Pokémon Champions — Règlement M-D (Solo 3v3)",
        shortName = "Champions M-D Solo",
        descriptionFr = "Règlement Solo 3v3 Pokémon Champions M-D : Nv. 50, Stat Points (66 SP / 32 par stat), Méga-Évolution ON, Téra OFF, roster officiel M-D.",
        formatFamily = "Pokémon Champions",
        isDoubles = false,
        defaultLevel = 50,
        speciesClause = true,
        itemClause = true,
        maxRestricted = 0,
        allowSubLegendaries = true,
        allowParadox = false,
        allowMythical = false,
        allowMega = true,
        allowTera = false,
        requireGen9Dex = false,
        useStatPoints = true,
        maxTotalSp = 66,
        maxSingleSp = 32,
        fixedIvs = 31,
        version = "M-D (2026.12)",
        effectivePeriodFr = "2 déc. 2026 – 3 mars 2027",
        sourceFr = "Pokémon Champions Officiel — Règlement M-D Solo",
        isOfficialRosterVerified = true,
        allowedSpecies = CHAMPIONS_MD_ALLOWED_SPECIES,
        allowedSubLegendaries = CHAMPIONS_MD_SUB_LEGENDARIES,
        bannedSpecies = setOf("rayquaza-mega", "mewtwo-mega-x", "mewtwo-mega-y"),
        bannedItems = CHAMPIONS_MD_BANNED_ITEMS
    )

    val VGC_REG_I = RegulationRuleset(
        id = "vgc_reg_i",
        nameFr = "VGC Réglementation I",
        shortName = "VGC Reg I",
        descriptionFr = "Format officiel Duo Nv. 50 avec jusqu'à 2 Légendaires Restreints, Item Clause & Téra.",
        formatFamily = "VGC / BSS",
        isDoubles = true,
        defaultLevel = 50,
        speciesClause = true,
        itemClause = true,
        maxRestricted = 2,
        allowSubLegendaries = true,
        allowParadox = true,
        allowMythical = false,
        allowMega = false,
        allowTera = true,
        requireGen9Dex = true,
        version = "SV Reg I"
    )

    val VGC_REG_G = RegulationRuleset(
        id = "vgc_reg_g",
        nameFr = "VGC Réglementation G",
        shortName = "VGC Reg G",
        descriptionFr = "Format officiel Duo Nv. 50 limité à 1 seul Légendaire Restreint, Item Clause & Téra.",
        formatFamily = "VGC / BSS",
        isDoubles = true,
        defaultLevel = 50,
        speciesClause = true,
        itemClause = true,
        maxRestricted = 1,
        allowSubLegendaries = true,
        allowParadox = true,
        allowMythical = false,
        allowMega = false,
        allowTera = true,
        requireGen9Dex = true,
        version = "SV Reg G"
    )

    val VGC_REG_H = RegulationRuleset(
        id = "vgc_reg_h",
        nameFr = "VGC Réglementation H",
        shortName = "VGC Reg H",
        descriptionFr = "Format Duo Nv. 50 sans Légendaires, sans Paradoxes et sans Fabuleux.",
        formatFamily = "VGC / BSS",
        isDoubles = true,
        defaultLevel = 50,
        speciesClause = true,
        itemClause = true,
        maxRestricted = 0,
        allowSubLegendaries = false,
        allowParadox = false,
        allowMythical = false,
        allowMega = false,
        allowTera = true,
        requireGen9Dex = true,
        version = "SV Reg H"
    )

    val BSS_SOLO = RegulationRuleset(
        id = "bss_solo",
        nameFr = "Solo 3v3 (BSS)",
        shortName = "Solo BSS",
        descriptionFr = "Battle Stadium Singles Nv. 50 (1 Restreint autorisé, Item Clause, Téra actif).",
        formatFamily = "VGC / BSS",
        isDoubles = false,
        defaultLevel = 50,
        speciesClause = true,
        itemClause = true,
        maxRestricted = 1,
        allowSubLegendaries = true,
        allowParadox = true,
        allowMythical = false,
        allowMega = false,
        allowTera = true,
        requireGen9Dex = true,
        version = "BSS Gen 9"
    )

    val MEGA_NATIONAL = RegulationRuleset(
        id = "mega_national",
        nameFr = "Format Méga / National",
        shortName = "Format Méga",
        descriptionFr = "Format National avec Méga-Évolutions autorisées (Méga-Rayquaza banni), Téra actif.",
        formatFamily = "VGC / BSS",
        isDoubles = true,
        defaultLevel = 100,
        speciesClause = true,
        itemClause = false,
        maxRestricted = 0,
        allowSubLegendaries = true,
        allowParadox = true,
        allowMythical = true,
        allowMega = true,
        allowTera = true,
        requireGen9Dex = false,
        bannedSpecies = setOf("rayquaza-mega", "gengar-mega")
    )

    val SMOGON_OU = RegulationRuleset(
        id = "smogon_ou",
        nameFr = "Smogon OU (Gen 9)",
        shortName = "Smogon OU",
        descriptionFr = "Solo 6v6 Nv. 100. Sans Légendaires Restreints ni bannis Ubers (Flotte-Mèche, Shifours, etc.).",
        formatFamily = "Smogon",
        isDoubles = false,
        defaultLevel = 100,
        speciesClause = true,
        itemClause = false,
        maxRestricted = 0,
        allowSubLegendaries = true,
        allowParadox = true,
        allowMythical = true,
        allowMega = false,
        allowTera = true,
        requireGen9Dex = true,
        bannedSpecies = setOf(
            "flutter-mane", "chien-pao", "chi-yu", "urshifu-rapid-strike", "urshifu-single-strike",
            "iron-bundle", "annihilape", "baxcalibur", "ursaluna-bloodmoon", "ogerpon-hearthflame",
            "sneasler", "landorus", "regieleki", "archaludon", "gouging-fire", "volcarona"
        )
    )

    val SMOGON_UU = RegulationRuleset(
        id = "smogon_uu",
        nameFr = "Smogon UU (Gen 9)",
        shortName = "Smogon UU",
        descriptionFr = "Solo 6v6 Nv. 100 UnderUsed : exclut les tiers Ubers et OverUsed.",
        formatFamily = "Smogon",
        isDoubles = false,
        defaultLevel = 100,
        speciesClause = true,
        itemClause = false,
        maxRestricted = 0,
        allowSubLegendaries = true,
        allowParadox = true,
        allowMythical = true,
        allowMega = false,
        allowTera = true,
        requireGen9Dex = true,
        bannedSpecies = SMOGON_OU.bannedSpecies + setOf(
            "great-tusk", "kingambit", "gholdengo", "dragapult", "dragonite", "landorus-therian",
            "iron-valiant", "raging-bolt", "gliscor", "corviknight", "ogerpon-wellspring",
            "ting-lu", "kyurem", "walking-wake", "rillaboom", "glimmora"
        )
    )

    val SMOGON_UBERS = RegulationRuleset(
        id = "smogon_ubers",
        nameFr = "Smogon Ubers",
        shortName = "Smogon Ubers",
        descriptionFr = "Solo 6v6 Nv. 100 sans limite de Restreints (Sylveroy-Effroi banni en AG).",
        formatFamily = "Smogon",
        isDoubles = false,
        defaultLevel = 100,
        speciesClause = true,
        itemClause = false,
        maxRestricted = 6,
        allowSubLegendaries = true,
        allowParadox = true,
        allowMythical = true,
        allowMega = false,
        allowTera = true,
        requireGen9Dex = true,
        bannedSpecies = setOf("calyrex-shadow")
    )

    val SMOGON_NATDEX = RegulationRuleset(
        id = "smogon_natdex",
        nameFr = "Smogon National Dex",
        shortName = "NatDex",
        descriptionFr = "Pokédex National complet avec Méga-Évolutions & Téra (hors Ubers NatDex).",
        formatFamily = "Smogon",
        isDoubles = false,
        defaultLevel = 100,
        speciesClause = true,
        itemClause = false,
        maxRestricted = 0,
        allowSubLegendaries = true,
        allowParadox = true,
        allowMythical = true,
        allowMega = true,
        allowTera = true,
        requireGen9Dex = false,
        bannedSpecies = setOf(
            "rayquaza-mega", "salamence-mega", "kangaskhan-mega", "gengar-mega", "metagross-mega",
            "flutter-mane", "chien-pao", "chi-yu", "urshifu-single-strike", "annihilape", "baxcalibur"
        )
    )

    val DEFAULT_CUSTOM = RegulationRuleset(
        id = "custom",
        nameFr = "Mode Personnalisé",
        shortName = "Custom",
        descriptionFr = "Règles sur mesure : quota de Restreints, Méga ON/OFF, Téra ON/OFF, SP/EVs, banlist JSON.",
        formatFamily = "Personnalisé",
        isDoubles = true,
        defaultLevel = 50,
        speciesClause = true,
        itemClause = true,
        maxRestricted = 1,
        allowSubLegendaries = true,
        allowParadox = true,
        allowMythical = false,
        allowMega = true,
        allowTera = true,
        requireGen9Dex = false,
        isCustom = true
    )

    @Volatile
    private var syncedChampionsOverride: RegulationRuleset? = null

    fun applySyncedChampionsRegulation(updated: RegulationRuleset) {
        syncedChampionsOverride = updated.copy(id = DEFAULT_REGULATION_ID, isCustom = false)
    }

    fun currentChampionsRegulation(): RegulationRuleset =
        syncedChampionsOverride ?: CHAMPIONS_REG_MD

    val ALL_PRESETS: List<RegulationRuleset>
        get() = listOf(
            currentChampionsRegulation(),
            CHAMPIONS_REG_MD_SOLO,
            VGC_REG_I,
            VGC_REG_G,
            VGC_REG_H,
            BSS_SOLO,
            MEGA_NATIONAL,
            SMOGON_OU,
            SMOGON_UU,
            SMOGON_UBERS,
            SMOGON_NATDEX,
            DEFAULT_CUSTOM
        )

    fun findById(id: String, customOverride: RegulationRuleset? = null): RegulationRuleset {
        if (id == "custom" && customOverride != null) return customOverride
        if (id == DEFAULT_REGULATION_ID) return currentChampionsRegulation()
        return ALL_PRESETS.firstOrNull { it.id == id } ?: currentChampionsRegulation()
    }

    val MEGA_STONES: Set<String> = setOf(
        "salamencite", "kangaskhanite", "charizardite-y", "charizardite-x", "gengarite",
        "metagrossite", "mawilite", "lucarionite", "scizorite", "swampertite", "blazikenite",
        "lopunnite", "tyranitarite", "gardevoirite", "venusaurite", "blastoisinite", "garchompite",
        "latiasite", "latiosite", "heatranite", "tatsugirinite", "baxcalibrite", "mewtwonite-x", "mewtwonite-y"
    )
}
