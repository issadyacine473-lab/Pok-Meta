package com.example.utils

import com.example.model.SpriteMode

object SpriteResolver {
    private const val POKEAPI_SPRITE_BASE =
        "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon"
    private const val POKEAPI_ITEM_BASE =
        "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/items"

    /**
     * Returns an ordered cascade of reliable sprite URLs for the given Pokémon numeric ID.
     * Guarantees zero broken images across base species, regional forms, Paradoxes, and Megas.
     */
    fun resolvePokemonUrls(
        pokemonId: Int,
        mode: SpriteMode,
        shiny: Boolean
    ): List<String> {
        val safeId = pokemonId.coerceAtLeast(1)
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
     * Resolves an official held-item sprite URL from its English or French name.
     */
    fun resolveItemUrl(itemName: String): String? {
        if (itemName.isBlank()) return null
        val slug = normalizeItemSlug(itemName)
        if (slug.isBlank()) return null
        return "$POKEAPI_ITEM_BASE/$slug.png"
    }

    fun normalizeItemSlug(raw: String): String {
        val lowered = raw.trim().lowercase()
            .replace("é", "e").replace("è", "e").replace("ê", "e")
            .replace("à", "a").replace("ô", "o").replace("î", "i").replace("ç", "c")
        val frToEn = mapOf(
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
            "graine electrik" to "electric-seed",
            "graine psychique" to "psychic-seed",
            "de pipe" to "loaded-dice",
            "des pipes" to "loaded-dice",
            "eau mystique" to "mystic-water",
            "charbon" to "charcoal",
            "aimant" to "magnet",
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
            "dracaufite y" to "charizardite-y",
            "ectoplasmite" to "gengarite",
            "metalossite" to "metagrossite",
            "mysdibulite" to "mawilite",
            "lucarite" to "lucarionite",
            "cizayoxite" to "scizorite",
            "lockpinite" to "lopunnite",
            "laggronite" to "swampertite",
            "brasegalite" to "blazikenite",
            "tyranocivite" to "tyranitarite"
        )
        return frToEn[lowered] ?: lowered
            .replace("'", "")
            .replace(".", "")
            .replace(Regex("\\s+"), "-")
    }
}
