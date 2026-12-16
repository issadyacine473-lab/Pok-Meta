package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.*
import java.util.UUID

/**
 * Canonical Species Key resolver used for Species Clause and form grouping.
 * Never truncates hyphenated canonical species names (e.g., Iron Hands, Iron Bundle,
 * Iron Valiant, Flutter Mane, Chien-Pao, Ho-Oh, Porygon-Z, Mr. Mime, Tapu Koko).
 */
object CanonicalSpeciesKey {
    private val HYPHENATED_CANONICAL_SPECIES: Set<String> = setOf(
        // Paradox Future (Iron ...)
        "iron-treads", "iron-bundle", "iron-hands", "iron-jugulis", "iron-moth",
        "iron-thorns", "iron-valiant", "iron-leaves", "iron-boulder", "iron-crown",
        // Paradox Past
        "great-tusk", "scream-tail", "brute-bonnet", "flutter-mane", "slither-wing",
        "sandy-shocks", "roaring-moon", "walking-wake", "gouging-fire", "raging-bolt",
        // Treasures of Ruin
        "wo-chien", "chien-pao", "ting-lu", "chi-yu",
        // Island Guardians
        "tapu-koko", "tapu-lele", "tapu-bulu", "tapu-fini",
        // Other hyphenated base species
        "ho-oh", "porygon-z", "mr-mime", "mr-rime", "mime-jr", "type-null",
        "jangmo-o", "hakamo-o", "kommo-o", "nidoran-f", "nidoran-m"
    )

    private val FORM_SUFFIXES: List<String> = listOf(
        "-mega-x", "-mega-y", "-mega-z", "-mega", "-primal", "-gmax", "-eternamax",
        "-alola", "-galar", "-hisui", "-paldea-combat-breed", "-paldea-blaze-breed",
        "-paldea-aqua-breed", "-paldea",
        "-therian", "-incarnate", "-origin", "-altered", "-crowned", "-hero",
        "-rapid-strike", "-single-strike",
        "-ice-rider", "-shadow-rider", "-ice", "-shadow",
        "-wellspring-mask", "-hearthflame-mask", "-cornerstone-mask", "-teal-mask",
        "-wellspring", "-hearthflame", "-cornerstone", "-teal",
        "-wash", "-heat", "-mow", "-frost", "-fan",
        "-bloodmoon", "-dusk-mane", "-dawn-wings", "-ultra", "-dusk", "-dawn", "-midnight", "-midday",
        "-white", "-black", "-sky", "-land", "-attack", "-defense", "-speed", "-normal",
        "-unbound", "-confined", "-resolute", "-ordinary", "-pirouette", "-aria",
        "-school", "-solo", "-busted", "-disguised", "-complete", "-50", "-10",
        "-sensu", "-pom-pom", "-pau", "-baile", "-crowned-sword", "-crowned-shield",
        "-male", "-female", "-f", "-m",
        "-droopy", "-stretchy", "-curly", "-three-segment", "-two-segment",
        "-family-of-three", "-family-of-four", "-roaming", "-chest",
        "-low-key", "-amped", "-hangry", "-full-belly", "-noice", "-ice-face",
        "-zen", "-standard", "-blade", "-shield", "-active", "-neutral",
        "-sunshine", "-overcast", "-east", "-west", "-sandy", "-trash", "-plant",
        "-blue-striped", "-white-striped", "-red-striped", "-small", "-large", "-super", "-average",
        "-artisan", "-unremarkable", "-masterpiece", "-counterfeit", "-antique", "-phony",
        "-terastal", "-stellar"
    )

