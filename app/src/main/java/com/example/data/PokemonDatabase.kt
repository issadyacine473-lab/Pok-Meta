package com.example.data

import com.example.model.*

/**
 * Embedded high-speed competitive Pokédex + Moves + Abilities + Items catalog (FR & EN).
 * Augmented dynamically at runtime by PokeApiRepository for the full 1,300+ species Pokédex.
 * Every species carries a canonical Species Clause key (never truncating Paradox/hyphenated names)
 * and curated legal movepools.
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
        "Dazzling" to "Corps Coloré",
        "Cursed Body" to "Corps Maudit",
        "Weak Armor" to "Armurouillée",
        "Natural Cure" to "Médic Nature",
        "Pressure" to "Pression",
        "Vital Spirit" to "Esprit Vital",
        "Synchronize" to "Synchro",
        "Heatproof" to "Ignifugé",
        "Motor Drive" to "Motorisé",
        "Water Bubble" to "Aquabulle",
        "Fluffy" to "Boule de Poils",
        "Neutralizing Gas" to "Gaz Inhibiteur",
        "Illusion" to "Illusion",
        "Liquid Voice" to "Hydrata-Son",
        "Torrent" to "Torrent",
        "Blaze" to "Brasier",
        "Overgrow" to "Engrais",
        "Solar Power" to "Force Soleil",
        "Justified" to "Cœur Noble",
        "Dragon's Maw" to "Dent de Dragon",
        "Transistor" to "Transistor",
        "Rough Skin" to "Peau Dure",
        "Sand Force" to "Force Sable",
        "Mega Launcher" to "Méga Blaster",
        "Toxic Debris" to "Dépôt Toxik",
        "Swarm" to "Essaim",
        "Steadfast" to "Impassible",
        "Insomnia" to "Insomnia",
        "Shadow Shield" to "Spectro-Bouclier"
    )

    enum class ItemCategory(val labelFr: String) {
        ALL("Tous"),
        BATTLE("Combat"),
        BERRY("Baies"),
        MEGA_STONE("Méga-Gemmes"),
        TYPE_BOOST("Types")
    }

    data class HeldItemEntry(
        val nameEn: String,
        val nameFr: String,
        val category: ItemCategory
    )

    val ITEMS_ENTRIES: List<HeldItemEntry> = listOf(
        // === OBJETS DE COMBAT (Pokémon Champions Starter + Reg M-A à M-D + VGC) ===
        HeldItemEntry("Focus Sash", "Ceinture Force", ItemCategory.BATTLE),
        HeldItemEntry("Choice Scarf", "Mouchoir Choix", ItemCategory.BATTLE),
        HeldItemEntry("Choice Specs", "Lunettes Choix", ItemCategory.BATTLE),
        HeldItemEntry("Choice Band", "Bandeau Choix", ItemCategory.BATTLE),
        HeldItemEntry("Leftovers", "Restes", ItemCategory.BATTLE),
        HeldItemEntry("Life Orb", "Orbe Vie", ItemCategory.BATTLE),
        HeldItemEntry("Assault Vest", "Veste de Combat", ItemCategory.BATTLE),
        HeldItemEntry("Clear Amulet", "Amulette Pure", ItemCategory.BATTLE),
        HeldItemEntry("Covert Cloak", "Cape Obscure", ItemCategory.BATTLE),
        HeldItemEntry("Safety Goggles", "Lunettes Filtre", ItemCategory.BATTLE),
        HeldItemEntry("Rocky Helmet", "Casque Brut", ItemCategory.BATTLE),
        HeldItemEntry("Heavy-Duty Boots", "Grosses Bottes", ItemCategory.BATTLE),
        HeldItemEntry("Air Balloon", "Ballon", ItemCategory.BATTLE),
        HeldItemEntry("Eviolite", "Évoluroc", ItemCategory.BATTLE),
        HeldItemEntry("Expert Belt", "Ceinture Pro", ItemCategory.BATTLE),
        HeldItemEntry("Mental Herb", "Herbe Mentale", ItemCategory.BATTLE),
        HeldItemEntry("White Herb", "Herbe Blanche", ItemCategory.BATTLE),
        HeldItemEntry("Power Herb", "Herbe Pouvoir", ItemCategory.BATTLE),
        HeldItemEntry("Mirror Herb", "Feuille Copieuse", ItemCategory.BATTLE),
        HeldItemEntry("Weakness Policy", "Vulné-Assurance", ItemCategory.BATTLE),
        HeldItemEntry("Flame Orb", "Orbe Flamme", ItemCategory.BATTLE),
        HeldItemEntry("Toxic Orb", "Orbe Toxique", ItemCategory.BATTLE),
        HeldItemEntry("Light Clay", "Lumargile", ItemCategory.BATTLE),
        HeldItemEntry("Loaded Dice", "Dé Pipé", ItemCategory.BATTLE),
        HeldItemEntry("Throat Spray", "Spray Gorge", ItemCategory.BATTLE),
        HeldItemEntry("Booster Energy", "Énergie Booster", ItemCategory.BATTLE),
        HeldItemEntry("Focus Band", "Bandeau", ItemCategory.BATTLE),
        HeldItemEntry("Quick Claw", "Vive Griffe", ItemCategory.BATTLE),
        HeldItemEntry("King's Rock", "Roche Royale", ItemCategory.BATTLE),
        HeldItemEntry("Bright Powder", "Poudre Claire", ItemCategory.BATTLE),
        HeldItemEntry("Eject Button", "Bouton Fuite", ItemCategory.BATTLE),
        HeldItemEntry("Eject Pack", "Sac Fuite", ItemCategory.BATTLE),
        HeldItemEntry("Red Card", "Carton Rouge", ItemCategory.BATTLE),
        HeldItemEntry("Adrenaline Orb", "Orbe Frousse", ItemCategory.BATTLE),
        HeldItemEntry("Iron Ball", "Balle Fer", ItemCategory.BATTLE),
        HeldItemEntry("Room Service", "Chariot Distorsion", ItemCategory.BATTLE),
        HeldItemEntry("Utility Umbrella", "Parasol Utilitaire", ItemCategory.BATTLE),
        HeldItemEntry("Ability Shield", "Garde-Talent", ItemCategory.BATTLE),
        HeldItemEntry("Protective Pads", "Pare-Effet", ItemCategory.BATTLE),
        HeldItemEntry("Punching Glove", "Gant de Boxe", ItemCategory.BATTLE),
        HeldItemEntry("Blunder Policy", "Assurance Échec", ItemCategory.BATTLE),
        HeldItemEntry("Scope Lens", "Lentilscope", ItemCategory.BATTLE),
        HeldItemEntry("Razor Claw", "Griffe Rasoir", ItemCategory.BATTLE),
        HeldItemEntry("Razor Fang", "Croc Rasoir", ItemCategory.BATTLE),
        HeldItemEntry("Wide Lens", "Loupe", ItemCategory.BATTLE),
        HeldItemEntry("Zoom Lens", "Lentille Zoom", ItemCategory.BATTLE),
        HeldItemEntry("Muscle Band", "Bandeau Muscle", ItemCategory.BATTLE),
        HeldItemEntry("Wise Glasses", "Lunettes Sages", ItemCategory.BATTLE),
        HeldItemEntry("Metronome", "Métronome", ItemCategory.BATTLE),
        HeldItemEntry("Shell Bell", "Grelot Coque", ItemCategory.BATTLE),
        HeldItemEntry("Big Root", "Grosse Racine", ItemCategory.BATTLE),
        HeldItemEntry("Black Sludge", "Boue Noire", ItemCategory.BATTLE),
        HeldItemEntry("Binding Band", "Bande Étreinte", ItemCategory.BATTLE),
        HeldItemEntry("Grip Claw", "Accro-Griffe", ItemCategory.BATTLE),
        HeldItemEntry("Sticky Barb", "Piquants", ItemCategory.BATTLE),
        HeldItemEntry("Shed Shell", "Carapace Mue", ItemCategory.BATTLE),
        HeldItemEntry("Ring Target", "Point de Mire", ItemCategory.BATTLE),
        HeldItemEntry("Lagging Tail", "Ralentiqueue", ItemCategory.BATTLE),
        HeldItemEntry("Float Stone", "Pierrallégée", ItemCategory.BATTLE),
        HeldItemEntry("Terrain Extender", "Champ'Dure", ItemCategory.BATTLE),
        HeldItemEntry("Electric Seed", "Graine Électrik", ItemCategory.BATTLE),
        HeldItemEntry("Psychic Seed", "Graine Psychique", ItemCategory.BATTLE),
        HeldItemEntry("Grassy Seed", "Graine Herbe", ItemCategory.BATTLE),
        HeldItemEntry("Misty Seed", "Graine Brume", ItemCategory.BATTLE),
        HeldItemEntry("Damp Rock", "Roche Humide", ItemCategory.BATTLE),
        HeldItemEntry("Heat Rock", "Roche Chaude", ItemCategory.BATTLE),
        HeldItemEntry("Smooth Rock", "Roche Lisse", ItemCategory.BATTLE),
        HeldItemEntry("Icy Rock", "Roche Glace", ItemCategory.BATTLE),
        HeldItemEntry("Absorb Bulb", "Bulbe", ItemCategory.BATTLE),
        HeldItemEntry("Cell Battery", "Pile", ItemCategory.BATTLE),
        HeldItemEntry("Luminous Moss", "Lichen Lumineux", ItemCategory.BATTLE),
        HeldItemEntry("Snowball", "Boule de Neige", ItemCategory.BATTLE),
        HeldItemEntry("Light Ball", "Balle Lumière", ItemCategory.BATTLE),
        HeldItemEntry("Thick Club", "Masse Os", ItemCategory.BATTLE),
        HeldItemEntry("Leek", "Poireau", ItemCategory.BATTLE),
        HeldItemEntry("Soul Dew", "Rosée Âme", ItemCategory.BATTLE),
        HeldItemEntry("Wellspring Mask", "Masque du Puits", ItemCategory.BATTLE),
        HeldItemEntry("Hearthflame Mask", "Masque du Fourneau", ItemCategory.BATTLE),
        HeldItemEntry("Cornerstone Mask", "Masque de la Pierre", ItemCategory.BATTLE),
        HeldItemEntry("Rusted Sword", "Épée Rouillée", ItemCategory.BATTLE),
        HeldItemEntry("Rusted Shield", "Bouclier Rouillé", ItemCategory.BATTLE),
        HeldItemEntry("Adamant Crystal", "Grand Orbe Adamant", ItemCategory.BATTLE),
        HeldItemEntry("Lustrous Globe", "Grand Orbe Perlé", ItemCategory.BATTLE),
        HeldItemEntry("Griseous Core", "Grand Orbe Platiné", ItemCategory.BATTLE),

        // === OBJETS BOOST DE TYPE (18 TYPES) ===
        HeldItemEntry("Silk Scarf", "Mouchoir Soie", ItemCategory.TYPE_BOOST),
        HeldItemEntry("Black Belt", "Ceinture Noire", ItemCategory.TYPE_BOOST),
        HeldItemEntry("Sharp Beak", "Bec Pointu", ItemCategory.TYPE_BOOST),
        HeldItemEntry("Poison Barb", "Pic Venin", ItemCategory.TYPE_BOOST),
        HeldItemEntry("Soft Sand", "Sable Doux", ItemCategory.TYPE_BOOST),
        HeldItemEntry("Hard Stone", "Pierre Dure", ItemCategory.TYPE_BOOST),
        HeldItemEntry("Silver Powder", "Poudre Argentée", ItemCategory.TYPE_BOOST),
        HeldItemEntry("Spell Tag", "Rune Sort", ItemCategory.TYPE_BOOST),
        HeldItemEntry("Metal Coat", "Peau Métal", ItemCategory.TYPE_BOOST),
        HeldItemEntry("Charcoal", "Charbon", ItemCategory.TYPE_BOOST),
        HeldItemEntry("Mystic Water", "Eau Mystique", ItemCategory.TYPE_BOOST),
        HeldItemEntry("Miracle Seed", "Graine Miracle", ItemCategory.TYPE_BOOST),
        HeldItemEntry("Magnet", "Aimant", ItemCategory.TYPE_BOOST),
        HeldItemEntry("Twisted Spoon", "Cuillère Tordue", ItemCategory.TYPE_BOOST),
        HeldItemEntry("Never-Melt Ice", "Glace Éternelle", ItemCategory.TYPE_BOOST),
        HeldItemEntry("Dragon Fang", "Croc Dragon", ItemCategory.TYPE_BOOST),
        HeldItemEntry("Black Glasses", "Lunettes Noires", ItemCategory.TYPE_BOOST),
        HeldItemEntry("Fairy Feather", "Plume Féérique", ItemCategory.TYPE_BOOST),

        // === BAIES COMPÉTITIVES (Soin, Statut, Résistance 18 types, Boosts) ===
        HeldItemEntry("Sitrus Berry", "Baie Sitrus", ItemCategory.BERRY),
        HeldItemEntry("Lum Berry", "Baie Prine", ItemCategory.BERRY),
        HeldItemEntry("Chesto Berry", "Baie Maron", ItemCategory.BERRY),
        HeldItemEntry("Figy Berry", "Baie Figuy", ItemCategory.BERRY),
        HeldItemEntry("Wiki Berry", "Baie Wiki", ItemCategory.BERRY),
        HeldItemEntry("Mago Berry", "Baie Mago", ItemCategory.BERRY),
        HeldItemEntry("Aguav Berry", "Baie Gowav", ItemCategory.BERRY),
        HeldItemEntry("Iapapa Berry", "Baie Papaya", ItemCategory.BERRY),
        HeldItemEntry("Leppa Berry", "Baie Mepo", ItemCategory.BERRY),
        HeldItemEntry("Pecha Berry", "Baie Pêcha", ItemCategory.BERRY),
        HeldItemEntry("Cheri Berry", "Baie Ceriz", ItemCategory.BERRY),
        HeldItemEntry("Rawst Berry", "Baie Fraive", ItemCategory.BERRY),
        HeldItemEntry("Aspear Berry", "Baie Willia", ItemCategory.BERRY),
        HeldItemEntry("Persim Berry", "Baie Kika", ItemCategory.BERRY),
        HeldItemEntry("Occa Berry", "Baie Chocco", ItemCategory.BERRY),
        HeldItemEntry("Passho Berry", "Baie Pocpoc", ItemCategory.BERRY),
        HeldItemEntry("Wacan Berry", "Baie Parma", ItemCategory.BERRY),
        HeldItemEntry("Rindo Berry", "Baie Ratam", ItemCategory.BERRY),
        HeldItemEntry("Yache Berry", "Baie Nanone", ItemCategory.BERRY),
        HeldItemEntry("Chople Berry", "Baie Pomroz", ItemCategory.BERRY),
        HeldItemEntry("Kebia Berry", "Baie Kébia", ItemCategory.BERRY),
        HeldItemEntry("Shuca Berry", "Baie Jouca", ItemCategory.BERRY),
        HeldItemEntry("Coba Berry", "Baie Cobaba", ItemCategory.BERRY),
        HeldItemEntry("Payapa Berry", "Baie Yapap", ItemCategory.BERRY),
        HeldItemEntry("Tanga Berry", "Baie Panga", ItemCategory.BERRY),
        HeldItemEntry("Charti Berry", "Baie Charti", ItemCategory.BERRY),
        HeldItemEntry("Kasib Berry", "Baie Sédra", ItemCategory.BERRY),
        HeldItemEntry("Haban Berry", "Baie Fraigo", ItemCategory.BERRY),
        HeldItemEntry("Colbur Berry", "Baie Lampou", ItemCategory.BERRY),
        HeldItemEntry("Babiri Berry", "Baie Babiri", ItemCategory.BERRY),
        HeldItemEntry("Roseli Berry", "Baie Selro", ItemCategory.BERRY),
        HeldItemEntry("Chilan Berry", "Baie Zalis", ItemCategory.BERRY),
        HeldItemEntry("Salac Berry", "Baie Sailak", ItemCategory.BERRY),
        HeldItemEntry("Liechi Berry", "Baie Lichii", ItemCategory.BERRY),
        HeldItemEntry("Ganlon Berry", "Baie Lingan", ItemCategory.BERRY),
        HeldItemEntry("Petaya Berry", "Baie Pitaye", ItemCategory.BERRY),
        HeldItemEntry("Apicot Berry", "Baie Abriko", ItemCategory.BERRY),
        HeldItemEntry("Custap Berry", "Baie Chérim", ItemCategory.BERRY),
        HeldItemEntry("Kee Berry", "Baie Éka", ItemCategory.BERRY),
        HeldItemEntry("Maranga Berry", "Baie Rangma", ItemCategory.BERRY),
        HeldItemEntry("Jaboca Berry", "Baie Jacoba", ItemCategory.BERRY),
        HeldItemEntry("Rowap Berry", "Baie Pommo", ItemCategory.BERRY),
        HeldItemEntry("Starf Berry", "Baie Frista", ItemCategory.BERRY),
        HeldItemEntry("Lansat Berry", "Baie Lansat", ItemCategory.BERRY),
        HeldItemEntry("Micle Berry", "Baie Micle", ItemCategory.BERRY),

        // === MÉGA-GEMMES (Pokémon Champions M-A à M-D + Classiques) ===
        HeldItemEntry("Heatranite", "Heatranite", ItemCategory.MEGA_STONE),
        HeldItemEntry("Latiasite", "Latiasite", ItemCategory.MEGA_STONE),
        HeldItemEntry("Latiosite", "Latiosite", ItemCategory.MEGA_STONE),
        HeldItemEntry("Tatsugirite", "Nigirigonite", ItemCategory.MEGA_STONE),
        HeldItemEntry("Dragonitite", "Dracolossite", ItemCategory.MEGA_STONE),
        HeldItemEntry("Baxcaliburite", "Glaivodolite", ItemCategory.MEGA_STONE),
        HeldItemEntry("Glimmorite", "Floréclatite", ItemCategory.MEGA_STONE),
        HeldItemEntry("Golisopodite", "Sarmuraïte", ItemCategory.MEGA_STONE),
        HeldItemEntry("Greninjite", "Amphinobite", ItemCategory.MEGA_STONE),
        HeldItemEntry("Salamencite", "Drattakite", ItemCategory.MEGA_STONE),
        HeldItemEntry("Kangaskhanite", "Kangourexite", ItemCategory.MEGA_STONE),
        HeldItemEntry("Charizardite X", "Dracaufite X", ItemCategory.MEGA_STONE),
        HeldItemEntry("Charizardite Y", "Dracaufite Y", ItemCategory.MEGA_STONE),
        HeldItemEntry("Gengarite", "Ectoplasmite", ItemCategory.MEGA_STONE),
        HeldItemEntry("Metagrossite", "Métalossite", ItemCategory.MEGA_STONE),
        HeldItemEntry("Mawilite", "Mysdibulite", ItemCategory.MEGA_STONE),
        HeldItemEntry("Lucarionite", "Lucarite", ItemCategory.MEGA_STONE),
        HeldItemEntry("Scizorite", "Cizayoxite", ItemCategory.MEGA_STONE),
        HeldItemEntry("Swampertite", "Laggronite", ItemCategory.MEGA_STONE),
        HeldItemEntry("Blazikenite", "Braségalite", ItemCategory.MEGA_STONE),
        HeldItemEntry("Sceptilite", "Jungkite", ItemCategory.MEGA_STONE),
        HeldItemEntry("Lopunnite", "Lockpinite", ItemCategory.MEGA_STONE),
        HeldItemEntry("Tyranitarite", "Tyranocivite", ItemCategory.MEGA_STONE),
        HeldItemEntry("Gardevoirite", "Gardevoirite", ItemCategory.MEGA_STONE),
        HeldItemEntry("Galladite", "Gallamite", ItemCategory.MEGA_STONE),
        HeldItemEntry("Garchompite", "Carchacrokite", ItemCategory.MEGA_STONE),
        HeldItemEntry("Venusaurite", "Florizarrite", ItemCategory.MEGA_STONE),
        HeldItemEntry("Blastoisinite", "Tortankite", ItemCategory.MEGA_STONE),
        HeldItemEntry("Mewtwonite X", "Mewtwoïte X", ItemCategory.MEGA_STONE),
        HeldItemEntry("Mewtwonite Y", "Mewtwoïte Y", ItemCategory.MEGA_STONE),
        HeldItemEntry("Abomasite", "Blizzarite", ItemCategory.MEGA_STONE),
        HeldItemEntry("Absolite", "Absolite", ItemCategory.MEGA_STONE),
        HeldItemEntry("Aerodactylite", "Ptéraïte", ItemCategory.MEGA_STONE),
        HeldItemEntry("Aggronite", "Galekingite", ItemCategory.MEGA_STONE),
        HeldItemEntry("Alakazite", "Alakazamite", ItemCategory.MEGA_STONE),
        HeldItemEntry("Altarianite", "Altarite", ItemCategory.MEGA_STONE),
        HeldItemEntry("Ampharosite", "Pharampite", ItemCategory.MEGA_STONE),
        HeldItemEntry("Audinite", "Nanméouïte", ItemCategory.MEGA_STONE),
        HeldItemEntry("Banettite", "Branettite", ItemCategory.MEGA_STONE),
        HeldItemEntry("Beedrillite", "Dardargnite", ItemCategory.MEGA_STONE),
        HeldItemEntry("Cameruptite", "Caméruptite", ItemCategory.MEGA_STONE),
        HeldItemEntry("Diancite", "Diancite", ItemCategory.MEGA_STONE),
        HeldItemEntry("Glalitite", "Oniglalite", ItemCategory.MEGA_STONE),
        HeldItemEntry("Gyaradosite", "Léviatorite", ItemCategory.MEGA_STONE),
        HeldItemEntry("Heracronite", "Scarhinoïte", ItemCategory.MEGA_STONE),
        HeldItemEntry("Houndoominite", "Démolossite", ItemCategory.MEGA_STONE),
        HeldItemEntry("Manectite", "Élecsprintite", ItemCategory.MEGA_STONE),
        HeldItemEntry("Medichamite", "Charminite", ItemCategory.MEGA_STONE),
        HeldItemEntry("Pidgeotite", "Roucarnagite", ItemCategory.MEGA_STONE),
        HeldItemEntry("Pinsirite", "Scarabruite", ItemCategory.MEGA_STONE),
        HeldItemEntry("Sablenite", "Ténéfixite", ItemCategory.MEGA_STONE),
        HeldItemEntry("Sharpedonite", "Sharpedite", ItemCategory.MEGA_STONE),
        HeldItemEntry("Slowbronite", "Flagadossite", ItemCategory.MEGA_STONE),
        HeldItemEntry("Steelixite", "Steelixite", ItemCategory.MEGA_STONE)
    )

    val ITEMS_CATALOG: List<Pair<String, String>> = ITEMS_ENTRIES.map { it.nameEn to it.nameFr }

    val MOVES: List<MoveData>
        get() = MoveCatalog.allKnownMoves()

    fun findMove(nameOrId: String): MoveData? = MoveCatalog.findMove(nameOrId)

    fun translateAbilityToFr(abilityEn: String): String = ABILITIES_FR[abilityEn] ?: abilityEn

    fun translateItemToFr(itemEn: String): String =
        ITEMS_ENTRIES.firstOrNull { it.nameEn.equals(itemEn, ignoreCase = true) }?.nameFr ?: itemEn

    fun normalizeItemToEn(raw: String): String {
        val cleaned = normalizeKey(raw)
        if (cleaned.isEmpty() || cleaned in setOf("none", "noitem", "aucun", "aucune", "sansobjet")) {
            return ""
        }
        return ITEMS_ENTRIES.firstOrNull {
            normalizeKey(it.nameEn) == cleaned || normalizeKey(it.nameFr) == cleaned
        }?.nameEn ?: raw.trim()
    }

    fun normalizeAbilityToEn(raw: String): String {
        val cleaned = normalizeKey(raw)
        return ABILITIES_FR.entries.firstOrNull {
            normalizeKey(it.key) == cleaned || normalizeKey(it.value) == cleaned
        }?.key ?: raw.trim()
    }

    private val NORMALIZE_KEY_CACHE = java.util.concurrent.ConcurrentHashMap<String, String>()

    fun normalizeKey(s: String): String {
        if (s.isEmpty()) return ""
        NORMALIZE_KEY_CACHE[s]?.let { return it }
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
        val out = sb.toString()
        if (NORMALIZE_KEY_CACHE.size < 2048) NORMALIZE_KEY_CACHE[s] = out
        return out
    }

    // Embedded competitive core Pokédex (80+ staples spanning Pokémon Champions M-D, VGC Reg G/H/I, BSS, OU/UU/Ubers & Mega/NatDex)
    val EMBEDDED_SPECIES: List<PokemonSpecies> = listOf(
        // === RESTRICTED LEGENDARIES ===
        PokemonSpecies(
            id = 1008, slug = "miraidon", showdownName = "Miraidon", nameEn = "Miraidon", nameFr = "Miraidon",
            types = listOf(PokemonType.ELECTRIC, PokemonType.DRAGON),
            baseStats = BaseStats(100, 85, 100, 135, 115, 135),
            abilities = listOf("Hadron Engine"),
            notableMoves = listOf("Electro Drift", "Draco Meteor", "Volt Switch", "Dazzling Gleam", "Protect", "Discharge", "Dragon Pulse", "Calm Mind", "Taunt", "Snarl", "Overheat"),
            category = SpeciesCategory.RESTRICTED, weightKg = 240.0
        ),
        PokemonSpecies(
            id = 1007, slug = "koraidon", showdownName = "Koraidon", nameEn = "Koraidon", nameFr = "Koraidon",
            types = listOf(PokemonType.FIGHTING, PokemonType.DRAGON),
            baseStats = BaseStats(100, 135, 115, 85, 100, 135),
            abilities = listOf("Orichalcum Pulse"),
            notableMoves = listOf("Collision Course", "Flare Blitz", "Dragon Claw", "Protect", "U-turn", "Scale Shot", "Close Combat", "Swords Dance", "Drain Punch", "Breaking Swipe", "Flame Charge"),
            category = SpeciesCategory.RESTRICTED, weightKg = 303.0
        ),
        PokemonSpecies(
            id = 10193, slug = "calyrex-ice", showdownName = "Calyrex-Ice", nameEn = "Calyrex-Ice", nameFr = "Sylveroy Cavalier du Froid",
            types = listOf(PokemonType.PSYCHIC, PokemonType.ICE),
            baseStats = BaseStats(100, 165, 150, 85, 130, 50),
            abilities = listOf("As One (Glastrier)"),
            notableMoves = listOf("Glacial Lance", "High Horsepower", "Trick Room", "Protect", "Close Combat", "Leech Seed", "Crunch", "Heavy Slam", "Swords Dance", "Iron Defense", "Body Press"),
            category = SpeciesCategory.RESTRICTED, baseSpeciesKey = "calyrex", weightKg = 809.1
        ),
        PokemonSpecies(
            id = 10194, slug = "calyrex-shadow", showdownName = "Calyrex-Shadow", nameEn = "Calyrex-Shadow", nameFr = "Sylveroy Cavalier d'Effroi",
            types = listOf(PokemonType.PSYCHIC, PokemonType.GHOST),
            baseStats = BaseStats(100, 85, 80, 165, 100, 150),
            abilities = listOf("As One (Spectrier)"),
            notableMoves = listOf("Astral Barrage", "Psychic", "Expanding Force", "Nasty Plot", "Protect", "Draining Kiss", "Pollen Puff", "Psyshock", "Shadow Ball", "Snarl", "Encore", "Will-O-Wisp", "Substitute"),
            category = SpeciesCategory.RESTRICTED, baseSpeciesKey = "calyrex", weightKg = 53.6
        ),
        PokemonSpecies(
            id = 384, slug = "rayquaza", showdownName = "Rayquaza", nameEn = "Rayquaza", nameFr = "Rayquaza",
            types = listOf(PokemonType.DRAGON, PokemonType.FLYING),
            baseStats = BaseStats(105, 150, 90, 150, 90, 95),
            abilities = listOf("Air Lock"),
            notableMoves = listOf("Dragon Ascent", "Extreme Speed", "Swords Dance", "Protect", "Draco Meteor", "Earthquake", "Dragon Dance", "Scale Shot", "V-create", "Overheat", "Ice Beam", "Tailwind"),
            category = SpeciesCategory.RESTRICTED, weightKg = 206.5,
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
            notableMoves = listOf("Water Spout", "Origin Pulse", "Ice Beam", "Protect", "Thunderbolt", "Thunder", "Calm Mind", "Hydro Pump", "Surf", "Blizzard", "Icy Wind"),
            category = SpeciesCategory.RESTRICTED, weightKg = 352.0
        ),
        PokemonSpecies(
            id = 383, slug = "groudon", showdownName = "Groudon", nameEn = "Groudon", nameFr = "Groudon",
            types = listOf(PokemonType.GROUND),
            baseStats = BaseStats(100, 150, 140, 100, 90, 90),
            abilities = listOf("Drought"),
            notableMoves = listOf("Precipice Blades", "Heat Wave", "High Horsepower", "Protect", "Rock Slide", "Swords Dance", "Heat Crash", "Earthquake", "Fire Punch", "Thunder Punch", "Stealth Rock", "Will-O-Wisp"),
            category = SpeciesCategory.RESTRICTED, weightKg = 950.0
        ),
        PokemonSpecies(
            id = 10188, slug = "zacian-crowned", showdownName = "Zacian-Crowned", nameEn = "Zacian-Crowned", nameFr = "Zacian Épée Suprême",
            types = listOf(PokemonType.FAIRY, PokemonType.STEEL),
            baseStats = BaseStats(92, 150, 115, 80, 115, 148),
            abilities = listOf("Intrepid Sword"),
            notableMoves = listOf("Behemoth Blade", "Play Rough", "Sacred Sword", "Protect", "Swords Dance", "Close Combat", "Wild Charge", "Crunch", "Substitute"),
            category = SpeciesCategory.RESTRICTED, baseSpeciesKey = "zacian", weightKg = 355.0
        ),
        PokemonSpecies(
            id = 10189, slug = "zamazenta-crowned", showdownName = "Zamazenta-Crowned", nameEn = "Zamazenta-Crowned", nameFr = "Zamazenta Bouclier Suprême",
            types = listOf(PokemonType.FIGHTING, PokemonType.STEEL),
            baseStats = BaseStats(92, 120, 140, 80, 140, 128),
            abilities = listOf("Dauntless Shield"),
            notableMoves = listOf("Body Press", "Heavy Slam", "Wide Guard", "Protect", "Iron Defense", "Behemoth Bash", "Close Combat", "Crunch", "Snarl", "Coaching"),
            category = SpeciesCategory.RESTRICTED, baseSpeciesKey = "zamazenta", weightKg = 785.0
        ),
        PokemonSpecies(
            id = 1024, slug = "terapagos", showdownName = "Terapagos", nameEn = "Terapagos", nameFr = "Terapagos",
            types = listOf(PokemonType.NORMAL),
            baseStats = BaseStats(95, 95, 110, 105, 110, 85),
            abilities = listOf("Tera Shell"),
            notableMoves = listOf("Tera Starstorm", "Earth Power", "Calm Mind", "Protect", "Dazzling Gleam", "Dark Pulse", "Flamethrower", "Ice Beam", "Rapid Spin", "Substitute"),
            category = SpeciesCategory.RESTRICTED, weightKg = 16.0
        ),
        PokemonSpecies(
            id = 792, slug = "lunala", showdownName = "Lunala", nameEn = "Lunala", nameFr = "Lunala",
            types = listOf(PokemonType.PSYCHIC, PokemonType.GHOST),
            baseStats = BaseStats(137, 113, 89, 137, 107, 97),
            abilities = listOf("Shadow Shield"),
            notableMoves = listOf("Shadow Ball", "Moonblast", "Meteor Beam", "Wide Guard", "Trick Room", "Calm Mind", "Expanding Force", "Psychic", "Dazzling Gleam", "Ice Beam", "Protect", "Tailwind"),
            category = SpeciesCategory.RESTRICTED, weightKg = 120.0
        ),
        PokemonSpecies(
            id = 250, slug = "ho-oh", showdownName = "Ho-Oh", nameEn = "Ho-Oh", nameFr = "Ho-Oh",
            types = listOf(PokemonType.FIRE, PokemonType.FLYING),
            baseStats = BaseStats(106, 130, 90, 110, 154, 90),
            abilities = listOf("Regenerator", "Pressure"),
            notableMoves = listOf("Sacred Fire", "Brave Bird", "Recover", "Protect", "Tailwind", "Earthquake", "Iron Head", "Will-O-Wisp", "Defog"),
            category = SpeciesCategory.RESTRICTED, baseSpeciesKey = "ho-oh", weightKg = 199.0
        ),
        PokemonSpecies(
            id = 150, slug = "mewtwo", showdownName = "Mewtwo", nameEn = "Mewtwo", nameFr = "Mewtwo",
            types = listOf(PokemonType.PSYCHIC),
            baseStats = BaseStats(106, 110, 90, 154, 90, 130),
            abilities = listOf("Pressure"),
            notableMoves = listOf("Psystrike", "Expanding Force", "Ice Beam", "Aura Sphere", "Shadow Ball", "Flamethrower", "Thunderbolt", "Calm Mind", "Nasty Plot", "Recover", "Protect", "Taunt"),
            category = SpeciesCategory.RESTRICTED, weightKg = 122.0,
            megaForm = MegaFormInfo(
                megaSlug = "mewtwo-mega-y", megaId = 10044, nameFr = "Méga-Mewtwo Y", nameEn = "Mega Mewtwo Y",
                megaStone = "Mewtwonite Y", types = listOf(PokemonType.PSYCHIC),
                baseStats = BaseStats(106, 150, 70, 194, 120, 140), ability = "Insomnia"
            ),
            megaForms = listOf(
                MegaFormInfo(
                    megaSlug = "mewtwo-mega-y", megaId = 10044, nameFr = "Méga-Mewtwo Y", nameEn = "Mega Mewtwo Y",
                    megaStone = "Mewtwonite Y", types = listOf(PokemonType.PSYCHIC),
                    baseStats = BaseStats(106, 150, 70, 194, 120, 140), ability = "Insomnia"
                ),
                MegaFormInfo(
                    megaSlug = "mewtwo-mega-x", megaId = 10043, nameFr = "Méga-Mewtwo X", nameEn = "Mega Mewtwo X",
                    megaStone = "Mewtwonite X", types = listOf(PokemonType.PSYCHIC, PokemonType.FIGHTING),
                    baseStats = BaseStats(106, 190, 100, 154, 100, 130), ability = "Steadfast"
                )
            )
        ),

        // === POKÉMON CHAMPIONS M-D & CORE COMPETITIVE STAPLES ===
        PokemonSpecies(
            id = 380, slug = "latias", showdownName = "Latias", nameEn = "Latias", nameFr = "Latias",
            types = listOf(PokemonType.DRAGON, PokemonType.PSYCHIC),
            baseStats = BaseStats(80, 80, 90, 110, 130, 110),
            abilities = listOf("Levitate"),
            notableMoves = listOf("Mist Ball", "Draco Meteor", "Dragon Pulse", "Psychic", "Ice Beam", "Thunderbolt", "Aura Sphere", "Recover", "Calm Mind", "Tailwind", "Icy Wind", "Helping Hand", "Protect", "Reflect", "Light Screen"),
            category = SpeciesCategory.SUB_LEGENDARY, weightKg = 40.0,
            megaForm = MegaFormInfo(
                megaSlug = "latias-mega", megaId = 10062, nameFr = "Méga-Latias", nameEn = "Mega Latias",
                megaStone = "Latiasite", types = listOf(PokemonType.DRAGON, PokemonType.PSYCHIC),
                baseStats = BaseStats(80, 100, 120, 140, 150, 110), ability = "Levitate"
            )
        ),
        PokemonSpecies(
            id = 381, slug = "latios", showdownName = "Latios", nameEn = "Latios", nameFr = "Latios",
            types = listOf(PokemonType.DRAGON, PokemonType.PSYCHIC),
            baseStats = BaseStats(80, 90, 80, 130, 110, 110),
            abilities = listOf("Levitate"),
            notableMoves = listOf("Luster Purge", "Draco Meteor", "Dragon Pulse", "Psychic", "Ice Beam", "Thunderbolt", "Aura Sphere", "Recover", "Calm Mind", "Tailwind", "Flip Turn", "Protect", "Trick"),
            category = SpeciesCategory.SUB_LEGENDARY, weightKg = 60.0,
            megaForm = MegaFormInfo(
                megaSlug = "latios-mega", megaId = 10063, nameFr = "Méga-Latios", nameEn = "Mega Latios",
                megaStone = "Latiosite", types = listOf(PokemonType.DRAGON, PokemonType.PSYCHIC),
                baseStats = BaseStats(80, 130, 100, 160, 120, 110), ability = "Levitate"
            )
        ),
        PokemonSpecies(
            id = 571, slug = "zoroark", showdownName = "Zoroark", nameEn = "Zoroark", nameFr = "Zoroark",
            types = listOf(PokemonType.DARK),
            baseStats = BaseStats(60, 105, 60, 120, 60, 105),
            abilities = listOf("Illusion"),
            notableMoves = listOf("Dark Pulse", "Night Daze", "Flamethrower", "Sludge Bomb", "Focus Blast", "Knock Off", "Sucker Punch", "U-turn", "Nasty Plot", "Taunt", "Trick", "Protect"),
            category = SpeciesCategory.NORMAL, weightKg = 81.1
        ),
        PokemonSpecies(
            id = 10239, slug = "zoroark-hisui", showdownName = "Zoroark-Hisui", nameEn = "Zoroark-Hisui", nameFr = "Zoroark de Hisui",
            types = listOf(PokemonType.NORMAL, PokemonType.GHOST),
            baseStats = BaseStats(55, 100, 60, 125, 60, 110),
            abilities = listOf("Illusion"),
            notableMoves = listOf("Bitter Malice", "Hyper Voice", "Shadow Ball", "Flamethrower", "Focus Blast", "U-turn", "Nasty Plot", "Taunt", "Will-O-Wisp", "Trick", "Protect"),
            category = SpeciesCategory.NORMAL, baseSpeciesKey = "zoroark", weightKg = 73.0
        ),
        PokemonSpecies(
            id = 730, slug = "primarina", showdownName = "Primarina", nameEn = "Primarina", nameFr = "Oratoria",
            types = listOf(PokemonType.WATER, PokemonType.FAIRY),
            baseStats = BaseStats(80, 74, 74, 126, 116, 60),
            abilities = listOf("Liquid Voice", "Torrent"),
            notableMoves = listOf("Hyper Voice", "Moonblast", "Sparkling Aria", "Dazzling Gleam", "Ice Beam", "Icy Wind", "Energy Ball", "Psychic Noise", "Haze", "Perish Song", "Flip Turn", "Calm Mind", "Protect"),
            category = SpeciesCategory.NORMAL, weightKg = 44.0
        ),
        PokemonSpecies(
            id = 6, slug = "charizard", showdownName = "Charizard", nameEn = "Charizard", nameFr = "Dracaufeu",
            types = listOf(PokemonType.FIRE, PokemonType.FLYING),
            baseStats = BaseStats(78, 84, 78, 109, 85, 100),
            abilities = listOf("Blaze", "Solar Power"),
            notableMoves = listOf("Heat Wave", "Flamethrower", "Overheat", "Weather Ball", "Solar Beam", "Air Slash", "Hurricane", "Dragon Pulse", "Dragon Dance", "Flare Blitz", "Dragon Claw", "Earthquake", "Roost", "Tailwind", "Protect"),
            category = SpeciesCategory.NORMAL, weightKg = 90.5,
            megaForm = MegaFormInfo(
                megaSlug = "charizard-mega-y", megaId = 10035, nameFr = "Méga-Dracaufeu Y", nameEn = "Mega Charizard Y",
                megaStone = "Charizardite Y", types = listOf(PokemonType.FIRE, PokemonType.FLYING),
                baseStats = BaseStats(78, 104, 78, 159, 115, 100), ability = "Drought"
            ),
            megaForms = listOf(
                MegaFormInfo(
                    megaSlug = "charizard-mega-y", megaId = 10035, nameFr = "Méga-Dracaufeu Y", nameEn = "Mega Charizard Y",
                    megaStone = "Charizardite Y", types = listOf(PokemonType.FIRE, PokemonType.FLYING),
                    baseStats = BaseStats(78, 104, 78, 159, 115, 100), ability = "Drought"
                ),
                MegaFormInfo(
                    megaSlug = "charizard-mega-x", megaId = 10034, nameFr = "Méga-Dracaufeu X", nameEn = "Mega Charizard X",
                    megaStone = "Charizardite X", types = listOf(PokemonType.FIRE, PokemonType.DRAGON),
                    baseStats = BaseStats(78, 130, 111, 130, 85, 100), ability = "Tough Claws"
                )
            )
        ),
        PokemonSpecies(
            id = 448, slug = "lucario", showdownName = "Lucario", nameEn = "Lucario", nameFr = "Lucario",
            types = listOf(PokemonType.FIGHTING, PokemonType.STEEL),
            baseStats = BaseStats(70, 110, 70, 115, 70, 90),
            abilities = listOf("Inner Focus", "Justified", "Steadfast"),
            notableMoves = listOf("Close Combat", "Meteor Mash", "Bullet Punch", "Extreme Speed", "Aura Sphere", "Flash Cannon", "Vacuum Wave", "Ice Punch", "Crunch", "Swords Dance", "Nasty Plot", "Protect"),
            category = SpeciesCategory.NORMAL, weightKg = 54.0,
            megaForm = MegaFormInfo(
                megaSlug = "lucario-mega", megaId = 10059, nameFr = "Méga-Lucario", nameEn = "Mega Lucario",
                megaStone = "Lucarionite", types = listOf(PokemonType.FIGHTING, PokemonType.STEEL),
                baseStats = BaseStats(70, 145, 88, 140, 70, 112), ability = "Adaptability"
            )
        ),
        PokemonSpecies(
            id = 94, slug = "gengar", showdownName = "Gengar", nameEn = "Gengar", nameFr = "Ectoplasma",
            types = listOf(PokemonType.GHOST, PokemonType.POISON),
            baseStats = BaseStats(60, 65, 60, 130, 75, 110),
            abilities = listOf("Cursed Body"),
            notableMoves = listOf("Shadow Ball", "Sludge Bomb", "Dazzling Gleam", "Focus Blast", "Icy Wind", "Encore", "Taunt", "Will-O-Wisp", "Perish Song", "Destiny Bond", "Trick Room", "Protect"),
            category = SpeciesCategory.NORMAL, weightKg = 40.5,
            megaForm = MegaFormInfo(
                megaSlug = "gengar-mega", megaId = 10038, nameFr = "Méga-Ectoplasma", nameEn = "Mega Gengar",
                megaStone = "Gengarite", types = listOf(PokemonType.GHOST, PokemonType.POISON),
                baseStats = BaseStats(60, 65, 80, 170, 95, 130), ability = "Shadow Tag"
            )
        ),
        PokemonSpecies(
            id = 115, slug = "kangaskhan", showdownName = "Kangaskhan", nameEn = "Kangaskhan", nameFr = "Kangourex",
            types = listOf(PokemonType.NORMAL),
            baseStats = BaseStats(105, 95, 80, 40, 80, 90),
            abilities = listOf("Inner Focus", "Scrappy"),
            notableMoves = listOf("Fake Out", "Double-Edge", "Return", "Sucker Punch", "Low Kick", "Ice Punch", "Fire Punch", "Crunch", "Earthquake", "Protect"),
            category = SpeciesCategory.NORMAL, inGen9Dex = false, weightKg = 80.0,
            megaForm = MegaFormInfo(
                megaSlug = "kangaskhan-mega", megaId = 10039, nameFr = "Méga-Kangourex", nameEn = "Mega Kangaskhan",
                megaStone = "Kangaskhanite", types = listOf(PokemonType.NORMAL),
                baseStats = BaseStats(105, 125, 100, 60, 100, 100), ability = "Parental Bond"
            )
        ),
        PokemonSpecies(
            id = 303, slug = "mawile", showdownName = "Mawile", nameEn = "Mawile", nameFr = "Mysdibule",
            types = listOf(PokemonType.STEEL, PokemonType.FAIRY),
            baseStats = BaseStats(50, 85, 85, 55, 55, 50),
            abilities = listOf("Intimidate"),
            notableMoves = listOf("Play Rough", "Iron Head", "Sucker Punch", "Ice Punch", "Fire Punch", "Rock Slide", "Swords Dance", "Protect", "Taunt"),
            category = SpeciesCategory.NORMAL, inGen9Dex = false, weightKg = 11.5,
            megaForm = MegaFormInfo(
                megaSlug = "mawile-mega", megaId = 10052, nameFr = "Méga-Mysdibule", nameEn = "Mega Mawile",
                megaStone = "Mawilite", types = listOf(PokemonType.STEEL, PokemonType.FAIRY),
                baseStats = BaseStats(50, 105, 125, 55, 95, 50), ability = "Huge Power"
            )
        ),
        PokemonSpecies(
            id = 9, slug = "blastoise", showdownName = "Blastoise", nameEn = "Blastoise", nameFr = "Tortank",
            types = listOf(PokemonType.WATER),
            baseStats = BaseStats(79, 83, 100, 85, 105, 78),
            abilities = listOf("Torrent"),
            notableMoves = listOf("Water Spout", "Hydro Pump", "Ice Beam", "Aura Sphere", "Dark Pulse", "Fake Out", "Follow Me", "Rapid Spin", "Shell Smash", "Yawn", "Haze", "Protect"),
            category = SpeciesCategory.NORMAL, weightKg = 85.5,
            megaForm = MegaFormInfo(
                megaSlug = "blastoise-mega", megaId = 10036, nameFr = "Méga-Tortank", nameEn = "Mega Blastoise",
                megaStone = "Blastoisinite", types = listOf(PokemonType.WATER),
                baseStats = BaseStats(79, 103, 120, 135, 115, 78), ability = "Mega Launcher"
            )
        ),
        PokemonSpecies(
            id = 379, slug = "registeel", showdownName = "Registeel", nameEn = "Registeel", nameFr = "Registeel",
            types = listOf(PokemonType.STEEL),
            baseStats = BaseStats(80, 75, 150, 75, 150, 50),
            abilities = listOf("Clear Body"),
            notableMoves = listOf("Body Press", "Heavy Slam", "Iron Defense", "Thunder Wave", "Ice Punch", "Stealth Rock", "Rest", "Protect"),
            category = SpeciesCategory.SUB_LEGENDARY, weightKg = 205.0
        ),
        PokemonSpecies(
            id = 895, slug = "regidrago", showdownName = "Regidrago", nameEn = "Regidrago", nameFr = "Regidrago",
            types = listOf(PokemonType.DRAGON),
            baseStats = BaseStats(200, 100, 50, 100, 50, 80),
            abilities = listOf("Dragon's Maw"),
            notableMoves = listOf("Dragon Energy", "Draco Meteor", "Dragon Pulse", "Earth Power", "Scale Shot", "Protect"),
            category = SpeciesCategory.SUB_LEGENDARY, weightKg = 200.0
        ),
        PokemonSpecies(
            id = 639, slug = "terrakion", showdownName = "Terrakion", nameEn = "Terrakion", nameFr = "Terrakium",
            types = listOf(PokemonType.ROCK, PokemonType.FIGHTING),
            baseStats = BaseStats(91, 129, 90, 72, 90, 108),
            abilities = listOf("Justified"),
            notableMoves = listOf("Rock Slide", "Close Combat", "Sacred Sword", "Stone Edge", "Earthquake", "Quick Guard", "Swords Dance", "Protect"),
            category = SpeciesCategory.SUB_LEGENDARY, weightKg = 260.0
        ),
        PokemonSpecies(
            id = 638, slug = "cobalion", showdownName = "Cobalion", nameEn = "Cobalion", nameFr = "Cobaltium",
            types = listOf(PokemonType.STEEL, PokemonType.FIGHTING),
            baseStats = BaseStats(91, 90, 129, 90, 72, 108),
            abilities = listOf("Justified"),
            notableMoves = listOf("Close Combat", "Sacred Sword", "Body Press", "Iron Head", "Iron Defense", "Volt Switch", "Taunt", "Thunder Wave", "Quick Guard", "Stealth Rock", "Protect"),
            category = SpeciesCategory.SUB_LEGENDARY, weightKg = 250.0
        ),
        PokemonSpecies(
            id = 727, slug = "incineroar", showdownName = "Incineroar", nameEn = "Incineroar", nameFr = "Félinferno",
            types = listOf(PokemonType.FIRE, PokemonType.DARK),
            baseStats = BaseStats(95, 115, 90, 80, 90, 60),
            abilities = listOf("Intimidate", "Blaze"),
            notableMoves = listOf("Fake Out", "Flare Blitz", "Knock Off", "Parting Shot", "Will-O-Wisp", "Taunt", "Protect", "U-turn", "Snarl", "Helping Hand", "Drain Punch", "Close Combat"),
            category = SpeciesCategory.NORMAL, weightKg = 83.0
        ),
        PokemonSpecies(
            id = 812, slug = "rillaboom", showdownName = "Rillaboom", nameEn = "Rillaboom", nameFr = "Gorythmic",
            types = listOf(PokemonType.GRASS),
            baseStats = BaseStats(100, 125, 90, 60, 70, 85),
            abilities = listOf("Grassy Surge", "Overgrow"),
            notableMoves = listOf("Fake Out", "Grassy Glide", "Wood Hammer", "U-turn", "High Horsepower", "Protect", "Knock Off", "Drain Punch", "Low Kick", "Swords Dance", "Taunt"),
            category = SpeciesCategory.NORMAL, weightKg = 90.0
        ),
        PokemonSpecies(
            id = 591, slug = "amoonguss", showdownName = "Amoonguss", nameEn = "Amoonguss", nameFr = "Gaulet",
            types = listOf(PokemonType.GRASS, PokemonType.POISON),
            baseStats = BaseStats(114, 85, 70, 85, 80, 30),
            abilities = listOf("Regenerator"),
            notableMoves = listOf("Spore", "Rage Powder", "Pollen Puff", "Protect", "Clear Smog", "Sludge Bomb", "Giga Drain", "Foul Play", "Leaf Storm"),
            category = SpeciesCategory.NORMAL, weightKg = 10.5
        ),
        PokemonSpecies(
            id = 10191, slug = "urshifu-rapid-strike", showdownName = "Urshifu-Rapid-Strike", nameEn = "Urshifu-Rapid-Strike", nameFr = "Shifours Mille Poings",
            types = listOf(PokemonType.FIGHTING, PokemonType.WATER),
            baseStats = BaseStats(100, 130, 100, 63, 60, 97),
            abilities = listOf("Unseen Fist"),
            notableMoves = listOf("Surging Strikes", "Close Combat", "Aqua Jet", "U-turn", "Detect", "Ice Spinner", "Ice Punch", "Thunder Punch", "Drain Punch", "Taunt", "Bulk Up", "Swords Dance", "Coaching"),
            category = SpeciesCategory.SUB_LEGENDARY, baseSpeciesKey = "urshifu", weightKg = 105.0
        ),
        PokemonSpecies(
            id = 892, slug = "urshifu-single-strike", showdownName = "Urshifu", nameEn = "Urshifu-Single-Strike", nameFr = "Shifours Poing Final",
            types = listOf(PokemonType.FIGHTING, PokemonType.DARK),
            baseStats = BaseStats(100, 130, 100, 63, 60, 97),
            abilities = listOf("Unseen Fist"),
            notableMoves = listOf("Wicked Blow", "Close Combat", "Sucker Punch", "Detect", "Iron Head", "U-turn", "Poison Jab", "Drain Punch", "Fire Punch", "Thunder Punch", "Taunt", "Bulk Up", "Swords Dance"),
            category = SpeciesCategory.SUB_LEGENDARY, baseSpeciesKey = "urshifu", weightKg = 105.0
        ),
        PokemonSpecies(
            id = 987, slug = "flutter-mane", showdownName = "Flutter Mane", nameEn = "Flutter Mane", nameFr = "Flotte-Mèche",
            types = listOf(PokemonType.GHOST, PokemonType.FAIRY),
            baseStats = BaseStats(55, 55, 55, 135, 135, 135),
            abilities = listOf("Protosynthesis"),
            notableMoves = listOf("Moonblast", "Shadow Ball", "Dazzling Gleam", "Icy Wind", "Protect", "Taunt", "Thunderbolt", "Power Gem", "Energy Ball", "Mystical Fire", "Calm Mind", "Trick Room", "Perish Song", "Substitute"),
            category = SpeciesCategory.PARADOX, baseSpeciesKey = "flutter-mane", weightKg = 4.0
        ),
        PokemonSpecies(
            id = 992, slug = "iron-hands", showdownName = "Iron Hands", nameEn = "Iron Hands", nameFr = "Paume-de-Fer",
            types = listOf(PokemonType.FIGHTING, PokemonType.ELECTRIC),
            baseStats = BaseStats(154, 140, 108, 50, 68, 50),
            abilities = listOf("Quark Drive"),
            notableMoves = listOf("Fake Out", "Drain Punch", "Wild Charge", "Low Kick", "Heavy Slam", "Volt Switch", "Close Combat", "Ice Punch", "Fire Punch", "Thunder Punch", "Swords Dance", "Protect"),
            category = SpeciesCategory.PARADOX, baseSpeciesKey = "iron-hands", weightKg = 380.7
        ),
        PokemonSpecies(
            id = 1021, slug = "raging-bolt", showdownName = "Raging Bolt", nameEn = "Raging Bolt", nameFr = "Ire-Foudre",
            types = listOf(PokemonType.ELECTRIC, PokemonType.DRAGON),
            baseStats = BaseStats(125, 73, 91, 137, 89, 75),
            abilities = listOf("Protosynthesis"),
            notableMoves = listOf("Thunderclap", "Draco Meteor", "Thunderbolt", "Snarl", "Protect", "Calm Mind", "Dragon Pulse", "Volt Switch", "Electroweb", "Weather Ball", "Taunt"),
            category = SpeciesCategory.PARADOX, baseSpeciesKey = "raging-bolt", weightKg = 480.0
        ),
        PokemonSpecies(
            id = 641, slug = "tornadus", showdownName = "Tornadus", nameEn = "Tornadus", nameFr = "Boréas",
            types = listOf(PokemonType.FLYING),
            baseStats = BaseStats(79, 115, 70, 125, 80, 111),
            abilities = listOf("Prankster"),
            notableMoves = listOf("Bleakwind Storm", "Tailwind", "Taunt", "Protect", "Icy Wind", "Hurricane", "Heat Wave", "Weather Ball", "Rain Dance", "Sunny Day", "Snowscape", "U-turn"),
            category = SpeciesCategory.SUB_LEGENDARY, weightKg = 63.0
        ),
        PokemonSpecies(
            id = 547, slug = "whimsicott", showdownName = "Whimsicott", nameEn = "Whimsicott", nameFr = "Farfaduvet",
            types = listOf(PokemonType.GRASS, PokemonType.FAIRY),
            baseStats = BaseStats(60, 67, 85, 77, 75, 116),
            abilities = listOf("Prankster"),
            notableMoves = listOf("Tailwind", "Moonblast", "Encore", "Light Screen", "Helping Hand", "Taunt", "Energy Ball", "Dazzling Gleam", "Sunny Day", "Protect", "Trick Room"),
            category = SpeciesCategory.NORMAL, weightKg = 6.6
        ),
        PokemonSpecies(
            id = 1002, slug = "chien-pao", showdownName = "Chien-Pao", nameEn = "Chien-Pao", nameFr = "Baojian",
            types = listOf(PokemonType.DARK, PokemonType.ICE),
            baseStats = BaseStats(80, 120, 80, 90, 65, 135),
            abilities = listOf("Sword of Ruin"),
            notableMoves = listOf("Icicle Crash", "Sucker Punch", "Ice Shard", "Sacred Sword", "Protect", "Ice Spinner", "Crunch", "Throat Chop", "Swords Dance", "Haze", "Ruination"),
            category = SpeciesCategory.SUB_LEGENDARY, baseSpeciesKey = "chien-pao", weightKg = 152.2
        ),
        PokemonSpecies(
            id = 1004, slug = "chi-yu", showdownName = "Chi-Yu", nameEn = "Chi-Yu", nameFr = "Yuyu",
            types = listOf(PokemonType.DARK, PokemonType.FIRE),
            baseStats = BaseStats(55, 80, 80, 135, 120, 100),
            abilities = listOf("Beads of Ruin"),
            notableMoves = listOf("Heat Wave", "Dark Pulse", "Overheat", "Snarl", "Flamethrower", "Protect", "Fire Blast", "Nasty Plot", "Taunt", "Will-O-Wisp", "Ruination"),
            category = SpeciesCategory.SUB_LEGENDARY, baseSpeciesKey = "chi-yu", weightKg = 4.9
        ),
        PokemonSpecies(
            id = 1003, slug = "ting-lu", showdownName = "Ting-Lu", nameEn = "Ting-Lu", nameFr = "Dinglu",
            types = listOf(PokemonType.DARK, PokemonType.GROUND),
            baseStats = BaseStats(155, 110, 125, 55, 80, 45),
            abilities = listOf("Vessel of Ruin"),
            notableMoves = listOf("Stomping Tantrum", "Ruination", "Heavy Slam", "Stealth Rock", "Snarl", "Protect", "Earthquake", "Rock Slide", "Throat Chop", "Spikes", "Taunt"),
            category = SpeciesCategory.SUB_LEGENDARY, baseSpeciesKey = "ting-lu", weightKg = 699.7
        ),
        PokemonSpecies(
            id = 645, slug = "landorus", showdownName = "Landorus", nameEn = "Landorus-Incarnate", nameFr = "Démétéros Avatar",
            types = listOf(PokemonType.GROUND, PokemonType.FLYING),
            baseStats = BaseStats(89, 125, 90, 115, 80, 101),
            abilities = listOf("Sheer Force"),
            notableMoves = listOf("Earth Power", "Sludge Bomb", "Sandsear Storm", "Protect", "Substitute", "Psychic", "Focus Blast", "Weather Ball", "U-turn", "Rock Slide", "Taunt"),
            category = SpeciesCategory.SUB_LEGENDARY, baseSpeciesKey = "landorus", weightKg = 68.0
        ),
        PokemonSpecies(
            id = 10021, slug = "landorus-therian", showdownName = "Landorus-Therian", nameEn = "Landorus-Therian", nameFr = "Démétéros Totémique",
            types = listOf(PokemonType.GROUND, PokemonType.FLYING),
            baseStats = BaseStats(89, 145, 90, 105, 80, 91),
            abilities = listOf("Intimidate"),
            notableMoves = listOf("Earthquake", "U-turn", "Rock Slide", "Stealth Rock", "Stomping Tantrum", "Taunt", "Stone Edge", "Crunch", "Swords Dance", "Protect"),
            category = SpeciesCategory.SUB_LEGENDARY, baseSpeciesKey = "landorus", weightKg = 68.0
        ),
        PokemonSpecies(
            id = 10273, slug = "ogerpon-wellspring", showdownName = "Ogerpon-Wellspring", nameEn = "Ogerpon-Wellspring", nameFr = "Ogerpon Masque du Puits",
            types = listOf(PokemonType.GRASS, PokemonType.WATER),
            baseStats = BaseStats(80, 120, 84, 60, 96, 110),
            abilities = listOf("Water Absorb", "Embody Aspect (Wellspring)"),
            notableMoves = listOf("Ivy Cudgel (Water)", "Horn Leech", "Follow Me", "Spiky Shield", "Swords Dance", "U-turn", "Wood Hammer", "Power Whip", "Knock Off", "Play Rough", "Encore", "Taunt"),
            category = SpeciesCategory.SUB_LEGENDARY, baseSpeciesKey = "ogerpon", weightKg = 39.8
        ),
        PokemonSpecies(
            id = 10274, slug = "ogerpon-hearthflame", showdownName = "Ogerpon-Hearthflame", nameEn = "Ogerpon-Hearthflame", nameFr = "Ogerpon Masque du Fourneau",
            types = listOf(PokemonType.GRASS, PokemonType.FIRE),
            baseStats = BaseStats(80, 120, 84, 60, 96, 110),
            abilities = listOf("Mold Breaker", "Embody Aspect (Hearthflame)"),
            notableMoves = listOf("Ivy Cudgel (Fire)", "Wood Hammer", "Follow Me", "Spiky Shield", "Swords Dance", "Horn Leech", "Stomping Tantrum", "U-turn", "Encore"),
            category = SpeciesCategory.SUB_LEGENDARY, baseSpeciesKey = "ogerpon", weightKg = 39.8
        ),
        PokemonSpecies(
            id = 10275, slug = "ogerpon-cornerstone", showdownName = "Ogerpon-Cornerstone", nameEn = "Ogerpon-Cornerstone", nameFr = "Ogerpon Masque de la Pierre",
            types = listOf(PokemonType.GRASS, PokemonType.ROCK),
            baseStats = BaseStats(80, 120, 84, 60, 96, 110),
            abilities = listOf("Sturdy", "Embody Aspect (Cornerstone)"),
            notableMoves = listOf("Ivy Cudgel (Rock)", "Power Whip", "Follow Me", "Spiky Shield", "Horn Leech", "Swords Dance", "Stomping Tantrum", "U-turn"),
            category = SpeciesCategory.SUB_LEGENDARY, baseSpeciesKey = "ogerpon", weightKg = 39.8
        ),
        PokemonSpecies(
            id = 981, slug = "farigiraf", showdownName = "Farigiraf", nameEn = "Farigiraf", nameFr = "Farigiraf",
            types = listOf(PokemonType.NORMAL, PokemonType.PSYCHIC),
            baseStats = BaseStats(120, 90, 70, 110, 70, 60),
            abilities = listOf("Armor Tail"),
            notableMoves = listOf("Psychic Noise", "Dazzling Gleam", "Trick Room", "Helping Hand", "Foul Play", "Protect", "Psychic", "Hyper Voice", "Thunderbolt", "Energy Ball", "Calm Mind", "Reflect", "Light Screen"),
            category = SpeciesCategory.NORMAL, weightKg = 160.0
        ),
        PokemonSpecies(
            id = 10186, slug = "indeedee-f", showdownName = "Indeedee-F", nameEn = "Indeedee-F", nameFr = "Wimessir-F",
            types = listOf(PokemonType.PSYCHIC, PokemonType.NORMAL),
            baseStats = BaseStats(70, 55, 65, 95, 105, 85),
            abilities = listOf("Psychic Surge"),
            notableMoves = listOf("Follow Me", "Trick Room", "Helping Hand", "Psychic", "Dazzling Gleam", "Hyper Voice", "Shadow Ball", "Protect", "Reflect", "Light Screen"),
            category = SpeciesCategory.NORMAL, baseSpeciesKey = "indeedee", weightKg = 28.0
        ),
        PokemonSpecies(
            id = 1018, slug = "archaludon", showdownName = "Archaludon", nameEn = "Archaludon", nameFr = "Pondralugon",
            types = listOf(PokemonType.STEEL, PokemonType.DRAGON),
            baseStats = BaseStats(90, 105, 130, 125, 65, 85),
            abilities = listOf("Stamina", "Sturdy"),
            notableMoves = listOf("Electro Shot", "Flash Cannon", "Body Press", "Draco Meteor", "Dragon Pulse", "Snarl", "Thunderbolt", "Dark Pulse", "Stealth Rock", "Protect", "Iron Defense"),
            category = SpeciesCategory.NORMAL, weightKg = 60.0
        ),
        PokemonSpecies(
            id = 279, slug = "pelipper", showdownName = "Pelipper", nameEn = "Pelipper", nameFr = "Bekipan",
            types = listOf(PokemonType.WATER, PokemonType.FLYING),
            baseStats = BaseStats(60, 50, 100, 95, 70, 65),
            abilities = listOf("Drizzle"),
            notableMoves = listOf("Weather Ball", "Hurricane", "Wide Guard", "Tailwind", "Protect", "U-turn", "Muddy Water", "Hydro Pump", "Ice Beam", "Icy Wind", "Roost"),
            category = SpeciesCategory.NORMAL, weightKg = 28.0
        ),
        PokemonSpecies(
            id = 1000, slug = "gholdengo", showdownName = "Gholdengo", nameEn = "Gholdengo", nameFr = "Gromago",
            types = listOf(PokemonType.STEEL, PokemonType.GHOST),
            baseStats = BaseStats(87, 60, 95, 133, 91, 84),
            abilities = listOf("Good as Gold"),
            notableMoves = listOf("Make It Rain", "Shadow Ball", "Nasty Plot", "Protect", "Recover", "Thunderbolt", "Focus Blast", "Dazzling Gleam", "Power Gem", "Flash Cannon", "Trick", "Thunder Wave"),
            category = SpeciesCategory.NORMAL, weightKg = 30.0
        ),
        PokemonSpecies(
            id = 983, slug = "kingambit", showdownName = "Kingambit", nameEn = "Kingambit", nameFr = "Scalpereur",
            types = listOf(PokemonType.DARK, PokemonType.STEEL),
            baseStats = BaseStats(100, 135, 120, 60, 85, 50),
            abilities = listOf("Supreme Overlord", "Defiant"),
            notableMoves = listOf("Kowtow Cleave", "Sucker Punch", "Iron Head", "Swords Dance", "Protect", "Low Kick", "Brick Break", "Throat Chop", "Stealth Rock"),
            category = SpeciesCategory.NORMAL, weightKg = 120.0
        ),
        PokemonSpecies(
            id = 149, slug = "dragonite", showdownName = "Dragonite", nameEn = "Dragonite", nameFr = "Dracolosse",
            types = listOf(PokemonType.DRAGON, PokemonType.FLYING),
            baseStats = BaseStats(91, 134, 95, 100, 100, 80),
            abilities = listOf("Multiscale", "Inner Focus"),
            notableMoves = listOf("Extreme Speed", "Scale Shot", "Earthquake", "Dragon Dance", "Ice Spinner", "Roost", "Ice Punch", "Fire Punch", "Thunder Punch", "Low Kick", "Stomping Tantrum", "Tailwind", "Haze", "Protect", "Dragon Claw", "Outrage"),
            category = SpeciesCategory.NORMAL, weightKg = 210.0
        ),
        PokemonSpecies(
            id = 887, slug = "dragapult", showdownName = "Dragapult", nameEn = "Dragapult", nameFr = "Lanssorien",
            types = listOf(PokemonType.DRAGON, PokemonType.GHOST),
            baseStats = BaseStats(88, 120, 75, 100, 75, 142),
            abilities = listOf("Clear Body", "Infiltrator"),
            notableMoves = listOf("Dragon Darts", "Shadow Ball", "U-turn", "Will-O-Wisp", "Draco Meteor", "Flamethrower", "Thunderbolt", "Hydro Pump", "Sucker Punch", "Dragon Dance", "Phantom Force", "Protect"),
            category = SpeciesCategory.NORMAL, weightKg = 50.0
        ),
        PokemonSpecies(
            id = 10272, slug = "ursaluna-bloodmoon", showdownName = "Ursaluna-Bloodmoon", nameEn = "Ursaluna-Bloodmoon", nameFr = "Ursaking Lune Vermeille",
            types = listOf(PokemonType.GROUND, PokemonType.NORMAL),
            baseStats = BaseStats(113, 70, 120, 135, 65, 52),
            abilities = listOf("Mind's Eye"),
            notableMoves = listOf("Blood Moon", "Earth Power", "Hyper Voice", "Vacuum Wave", "Protect", "Calm Mind", "Moonlight", "Yawn", "Snarl"),
            category = SpeciesCategory.NORMAL, baseSpeciesKey = "ursaluna", weightKg = 333.0
        ),
        PokemonSpecies(
            id = 901, slug = "ursaluna", showdownName = "Ursaluna", nameEn = "Ursaluna", nameFr = "Ursaking",
            types = listOf(PokemonType.GROUND, PokemonType.NORMAL),
            baseStats = BaseStats(130, 140, 105, 45, 80, 50),
            abilities = listOf("Guts", "Bulletproof"),
            notableMoves = listOf("Facade", "Headlong Rush", "Earthquake", "Protect", "Drain Punch", "Ice Punch", "Fire Punch", "Thunder Punch", "Crunch", "Swords Dance", "Bulk Up"),
            category = SpeciesCategory.NORMAL, weightKg = 290.0
        ),
        PokemonSpecies(
            id = 903, slug = "sneasler", showdownName = "Sneasler", nameEn = "Sneasler", nameFr = "Farfurex",
            types = listOf(PokemonType.FIGHTING, PokemonType.POISON),
            baseStats = BaseStats(80, 130, 60, 40, 80, 120),
            abilities = listOf("Unburden"),
            notableMoves = listOf("Dire Claw", "Close Combat", "Fake Out", "Acrobatics", "Protect", "U-turn", "Throat Chop", "Swords Dance", "Taunt", "Coaching"),
            category = SpeciesCategory.NORMAL, weightKg = 43.0
        ),
        PokemonSpecies(
            id = 979, slug = "annihilape", showdownName = "Annihilape", nameEn = "Annihilape", nameFr = "Courrousinge",
            types = listOf(PokemonType.FIGHTING, PokemonType.GHOST),
            baseStats = BaseStats(110, 115, 80, 50, 90, 90),
            abilities = listOf("Defiant", "Vital Spirit"),
            notableMoves = listOf("Rage Fist", "Drain Punch", "Bulk Up", "Protect", "Close Combat", "Taunt", "Ice Punch", "Fire Punch", "Thunder Punch", "U-turn", "Coaching", "Stealth Rock"),
            category = SpeciesCategory.NORMAL, weightKg = 56.0
        ),
        PokemonSpecies(
            id = 977, slug = "dondozo", showdownName = "Dondozo", nameEn = "Dondozo", nameFr = "Oyacata",
            types = listOf(PokemonType.WATER),
            baseStats = BaseStats(150, 100, 115, 65, 65, 35),
            abilities = listOf("Unaware"),
            notableMoves = listOf("Wave Crash", "Earthquake", "Protect", "Substitute", "Body Press", "Heavy Slam", "Yawn", "Rest", "Liquidation"),
            category = SpeciesCategory.NORMAL, weightKg = 220.0
        ),
        PokemonSpecies(
            id = 978, slug = "tatsugiri", showdownName = "Tatsugiri", nameEn = "Tatsugiri", nameFr = "Nigirigon",
            types = listOf(PokemonType.DRAGON, PokemonType.WATER),
            baseStats = BaseStats(68, 50, 60, 120, 95, 82),
            abilities = listOf("Commander", "Storm Drain"),
            notableMoves = listOf("Draco Meteor", "Muddy Water", "Icy Wind", "Protect", "Rapid Spin", "Dragon Pulse", "Hydro Pump", "Surf", "Taunt", "Helping Hand"),
            category = SpeciesCategory.NORMAL, weightKg = 8.0
        ),
        PokemonSpecies(
            id = 324, slug = "torkoal", showdownName = "Torkoal", nameEn = "Torkoal", nameFr = "Chartor",
            types = listOf(PokemonType.FIRE),
            baseStats = BaseStats(70, 85, 140, 85, 70, 20),
            abilities = listOf("Drought"),
            notableMoves = listOf("Eruption", "Heat Wave", "Earth Power", "Protect", "Clear Smog", "Rapid Spin", "Weather Ball", "Solar Beam", "Body Press", "Lava Plume", "Yawn", "Helping Hand", "Stealth Rock"),
            category = SpeciesCategory.NORMAL, weightKg = 80.4
        ),
        PokemonSpecies(
            id = 233, slug = "porygon2", showdownName = "Porygon2", nameEn = "Porygon2", nameFr = "Porygon2",
            types = listOf(PokemonType.NORMAL),
            baseStats = BaseStats(85, 80, 90, 105, 95, 60),
            abilities = listOf("Download", "Trace"),
            notableMoves = listOf("Trick Room", "Ice Beam", "Thunderbolt", "Recover", "Tera Blast", "Shadow Ball", "Foul Play", "Protect", "Icy Wind", "Discharge"),
            category = SpeciesCategory.NORMAL, weightKg = 32.5
        ),
        PokemonSpecies(
            id = 861, slug = "grimmsnarl", showdownName = "Grimmsnarl", nameEn = "Grimmsnarl", nameFr = "Angoliath",
            types = listOf(PokemonType.DARK, PokemonType.FAIRY),
            baseStats = BaseStats(95, 120, 65, 95, 75, 60),
            abilities = listOf("Prankster"),
            notableMoves = listOf("Reflect", "Light Screen", "Spirit Break", "Parting Shot", "Thunder Wave", "Fake Out", "Sucker Punch", "Taunt", "Foul Play", "Bulk Up", "Play Rough"),
            category = SpeciesCategory.NORMAL, weightKg = 61.0
        ),
        PokemonSpecies(
            id = 35, slug = "clefairy", showdownName = "Clefairy", nameEn = "Clefairy", nameFr = "Mélofée",
            types = listOf(PokemonType.FAIRY),
            baseStats = BaseStats(70, 45, 48, 60, 65, 35),
            abilities = listOf("Friend Guard"),
            notableMoves = listOf("Follow Me", "Helping Hand", "Protect", "Moonblast", "Icy Wind", "Encore", "Light Screen", "Reflect", "Moonlight", "Wish"),
            category = SpeciesCategory.NORMAL, weightKg = 7.5
        ),
        PokemonSpecies(
            id = 637, slug = "volcarona", showdownName = "Volcarona", nameEn = "Volcarona", nameFr = "Pyrax",
            types = listOf(PokemonType.BUG, PokemonType.FIRE),
            baseStats = BaseStats(85, 60, 65, 135, 105, 100),
            abilities = listOf("Flame Body"),
            notableMoves = listOf("Heat Wave", "Quiver Dance", "Giga Drain", "Bug Buzz", "Rage Powder", "Protect", "Fiery Dance", "Flamethrower", "Overheat", "Will-O-Wisp", "Tailwind", "Morning Sun"),
            category = SpeciesCategory.NORMAL, weightKg = 46.0
        ),
        PokemonSpecies(
            id = 984, slug = "great-tusk", showdownName = "Great Tusk", nameEn = "Great Tusk", nameFr = "Fort-Ivoire",
            types = listOf(PokemonType.GROUND, PokemonType.FIGHTING),
            baseStats = BaseStats(115, 131, 131, 53, 53, 87),
            abilities = listOf("Protosynthesis"),
            notableMoves = listOf("Headlong Rush", "Close Combat", "Rapid Spin", "Ice Spinner", "Knock Off", "Stealth Rock", "Earthquake", "Body Press", "Rock Slide", "Bulk Up", "Protect"),
            category = SpeciesCategory.PARADOX, baseSpeciesKey = "great-tusk", weightKg = 320.0
        ),
        PokemonSpecies(
            id = 1006, slug = "iron-valiant", showdownName = "Iron Valiant", nameEn = "Iron Valiant", nameFr = "Garde-de-Fer",
            types = listOf(PokemonType.FAIRY, PokemonType.FIGHTING),
            baseStats = BaseStats(74, 130, 90, 120, 60, 116),
            abilities = listOf("Quark Drive"),
            notableMoves = listOf("Moonblast", "Close Combat", "Spirit Break", "Wide Guard", "Encore", "Knock Off", "Aura Sphere", "Thunderbolt", "Shadow Ball", "Psyshock", "Ice Punch", "Calm Mind", "Swords Dance", "Coaching", "Protect", "Destiny Bond"),
            category = SpeciesCategory.PARADOX, baseSpeciesKey = "iron-valiant", weightKg = 35.0
        ),
        PokemonSpecies(
            id = 991, slug = "iron-bundle", showdownName = "Iron Bundle", nameEn = "Iron Bundle", nameFr = "Hotte-de-Fer",
            types = listOf(PokemonType.ICE, PokemonType.WATER),
            baseStats = BaseStats(56, 80, 114, 124, 60, 136),
            abilities = listOf("Quark Drive"),
            notableMoves = listOf("Freeze-Dry", "Hydro Pump", "Icy Wind", "Protect", "Flip Turn", "Ice Beam", "Blizzard", "Encore", "Taunt", "Aurora Veil", "Substitute"),
            category = SpeciesCategory.PARADOX, baseSpeciesKey = "iron-bundle", weightKg = 11.0
        ),
        PokemonSpecies(
            id = 1009, slug = "walking-wake", showdownName = "Walking Wake", nameEn = "Walking Wake", nameFr = "Serpente-Eau",
            types = listOf(PokemonType.WATER, PokemonType.DRAGON),
            baseStats = BaseStats(99, 83, 91, 125, 83, 109),
            abilities = listOf("Protosynthesis"),
            notableMoves = listOf("Hydro Steam", "Draco Meteor", "Flamethrower", "Snarl", "Protect", "Dragon Pulse", "Weather Ball", "Flip Turn", "Hurricane", "Agility"),
            category = SpeciesCategory.PARADOX, baseSpeciesKey = "walking-wake", weightKg = 280.0
        ),
        PokemonSpecies(
            id = 1020, slug = "gouging-fire", showdownName = "Gouging Fire", nameEn = "Gouging Fire", nameFr = "Feu-Perçant",
            types = listOf(PokemonType.FIRE, PokemonType.DRAGON),
            baseStats = BaseStats(105, 115, 121, 65, 93, 91),
            abilities = listOf("Protosynthesis"),
            notableMoves = listOf("Flare Blitz", "Breaking Swipe", "Dragon Dance", "Earthquake", "Protect", "Dragon Claw", "Scale Shot", "Heat Crash", "Morning Sun"),
            category = SpeciesCategory.PARADOX, baseSpeciesKey = "gouging-fire", weightKg = 590.0
        ),
        PokemonSpecies(
            id = 934, slug = "garganacl", showdownName = "Garganacl", nameEn = "Garganacl", nameFr = "Gigansel",
            types = listOf(PokemonType.ROCK),
            baseStats = BaseStats(100, 100, 130, 45, 90, 35),
            abilities = listOf("Purifying Salt", "Sturdy"),
            notableMoves = listOf("Salt Cure", "Recover", "Wide Guard", "Body Press", "Protect", "Iron Defense", "Heavy Slam", "Earthquake", "Stealth Rock", "Ice Punch", "Fire Punch"),
            category = SpeciesCategory.NORMAL, weightKg = 240.0
        ),
        PokemonSpecies(
            id = 970, slug = "glimmora", showdownName = "Glimmora", nameEn = "Glimmora", nameFr = "Floréclat",
            types = listOf(PokemonType.ROCK, PokemonType.POISON),
            baseStats = BaseStats(83, 55, 90, 130, 81, 86),
            abilities = listOf("Toxic Debris"),
            notableMoves = listOf("Mortal Spin", "Power Gem", "Sludge Bomb", "Earth Power", "Stealth Rock", "Meteor Beam", "Energy Ball", "Dazzling Gleam", "Spiky Shield", "Spikes", "Toxic Spikes", "Protect"),
            category = SpeciesCategory.NORMAL, weightKg = 45.0
        ),
        PokemonSpecies(
            id = 485, slug = "heatran", showdownName = "Heatran", nameEn = "Heatran", nameFr = "Heatran",
            types = listOf(PokemonType.FIRE, PokemonType.STEEL),
            baseStats = BaseStats(91, 90, 106, 130, 106, 77),
            abilities = listOf("Flash Fire"),
            notableMoves = listOf("Heat Wave", "Magma Storm", "Earth Power", "Flash Cannon", "Protect", "Stealth Rock", "Taunt", "Flamethrower", "Overheat", "Lava Plume", "Dragon Pulse", "Will-O-Wisp", "Substitute"),
            category = SpeciesCategory.SUB_LEGENDARY, weightKg = 430.0
        ),
        PokemonSpecies(
            id = 488, slug = "cresselia", showdownName = "Cresselia", nameEn = "Cresselia", nameFr = "Cresselia",
            types = listOf(PokemonType.PSYCHIC),
            baseStats = BaseStats(120, 70, 110, 75, 120, 85),
            abilities = listOf("Levitate"),
            notableMoves = listOf("Trick Room", "Lunar Blessing", "Ice Beam", "Moonblast", "Helping Hand", "Psychic", "Icy Wind", "Calm Mind", "Thunder Wave", "Light Screen", "Reflect", "Protect"),
            category = SpeciesCategory.SUB_LEGENDARY, weightKg = 85.6
        ),
        PokemonSpecies(
            id = 10009, slug = "rotom-wash", showdownName = "Rotom-Wash", nameEn = "Rotom-Wash", nameFr = "Motisma Lavage",
            types = listOf(PokemonType.ELECTRIC, PokemonType.WATER),
            baseStats = BaseStats(50, 65, 107, 105, 107, 86),
            abilities = listOf("Levitate"),
            notableMoves = listOf("Volt Switch", "Hydro Pump", "Will-O-Wisp", "Thunderbolt", "Protect", "Electroweb", "Nasty Plot", "Trick", "Thunder Wave", "Helping Hand"),
            category = SpeciesCategory.NORMAL, baseSpeciesKey = "rotom", weightKg = 0.3
        ),
        PokemonSpecies(
            id = 10008, slug = "rotom-heat", showdownName = "Rotom-Heat", nameEn = "Rotom-Heat", nameFr = "Motisma Chaleur",
            types = listOf(PokemonType.ELECTRIC, PokemonType.FIRE),
            baseStats = BaseStats(50, 65, 107, 105, 107, 86),
            abilities = listOf("Levitate"),
            notableMoves = listOf("Overheat", "Volt Switch", "Will-O-Wisp", "Thunderbolt", "Protect", "Electroweb", "Nasty Plot", "Trick", "Thunder Wave"),
            category = SpeciesCategory.NORMAL, baseSpeciesKey = "rotom", weightKg = 0.3
        ),
        PokemonSpecies(
            id = 423, slug = "gastrodon", showdownName = "Gastrodon", nameEn = "Gastrodon", nameFr = "Tritosor",
            types = listOf(PokemonType.WATER, PokemonType.GROUND),
            baseStats = BaseStats(111, 83, 68, 92, 82, 39),
            abilities = listOf("Storm Drain"),
            notableMoves = listOf("Earth Power", "Ice Beam", "Recover", "Clear Smog", "Protect", "Scald", "Muddy Water", "Icy Wind", "Yawn", "Sludge Bomb", "Helping Hand", "Stealth Rock"),
            category = SpeciesCategory.NORMAL, weightKg = 29.9
        ),
        PokemonSpecies(
            id = 26, slug = "raichu", showdownName = "Raichu", nameEn = "Raichu", nameFr = "Raichu",
            types = listOf(PokemonType.ELECTRIC),
            baseStats = BaseStats(60, 90, 55, 90, 80, 110),
            abilities = listOf("Lightning Rod", "Static"),
            notableMoves = listOf("Fake Out", "Nuzzle", "Volt Switch", "Encore", "Electroweb", "Protect", "Thunderbolt", "Volt Tackle", "Grass Knot", "Focus Blast", "Endeavor", "Feint", "Helping Hand"),
            category = SpeciesCategory.NORMAL, weightKg = 30.0
        ),
        PokemonSpecies(
            id = 968, slug = "orthworm", showdownName = "Orthworm", nameEn = "Orthworm", nameFr = "Ferdeter",
            types = listOf(PokemonType.STEEL),
            baseStats = BaseStats(70, 85, 145, 60, 55, 65),
            abilities = listOf("Earth Eater"),
            notableMoves = listOf("Body Press", "Heavy Slam", "Iron Defense", "Protect", "Stealth Rock", "Earthquake", "Rock Slide", "Helping Hand"),
            category = SpeciesCategory.NORMAL, weightKg = 310.0
        ),
        PokemonSpecies(
            id = 927, slug = "dachsbun", showdownName = "Dachsbun", nameEn = "Dachsbun", nameFr = "Briochien",
            types = listOf(PokemonType.FAIRY),
            baseStats = BaseStats(57, 80, 115, 50, 80, 95),
            abilities = listOf("Well-Baked Body"),
            notableMoves = listOf("Body Press", "Play Rough", "Snarl", "Protect", "Helping Hand", "Yawn", "Wish", "Stomping Tantrum"),
            category = SpeciesCategory.NORMAL, weightKg = 14.9
        ),
        PokemonSpecies(
            id = 998, slug = "baxcalibur", showdownName = "Baxcalibur", nameEn = "Baxcalibur", nameFr = "Glaivodo",
            types = listOf(PokemonType.DRAGON, PokemonType.ICE),
            baseStats = BaseStats(115, 145, 92, 75, 86, 87),
            abilities = listOf("Thermal Exchange"),
            notableMoves = listOf("Glaive Rush", "Icicle Crash", "Ice Shard", "Earthquake", "Dragon Dance", "Protect", "Icicle Spear", "Scale Shot", "High Horsepower", "Brick Break"),
            category = SpeciesCategory.NORMAL, weightKg = 210.0
        ),
        PokemonSpecies(
            id = 10104, slug = "ninetales-alola", showdownName = "Ninetales-Alola", nameEn = "Ninetales-Alola", nameFr = "Feunard d'Alola",
            types = listOf(PokemonType.ICE, PokemonType.FAIRY),
            baseStats = BaseStats(73, 67, 75, 81, 100, 109),
            abilities = listOf("Snow Warning"),
            notableMoves = listOf("Blizzard", "Freeze-Dry", "Moonblast", "Icy Wind", "Encore", "Protect", "Aurora Veil", "Dazzling Gleam", "Weather Ball", "Helping Hand", "Nasty Plot"),
            category = SpeciesCategory.NORMAL, baseSpeciesKey = "ninetales", weightKg = 19.9
        ),
        PokemonSpecies(
            id = 10167, slug = "weezing-galar", showdownName = "Weezing-Galar", nameEn = "Weezing-Galar", nameFr = "Smogogo de Galar",
            types = listOf(PokemonType.POISON, PokemonType.FAIRY),
            baseStats = BaseStats(65, 90, 120, 85, 70, 60),
            abilities = listOf("Neutralizing Gas", "Levitate"),
            notableMoves = listOf("Dazzling Gleam", "Sludge Bomb", "Will-O-Wisp", "Defog", "Protect", "Taunt", "Clear Smog", "Flamethrower", "Toxic Spikes", "Toxic"),
            category = SpeciesCategory.NORMAL, baseSpeciesKey = "weezing", weightKg = 16.0
        ),
        PokemonSpecies(
            id = 10229, slug = "arcanine-hisui", showdownName = "Arcanine-Hisui", nameEn = "Arcanine-Hisui", nameFr = "Arcanin de Hisui",
            types = listOf(PokemonType.FIRE, PokemonType.ROCK),
            baseStats = BaseStats(95, 115, 80, 95, 80, 90),
            abilities = listOf("Intimidate", "Flash Fire"),
            notableMoves = listOf("Flare Blitz", "Rock Slide", "Extreme Speed", "Protect", "Will-O-Wisp", "Close Combat", "Snarl", "Helping Hand", "Stealth Rock"),
            category = SpeciesCategory.NORMAL, baseSpeciesKey = "arcanine", weightKg = 168.0
        ),
        PokemonSpecies(
            id = 472, slug = "gliscor", showdownName = "Gliscor", nameEn = "Gliscor", nameFr = "Scorvol",
            types = listOf(PokemonType.GROUND, PokemonType.FLYING),
            baseStats = BaseStats(75, 95, 125, 45, 75, 95),
            abilities = listOf("Poison Heal"),
            notableMoves = listOf("Earthquake", "Knock Off", "Spikes", "Protect", "U-turn", "Stealth Rock", "Toxic", "Facade", "Swords Dance", "Dual Wingbeat", "Tailwind", "Taunt"),
            category = SpeciesCategory.NORMAL, weightKg = 42.5
        ),
        PokemonSpecies(
            id = 823, slug = "corviknight", showdownName = "Corviknight", nameEn = "Corviknight", nameFr = "Corvaillus",
            types = listOf(PokemonType.FLYING, PokemonType.STEEL),
            baseStats = BaseStats(98, 87, 105, 53, 85, 67),
            abilities = listOf("Pressure"),
            notableMoves = listOf("Brave Bird", "Body Press", "U-turn", "Roost", "Defog", "Tailwind", "Iron Head", "Iron Defense", "Bulk Up", "Taunt", "Protect"),
            category = SpeciesCategory.NORMAL, weightKg = 75.0
        ),
        PokemonSpecies(
            id = 980, slug = "clodsire", showdownName = "Clodsire", nameEn = "Clodsire", nameFr = "Terraiste",
            types = listOf(PokemonType.POISON, PokemonType.GROUND),
            baseStats = BaseStats(130, 75, 60, 45, 100, 20),
            abilities = listOf("Water Absorb", "Unaware"),
            notableMoves = listOf("Earthquake", "Recover", "Spikes", "Stealth Rock", "Toxic Spikes", "Toxic", "Poison Jab", "Haze", "Yawn", "Protect"),
            category = SpeciesCategory.NORMAL, weightKg = 223.0
        ),
        PokemonSpecies(
            id = 748, slug = "toxapex", showdownName = "Toxapex", nameEn = "Toxapex", nameFr = "Prédastérie",
            types = listOf(PokemonType.POISON, PokemonType.WATER),
            baseStats = BaseStats(50, 63, 152, 53, 142, 35),
            abilities = listOf("Regenerator"),
            notableMoves = listOf("Scald", "Recover", "Toxic Spikes", "Wide Guard", "Protect", "Toxic", "Haze", "Sludge Bomb", "Surf", "Ice Beam"),
            category = SpeciesCategory.NORMAL, weightKg = 14.5
        ),
        PokemonSpecies(
            id = 663, slug = "talonflame", showdownName = "Talonflame", nameEn = "Talonflame", nameFr = "Flambusard",
            types = listOf(PokemonType.FIRE, PokemonType.FLYING),
            baseStats = BaseStats(78, 81, 71, 74, 69, 126),
            abilities = listOf("Gale Wings", "Flame Body"),
            notableMoves = listOf("Tailwind", "Brave Bird", "Flare Blitz", "Will-O-Wisp", "Taunt", "U-turn", "Feint", "Quick Guard", "Roost", "Overheat", "Protect"),
            category = SpeciesCategory.NORMAL, weightKg = 24.5
        ),
        PokemonSpecies(
            id = 198, slug = "murkrow", showdownName = "Murkrow", nameEn = "Murkrow", nameFr = "Cornèbre",
            types = listOf(PokemonType.DARK, PokemonType.FLYING),
            baseStats = BaseStats(60, 85, 42, 85, 42, 91),
            abilities = listOf("Prankster"),
            notableMoves = listOf("Tailwind", "Foul Play", "Taunt", "Snarl", "Protect", "Haze", "Sunny Day", "Rain Dance", "Thunder Wave", "Brave Bird"),
            category = SpeciesCategory.NORMAL, weightKg = 2.1
        ),
        PokemonSpecies(
            id = 143, slug = "snorlax", showdownName = "Snorlax", nameEn = "Snorlax", nameFr = "Ronflex",
            types = listOf(PokemonType.NORMAL),
            baseStats = BaseStats(160, 110, 65, 65, 110, 30),
            abilities = listOf("Thick Fat"),
            notableMoves = listOf("Double-Edge", "Body Slam", "High Horsepower", "Heavy Slam", "Protect", "Facade", "Earthquake", "Ice Punch", "Fire Punch", "Crunch", "Yawn", "Rest"),
            category = SpeciesCategory.NORMAL, weightKg = 460.0
        ),
        PokemonSpecies(
            id = 131, slug = "lapras", showdownName = "Lapras", nameEn = "Lapras", nameFr = "Lokhlass",
            types = listOf(PokemonType.WATER, PokemonType.ICE),
            baseStats = BaseStats(130, 85, 80, 85, 95, 60),
            abilities = listOf("Water Absorb"),
            notableMoves = listOf("Freeze-Dry", "Hydro Pump", "Ice Beam", "Blizzard", "Ice Shard", "Protect", "Helping Hand", "Perish Song", "Thunderbolt", "Icy Wind"),
            category = SpeciesCategory.NORMAL, weightKg = 220.0
        ),
        PokemonSpecies(
            id = 646, slug = "kyurem", showdownName = "Kyurem", nameEn = "Kyurem", nameFr = "Kyurem",
            types = listOf(PokemonType.DRAGON, PokemonType.ICE),
            baseStats = BaseStats(125, 130, 90, 130, 90, 95),
            abilities = listOf("Pressure"),
            notableMoves = listOf("Freeze-Dry", "Ice Beam", "Blizzard", "Earth Power", "Draco Meteor", "Scale Shot", "Icicle Spear", "Dragon Dance", "Flash Cannon", "Protect", "Substitute"),
            category = SpeciesCategory.SUB_LEGENDARY, weightKg = 325.0
        ),
        PokemonSpecies(
            id = 894, slug = "regieleki", showdownName = "Regieleki", nameEn = "Regieleki", nameFr = "Regieleki",
            types = listOf(PokemonType.ELECTRIC),
            baseStats = BaseStats(80, 100, 50, 100, 50, 200),
            abilities = listOf("Transistor"),
            notableMoves = listOf("Electroweb", "Volt Switch", "Thunderbolt", "Protect", "Rapid Spin", "Light Screen", "Reflect", "Tera Blast", "Extreme Speed"),
            category = SpeciesCategory.SUB_LEGENDARY, weightKg = 145.0
        ),
        PokemonSpecies(
            id = 445, slug = "garchomp", showdownName = "Garchomp", nameEn = "Garchomp", nameFr = "Carchacrok",
            types = listOf(PokemonType.DRAGON, PokemonType.GROUND),
            baseStats = BaseStats(108, 130, 95, 80, 85, 102),
            abilities = listOf("Rough Skin"),
            notableMoves = listOf("Earthquake", "Dragon Claw", "Scale Shot", "Rock Slide", "Swords Dance", "Protect", "Stomping Tantrum", "Liquidation", "Iron Head", "Stealth Rock", "Spikes", "Draco Meteor", "Flamethrower"),
            category = SpeciesCategory.NORMAL, weightKg = 95.0,
            megaForm = MegaFormInfo(
                megaSlug = "garchomp-mega", megaId = 10058, nameFr = "Méga-Carchacrok", nameEn = "Mega Garchomp",
                megaStone = "Garchompite", types = listOf(PokemonType.DRAGON, PokemonType.GROUND),
                baseStats = BaseStats(108, 170, 115, 120, 95, 92), ability = "Sand Force"
            )
        ),
        PokemonSpecies(
            id = 248, slug = "tyranitar", showdownName = "Tyranitar", nameEn = "Tyranitar", nameFr = "Tyranocif",
            types = listOf(PokemonType.ROCK, PokemonType.DARK),
            baseStats = BaseStats(100, 134, 110, 95, 100, 61),
            abilities = listOf("Sand Stream"),
            notableMoves = listOf("Rock Slide", "Knock Off", "Low Kick", "Stealth Rock", "Protect", "Crunch", "Stone Edge", "Earthquake", "Ice Punch", "Fire Punch", "Dragon Dance", "Snarl", "Taunt"),
            category = SpeciesCategory.NORMAL, weightKg = 202.0,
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
            notableMoves = listOf("Earthquake", "High Horsepower", "Iron Head", "Rapid Spin", "Rock Slide", "Protect", "Swords Dance", "Stealth Rock"),
            category = SpeciesCategory.NORMAL, weightKg = 40.4
        ),
        PokemonSpecies(
            id = 3, slug = "venusaur", showdownName = "Venusaur", nameEn = "Venusaur", nameFr = "Florizarre",
            types = listOf(PokemonType.GRASS, PokemonType.POISON),
            baseStats = BaseStats(80, 82, 83, 100, 100, 80),
            abilities = listOf("Chlorophyll", "Overgrow"),
            notableMoves = listOf("Sludge Bomb", "Energy Ball", "Earth Power", "Protect", "Giga Drain", "Leaf Storm", "Weather Ball", "Sleep Powder", "Leech Seed", "Synthesis"),
            category = SpeciesCategory.NORMAL, weightKg = 100.0,
            megaForm = MegaFormInfo(
                megaSlug = "venusaur-mega", megaId = 10033, nameFr = "Méga-Florizarre", nameEn = "Mega Venusaur",
                megaStone = "Venusaurite", types = listOf(PokemonType.GRASS, PokemonType.POISON),
                baseStats = BaseStats(80, 100, 123, 122, 120, 80), ability = "Thick Fat"
            )
        ),

        // === MEGA / HOENN & NATIONAL DEX ICONS ===
        PokemonSpecies(
            id = 373, slug = "salamence", showdownName = "Salamence", nameEn = "Salamence", nameFr = "Drattak",
            types = listOf(PokemonType.DRAGON, PokemonType.FLYING),
            baseStats = BaseStats(95, 135, 80, 110, 80, 100),
            abilities = listOf("Intimidate"),
            notableMoves = listOf("Double-Edge", "Draco Meteor", "Earthquake", "Dragon Dance", "Tailwind", "Protect", "Hyper Voice", "Flamethrower", "Heat Wave", "Hurricane", "Dual Wingbeat", "Roost", "Dragon Claw"),
            category = SpeciesCategory.NORMAL, weightKg = 102.6,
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
            notableMoves = listOf("Double-Edge", "Hyper Voice", "Earthquake", "Dragon Dance", "Protect", "Roost", "Draco Meteor", "Flamethrower", "Tailwind"),
            category = SpeciesCategory.MEGA, baseSpeciesKey = "salamence", inGen9Dex = false, weightKg = 112.6
        ),
        PokemonSpecies(
            id = 376, slug = "metagross", showdownName = "Metagross", nameEn = "Metagross", nameFr = "Métalosse",
            types = listOf(PokemonType.STEEL, PokemonType.PSYCHIC),
            baseStats = BaseStats(80, 135, 130, 95, 90, 70),
            abilities = listOf("Clear Body"),
            notableMoves = listOf("Meteor Mash", "Heavy Slam", "Stomping Tantrum", "Bullet Punch", "Ice Punch", "Protect", "Zen Headbutt", "Psychic Fangs", "Earthquake", "Thunder Punch", "Rock Slide", "Stealth Rock"),
            category = SpeciesCategory.NORMAL, weightKg = 550.0,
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
            notableMoves = listOf("Meteor Mash", "Bullet Punch", "Stomping Tantrum", "Protect", "Ice Punch", "Zen Headbutt", "Earthquake", "Thunder Punch", "Heavy Slam"),
            category = SpeciesCategory.MEGA, baseSpeciesKey = "metagross", inGen9Dex = false, weightKg = 942.9
        ),
        PokemonSpecies(
            id = 260, slug = "swampert", showdownName = "Swampert", nameEn = "Swampert", nameFr = "Laggron",
            types = listOf(PokemonType.WATER, PokemonType.GROUND),
            baseStats = BaseStats(100, 110, 90, 85, 90, 60),
            abilities = listOf("Torrent"),
            notableMoves = listOf("Earthquake", "Liquidation", "Flip Turn", "Stealth Rock", "Ice Beam", "Ice Punch", "Protect", "Wide Guard", "Yawn", "Knock Off", "Waterfall"),
            category = SpeciesCategory.NORMAL, weightKg = 81.9,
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
            notableMoves = listOf("Waterfall", "Liquidation", "Earthquake", "Flip Turn", "Ice Punch", "Protect", "Rock Slide"),
            category = SpeciesCategory.MEGA, baseSpeciesKey = "swampert", inGen9Dex = false, weightKg = 102.0
        ),
        PokemonSpecies(
            id = 257, slug = "blaziken", showdownName = "Blaziken", nameEn = "Blaziken", nameFr = "Braségali",
            types = listOf(PokemonType.FIRE, PokemonType.FIGHTING),
            baseStats = BaseStats(80, 120, 70, 110, 70, 80),
            abilities = listOf("Speed Boost", "Blaze"),
            notableMoves = listOf("Flare Blitz", "Close Combat", "Swords Dance", "Protect", "U-turn", "Detect", "Overheat", "Rock Slide", "Knock Off", "Thunder Punch"),
            category = SpeciesCategory.NORMAL, weightKg = 52.0,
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
            notableMoves = listOf("Heat Wave", "Flamethrower", "Solar Beam", "Weather Ball", "Air Slash", "Overheat", "Protect", "Roost", "Tailwind"),
            category = SpeciesCategory.MEGA, baseSpeciesKey = "charizard", inGen9Dex = false, weightKg = 100.5
        ),
        PokemonSpecies(
            id = 10039, slug = "kangaskhan-mega", showdownName = "Kangaskhan-Mega", nameEn = "Mega Kangaskhan", nameFr = "Méga-Kangourex",
            types = listOf(PokemonType.NORMAL),
            baseStats = BaseStats(105, 125, 100, 60, 100, 100),
            abilities = listOf("Parental Bond"),
            notableMoves = listOf("Fake Out", "Double-Edge", "Return", "Sucker Punch", "Low Kick", "Ice Punch", "Crunch", "Protect"),
            category = SpeciesCategory.MEGA, baseSpeciesKey = "kangaskhan", inGen9Dex = false, weightKg = 100.0
        ),
        PokemonSpecies(
            id = 10052, slug = "mawile-mega", showdownName = "Mawile-Mega", nameEn = "Mega Mawile", nameFr = "Méga-Mysdibule",
            types = listOf(PokemonType.STEEL, PokemonType.FAIRY),
            baseStats = BaseStats(50, 105, 125, 55, 95, 50),
            abilities = listOf("Huge Power"),
            notableMoves = listOf("Play Rough", "Sucker Punch", "Iron Head", "Swords Dance", "Ice Punch", "Fire Punch", "Protect"),
            category = SpeciesCategory.MEGA, baseSpeciesKey = "mawile", inGen9Dex = false, weightKg = 23.5
        ),
        PokemonSpecies(
            id = 10088, slug = "lopunny-mega", showdownName = "Lopunny-Mega", nameEn = "Mega Lopunny", nameFr = "Méga-Lockpin",
            types = listOf(PokemonType.NORMAL, PokemonType.FIGHTING),
            baseStats = BaseStats(65, 136, 94, 54, 96, 135),
            abilities = listOf("Scrappy"),
            notableMoves = listOf("Fake Out", "Close Combat", "High Jump Kick", "Return", "U-turn", "Ice Punch", "Encore", "Protect"),
            category = SpeciesCategory.MEGA, baseSpeciesKey = "lopunny", inGen9Dex = false, weightKg = 28.3
        ),
        PokemonSpecies(
            id = 10046, slug = "scizor-mega", showdownName = "Scizor-Mega", nameEn = "Mega Scizor", nameFr = "Méga-Cizayox",
            types = listOf(PokemonType.BUG, PokemonType.STEEL),
            baseStats = BaseStats(70, 150, 140, 65, 100, 75),
            abilities = listOf("Technician"),
            notableMoves = listOf("Bullet Punch", "U-turn", "Close Combat", "Knock Off", "Swords Dance", "Roost", "Dual Wingbeat", "Protect"),
            category = SpeciesCategory.MEGA, baseSpeciesKey = "scizor", inGen9Dex = false, weightKg = 125.0
        ),
        PokemonSpecies(
            id = 10038, slug = "gengar-mega", showdownName = "Gengar-Mega", nameEn = "Mega Gengar", nameFr = "Méga-Ectoplasma",
            types = listOf(PokemonType.GHOST, PokemonType.POISON),
            baseStats = BaseStats(60, 65, 80, 170, 95, 130),
            abilities = listOf("Shadow Tag"),
            notableMoves = listOf("Shadow Ball", "Sludge Bomb", "Focus Blast", "Dazzling Gleam", "Icy Wind", "Perish Song", "Will-O-Wisp", "Protect", "Taunt", "Encore"),
            category = SpeciesCategory.MEGA, baseSpeciesKey = "gengar", inGen9Dex = false, weightKg = 40.5
        ),
        PokemonSpecies(
            id = 10079, slug = "rayquaza-mega", showdownName = "Rayquaza-Mega", nameEn = "Mega Rayquaza", nameFr = "Méga-Rayquaza",
            types = listOf(PokemonType.DRAGON, PokemonType.FLYING),
            baseStats = BaseStats(105, 180, 100, 180, 100, 115),
            abilities = listOf("Delta Stream"),
            notableMoves = listOf("Dragon Ascent", "Extreme Speed", "Swords Dance", "Earthquake", "V-create", "Draco Meteor", "Protect"),
            category = SpeciesCategory.MEGA, baseSpeciesKey = "rayquaza", inGen9Dex = false, weightKg = 392.0
        ),
        PokemonSpecies(
            id = 212, slug = "scizor", showdownName = "Scizor", nameEn = "Scizor", nameFr = "Cizayox",
            types = listOf(PokemonType.BUG, PokemonType.STEEL),
            baseStats = BaseStats(70, 130, 100, 55, 80, 65),
            abilities = listOf("Technician", "Swarm"),
            notableMoves = listOf("Bullet Punch", "U-turn", "Close Combat", "Knock Off", "Swords Dance", "Protect", "Dual Wingbeat", "Roost", "Tailwind", "Feint"),
            category = SpeciesCategory.NORMAL, weightKg = 118.0,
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
            abilities = listOf("Trace", "Synchronize"),
            notableMoves = listOf("Moonblast", "Psychic", "Dazzling Gleam", "Hyper Voice", "Expanding Force", "Trick Room", "Calm Mind", "Mystical Fire", "Energy Ball", "Shadow Ball", "Thunderbolt", "Icy Wind", "Protect"),
            category = SpeciesCategory.NORMAL, weightKg = 48.4,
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
            notableMoves = listOf("Psychic", "Earth Power", "Ice Beam", "Flamethrower", "Thunderbolt", "Stealth Rock", "Spikes", "U-turn", "Will-O-Wisp", "Taunt", "Tailwind", "Trick Room", "Fake Out", "Helping Hand", "Protect"),
            category = SpeciesCategory.MYTHICAL, weightKg = 4.0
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

    fun findBySlug(slug: String): PokemonSpecies? = bySlug[slug.trim().lowercase()]

    fun findByName(name: String): PokemonSpecies? = byNormalizedName[normalizeKey(name)]

    fun findBySlugOrName(query: String): PokemonSpecies? = findBySlug(query) ?: findByName(query)

    fun embeddedIndexEntries(): List<PokedexIndexEntry> = EMBEDDED_SPECIES.map {
        PokedexIndexEntry(
            id = it.id,
            slug = it.slug,
            nameEn = it.nameEn,
            nameFr = it.nameFr,
            types = it.types,
            abilities = it.abilities,
            category = it.category,
            inGen9Dex = it.inGen9Dex,
            generation = it.generation,
            isEmbedded = true
        )
    }
}
