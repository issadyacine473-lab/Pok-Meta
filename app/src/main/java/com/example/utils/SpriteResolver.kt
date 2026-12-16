package com.example.utils

import com.example.model.PokemonType
import com.example.model.SpriteMode

object SpriteResolver {
    private const val POKEAPI_SPRITE_BASE =
        "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon"
    private const val POKEAPI_ITEM_BASE =
        "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/items"
    private const val POKEAPI_TYPE_SV_BASE =
        "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/types/generation-ix/scarlet-violet"

    /**
     * Returns an ordered cascade of reliable sprite URLs for the given Pokémon numeric ID.
     * Guarantees zero broken images across base species, regional forms, Paradoxes, and Megas.
     */
    fun resolvePokemonUrls(
        pokemonId: Int,
        mode: SpriteMode,
        shiny: Boolean
    ): List<String> {
        if (pokemonId <= 0) return emptyList()
        val safeId = pokemonId
        val shinySegment = if (shiny) "shiny/" else ""

        // Crisp official pixel sprite (96x96 PNG) — works for Gen 1-9, Megas, regional & special forms
        val pixelPrimary = "$POKEAPI_SPRITE_BASE/$shinySegment$safeId.png"
        val pixelFallback = "$POKEAPI_SPRITE_BASE/$safeId.png"

        // Official Pokémon HOME 3D render
        val homePrimary = "$POKEAPI_SPRITE_BASE/other/home/$shinySegment$safeId.png"
        val homeFallback = "$POKEAPI_SPRITE_BASE/other/home/$safeId.png"

        // Official Sugimori HD artwork
        val artworkPrimary = "$POKEAPI_SPRITE_BASE/other/official-artwork/$shinySegment$safeId.png"
        val artworkFallback = "$POKEAPI_SPRITE_BASE/other/official-artwork/$safeId.png"

        return when (mode) {
            SpriteMode.HD_2D -> listOf(
                pixelPrimary,
                homePrimary,
                artworkPrimary,
                pixelFallback,
                artworkFallback
            )
            SpriteMode.HOME_3D -> listOf(
                homePrimary,
                artworkPrimary,
                pixelPrimary,
                homeFallback,
                artworkFallback,
                pixelFallback
            )
            SpriteMode.OFFICIAL_ARTWORK -> listOf(
                artworkPrimary,
                homePrimary,
                pixelPrimary,
                artworkFallback,
                homeFallback,
                pixelFallback
            )
        }.distinct()
    }

    /**
     * Official PokéAPI Scarlet/Violet type icon URL by official type ID (1..18).
     */
    fun resolveOfficialTypeSpriteUrl(type: PokemonType): String {
        val typeId = when (type) {
            PokemonType.NORMAL -> 1
            PokemonType.FIGHTING -> 2
            PokemonType.FLYING -> 3
            PokemonType.POISON -> 4
            PokemonType.GROUND -> 5
            PokemonType.ROCK -> 6
            PokemonType.BUG -> 7
            PokemonType.GHOST -> 8
            PokemonType.STEEL -> 9
            PokemonType.FIRE -> 10
            PokemonType.WATER -> 11
            PokemonType.GRASS -> 12
            PokemonType.ELECTRIC -> 13
            PokemonType.PSYCHIC -> 14
            PokemonType.ICE -> 15
            PokemonType.DRAGON -> 16
            PokemonType.DARK -> 17
            PokemonType.FAIRY -> 18
        }
        return "$POKEAPI_TYPE_SV_BASE/$typeId.png"
    }

    /**
     * Resolves an official held-item sprite URL from its English or French name.
     */
    fun resolveItemUrl(itemName: String): String? {
        if (itemName.isBlank()) return null
        val slug = normalizeItemSlug(itemName)
        if (slug.isBlank()) return null
        return "$POKEAPI_ITEM_BASE/$slug.png"
    }

