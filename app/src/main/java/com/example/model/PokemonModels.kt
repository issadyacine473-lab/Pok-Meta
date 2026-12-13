package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.*
import java.util.UUID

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
    val priority: Int = 0,
    val isPivot: Boolean = false,
    val isHazard: Boolean = false,
    val isHazardControl: Boolean = false,
    val isSpeedControl: Boolean = false,
    val isSetup: Boolean = false,
    val isRecovery: Boolean = false,
    val isProtect: Boolean = false,
    val accuracy: Int? = null, val pp: Int? = null, val target: String = "",
    val contact: Boolean = false, val hits: String = "", val effect: String = "",
    val generation: Int = 0, val variablePower: Boolean = false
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

    companion object {
        val PERFECT_IVS = StatSpread(31, 31, 31, 31, 31, 31)
        val ZERO_EVS = StatSpread(0, 0, 0, 0, 0, 0)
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
    val baseSpeciesKey: String = slug,
    val inGen9Dex: Boolean = true,
    val megaForm: MegaFormInfo? = null,
    val isFromRemoteApi: Boolean = false,
    val dexNumber: Int = id,
    val generation: Int = 0,
    val catalogKey: String = "",
    val requiredItem: String = "",
    val battleOnly: Boolean = false
)

data class PokedexIndexEntry(
    val id: Int,
    val slug: String,
    val nameEn: String,
    val nameFr: String,
    val types: List<PokemonType> = emptyList(),
    val category: SpeciesCategory = SpeciesCategory.NORMAL,
    val inGen9Dex: Boolean = true,
    val isEmbedded: Boolean = false
)

data class TeamMember(
    val uid: String = UUID.randomUUID().toString(),
    val species: PokemonSpecies,
    val item: String = "",
    val ability: String = species.abilities.firstOrNull().orEmpty(),
    val level: Int = 50,
    val teraType: PokemonType = species.types.firstOrNull() ?: PokemonType.NORMAL,
    val nature: Nature = Nature.TIMID,
    val evs: StatSpread = StatSpread(0, 0, 0, 252, 4, 252),
    val ivs: StatSpread = StatSpread.PERFECT_IVS,
    val moves: List<String> = species.notableMoves.take(4),
    val simulateTera: Boolean = false,
    val simulateMega: Boolean = false,
    val nickname: String = "",
    val gender: String = "",
    val shiny: Boolean = false,
    val points: StatSpread = StatSpread(),
    val locked: Boolean = false,
    val lockItem: Boolean = false,
    val lockMoves: Boolean = false
) {
    val selectedMega: MegaFormInfo?
        get() = if (species.catalogKey.isEmpty()) species.megaForm else com.example.data.Catalog.mega(species,item)
    val activeTypes: List<PokemonType>
        get() = when {
            simulateTera -> listOf(teraType)
            simulateMega && selectedMega != null -> requireNotNull(selectedMega).types
            else -> species.types
        }

    val activeAbility: String
        get() = if (simulateMega && selectedMega != null) requireNotNull(selectedMega).ability else ability

    val activeBaseStats: BaseStats
        get() = if (simulateMega && selectedMega != null) requireNotNull(selectedMega).baseStats else species.baseStats

    val activeSpriteId: Int
        get() = if (simulateMega && selectedMega != null) requireNotNull(selectedMega).megaId else species.id

    val activeSlug: String
        get() = if (simulateMega && selectedMega != null) requireNotNull(selectedMega).megaSlug else species.slug
}

data class SavedTeam(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val regulationId: String,
    val archetypeTag: String = "Custom",
    val members: List<TeamMember>,
    val modifiedAt: Long = System.currentTimeMillis(),
    val customRules: String? = null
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
    AI_COACH("Audit IA")
}

enum class WeatherCondition(val labelFr: String) {
    NONE("Aucun"),
    SUN("Soleil"),
    RAIN("Pluie"),
    SAND("Sable"),
    SNOW("Neige")
}

fun StatSpread.values() = listOf(hp, atk, def, spa, spd, spe)
fun List<Int>.spread(): StatSpread {
    require(size == 6)
    return StatSpread(get(0), get(1), get(2), get(3), get(4), get(5))
}
