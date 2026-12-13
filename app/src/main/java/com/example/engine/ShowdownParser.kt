package com.example.engine

import android.util.Base64
import com.example.data.PokemonDatabase
import com.example.data.TeamStorageRepository
import com.example.model.*
import org.json.JSONArray
import org.json.JSONObject

data class ImportUnresolvedEntry(
    val rawBlock: String,
    val rawName: String,
    val reasonFr: String
)

data class ImportParseResult(
    val members: List<TeamMember>,
    val unresolvedEntries: List<ImportUnresolvedEntry> = emptyList(),
    val warnings: List<String> = emptyList()
)

object ShowdownParser {

    /**
     * Parses a complete Pokémon Showdown / Poképaste export (compatible EN & FR, EVs & Champions SPs).
     * Never silently drops unrecognized species — returns them explicitly in [ImportParseResult.unresolvedEntries].
     */
    fun parsePokepasteDetailed(
        rawText: String,
        defaultLevel: Int = 50,
        speciesResolver: (String) -> PokemonSpecies? = { PokemonDatabase.findBySlugOrName(it) }
    ): ImportParseResult {
        val blocks = rawText.trim()
            .replace("\r\n", "\n")
            .split(Regex("\n\\s*\n"))
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val members = mutableListOf<TeamMember>()
        val unresolved = mutableListOf<ImportUnresolvedEntry>()
        val warnings = mutableListOf<String>()

        if (blocks.size > 6) {
            warnings.add("Plus de 6 blocs détectés (${blocks.size}) : seuls les 6 premiers Pokémon ont été traités.")
        }

        for (block in blocks.take(6)) {
            val lines = block.lines().map { it.trim() }.filter { it.isNotBlank() }
            if (lines.isEmpty()) continue

            val firstLine = lines[0]
            val partsAt = firstLine.split("@", limit = 2)
            var leftPart = partsAt[0].trim()
            val itemRaw = partsAt.getOrNull(1)?.trim().orEmpty()

            // Extract optional gender tag (M) or (F) at end
            var gender = ""
            val genderMatch = Regex("\\s*\\(([MF])\\)\\s*$").find(leftPart)
            if (genderMatch != null) {
                gender = genderMatch.groupValues[1]
                leftPart = leftPart.removeRange(genderMatch.range).trim()
            }

            // Extract optional Nickname (Species)
            var nickname = ""
            val speciesName: String
            val nickMatch = Regex("^(.+?)\\s*\\(([^()]+)\\)\\s*$").find(leftPart)
            if (nickMatch != null) {
                nickname = nickMatch.groupValues[1].trim()
                speciesName = nickMatch.groupValues[2].trim()
            } else {
                speciesName = leftPart
            }

            val species = speciesResolver(speciesName)
            if (species == null) {
                unresolved.add(
                    ImportUnresolvedEntry(
                        rawBlock = block,
                        rawName = speciesName,
                        reasonFr = "Espèce « $speciesName » introuvable dans le catalogue local."
                    )
                )
                continue
            }

            var ability = species.abilities.firstOrNull().orEmpty()
            var level = defaultLevel
            var isShiny = false
            var teraType = species.types.firstOrNull() ?: PokemonType.NORMAL
            var nature = Nature.SERIOUS
            var evs = StatSpread.ZERO_EVS
            var spSpread: StatSpread? = null
            var ivs = StatSpread.PERFECT_IVS
            val moves = mutableListOf<String>()

            for (line in lines.drop(1)) {
                when {
                    line.startsWith("Ability:", ignoreCase = true) || line.startsWith("Talent:", ignoreCase = true) -> {
                        val rawAb = line.substringAfter(":").trim()
                        ability = PokemonDatabase.normalizeAbilityToEn(rawAb)
                    }
                    line.startsWith("Level:", ignoreCase = true) || line.startsWith("Niveau:", ignoreCase = true) -> {
                        level = line.substringAfter(":").trim().toIntOrNull()?.coerceIn(1, 100) ?: defaultLevel
                    }
                    line.startsWith("Shiny:", ignoreCase = true) || line.startsWith("Chromatique:", ignoreCase = true) -> {
                        val valStr = line.substringAfter(":").trim().lowercase()
                        isShiny = valStr == "yes" || valStr == "oui" || valStr == "true"
                    }
                    line.startsWith("Tera Type:", ignoreCase = true) ||
                        line.startsWith("Type Téra:", ignoreCase = true) ||
                        line.startsWith("Téra:", ignoreCase = true) -> {
                        val rawTera = line.substringAfter(":").trim()
                        PokemonType.fromString(rawTera)?.let { teraType = it }
                    }
                    line.startsWith("EVs:", ignoreCase = true) -> {
                        evs = parseStatLine(line.substringAfter(":"), defaultVal = 0)
                    }
                    line.startsWith("SPs:", ignoreCase = true) || line.startsWith("SP:", ignoreCase = true) -> {
                        spSpread = parseStatLine(line.substringAfter(":"), defaultVal = 0)
                    }
                    line.startsWith("IVs:", ignoreCase = true) -> {
                        ivs = parseStatLine(line.substringAfter(":"), defaultVal = 31)
                    }
                    line.endsWith("Nature", ignoreCase = true) || line.startsWith("Nature:", ignoreCase = true) -> {
                        val rawNat = if (line.startsWith("Nature:", ignoreCase = true)) {
                            line.substringAfter(":").trim()
                        } else {
                            line.substringBeforeLast("Nature", "").trim()
                        }
                        nature = Nature.fromString(rawNat)
                    }
                    line.startsWith("-") -> {
                        val mvRaw = line.removePrefix("-").trim()
                        val resolved = PokemonDatabase.findMove(mvRaw)?.nameEn ?: mvRaw
                        if (resolved.isNotBlank() && moves.size < 4) moves.add(resolved)
                    }
                }
            }

            members.add(
                TeamMember(
                    species = species,
                    nickname = nickname,
                    gender = gender,
                    isShiny = isShiny,
                    item = PokemonDatabase.normalizeItemToEn(itemRaw),
                    ability = ability,
                    level = level,
                    teraType = teraType,
                    nature = nature,
                    evs = evs,
                    spSpread = spSpread,
                    ivs = ivs,
                    moves = moves
                )
            )
        }

        return ImportParseResult(
            members = members,
            unresolvedEntries = unresolved,
            warnings = warnings
        )
    }

