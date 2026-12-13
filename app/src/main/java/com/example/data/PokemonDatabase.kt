package com.example.data

import com.example.model.*

/**
 * Embedded high-speed competitive Pokédex + Moves + Abilities + Items catalog (FR & EN).
 * Augmented dynamically at runtime by PokeApiRepository for the full 1,300+ species Pokédex.
 */
object PokemonDatabase {

    val ABILITIES_FR: Map<String, String> = mapOf(
        "Intimidate" to "Intimidation",
        "Grassy Surge" to "Créa-Herbe",
        "Electric Surge" to "Créa-Élec",
        "Psychic Surge" to "Créa-Psy",
        "Misty Surge" to "Créa-Brume",
        "Hadron Engine" to "Moteur à Hadrons",
        "Orichalcum Pulse" to "Pouls Orichalque",
        "As One (Glastrier)" to "Osmose Équine (Blizzeval)",
        "As One (Spectrier)" to "Osmose Équine (Spectreval)",
        "Unseen Fist" to "Poing Invisible",
        "Protosynthesis" to "Paléosynthèse",
        "Quark Drive" to "Charge Quantique",
        "Prankster" to "Farceur",
        "Regenerator" to "Régé-Force",
        "Drizzle" to "Crachin",
        "Drought" to "Sécheresse",
        "Air Lock" to "Air Lock",
        "Delta Stream" to "Souffle Delta",
        "Sword of Ruin" to "Épée du Fléau",
        "Beads of Ruin" to "Perles du Fléau",
        "Vessel of Ruin" to "Urne du Fléau",
        "Tablets of Ruin" to "Tablettes du Fléau",
        "Good as Gold" to "Corps en Or",
        "Levitate" to "Lévitation",
        "Flash Fire" to "Torche",
        "Water Absorb" to "Absorb-Eau",
        "Volt Absorb" to "Absorb-Volt",
        "Lightning Rod" to "Paratonnerre",
        "Storm Drain" to "Lavabo",
        "Thick Fat" to "Isograisse",
        "Earth Eater" to "Absorbe-Terre",
        "Well-Baked Body" to "Bien Cuit",
        "Purifying Salt" to "Sel Purificateur",
        "Dry Skin" to "Peau Sèche",
        "Bulletproof" to "Pare-Balles",
        "Sap Sipper" to "Herbivore",
        "Armor Tail" to "Armure Caudale",
        "Stamina" to "Endurance",
        "Supreme Overlord" to "Général Suprême",
        "Multiscale" to "Multiécaille",
        "Inner Focus" to "Attention",
        "Sheer Force" to "Sans Limite",
        "Defiant" to "Acharné",
        "Competitive" to "Battant",
        "Unburden" to "Délestage",
        "Mind's Eye" to "Œil Révélateur",
        "Guts" to "Cran",
        "Tera Shell" to "Téra-Carapace",
        "Intrepid Sword" to "Lame Indomptable",
        "Dauntless Shield" to "Égide Inflexible",
        "Mold Breaker" to "Brise Moule",
        "Embody Aspect (Wellspring)" to "Force Mémorielle (Puits)",
        "Embody Aspect (Hearthflame)" to "Force Mémorielle (Fourneau)",
        "Embody Aspect (Cornerstone)" to "Force Mémorielle (Pierre)",
        "Sturdy" to "Fermeté",
        "Swift Swim" to "Glissade",
        "Chlorophyll" to "Chlorophylle",
        "Sand Rush" to "Baigne Sable",
        "Slush Rush" to "Chasse-Neige",
        "Clear Body" to "Corps Sain",
        "Infiltrator" to "Infiltration",
        "Unaware" to "Inconscient",
        "Commander" to "Commandant",
        "Friend Guard" to "Garde-Ami",
        "Flame Body" to "Corps Ardent",
        "Download" to "Télécharge",
        "Trace" to "Calque",
        "Sand Stream" to "Sable Volant",
        "Snow Warning" to "Alerte Neige",
        "Thermal Exchange" to "Thermodynamique",
        "Technician" to "Technicien",
        "Aerilate" to "Peau Céleste",
        "Parental Bond" to "Amour Filial",
        "Shadow Tag" to "Marque Ombre",
        "Tough Claws" to "Griffe Dure",
        "Huge Power" to "Coloforce",
        "Adaptability" to "Adaptabilité",
        "Speed Boost" to "Turbo",
        "Scrappy" to "Querelleur",
        "Pixilate" to "Peau Féérique",
        "Static" to "Statik",
        "Poison Heal" to "Soin Poison",
        "Magic Bounce" to "Miroir Magik",
        "Gale Wings" to "Ailes Bourrasque",
        "Gale" to "Ailes Bourrasque",
        "Dazzling" to "Corps Coloré",
        "Cursed Body" to "Corps Maudit",
        "Weak Armor" to "Armurouillée",
        "Natural Cure" to "Médic Nature",
        "Pressure" to "Pression",
        "Vital Spirit" to "Esprit Vital",
        "Synchronize" to "Synchro",
        "Vital" to "Esprit Vital",
        "Heatproof" to "Ignifugé",
        "Motor Drive" to "Motorisé",
        "Water Bubble" to "Aquabulle",
        "Fluffy" to "Boule de Poils",
        "Neutralizing Gas" to "Gaz Inhibiteur"
    )

    val ITEMS_CATALOG: List<Pair<String, String>> = listOf(
        "Choice Scarf" to "Mouchoir Choix",
        "Choice Specs" to "Lunettes Choix",
        "Choice Band" to "Bandeau Choix",
        "Focus Sash" to "Ceinture Force",
        "Life Orb" to "Orbe Vie",
        "Leftovers" to "Restes",
        "Assault Vest" to "Veste de Combat",
        "Clear Amulet" to "Amulette Pure",
        "Covert Cloak" to "Cape Obscure",
        "Booster Energy" to "Énergie Booster",
        "Sitrus Berry" to "Baie Sitrus",
        "Rocky Helmet" to "Casque Brut",
        "Heavy-Duty Boots" to "Grosses Bottes",
        "Safety Goggles" to "Lunettes Filtre",
        "Air Balloon" to "Ballon",
        "Eviolite" to "Évoluroc",
        "Mystic Water" to "Eau Mystique",
        "Charcoal" to "Charbon",
        "Magnet" to "Aimant",
        "Mental Herb" to "Herbe Mentale",
        "Electric Seed" to "Graine Électrik",
        "Psychic Seed" to "Graine Psychique",
        "Loaded Dice" to "Dé Pipé",
        "Throat Spray" to "Spray Gorge",
        "Weakness Policy" to "Vulné-Assurance",
        "Power Herb" to "Herbe Pouvoir",
        "Flame Orb" to "Orbe Flamme",
        "Light Clay" to "Lumargile",
        "Wellspring Mask" to "Masque du Puits",
        "Hearthflame Mask" to "Masque du Fourneau",
        "Cornerstone Mask" to "Masque de la Pierre",
        "Rusted Sword" to "Épée Rouillée",
        "Rusted Shield" to "Bouclier Rouillé",
        "Salamencite" to "Drattakite",
        "Kangaskhanite" to "Kangourexite",
        "Charizardite Y" to "Dracaufite Y",
        "Gengarite" to "Ectoplasmite",
        "Metagrossite" to "Métalossite",
        "Mawilite" to "Mysdibulite",
        "Lucarionite" to "Lucarite",
        "Scizorite" to "Cizayoxite",
        "Swampertite" to "Laggronite",
        "Blazikenite" to "Braségalite",
        "Lopunnite" to "Lockpinite",
        "Tyranitarite" to "Tyranocivite"
    )

