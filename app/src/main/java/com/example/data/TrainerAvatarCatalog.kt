package com.example.data

import com.example.model.SpriteMode
import com.example.utils.SpriteResolver

data class TrainerAvatarOption(
    val id: String,
    val labelFr: String,
    val regionTag: String,
    val url: String
)

data class PokemonAvatarOption(
    val pokemonId: Int,
    val labelFr: String,
    val url: String
)

data class PokemonGifAvatarOption(
    val id: String,
    val labelFr: String,
    val url: String
)

data class BannerPresetOption(
    val id: String,
    val labelFr: String,
    val subtitleFr: String,
    val startArgb: Long,
    val endArgb: Long,
    val accentArgb: Long
)

data class BannerGifOption(
    val id: String,
    val labelFr: String,
    val tagFr: String,
    val url: String,
    val backdropStartArgb: Long,
    val backdropEndArgb: Long
)

/**
 * Curated official Pokémon Trainer sprites (Showdown official trainer sprite CDN),
 * competitive Pokémon sprites, animated GIF sprites, and Trainer profile banners.
 */
object TrainerAvatarCatalog {

    private const val TRAINER_SPRITE_BASE = "https://play.pokemonshowdown.com/sprites/trainers"
    private const val SHOWDOWN_ANI_BASE = "https://play.pokemonshowdown.com/sprites/ani"

    val TRAINERS: List<TrainerAvatarOption> = listOf(
        TrainerAvatarOption("cynthia", "Cynthia", "Sinnoh", "$TRAINER_SPRITE_BASE/cynthia.png"),
        TrainerAvatarOption("red", "Red", "Kanto", "$TRAINER_SPRITE_BASE/red.png"),
        TrainerAvatarOption("blue", "Blue", "Kanto", "$TRAINER_SPRITE_BASE/blue.png"),
        TrainerAvatarOption("steven", "Pierre Rochard", "Hoenn", "$TRAINER_SPRITE_BASE/steven.png"),
        TrainerAvatarOption("leon", "Tarak", "Galar", "$TRAINER_SPRITE_BASE/leon.png"),
        TrainerAvatarOption("n", "N", "Unys", "$TRAINER_SPRITE_BASE/n.png"),
        TrainerAvatarOption("lance", "Peter", "Johto", "$TRAINER_SPRITE_BASE/lance.png"),
        TrainerAvatarOption("dawn", "Aurore", "Sinnoh", "$TRAINER_SPRITE_BASE/dawn.png"),
        TrainerAvatarOption("lucas", "Louka", "Sinnoh", "$TRAINER_SPRITE_BASE/lucas.png"),
        TrainerAvatarOption("may", "Flora", "Hoenn", "$TRAINER_SPRITE_BASE/may.png"),
        TrainerAvatarOption("brendan", "Brice", "Hoenn", "$TRAINER_SPRITE_BASE/brendan.png"),
        TrainerAvatarOption("serena", "Serena", "Kalos", "$TRAINER_SPRITE_BASE/serena.png"),
        TrainerAvatarOption("diantha", "Dianthéa", "Kalos", "$TRAINER_SPRITE_BASE/diantha.png"),
        TrainerAvatarOption("iris", "Iris", "Unys", "$TRAINER_SPRITE_BASE/iris.png"),
        TrainerAvatarOption("hilbert", "Ludwig", "Unys", "$TRAINER_SPRITE_BASE/hilbert.png"),
        TrainerAvatarOption("hilda", "Ludvina", "Unys", "$TRAINER_SPRITE_BASE/hilda.png"),
        TrainerAvatarOption("rosa", "Écho", "Unys", "$TRAINER_SPRITE_BASE/rosa.png"),
        TrainerAvatarOption("lillie", "Lilie", "Alola", "$TRAINER_SPRITE_BASE/lillie.png"),
        TrainerAvatarOption("marnie", "Rosemary", "Galar", "$TRAINER_SPRITE_BASE/marnie.png"),
        TrainerAvatarOption("raihan", "Roy", "Galar", "$TRAINER_SPRITE_BASE/raihan.png"),
        TrainerAvatarOption("nemona", "Menzi", "Paldea", "$TRAINER_SPRITE_BASE/nemona.png"),
        TrainerAvatarOption("arven", "Pepper", "Paldea", "$TRAINER_SPRITE_BASE/arven.png"),
        TrainerAvatarOption("penny", "Pania", "Paldea", "$TRAINER_SPRITE_BASE/penny.png"),
        TrainerAvatarOption("volo", "Percupio", "Hisui", "$TRAINER_SPRITE_BASE/volo.png"),
        TrainerAvatarOption("skyla", "Carolina", "Unys", "$TRAINER_SPRITE_BASE/skyla.png"),
        TrainerAvatarOption("sabrina", "Morgane", "Kanto", "$TRAINER_SPRITE_BASE/sabrina.png"),
        TrainerAvatarOption("misty", "Ondine", "Kanto", "$TRAINER_SPRITE_BASE/misty.png"),
        TrainerAvatarOption("brock", "Pierre", "Kanto", "$TRAINER_SPRITE_BASE/brock.png"),
        TrainerAvatarOption("giovanni", "Giovanni", "Kanto", "$TRAINER_SPRITE_BASE/giovanni.png"),
        TrainerAvatarOption("wallace", "Marc", "Hoenn", "$TRAINER_SPRITE_BASE/wallace.png")
    )