    fun derive(slug: String, explicitSpeciesName: String? = null): String {
        val cleaned = (explicitSpeciesName?.takeIf { it.isNotBlank() } ?: slug)
            .trim()
            .lowercase()
            .replace(" ", "-")
            .replace(".", "")
            .replace("'", "")

        if (cleaned in HYPHENATED_CANONICAL_SPECIES) return cleaned

        // Check if slug starts with a known hyphenated species followed by a form suffix
        for (canonical in HYPHENATED_CANONICAL_SPECIES) {
            if (cleaned == canonical || cleaned.startsWith("$canonical-")) {
                return canonical
            }
        }

        // Strip known form suffixes iteratively
        var current = cleaned
        var changed = true
        while (changed) {
            changed = false
            for (suffix in FORM_SUFFIXES) {
                if (current.endsWith(suffix) && current.length > suffix.length + 1) {
                    val candidate = current.removeSuffix(suffix)
                    if (candidate.isNotBlank()) {
                        current = candidate
                        changed = true
                        break
                    }
                }
            }
        }
        return current
    }

    fun inferGeneration(pokedexId: Int, slug: String = ""): Int {
        val s = slug.lowercase()
        return when {
            s.contains("-paldea") || s.contains("-bloodmoon") || s.contains("ogerpon") || s.contains("terapagos") -> 9
            s.contains("-hisui") || s.contains("-galar") || s.contains("-crowned") || s.contains("calyrex") || s.contains("urshifu") -> 8
            s.contains("-alola") -> 7
            s.contains("-mega") || s.contains("-primal") -> 6
            pokedexId in 1..151 -> 1
            pokedexId in 152..251 -> 2
            pokedexId in 252..386 -> 3
            pokedexId in 387..493 -> 4
            pokedexId in 494..649 -> 5
            pokedexId in 650..721 -> 6
            pokedexId in 722..809 -> 7
            pokedexId in 810..905 -> 8
            pokedexId in 906..1025 -> 9
            else -> 9
        }
    }
}

enum class PokemonType(
    val id: String,
    val nameEn: String,
    val nameFr: String,
    val shortFr: String,
    val color: Color
) {
    NORMAL("normal", "Normal", "Normal", "NOR", TypeNormal),
    FIRE("fire", "Fire", "Feu", "FEU", TypeFire),
    WATER("water", "Water", "Eau", "EAU", TypeWater),
    ELECTRIC("electric", "Electric", "Électrik", "ÉLE", TypeElectric),
    GRASS("grass", "Grass", "Plante", "PLA", TypeGrass),
    ICE("ice", "Ice", "Glace", "GLA", TypeIce),
    FIGHTING("fighting", "Fighting", "Combat", "COM", TypeFighting),
    POISON("poison", "Poison", "Poison", "POI", TypePoison),
    GROUND("ground", "Ground", "Sol", "SOL", TypeGround),
    FLYING("flying", "Flying", "Vol", "VOL", TypeFlying),
    PSYCHIC("psychic", "Psychic", "Psy", "PSY", TypePsychic),
    BUG("bug", "Bug", "Insecte", "INS", TypeBug),
    ROCK("rock", "Rock", "Roche", "ROC", TypeRock),
    GHOST("ghost", "Ghost", "Spectre", "SPE", TypeGhost),
    DRAGON("dragon", "Dragon", "Dragon", "DRA", TypeDragon),
    DARK("dark", "Dark", "Ténèbres", "TÉN", TypeDark),
    STEEL("steel", "Steel", "Acier", "ACI", TypeSteel),
    FAIRY("fairy", "Fairy", "Fée", "FÉE", TypeFairy);

    companion object {
        fun fromString(raw: String): PokemonType? {
            val cleaned = raw.trim().lowercase()
                .replace("é", "e").replace("è", "e").replace("ê", "e")
            return entries.firstOrNull {
                it.id == cleaned ||
                    it.nameEn.lowercase() == cleaned ||
                    it.nameFr.lowercase().replace("é", "e").replace("è", "e") == cleaned
            }
        }
    }
}

enum class MoveCategory(val labelFr: String, val shortFr: String) {
    PHYSICAL("Physique", "PHY"),
    SPECIAL("Spéciale", "SPÉ"),
    STATUS("Statut", "STA")
}

