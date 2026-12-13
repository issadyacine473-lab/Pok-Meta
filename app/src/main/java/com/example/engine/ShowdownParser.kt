package com.example.engine

import com.example.data.*
import com.example.data.PokemonDatabase
import com.example.model.*
import org.json.JSONArray
import org.json.JSONObject

object ShowdownParser {

    /**
     * Parses a complete Pokémon Showdown / Poképaste export (compatible EN & FR).
     */
    data class Import(val members: List<TeamMember>, val errors: List<String>)
    fun parsePokepaste(rawText: String, defaultLevel: Int = 50, champions: Boolean = false): List<TeamMember> =
        inspect(rawText, defaultLevel, champions).let { if (it.errors.isEmpty()) it.members else emptyList() }

    fun inspect(rawText: String, defaultLevel: Int = 50, champions: Boolean = false): Import {
        if (rawText.isBlank() || rawText.length > 32000) return Import(emptyList(), listOf("Texte vide ou trop long."))
        val errors = mutableListOf<String>()
        val blocks = rawText.trim()
            .replace("\r\n", "\n")
            .split(Regex("\n\\s*\n"))
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val members = mutableListOf<TeamMember>()
        if (blocks.size > 6) errors.add("Maximum de six Pokémon.")
        for ((index, block) in blocks.withIndex()) {
            fun problem(reason: String) { errors.add("N°"+(index+1)+" — "+reason) }
            val lines = block.lines().map { it.trim() }.filter { it.isNotBlank() }
            if (lines.isEmpty()) continue

            val firstLine = lines[0]
            val partsAt = firstLine.split("@")
            val rawSpeciesPart = partsAt[0].trim()
                .replace(Regex("\\s*\\([MF]\\)\\s*$"), "")
                .trim()
            val itemRaw = partsAt.getOrNull(1)?.trim().orEmpty()

            // Handle Nickname (Species) format
            val speciesName = Regex("\\(([^()]+)\\)\\s*$").find(rawSpeciesPart)?.groupValues?.get(1)
                ?: rawSpeciesPart

            val species = PokemonDatabase.findByName(speciesName)
            if (species == null) problem("Pokémon inconnu : $speciesName")
            val nick = if (rawSpeciesPart.endsWith("($speciesName)")) rawSpeciesPart.removeSuffix("($speciesName)").trim() else ""
            val gender = Regex("""\(([MF])\)$""").find(partsAt.first().trim())?.groupValues?.get(1).orEmpty()
            var shiny = false
            if (partsAt.size > 2 || (itemRaw.isNotBlank() && !Catalog.knownItem(itemRaw))) problem("Objet inconnu : $itemRaw")
            var ability = species?.abilities?.firstOrNull().orEmpty()
            var level = defaultLevel
            var teraType = species?.types?.firstOrNull() ?: PokemonType.NORMAL
            var nature = Nature.SERIOUS
            var evs = StatSpread.ZERO_EVS
            var ivs = StatSpread.PERFECT_IVS
            val moves = mutableListOf<String>()

            for (line in lines.drop(1)) {
                val value = line.substringAfter(":").trim()
                when {
                    line.startsWith("Shiny:",true) || line.startsWith("Chromatique:",true) -> {
                        if (value.lowercase() !in listOf("yes","no","oui","non")) problem(line)
                        shiny = value.lowercase() in listOf("yes","oui")
                    }
                    line.startsWith("Ability:", ignoreCase = true) || line.startsWith("Talent:", ignoreCase = true) -> {
                        val rawAb = line.substringAfter(":").trim()
                        ability = PokemonDatabase.normalizeAbilityToEn(rawAb)
                        if (species != null && ability !in species.abilities) problem("Talent incompatible : $rawAb")
                    }
                    line.startsWith("Level:", ignoreCase = true) || line.startsWith("Niveau:", ignoreCase = true) -> {
                        val v = value.toIntOrNull()
                        if (v == null || v !in 1..100) problem(line) else level = v
                    }
                    line.startsWith("Tera Type:", ignoreCase = true) || line.startsWith("Type Téra:", ignoreCase = true) || line.startsWith("Téra:", ignoreCase = true) -> {
                        val rawTera = line.substringAfter(":").trim()
                        PokemonType.fromString(rawTera)?.let { teraType = it } ?: problem(line)
                    }
                    line.startsWith("EVs:", ignoreCase = true) -> {
                        runCatching { parseStatLine(value,0,if (champions) 32 else 252) }
                            .onSuccess { evs = it }.onFailure { problem(line) }
                    }
                    line.startsWith("IVs:", ignoreCase = true) -> {
                        runCatching { parseStatLine(value,31,31) }
                            .onSuccess { ivs = it }.onFailure { problem(line) }
                    }
                    line.endsWith("Nature", ignoreCase = true) || line.startsWith("Nature:", ignoreCase = true) -> {
                        val rawNat = if (line.startsWith("Nature:", ignoreCase = true)) {
                            line.substringAfter(":").trim()
                        } else {
                            line.dropLast(6).trim()
                        }
                        nature = Nature.entries.firstOrNull { n -> listOf(n.nameEn,n.nameFr).any {
                            PokemonDatabase.normalizeKey(it) == PokemonDatabase.normalizeKey(rawNat)
                        } } ?: run { problem(line); nature }
                    }
                    line.startsWith("-") -> {
                        val mvRaw = line.removePrefix("-").trim()
                        val resolved = PokemonDatabase.findMove(mvRaw)?.nameEn ?: mvRaw
                        if (PokemonDatabase.findMove(mvRaw) == null) problem("Attaque inconnue : $mvRaw")
                        if (resolved in moves || moves.size >= 4) problem("Attaque en double ou en trop : $mvRaw")
                        moves.add(resolved)
                    }
                    else -> problem("Champ non reconnu : $line")
                }
            }
            if (evs.total > (if (champions) 66 else 510)) problem("Total de points excessif")
            if (species == null) continue
            members.add(
                TeamMember(
                    species = species,
                    item = PokemonDatabase.normalizeItemToEn(itemRaw),
                    ability = ability,
                    level = level,
                    teraType = teraType,
                    nature = nature,
                    nickname = nick, gender = gender, shiny = shiny,
                    points = if (champions) evs else StatSpread(),
                    evs = if (champions) StatSpread() else evs,
                    ivs = ivs,
                    moves = moves
                )
            )
        }
        return Import(members, errors)
    }