    /**
     * Backward-compatible wrapper returning parsed members.
     */
    fun parsePokepaste(rawText: String, defaultLevel: Int = 50): List<TeamMember> =
        parsePokepasteDetailed(rawText, defaultLevel).members

    private fun parseStatLine(raw: String, defaultVal: Int): StatSpread {
        var hp = defaultVal; var atk = defaultVal; var def = defaultVal
        var spa = defaultVal; var spd = defaultVal; var spe = defaultVal
        raw.split("/").forEach { chunk ->
            val tokens = chunk.trim().split(Regex("\\s+"))
            if (tokens.size >= 2) {
                val value = tokens[0].toIntOrNull() ?: return@forEach
                when (tokens[1].lowercase().replace("é", "e")) {
                    "hp", "pv" -> hp = value
                    "atk", "att" -> atk = value
                    "def" -> def = value
                    "spa", "atqsp", "as" -> spa = value
                    "spd", "defsp", "ds" -> spd = value
                    "spe", "vit" -> spe = value
                }
            }
        }
        return StatSpread(hp, atk, def, spa, spd, spe)
    }

    fun exportPokepaste(
        members: List<TeamMember>,
        useStatPoints: Boolean = false,
        includeTeraType: Boolean = true
    ): String = members.joinToString("\n\n") { m ->
        buildString {
            if (m.nickname.isNotBlank() && !m.nickname.equals(m.species.showdownName, ignoreCase = true)) {
                append("${m.nickname} (${m.species.showdownName})")
            } else {
                append(m.species.showdownName)
            }
            if (m.gender == "M" || m.gender == "F") append(" (${m.gender})")
            if (m.item.isNotBlank()) append(" @ ${m.item}")
            appendLine()
            if (m.ability.isNotBlank()) appendLine("Ability: ${m.ability}")
            appendLine("Level: ${m.level}")
            if (m.isShiny) appendLine("Shiny: Yes")
            if (includeTeraType) appendLine("Tera Type: ${m.teraType.nameEn}")
            if (useStatPoints) {
                val sp = m.effectiveSpSpread
                val spParts = formatSpreadParts(sp)
                if (spParts.isNotEmpty()) appendLine("SPs: ${spParts.joinToString(" / ")}")
            } else {
                val evParts = formatSpreadParts(m.evs)
                if (evParts.isNotEmpty()) appendLine("EVs: ${evParts.joinToString(" / ")}")
            }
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

    private fun formatSpreadParts(s: StatSpread): List<String> = buildList {
        if (s.hp > 0) add("${s.hp} HP")
        if (s.atk > 0) add("${s.atk} Atk")
        if (s.def > 0) add("${s.def} Def")
        if (s.spa > 0) add("${s.spa} SpA")
        if (s.spd > 0) add("${s.spd} SpD")
        if (s.spe > 0) add("${s.spe} Spe")
    }

    fun encodeShareLink(teamName: String, regulationId: String, members: List<TeamMember>): String {
        val root = JSONObject()
        root.put("v", 2)
        root.put("n", teamName)
        root.put("r", regulationId)
        val arr = JSONArray()
        members.forEach { m ->
            val o = JSONObject()
            o.put("s", m.species.slug)
            // Embed full species snapshot for remote/non-embedded Pokémon so links work offline
            if (PokemonDatabase.findBySlug(m.species.slug) == null) {
                o.put("snap", TeamStorageRepository.serializeSpeciesSnapshot(m.species))
            }
            if (m.nickname.isNotBlank()) o.put("nk", m.nickname)
            if (m.gender.isNotBlank()) o.put("g", m.gender)
            if (m.isShiny) o.put("sh", true)
            o.put("i", m.item)
            o.put("a", m.ability)
            o.put("l", m.level)
            o.put("t", m.teraType.id)
            o.put("na", m.nature.nameEn)
            o.put("e", JSONArray(m.evs.valuesList()))
            m.spSpread?.let { o.put("sp", JSONArray(it.valuesList())) }
            o.put("iv", JSONArray(m.ivs.valuesList()))
            o.put("m", JSONArray(m.moves))
            if (m.simulateTera) o.put("st", true)
            if (m.simulateMega) o.put("sm", true)
            if (m.selectedMegaIndex != 0) o.put("mi", m.selectedMegaIndex)
            arr.put(o)
        }
        root.put("p", arr)
        val b64 = Base64.encodeToString(
            root.toString().toByteArray(Charsets.UTF_8),
            Base64.URL_SAFE or Base64.NO_WRAP
        )
        return "pokemeta://team?code=$b64"
    }

    /**
     * Decodes both `pokemeta://team?code=...` and legacy `emeraldnav://team?code=...` share links.
     */
    fun decodeShareLink(rawLinkOrCode: String): Triple<String, String, List<TeamMember>>? {
        return try {
            val trimmed = rawLinkOrCode.trim()
            val code = trimmed.substringAfter("code=", trimmed)
            val jsonStr = String(Base64.decode(code, Base64.URL_SAFE or Base64.NO_WRAP), Charsets.UTF_8)
            val root = JSONObject(jsonStr)
            val name = root.optString("n", "Équipe partagée")
            val regId = root.optString("r", com.example.data.RegulationsCatalog.DEFAULT_REGULATION_ID)
            val arr = root.optJSONArray("p") ?: return null
            val members = mutableListOf<TeamMember>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val sp = TeamStorageRepository.deserializeSpeciesSnapshot(o.optJSONObject("snap"))
                    ?: PokemonDatabase.findBySlug(o.optString("s"))
                    ?: continue
                val evArr = o.optJSONArray("e")
                val spArr = o.optJSONArray("sp")
                val ivArr = o.optJSONArray("iv")
                val mvArr = o.optJSONArray("m")
                val moves = if (mvArr != null) {
                    (0 until mvArr.length()).mapNotNull { mvArr.optString(it).takeIf(String::isNotBlank) }
                } else sp.notableMoves.take(4)

                members.add(
                    TeamMember(
                        species = sp,
                        nickname = o.optString("nk", ""),
                        gender = o.optString("g", ""),
                        isShiny = o.optBoolean("sh", false),
                        item = o.optString("i", ""),
                        ability = o.optString("a", sp.abilities.firstOrNull().orEmpty()),
                        level = o.optInt("l", 50),
                        teraType = PokemonType.fromString(o.optString("t"))
                            ?: sp.types.firstOrNull() ?: PokemonType.NORMAL,
                        nature = Nature.fromString(o.optString("na")),
                        evs = if (evArr != null && evArr.length() == 6) StatSpread(
                            evArr.optInt(0), evArr.optInt(1), evArr.optInt(2),
                            evArr.optInt(3), evArr.optInt(4), evArr.optInt(5)
                        ) else StatSpread.ZERO_EVS,
                        spSpread = if (spArr != null && spArr.length() == 6) StatSpread(
                            spArr.optInt(0), spArr.optInt(1), spArr.optInt(2),
                            spArr.optInt(3), spArr.optInt(4), spArr.optInt(5)
                        ) else null,
                        ivs = if (ivArr != null && ivArr.length() == 6) StatSpread(
                            ivArr.optInt(0, 31), ivArr.optInt(1, 31), ivArr.optInt(2, 31),
                            ivArr.optInt(3, 31), ivArr.optInt(4, 31), ivArr.optInt(5, 31)
                        ) else StatSpread.PERFECT_IVS,
                        moves = moves,
                        simulateTera = o.optBoolean("st", false),
                        simulateMega = o.optBoolean("sm", false),
                        selectedMegaIndex = o.optInt("mi", 0)
                    )
                )
            }
            if (members.isEmpty()) null else Triple(name, regId, members)
        } catch (_: Exception) {
            null
        }
    }
}
