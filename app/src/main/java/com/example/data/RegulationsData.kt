package com.example.data

import com.example.model.SpeciesCategory
import org.json.JSONArray
import org.json.JSONObject

data class RegulationRuleset(
    val id: String,
    val nameFr: String,
    val shortName: String,
    val descriptionFr: String,
    val formatFamily: String, // "VGC / BSS" or "Smogon" or "Personnalisé"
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
    val bannedSpecies: Set<String> = emptySet(),
    val bannedItems: Set<String> = emptySet(),
    val bannedMoves: Set<String> = emptySet(),
    val isCustom: Boolean = false,
    val game: String = "Écarlate / Violet",
    val version: String = Catalog.VERSION,
    val effectiveFrom: String? = null, val effectiveUntil: String? = null,
    val minTeam: Int = if (isDoubles) 4 else if (id=="bss_solo") 3 else 6,
    val maxTeam: Int = 6, val picked: Int = if (isDoubles) 4 else if (id=="bss_solo") 3 else 6,
    val bannedAbilities: Set<String> = emptySet(),
    val allowedSpecies: Set<String>? = null, val allowedItems: Set<String>? = null,
    val allowedMoves: Set<String>? = null, val allowedAbilities: Set<String>? = null,
    val champions: Boolean = false
) {
    fun toJsonString(): String {
        val obj = JSONObject()
        obj.put("id", id)
        obj.put("nameFr", nameFr)
        obj.put("shortName", shortName)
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
        obj.put("bannedSpecies", JSONArray(bannedSpecies.toList()))
        obj.put("bannedItems", JSONArray(bannedItems.toList()))
        obj.put("bannedMoves", JSONArray(bannedMoves.toList()))
        obj.put("bannedAbilities",JSONArray(bannedAbilities.toList()))
        listOf("allowedSpecies" to allowedSpecies,"allowedItems" to allowedItems,
            "allowedMoves" to allowedMoves,"allowedAbilities" to allowedAbilities).forEach { (k,v) ->
            v?.let { obj.put(k,JSONArray(it.toList())) }
        }
        obj.put("minTeam",minTeam); obj.put("maxTeam",maxTeam); obj.put("picked",picked)
        return obj.toString(2)
    }

    companion object {
        fun fromJsonString(json: String, fallback: RegulationRuleset): RegulationRuleset? {
            return try {
                val obj = JSONObject(json)
                fun readSet(key: String): Set<String> {
                    val arr = obj.optJSONArray(key) ?: return emptySet()
                    return (0 until arr.length()).mapNotNull { arr.optString(it).takeIf(String::isNotBlank) }.toSet()
                }
                RegulationRuleset(
                    id = "custom",
                    nameFr = obj.optString("nameFr", fallback.nameFr),
                    shortName = obj.optString("shortName", "Custom"),
                    descriptionFr = "Réglementation personnalisée importée via JSON.",
                    formatFamily = "Personnalisé",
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
                    bannedSpecies = readSet("bannedSpecies"),
                    bannedItems = readSet("bannedItems"),
                    bannedMoves = readSet("bannedMoves"),
                    bannedAbilities = readSet("bannedAbilities"),
                    allowedSpecies = if(obj.has("allowedSpecies")) readSet("allowedSpecies") else null,
                    allowedItems = if(obj.has("allowedItems")) readSet("allowedItems") else null,
                    allowedMoves = if(obj.has("allowedMoves")) readSet("allowedMoves") else null,
                    allowedAbilities = if(obj.has("allowedAbilities")) readSet("allowedAbilities") else null,
                    minTeam = obj.optInt("minTeam",1).coerceIn(1,6),
                    maxTeam = obj.optInt("maxTeam",6).coerceIn(1,6),
                    picked = obj.optInt("picked",4).coerceIn(1,6),
                    isCustom = true
                )
            } catch (_: Exception) {
                null
            }
        }
    }
}

object RegulationsCatalog {
    const val DEFAULT_REGULATION_ID = "vgc_reg_i"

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
        requireGen9Dex = true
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
        requireGen9Dex = true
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
        requireGen9Dex = true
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
        requireGen9Dex = true
    )

    val MEGA_NATIONAL = RegulationRuleset(
        id = "mega_national", game="National",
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
        bannedAbilities=setOf("Arena Trap","Moody","Shadow Tag","Sand Veil","Snow Cloak"),
        bannedItems=setOf("King's Rock","Razor Fang"),
        bannedMoves=setOf("Baton Pass","Last Respects","Shed Tail","Tera Blast"),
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
        bannedAbilities=SMOGON_OU.bannedAbilities,bannedItems=SMOGON_OU.bannedItems,bannedMoves=SMOGON_OU.bannedMoves,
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
        id = "smogon_ubers",bannedAbilities=setOf("Moody"),bannedItems=setOf("King's Rock","Razor Fang"),
        bannedMoves=setOf("Baton Pass","Last Respects"),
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
        id = "smogon_natdex", game="National Dex",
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
        descriptionFr = "Règles sur mesure : quota de Restreints, Méga ON/OFF, Téra ON/OFF, banlist JSON.",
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

    val CHAMPIONS_DUO = RegulationRuleset(
        "champions_md_duo","Pokémon Champions • M-D Duo","M-D Duo",
        "Référence Showdown M-D, 6 → 4, 66 points. Saison officielle en cours non vérifiée.",
        "Champions",true,50, allowMega=true, allowTera=false, requireGen9Dex=false,
        game="Pokémon Champions", minTeam=6, picked=4, champions=true)
    val CHAMPIONS_SOLO = CHAMPIONS_DUO.copy(id="champions_md_solo", nameFr="Pokémon Champions • M-D Solo",
        shortName="M-D Solo",isDoubles=false,picked=3,descriptionFr=CHAMPIONS_DUO.descriptionFr.replace("→ 4","→ 3"))
    val ALL_PRESETS: List<RegulationRuleset> = listOf(
        CHAMPIONS_DUO, CHAMPIONS_SOLO,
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
        return ALL_PRESETS.firstOrNull { it.id == id } ?: VGC_REG_I
    }

    val MEGA_STONES: Set<String> = setOf(
        "salamencite", "kangaskhanite", "charizardite-y", "charizardite-x", "gengarite",
        "metagrossite", "mawilite", "lucarionite", "scizorite", "swampertite", "blazikenite",
        "lopunnite", "tyranitarite", "gardevoirite", "venusaurite", "blastoisinite", "garchompite"
    )
}