data class MoveData(
    val id: String,
    val nameEn: String,
    val nameFr: String,
    val type: PokemonType,
    val category: MoveCategory,
    val power: Int = 0,
    val accuracy: Int = 100, // 0 = never misses
    val pp: Int = 15,
    val priority: Int = 0,
    val isPivot: Boolean = false,
    val isHazard: Boolean = false,
    val isHazardControl: Boolean = false,
    val isSpeedControl: Boolean = false,
    val isSetup: Boolean = false,
    val isRecovery: Boolean = false,
    val isProtect: Boolean = false,
    val isSpread: Boolean = false,
    val isContact: Boolean = false,
    val isSound: Boolean = false,
    val isPunch: Boolean = false,
    val isMultiHit: Boolean = false,
    val minHits: Int = 1,
    val maxHits: Int = 1,
    val alwaysCrits: Boolean = false,
    val usesDefenseAsAttack: Boolean = false,
    val usesTargetAttack: Boolean = false,
    val targetsPhysicalDefense: Boolean = false,
    val isWeatherDependent: Boolean = false,
    val isWeightDependent: Boolean = false,
    val isHpScaled: Boolean = false
)

enum class StatKey(val labelFr: String, val showdownCode: String) {
    HP("PV", "HP"),
    ATK("Atk", "Atk"),
    DEF("Déf", "Def"),
    SPA("Atk Spé", "SpA"),
    SPD("Déf Spé", "SpD"),
    SPE("Vit", "Spe")
}

enum class Nature(
    val nameEn: String,
    val nameFr: String,
    val plus: StatKey?,
    val minus: StatKey?
) {
    HARDY("Hardy", "Hardi", null, null),
    LONELY("Lonely", "Solo", StatKey.ATK, StatKey.DEF),
    BRAVE("Brave", "Brave", StatKey.ATK, StatKey.SPE),
    ADAMANT("Adamant", "Rigide", StatKey.ATK, StatKey.SPA),
    NAUGHTY("Naughty", "Mauvais", StatKey.ATK, StatKey.SPD),
    BOLD("Bold", "Assuré", StatKey.DEF, StatKey.ATK),
    DOCILE("Docile", "Docile", null, null),
    RELAXED("Relaxed", "Relax", StatKey.DEF, StatKey.SPE),
    IMPISH("Impish", "Malin", StatKey.DEF, StatKey.SPA),
    LAX("Lax", "Lâche", StatKey.DEF, StatKey.SPD),
    TIMID("Timid", "Timide", StatKey.SPE, StatKey.ATK),
    HASTY("Hasty", "Pressé", StatKey.SPE, StatKey.DEF),
    SERIOUS("Serious", "Sérieux", null, null),
    JOLLY("Jolly", "Jovial", StatKey.SPE, StatKey.SPA),
    NAIVE("Naive", "Naïf", StatKey.SPE, StatKey.SPD),
    MODEST("Modest", "Modeste", StatKey.SPA, StatKey.ATK),
    MILD("Mild", "Doux", StatKey.SPA, StatKey.DEF),
    QUIET("Quiet", "Discret", StatKey.SPA, StatKey.SPE),
    BASHFUL("Bashful", "Pudique", null, null),
    RASH("Rash", "Foufou", StatKey.SPA, StatKey.SPD),
    CALM("Calm", "Calme", StatKey.SPD, StatKey.ATK),
    GENTLE("Gentle", "Gentil", StatKey.SPD, StatKey.DEF),
    SASSY("Sassy", "Malpoli", StatKey.SPD, StatKey.SPE),
    CAREFUL("Careful", "Prudent", StatKey.SPD, StatKey.SPA),
    QUIRKY("Quirky", "Bizarre", null, null);

    fun multiplierFor(stat: StatKey): Double = when {
        plus == stat && minus != stat -> 1.1
        minus == stat && plus != stat -> 0.9
        else -> 1.0
    }

    companion object {
        fun fromString(raw: String): Nature {
            val cleaned = raw.trim().lowercase().replace("é", "e").replace("â", "a")
            return entries.firstOrNull {
                it.nameEn.lowercase() == cleaned ||
                    it.nameFr.lowercase().replace("é", "e").replace("â", "a") == cleaned
            } ?: SERIOUS
        }
    }
}

