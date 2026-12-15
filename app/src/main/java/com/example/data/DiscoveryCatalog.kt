package com.example.data

import com.example.model.SavedTeam
import com.example.model.TeamMember

/** Playable starting points built from the same local sets as the analysis engine. */
object DiscoveryCatalog {
    private val bySlug by lazy { MetaDataset.ALL_META_ENTRIES.associateBy { it.slug } }
    private fun model(id: String, name: String, roster: String): SavedTeam {
        val members = roster.split(' ').map { slug ->
            val set = bySlug.getValue(slug)
            val species = requireNotNull(PokemonDatabase.findBySlug(slug))
            TeamMember(
                uid = "model-$id-$slug", species = species, item = set.item, ability = set.ability,
                teraType = set.teraType, nature = set.nature, evs = set.evs, moves = set.moves
            )
        }
        return SavedTeam("preset_$id", name, "vgc_reg_i", name, members, lastModifiedEpochMs = 0)
    }

    val extra by lazy {
        listOf(
            model("sun", "Soleil", "groudon flutter-mane chi-yu whimsicott incineroar raging-bolt"),
            model("rain", "Pluie", "kyogre archaludon urshifu-rapid-strike tornadus landorus amoonguss"),
            model("trick_room", "Distorsion", "calyrex-ice indeedee-f ursaluna-bloodmoon torkoal iron-hands amoonguss"),
            model("rush", "Hyper Offense", "miraidon chien-pao flutter-mane chi-yu tornadus dragonite"),
            model("balance", "Balance", "incineroar latias rillaboom terapagos urshifu-rapid-strike amoonguss")
        )
    }
}

fun SavedTeam.styleLabel(): String {
    val moves = members.flatMap { it.moves }.map { PokemonDatabase.normalizeKey(it) }
    val abilities = members.map { it.ability }
    return when {
        archetypeTag == "ANTI-META" -> "Anti-méta"
        members.any { it.simulateMega && it.activeMegaForm != null } -> "Méga-Évolution"
        "Drizzle" in abilities -> "Pluie"
        "trickroom" in moves -> "Distorsion"
        "Drought" in abilities || "Orichalcum Pulse" in abilities -> "Soleil"
        else -> {
            val styles = members.mapNotNull { m ->
                MetaDataset.ALL_META_ENTRIES.firstOrNull { it.slug == m.species.slug }?.archetype
            }
            styles.groupingBy { it }.eachCount().maxByOrNull { it.value }?.takeIf { it.value >= 2 }?.key?.labelFr
                ?: if (archetypeTag == "META") "Méta" else "Libre"
        }
    }
}