    private val legacyMoves: List<MoveData> = listOf(
        // Electric
        MoveData("electro-drift", "Electro Drift", "Turbo-Volt", PokemonType.ELECTRIC, MoveCategory.SPECIAL, 100),
        MoveData("volt-switch", "Volt Switch", "Change Éclair", PokemonType.ELECTRIC, MoveCategory.SPECIAL, 70, isPivot = true),
        MoveData("thunderbolt", "Thunderbolt", "Tonnerre", PokemonType.ELECTRIC, MoveCategory.SPECIAL, 90),
        MoveData("thunderclap", "Thunderclap", "Vif Éclair", PokemonType.ELECTRIC, MoveCategory.SPECIAL, 70, priority = 1),
        MoveData("wildbolt-storm", "Wildbolt Storm", "Typhon Fulgurant", PokemonType.ELECTRIC, MoveCategory.SPECIAL, 100),
        MoveData("electro-shot", "Electro Shot", "Faisceau Électrique", PokemonType.ELECTRIC, MoveCategory.SPECIAL, 130),
        MoveData("electroweb", "Electroweb", "Toile Élek", PokemonType.ELECTRIC, MoveCategory.SPECIAL, 55, isSpeedControl = true),
        MoveData("thunder-wave", "Thunder Wave", "Cage Éclair", PokemonType.ELECTRIC, MoveCategory.STATUS, 0, isSpeedControl = true),
        MoveData("wild-charge", "Wild Charge", "Éclair Fou", PokemonType.ELECTRIC, MoveCategory.PHYSICAL, 90),
        MoveData("discharge", "Discharge", "Coup d'Jus", PokemonType.ELECTRIC, MoveCategory.SPECIAL, 80),
        MoveData("nuzzle", "Nuzzle", "Frotte-Frimousse", PokemonType.ELECTRIC, MoveCategory.PHYSICAL, 20, isSpeedControl = true),

        // Dragon
        MoveData("draco-meteor", "Draco Meteor", "Draco-Météore", PokemonType.DRAGON, MoveCategory.SPECIAL, 130),
        MoveData("dragon-pulse", "Dragon Pulse", "Draco-Choc", PokemonType.DRAGON, MoveCategory.SPECIAL, 85),
        MoveData("dragon-claw", "Dragon Claw", "Draco-Griffe", PokemonType.DRAGON, MoveCategory.PHYSICAL, 80),
        MoveData("dragon-darts", "Dragon Darts", "Draco-Flèches", PokemonType.DRAGON, MoveCategory.PHYSICAL, 100),
        MoveData("scale-shot", "Scale Shot", "Rafale Écailles", PokemonType.DRAGON, MoveCategory.PHYSICAL, 100, isSpeedControl = true),
        MoveData("glaive-rush", "Glaive Rush", "Charge Glaive", PokemonType.DRAGON, MoveCategory.PHYSICAL, 120),
        MoveData("outrage", "Outrage", "Colère", PokemonType.DRAGON, MoveCategory.PHYSICAL, 120),
        MoveData("dragon-dance", "Dragon Dance", "Danse Draco", PokemonType.DRAGON, MoveCategory.STATUS, 0, isSetup = true, isSpeedControl = true),
        MoveData("breaking-swipe", "Breaking Swipe", "Abattage", PokemonType.DRAGON, MoveCategory.PHYSICAL, 60),

        // Fairy
        MoveData("dazzling-gleam", "Dazzling Gleam", "Éclat Magique", PokemonType.FAIRY, MoveCategory.SPECIAL, 80),
        MoveData("moonblast", "Moonblast", "Pouvoir Lunaire", PokemonType.FAIRY, MoveCategory.SPECIAL, 95),
        MoveData("play-rough", "Play Rough", "Câlinerie", PokemonType.FAIRY, MoveCategory.PHYSICAL, 90),
        MoveData("spirit-break", "Spirit Break", "Choc Émotionnel", PokemonType.FAIRY, MoveCategory.PHYSICAL, 75),
        MoveData("draining-kiss", "Draining Kiss", "Vampibaiser", PokemonType.FAIRY, MoveCategory.SPECIAL, 50, isRecovery = true),

        // Water
        MoveData("water-spout", "Water Spout", "Giclédo", PokemonType.WATER, MoveCategory.SPECIAL, 150),
        MoveData("origin-pulse", "Origin Pulse", "Onde Originelle", PokemonType.WATER, MoveCategory.SPECIAL, 110),
        MoveData("surging-strikes", "Surging Strikes", "Torrent de Coups", PokemonType.WATER, MoveCategory.PHYSICAL, 112),
        MoveData("aqua-jet", "Aqua Jet", "Aqua-Jet", PokemonType.WATER, MoveCategory.PHYSICAL, 40, priority = 1),
        MoveData("hydro-pump", "Hydro Pump", "Hydrocanon", PokemonType.WATER, MoveCategory.SPECIAL, 110),
        MoveData("scald", "Scald", "Ébullition", PokemonType.WATER, MoveCategory.SPECIAL, 80),
        MoveData("wave-crash", "Wave Crash", "Aquatacle", PokemonType.WATER, MoveCategory.PHYSICAL, 120),
        MoveData("liquidation", "Liquidation", "Aqua-Brèche", PokemonType.WATER, MoveCategory.PHYSICAL, 85),
        MoveData("ivy-cudgel-water", "Ivy Cudgel (Water)", "Massue Liane (Eau)", PokemonType.WATER, MoveCategory.PHYSICAL, 100),
        MoveData("flip-turn", "Flip Turn", "Eau Revoir", PokemonType.WATER, MoveCategory.PHYSICAL, 60, isPivot = true),
        MoveData("muddy-water", "Muddy Water", "Ocroupi", PokemonType.WATER, MoveCategory.SPECIAL, 90),
        MoveData("hydro-steam", "Hydro Steam", "Hydrovapeur", PokemonType.WATER, MoveCategory.SPECIAL, 80),

        // Fire
        MoveData("flare-blitz", "Flare Blitz", "Boutefeu", PokemonType.FIRE, MoveCategory.PHYSICAL, 120),
        MoveData("heat-wave", "Heat Wave", "Canicule", PokemonType.FIRE, MoveCategory.SPECIAL, 95),
        MoveData("eruption", "Eruption", "Éruption", PokemonType.FIRE, MoveCategory.SPECIAL, 150),
        MoveData("overheat", "Overheat", "Surchauffe", PokemonType.FIRE, MoveCategory.SPECIAL, 130),
        MoveData("flamethrower", "Flamethrower", "Lance-Flammes", PokemonType.FIRE, MoveCategory.SPECIAL, 90),
        MoveData("sacred-fire", "Sacred Fire", "Feu Sacré", PokemonType.FIRE, MoveCategory.PHYSICAL, 100),
        MoveData("ivy-cudgel-fire", "Ivy Cudgel (Fire)", "Massue Liane (Feu)", PokemonType.FIRE, MoveCategory.PHYSICAL, 100),
        MoveData("fire-blast", "Fire Blast", "Déflagration", PokemonType.FIRE, MoveCategory.SPECIAL, 110),
        MoveData("will-o-wisp", "Will-O-Wisp", "Feu Follet", PokemonType.FIRE, MoveCategory.STATUS, 0),
        MoveData("temper-flare", "Temper Flare", "Rancune Flamboyante", PokemonType.FIRE, MoveCategory.PHYSICAL, 75),
        MoveData("v-create", "V-create", "Coup Victoire", PokemonType.FIRE, MoveCategory.PHYSICAL, 180),
        MoveData("fiery-dance", "Fiery Dance", "Danse du Feu", PokemonType.FIRE, MoveCategory.SPECIAL, 80),

        // Grass
        MoveData("wood-hammer", "Wood Hammer", "Martobois", PokemonType.GRASS, MoveCategory.PHYSICAL, 120),
        MoveData("grassy-glide", "Grassy Glide", "Gliss'Herbe", PokemonType.GRASS, MoveCategory.PHYSICAL, 55, priority = 1),
        MoveData("horn-leech", "Horn Leech", "Encornebois", PokemonType.GRASS, MoveCategory.PHYSICAL, 75, isRecovery = true),
        MoveData("energy-ball", "Energy Ball", "Éco-Sphère", PokemonType.GRASS, MoveCategory.SPECIAL, 90),
        MoveData("leaf-storm", "Leaf Storm", "Tempête Verte", PokemonType.GRASS, MoveCategory.SPECIAL, 130),
        MoveData("giga-drain", "Giga Drain", "Giga-Sangsue", PokemonType.GRASS, MoveCategory.SPECIAL, 75, isRecovery = true),
        MoveData("pollen-puff", "Pollen Puff", "Boule Pollen", PokemonType.BUG, MoveCategory.SPECIAL, 90),
        MoveData("spore", "Spore", "Spore", PokemonType.GRASS, MoveCategory.STATUS, 0),
        MoveData("rage-powder", "Rage Powder", "Poudre Fureur", PokemonType.BUG, MoveCategory.STATUS, 0),
        MoveData("leech-seed", "Leech Seed", "Vampigraine", PokemonType.GRASS, MoveCategory.STATUS, 0),
        MoveData("ivy-cudgel", "Ivy Cudgel", "Massue Liane", PokemonType.GRASS, MoveCategory.PHYSICAL, 100),

        // Ice
        MoveData("glacial-lance", "Glacial Lance", "Lance de Glace", PokemonType.ICE, MoveCategory.PHYSICAL, 120),
        MoveData("ice-beam", "Ice Beam", "Laser Glace", PokemonType.ICE, MoveCategory.SPECIAL, 90),
        MoveData("blizzard", "Blizzard", "Blizzard", PokemonType.ICE, MoveCategory.SPECIAL, 110),
        MoveData("icicle-crash", "Icicle Crash", "Chute Glace", PokemonType.ICE, MoveCategory.PHYSICAL, 85),
        MoveData("ice-spinner", "Ice Spinner", "Cryo-Pirouette", PokemonType.ICE, MoveCategory.PHYSICAL, 80),
        MoveData("ice-shard", "Ice Shard", "Éclats Glace", PokemonType.ICE, MoveCategory.PHYSICAL, 40, priority = 1),
        MoveData("icy-wind", "Icy Wind", "Vent Glace", PokemonType.ICE, MoveCategory.SPECIAL, 55, isSpeedControl = true),
        MoveData("freeze-dry", "Freeze-Dry", "Lyophilisation", PokemonType.ICE, MoveCategory.SPECIAL, 70),

        // Fighting
        MoveData("close-combat", "Close Combat", "Close Combat", PokemonType.FIGHTING, MoveCategory.PHYSICAL, 120),
        MoveData("collision-course", "Collision Course", "Nitro-Crash", PokemonType.FIGHTING, MoveCategory.PHYSICAL, 100),
        MoveData("sacred-sword", "Sacred Sword", "Lame Sainte", PokemonType.FIGHTING, MoveCategory.PHYSICAL, 90),
        MoveData("drain-punch", "Drain Punch", "Vampi-Poing", PokemonType.FIGHTING, MoveCategory.PHYSICAL, 75, isRecovery = true),
        MoveData("body-press", "Body Press", "Big Splash", PokemonType.FIGHTING, MoveCategory.PHYSICAL, 80),
        MoveData("low-kick", "Low Kick", "Balayage", PokemonType.FIGHTING, MoveCategory.PHYSICAL, 100),
        MoveData("focus-blast", "Focus Blast", "Exploforce", PokemonType.FIGHTING, MoveCategory.SPECIAL, 120),
        MoveData("aura-sphere", "Aura Sphere", "Aurasphère", PokemonType.FIGHTING, MoveCategory.SPECIAL, 80),
        MoveData("vacuum-wave", "Vacuum Wave", "Onde Vide", PokemonType.FIGHTING, MoveCategory.SPECIAL, 40, priority = 1),
        MoveData("mach-punch", "Mach Punch", "Mach Punch", PokemonType.FIGHTING, MoveCategory.PHYSICAL, 40, priority = 1),
        MoveData("bulk-up", "Bulk Up", "Gonflette", PokemonType.FIGHTING, MoveCategory.STATUS, 0, isSetup = true),

        // Ground
        MoveData("high-horsepower", "High Horsepower", "Cavalerie Lourde", PokemonType.GROUND, MoveCategory.PHYSICAL, 95),
        MoveData("earthquake", "Earthquake", "Séisme", PokemonType.GROUND, MoveCategory.PHYSICAL, 100),
        MoveData("earth-power", "Earth Power", "Telluriforce", PokemonType.GROUND, MoveCategory.SPECIAL, 90),
        MoveData("precipice-blades", "Precipice Blades", "Lame Pangéenne", PokemonType.GROUND, MoveCategory.PHYSICAL, 120),
        MoveData("headlong-rush", "Headlong Rush", "Assaut Frontal", PokemonType.GROUND, MoveCategory.PHYSICAL, 120),
        MoveData("stomping-tantrum", "Stomping Tantrum", "Trépignement", PokemonType.GROUND, MoveCategory.PHYSICAL, 75),
        MoveData("sandsear-storm", "Sandsear Storm", "Typhon Saisissant", PokemonType.GROUND, MoveCategory.SPECIAL, 100),
        MoveData("spikes", "Spikes", "Picots", PokemonType.GROUND, MoveCategory.STATUS, 0, isHazard = true),

        // Flying
        MoveData("dragon-ascent", "Dragon Ascent", "Draco-Ascension", PokemonType.FLYING, MoveCategory.PHYSICAL, 120),
        MoveData("bleakwind-storm", "Bleakwind Storm", "Typhon Hivernal", PokemonType.FLYING, MoveCategory.SPECIAL, 100),
        MoveData("hurricane", "Hurricane", "Vent Violent", PokemonType.FLYING, MoveCategory.SPECIAL, 110),
        MoveData("brave-bird", "Brave Bird", "Rapace", PokemonType.FLYING, MoveCategory.PHYSICAL, 120),
        MoveData("acrobatics", "Acrobatics", "Acrobatie", PokemonType.FLYING, MoveCategory.PHYSICAL, 110),
        MoveData("air-slash", "Air Slash", "Lame d'Air", PokemonType.FLYING, MoveCategory.SPECIAL, 75),
        MoveData("tailwind", "Tailwind", "Vent Arrière", PokemonType.FLYING, MoveCategory.STATUS, 0, isSpeedControl = true),
        MoveData("defog", "Defog", "Anti-Brume", PokemonType.FLYING, MoveCategory.STATUS, 0, isHazardControl = true),
        MoveData("roost", "Roost", "Atterrissage", PokemonType.FLYING, MoveCategory.STATUS, 0, isRecovery = true),

        // Ghost
        MoveData("astral-barrage", "Astral Barrage", "Éclat Spectral", PokemonType.GHOST, MoveCategory.SPECIAL, 120),
        MoveData("shadow-ball", "Shadow Ball", "Ball'Ombre", PokemonType.GHOST, MoveCategory.SPECIAL, 80),
        MoveData("rage-fist", "Rage Fist", "Poing de Colère", PokemonType.GHOST, MoveCategory.PHYSICAL, 100),
        MoveData("poltergeist", "Poltergeist", "Esprit Frappeur", PokemonType.GHOST, MoveCategory.PHYSICAL, 110),
        MoveData("shadow-sneak", "Shadow Sneak", "Ombre Portée", PokemonType.GHOST, MoveCategory.PHYSICAL, 40, priority = 1),

        // Dark
        MoveData("knock-off", "Knock Off", "Sabotage", PokemonType.DARK, MoveCategory.PHYSICAL, 97),
        MoveData("sucker-punch", "Sucker Punch", "Coup Bas", PokemonType.DARK, MoveCategory.PHYSICAL, 70, priority = 1),
        MoveData("wicked-blow", "Wicked Blow", "Poing Obscur", PokemonType.DARK, MoveCategory.PHYSICAL, 112),
        MoveData("kowtow-cleave", "Kowtow Cleave", "Génuflexion", PokemonType.DARK, MoveCategory.PHYSICAL, 85),
        MoveData("dark-pulse", "Dark Pulse", "Vibrobscur", PokemonType.DARK, MoveCategory.SPECIAL, 80),
        MoveData("snarl", "Snarl", "Aboiement", PokemonType.DARK, MoveCategory.SPECIAL, 55),
        MoveData("foul-play", "Foul Play", "Tricherie", PokemonType.DARK, MoveCategory.PHYSICAL, 95),
        MoveData("parting-shot", "Parting Shot", "Dernier Mot", PokemonType.DARK, MoveCategory.STATUS, 0, isPivot = true),
        MoveData("taunt", "Taunt", "Provoc", PokemonType.DARK, MoveCategory.STATUS, 0),
        MoveData("nasty-plot", "Nasty Plot", "Machination", PokemonType.DARK, MoveCategory.STATUS, 0, isSetup = true),
        MoveData("ruination", "Ruination", "Cataclysme", PokemonType.DARK, MoveCategory.SPECIAL, 80),

        // Steel
        MoveData("make-it-rain", "Make It Rain", "Ruée d'Or", PokemonType.STEEL, MoveCategory.SPECIAL, 120),
        MoveData("flash-cannon", "Flash Cannon", "Luminocanon", PokemonType.STEEL, MoveCategory.SPECIAL, 80),
        MoveData("behemoth-blade", "Behemoth Blade", "Gladius Maximus", PokemonType.STEEL, MoveCategory.PHYSICAL, 100),
        MoveData("behemoth-bash", "Behemoth Bash", "Aegis Maxima", PokemonType.STEEL, MoveCategory.PHYSICAL, 100),
        MoveData("iron-head", "Iron Head", "Tête de Fer", PokemonType.STEEL, MoveCategory.PHYSICAL, 80),
        MoveData("heavy-slam", "Heavy Slam", "Tacle Lourd", PokemonType.STEEL, MoveCategory.PHYSICAL, 100),
        MoveData("bullet-punch", "Bullet Punch", "Pisto-Poing", PokemonType.STEEL, MoveCategory.PHYSICAL, 40, priority = 1),
        MoveData("meteor-mash", "Meteor Mash", "Poing Météore", PokemonType.STEEL, MoveCategory.PHYSICAL, 90),
        MoveData("steel-beam", "Steel Beam", "Métalaser", PokemonType.STEEL, MoveCategory.SPECIAL, 140),
        MoveData("iron-defense", "Iron Defense", "Mur de Fer", PokemonType.STEEL, MoveCategory.STATUS, 0, isSetup = true),

        // Psychic
        MoveData("psychic", "Psychic", "Psyko", PokemonType.PSYCHIC, MoveCategory.SPECIAL, 90),
        MoveData("expanding-force", "Expanding Force", "Vaste Pouvoir", PokemonType.PSYCHIC, MoveCategory.SPECIAL, 80),
        MoveData("psyshock", "Psyshock", "Choc Psy", PokemonType.PSYCHIC, MoveCategory.SPECIAL, 80),
        MoveData("psychic-noise", "Psychic Noise", "Dissonance Psy", PokemonType.PSYCHIC, MoveCategory.SPECIAL, 75),
        MoveData("trick-room", "Trick Room", "Distorsion", PokemonType.PSYCHIC, MoveCategory.STATUS, 0, isSpeedControl = true),
        MoveData("calm-mind", "Calm Mind", "Plénitude", PokemonType.PSYCHIC, MoveCategory.STATUS, 0, isSetup = true),
        MoveData("light-screen", "Light Screen", "Mur Lumière", PokemonType.PSYCHIC, MoveCategory.STATUS, 0),
        MoveData("reflect", "Reflect", "Protection", PokemonType.PSYCHIC, MoveCategory.STATUS, 0),
        MoveData("lunar-blessing", "Lunar Blessing", "Vœu Lunaire", PokemonType.PSYCHIC, MoveCategory.STATUS, 0, isRecovery = true),

        // Poison
        MoveData("sludge-bomb", "Sludge Bomb", "Bombe Beurk", PokemonType.POISON, MoveCategory.SPECIAL, 90),
        MoveData("dire-claw", "Dire Claw", "Griffes Funestes", PokemonType.POISON, MoveCategory.PHYSICAL, 80),
        MoveData("mortal-spin", "Mortal Spin", "Toupie Éclat", PokemonType.POISON, MoveCategory.PHYSICAL, 30, isHazardControl = true),
        MoveData("toxic-spikes", "Toxic Spikes", "Pics Toxik", PokemonType.POISON, MoveCategory.STATUS, 0, isHazard = true),
        MoveData("clear-smog", "Clear Smog", "Bain de Smog", PokemonType.POISON, MoveCategory.SPECIAL, 50),

        // Rock
        MoveData("rock-slide", "Rock Slide", "Éboulement", PokemonType.ROCK, MoveCategory.PHYSICAL, 75),
        MoveData("stone-edge", "Stone Edge", "Lame de Roc", PokemonType.ROCK, MoveCategory.PHYSICAL, 100),
        MoveData("power-gem", "Power Gem", "Rayon Gemme", PokemonType.ROCK, MoveCategory.SPECIAL, 80),
        MoveData("meteor-beam", "Meteor Beam", "Laser Météore", PokemonType.ROCK, MoveCategory.SPECIAL, 120),
        MoveData("salt-cure", "Salt Cure", "Salaison", PokemonType.ROCK, MoveCategory.PHYSICAL, 40),
        MoveData("stealth-rock", "Stealth Rock", "Piège de Roc", PokemonType.ROCK, MoveCategory.STATUS, 0, isHazard = true),
        MoveData("wide-guard", "Wide Guard", "Garde Large", PokemonType.ROCK, MoveCategory.STATUS, 0, isProtect = true),
        MoveData("ivy-cudgel-rock", "Ivy Cudgel (Rock)", "Massue Liane (Roche)", PokemonType.ROCK, MoveCategory.PHYSICAL, 100),

        // Bug
        MoveData("u-turn", "U-turn", "Demi-Tour", PokemonType.BUG, MoveCategory.PHYSICAL, 70, isPivot = true),
        MoveData("bug-buzz", "Bug Buzz", "Bourdon", PokemonType.BUG, MoveCategory.SPECIAL, 90),
        MoveData("quiver-dance", "Quiver Dance", "Papillodanse", PokemonType.BUG, MoveCategory.STATUS, 0, isSetup = true, isSpeedControl = true),
        MoveData("sticky-web", "Sticky Web", "Toile Gluante", PokemonType.BUG, MoveCategory.STATUS, 0, isHazard = true, isSpeedControl = true),

        // Normal
        MoveData("extreme-speed", "Extreme Speed", "Vitesse Extrême", PokemonType.NORMAL, MoveCategory.PHYSICAL, 80, priority = 2),
        MoveData("fake-out", "Fake Out", "Bluff", PokemonType.NORMAL, MoveCategory.PHYSICAL, 40, priority = 3),
        MoveData("blood-moon", "Blood Moon", "Lune Rouge", PokemonType.NORMAL, MoveCategory.SPECIAL, 140),
        MoveData("hyper-voice", "Hyper Voice", "Mégaphone", PokemonType.NORMAL, MoveCategory.SPECIAL, 90),
        MoveData("tera-starstorm", "Tera Starstorm", "Pluie Térastrale", PokemonType.NORMAL, MoveCategory.SPECIAL, 120),
        MoveData("facade", "Facade", "Façade", PokemonType.NORMAL, MoveCategory.PHYSICAL, 140),
        MoveData("rapid-spin", "Rapid Spin", "Tour Rapide", PokemonType.NORMAL, MoveCategory.PHYSICAL, 50, isHazardControl = true, isSpeedControl = true),
        MoveData("protect", "Protect", "Abri", PokemonType.NORMAL, MoveCategory.STATUS, 0, isProtect = true),
        MoveData("detect", "Detect", "Détection", PokemonType.FIGHTING, MoveCategory.STATUS, 0, isProtect = true),
        MoveData("spiky-shield", "Spiky Shield", "Pico-Défense", PokemonType.GRASS, MoveCategory.STATUS, 0, isProtect = true),
        MoveData("follow-me", "Follow Me", "Par Ici", PokemonType.NORMAL, MoveCategory.STATUS, 0),
        MoveData("helping-hand", "Helping Hand", "Coup d'Main", PokemonType.NORMAL, MoveCategory.STATUS, 0),
        MoveData("encore", "Encore", "Encore", PokemonType.NORMAL, MoveCategory.STATUS, 0),
        MoveData("swords-dance", "Swords Dance", "Danse Lames", PokemonType.NORMAL, MoveCategory.STATUS, 0, isSetup = true),
        MoveData("recover", "Recover", "Soin", PokemonType.NORMAL, MoveCategory.STATUS, 0, isRecovery = true),
        MoveData("moonlight", "Moonlight", "Rayon Lune", PokemonType.FAIRY, MoveCategory.STATUS, 0, isRecovery = true),
        MoveData("substitute", "Substitute", "Clonage", PokemonType.NORMAL, MoveCategory.STATUS, 0),
        MoveData("return", "Return", "Retour", PokemonType.NORMAL, MoveCategory.PHYSICAL, 102),
        MoveData("double-edge", "Double-Edge", "Damoclès", PokemonType.NORMAL, MoveCategory.PHYSICAL, 120),
        MoveData("tera-blast", "Tera Blast", "Téra Explosion", PokemonType.NORMAL, MoveCategory.SPECIAL, 80)
    )