data class BaseStats(
    val hp: Int,
    val atk: Int,
    val def: Int,
    val spa: Int,
    val spd: Int,
    val spe: Int
) {
    val bst: Int get() = hp + atk + def + spa + spd + spe
}

data class StatSpread(
    val hp: Int = 0,
    val atk: Int = 0,
    val def: Int = 0,
    val spa: Int = 0,
    val spd: Int = 0,
    val spe: Int = 0
) {
    val total: Int get() = hp + atk + def + spa + spd + spe

    fun valuesList(): List<Int> = listOf(hp, atk, def, spa, spd, spe)

    fun toChampionsSp(): StatSpread {
        // Official Pokémon Champions SP equivalents: Lv.50 252 EVs = +32 SP, 4 EVs = +1 SP, budget max 66 SP
        fun evToSp(ev: Int): Int = if (ev <= 0) 0 else ((ev + 4) / 8).coerceIn(0, 32)
        val raw = listOf(evToSp(hp), evToSp(atk), evToSp(def), evToSp(spa), evToSp(spd), evToSp(spe))
        var budget = 66
        val capped = raw.map { v ->
            val take = v.coerceIn(0, 32).coerceAtMost(budget)
            budget -= take
            take
        }
        return StatSpread(capped[0], capped[1], capped[2], capped[3], capped[4], capped[5])
    }

    fun toEvSpread(): StatSpread {
        // Inverse of Champions SP -> legal EVs (multiple of 4, <= 252 per stat, <= 508 total)
        fun spToRawEv(sp: Int): Int = if (sp <= 0) 0 else ((sp - 1) * 8 + 4).coerceIn(0, 252)
        val raw = listOf(spToRawEv(hp), spToRawEv(atk), spToRawEv(def), spToRawEv(spa), spToRawEv(spd), spToRawEv(spe))
        val out = IntArray(6)
        var budget = 508
        for (idx in raw.indices.sortedByDescending { raw[it] }) {
            val take = raw[idx].coerceAtMost(budget)
            val rounded = (take / 4) * 4
            out[idx] = rounded
            budget -= rounded
        }
        return StatSpread(out[0], out[1], out[2], out[3], out[4], out[5])
    }

    companion object {
        val PERFECT_IVS = StatSpread(31, 31, 31, 31, 31, 31)
        val ZERO_EVS = StatSpread(0, 0, 0, 0, 0, 0)
        val ZERO_SP = StatSpread(0, 0, 0, 0, 0, 0)
    }
}

enum class SpeciesCategory {
    NORMAL,
    SUB_LEGENDARY,
    PARADOX,
    RESTRICTED,
    MYTHICAL,
    MEGA
}

data class MegaFormInfo(
    val megaSlug: String,
    val megaId: Int,
    val nameFr: String,
    val nameEn: String,
    val megaStone: String,
    val types: List<PokemonType>,
    val baseStats: BaseStats,
    val ability: String
)