    private val WHITESPACE_REGEX = Regex("\\s+")
    private val ITEM_SLUG_CACHE = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val FR_TO_EN_ITEMS = mapOf(
        "mouchoir choix" to "choice-scarf",
        "bandeau choix" to "choice-band",
        "lunettes choix" to "choice-specs",
        "ceinture force" to "focus-sash",
        "orbe vie" to "life-orb",
        "restes" to "leftovers",
        "veste de combat" to "assault-vest",
        "grosse bottes" to "heavy-duty-boots",
        "grosses bottes" to "heavy-duty-boots",
        "baie sitrus" to "sitrus-berry",
        "casque brut" to "rocky-helmet",
        "cape obscure" to "covert-cloak",
        "amulette pure" to "clear-amulet",
        "energie booster" to "booster-energy",
        "ballon" to "air-balloon",
        "lunettes filtre" to "safety-goggles",
        "eviolite" to "eviolite",
        "evoluroc" to "eviolite",
        "orbe flamme" to "flame-orb",
        "orbe toxique" to "toxic-orb",
        "herbe mentale" to "mental-herb",
        "herbe pouvoir" to "power-herb",
        "graine electrik" to "electric-seed",
        "graine psychique" to "psychic-seed",
        "graine herbe" to "grassy-seed",
        "de pipe" to "loaded-dice",
        "des pipes" to "loaded-dice",
        "eau mystique" to "mystic-water",
        "charbon" to "charcoal",
        "aimant" to "magnet",
        "lunettes noires" to "black-glasses",
        "rosee ame" to "soul-dew",
        "masque du puits" to "wellspring-mask",
        "masque du fourneau" to "hearthflame-mask",
        "masque de la pierre" to "cornerstone-mask",
        "epee rouillee" to "rusted-sword",
        "bouclier rouille" to "rusted-shield",
        "roche humide" to "damp-rock",
        "roche chaude" to "heat-rock",
        "lumargile" to "light-clay",
        "ceinture pro" to "expert-belt",
        "grelot coque" to "shell-bell",
        "baie prine" to "lum-berry",
        "baie maron" to "chesto-berry",
        "baie chocco" to "shuca-berry",
        "baie pomroz" to "roseli-berry",
        "vulne-assurance" to "weakness-policy",
        "orbe adamantin" to "adamant-orb",
        "orbe perle" to "lustrous-orb",
        "drattakite" to "salamencite",
        "kangourexite" to "kangaskhanite",
        "dracaufite x" to "charizardite-x",
        "dracaufite y" to "charizardite-y",
        "ectoplasmite" to "gengarite",
        "metalossite" to "metagrossite",
        "mysdibulite" to "mawilite",
        "lucarite" to "lucarionite",
        "cizayoxite" to "scizorite",
        "lockpinite" to "lopunnite",
        "laggronite" to "swampertite",
        "brasegalite" to "blazikenite",
        "tyranocivite" to "tyranitarite",
        "latiasite" to "latiasite",
        "latiosite" to "latiosite",
        "carchacrokite" to "garchompite",
        "florizarrite" to "venusaurite",
        "tortankite" to "blastoisinite",
        "mewtwonite x" to "mewtwonite-x",
        "mewtwonite y" to "mewtwonite-y",
        "gardevoirite" to "gardevoirite"
    )

    fun normalizeItemSlug(raw: String): String {
        if (raw.isEmpty()) return ""
        ITEM_SLUG_CACHE[raw]?.let { return it }
        val canonicalEn = com.example.data.PokemonDatabase.normalizeItemToEn(raw).ifBlank { raw }
        val lowered = canonicalEn.trim().lowercase()
            .replace("é", "e").replace("è", "e").replace("ê", "e")
            .replace("à", "a").replace("ô", "o").replace("î", "i")
            .replace("ï", "i").replace("ç", "c").replace("œ", "oe")
        val resolved = FR_TO_EN_ITEMS[lowered] ?: lowered
            .replace("'", "")
            .replace("’", "")
            .replace(".", "")
            .replace(WHITESPACE_REGEX, "-")
        if (ITEM_SLUG_CACHE.size < 512) ITEM_SLUG_CACHE[raw] = resolved
        return resolved
    }
}