    val MOVES by lazy { Catalog.moves(legacyMoves,false) }
    private val movesByKey by lazy { MOVES.flatMap { m ->
        listOf(
            normalizeKey(m.id) to m,
            normalizeKey(m.nameEn) to m,
            normalizeKey(m.nameFr) to m
        )
    }.toMap() }

    fun findMove(nameOrId: String): MoveData? = movesByKey[normalizeKey(nameOrId)]

    fun translateAbilityToFr(abilityEn: String): String = Catalog.ability(abilityEn)?.fr ?: ABILITIES_FR[abilityEn] ?: abilityEn

    fun translateItemToFr(itemEn: String): String =
        Catalog.item(itemEn)?.fr ?: ITEMS_CATALOG.firstOrNull { it.first.equals(itemEn, ignoreCase = true) }?.second ?: itemEn

    fun normalizeItemToEn(raw: String): String {
        Catalog.item(raw)?.let { return it.en }
        val cleaned = normalizeKey(raw)
        return ITEMS_CATALOG.firstOrNull {
            normalizeKey(it.first) == cleaned || normalizeKey(it.second) == cleaned
        }?.first ?: raw.trim()
    }

    fun normalizeAbilityToEn(raw: String): String {
        Catalog.ability(raw)?.let { return it.en }
        val cleaned = normalizeKey(raw)
        return ABILITIES_FR.entries.firstOrNull {
            normalizeKey(it.key) == cleaned || normalizeKey(it.value) == cleaned
        }?.key ?: raw.trim()
    }

    fun normalizeKey(s: String) = Catalog.key(s)

