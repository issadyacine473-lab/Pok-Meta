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

/**
 * Curated official Pokémon Trainer sprites (Showdown official trainer sprite CDN)
 * + popular competitive Pokémon sprites for user profile pictures (PDP).
 */
object TrainerAvatarCatalog {

    private const val TRAINER_SPRITE_BASE = "https://play.pokemonshowdown.com/sprites/trainers"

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

    val DEFAULT_TRAINER: TrainerAvatarOption = TRAINERS.first()

    fun trainerUrl(trainerId: String): String =
        TRAINERS.firstOrNull { it.id == trainerId }?.url
            ?: DEFAULT_TRAINER.url

    fun pokemonAvatarUrl(pokemonId: Int): String =
        SpriteResolver.resolvePokemonUrls(pokemonId.coerceAtLeast(1), SpriteMode.OFFICIAL_ARTWORK, false).first()

    // A community profile is data, never an arbitrary Coil image source.
    fun trustedAvatarUrl(type: String, url: String): String {
        if (type == "trainer") return TRAINERS.firstOrNull { it.url == url }?.url ?: DEFAULT_TRAINER.url
        if (type == "pokemon" && url.length <= 300) {
            val id = url.substringAfterLast('/').removeSuffix(".png").toIntOrNull()
            if (id != null && id in 1..99999 && pokemonAvatarUrl(id) == url) return url
        }
        return DEFAULT_TRAINER.url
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