data class PokemonSpecies(
    val id: Int,
    val slug: String,
    val showdownName: String,
    val nameEn: String,
    val nameFr: String,
    val types: List<PokemonType>,
    val baseStats: BaseStats,
    val abilities: List<String>,
    val notableMoves: List<String> = emptyList(),
    val category: SpeciesCategory = SpeciesCategory.NORMAL,
    val baseSpeciesKey: String = CanonicalSpeciesKey.derive(slug),
    val inGen9Dex: Boolean = true,
    val megaForm: MegaFormInfo? = null,
    val megaForms: List<MegaFormInfo> = listOfNotNull(megaForm),
    val isFromRemoteApi: Boolean = false,
    val learnset: Set<String> = emptySet(),
    val isLearnsetComplete: Boolean = false,
    val isDataComplete: Boolean = true,
    val generation: Int = CanonicalSpeciesKey.inferGeneration(id, slug),
    val weightKg: Double = 60.0
) {
    @Transient
    private var cachedLearnableKeys: Set<String>? = null

    /**
     * All known legal moves for this species (normalized keys).
     * Combines full PokéAPI learnset when loaded with verified embedded notableMoves.
     */
    fun knownLearnableMoveKeys(): Set<String> {
        cachedLearnableKeys?.let { return it }
        val combined = HashSet<String>(learnset.size + notableMoves.size)
        learnset.forEach { combined.add(normalizeMoveKey(it)) }
        notableMoves.forEach { combined.add(normalizeMoveKey(it)) }
        cachedLearnableKeys = combined
        return combined
    }

    fun canLearnMove(moveNameOrId: String): Boolean? {
        val key = normalizeMoveKey(moveNameOrId)
        val known = knownLearnableMoveKeys()
        if (key in known) return true
        // If we have a complete learnset or curated embedded species movepool, we can confidently say false;
        // if remote species failed to load learnset, return null (unknown/incomplete)
        return if (isLearnsetComplete || (!isFromRemoteApi && notableMoves.isNotEmpty())) false else null
    }

    companion object {
        private fun normalizeMoveKey(s: String): String {
            val sb = StringBuilder(s.length)
            for (ch in s) {
                when (val c = ch.lowercaseChar()) {
                    in 'a'..'z', in '0'..'9' -> sb.append(c)
                    'é', 'è', 'ê', 'ë' -> sb.append('e')
                    'à', 'â', 'ä' -> sb.append('a')
                    'î', 'ï' -> sb.append('i')
                    'ô', 'ö' -> sb.append('o')
                    'û', 'ù', 'ü' -> sb.append('u')
                    'ç' -> sb.append('c')
                    'œ' -> sb.append("oe")
                }
            }
            return sb.toString()
        }
    }
}

data class PokedexIndexEntry(
    val id: Int,
    val slug: String,
    val nameEn: String,
    val nameFr: String,
    val types: List<PokemonType> = emptyList(),
    val abilities: List<String> = emptyList(),
    val category: SpeciesCategory = SpeciesCategory.NORMAL,
    val inGen9Dex: Boolean = true,
    val generation: Int = CanonicalSpeciesKey.inferGeneration(id, slug),
    val isEmbedded: Boolean = false
)

data class TeamMember(
    val uid: String = UUID.randomUUID().toString(),
    val species: PokemonSpecies,
    val nickname: String = "",
    val gender: String = "", // "M", "F", or ""
    val isShiny: Boolean = false,
    val item: String = "",
    val ability: String = species.abilities.firstOrNull().orEmpty(),
    val level: Int = 50,
    val teraType: PokemonType = species.types.firstOrNull() ?: PokemonType.NORMAL,
    val nature: Nature = Nature.TIMID,
    val evs: StatSpread = StatSpread(0, 0, 0, 252, 4, 252),
    val spSpread: StatSpread? = null, // Pokémon Champions SP (66 total, max 32/stat). Null = derive from evs
    val ivs: StatSpread = StatSpread.PERFECT_IVS,
    val moves: List<String> = species.notableMoves.take(4),
    val simulateTera: Boolean = false,
    val simulateMega: Boolean = false,
    val selectedMegaIndex: Int = 0,
    val isLocked: Boolean = false
) {
    val activeMegaForm: MegaFormInfo?
        get() = species.megaForms.getOrNull(selectedMegaIndex) ?: species.megaForm

    val effectiveSpSpread: StatSpread
        get() = spSpread ?: evs.toChampionsSp()

    val activeTypes: List<PokemonType>
        get() = when {
            simulateTera -> listOf(teraType)
            simulateMega && activeMegaForm != null -> activeMegaForm!!.types
            else -> species.types
        }

    val activeAbility: String
        get() = if (simulateMega && activeMegaForm != null) activeMegaForm!!.ability else ability

    val activeBaseStats: BaseStats
        get() = if (simulateMega && activeMegaForm != null) activeMegaForm!!.baseStats else species.baseStats

    val activeSpriteId: Int
        get() = if (simulateMega && activeMegaForm != null) activeMegaForm!!.megaId else species.id

    val activeSlug: String
        get() = if (simulateMega && activeMegaForm != null) activeMegaForm!!.megaSlug else species.slug
}

