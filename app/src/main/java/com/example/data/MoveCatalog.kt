package com.example.data

import com.example.model.MoveCategory
import com.example.model.MoveData
import com.example.model.PokemonType
import java.util.concurrent.ConcurrentHashMap

/**
 * Comprehensive competitive move catalog (EN & FR) with battle mechanics metadata:
 * contact, spread, multi-hit, guaranteed crits, variable power (Weather Ball, Low Kick, Heavy Slam,
 * Water Spout, Eruption), defense-as-attack (Body Press), target-attack (Foul Play), sound, punch.
 * Dynamically extensible at runtime via registerMove().
 */
object MoveCatalog {

    val CORE_MOVES: List<MoveData> = listOf(
        // === ELECTRIC ===
        MoveData("electro-drift", "Electro Drift", "Turbo-Volt", PokemonType.ELECTRIC, MoveCategory.SPECIAL, 100, pp = 5),
        MoveData("volt-switch", "Volt Switch", "Change Éclair", PokemonType.ELECTRIC, MoveCategory.SPECIAL, 70, pp = 20, isPivot = true),
        MoveData("thunderbolt", "Thunderbolt", "Tonnerre", PokemonType.ELECTRIC, MoveCategory.SPECIAL, 90, pp = 15),
        MoveData("thunder", "Thunder", "Fatal-Foudre", PokemonType.ELECTRIC, MoveCategory.SPECIAL, 110, accuracy = 70, pp = 10),
        MoveData("thunderclap", "Thunderclap", "Vif Éclair", PokemonType.ELECTRIC, MoveCategory.SPECIAL, 70, pp = 5, priority = 1),
        MoveData("wildbolt-storm", "Wildbolt Storm", "Typhon Fulgurant", PokemonType.ELECTRIC, MoveCategory.SPECIAL, 100, accuracy = 80, pp = 10, isSpread = true),
        MoveData("electro-shot", "Electro Shot", "Faisceau Électrique", PokemonType.ELECTRIC, MoveCategory.SPECIAL, 130, pp = 10),
        MoveData("electroweb", "Electroweb", "Toile Élek", PokemonType.ELECTRIC, MoveCategory.SPECIAL, 55, accuracy = 95, pp = 15, isSpeedControl = true, isSpread = true),
        MoveData("thunder-wave", "Thunder Wave", "Cage Éclair", PokemonType.ELECTRIC, MoveCategory.STATUS, 0, accuracy = 90, pp = 20, isSpeedControl = true),
        MoveData("wild-charge", "Wild Charge", "Éclair Fou", PokemonType.ELECTRIC, MoveCategory.PHYSICAL, 90, pp = 15, isContact = true),
        MoveData("volt-tackle", "Volt Tackle", "Électacle", PokemonType.ELECTRIC, MoveCategory.PHYSICAL, 120, pp = 15, isContact = true),
        MoveData("thunder-punch", "Thunder Punch", "Poing Éclair", PokemonType.ELECTRIC, MoveCategory.PHYSICAL, 75, pp = 15, isContact = true, isPunch = true),
        MoveData("discharge", "Discharge", "Coup d'Jus", PokemonType.ELECTRIC, MoveCategory.SPECIAL, 80, pp = 15, isSpread = true),
        MoveData("nuzzle", "Nuzzle", "Frotte-Frimousse", PokemonType.ELECTRIC, MoveCategory.PHYSICAL, 20, pp = 20, isSpeedControl = true, isContact = true),
        MoveData("rising-voltage", "Rising Voltage", "Monte-Tension", PokemonType.ELECTRIC, MoveCategory.SPECIAL, 70, pp = 20),

        // === DRAGON ===
        MoveData("draco-meteor", "Draco Meteor", "Draco-Météore", PokemonType.DRAGON, MoveCategory.SPECIAL, 130, accuracy = 90, pp = 5),
        MoveData("dragon-pulse", "Dragon Pulse", "Draco-Choc", PokemonType.DRAGON, MoveCategory.SPECIAL, 85, pp = 10),
        MoveData("dragon-energy", "Dragon Energy", "Draco-Énergie", PokemonType.DRAGON, MoveCategory.SPECIAL, 150, pp = 5, isSpread = true, isHpScaled = true),
        MoveData("dragon-claw", "Dragon Claw", "Draco-Griffe", PokemonType.DRAGON, MoveCategory.PHYSICAL, 80, pp = 15, isContact = true),
        MoveData("dragon-darts", "Dragon Darts", "Draco-Flèches", PokemonType.DRAGON, MoveCategory.PHYSICAL, 50, pp = 10, isMultiHit = true, minHits = 2, maxHits = 2),
        MoveData("scale-shot", "Scale Shot", "Rafale Écailles", PokemonType.DRAGON, MoveCategory.PHYSICAL, 25, accuracy = 90, pp = 20, isSpeedControl = true, isMultiHit = true, minHits = 2, maxHits = 5),
        MoveData("glaive-rush", "Glaive Rush", "Charge Glaive", PokemonType.DRAGON, MoveCategory.PHYSICAL, 120, pp = 5, isContact = true),
        MoveData("outrage", "Outrage", "Colère", PokemonType.DRAGON, MoveCategory.PHYSICAL, 120, pp = 10, isContact = true),
        MoveData("dragon-dance", "Dragon Dance", "Danse Draco", PokemonType.DRAGON, MoveCategory.STATUS, 0, pp = 20, isSetup = true, isSpeedControl = true),
        MoveData("breaking-swipe", "Breaking Swipe", "Abattage", PokemonType.DRAGON, MoveCategory.PHYSICAL, 60, pp = 15, isSpread = true, isContact = true),
        MoveData("dragon-tail", "Dragon Tail", "Draco-Queue", PokemonType.DRAGON, MoveCategory.PHYSICAL, 60, accuracy = 90, pp = 10, priority = -6, isContact = true),

        // === FAIRY ===
        MoveData("dazzling-gleam", "Dazzling Gleam", "Éclat Magique", PokemonType.FAIRY, MoveCategory.SPECIAL, 80, pp = 10, isSpread = true),
        MoveData("moonblast", "Moonblast", "Pouvoir Lunaire", PokemonType.FAIRY, MoveCategory.SPECIAL, 95, pp = 15),
        MoveData("play-rough", "Play Rough", "Câlinerie", PokemonType.FAIRY, MoveCategory.PHYSICAL, 90, accuracy = 90, pp = 10, isContact = true),
        MoveData("spirit-break", "Spirit Break", "Choc Émotionnel", PokemonType.FAIRY, MoveCategory.PHYSICAL, 75, pp = 15, isContact = true),
        MoveData("draining-kiss", "Draining Kiss", "Vampibaiser", PokemonType.FAIRY, MoveCategory.SPECIAL, 50, pp = 10, isRecovery = true, isContact = true),
        MoveData("alluring-voice", "Alluring Voice", "Voix Enjôleuse", PokemonType.FAIRY, MoveCategory.SPECIAL, 80, pp = 10, isSound = true),

        // === WATER ===
        MoveData("water-spout", "Water Spout", "Giclédo", PokemonType.WATER, MoveCategory.SPECIAL, 150, pp = 5, isSpread = true, isHpScaled = true),
        MoveData("origin-pulse", "Origin Pulse", "Onde Originelle", PokemonType.WATER, MoveCategory.SPECIAL, 110, accuracy = 85, pp = 10, isSpread = true),
        MoveData("surging-strikes", "Surging Strikes", "Torrent de Coups", PokemonType.WATER, MoveCategory.PHYSICAL, 25, pp = 5, isContact = true, isMultiHit = true, minHits = 3, maxHits = 3, alwaysCrits = true),
        MoveData("aqua-jet", "Aqua Jet", "Aqua-Jet", PokemonType.WATER, MoveCategory.PHYSICAL, 40, pp = 20, priority = 1, isContact = true),
        MoveData("hydro-pump", "Hydro Pump", "Hydrocanon", PokemonType.WATER, MoveCategory.SPECIAL, 110, accuracy = 80, pp = 5),
        MoveData("surf", "Surf", "Surf", PokemonType.WATER, MoveCategory.SPECIAL, 90, pp = 15, isSpread = true),
        MoveData("sparkling-aria", "Sparkling Aria", "Aria de l'Écume", PokemonType.WATER, MoveCategory.SPECIAL, 90, pp = 10, isSpread = true, isSound = true),
        MoveData("scald", "Scald", "Ébullition", PokemonType.WATER, MoveCategory.SPECIAL, 80, pp = 15),
        MoveData("wave-crash", "Wave Crash", "Aquatacle", PokemonType.WATER, MoveCategory.PHYSICAL, 120, pp = 10, isContact = true),
        MoveData("liquidation", "Liquidation", "Aqua-Brèche", PokemonType.WATER, MoveCategory.PHYSICAL, 85, pp = 10, isContact = true),
        MoveData("waterfall", "Waterfall", "Cascade", PokemonType.WATER, MoveCategory.PHYSICAL, 80, pp = 15, isContact = true),
        MoveData("ivy-cudgel-water", "Ivy Cudgel (Water)", "Massue Liane (Eau)", PokemonType.WATER, MoveCategory.PHYSICAL, 100, pp = 10),
        MoveData("flip-turn", "Flip Turn", "Eau Revoir", PokemonType.WATER, MoveCategory.PHYSICAL, 60, pp = 20, isPivot = true, isContact = true),
        MoveData("muddy-water", "Muddy Water", "Ocroupi", PokemonType.WATER, MoveCategory.SPECIAL, 90, accuracy = 85, pp = 10, isSpread = true),
        MoveData("hydro-steam", "Hydro Steam", "Hydrovapeur", PokemonType.WATER, MoveCategory.SPECIAL, 80, pp = 15),
        MoveData("jet-punch", "Jet Punch", "Poing Sonique", PokemonType.WATER, MoveCategory.PHYSICAL, 60, pp = 15, priority = 1, isContact = true, isPunch = true),
        MoveData("rain-dance", "Rain Dance", "Danse Pluie", PokemonType.WATER, MoveCategory.STATUS, 0, pp = 5),

        // === FIRE ===
        MoveData("flare-blitz", "Flare Blitz", "Boutefeu", PokemonType.FIRE, MoveCategory.PHYSICAL, 120, pp = 15, isContact = true),
        MoveData("heat-wave", "Heat Wave", "Canicule", PokemonType.FIRE, MoveCategory.SPECIAL, 95, accuracy = 90, pp = 10, isSpread = true),
        MoveData("eruption", "Eruption", "Éruption", PokemonType.FIRE, MoveCategory.SPECIAL, 150, pp = 5, isSpread = true, isHpScaled = true),
        MoveData("overheat", "Overheat", "Surchauffe", PokemonType.FIRE, MoveCategory.SPECIAL, 130, accuracy = 90, pp = 5),
        MoveData("flamethrower", "Flamethrower", "Lance-Flammes", PokemonType.FIRE, MoveCategory.SPECIAL, 90, pp = 15),
        MoveData("sacred-fire", "Sacred Fire", "Feu Sacré", PokemonType.FIRE, MoveCategory.PHYSICAL, 100, accuracy = 95, pp = 5),
        MoveData("magma-storm", "Magma Storm", "Vortex Magma", PokemonType.FIRE, MoveCategory.SPECIAL, 100, accuracy = 75, pp = 5),
        MoveData("lava-plume", "Lava Plume", "Ébullilave", PokemonType.FIRE, MoveCategory.SPECIAL, 80, pp = 15, isSpread = true),
        MoveData("fire-punch", "Fire Punch", "Poing Feu", PokemonType.FIRE, MoveCategory.PHYSICAL, 75, pp = 15, isContact = true, isPunch = true),
        MoveData("ivy-cudgel-fire", "Ivy Cudgel (Fire)", "Massue Liane (Feu)", PokemonType.FIRE, MoveCategory.PHYSICAL, 100, pp = 10),
        MoveData("fire-blast", "Fire Blast", "Déflagration", PokemonType.FIRE, MoveCategory.SPECIAL, 110, accuracy = 85, pp = 5),
        MoveData("will-o-wisp", "Will-O-Wisp", "Feu Follet", PokemonType.FIRE, MoveCategory.STATUS, 0, accuracy = 85, pp = 15),
        MoveData("temper-flare", "Temper Flare", "Rancune Flamboyante", PokemonType.FIRE, MoveCategory.PHYSICAL, 75, pp = 10, isContact = true),
        MoveData("v-create", "V-create", "Coup Victoire", PokemonType.FIRE, MoveCategory.PHYSICAL, 180, accuracy = 95, pp = 5, isContact = true),
        MoveData("fiery-dance", "Fiery Dance", "Danse du Feu", PokemonType.FIRE, MoveCategory.SPECIAL, 80, pp = 10),
        MoveData("heat-crash", "Heat Crash", "Tacle Feu", PokemonType.FIRE, MoveCategory.PHYSICAL, 100, pp = 10, isContact = true, isWeightDependent = true),
        MoveData("sunny-day", "Sunny Day", "Zénith", PokemonType.FIRE, MoveCategory.STATUS, 0, pp = 5),

        // === GRASS ===
        MoveData("wood-hammer", "Wood Hammer", "Martobois", PokemonType.GRASS, MoveCategory.PHYSICAL, 120, pp = 15, isContact = true),
        MoveData("grassy-glide", "Grassy Glide", "Gliss'Herbe", PokemonType.GRASS, MoveCategory.PHYSICAL, 55, pp = 20, priority = 0, isContact = true),
        MoveData("horn-leech", "Horn Leech", "Encornebois", PokemonType.GRASS, MoveCategory.PHYSICAL, 75, pp = 10, isRecovery = true, isContact = true),
        MoveData("power-whip", "Power Whip", "Mégafouet", PokemonType.GRASS, MoveCategory.PHYSICAL, 120, accuracy = 85, pp = 10, isContact = true),
        MoveData("leaf-blade", "Leaf Blade", "Lame Feuille", PokemonType.GRASS, MoveCategory.PHYSICAL, 90, pp = 15, isContact = true),
        MoveData("energy-ball", "Energy Ball", "Éco-Sphère", PokemonType.GRASS, MoveCategory.SPECIAL, 90, pp = 10),
        MoveData("solar-beam", "Solar Beam", "Lance-Soleil", PokemonType.GRASS, MoveCategory.SPECIAL, 120, pp = 10),
        MoveData("grass-knot", "Grass Knot", "Nœud Herbe", PokemonType.GRASS, MoveCategory.SPECIAL, 80, pp = 20, isContact = true, isWeightDependent = true),
        MoveData("leaf-storm", "Leaf Storm", "Tempête Verte", PokemonType.GRASS, MoveCategory.SPECIAL, 130, accuracy = 90, pp = 5),
        MoveData("giga-drain", "Giga Drain", "Giga-Sangsue", PokemonType.GRASS, MoveCategory.SPECIAL, 75, pp = 10, isRecovery = true),
        MoveData("bullet-seed", "Bullet Seed", "Balle Graine", PokemonType.GRASS, MoveCategory.PHYSICAL, 25, pp = 30, isMultiHit = true, minHits = 2, maxHits = 5),
        MoveData("pollen-puff", "Pollen Puff", "Boule Pollen", PokemonType.BUG, MoveCategory.SPECIAL, 90, pp = 15),
        MoveData("spore", "Spore", "Spore", PokemonType.GRASS, MoveCategory.STATUS, 0, pp = 15),
        MoveData("sleep-powder", "Sleep Powder", "Poudre Dodo", PokemonType.GRASS, MoveCategory.STATUS, 0, accuracy = 75, pp = 15),
        MoveData("rage-powder", "Rage Powder", "Poudre Fureur", PokemonType.BUG, MoveCategory.STATUS, 0, pp = 20, priority = 2),
        MoveData("leech-seed", "Leech Seed", "Vampigraine", PokemonType.GRASS, MoveCategory.STATUS, 0, accuracy = 90, pp = 10),
        MoveData("synthesis", "Synthesis", "Synthèse", PokemonType.GRASS, MoveCategory.STATUS, 0, pp = 5, isRecovery = true),
        MoveData("ivy-cudgel", "Ivy Cudgel", "Massue Liane", PokemonType.GRASS, MoveCategory.PHYSICAL, 100, pp = 10),

        // === ICE ===
        MoveData("glacial-lance", "Glacial Lance", "Lance de Glace", PokemonType.ICE, MoveCategory.PHYSICAL, 120, pp = 5, isSpread = true),
        MoveData("ice-beam", "Ice Beam", "Laser Glace", PokemonType.ICE, MoveCategory.SPECIAL, 90, pp = 10),
        MoveData("blizzard", "Blizzard", "Blizzard", PokemonType.ICE, MoveCategory.SPECIAL, 110, accuracy = 70, pp = 5, isSpread = true),
        MoveData("icicle-crash", "Icicle Crash", "Chute Glace", PokemonType.ICE, MoveCategory.PHYSICAL, 85, accuracy = 90, pp = 10),
        MoveData("ice-spinner", "Ice Spinner", "Cryo-Pirouette", PokemonType.ICE, MoveCategory.PHYSICAL, 80, pp = 15, isContact = true),
        MoveData("ice-punch", "Ice Punch", "Poing Glace", PokemonType.ICE, MoveCategory.PHYSICAL, 75, pp = 15, isContact = true, isPunch = true),
        MoveData("triple-axel", "Triple Axel", "Triple Axel", PokemonType.ICE, MoveCategory.PHYSICAL, 40, accuracy = 90, pp = 10, isContact = true, isMultiHit = true, minHits = 3, maxHits = 3),
        MoveData("icicle-spear", "Icicle Spear", "Stalactite", PokemonType.ICE, MoveCategory.PHYSICAL, 25, pp = 30, isMultiHit = true, minHits = 2, maxHits = 5),
        MoveData("ice-shard", "Ice Shard", "Éclats Glace", PokemonType.ICE, MoveCategory.PHYSICAL, 40, pp = 30, priority = 1),
        MoveData("icy-wind", "Icy Wind", "Vent Glace", PokemonType.ICE, MoveCategory.SPECIAL, 55, accuracy = 95, pp = 15, isSpeedControl = true, isSpread = true),
        MoveData("freeze-dry", "Freeze-Dry", "Lyophilisation", PokemonType.ICE, MoveCategory.SPECIAL, 70, pp = 20),
        MoveData("aurora-veil", "Aurora Veil", "Voile Aurore", PokemonType.ICE, MoveCategory.STATUS, 0, pp = 20),
        MoveData("haze", "Haze", "Buée Noire", PokemonType.ICE, MoveCategory.STATUS, 0, pp = 30),
        MoveData("chilly-reception", "Chilly Reception", "Neigeux Accueil", PokemonType.ICE, MoveCategory.STATUS, 0, pp = 10, isPivot = true),

        // === FIGHTING ===
        MoveData("close-combat", "Close Combat", "Close Combat", PokemonType.FIGHTING, MoveCategory.PHYSICAL, 120, pp = 5, isContact = true),
        MoveData("collision-course", "Collision Course", "Nitro-Crash", PokemonType.FIGHTING, MoveCategory.PHYSICAL, 100, pp = 5, isContact = true),
        MoveData("sacred-sword", "Sacred Sword", "Lame Sainte", PokemonType.FIGHTING, MoveCategory.PHYSICAL, 90, pp = 15, isContact = true),
        MoveData("drain-punch", "Drain Punch", "Vampi-Poing", PokemonType.FIGHTING, MoveCategory.PHYSICAL, 75, pp = 10, isRecovery = true, isContact = true, isPunch = true),
        MoveData("body-press", "Body Press", "Big Splash", PokemonType.FIGHTING, MoveCategory.PHYSICAL, 80, pp = 10, isContact = true, usesDefenseAsAttack = true),
        MoveData("low-kick", "Low Kick", "Balayage", PokemonType.FIGHTING, MoveCategory.PHYSICAL, 100, pp = 20, isContact = true, isWeightDependent = true),
        MoveData("brick-break", "Brick Break", "Casse-Brique", PokemonType.FIGHTING, MoveCategory.PHYSICAL, 75, pp = 15, isContact = true),
        MoveData("superpower", "Superpower", "Surpuissance", PokemonType.FIGHTING, MoveCategory.PHYSICAL, 120, pp = 5, isContact = true),
        MoveData("high-jump-kick", "High Jump Kick", "Pied Voltige", PokemonType.FIGHTING, MoveCategory.PHYSICAL, 130, accuracy = 90, pp = 10, isContact = true),
        MoveData("focus-blast", "Focus Blast", "Exploforce", PokemonType.FIGHTING, MoveCategory.SPECIAL, 120, accuracy = 70, pp = 5),
        MoveData("aura-sphere", "Aura Sphere", "Aurasphère", PokemonType.FIGHTING, MoveCategory.SPECIAL, 80, accuracy = 0, pp = 20),
        MoveData("vacuum-wave", "Vacuum Wave", "Onde Vide", PokemonType.FIGHTING, MoveCategory.SPECIAL, 40, pp = 30, priority = 1),
        MoveData("mach-punch", "Mach Punch", "Mach Punch", PokemonType.FIGHTING, MoveCategory.PHYSICAL, 40, pp = 30, priority = 1, isContact = true, isPunch = true),
        MoveData("bulk-up", "Bulk Up", "Gonflette", PokemonType.FIGHTING, MoveCategory.STATUS, 0, pp = 20, isSetup = true),
        MoveData("coaching", "Coaching", "Coaching", PokemonType.FIGHTING, MoveCategory.STATUS, 0, pp = 10),
        MoveData("quick-guard", "Quick Guard", "Prévention", PokemonType.FIGHTING, MoveCategory.STATUS, 0, pp = 15, priority = 3, isProtect = true),

        // === GROUND ===
        MoveData("high-horsepower", "High Horsepower", "Cavalerie Lourde", PokemonType.GROUND, MoveCategory.PHYSICAL, 95, accuracy = 95, pp = 10, isContact = true),
        MoveData("earthquake", "Earthquake", "Séisme", PokemonType.GROUND, MoveCategory.PHYSICAL, 100, pp = 10, isSpread = true),
        MoveData("earth-power", "Earth Power", "Telluriforce", PokemonType.GROUND, MoveCategory.SPECIAL, 90, pp = 10),
        MoveData("precipice-blades", "Precipice Blades", "Lame Pangéenne", PokemonType.GROUND, MoveCategory.PHYSICAL, 120, accuracy = 85, pp = 10, isSpread = true),
        MoveData("headlong-rush", "Headlong Rush", "Assaut Frontal", PokemonType.GROUND, MoveCategory.PHYSICAL, 120, pp = 5, isContact = true),
        MoveData("stomping-tantrum", "Stomping Tantrum", "Trépignement", PokemonType.GROUND, MoveCategory.PHYSICAL, 75, pp = 10, isContact = true),
        MoveData("sandsear-storm", "Sandsear Storm", "Typhon Saisissant", PokemonType.GROUND, MoveCategory.SPECIAL, 100, accuracy = 80, pp = 10, isSpread = true),
        MoveData("bulldoze", "Bulldoze", "Piétisol", PokemonType.GROUND, MoveCategory.PHYSICAL, 60, pp = 20, isSpeedControl = true, isSpread = true),
        MoveData("spikes", "Spikes", "Picots", PokemonType.GROUND, MoveCategory.STATUS, 0, pp = 20, isHazard = true),

        // === FLYING ===
        MoveData("dragon-ascent", "Dragon Ascent", "Draco-Ascension", PokemonType.FLYING, MoveCategory.PHYSICAL, 120, pp = 5, isContact = true),
        MoveData("bleakwind-storm", "Bleakwind Storm", "Typhon Hivernal", PokemonType.FLYING, MoveCategory.SPECIAL, 100, accuracy = 80, pp = 10, isSpread = true),
        MoveData("hurricane", "Hurricane", "Vent Violent", PokemonType.FLYING, MoveCategory.SPECIAL, 110, accuracy = 70, pp = 10),
        MoveData("brave-bird", "Brave Bird", "Rapace", PokemonType.FLYING, MoveCategory.PHYSICAL, 120, pp = 15, isContact = true),
        MoveData("acrobatics", "Acrobatics", "Acrobatie", PokemonType.FLYING, MoveCategory.PHYSICAL, 110, pp = 15, isContact = true),
        MoveData("dual-wingbeat", "Dual Wingbeat", "Double Volée", PokemonType.FLYING, MoveCategory.PHYSICAL, 40, accuracy = 90, pp = 10, isContact = true, isMultiHit = true, minHits = 2, maxHits = 2),
        MoveData("air-slash", "Air Slash", "Lame d'Air", PokemonType.FLYING, MoveCategory.SPECIAL, 75, accuracy = 95, pp = 15),
        MoveData("tailwind", "Tailwind", "Vent Arrière", PokemonType.FLYING, MoveCategory.STATUS, 0, pp = 15, isSpeedControl = true),
        MoveData("defog", "Defog", "Anti-Brume", PokemonType.FLYING, MoveCategory.STATUS, 0, pp = 15, isHazardControl = true),
        MoveData("roost", "Roost", "Atterrissage", PokemonType.FLYING, MoveCategory.STATUS, 0, pp = 5, isRecovery = true),

        // === GHOST ===
        MoveData("astral-barrage", "Astral Barrage", "Éclat Spectral", PokemonType.GHOST, MoveCategory.SPECIAL, 120, pp = 5, isSpread = true),
        MoveData("shadow-ball", "Shadow Ball", "Ball'Ombre", PokemonType.GHOST, MoveCategory.SPECIAL, 80, pp = 15),
        MoveData("bitter-malice", "Bitter Malice", "Rancœur", PokemonType.GHOST, MoveCategory.SPECIAL, 75, pp = 10),
        MoveData("rage-fist", "Rage Fist", "Poing de Colère", PokemonType.GHOST, MoveCategory.PHYSICAL, 100, pp = 10, isContact = true, isPunch = true),
        MoveData("poltergeist", "Poltergeist", "Esprit Frappeur", PokemonType.GHOST, MoveCategory.PHYSICAL, 110, accuracy = 90, pp = 5),
        MoveData("shadow-claw", "Shadow Claw", "Griffe Ombre", PokemonType.GHOST, MoveCategory.PHYSICAL, 70, pp = 15, isContact = true),
        MoveData("shadow-sneak", "Shadow Sneak", "Ombre Portée", PokemonType.GHOST, MoveCategory.PHYSICAL, 40, pp = 30, priority = 1, isContact = true),
        MoveData("destiny-bond", "Destiny Bond", "Lien du Destin", PokemonType.GHOST, MoveCategory.STATUS, 0, pp = 5),

        // === DARK ===
        MoveData("knock-off", "Knock Off", "Sabotage", PokemonType.DARK, MoveCategory.PHYSICAL, 97, pp = 20, isContact = true),
        MoveData("sucker-punch", "Sucker Punch", "Coup Bas", PokemonType.DARK, MoveCategory.PHYSICAL, 70, pp = 5, priority = 1, isContact = true),
        MoveData("wicked-blow", "Wicked Blow", "Poing Obscur", PokemonType.DARK, MoveCategory.PHYSICAL, 75, pp = 5, isContact = true, alwaysCrits = true),
        MoveData("kowtow-cleave", "Kowtow Cleave", "Génuflexion", PokemonType.DARK, MoveCategory.PHYSICAL, 85, accuracy = 0, pp = 10, isContact = true),
        MoveData("crunch", "Crunch", "Mâchouille", PokemonType.DARK, MoveCategory.PHYSICAL, 80, pp = 15, isContact = true),
        MoveData("throat-chop", "Throat Chop", "Exécu-Son", PokemonType.DARK, MoveCategory.PHYSICAL, 80, pp = 15, isContact = true),
        MoveData("lash-out", "Lash Out", "Cent Rancunes", PokemonType.DARK, MoveCategory.PHYSICAL, 75, pp = 5, isContact = true),
        MoveData("dark-pulse", "Dark Pulse", "Vibrobscur", PokemonType.DARK, MoveCategory.SPECIAL, 80, pp = 15),
        MoveData("night-daze", "Night Daze", "Explonuit", PokemonType.DARK, MoveCategory.SPECIAL, 85, accuracy = 95, pp = 10),
        MoveData("snarl", "Snarl", "Aboiement", PokemonType.DARK, MoveCategory.SPECIAL, 55, accuracy = 95, pp = 15, isSpread = true, isSound = true),
        MoveData("foul-play", "Foul Play", "Tricherie", PokemonType.DARK, MoveCategory.PHYSICAL, 95, pp = 15, isContact = true, usesTargetAttack = true),
        MoveData("parting-shot", "Parting Shot", "Dernier Mot", PokemonType.DARK, MoveCategory.STATUS, 0, pp = 20, isPivot = true, isSound = true),
        MoveData("taunt", "Taunt", "Provoc", PokemonType.DARK, MoveCategory.STATUS, 0, pp = 20),
        MoveData("nasty-plot", "Nasty Plot", "Machination", PokemonType.DARK, MoveCategory.STATUS, 0, pp = 20, isSetup = true),
        MoveData("ruination", "Ruination", "Cataclysme", PokemonType.DARK, MoveCategory.SPECIAL, 80, accuracy = 90, pp = 10),
        MoveData("memento", "Memento", "Souvenir", PokemonType.DARK, MoveCategory.STATUS, 0, pp = 10),

        // === STEEL ===
        MoveData("make-it-rain", "Make It Rain", "Ruée d'Or", PokemonType.STEEL, MoveCategory.SPECIAL, 120, pp = 5, isSpread = true),
        MoveData("flash-cannon", "Flash Cannon", "Luminocanon", PokemonType.STEEL, MoveCategory.SPECIAL, 80, pp = 10),
        MoveData("behemoth-blade", "Behemoth Blade", "Gladius Maximus", PokemonType.STEEL, MoveCategory.PHYSICAL, 100, pp = 5, isContact = true),
        MoveData("behemoth-bash", "Behemoth Bash", "Aegis Maxima", PokemonType.STEEL, MoveCategory.PHYSICAL, 100, pp = 5, isContact = true),
        MoveData("iron-head", "Iron Head", "Tête de Fer", PokemonType.STEEL, MoveCategory.PHYSICAL, 80, pp = 15, isContact = true),
        MoveData("heavy-slam", "Heavy Slam", "Tacle Lourd", PokemonType.STEEL, MoveCategory.PHYSICAL, 100, pp = 10, isContact = true, isWeightDependent = true),
        MoveData("bullet-punch", "Bullet Punch", "Pisto-Poing", PokemonType.STEEL, MoveCategory.PHYSICAL, 40, pp = 30, priority = 1, isContact = true, isPunch = true),
        MoveData("meteor-mash", "Meteor Mash", "Poing Météore", PokemonType.STEEL, MoveCategory.PHYSICAL, 90, accuracy = 90, pp = 10, isContact = true, isPunch = true),
        MoveData("steel-beam", "Steel Beam", "Métalaser", PokemonType.STEEL, MoveCategory.SPECIAL, 140, accuracy = 95, pp = 5),
        MoveData("iron-defense", "Iron Defense", "Mur de Fer", PokemonType.STEEL, MoveCategory.STATUS, 0, pp = 15, isSetup = true),

        // === PSYCHIC ===
        MoveData("psychic", "Psychic", "Psyko", PokemonType.PSYCHIC, MoveCategory.SPECIAL, 90, pp = 10),
        MoveData("psystrike", "Psystrike", "Frappe Psy", PokemonType.PSYCHIC, MoveCategory.SPECIAL, 100, pp = 10, targetsPhysicalDefense = true),
        MoveData("mist-ball", "Mist Ball", "Ball'Brume", PokemonType.PSYCHIC, MoveCategory.SPECIAL, 95, pp = 5),
        MoveData("luster-purge", "Luster Purge", "Lumi-Éclat", PokemonType.PSYCHIC, MoveCategory.SPECIAL, 95, pp = 5),
        MoveData("expanding-force", "Expanding Force", "Vaste Pouvoir", PokemonType.PSYCHIC, MoveCategory.SPECIAL, 80, pp = 10),
        MoveData("psyshock", "Psyshock", "Choc Psy", PokemonType.PSYCHIC, MoveCategory.SPECIAL, 80, pp = 10, targetsPhysicalDefense = true),
        MoveData("psychic-noise", "Psychic Noise", "Dissonance Psy", PokemonType.PSYCHIC, MoveCategory.SPECIAL, 75, pp = 10, isSound = true),
        MoveData("zen-headbutt", "Zen Headbutt", "Psykoud'Boul", PokemonType.PSYCHIC, MoveCategory.PHYSICAL, 80, accuracy = 90, pp = 15, isContact = true),
        MoveData("psychic-fangs", "Psychic Fangs", "Psycho-Croc", PokemonType.PSYCHIC, MoveCategory.PHYSICAL, 85, pp = 10, isContact = true),
        MoveData("trick-room", "Trick Room", "Distorsion", PokemonType.PSYCHIC, MoveCategory.STATUS, 0, pp = 5, priority = -7, isSpeedControl = true),
        MoveData("calm-mind", "Calm Mind", "Plénitude", PokemonType.PSYCHIC, MoveCategory.STATUS, 0, pp = 20, isSetup = true),
        MoveData("agility", "Agility", "Hâte", PokemonType.PSYCHIC, MoveCategory.STATUS, 0, pp = 30, isSetup = true, isSpeedControl = true),
        MoveData("light-screen", "Light Screen", "Mur Lumière", PokemonType.PSYCHIC, MoveCategory.STATUS, 0, pp = 30),
        MoveData("reflect", "Reflect", "Protection", PokemonType.PSYCHIC, MoveCategory.STATUS, 0, pp = 20),
        MoveData("trick", "Trick", "Tour de Magie", PokemonType.PSYCHIC, MoveCategory.STATUS, 0, pp = 10),
        MoveData("lunar-blessing", "Lunar Blessing", "Vœu Lunaire", PokemonType.PSYCHIC, MoveCategory.STATUS, 0, pp = 5, isRecovery = true),
        MoveData("rest", "Rest", "Repos", PokemonType.PSYCHIC, MoveCategory.STATUS, 0, pp = 5, isRecovery = true),

        // === POISON ===
        MoveData("sludge-bomb", "Sludge Bomb", "Bombe Beurk", PokemonType.POISON, MoveCategory.SPECIAL, 90, pp = 10),
        MoveData("sludge-wave", "Sludge Wave", "Cradovague", PokemonType.POISON, MoveCategory.SPECIAL, 95, pp = 10, isSpread = true),
        MoveData("poison-jab", "Poison Jab", "Direct Toxik", PokemonType.POISON, MoveCategory.PHYSICAL, 80, pp = 20, isContact = true),
        MoveData("gunk-shot", "Gunk Shot", "Détricanon", PokemonType.POISON, MoveCategory.PHYSICAL, 120, accuracy = 80, pp = 5),
        MoveData("dire-claw", "Dire Claw", "Griffes Funestes", PokemonType.POISON, MoveCategory.PHYSICAL, 80, pp = 15, isContact = true),
        MoveData("mortal-spin", "Mortal Spin", "Toupie Éclat", PokemonType.POISON, MoveCategory.PHYSICAL, 30, pp = 15, isHazardControl = true, isSpread = true, isContact = true),
        MoveData("toxic-spikes", "Toxic Spikes", "Pics Toxik", PokemonType.POISON, MoveCategory.STATUS, 0, pp = 20, isHazard = true),
        MoveData("toxic", "Toxic", "Toxik", PokemonType.POISON, MoveCategory.STATUS, 0, accuracy = 90, pp = 10),
        MoveData("clear-smog", "Clear Smog", "Bain de Smog", PokemonType.POISON, MoveCategory.SPECIAL, 50, accuracy = 0, pp = 15),

        // === ROCK ===
        MoveData("rock-slide", "Rock Slide", "Éboulement", PokemonType.ROCK, MoveCategory.PHYSICAL, 75, accuracy = 90, pp = 10, isSpread = true),
        MoveData("stone-edge", "Stone Edge", "Lame de Roc", PokemonType.ROCK, MoveCategory.PHYSICAL, 100, accuracy = 80, pp = 5),
        MoveData("rock-blast", "Rock Blast", "Boule Roc", PokemonType.ROCK, MoveCategory.PHYSICAL, 25, accuracy = 90, pp = 10, isMultiHit = true, minHits = 2, maxHits = 5),
        MoveData("power-gem", "Power Gem", "Rayon Gemme", PokemonType.ROCK, MoveCategory.SPECIAL, 80, pp = 20),
        MoveData("meteor-beam", "Meteor Beam", "Laser Météore", PokemonType.ROCK, MoveCategory.SPECIAL, 120, accuracy = 90, pp = 10),
        MoveData("salt-cure", "Salt Cure", "Salaison", PokemonType.ROCK, MoveCategory.PHYSICAL, 40, pp = 15),
        MoveData("stealth-rock", "Stealth Rock", "Piège de Roc", PokemonType.ROCK, MoveCategory.STATUS, 0, pp = 20, isHazard = true),
        MoveData("wide-guard", "Wide Guard", "Garde Large", PokemonType.ROCK, MoveCategory.STATUS, 0, pp = 10, priority = 3, isProtect = true),
        MoveData("ivy-cudgel-rock", "Ivy Cudgel (Rock)", "Massue Liane (Roche)", PokemonType.ROCK, MoveCategory.PHYSICAL, 100, pp = 10),

        // === BUG ===
        MoveData("u-turn", "U-turn", "Demi-Tour", PokemonType.BUG, MoveCategory.PHYSICAL, 70, pp = 20, isPivot = true, isContact = true),
        MoveData("x-scissor", "X-Scissor", "Plaie Croix", PokemonType.BUG, MoveCategory.PHYSICAL, 80, pp = 15, isContact = true),
        MoveData("bug-buzz", "Bug Buzz", "Bourdon", PokemonType.BUG, MoveCategory.SPECIAL, 90, pp = 10, isSound = true),
        MoveData("quiver-dance", "Quiver Dance", "Papillodanse", PokemonType.BUG, MoveCategory.STATUS, 0, pp = 20, isSetup = true, isSpeedControl = true),
        MoveData("sticky-web", "Sticky Web", "Toile Gluante", PokemonType.BUG, MoveCategory.STATUS, 0, pp = 20, isHazard = true, isSpeedControl = true),

        // === NORMAL ===
        MoveData("extreme-speed", "Extreme Speed", "Vitesse Extrême", PokemonType.NORMAL, MoveCategory.PHYSICAL, 80, pp = 5, priority = 2, isContact = true),
        MoveData("fake-out", "Fake Out", "Bluff", PokemonType.NORMAL, MoveCategory.PHYSICAL, 40, pp = 10, priority = 3, isContact = true),
        MoveData("feint", "Feint", "Ruse", PokemonType.NORMAL, MoveCategory.PHYSICAL, 30, pp = 10, priority = 2),
        MoveData("blood-moon", "Blood Moon", "Lune Rouge", PokemonType.NORMAL, MoveCategory.SPECIAL, 140, pp = 5),
        MoveData("hyper-voice", "Hyper Voice", "Mégaphone", PokemonType.NORMAL, MoveCategory.SPECIAL, 90, pp = 10, isSpread = true, isSound = true),
        MoveData("boomburst", "Boomburst", "Bang Sonique", PokemonType.NORMAL, MoveCategory.SPECIAL, 140, pp = 10, isSpread = true, isSound = true),
        MoveData("weather-ball", "Weather Ball", "Ball'Météo", PokemonType.NORMAL, MoveCategory.SPECIAL, 50, pp = 10, isWeatherDependent = true),
        MoveData("tera-starstorm", "Tera Starstorm", "Pluie Térastrale", PokemonType.NORMAL, MoveCategory.SPECIAL, 120, pp = 5),
        MoveData("facade", "Facade", "Façade", PokemonType.NORMAL, MoveCategory.PHYSICAL, 70, pp = 20, isContact = true),
        MoveData("body-slam", "Body Slam", "Plaquage", PokemonType.NORMAL, MoveCategory.PHYSICAL, 85, pp = 15, isContact = true),
        MoveData("rapid-spin", "Rapid Spin", "Tour Rapide", PokemonType.NORMAL, MoveCategory.PHYSICAL, 50, pp = 40, isHazardControl = true, isSpeedControl = true, isContact = true),
        MoveData("protect", "Protect", "Abri", PokemonType.NORMAL, MoveCategory.STATUS, 0, pp = 10, priority = 4, isProtect = true),
        MoveData("detect", "Detect", "Détection", PokemonType.FIGHTING, MoveCategory.STATUS, 0, pp = 5, priority = 4, isProtect = true),
        MoveData("spiky-shield", "Spiky Shield", "Pico-Défense", PokemonType.GRASS, MoveCategory.STATUS, 0, pp = 10, priority = 4, isProtect = true),
        MoveData("follow-me", "Follow Me", "Par Ici", PokemonType.NORMAL, MoveCategory.STATUS, 0, pp = 20, priority = 2),
        MoveData("helping-hand", "Helping Hand", "Coup d'Main", PokemonType.NORMAL, MoveCategory.STATUS, 0, pp = 20, priority = 5),
        MoveData("encore", "Encore", "Encore", PokemonType.NORMAL, MoveCategory.STATUS, 0, pp = 5),
        MoveData("yawn", "Yawn", "Bâillement", PokemonType.NORMAL, MoveCategory.STATUS, 0, pp = 10),
        MoveData("perish-song", "Perish Song", "Requiem", PokemonType.NORMAL, MoveCategory.STATUS, 0, pp = 5, isSound = true),
        MoveData("swords-dance", "Swords Dance", "Danse Lames", PokemonType.NORMAL, MoveCategory.STATUS, 0, pp = 20, isSetup = true),
        MoveData("shell-smash", "Shell Smash", "Exuviation", PokemonType.NORMAL, MoveCategory.STATUS, 0, pp = 15, isSetup = true, isSpeedControl = true),
        MoveData("recover", "Recover", "Soin", PokemonType.NORMAL, MoveCategory.STATUS, 0, pp = 5, isRecovery = true),
        MoveData("soft-boiled", "Soft-Boiled", "E-Coque", PokemonType.NORMAL, MoveCategory.STATUS, 0, pp = 5, isRecovery = true),
        MoveData("slack-off", "Slack Off", "Paresse", PokemonType.NORMAL, MoveCategory.STATUS, 0, pp = 5, isRecovery = true),
        MoveData("wish", "Wish", "Vœu", PokemonType.NORMAL, MoveCategory.STATUS, 0, pp = 10, isRecovery = true),
        MoveData("moonlight", "Moonlight", "Rayon Lune", PokemonType.FAIRY, MoveCategory.STATUS, 0, pp = 5, isRecovery = true),
        MoveData("substitute", "Substitute", "Clonage", PokemonType.NORMAL, MoveCategory.STATUS, 0, pp = 10),
        MoveData("return", "Return", "Retour", PokemonType.NORMAL, MoveCategory.PHYSICAL, 102, pp = 20, isContact = true),
        MoveData("double-edge", "Double-Edge", "Damoclès", PokemonType.NORMAL, MoveCategory.PHYSICAL, 120, pp = 15, isContact = true),
        MoveData("tera-blast", "Tera Blast", "Téra Explosion", PokemonType.NORMAL, MoveCategory.SPECIAL, 80, pp = 10),
        MoveData("safeguard", "Safeguard", "Rune Protect", PokemonType.NORMAL, MoveCategory.STATUS, 0, pp = 25),
        MoveData("endure", "Endure", "Ténacité", PokemonType.NORMAL, MoveCategory.STATUS, 0, pp = 10, priority = 4)
    )