    val FEATURED_POKEMON_AVATARS: List<PokemonAvatarOption> = listOf(
        373 to "Drattak",
        445 to "Carchacrok",
        6 to "Dracaufeu",
        94 to "Ectoplasma",
        448 to "Lucario",
        25 to "Pikachu",
        384 to "Rayquaza",
        282 to "Gardevoir",
        380 to "Latias",
        376 to "Métalosse",
        658 to "Amphinobi",
        197 to "Noctali",
        727 to "Félinferno",
        812 to "Gorythmic",
        485 to "Heatran",
        730 to "Oratoria",
        149 to "Dracolosse",
        248 to "Tyranocif",
        887 to "Lanssorien",
        1000 to "Gromago",
        987 to "Flotte-Mèche",
        892 to "Shifours",
        150 to "Mewtwo",
        778 to "Mimiqui"
    ).map { (id, name) ->
        PokemonAvatarOption(
            pokemonId = id,
            labelFr = name,
            url = pokemonAvatarUrl(id)
        )
    }

    val CURATED_POKEMON_GIF_AVATARS: List<PokemonGifAvatarOption> = listOf(
        Triple("salamence-mega", "Méga-Drattak", "$SHOWDOWN_ANI_BASE/salamence-mega.gif"),
        Triple("charizard-megax", "Méga-Dracaufeu X", "$SHOWDOWN_ANI_BASE/charizard-megax.gif"),
        Triple("gengar", "Ectoplasma", "$SHOWDOWN_ANI_BASE/gengar.gif"),
        Triple("garchomp", "Carchacrok", "$SHOWDOWN_ANI_BASE/garchomp.gif"),
        Triple("lucario", "Lucario", "$SHOWDOWN_ANI_BASE/lucario.gif"),
        Triple("rayquaza-mega", "Méga-Rayquaza", "$SHOWDOWN_ANI_BASE/rayquaza-mega.gif"),
        Triple("miraidon", "Miraidon", "$SHOWDOWN_ANI_BASE/miraidon.gif"),
        Triple("koraidon", "Koraidon", "$SHOWDOWN_ANI_BASE/koraidon.gif"),
        Triple("calyrex-shadow", "Sylveroy-Cavalier", "$SHOWDOWN_ANI_BASE/calyrex-shadow.gif"),
        Triple("fluttermane", "Flotte-Mèche", "$SHOWDOWN_ANI_BASE/fluttermane.gif"),
        Triple("incineroar", "Félinferno", "$SHOWDOWN_ANI_BASE/incineroar.gif"),
        Triple("rillaboom", "Gorythmic", "$SHOWDOWN_ANI_BASE/rillaboom.gif"),
        Triple("greninja", "Amphinobi", "$SHOWDOWN_ANI_BASE/greninja.gif"),
        Triple("gardevoir", "Gardevoir", "$SHOWDOWN_ANI_BASE/gardevoir.gif"),
        Triple("metagross", "Métalosse", "$SHOWDOWN_ANI_BASE/metagross.gif"),
        Triple("dragapult", "Lanssorien", "$SHOWDOWN_ANI_BASE/dragapult.gif"),
        Triple("gholdengo", "Gromago", "$SHOWDOWN_ANI_BASE/gholdengo.gif"),
        Triple("umbreon", "Noctali", "$SHOWDOWN_ANI_BASE/umbreon.gif"),
        Triple("pikachu", "Pikachu", "$SHOWDOWN_ANI_BASE/pikachu.gif"),
        Triple("tyranitar", "Tyranocif", "$SHOWDOWN_ANI_BASE/tyranitar.gif"),
        Triple("dragonite", "Dracolosse", "$SHOWDOWN_ANI_BASE/dragonite.gif"),
        Triple("latias", "Latias", "$SHOWDOWN_ANI_BASE/latias.gif"),
        Triple("mewtwo", "Mewtwo", "$SHOWDOWN_ANI_BASE/mewtwo.gif"),
        Triple("mimikyu", "Mimiqui", "$SHOWDOWN_ANI_BASE/mimikyu.gif")
    ).map { (id, label, url) ->
        PokemonGifAvatarOption(id = id, labelFr = label, url = url)
    }