    // Embedded competitive core Pokédex (90+ staples spanning VGC Reg G/H/I, BSS, OU/UU/Ubers & Mega/NatDex)
    val EMBEDDED_SPECIES: List<PokemonSpecies> = listOf(
        // === RESTRICTED LEGENDARIES ===
        PokemonSpecies(
            id = 1008, slug = "miraidon", showdownName = "Miraidon", nameEn = "Miraidon", nameFr = "Miraidon",
            types = listOf(PokemonType.ELECTRIC, PokemonType.DRAGON),
            baseStats = BaseStats(100, 85, 100, 135, 115, 135),
            abilities = listOf("Hadron Engine"),
            notableMoves = listOf("Electro Drift", "Draco Meteor", "Volt Switch", "Dazzling Gleam", "Protect", "Discharge"),
            category = SpeciesCategory.RESTRICTED
        ),
        PokemonSpecies(
            id = 1007, slug = "koraidon", showdownName = "Koraidon", nameEn = "Koraidon", nameFr = "Koraidon",
            types = listOf(PokemonType.FIGHTING, PokemonType.DRAGON),
            baseStats = BaseStats(100, 135, 115, 85, 100, 135),
            abilities = listOf("Orichalcum Pulse"),
            notableMoves = listOf("Collision Course", "Flare Blitz", "Dragon Claw", "Protect", "U-turn", "Scale Shot"),
            category = SpeciesCategory.RESTRICTED
        ),
        PokemonSpecies(
            id = 10193, slug = "calyrex-ice", showdownName = "Calyrex-Ice", nameEn = "Calyrex-Ice", nameFr = "Sylveroy Cavalier du Froid",
            types = listOf(PokemonType.PSYCHIC, PokemonType.ICE),
            baseStats = BaseStats(100, 165, 150, 85, 130, 50),
            abilities = listOf("As One (Glastrier)"),
            notableMoves = listOf("Glacial Lance", "High Horsepower", "Trick Room", "Protect", "Close Combat", "Leech Seed"),
            category = SpeciesCategory.RESTRICTED, baseSpeciesKey = "calyrex"
        ),
        PokemonSpecies(
            id = 10194, slug = "calyrex-shadow", showdownName = "Calyrex-Shadow", nameEn = "Calyrex-Shadow", nameFr = "Sylveroy Cavalier d'Effroi",
            types = listOf(PokemonType.PSYCHIC, PokemonType.GHOST),
            baseStats = BaseStats(100, 85, 80, 165, 100, 150),
            abilities = listOf("As One (Spectrier)"),
            notableMoves = listOf("Astral Barrage", "Psychic", "Expanding Force", "Nasty Plot", "Protect", "Draining Kiss"),
            category = SpeciesCategory.RESTRICTED, baseSpeciesKey = "calyrex"
        ),
        PokemonSpecies(
            id = 384, slug = "rayquaza", showdownName = "Rayquaza", nameEn = "Rayquaza", nameFr = "Rayquaza",
            types = listOf(PokemonType.DRAGON, PokemonType.FLYING),
            baseStats = BaseStats(105, 150, 90, 150, 90, 95),
            abilities = listOf("Air Lock"),
            notableMoves = listOf("Dragon Ascent", "Extreme Speed", "Swords Dance", "Protect", "Draco Meteor", "Earthquake"),
            category = SpeciesCategory.RESTRICTED,
            megaForm = MegaFormInfo(
                megaSlug = "rayquaza-mega", megaId = 10079, nameFr = "Méga-Rayquaza", nameEn = "Mega Rayquaza",
                megaStone = "Dragon Ascent", types = listOf(PokemonType.DRAGON, PokemonType.FLYING),
                baseStats = BaseStats(105, 180, 100, 180, 100, 115), ability = "Delta Stream"
            )
        ),
        PokemonSpecies(
            id = 382, slug = "kyogre", showdownName = "Kyogre", nameEn = "Kyogre", nameFr = "Kyogre",
            types = listOf(PokemonType.WATER),
            baseStats = BaseStats(100, 100, 90, 150, 140, 90),
            abilities = listOf("Drizzle"),
            notableMoves = listOf("Water Spout", "Origin Pulse", "Ice Beam", "Protect", "Thunderbolt", "Calm Mind"),
            category = SpeciesCategory.RESTRICTED
        ),
        PokemonSpecies(
            id = 383, slug = "groudon", showdownName = "Groudon", nameEn = "Groudon", nameFr = "Groudon",
            types = listOf(PokemonType.GROUND),
            baseStats = BaseStats(100, 150, 140, 100, 90, 90),
            abilities = listOf("Drought"),
            notableMoves = listOf("Precipice Blades", "Heat Wave", "High Horsepower", "Protect", "Rock Slide", "Swords Dance"),
            category = SpeciesCategory.RESTRICTED
        ),
        PokemonSpecies(
            id = 10188, slug = "zacian-crowned", showdownName = "Zacian-Crowned", nameEn = "Zacian-Crowned", nameFr = "Zacian Épée Suprême",
            types = listOf(PokemonType.FAIRY, PokemonType.STEEL),
            baseStats = BaseStats(92, 150, 115, 80, 115, 148),
            abilities = listOf("Intrepid Sword"),
            notableMoves = listOf("Behemoth Blade", "Play Rough", "Sacred Sword", "Protect", "Swords Dance"),
            category = SpeciesCategory.RESTRICTED, baseSpeciesKey = "zacian"
        ),
        PokemonSpecies(
            id = 10189, slug = "zamazenta-crowned", showdownName = "Zamazenta-Crowned", nameEn = "Zamazenta-Crowned", nameFr = "Zamazenta Bouclier Suprême",
            types = listOf(PokemonType.FIGHTING, PokemonType.STEEL),
            baseStats = BaseStats(92, 120, 140, 80, 140, 128),
            abilities = listOf("Dauntless Shield"),
            notableMoves = listOf("Body Press", "Heavy Slam", "Wide Guard", "Protect", "Iron Defense", "Behemoth Bash"),
            category = SpeciesCategory.RESTRICTED, baseSpeciesKey = "zamazenta"
        ),
        PokemonSpecies(
            id = 1024, slug = "terapagos", showdownName = "Terapagos", nameEn = "Terapagos", nameFr = "Terapagos",
            types = listOf(PokemonType.NORMAL),
            baseStats = BaseStats(95, 95, 110, 105, 110, 85),
            abilities = listOf("Tera Shell"),
            notableMoves = listOf("Tera Starstorm", "Earth Power", "Calm Mind", "Protect", "Dazzling Gleam"),
            category = SpeciesCategory.RESTRICTED
        ),
        PokemonSpecies(
            id = 10191, slug = "lunala", showdownName = "Lunala", nameEn = "Lunala", nameFr = "Lunala",
            types = listOf(PokemonType.PSYCHIC, PokemonType.GHOST),
            baseStats = BaseStats(137, 113, 89, 137, 107, 97),
            abilities = listOf("Multiscale"),
            notableMoves = listOf("Shadow Ball", "Moonblast", "Meteor Beam", "Wide Guard", "Trick Room", "Calm Mind"),
            category = SpeciesCategory.RESTRICTED
        ).copy(id = 792),
        PokemonSpecies(
            id = 250, slug = "ho-oh", showdownName = "Ho-Oh", nameEn = "Ho-Oh", nameFr = "Ho-Oh",
            types = listOf(PokemonType.FIRE, PokemonType.FLYING),
            baseStats = BaseStats(106, 130, 90, 110, 154, 90),
            abilities = listOf("Regenerator"),
            notableMoves = listOf("Sacred Fire", "Brave Bird", "Recover", "Protect", "Tailwind"),
            category = SpeciesCategory.RESTRICTED
        ),

        // === TOP VGC / BSS / OU STAPLES ===
        PokemonSpecies(
            id = 727, slug = "incineroar", showdownName = "Incineroar", nameEn = "Incineroar", nameFr = "Félinferno",
            types = listOf(PokemonType.FIRE, PokemonType.DARK),
            baseStats = BaseStats(95, 115, 90, 80, 90, 60),
            abilities = listOf("Intimidate", "Blaze"),
            notableMoves = listOf("Fake Out", "Flare Blitz", "Knock Off", "Parting Shot", "Will-O-Wisp", "Taunt", "Protect"),
            category = SpeciesCategory.NORMAL
        ),
        PokemonSpecies(
            id = 812, slug = "rillaboom", showdownName = "Rillaboom", nameEn = "Rillaboom", nameFr = "Gorythmic",
            types = listOf(PokemonType.GRASS),
            baseStats = BaseStats(100, 125, 90, 60, 70, 85),
            abilities = listOf("Grassy Surge", "Overgrow"),
            notableMoves = listOf("Fake Out", "Grassy Glide", "Wood Hammer", "U-turn", "High Horsepower", "Protect"),
            category = SpeciesCategory.NORMAL
        ),
        PokemonSpecies(
            id = 591, slug = "amoonguss", showdownName = "Amoonguss", nameEn = "Amoonguss", nameFr = "Gaulet",
            types = listOf(PokemonType.GRASS, PokemonType.POISON),
            baseStats = BaseStats(114, 85, 70, 85, 80, 30),
            abilities = listOf("Regenerator"),
            notableMoves = listOf("Spore", "Rage Powder", "Pollen Puff", "Protect", "Clear Smog", "Sludge Bomb"),
            category = SpeciesCategory.NORMAL
        ),
        PokemonSpecies(
            id = 10191, slug = "urshifu-rapid-strike", showdownName = "Urshifu-Rapid-Strike", nameEn = "Urshifu-Rapid-Strike", nameFr = "Shifours Mille Poings",
            types = listOf(PokemonType.FIGHTING, PokemonType.WATER),
            baseStats = BaseStats(100, 130, 100, 63, 60, 97),
            abilities = listOf("Unseen Fist"),
            notableMoves = listOf("Surging Strikes", "Close Combat", "Aqua Jet", "U-turn", "Detect", "Ice Spinner"),
            category = SpeciesCategory.SUB_LEGENDARY, baseSpeciesKey = "urshifu"
        ),
        PokemonSpecies(
            id = 892, slug = "urshifu-single-strike", showdownName = "Urshifu", nameEn = "Urshifu-Single-Strike", nameFr = "Shifours Poing Final",
            types = listOf(PokemonType.FIGHTING, PokemonType.DARK),
            baseStats = BaseStats(100, 130, 100, 63, 60, 97),
            abilities = listOf("Unseen Fist"),
            notableMoves = listOf("Wicked Blow", "Close Combat", "Sucker Punch", "Detect", "Iron Head", "U-turn"),
            category = SpeciesCategory.SUB_LEGENDARY, baseSpeciesKey = "urshifu"
        ),
        PokemonSpecies(
            id = 987, slug = "flutter-mane", showdownName = "Flutter Mane", nameEn = "Flutter Mane", nameFr = "Flotte-Mèche",
            types = listOf(PokemonType.GHOST, PokemonType.FAIRY),
            baseStats = BaseStats(55, 55, 55, 135, 135, 135),
            abilities = listOf("Protosynthesis"),
            notableMoves = listOf("Moonblast", "Shadow Ball", "Dazzling Gleam", "Icy Wind", "Protect", "Taunt"),
            category = SpeciesCategory.PARADOX
        ),
        PokemonSpecies(
            id = 992, slug = "iron-hands", showdownName = "Iron Hands", nameEn = "Iron Hands", nameFr = "Paume-de-Fer",
            types = listOf(PokemonType.FIGHTING, PokemonType.ELECTRIC),
            baseStats = BaseStats(154, 140, 108, 50, 68, 50),
            abilities = listOf("Quark Drive"),
            notableMoves = listOf("Fake Out", "Drain Punch", "Wild Charge", "Low Kick", "Heavy Slam", "Volt Switch"),
            category = SpeciesCategory.PARADOX
        ),
        PokemonSpecies(
            id = 1021, slug = "raging-bolt", showdownName = "Raging Bolt", nameEn = "Raging Bolt", nameFr = "Ire-Foudre",
            types = listOf(PokemonType.ELECTRIC, PokemonType.DRAGON),
            baseStats = BaseStats(125, 73, 91, 137, 89, 75),
            abilities = listOf("Protosynthesis"),
            notableMoves = listOf("Thunderclap", "Draco Meteor", "Thunderbolt", "Snarl", "Protect", "Calm Mind"),
            category = SpeciesCategory.PARADOX
        ),
        PokemonSpecies(
            id = 641, slug = "tornadus", showdownName = "Tornadus", nameEn = "Tornadus", nameFr = "Boréas",
            types = listOf(PokemonType.FLYING),
            baseStats = BaseStats(79, 115, 70, 125, 80, 111),
            abilities = listOf("Prankster"),
            notableMoves = listOf("Bleakwind Storm", "Tailwind", "Taunt", "Protect", "Icy Wind"),
            category = SpeciesCategory.SUB_LEGENDARY
        ),
        PokemonSpecies(
            id = 547, slug = "whimsicott", showdownName = "Whimsicott", nameEn = "Whimsicott", nameFr = "Farfaduvet",
            types = listOf(PokemonType.GRASS, PokemonType.FAIRY),
            baseStats = BaseStats(60, 67, 85, 77, 75, 116),
            abilities = listOf("Prankster"),
            notableMoves = listOf("Tailwind", "Moonblast", "Encore", "Light Screen", "Helping Hand", "Taunt"),
            category = SpeciesCategory.NORMAL
        ),
        PokemonSpecies(
            id = 1002, slug = "chien-pao", showdownName = "Chien-Pao", nameEn = "Chien-Pao", nameFr = "Baojian",
            types = listOf(PokemonType.DARK, PokemonType.ICE),
            baseStats = BaseStats(80, 120, 80, 90, 65, 135),
            abilities = listOf("Sword of Ruin"),
            notableMoves = listOf("Icicle Crash", "Sucker Punch", "Ice Shard", "Sacred Sword", "Protect", "Ice Spinner"),
            category = SpeciesCategory.SUB_LEGENDARY
        ),
        PokemonSpecies(
            id = 1004, slug = "chi-yu", showdownName = "Chi-Yu", nameEn = "Chi-Yu", nameFr = "Yuyu",
            types = listOf(PokemonType.DARK, PokemonType.FIRE),
            baseStats = BaseStats(55, 80, 80, 135, 120, 100),
            abilities = listOf("Beads of Ruin"),
            notableMoves = listOf("Heat Wave", "Dark Pulse", "Overheat", "Snarl", "Flamethrower", "Protect"),
            category = SpeciesCategory.SUB_LEGENDARY
        ),
        PokemonSpecies(
            id = 1003, slug = "ting-lu", showdownName = "Ting-Lu", nameEn = "Ting-Lu", nameFr = "Dinglu",
            types = listOf(PokemonType.DARK, PokemonType.GROUND),
            baseStats = BaseStats(155, 110, 125, 55, 80, 45),
            abilities = listOf("Vessel of Ruin"),
            notableMoves = listOf("Stomping Tantrum", "Ruination", "Heavy Slam", "Stealth Rock", "Snarl", "Protect"),
            category = SpeciesCategory.SUB_LEGENDARY
        ),
        PokemonSpecies(
            id = 645, slug = "landorus", showdownName = "Landorus", nameEn = "Landorus-Incarnate", nameFr = "Démétéros Avatar",
            types = listOf(PokemonType.GROUND, PokemonType.FLYING),
            baseStats = BaseStats(89, 125, 90, 115, 80, 101),
            abilities = listOf("Sheer Force"),
            notableMoves = listOf("Earth Power", "Sludge Bomb", "Sandsear Storm", "Protect", "Substitute"),
            category = SpeciesCategory.SUB_LEGENDARY, baseSpeciesKey = "landorus"
        ),
        PokemonSpecies(
            id = 10021, slug = "landorus-therian", showdownName = "Landorus-Therian", nameEn = "Landorus-Therian", nameFr = "Démétéros Totémique",
            types = listOf(PokemonType.GROUND, PokemonType.FLYING),
            baseStats = BaseStats(89, 145, 90, 105, 80, 91),
            abilities = listOf("Intimidate"),
            notableMoves = listOf("Earthquake", "U-turn", "Rock Slide", "Stealth Rock", "Stomping Tantrum", "Taunt"),
            category = SpeciesCategory.SUB_LEGENDARY, baseSpeciesKey = "landorus"
        ),
        PokemonSpecies(
            id = 10273, slug = "ogerpon-wellspring", showdownName = "Ogerpon-Wellspring", nameEn = "Ogerpon-Wellspring", nameFr = "Ogerpon Masque du Puits",
            types = listOf(PokemonType.GRASS, PokemonType.WATER),
            baseStats = BaseStats(80, 120, 84, 60, 96, 110),
            abilities = listOf("Water Absorb", "Embody Aspect (Wellspring)"),
            notableMoves = listOf("Ivy Cudgel (Water)", "Horn Leech", "Follow Me", "Spiky Shield", "Swords Dance", "U-turn"),
            category = SpeciesCategory.SUB_LEGENDARY, baseSpeciesKey = "ogerpon"
        ),
        PokemonSpecies(
            id = 10274, slug = "ogerpon-hearthflame", showdownName = "Ogerpon-Hearthflame", nameEn = "Ogerpon-Hearthflame", nameFr = "Ogerpon Masque du Fourneau",
            types = listOf(PokemonType.GRASS, PokemonType.FIRE),
            baseStats = BaseStats(80, 120, 84, 60, 96, 110),
            abilities = listOf("Mold Breaker", "Embody Aspect (Hearthflame)"),
            notableMoves = listOf("Ivy Cudgel (Fire)", "Wood Hammer", "Follow Me", "Spiky Shield", "Swords Dance"),
            category = SpeciesCategory.SUB_LEGENDARY, baseSpeciesKey = "ogerpon"
        ),
        PokemonSpecies(
            id = 10275, slug = "ogerpon-cornerstone", showdownName = "Ogerpon-Cornerstone", nameEn = "Ogerpon-Cornerstone", nameFr = "Ogerpon Masque de la Pierre",
            types = listOf(PokemonType.GRASS, PokemonType.ROCK),
            baseStats = BaseStats(80, 120, 84, 60, 96, 110),
            abilities = listOf("Sturdy", "Embody Aspect (Cornerstone)"),
            notableMoves = listOf("Ivy Cudgel (Rock)", "Power Whip", "Follow Me", "Spiky Shield", "Horn Leech"),
            category = SpeciesCategory.SUB_LEGENDARY, baseSpeciesKey = "ogerpon"
        ),
        PokemonSpecies(
            id = 981, slug = "farigiraf", showdownName = "Farigiraf", nameEn = "Farigiraf", nameFr = "Farigiraf",
            types = listOf(PokemonType.NORMAL, PokemonType.PSYCHIC),
            baseStats = BaseStats(120, 90, 70, 110, 70, 60),
            abilities = listOf("Armor Tail"),
            notableMoves = listOf("Psychic Noise", "Dazzling Gleam", "Trick Room", "Helping Hand", "Foul Play", "Protect"),
            category = SpeciesCategory.NORMAL
        ),
        PokemonSpecies(
            id = 10186, slug = "indeedee-f", showdownName = "Indeedee-F", nameEn = "Indeedee-F", nameFr = "Wimessir-F",
            types = listOf(PokemonType.PSYCHIC, PokemonType.NORMAL),
            baseStats = BaseStats(70, 55, 65, 95, 105, 85),
            abilities = listOf("Psychic Surge"),
            notableMoves = listOf("Follow Me", "Trick Room", "Helping Hand", "Psychic", "Dazzling Gleam"),
            category = SpeciesCategory.NORMAL, baseSpeciesKey = "indeedee"
        ),
        PokemonSpecies(
            id = 1018, slug = "archaludon", showdownName = "Archaludon", nameEn = "Archaludon", nameFr = "Pondralugon",
            types = listOf(PokemonType.STEEL, PokemonType.DRAGON),
            baseStats = BaseStats(90, 105, 130, 125, 65, 85),
            abilities = listOf("Stamina", "Sturdy"),
            notableMoves = listOf("Electro Shot", "Flash Cannon", "Body Press", "Draco Meteor", "Dragon Pulse", "Snarl"),
            category = SpeciesCategory.NORMAL
        ),
        PokemonSpecies(
            id = 279, slug = "pelipper", showdownName = "Pelipper", nameEn = "Pelipper", nameFr = "Bekipan",
            types = listOf(PokemonType.WATER, PokemonType.FLYING),
            baseStats = BaseStats(60, 50, 100, 95, 70, 65),
            abilities = listOf("Drizzle"),
            notableMoves = listOf("Weather Ball", "Hurricane", "Wide Guard", "Tailwind", "Protect", "U-turn"),
            category = SpeciesCategory.NORMAL
        ),
        PokemonSpecies(
            id = 1000, slug = "gholdengo", showdownName = "Gholdengo", nameEn = "Gholdengo", nameFr = "Gromago",
            types = listOf(PokemonType.STEEL, PokemonType.GHOST),
            baseStats = BaseStats(87, 60, 95, 133, 91, 84),
            abilities = listOf("Good as Gold"),
            notableMoves = listOf("Make It Rain", "Shadow Ball", "Nasty Plot", "Protect", "Recover", "Thunderbolt"),
            category = SpeciesCategory.NORMAL
        ),
        PokemonSpecies(
            id = 983, slug = "kingambit", showdownName = "Kingambit", nameEn = "Kingambit", nameFr = "Scalpereur",
            types = listOf(PokemonType.DARK, PokemonType.STEEL),
            baseStats = BaseStats(100, 135, 120, 60, 85, 50),
            abilities = listOf("Supreme Overlord", "Defiant"),
            notableMoves = listOf("Kowtow Cleave", "Sucker Punch", "Iron Head", "Swords Dance", "Protect", "Low Kick"),
            category = SpeciesCategory.NORMAL
        ),
        PokemonSpecies(
            id = 149, slug = "dragonite", showdownName = "Dragonite", nameEn = "Dragonite", nameFr = "Dracolosse",
            types = listOf(PokemonType.DRAGON, PokemonType.FLYING),
            baseStats = BaseStats(91, 134, 95, 100, 100, 80),
            abilities = listOf("Multiscale", "Inner Focus"),
            notableMoves = listOf("Extreme Speed", "Scale Shot", "Earthquake", "Dragon Dance", "Ice Spinner", "Roost"),
            category = SpeciesCategory.NORMAL
        ),
        PokemonSpecies(
            id = 887, slug = "dragapult", showdownName = "Dragapult", nameEn = "Dragapult", nameFr = "Lanssorien",
            types = listOf(PokemonType.DRAGON, PokemonType.GHOST),
            baseStats = BaseStats(88, 120, 75, 100, 75, 142),
            abilities = listOf("Clear Body", "Infiltrator"),
            notableMoves = listOf("Dragon Darts", "Shadow Ball", "U-turn", "Will-O-Wisp", "Draco Meteor", "Flamethrower"),
            category = SpeciesCategory.NORMAL
        ),
        PokemonSpecies(
            id = 10272, slug = "ursaluna-bloodmoon", showdownName = "Ursaluna-Bloodmoon", nameEn = "Ursaluna-Bloodmoon", nameFr = "Ursaking Lune Vermeille",
            types = listOf(PokemonType.GROUND, PokemonType.NORMAL),
            baseStats = BaseStats(113, 70, 120, 135, 65, 52),
            abilities = listOf("Mind's Eye"),
            notableMoves = listOf("Blood Moon", "Earth Power", "Hyper Voice", "Vacuum Wave", "Protect", "Calm Mind"),
            category = SpeciesCategory.NORMAL, baseSpeciesKey = "ursaluna"
        ),
        PokemonSpecies(
            id = 901, slug = "ursaluna", showdownName = "Ursaluna", nameEn = "Ursaluna", nameFr = "Ursaking",
            types = listOf(PokemonType.GROUND, PokemonType.NORMAL),
            baseStats = BaseStats(130, 140, 105, 45, 80, 50),
            abilities = listOf("Guts", "Bulletproof"),
            notableMoves = listOf("Facade", "Headlong Rush", "Earthquake", "Protect", "Drain Punch"),
            category = SpeciesCategory.NORMAL
        ),
        PokemonSpecies(
            id = 903, slug = "sneasler", showdownName = "Sneasler", nameEn = "Sneasler", nameFr = "Farfurex",
            types = listOf(PokemonType.FIGHTING, PokemonType.POISON),
            baseStats = BaseStats(80, 130, 60, 40, 80, 120),
            abilities = listOf("Unburden"),
            notableMoves = listOf("Dire Claw", "Close Combat", "Fake Out", "Acrobatics", "Protect", "U-turn"),
            category = SpeciesCategory.NORMAL
        ),
        PokemonSpecies(
            id = 979, slug = "annihilape", showdownName = "Annihilape", nameEn = "Annihilape", nameFr = "Courrousinge",
            types = listOf(PokemonType.FIGHTING, PokemonType.GHOST),
            baseStats = BaseStats(110, 115, 80, 50, 90, 90),
            abilities = listOf("Defiant", "Vital Spirit"),
            notableMoves = listOf("Rage Fist", "Drain Punch", "Bulk Up", "Protect", "Close Combat", "Taunt"),
            category = SpeciesCategory.NORMAL
        ),
        PokemonSpecies(
            id = 977, slug = "dondozo", showdownName = "Dondozo", nameEn = "Dondozo", nameFr = "Oyacata",
            types = listOf(PokemonType.WATER),
            baseStats = BaseStats(150, 100, 115, 65, 65, 35),
            abilities = listOf("Unaware"),
            notableMoves = listOf("Wave Crash", "Earthquake", "Protect", "Substitute", "Body Press"),
            category = SpeciesCategory.NORMAL
        ),
        PokemonSpecies(
            id = 978, slug = "tatsugiri", showdownName = "Tatsugiri", nameEn = "Tatsugiri", nameFr = "Nigirigon",
            types = listOf(PokemonType.DRAGON, PokemonType.WATER),
            baseStats = BaseStats(68, 50, 60, 120, 95, 82),
            abilities = listOf("Commander", "Storm Drain"),
            notableMoves = listOf("Draco Meteor", "Muddy Water", "Icy Wind", "Protect", "Rapid Spin"),
            category = SpeciesCategory.NORMAL
        ),
        PokemonSpecies(
            id = 324, slug = "torkoal", showdownName = "Torkoal", nameEn = "Torkoal", nameFr = "Chartor",
            types = listOf(PokemonType.FIRE),
            baseStats = BaseStats(70, 85, 140, 85, 70, 20),
            abilities = listOf("Drought"),
            notableMoves = listOf("Eruption", "Heat Wave", "Earth Power", "Protect", "Clear Smog", "Rapid Spin"),
            category = SpeciesCategory.NORMAL
        ),
        PokemonSpecies(
            id = 233, slug = "porygon2", showdownName = "Porygon2", nameEn = "Porygon2", nameFr = "Porygon2",
            types = listOf(PokemonType.NORMAL),
            baseStats = BaseStats(85, 80, 90, 105, 95, 60),
            abilities = listOf("Download", "Trace"),
            notableMoves = listOf("Trick Room", "Ice Beam", "Thunderbolt", "Recover", "Tera Blast"),
            category = SpeciesCategory.NORMAL
        ),
        PokemonSpecies(
            id = 861, slug = "grimmsnarl", showdownName = "Grimmsnarl", nameEn = "Grimmsnarl", nameFr = "Angoliath",
            types = listOf(PokemonType.DARK, PokemonType.FAIRY),
            baseStats = BaseStats(95, 120, 65, 95, 75, 60),
            abilities = listOf("Prankster"),
            notableMoves = listOf("Reflect", "Light Screen", "Spirit Break", "Parting Shot", "Thunder Wave", "Fake Out"),
            category = SpeciesCategory.NORMAL
        ),
        PokemonSpecies(
            id = 35, slug = "clefairy", showdownName = "Clefairy", nameEn = "Clefairy", nameFr = "Mélofée",
            types = listOf(PokemonType.FAIRY),
            baseStats = BaseStats(70, 45, 48, 60, 65, 35),
            abilities = listOf("Friend Guard"),
            notableMoves = listOf("Follow Me", "Helping Hand", "Protect", "Moonblast", "Icy Wind"),
            category = SpeciesCategory.NORMAL
        ),
        PokemonSpecies(
            id = 637, slug = "volcarona", showdownName = "Volcarona", nameEn = "Volcarona", nameFr = "Pyrax",
            types = listOf(PokemonType.BUG, PokemonType.FIRE),
            baseStats = BaseStats(85, 60, 65, 135, 105, 100),
            abilities = listOf("Flame Body"),
            notableMoves = listOf("Heat Wave", "Quiver Dance", "Giga Drain", "Bug Buzz", "Rage Powder", "Protect"),
            category = SpeciesCategory.NORMAL
        ),
        PokemonSpecies(
            id = 984, slug = "great-tusk", showdownName = "Great Tusk", nameEn = "Great Tusk", nameFr = "Fort-Ivoire",
            types = listOf(PokemonType.GROUND, PokemonType.FIGHTING),
            baseStats = BaseStats(115, 131, 131, 53, 53, 87),
            abilities = listOf("Protosynthesis"),
            notableMoves = listOf("Headlong Rush", "Close Combat", "Rapid Spin", "Ice Spinner", "Knock Off", "Stealth Rock"),
            category = SpeciesCategory.PARADOX
        ),
        PokemonSpecies(
            id = 1006, slug = "iron-valiant", showdownName = "Iron Valiant", nameEn = "Iron Valiant", nameFr = "Garde-de-Fer",
            types = listOf(PokemonType.FAIRY, PokemonType.FIGHTING),
            baseStats = BaseStats(74, 130, 90, 120, 60, 116),
            abilities = listOf("Quark Drive"),
            notableMoves = listOf("Moonblast", "Close Combat", "Spirit Break", "Wide Guard", "Encore", "Knock Off"),
            category = SpeciesCategory.PARADOX
        ),
        PokemonSpecies(
            id = 991, slug = "iron-bundle", showdownName = "Iron Bundle", nameEn = "Iron Bundle", nameFr = "Hotte-de-Fer",
            types = listOf(PokemonType.ICE, PokemonType.WATER),
            baseStats = BaseStats(56, 80, 114, 124, 60, 136),
            abilities = listOf("Quark Drive"),
            notableMoves = listOf("Freeze-Dry", "Hydro Pump", "Icy Wind", "Protect", "Flip Turn"),
            category = SpeciesCategory.PARADOX
        ),
        PokemonSpecies(
            id = 1009, slug = "walking-wake", showdownName = "Walking Wake", nameEn = "Walking Wake", nameFr = "Serpente-Eau",
            types = listOf(PokemonType.WATER, PokemonType.DRAGON),
            baseStats = BaseStats(99, 83, 91, 125, 83, 109),
            abilities = listOf("Protosynthesis"),
            notableMoves = listOf("Hydro Steam", "Draco Meteor", "Flamethrower", "Snarl", "Protect"),
            category = SpeciesCategory.PARADOX
        ),
        PokemonSpecies(
            id = 1020, slug = "gouging-fire", showdownName = "Gouging Fire", nameEn = "Gouging Fire", nameFr = "Feu-Perçant",
            types = listOf(PokemonType.FIRE, PokemonType.DRAGON),
            baseStats = BaseStats(105, 115, 121, 65, 93, 91),
            abilities = listOf("Protosynthesis"),
            notableMoves = listOf("Flare Blitz", "Breaking Swipe", "Dragon Dance", "Earthquake", "Protect"),
            category = SpeciesCategory.PARADOX
        ),
        PokemonSpecies(
            id = 934, slug = "garganacl", showdownName = "Garganacl", nameEn = "Garganacl", nameFr = "Gigansel",
            types = listOf(PokemonType.ROCK),
            baseStats = BaseStats(100, 100, 130, 45, 90, 35),
            abilities = listOf("Purifying Salt", "Sturdy"),
            notableMoves = listOf("Salt Cure", "Recover", "Wide Guard", "Body Press", "Protect", "Iron Defense"),
            category = SpeciesCategory.NORMAL
        ),
        PokemonSpecies(
            id = 970, slug = "glimmora", showdownName = "Glimmora", nameEn = "Glimmora", nameFr = "Floréclat",
            types = listOf(PokemonType.ROCK, PokemonType.POISON),
            baseStats = BaseStats(83, 55, 90, 130, 81, 86),
            abilities = listOf("Toxic Debris"),
            notableMoves = listOf("Mortal Spin", "Power Gem", "Sludge Bomb", "Earth Power", "Stealth Rock", "Meteor Beam"),
            category = SpeciesCategory.NORMAL
        ),
        PokemonSpecies(
            id = 485, slug = "heatran", showdownName = "Heatran", nameEn = "Heatran", nameFr = "Heatran",
            types = listOf(PokemonType.FIRE, PokemonType.STEEL),
            baseStats = BaseStats(91, 90, 106, 130, 106, 77),
            abilities = listOf("Flash Fire"),
            notableMoves = listOf("Heat Wave", "Earth Power", "Flash Cannon", "Protect", "Stealth Rock", "Taunt"),
            category = SpeciesCategory.SUB_LEGENDARY
        ),
        PokemonSpecies(
            id = 488, slug = "cresselia", showdownName = "Cresselia", nameEn = "Cresselia", nameFr = "Cresselia",
            types = listOf(PokemonType.PSYCHIC),
            baseStats = BaseStats(120, 70, 110, 75, 120, 85),
            abilities = listOf("Levitate"),
            notableMoves = listOf("Trick Room", "Lunar Blessing", "Ice Beam", "Moonblast", "Helping Hand"),
            category = SpeciesCategory.SUB_LEGENDARY
        ),
        PokemonSpecies(
            id = 10009, slug = "rotom-wash", showdownName = "Rotom-Wash", nameEn = "Rotom-Wash", nameFr = "Motisma Lavage",
            types = listOf(PokemonType.ELECTRIC, PokemonType.WATER),
            baseStats = BaseStats(50, 65, 107, 105, 107, 86),
            abilities = listOf("Levitate"),
            notableMoves = listOf("Volt Switch", "Hydro Pump", "Will-O-Wisp", "Thunderbolt", "Protect"),
            category = SpeciesCategory.NORMAL, baseSpeciesKey = "rotom"
        ),
        PokemonSpecies(
            id = 10008, slug = "rotom-heat", showdownName = "Rotom-Heat", nameEn = "Rotom-Heat", nameFr = "Motisma Chaleur",
            types = listOf(PokemonType.ELECTRIC, PokemonType.FIRE),
            baseStats = BaseStats(50, 65, 107, 105, 107, 86),
            abilities = listOf("Levitate"),
            notableMoves = listOf("Overheat", "Volt Switch", "Will-O-Wisp", "Thunderbolt", "Protect"),
            category = SpeciesCategory.NORMAL, baseSpeciesKey = "rotom"
        ),
        PokemonSpecies(
            id = 423, slug = "gastrodon", showdownName = "Gastrodon", nameEn = "Gastrodon", nameFr = "Tritosor",
            types = listOf(PokemonType.WATER, PokemonType.GROUND),
            baseStats = BaseStats(111, 83, 68, 92, 82, 39),
            abilities = listOf("Storm Drain"),
            notableMoves = listOf("Earth Power", "Ice Beam", "Recover", "Clear Smog", "Protect", "Scald"),
            category = SpeciesCategory.NORMAL
        ),
        PokemonSpecies(
            id = 26, slug = "raichu", showdownName = "Raichu", nameEn = "Raichu", nameFr = "Raichu",
            types = listOf(PokemonType.ELECTRIC),
            baseStats = BaseStats(60, 90, 55, 90, 80, 110),
            abilities = listOf("Lightning Rod", "Static"),
            notableMoves = listOf("Fake Out", "Nuzzle", "Volt Switch", "Encore", "Electroweb", "Protect"),
            category = SpeciesCategory.NORMAL
        ),
        PokemonSpecies(
            id = 968, slug = "orthworm", showdownName = "Orthworm", nameEn = "Orthworm", nameFr = "Ferdeter",
            types = listOf(PokemonType.STEEL),
            baseStats = BaseStats(70, 85, 145, 60, 55, 65),
            abilities = listOf("Earth Eater"),
            notableMoves = listOf("Body Press", "Heavy Slam", "Iron Defense", "Protect", "Stealth Rock"),
            category = SpeciesCategory.NORMAL
        ),
        PokemonSpecies(
            id = 927, slug = "dachsbun", showdownName = "Dachsbun", nameEn = "Dachsbun", nameFr = "Briochien",
            types = listOf(PokemonType.FAIRY),
            baseStats = BaseStats(57, 80, 115, 50, 80, 95),
            abilities = listOf("Well-Baked Body"),
            notableMoves = listOf("Body Press", "Play Rough", "Snarl", "Protect", "Helping Hand"),
            category = SpeciesCategory.NORMAL
        ),
        PokemonSpecies(
            id = 998, slug = "baxcalibur", showdownName = "Baxcalibur", nameEn = "Baxcalibur", nameFr = "Glaivodo",
            types = listOf(PokemonType.DRAGON, PokemonType.ICE),
            baseStats = BaseStats(115, 145, 92, 75, 86, 87),
            abilities = listOf("Thermal Exchange"),
            notableMoves = listOf("Glaive Rush", "Icicle Crash", "Ice Shard", "Earthquake", "Dragon Dance", "Protect"),
            category = SpeciesCategory.NORMAL
        ),
        PokemonSpecies(
            id = 10104, slug = "ninetales-alola", showdownName = "Ninetales-Alola", nameEn = "Ninetales-Alola", nameFr = "Feunard d'Alola",
            types = listOf(PokemonType.ICE, PokemonType.FAIRY),
            baseStats = BaseStats(73, 67, 75, 81, 100, 109),
            abilities = listOf("Snow Warning"),
            notableMoves = listOf("Blizzard", "Freeze-Dry", "Moonblast", "Icy Wind", "Encore", "Protect"),
            category = SpeciesCategory.NORMAL, baseSpeciesKey = "ninetales"
        ),
        PokemonSpecies(
            id = 10167, slug = "weezing-galar", showdownName = "Weezing-Galar", nameEn = "Weezing-Galar", nameFr = "Smogogo de Galar",
            types = listOf(PokemonType.POISON, PokemonType.FAIRY),
            baseStats = BaseStats(65, 90, 120, 85, 70, 60),
            abilities = listOf("Neutralizing Gas", "Levitate"),
            notableMoves = listOf("Dazzling Gleam", "Sludge Bomb", "Will-O-Wisp", "Defog", "Protect", "Taunt"),
            category = SpeciesCategory.NORMAL, baseSpeciesKey = "weezing"
        ),
        PokemonSpecies(
            id = 10229, slug = "arcanine-hisui", showdownName = "Arcanine-Hisui", nameEn = "Arcanine-Hisui", nameFr = "Arcanin de Hisui",
            types = listOf(PokemonType.FIRE, PokemonType.ROCK),
            baseStats = BaseStats(95, 115, 80, 95, 80, 90),
            abilities = listOf("Intimidate", "Flash Fire"),
            notableMoves = listOf("Flare Blitz", "Rock Slide", "Extreme Speed", "Protect", "Will-O-Wisp"),
            category = SpeciesCategory.NORMAL, baseSpeciesKey = "arcanine"
        ),
        PokemonSpecies(
            id = 472, slug = "gliscor", showdownName = "Gliscor", nameEn = "Gliscor", nameFr = "Scorvol",
            types = listOf(PokemonType.GROUND, PokemonType.FLYING),
            baseStats = BaseStats(75, 95, 125, 45, 75, 95),
            abilities = listOf("Poison Heal"),
            notableMoves = listOf("Earthquake", "Knock Off", "Spikes", "Protect", "U-turn", "Stealth Rock"),
            category = SpeciesCategory.NORMAL
        ),
        PokemonSpecies(
            id = 823, slug = "corviknight", showdownName = "Corviknight", nameEn = "Corviknight", nameFr = "Corvaillus",
            types = listOf(PokemonType.FLYING, PokemonType.STEEL),
            baseStats = BaseStats(98, 87, 105, 53, 85, 67),
            abilities = listOf("Pressure"),
            notableMoves = listOf("Brave Bird", "Body Press", "U-turn", "Roost", "Defog", "Tailwind"),
            category = SpeciesCategory.NORMAL
        ),
        PokemonSpecies(
            id = 980, slug = "clodsire", showdownName = "Clodsire", nameEn = "Clodsire", nameFr = "Terraiste",
            types = listOf(PokemonType.POISON, PokemonType.GROUND),
            baseStats = BaseStats(130, 75, 60, 45, 100, 20),
            abilities = listOf("Water Absorb", "Unaware"),
            notableMoves = listOf("Earthquake", "Recover", "Spikes", "Stealth Rock", "Toxic Spikes"),
            category = SpeciesCategory.NORMAL
        ),
        PokemonSpecies(
            id = 748, slug = "toxapex", showdownName = "Toxapex", nameEn = "Toxapex", nameFr = "Prédastérie",
            types = listOf(PokemonType.POISON, PokemonType.WATER),
            baseStats = BaseStats(50, 63, 152, 53, 142, 35),
            abilities = listOf("Regenerator"),
            notableMoves = listOf("Scald", "Recover", "Toxic Spikes", "Wide Guard", "Protect"),
            category = SpeciesCategory.NORMAL
        ),
        PokemonSpecies(
            id = 663, slug = "talonflame", showdownName = "Talonflame", nameEn = "Talonflame", nameFr = "Flambusard",
            types = listOf(PokemonType.FIRE, PokemonType.FLYING),
            baseStats = BaseStats(78, 81, 71, 74, 69, 126),
            abilities = listOf("Gale Wings"),
            notableMoves = listOf("Tailwind", "Brave Bird", "Flare Blitz", "Will-O-Wisp", "Taunt", "U-turn"),
            category = SpeciesCategory.NORMAL
        ),
        PokemonSpecies(
            id = 198, slug = "murkrow", showdownName = "Murkrow", nameEn = "Murkrow", nameFr = "Cornèbre",
            types = listOf(PokemonType.DARK, PokemonType.FLYING),
            baseStats = BaseStats(60, 85, 42, 85, 42, 91),
            abilities = listOf("Prankster"),
            notableMoves = listOf("Tailwind", "Foul Play", "Taunt", "Snarl", "Protect"),
            category = SpeciesCategory.NORMAL
        ),
        PokemonSpecies(
            id = 143, slug = "snorlax", showdownName = "Snorlax", nameEn = "Snorlax", nameFr = "Ronflex",
            types = listOf(PokemonType.NORMAL),
            baseStats = BaseStats(160, 110, 65, 65, 110, 30),
            abilities = listOf("Thick Fat"),
            notableMoves = listOf("Double-Edge", "High Horsepower", "Heavy Slam", "Protect", "Facade"),
            category = SpeciesCategory.NORMAL
        ),
        PokemonSpecies(
            id = 131, slug = "lapras", showdownName = "Lapras", nameEn = "Lapras", nameFr = "Lokhlass",
            types = listOf(PokemonType.WATER, PokemonType.ICE),
            baseStats = BaseStats(130, 85, 80, 85, 95, 60),
            abilities = listOf("Water Absorb"),
            notableMoves = listOf("Freeze-Dry", "Hydro Pump", "Ice Shard", "Protect", "Helping Hand"),
            category = SpeciesCategory.NORMAL
        ),
        PokemonSpecies(
            id = 646, slug = "kyurem", showdownName = "Kyurem", nameEn = "Kyurem", nameFr = "Kyurem",
            types = listOf(PokemonType.DRAGON, PokemonType.ICE),
            baseStats = BaseStats(125, 130, 90, 130, 90, 95),
            abilities = listOf("Pressure"),
            notableMoves = listOf("Freeze-Dry", "Ice Beam", "Earth Power", "Draco Meteor", "Scale Shot", "Protect"),
            category = SpeciesCategory.SUB_LEGENDARY
        ),
        PokemonSpecies(
            id = 894, slug = "regieleki", showdownName = "Regieleki", nameEn = "Regieleki", nameFr = "Regieleki",
            types = listOf(PokemonType.ELECTRIC),
            baseStats = BaseStats(80, 100, 50, 100, 50, 200),
            abilities = listOf("Transistor"),
            notableMoves = listOf("Electroweb", "Volt Switch", "Thunderbolt", "Protect", "Rapid Spin"),
            category = SpeciesCategory.SUB_LEGENDARY
        ),
        PokemonSpecies(
            id = 445, slug = "garchomp", showdownName = "Garchomp", nameEn = "Garchomp", nameFr = "Carchacrok",
            types = listOf(PokemonType.DRAGON, PokemonType.GROUND),
            baseStats = BaseStats(108, 130, 95, 80, 85, 102),
            abilities = listOf("Rough Skin"),
            notableMoves = listOf("Earthquake", "Dragon Claw", "Scale Shot", "Rock Slide", "Swords Dance", "Protect"),
            category = SpeciesCategory.NORMAL
        ),
        PokemonSpecies(
            id = 248, slug = "tyranitar", showdownName = "Tyranitar", nameEn = "Tyranitar", nameFr = "Tyranocif",
            types = listOf(PokemonType.ROCK, PokemonType.DARK),
            baseStats = BaseStats(100, 134, 110, 95, 100, 61),
            abilities = listOf("Sand Stream"),
            notableMoves = listOf("Rock Slide", "Knock Off", "Low Kick", "Stealth Rock", "Protect"),
            category = SpeciesCategory.NORMAL,
            megaForm = MegaFormInfo(
                megaSlug = "tyranitar-mega", megaId = 10049, nameFr = "Méga-Tyranocif", nameEn = "Mega Tyranitar",
                megaStone = "Tyranitarite", types = listOf(PokemonType.ROCK, PokemonType.DARK),
                baseStats = BaseStats(100, 164, 150, 95, 120, 71), ability = "Sand Stream"
            )
        ),
        PokemonSpecies(
            id = 530, slug = "excadrill", showdownName = "Excadrill", nameEn = "Excadrill", nameFr = "Minotaupe",
            types = listOf(PokemonType.GROUND, PokemonType.STEEL),
            baseStats = BaseStats(110, 135, 60, 50, 65, 88),
            abilities = listOf("Sand Rush", "Mold Breaker"),
            notableMoves = listOf("Earthquake", "Iron Head", "Rapid Spin", "Rock Slide", "Protect", "Swords Dance"),
            category = SpeciesCategory.NORMAL
        ),
        PokemonSpecies(
            id = 3, slug = "venusaur", showdownName = "Venusaur", nameEn = "Venusaur", nameFr = "Florizarre",
            types = listOf(PokemonType.GRASS, PokemonType.POISON),
            baseStats = BaseStats(80, 82, 83, 100, 100, 80),
            abilities = listOf("Chlorophyll"),
            notableMoves = listOf("Sludge Bomb", "Energy Ball", "Earth Power", "Protect", "Giga Drain"),
            category = SpeciesCategory.NORMAL
        ),

        // === MEGA / HOENN & NATIONAL DEX ICONS ===
        PokemonSpecies(
            id = 373, slug = "salamence", showdownName = "Salamence", nameEn = "Salamence", nameFr = "Drattak",
            types = listOf(PokemonType.DRAGON, PokemonType.FLYING),
            baseStats = BaseStats(95, 135, 80, 110, 80, 100),
            abilities = listOf("Intimidate"),
            notableMoves = listOf("Double-Edge", "Draco Meteor", "Earthquake", "Dragon Dance", "Tailwind", "Protect"),
            category = SpeciesCategory.NORMAL,
            megaForm = MegaFormInfo(
                megaSlug = "salamence-mega", megaId = 10089, nameFr = "Méga-Drattak", nameEn = "Mega Salamence",
                megaStone = "Salamencite", types = listOf(PokemonType.DRAGON, PokemonType.FLYING),
                baseStats = BaseStats(95, 145, 130, 120, 90, 120), ability = "Aerilate"
            )
        ),
        PokemonSpecies(
            id = 10089, slug = "salamence-mega", showdownName = "Salamence-Mega", nameEn = "Mega Salamence", nameFr = "Méga-Drattak",
            types = listOf(PokemonType.DRAGON, PokemonType.FLYING),
            baseStats = BaseStats(95, 145, 130, 120, 90, 120),
            abilities = listOf("Aerilate"),
            notableMoves = listOf("Double-Edge", "Hyper Voice", "Earthquake", "Dragon Dance", "Protect", "Roost"),
            category = SpeciesCategory.MEGA, baseSpeciesKey = "salamence", inGen9Dex = false
        ),
        PokemonSpecies(
            id = 376, slug = "metagross", showdownName = "Metagross", nameEn = "Metagross", nameFr = "Métalosse",
            types = listOf(PokemonType.STEEL, PokemonType.PSYCHIC),
            baseStats = BaseStats(80, 135, 130, 95, 90, 70),
            abilities = listOf("Clear Body"),
            notableMoves = listOf("Meteor Mash", "Heavy Slam", "Stomping Tantrum", "Bullet Punch", "Ice Punch", "Protect"),
            category = SpeciesCategory.NORMAL,
            megaForm = MegaFormInfo(
                megaSlug = "metagross-mega", megaId = 10076, nameFr = "Méga-Métalosse", nameEn = "Mega Metagross",
                megaStone = "Metagrossite", types = listOf(PokemonType.STEEL, PokemonType.PSYCHIC),
                baseStats = BaseStats(80, 145, 150, 105, 110, 110), ability = "Tough Claws"
            )
        ),
        PokemonSpecies(
            id = 10076, slug = "metagross-mega", showdownName = "Metagross-Mega", nameEn = "Mega Metagross", nameFr = "Méga-Métalosse",
            types = listOf(PokemonType.STEEL, PokemonType.PSYCHIC),
            baseStats = BaseStats(80, 145, 150, 105, 110, 110),
            abilities = listOf("Tough Claws"),
            notableMoves = listOf("Meteor Mash", "Bullet Punch", "Stomping Tantrum", "Protect", "Ice Spinner"),
            category = SpeciesCategory.MEGA, baseSpeciesKey = "metagross", inGen9Dex = false
        ),
        PokemonSpecies(
            id = 260, slug = "swampert", showdownName = "Swampert", nameEn = "Swampert", nameFr = "Laggron",
            types = listOf(PokemonType.WATER, PokemonType.GROUND),
            baseStats = BaseStats(100, 110, 90, 85, 90, 60),
            abilities = listOf("Torrent"),
            notableMoves = listOf("Earthquake", "Liquidation", "Flip Turn", "Stealth Rock", "Ice Beam", "Protect"),
            category = SpeciesCategory.NORMAL,
            megaForm = MegaFormInfo(
                megaSlug = "swampert-mega", megaId = 10064, nameFr = "Méga-Laggron", nameEn = "Mega Swampert",
                megaStone = "Swampertite", types = listOf(PokemonType.WATER, PokemonType.GROUND),
                baseStats = BaseStats(100, 150, 110, 95, 110, 70), ability = "Swift Swim"
            )
        ),
        PokemonSpecies(
            id = 10064, slug = "swampert-mega", showdownName = "Swampert-Mega", nameEn = "Mega Swampert", nameFr = "Méga-Laggron",
            types = listOf(PokemonType.WATER, PokemonType.GROUND),
            baseStats = BaseStats(100, 150, 110, 95, 110, 70),
            abilities = listOf("Swift Swim"),
            notableMoves = listOf("Wave Crash", "Earthquake", "Flip Turn", "Ice Spinner", "Protect"),
            category = SpeciesCategory.MEGA, baseSpeciesKey = "swampert", inGen9Dex = false
        ),
        PokemonSpecies(
            id = 257, slug = "blaziken", showdownName = "Blaziken", nameEn = "Blaziken", nameFr = "Braségali",
            types = listOf(PokemonType.FIRE, PokemonType.FIGHTING),
            baseStats = BaseStats(80, 120, 70, 110, 70, 80),
            abilities = listOf("Speed Boost"),
            notableMoves = listOf("Flare Blitz", "Close Combat", "Swords Dance", "Protect", "U-turn"),
            category = SpeciesCategory.NORMAL,
            megaForm = MegaFormInfo(
                megaSlug = "blaziken-mega", megaId = 10050, nameFr = "Méga-Braségali", nameEn = "Mega Blaziken",
                megaStone = "Blazikenite", types = listOf(PokemonType.FIRE, PokemonType.FIGHTING),
                baseStats = BaseStats(80, 160, 80, 130, 80, 100), ability = "Speed Boost"
            )
        ),
        PokemonSpecies(
            id = 10035, slug = "charizard-mega-y", showdownName = "Charizard-Mega-Y", nameEn = "Mega Charizard Y", nameFr = "Méga-Dracaufeu Y",
            types = listOf(PokemonType.FIRE, PokemonType.FLYING),
            baseStats = BaseStats(78, 104, 78, 159, 115, 100),
            abilities = listOf("Drought"),
            notableMoves = listOf("Heat Wave", "Flamethrower", "Energy Ball", "Air Slash", "Protect", "Roost"),
            category = SpeciesCategory.MEGA, baseSpeciesKey = "charizard", inGen9Dex = false
        ),
        PokemonSpecies(
            id = 10039, slug = "kangaskhan-mega", showdownName = "Kangaskhan-Mega", nameEn = "Mega Kangaskhan", nameFr = "Méga-Kangourex",
            types = listOf(PokemonType.NORMAL),
            baseStats = BaseStats(105, 125, 100, 60, 100, 100),
            abilities = listOf("Parental Bond"),
            notableMoves = listOf("Fake Out", "Double-Edge", "Sucker Punch", "Low Kick", "Protect"),
            category = SpeciesCategory.MEGA, baseSpeciesKey = "kangaskhan", inGen9Dex = false
        ),
        PokemonSpecies(
            id = 10052, slug = "mawile-mega", showdownName = "Mawile-Mega", nameEn = "Mega Mawile", nameFr = "Méga-Mysdibule",
            types = listOf(PokemonType.STEEL, PokemonType.FAIRY),
            baseStats = BaseStats(50, 105, 125, 55, 95, 50),
            abilities = listOf("Huge Power"),
            notableMoves = listOf("Play Rough", "Sucker Punch", "Iron Head", "Swords Dance", "Protect"),
            category = SpeciesCategory.MEGA, baseSpeciesKey = "mawile", inGen9Dex = false
        ),
        PokemonSpecies(
            id = 10088, slug = "lopunny-mega", showdownName = "Lopunny-Mega", nameEn = "Mega Lopunny", nameFr = "Méga-Lockpin",
            types = listOf(PokemonType.NORMAL, PokemonType.FIGHTING),
            baseStats = BaseStats(65, 136, 94, 54, 96, 135),
            abilities = listOf("Scrappy"),
            notableMoves = listOf("Fake Out", "Close Combat", "Return", "U-turn", "Encore"),
            category = SpeciesCategory.MEGA, baseSpeciesKey = "lopunny", inGen9Dex = false
        ),
        PokemonSpecies(
            id = 10046, slug = "scizor-mega", showdownName = "Scizor-Mega", nameEn = "Mega Scizor", nameFr = "Méga-Cizayox",
            types = listOf(PokemonType.BUG, PokemonType.STEEL),
            baseStats = BaseStats(70, 150, 140, 65, 100, 75),
            abilities = listOf("Technician"),
            notableMoves = listOf("Bullet Punch", "U-turn", "Close Combat", "Swords Dance", "Roost"),
            category = SpeciesCategory.MEGA, baseSpeciesKey = "scizor", inGen9Dex = false
        ),
        PokemonSpecies(
            id = 10038, slug = "gengar-mega", showdownName = "Gengar-Mega", nameEn = "Mega Gengar", nameFr = "Méga-Ectoplasma",
            types = listOf(PokemonType.GHOST, PokemonType.POISON),
            baseStats = BaseStats(60, 65, 80, 170, 95, 130),
            abilities = listOf("Shadow Tag"),
            notableMoves = listOf("Shadow Ball", "Sludge Bomb", "Focus Blast", "Will-O-Wisp", "Protect", "Taunt"),
            category = SpeciesCategory.MEGA, baseSpeciesKey = "gengar", inGen9Dex = false
        ),
        PokemonSpecies(
            id = 10079, slug = "rayquaza-mega", showdownName = "Rayquaza-Mega", nameEn = "Mega Rayquaza", nameFr = "Méga-Rayquaza",
            types = listOf(PokemonType.DRAGON, PokemonType.FLYING),
            baseStats = BaseStats(105, 180, 100, 180, 100, 115),
            abilities = listOf("Delta Stream"),
            notableMoves = listOf("Dragon Ascent", "Extreme Speed", "Swords Dance", "Earthquake", "Protect"),
            category = SpeciesCategory.MEGA, baseSpeciesKey = "rayquaza", inGen9Dex = false
        ),
        PokemonSpecies(
            id = 212, slug = "scizor", showdownName = "Scizor", nameEn = "Scizor", nameFr = "Cizayox",
            types = listOf(PokemonType.BUG, PokemonType.STEEL),
            baseStats = BaseStats(70, 130, 100, 55, 80, 65),
            abilities = listOf("Technician"),
            notableMoves = listOf("Bullet Punch", "U-turn", "Close Combat", "Knock Off", "Swords Dance", "Protect"),
            category = SpeciesCategory.NORMAL,
            megaForm = MegaFormInfo(
                megaSlug = "scizor-mega", megaId = 10046, nameFr = "Méga-Cizayox", nameEn = "Mega Scizor",
                megaStone = "Scizorite", types = listOf(PokemonType.BUG, PokemonType.STEEL),
                baseStats = BaseStats(70, 150, 140, 65, 100, 75), ability = "Technician"
            )
        ),
        PokemonSpecies(
            id = 282, slug = "gardevoir", showdownName = "Gardevoir", nameEn = "Gardevoir", nameFr = "Gardevoir",
            types = listOf(PokemonType.PSYCHIC, PokemonType.FAIRY),
            baseStats = BaseStats(68, 65, 65, 125, 115, 80),
            abilities = listOf("Trace"),
            notableMoves = listOf("Moonblast", "Psychic", "Dazzling Gleam", "Trick Room", "Protect"),
            category = SpeciesCategory.NORMAL,
            megaForm = MegaFormInfo(
                megaSlug = "gardevoir-mega", megaId = 10051, nameFr = "Méga-Gardevoir", nameEn = "Mega Gardevoir",
                megaStone = "Gardevoirite", types = listOf(PokemonType.PSYCHIC, PokemonType.FAIRY),
                baseStats = BaseStats(68, 85, 65, 165, 135, 100), ability = "Pixilate"
            )
        ),
        PokemonSpecies(
            id = 151, slug = "mew", showdownName = "Mew", nameEn = "Mew", nameFr = "Mew",
            types = listOf(PokemonType.PSYCHIC),
            baseStats = BaseStats(100, 100, 100, 100, 100, 100),
            abilities = listOf("Synchronize"),
            notableMoves = listOf("Psychic", "Earth Power", "Stealth Rock", "U-turn", "Will-O-Wisp", "Taunt"),
            category = SpeciesCategory.MYTHICAL
        )
    )

    private val bySlug: Map<String, PokemonSpecies> = EMBEDDED_SPECIES.associateBy { it.slug }

    private val byNormalizedName: Map<String, PokemonSpecies> = EMBEDDED_SPECIES.flatMap { s ->
        listOf(
            normalizeKey(s.slug) to s,
            normalizeKey(s.showdownName) to s,
            normalizeKey(s.nameEn) to s,
            normalizeKey(s.nameFr) to s
        )
    }.toMap()

    fun findBySlug(slug: String): PokemonSpecies? = Catalog.resolve(slug) ?: bySlug[slug.lowercase()]?.let { Catalog.resolve(it.showdownName) ?: it }

    fun findByName(name: String): PokemonSpecies? = Catalog.resolve(name) ?: byNormalizedName[normalizeKey(name)]?.let { findBySlug(it.slug) }

    fun embeddedIndexEntries(): List<PokedexIndexEntry> = Catalog.species.map {
        PokedexIndexEntry(
            id = it.id,
            slug = it.slug,
            nameEn = it.nameEn,
            nameFr = it.nameFr,
            types = it.types,
            category = it.category,
            inGen9Dex = it.inGen9Dex,
            isEmbedded = true
        )
    }
}
