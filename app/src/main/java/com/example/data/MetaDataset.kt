package com.example.data

import com.example.model.Nature
import com.example.model.PokemonType
import com.example.model.StatSpread

enum class MetaArchetype(val labelFr: String) {
    HYPER_OFFENSE("Hyper Offense"),
    BALANCE("Balance"),
    BULKY_OFFENSE("Bulky Offense"),
    STALL("Stall"),
    TRICK_ROOM("Distorsion"),
    WEATHER("Météo")
}

data class MetaThreatEntry(
    val slug: String,
    val usagePercent: Double,
    val archetype: MetaArchetype,
    val item: String,
    val ability: String,
    val teraType: PokemonType,
    val nature: Nature,
    val evs: StatSpread,
    val moves: List<String>,
    val isAntiMetaPick: Boolean = false
)

/**
 * Competitive Meta reference dataset spanning Pokémon Champions (Reg M-D), VGC Reg I/G/H,
 * BSS, Smogon OU/UU/Ubers, and Mega/National.
 * ThreatAndRecommenderEngine filters every entry strictly through RegulationEngine
 * and merges live usage overrides from [MetaRepository] when available.
 */
object MetaDataset {

    val ALL_META_ENTRIES: List<MetaThreatEntry> = listOf(
        // === RESTRICTED TITANS ===
        MetaThreatEntry("calyrex-shadow", 38.4, MetaArchetype.HYPER_OFFENSE, "Focus Sash", "As One (Spectrier)", PokemonType.FAIRY, Nature.TIMID, StatSpread(4, 0, 0, 252, 0, 252), listOf("Astral Barrage", "Psychic", "Draining Kiss", "Protect")),
        MetaThreatEntry("miraidon", 36.2, MetaArchetype.HYPER_OFFENSE, "Choice Specs", "Hadron Engine", PokemonType.FAIRY, Nature.TIMID, StatSpread(4, 0, 0, 252, 0, 252), listOf("Electro Drift", "Draco Meteor", "Volt Switch", "Dazzling Gleam")),
        MetaThreatEntry("calyrex-ice", 31.8, MetaArchetype.TRICK_ROOM, "Clear Amulet", "As One (Glastrier)", PokemonType.FIRE, Nature.BRAVE, StatSpread(252, 252, 0, 0, 4, 0), listOf("Glacial Lance", "High Horsepower", "Trick Room", "Protect")),
        MetaThreatEntry("koraidon", 27.5, MetaArchetype.WEATHER, "Clear Amulet", "Orichalcum Pulse", PokemonType.FIRE, Nature.JOLLY, StatSpread(4, 252, 0, 0, 0, 252), listOf("Collision Course", "Flare Blitz", "Dragon Claw", "Protect")),
        MetaThreatEntry("kyogre", 24.1, MetaArchetype.WEATHER, "Mystic Water", "Drizzle", PokemonType.GRASS, Nature.MODEST, StatSpread(108, 0, 4, 252, 4, 140), listOf("Water Spout", "Origin Pulse", "Ice Beam", "Protect")),
        MetaThreatEntry("zamazenta-crowned", 22.9, MetaArchetype.BULKY_OFFENSE, "Rusted Shield", "Dauntless Shield", PokemonType.DRAGON, Nature.IMPISH, StatSpread(252, 0, 156, 0, 4, 96), listOf("Body Press", "Heavy Slam", "Wide Guard", "Protect")),
        MetaThreatEntry("zacian-crowned", 18.6, MetaArchetype.HYPER_OFFENSE, "Rusted Sword", "Intrepid Sword", PokemonType.FAIRY, Nature.JOLLY, StatSpread(4, 252, 0, 0, 0, 252), listOf("Behemoth Blade", "Play Rough", "Sacred Sword", "Protect")),
        MetaThreatEntry("terapagos", 17.4, MetaArchetype.BALANCE, "Leftovers", "Tera Shell", PokemonType.NORMAL, Nature.MODEST, StatSpread(252, 0, 100, 156, 0, 0), listOf("Tera Starstorm", "Earth Power", "Calm Mind", "Protect")),
        MetaThreatEntry("groudon", 15.2, MetaArchetype.WEATHER, "Clear Amulet", "Drought", PokemonType.FIRE, Nature.ADAMANT, StatSpread(252, 252, 0, 0, 4, 0), listOf("Precipice Blades", "Heat Wave", "High Horsepower", "Protect")),
        MetaThreatEntry("lunala", 13.8, MetaArchetype.TRICK_ROOM, "Power Herb", "Shadow Shield", PokemonType.FAIRY, Nature.MODEST, StatSpread(220, 0, 36, 252, 0, 0), listOf("Shadow Ball", "Moonblast", "Meteor Beam", "Wide Guard")),
        MetaThreatEntry("rayquaza", 8.9, MetaArchetype.BULKY_OFFENSE, "Clear Amulet", "Air Lock", PokemonType.NORMAL, Nature.ADAMANT, StatSpread(4, 252, 0, 0, 0, 252), listOf("Dragon Ascent", "Extreme Speed", "Swords Dance", "Protect"), isAntiMetaPick = true),
        MetaThreatEntry("ho-oh", 7.4, MetaArchetype.STALL, "Heavy-Duty Boots", "Regenerator", PokemonType.GRASS, Nature.ADAMANT, StatSpread(252, 116, 4, 0, 136, 0), listOf("Sacred Fire", "Brave Bird", "Recover", "Protect"), isAntiMetaPick = true),

        // === CORE META STAPLES (CHAMPIONS M-D / VGC / BSS / OU) ===
        MetaThreatEntry("incineroar", 54.6, MetaArchetype.BALANCE, "Safety Goggles", "Intimidate", PokemonType.GHOST, Nature.CAREFUL, StatSpread(244, 4, 156, 0, 92, 12), listOf("Fake Out", "Flare Blitz", "Knock Off", "Parting Shot")),
        MetaThreatEntry("urshifu-rapid-strike", 42.3, MetaArchetype.BULKY_OFFENSE, "Choice Scarf", "Unseen Fist", PokemonType.WATER, Nature.ADAMANT, StatSpread(4, 252, 0, 0, 0, 252), listOf("Surging Strikes", "Close Combat", "Aqua Jet", "U-turn")),
        MetaThreatEntry("flutter-mane", 39.7, MetaArchetype.HYPER_OFFENSE, "Booster Energy", "Protosynthesis", PokemonType.FAIRY, Nature.TIMID, StatSpread(4, 0, 0, 252, 0, 252), listOf("Moonblast", "Shadow Ball", "Icy Wind", "Protect")),
        MetaThreatEntry("rillaboom", 37.5, MetaArchetype.BALANCE, "Assault Vest", "Grassy Surge", PokemonType.FIRE, Nature.ADAMANT, StatSpread(252, 116, 4, 0, 132, 4), listOf("Fake Out", "Grassy Glide", "Wood Hammer", "U-turn")),
        MetaThreatEntry("amoonguss", 34.1, MetaArchetype.BALANCE, "Rocky Helmet", "Regenerator", PokemonType.WATER, Nature.RELAXED, StatSpread(236, 0, 156, 0, 116, 0), listOf("Spore", "Rage Powder", "Pollen Puff", "Protect")),
        MetaThreatEntry("raging-bolt", 29.4, MetaArchetype.BULKY_OFFENSE, "Assault Vest", "Protosynthesis", PokemonType.FAIRY, Nature.MODEST, StatSpread(244, 0, 4, 252, 4, 4), listOf("Thunderclap", "Draco Meteor", "Thunderbolt", "Snarl")),
        MetaThreatEntry("tornadus", 28.6, MetaArchetype.HYPER_OFFENSE, "Covert Cloak", "Prankster", PokemonType.DARK, Nature.TIMID, StatSpread(252, 0, 4, 0, 0, 252), listOf("Bleakwind Storm", "Tailwind", "Taunt", "Protect")),
        MetaThreatEntry("chien-pao", 26.8, MetaArchetype.HYPER_OFFENSE, "Focus Sash", "Sword of Ruin", PokemonType.GHOST, Nature.JOLLY, StatSpread(4, 252, 0, 0, 0, 252), listOf("Icicle Crash", "Sucker Punch", "Sacred Sword", "Protect")),
        MetaThreatEntry("whimsicott", 25.3, MetaArchetype.HYPER_OFFENSE, "Covert Cloak", "Prankster", PokemonType.GHOST, Nature.TIMID, StatSpread(252, 0, 4, 0, 0, 252), listOf("Tailwind", "Moonblast", "Encore", "Light Screen")),
        MetaThreatEntry("landorus", 24.7, MetaArchetype.BULKY_OFFENSE, "Life Orb", "Sheer Force", PokemonType.POISON, Nature.TIMID, StatSpread(4, 0, 0, 252, 0, 252), listOf("Earth Power", "Sludge Bomb", "Sandsear Storm", "Protect")),
        MetaThreatEntry("chi-yu", 23.2, MetaArchetype.HYPER_OFFENSE, "Choice Scarf", "Beads of Ruin", PokemonType.GHOST, Nature.MODEST, StatSpread(4, 0, 0, 252, 0, 252), listOf("Heat Wave", "Dark Pulse", "Overheat", "Snarl")),
        MetaThreatEntry("ogerpon-wellspring", 22.8, MetaArchetype.BALANCE, "Wellspring Mask", "Water Absorb", PokemonType.WATER, Nature.JOLLY, StatSpread(4, 252, 0, 0, 0, 252), listOf("Ivy Cudgel (Water)", "Horn Leech", "Follow Me", "Spiky Shield")),
        MetaThreatEntry("iron-hands", 21.5, MetaArchetype.TRICK_ROOM, "Assault Vest", "Quark Drive", PokemonType.WATER, Nature.BRAVE, StatSpread(140, 252, 0, 0, 116, 0), listOf("Fake Out", "Drain Punch", "Wild Charge", "Heavy Slam")),
        MetaThreatEntry("farigiraf", 19.8, MetaArchetype.TRICK_ROOM, "Electric Seed", "Armor Tail", PokemonType.FAIRY, Nature.BOLD, StatSpread(252, 0, 164, 0, 92, 0), listOf("Psychic Noise", "Dazzling Gleam", "Trick Room", "Helping Hand"), isAntiMetaPick = true),
        MetaThreatEntry("archaludon", 24.4, MetaArchetype.WEATHER, "Assault Vest", "Stamina", PokemonType.GRASS, Nature.MODEST, StatSpread(252, 0, 4, 156, 92, 4), listOf("Electro Shot", "Flash Cannon", "Body Press", "Draco Meteor")),
        MetaThreatEntry("ursaluna-bloodmoon", 23.9, MetaArchetype.TRICK_ROOM, "Life Orb", "Mind's Eye", PokemonType.NORMAL, Nature.QUIET, StatSpread(252, 0, 4, 252, 0, 0), listOf("Blood Moon", "Earth Power", "Hyper Voice", "Vacuum Wave")),
        MetaThreatEntry("gholdengo", 28.1, MetaArchetype.BALANCE, "Choice Specs", "Good as Gold", PokemonType.STEEL, Nature.TIMID, StatSpread(4, 0, 0, 252, 0, 252), listOf("Make It Rain", "Shadow Ball", "Thunderbolt", "Protect")),
        MetaThreatEntry("kingambit", 29.5, MetaArchetype.BULKY_OFFENSE, "Black Glasses", "Supreme Overlord", PokemonType.DARK, Nature.ADAMANT, StatSpread(252, 252, 0, 0, 4, 0), listOf("Kowtow Cleave", "Sucker Punch", "Iron Head", "Swords Dance")),
        MetaThreatEntry("dragonite", 24.6, MetaArchetype.BULKY_OFFENSE, "Loaded Dice", "Multiscale", PokemonType.NORMAL, Nature.ADAMANT, StatSpread(4, 252, 0, 0, 0, 252), listOf("Extreme Speed", "Scale Shot", "Earthquake", "Dragon Dance")),
        MetaThreatEntry("sneasler", 22.1, MetaArchetype.HYPER_OFFENSE, "Psychic Seed", "Unburden", PokemonType.DARK, Nature.ADAMANT, StatSpread(4, 252, 0, 0, 0, 252), listOf("Dire Claw", "Close Combat", "Acrobatics", "Protect")),
        MetaThreatEntry("pelipper", 20.5, MetaArchetype.WEATHER, "Focus Sash", "Drizzle", PokemonType.GHOST, Nature.MODEST, StatSpread(4, 0, 0, 252, 0, 252), listOf("Hurricane", "Muddy Water", "Wide Guard", "Tailwind")),
        MetaThreatEntry("primarina", 21.8, MetaArchetype.BULKY_OFFENSE, "Life Orb", "Liquid Voice", PokemonType.WATER, Nature.MODEST, StatSpread(252, 0, 0, 252, 4, 0), listOf("Hyper Voice", "Moonblast", "Icy Wind", "Protect")),
        MetaThreatEntry("latias", 20.4, MetaArchetype.BALANCE, "Covert Cloak", "Levitate", PokemonType.PSYCHIC, Nature.TIMID, StatSpread(252, 0, 4, 0, 0, 252), listOf("Mist Ball", "Tailwind", "Ice Beam", "Recover")),
        MetaThreatEntry("latios", 18.9, MetaArchetype.HYPER_OFFENSE, "Soul Dew", "Levitate", PokemonType.DRAGON, Nature.TIMID, StatSpread(4, 0, 0, 252, 0, 252), listOf("Luster Purge", "Draco Meteor", "Tailwind", "Protect")),
        MetaThreatEntry("heatran", 22.6, MetaArchetype.BULKY_OFFENSE, "Leftovers", "Flash Fire", PokemonType.GRASS, Nature.MODEST, StatSpread(252, 0, 4, 252, 0, 0), listOf("Heat Wave", "Earth Power", "Flash Cannon", "Protect")),
        MetaThreatEntry("great-tusk", 31.2, MetaArchetype.BULKY_OFFENSE, "Heavy-Duty Boots", "Protosynthesis", PokemonType.STEEL, Nature.JOLLY, StatSpread(4, 252, 0, 0, 0, 252), listOf("Headlong Rush", "Close Combat", "Rapid Spin", "Ice Spinner")),
        MetaThreatEntry("dragapult", 24.3, MetaArchetype.HYPER_OFFENSE, "Choice Specs", "Infiltrator", PokemonType.GHOST, Nature.TIMID, StatSpread(4, 0, 0, 252, 0, 252), listOf("Shadow Ball", "Draco Meteor", "U-turn", "Flamethrower")),
        MetaThreatEntry("iron-valiant", 21.9, MetaArchetype.HYPER_OFFENSE, "Booster Energy", "Quark Drive", PokemonType.FAIRY, Nature.TIMID, StatSpread(4, 0, 0, 252, 0, 252), listOf("Moonblast", "Close Combat", "Knock Off", "Encore")),
        MetaThreatEntry("landorus-therian", 23.4, MetaArchetype.BALANCE, "Rocky Helmet", "Intimidate", PokemonType.WATER, Nature.IMPISH, StatSpread(252, 4, 252, 0, 0, 0), listOf("Earthquake", "U-turn", "Stealth Rock", "Taunt")),
        MetaThreatEntry("annihilape", 18.7, MetaArchetype.BULKY_OFFENSE, "Leftovers", "Defiant", PokemonType.FIRE, Nature.CAREFUL, StatSpread(252, 4, 0, 0, 252, 0), listOf("Rage Fist", "Drain Punch", "Bulk Up", "Protect")),
        MetaThreatEntry("indeedee-f", 18.2, MetaArchetype.TRICK_ROOM, "Psychic Seed", "Psychic Surge", PokemonType.FAIRY, Nature.RELAXED, StatSpread(252, 0, 252, 0, 4, 0), listOf("Follow Me", "Trick Room", "Helping Hand", "Psychic")),
        MetaThreatEntry("torkoal", 16.5, MetaArchetype.TRICK_ROOM, "Charcoal", "Drought", PokemonType.FIRE, Nature.QUIET, StatSpread(252, 0, 4, 252, 0, 0), listOf("Eruption", "Heat Wave", "Earth Power", "Protect")),
        MetaThreatEntry("gliscor", 21.4, MetaArchetype.STALL, "Flame Orb", "Poison Heal", PokemonType.WATER, Nature.IMPISH, StatSpread(244, 0, 188, 0, 76, 0), listOf("Earthquake", "Knock Off", "Spikes", "Protect")),
        MetaThreatEntry("corviknight", 17.8, MetaArchetype.STALL, "Rocky Helmet", "Pressure", PokemonType.DRAGON, Nature.IMPISH, StatSpread(252, 0, 252, 0, 4, 0), listOf("Brave Bird", "Body Press", "U-turn", "Roost")),
        MetaThreatEntry("dondozo", 15.6, MetaArchetype.STALL, "Leftovers", "Unaware", PokemonType.GRASS, Nature.IMPISH, StatSpread(252, 4, 252, 0, 0, 0), listOf("Wave Crash", "Earthquake", "Body Press", "Protect")),
        MetaThreatEntry("volcarona", 17.1, MetaArchetype.BULKY_OFFENSE, "Heavy-Duty Boots", "Flame Body", PokemonType.GRASS, Nature.TIMID, StatSpread(4, 0, 0, 252, 0, 252), listOf("Heat Wave", "Quiver Dance", "Giga Drain", "Protect")),
        MetaThreatEntry("grimmsnarl", 14.3, MetaArchetype.BALANCE, "Light Clay", "Prankster", PokemonType.GHOST, Nature.CAREFUL, StatSpread(252, 0, 156, 0, 100, 0), listOf("Reflect", "Light Screen", "Spirit Break", "Parting Shot")),
        MetaThreatEntry("porygon2", 14.9, MetaArchetype.TRICK_ROOM, "Eviolite", "Download", PokemonType.FLYING, Nature.QUIET, StatSpread(252, 0, 156, 100, 0, 0), listOf("Trick Room", "Ice Beam", "Thunderbolt", "Recover")),
        MetaThreatEntry("ting-lu", 16.4, MetaArchetype.STALL, "Leftovers", "Vessel of Ruin", PokemonType.POISON, Nature.CAREFUL, StatSpread(252, 4, 0, 0, 252, 0), listOf("Stomping Tantrum", "Ruination", "Stealth Rock", "Snarl")),
        MetaThreatEntry("ninetales-alola", 14.1, MetaArchetype.WEATHER, "Light Clay", "Snow Warning", PokemonType.WATER, Nature.TIMID, StatSpread(4, 0, 0, 252, 0, 252), listOf("Blizzard", "Freeze-Dry", "Moonblast", "Icy Wind")),
        MetaThreatEntry("kyurem", 19.2, MetaArchetype.BULKY_OFFENSE, "Heavy-Duty Boots", "Pressure", PokemonType.GROUND, Nature.TIMID, StatSpread(4, 0, 0, 252, 0, 252), listOf("Freeze-Dry", "Earth Power", "Draco Meteor", "Protect")),

        // === ANTI-META SPECIALISTS ===
        MetaThreatEntry("gastrodon", 6.2, MetaArchetype.BALANCE, "Leftovers", "Storm Drain", PokemonType.FIRE, Nature.BOLD, StatSpread(252, 0, 180, 0, 76, 0), listOf("Earth Power", "Ice Beam", "Recover", "Clear Smog"), isAntiMetaPick = true),
        MetaThreatEntry("raichu", 4.8, MetaArchetype.BALANCE, "Focus Sash", "Lightning Rod", PokemonType.FLYING, Nature.TIMID, StatSpread(4, 0, 0, 252, 0, 252), listOf("Fake Out", "Nuzzle", "Volt Switch", "Encore"), isAntiMetaPick = true),
        MetaThreatEntry("garganacl", 8.5, MetaArchetype.STALL, "Leftovers", "Purifying Salt", PokemonType.WATER, Nature.CAREFUL, StatSpread(252, 0, 60, 0, 196, 0), listOf("Salt Cure", "Recover", "Wide Guard", "Protect"), isAntiMetaPick = true),
        MetaThreatEntry("weezing-galar", 5.9, MetaArchetype.BALANCE, "Sitrus Berry", "Neutralizing Gas", PokemonType.GRASS, Nature.BOLD, StatSpread(252, 0, 180, 0, 76, 0), listOf("Dazzling Gleam", "Sludge Bomb", "Will-O-Wisp", "Protect"), isAntiMetaPick = true),
        MetaThreatEntry("rotom-wash", 7.8, MetaArchetype.BALANCE, "Sitrus Berry", "Levitate", PokemonType.STEEL, Nature.BOLD, StatSpread(252, 0, 156, 0, 100, 0), listOf("Volt Switch", "Hydro Pump", "Will-O-Wisp", "Protect"), isAntiMetaPick = true),
        MetaThreatEntry("orthworm", 3.4, MetaArchetype.STALL, "Sitrus Berry", "Earth Eater", PokemonType.FIRE, Nature.IMPISH, StatSpread(252, 0, 252, 0, 4, 0), listOf("Body Press", "Heavy Slam", "Iron Defense", "Protect"), isAntiMetaPick = true),
        MetaThreatEntry("dachsbun", 3.1, MetaArchetype.BALANCE, "Leftovers", "Well-Baked Body", PokemonType.STEEL, Nature.IMPISH, StatSpread(252, 0, 252, 0, 4, 0), listOf("Body Press", "Play Rough", "Snarl", "Protect"), isAntiMetaPick = true),
        MetaThreatEntry("clodsire", 10.4, MetaArchetype.STALL, "Leftovers", "Water Absorb", PokemonType.DARK, Nature.CAREFUL, StatSpread(252, 4, 0, 0, 252, 0), listOf("Earthquake", "Recover", "Stealth Rock", "Toxic Spikes"), isAntiMetaPick = true),
        MetaThreatEntry("arcanine-hisui", 9.2, MetaArchetype.BULKY_OFFENSE, "Choice Band", "Intimidate", PokemonType.NORMAL, Nature.JOLLY, StatSpread(4, 252, 0, 0, 0, 252), listOf("Flare Blitz", "Rock Slide", "Extreme Speed", "Protect"), isAntiMetaPick = true),
        MetaThreatEntry("clefairy", 7.6, MetaArchetype.BALANCE, "Eviolite", "Friend Guard", PokemonType.GRASS, Nature.BOLD, StatSpread(252, 0, 252, 0, 4, 0), listOf("Follow Me", "Helping Hand", "Icy Wind", "Protect"), isAntiMetaPick = true),
        MetaThreatEntry("talonflame", 8.4, MetaArchetype.HYPER_OFFENSE, "Covert Cloak", "Gale Wings", PokemonType.GHOST, Nature.JOLLY, StatSpread(4, 252, 0, 0, 0, 252), listOf("Tailwind", "Brave Bird", "Flare Blitz", "Will-O-Wisp"), isAntiMetaPick = true),
        MetaThreatEntry("scizor", 9.6, MetaArchetype.BULKY_OFFENSE, "Choice Band", "Technician", PokemonType.FIRE, Nature.ADAMANT, StatSpread(252, 252, 0, 0, 4, 0), listOf("Bullet Punch", "U-turn", "Close Combat", "Knock Off"), isAntiMetaPick = true),
        MetaThreatEntry("excadrill", 8.9, MetaArchetype.WEATHER, "Focus Sash", "Sand Rush", PokemonType.GROUND, Nature.JOLLY, StatSpread(4, 252, 0, 0, 0, 252), listOf("Earthquake", "Iron Head", "Rapid Spin", "Rock Slide"), isAntiMetaPick = true),
        MetaThreatEntry("tyranitar", 10.8, MetaArchetype.WEATHER, "Assault Vest", "Sand Stream", PokemonType.FLYING, Nature.ADAMANT, StatSpread(252, 252, 0, 0, 4, 0), listOf("Rock Slide", "Knock Off", "Low Kick", "Protect"), isAntiMetaPick = true),
        MetaThreatEntry("zoroark-hisui", 6.4, MetaArchetype.HYPER_OFFENSE, "Focus Sash", "Illusion", PokemonType.GHOST, Nature.TIMID, StatSpread(4, 0, 0, 252, 0, 252), listOf("Bitter Malice", "Hyper Voice", "Shadow Ball", "Protect"), isAntiMetaPick = true),
        MetaThreatEntry("registeel", 8.8, MetaArchetype.STALL, "Leftovers", "Clear Body", PokemonType.STEEL, Nature.IMPISH, StatSpread(252, 0, 252, 0, 4, 0), listOf("Iron Defense", "Body Press", "Heavy Slam", "Protect"), isAntiMetaPick = true),
        MetaThreatEntry("regidrago", 12.1, MetaArchetype.TRICK_ROOM, "Choice Specs", "Dragon's Maw", PokemonType.DRAGON, Nature.MODEST, StatSpread(4, 0, 0, 252, 0, 252), listOf("Dragon Energy", "Draco Meteor", "Earth Power", "Protect"), isAntiMetaPick = true),
        MetaThreatEntry("terrakion", 9.4, MetaArchetype.HYPER_OFFENSE, "Clear Amulet", "Justified", PokemonType.ROCK, Nature.JOLLY, StatSpread(4, 252, 0, 0, 0, 252), listOf("Rock Slide", "Close Combat", "Sacred Sword", "Protect"), isAntiMetaPick = true),
        MetaThreatEntry("cobalion", 7.2, MetaArchetype.BULKY_OFFENSE, "Leftovers", "Justified", PokemonType.STEEL, Nature.JOLLY, StatSpread(4, 252, 0, 0, 0, 252), listOf("Close Combat", "Iron Head", "Body Press", "Protect"), isAntiMetaPick = true),

        // === MEGA / CHAMPIONS M-D / NATIONAL DEX THREATS ===
        MetaThreatEntry("salamence-mega", 34.5, MetaArchetype.HYPER_OFFENSE, "Salamencite", "Aerilate", PokemonType.FLYING, Nature.JOLLY, StatSpread(4, 252, 0, 0, 0, 252), listOf("Double-Edge", "Earthquake", "Dragon Dance", "Protect")),
        MetaThreatEntry("kangaskhan-mega", 29.8, MetaArchetype.BULKY_OFFENSE, "Kangaskhanite", "Parental Bond", PokemonType.NORMAL, Nature.JOLLY, StatSpread(4, 252, 0, 0, 0, 252), listOf("Fake Out", "Double-Edge", "Sucker Punch", "Low Kick")),
        MetaThreatEntry("charizard-mega-y", 26.4, MetaArchetype.WEATHER, "Charizardite Y", "Drought", PokemonType.FIRE, Nature.TIMID, StatSpread(4, 0, 0, 252, 0, 252), listOf("Heat Wave", "Flamethrower", "Weather Ball", "Protect")),
        MetaThreatEntry("metagross-mega", 24.9, MetaArchetype.BULKY_OFFENSE, "Metagrossite", "Tough Claws", PokemonType.STEEL, Nature.JOLLY, StatSpread(4, 252, 0, 0, 0, 252), listOf("Meteor Mash", "Bullet Punch", "Ice Punch", "Protect")),
        MetaThreatEntry("mawile-mega", 21.7, MetaArchetype.TRICK_ROOM, "Mawilite", "Huge Power", PokemonType.FAIRY, Nature.ADAMANT, StatSpread(252, 252, 0, 0, 4, 0), listOf("Play Rough", "Sucker Punch", "Iron Head", "Protect")),
        MetaThreatEntry("lopunny-mega", 22.8, MetaArchetype.HYPER_OFFENSE, "Lopunnite", "Scrappy", PokemonType.FIGHTING, Nature.JOLLY, StatSpread(4, 252, 0, 0, 0, 252), listOf("Fake Out", "Close Combat", "Return", "U-turn")),
        MetaThreatEntry("scizor-mega", 19.6, MetaArchetype.BALANCE, "Scizorite", "Technician", PokemonType.STEEL, Nature.IMPISH, StatSpread(248, 16, 244, 0, 0, 0), listOf("Bullet Punch", "U-turn", "Swords Dance", "Roost")),
        MetaThreatEntry("swampert-mega", 18.2, MetaArchetype.WEATHER, "Swampertite", "Swift Swim", PokemonType.WATER, Nature.ADAMANT, StatSpread(4, 252, 0, 0, 0, 252), listOf("Wave Crash", "Earthquake", "Flip Turn", "Ice Punch"))
    )

    /**
     * Returns ALL strictly legal Meta entries for the active regulation (no artificial .take(28) cap),
     * merging optional live usage overrides from [MetaRepository], sorted by usage %.
     */
    fun legalThreatsFor(
        regulation: RegulationRuleset,
        liveUsageOverrides: Map<String, Double> = emptyMap()
    ): List<MetaThreatEntry> {
        return ALL_META_ENTRIES.mapNotNull { entry ->
            val sp = PokemonDatabase.findBySlug(entry.slug) ?: return@mapNotNull null
            if (!com.example.engine.RegulationEngine.evaluateSpecies(sp, regulation).isPlayable) {
                return@mapNotNull null
            }
            val liveUsage = liveUsageOverrides[entry.slug]
            if (liveUsage != null) entry.copy(usagePercent = liveUsage) else entry
        }.sortedByDescending { it.usagePercent }
    }
}