    val PRESET_BANNERS: List<BannerPresetOption> = listOf(
        BannerPresetOption(
            id = "champions_arena",
            labelFr = "Arène Champions",
            subtitleFr = "Obsidienne & or",
            startArgb = 0xFF111827,
            endArgb = 0xFF1F2937,
            accentArgb = 0xFFF59E0B
        ),
        BannerPresetOption(
            id = "paldea_tera",
            labelFr = "Éclat Téracristal",
            subtitleFr = "Indigo & cristal",
            startArgb = 0xFF1E1B4B,
            endArgb = 0xFF0F766E,
            accentArgb = 0xFF38BDF8
        ),
        BannerPresetOption(
            id = "cyber_miraidon",
            labelFr = "Moteur à Hadrons",
            subtitleFr = "Électrik & néon",
            startArgb = 0xFF0F172A,
            endArgb = 0xFF4338CA,
            accentArgb = 0xFF60A5FA
        ),
        BannerPresetOption(
            id = "scarlet_flame",
            labelFr = "Pouls Orichalque",
            subtitleFr = "Carmin & braise",
            startArgb = 0xFF450A0A,
            endArgb = 0xFFB91C1C,
            accentArgb = 0xFFFBBF24
        ),
        BannerPresetOption(
            id = "emerald_rayquaza",
            labelFr = "Sommet Émeraude",
            subtitleFr = "Forêt & jade",
            startArgb = 0xFF052E16,
            endArgb = 0xFF047857,
            accentArgb = 0xFF34D399
        ),
        BannerPresetOption(
            id = "lavender_ghost",
            labelFr = "Tour Lavanville",
            subtitleFr = "Spectre & argent",
            startArgb = 0xFF2E1065,
            endArgb = 0xFF581C87,
            accentArgb = 0xFFC084FC
        )
    )

    val CURATED_GIF_BANNERS: List<BannerGifOption> = listOf(
        BannerGifOption(
            id = "banner_salamence_mega",
            labelFr = "Envol Méga-Drattak",
            tagFr = "Champions M-D",
            url = "$SHOWDOWN_ANI_BASE/salamence-mega.gif",
            backdropStartArgb = 0xFF0F172A,
            backdropEndArgb = 0xFF991B1B
        ),
        BannerGifOption(
            id = "banner_miraidon",
            labelFr = "Arcade Miraidon",
            tagFr = "VGC Reg I",
            url = "$SHOWDOWN_ANI_BASE/miraidon.gif",
            backdropStartArgb = 0xFF1E1B4B,
            backdropEndArgb = 0xFF0369A1
        ),
        BannerGifOption(
            id = "banner_rayquaza_mega",
            labelFr = "Souffle Rayquaza",
            tagFr = "Légendaire",
            url = "$SHOWDOWN_ANI_BASE/rayquaza-mega.gif",
            backdropStartArgb = 0xFF052E16,
            backdropEndArgb = 0xFF065F46
        ),
        BannerGifOption(
            id = "banner_calyrex_shadow",
            labelFr = "Chevauchée Spectrale",
            tagFr = "Hyper Offense",
            url = "$SHOWDOWN_ANI_BASE/calyrex-shadow.gif",
            backdropStartArgb = 0xFF1F1235,
            backdropEndArgb = 0xFF4C1D95
        ),
        BannerGifOption(
            id = "banner_charizard_megax",
            labelFr = "Flamme Dracaufeu X",
            tagFr = "Méga-Évolution",
            url = "$SHOWDOWN_ANI_BASE/charizard-megax.gif",
            backdropStartArgb = 0xFF0C1427,
            backdropEndArgb = 0xFF1D4ED8
        ),
        BannerGifOption(
            id = "banner_gengar",
            labelFr = "Ombre d'Ectoplasma",
            tagFr = "Classique",
            url = "$SHOWDOWN_ANI_BASE/gengar.gif",
            backdropStartArgb = 0xFF2E1065,
            backdropEndArgb = 0xFF6B21A8
        ),
        BannerGifOption(
            id = "banner_fluttermane",
            labelFr = "Flotte-Mèche Paradoxe",
            tagFr = "Paradoxe",
            url = "$SHOWDOWN_ANI_BASE/fluttermane.gif",
            backdropStartArgb = 0xFF3B0764,
            backdropEndArgb = 0xFF0F766E
        ),
        BannerGifOption(
            id = "banner_incineroar",
            labelFr = "Ring Félinferno",
            tagFr = "VGC Staple",
            url = "$SHOWDOWN_ANI_BASE/incineroar.gif",
            backdropStartArgb = 0xFF450A0A,
            backdropEndArgb = 0xFF1F2937
        )
    )