    private fun parseStatLine(raw: String, default: Int, max: Int): StatSpread {
        val a = MutableList(6) { default }
        val used = mutableSetOf<Int>()
        for (part in raw.split("/")) {
            val fields = part.trim().split(Regex("\\s+"),limit=2)
            val i = when (PokemonDatabase.normalizeKey(fields[1])) {
                "hp","pv" -> 0
                "atk","att","atq" -> 1
                "def" -> 2
                "spa","atqsp","as","atkspe","atqspe" -> 3
                "spd","defsp","ds","defspe" -> 4
                "spe","vit" -> 5
                else -> error("Statistique inconnue")
            }
            require(used.add(i))
            a[i] = fields.first().toInt().also { require(it in 0..max) }
        }
        return a.spread()
    }

    fun exportPokepaste(members: List<TeamMember>, champions: Boolean = false): String = members.joinToString("\n\n") { m ->
        buildString {
            val spread = if (champions) m.points else m.evs
            append(if (m.nickname.isBlank()) m.species.showdownName else "${m.nickname} (${m.species.showdownName})")
            if (m.gender.isNotBlank()) append(" (${m.gender})")
            if (m.item.isNotBlank()) append(" @ ${m.item}")
            appendLine()
            if (m.ability.isNotBlank()) appendLine("Ability: ${m.ability}")
            appendLine("Level: ${m.level}")
            if (m.shiny) appendLine("Shiny: Yes")
            if (!champions) appendLine("Tera Type: ${m.teraType.nameEn}")
            val evParts = buildList {
                if (spread.hp > 0) add("${spread.hp} HP")
                if (spread.atk > 0) add("${spread.atk} Atk")
                if (spread.def > 0) add("${spread.def} Def")
                if (spread.spa > 0) add("${spread.spa} SpA")
                if (spread.spd > 0) add("${spread.spd} SpD")
                if (spread.spe > 0) add("${spread.spe} Spe")
            }
            if (evParts.isNotEmpty()) appendLine("EVs: ${evParts.joinToString(" / ")}")
            appendLine("${m.nature.nameEn} Nature")
            val ivParts = buildList {
                if (m.ivs.hp != 31) add("${m.ivs.hp} HP")
                if (m.ivs.atk != 31) add("${m.ivs.atk} Atk")
                if (m.ivs.def != 31) add("${m.ivs.def} Def")
                if (m.ivs.spa != 31) add("${m.ivs.spa} SpA")
                if (m.ivs.spd != 31) add("${m.ivs.spd} SpD")
                if (m.ivs.spe != 31) add("${m.ivs.spe} Spe")
            }
            if (ivParts.isNotEmpty()) appendLine("IVs: ${ivParts.joinToString(" / ")}")
            m.moves.take(4).forEach { mv -> appendLine("- $mv") }
        }.trimEnd()
    }

    fun encodeShareLink(teamName: String, regulationId: String, members: List<TeamMember>, custom: String? = null): String {
        val raw = TeamCodec.encode(SavedTeam(name=teamName, regulationId=regulationId, members=members, customRules=custom))
        return "pokemeta://team?code=" + LinkEncoding.encode(raw.toString())
    }

    fun decodeShareLink(raw: String): SavedTeam? = runCatching {
        require(raw.length <= 65536)
        val j = JSONObject(LinkEncoding.decode(raw.trim().lineSequence().first().substringAfter("code=").substringBefore('&')))
        if (j.has("members")) return@runCatching TeamCodec.decode(j)
        val a = j.getJSONArray("p")
        require(a.length() in 1..6)
        val map = mapOf("s" to "slug","i" to "item","a" to "ability","l" to "level","t" to "teraType",
            "na" to "nature","e" to "evs","iv" to "ivs","m" to "moves")
        for (i in 0 until a.length()) {
            val o = a.getJSONObject(i)
            map.forEach { (old,new) -> o.put(new,o.get(old)) }
        }
        TeamCodec.decode(j.put("members",a).put("name",j.getString("n")).put("regulationId",j.getString("r")))
    }.getOrNull()
}