    private val dynamicMoves = ConcurrentHashMap<String, MoveData>()
    private val MOVE_NORM_CACHE = ConcurrentHashMap<String, String>()

    private val coreByKey: Map<String, MoveData> = CORE_MOVES.flatMap { m ->
        listOf(
            normalize(m.id) to m,
            normalize(m.nameEn) to m,
            normalize(m.nameFr) to m
        )
    }.toMap()

    fun registerDynamicMove(move: MoveData) {
        dynamicMoves[normalize(move.id)] = move
        dynamicMoves[normalize(move.nameEn)] = move
        dynamicMoves[normalize(move.nameFr)] = move
    }

    fun findMove(nameOrId: String): MoveData? {
        val key = normalize(nameOrId)
        return coreByKey[key] ?: dynamicMoves[key]
    }

    fun allKnownMoves(): List<MoveData> {
        val extra = dynamicMoves.values.distinctBy { normalize(it.id) }.filter { normalize(it.id) !in coreByKey }
        return CORE_MOVES + extra
    }

    private fun normalize(s: String): String {
        if (s.isEmpty()) return ""
        MOVE_NORM_CACHE[s]?.let { return it }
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
        if (MOVE_NORM_CACHE.size < 1024) MOVE_NORM_CACHE[s] = out
        return out
    }
}