    val DEFAULT_TRAINER: TrainerAvatarOption = TRAINERS.first()
    val DEFAULT_BANNER: BannerPresetOption = PRESET_BANNERS.first()

    fun trainerUrl(trainerId: String): String =
        TRAINERS.firstOrNull { it.id == trainerId }?.url
            ?: DEFAULT_TRAINER.url

    fun pokemonAvatarUrl(pokemonId: Int): String =
        SpriteResolver.resolvePokemonUrls(pokemonId.coerceAtLeast(1), SpriteMode.OFFICIAL_ARTWORK, false).first()

    fun normalizeAvatarType(raw: String): String = when (raw.trim()) {
        "pokemon", "pokemon_gif", "custom_gif" -> raw.trim()
        else -> "trainer"
    }

    fun normalizeBannerType(raw: String): String = when (raw.trim()) {
        "pokemon_gif", "custom_gif" -> raw.trim()
        else -> "preset"
    }

    /**
     * Validates a user-provided HTTPS image/GIF URL (automatically upgrading http:// to https://).
     * Returns the trimmed normalized URL if valid, or null otherwise.
     */
    fun validateCustomHttpsGifUrl(raw: String): String? {
        val trimmed = raw.trim().let {
            if (it.startsWith("http://", ignoreCase = true)) "https://" + it.substring(7)
            else if (it.startsWith("https://", ignoreCase = true)) "https://" + it.substring(8)
            else it
        }
        if (trimmed.length !in 12..500) return null
        if (!trimmed.startsWith("https://")) return null
        if (trimmed.any { it.isWhitespace() }) return null
        val afterScheme = trimmed.removePrefix("https://")
        val host = afterScheme.substringBefore('/').substringBefore('?').substringBefore('#')
        if (host.length < 4 || '.' !in host || host.startsWith('.') || host.endsWith('.')) return null
        return trimmed
    }

    fun trustedAvatarUrl(type: String, url: String): String {
        return when (normalizeAvatarType(type)) {
            "trainer" -> TRAINERS.firstOrNull { it.url == url }?.url ?: DEFAULT_TRAINER.url
            "pokemon" -> {
                if (url.length <= 300) {
                    val id = url.substringAfterLast('/').removeSuffix(".png").toIntOrNull()
                    if (id != null && id in 1..99999 && pokemonAvatarUrl(id) == url) return url
                }
                DEFAULT_TRAINER.url
            }
            "pokemon_gif" -> CURATED_POKEMON_GIF_AVATARS.firstOrNull { it.url == url }?.url
                ?: validateCustomHttpsGifUrl(url)
                ?: CURATED_POKEMON_GIF_AVATARS.first().url
            "custom_gif" -> validateCustomHttpsGifUrl(url) ?: DEFAULT_TRAINER.url
            else -> DEFAULT_TRAINER.url
        }
    }

    fun findBannerPreset(bannerId: String): BannerPresetOption =
        PRESET_BANNERS.firstOrNull { it.id == bannerId } ?: DEFAULT_BANNER

    fun findGifBanner(bannerId: String): BannerGifOption? =
        CURATED_GIF_BANNERS.firstOrNull { it.id == bannerId }

    fun trustedBannerUrl(type: String, url: String): String {
        return when (normalizeBannerType(type)) {
            "pokemon_gif" -> CURATED_GIF_BANNERS.firstOrNull { it.url == url }?.url
                ?: validateCustomHttpsGifUrl(url)
                ?: ""
            "custom_gif" -> validateCustomHttpsGifUrl(url) ?: ""
            else -> ""
        }
    }

    val TRAINER_TITLES: List<String> = listOf(
        "Dresseur Stratège",
        "Champion Champions M-D",
        "Maître VGC",
        "Architecte Anti-Meta",
        "Spécialiste Distorsion",
        "Expert Méga-Évolution",
        "Tacticien Smogon OU",
        "Chasseur de Top Cut"
    )
}