data class SavedTeam(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val regulationId: String,
    val archetypeTag: String = "Custom",
    val members: List<TeamMember>,
    val lastModifiedEpochMs: Long = System.currentTimeMillis(),
    val pinned: Boolean = false,
    val coverUid: String? = null,
    val savedScore: Int? = null,
    val customRules: com.example.data.RegulationRuleset? = null
) {
    val cover: TeamMember? get() = members.firstOrNull { it.uid == coverUid } ?: members.firstOrNull()
}

enum class Appearance(val title: String) { LIGHT("Clair"), DARK("Sombre"), SYSTEM("Système") }

enum class LogoStyle(val title: String) {
    ORIGINAL("Original"), LIME("Menthe"), SEPIA("Sépia")
}

enum class AppThemeId(
    val labelFr: String,
    val taglineFr: String,
    val isPro: Boolean
) {
    DEFAULT("Défaut", "Thème gratuit Clair / Sombre", false),
    EMERALD_PRO("Emerald Pro", "Terminal émeraude obsidienne", true),
    OBSIDIAN("Obsidian", "Noir absolu & platine", true),
    SAPPHIRE("Sapphire", "Stratégie bleu abysse", true),
    CRIMSON("Crimson", "Compétition cramoisi vif", true),
    AMETHYST("Amethyst", "IA & psychique améthyste", true),
    TITANIUM("Titanium", "Acier technique & teal", true),
    SOLAR("Solar", "Carbone chaud & or solaire", true)
}

data class DisplayOptions(
    val appearance: Appearance = Appearance.SYSTEM,
    val haptics: Boolean = true,
    val animations: Boolean = true,
    val defaultFormatId: String? = null,
    val logo: LogoStyle = LogoStyle.ORIGINAL,
    val proTheme: AppThemeId = AppThemeId.DEFAULT
)

enum class SpriteMode(val labelFr: String) {
    HD_2D("HD-2D"),
    HOME_3D("HOME 3D"),
    OFFICIAL_ARTWORK("Artwork")
}

enum class NavTab(val labelFr: String) {
    TEAM("Équipe"),
    AFFINITIES("Affinités"),
    SPEED("Speed Tiers"),
    THREATS("Menaces"),
    RECOMMENDATIONS("Conseils"),
    AI_COACH("Coach IA"),
    PROFILE("Profil")
}

enum class WeatherCondition(val labelFr: String) {
    NONE("Aucun"),
    SUN("Soleil"),
    RAIN("Pluie"),
    SAND("Sable"),
    SNOW("Neige")
}

enum class TerrainCondition(val labelFr: String) {
    NONE("Aucun"),
    ELECTRIC("Champ Électrifié"),
    GRASSY("Champ Herbu"),
    PSYCHIC("Champ Psychique"),
    MISTY("Champ Brumeux")
}

enum class StatusCondition(val labelFr: String) {
    NONE("Aucun"),
    BURN("Brûlure"),
    PARALYSIS("Paralysie"),
    POISON("Poison"),
    TOXIC("Empoisonnement grave"),
    SLEEP("Sommeil"),
    FROZEN("Gel")
}
