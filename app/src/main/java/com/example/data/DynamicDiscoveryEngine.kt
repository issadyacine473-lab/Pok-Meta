package com.example.data

import com.example.engine.IssueSeverity
import com.example.engine.RegulationEngine
import com.example.model.PokemonSpecies
import com.example.model.SavedTeam
import com.example.model.TeamMember
import kotlin.random.Random

/**
 * Explicitly distinguishes verified competitive tournament archetypes from
 * PokéMeta curated compositions — never misrepresents generated teams as real tournament tops.
 */
enum class DiscoveryOrigin(val badgeFr: String) {
    COMPETITIVE_TOURNAMENT("Compétition"),
    POKEMETA_CURATED("Compo PokéMeta")
}

data class DiscoveryItem(
    val team: SavedTeam,
    val categoryFr: String,
    val origin: DiscoveryOrigin,
    val originDetailFr: String,
    val supportedRegulationIds: Set<String>
)

data class DiscoveryWindowSnapshot(
    val windowIndex: Long,
    val regulationId: String,
    val orderedTeamIds: List<String>
)

/**
 * Dynamic Discovery (100% FREE):
 * - Shuffles recommended teams deterministically every 12 hours.
 * - Preserves an identical order across app restarts within the same 12-hour window.
 * - Prevents duplicates and avoids identical consecutive orders when candidates > 1.
 * - Adapts to the selected format and verifies competitive legality via RegulationEngine.
 * - Diversifies strategic categories (Méta, Anti-méta, Méga-Évolution, Offensive, Défensive, Distorsion, Hyper Offense, Météo).
 * - Incorporates Live Meta usage trends when synced, and works 100% offline.
 */
object DynamicDiscoveryEngine {

    const val WINDOW_DURATION_MS: Long = 12L * 60L * 60L * 1000L

    fun currentWindowIndex(nowEpochMs: Long = System.currentTimeMillis()): Long =
        nowEpochMs / WINDOW_DURATION_MS

    private val bySlug by lazy { MetaDataset.ALL_META_ENTRIES.associateBy { it.slug } }

    private fun buildMember(
        prefix: String,
        slug: String,
        useSp: Boolean = false,
        megaItemOverride: String? = null
    ): TeamMember? {
        val sp: PokemonSpecies = PokemonDatabase.findBySlug(slug) ?: return null
        val set = bySlug[slug]
        val evs = set?.evs ?: com.example.model.StatSpread(4, 252, 0, 0, 0, 252)
        val item = megaItemOverride ?: set?.item.orEmpty()
        val megaIdx = if (megaItemOverride != null) {
            sp.megaForms.indexOfFirst { it.megaStone.equals(megaItemOverride, ignoreCase = true) }
        } else -1
        return TeamMember(
            uid = "disc_${prefix}_$slug",
            species = sp,
            item = item,
            ability = set?.ability ?: sp.abilities.firstOrNull().orEmpty(),
            teraType = set?.teraType ?: sp.types.firstOrNull() ?: com.example.model.PokemonType.NORMAL,
            nature = set?.nature ?: com.example.model.Nature.TIMID,
            evs = evs,
            spSpread = if (useSp) evs.toChampionsSp() else null,
            moves = set?.moves ?: sp.notableMoves.take(4),
            simulateMega = megaIdx >= 0,
            selectedMegaIndex = megaIdx.coerceAtLeast(0)
        )
    }

    private fun curatedEntry(
        id: String,
        name: String,
        regulationId: String,
        supportedRegs: Set<String>,
        categoryFr: String,
        origin: DiscoveryOrigin,
        originDetailFr: String,
        slugs: List<String>,
        useSp: Boolean = false,
        megaStoneBySlug: Map<String, String> = emptyMap()
    ): DiscoveryItem? {
        val members = slugs.mapNotNull { slug ->
            buildMember(id, slug, useSp = useSp, megaItemOverride = megaStoneBySlug[slug])
        }
        if (members.size < 6) return null
        // Deduplicate held items for Item Clause compliance where applicable
        val seenItems = mutableSetOf<String>()
        val fallbackItems = listOf("Sitrus Berry", "Focus Sash", "Covert Cloak", "Safety Goggles", "Leftovers", "Life Orb", "Rocky Helmet", "Clear Amulet")
        val sanitized = members.map { m ->
            val key = m.item.lowercase()
            if (key.isNotBlank() && seenItems.add(key)) {
                m
            } else if (megaStoneBySlug.containsKey(m.species.slug)) {
                m
            } else {
                val replacement = fallbackItems.firstOrNull { seenItems.add(it.lowercase()) } ?: ""
                m.copy(item = replacement)
            }
        }
        return DiscoveryItem(
            team = SavedTeam(
                id = "preset_$id",
                name = name,
                regulationId = regulationId,
                archetypeTag = categoryFr,
                members = sanitized,
                lastModifiedEpochMs = 0L
            ),
            categoryFr = categoryFr,
            origin = origin,
            originDetailFr = originDetailFr,
            supportedRegulationIds = supportedRegs
        )
    }

    val fullCatalog: List<DiscoveryItem> by lazy {
        val builtIn = TeamStorageRepository.defaultPreloadedTeams().map { team ->
            val (cat, origin, detail) = when (team.id) {
                TeamStorageRepository.CHAMPIONS_PRESET_ID -> Triple(
                    "Méga-Évolution",
                    DiscoveryOrigin.POKEMETA_CURATED,
                    "Composition Champions Reg M-D"
                )
                "preset_meta_reg_i" -> Triple(
                    "Méta",
                    DiscoveryOrigin.COMPETITIVE_TOURNAMENT,
                    "Archétype VGC Reg I éprouvé"
                )
                else -> Triple(
                    "Anti-méta",
                    DiscoveryOrigin.POKEMETA_CURATED,
                    "Contre-méta VGC Reg I"
                )
            }
            DiscoveryItem(
                team = team,
                categoryFr = cat,
                origin = origin,
                originDetailFr = detail,
                supportedRegulationIds = setOf(team.regulationId)
            )
        }

        val additional = listOfNotNull(
            // Champions Reg M-D (Doubles & Solo) — 100% verified Pokémon Champions M-D roster
            curatedEntry(
                id = "champ_balance_heatran",
                name = "Champions M-D — Défensive Heatran / Drattak",
                regulationId = "champions_reg_md",
                supportedRegs = setOf("champions_reg_md", "champions_reg_md_solo"),
                categoryFr = "Défensive",
                origin = DiscoveryOrigin.POKEMETA_CURATED,
                originDetailFr = "Core défensif Champions M-D",
                slugs = listOf("heatran", "salamence", "incineroar", "rillaboom", "primarina", "farigiraf"),
                useSp = true,
                megaStoneBySlug = mapOf("salamence" to "Salamencite")
            ),
            curatedEntry(
                id = "champ_offense_latios",
                name = "Champions M-D — Offensive Latios / Dracolosse",
                regulationId = "champions_reg_md",
                supportedRegs = setOf("champions_reg_md", "champions_reg_md_solo"),
                categoryFr = "Offensive",
                origin = DiscoveryOrigin.POKEMETA_CURATED,
                originDetailFr = "Tempo offensif Champions M-D",
                slugs = listOf("latios", "dragonite", "gholdengo", "incineroar", "rillaboom", "primarina"),
                useSp = true
            ),
            curatedEntry(
                id = "champ_trickroom_torkoal",
                name = "Champions M-D — Distorsion Chartor / Méga-Mysdibule",
                regulationId = "champions_reg_md",
                supportedRegs = setOf("champions_reg_md", "champions_reg_md_solo"),
                categoryFr = "Distorsion",
                origin = DiscoveryOrigin.POKEMETA_CURATED,
                originDetailFr = "Archétype Distorsion Champions M-D",
                slugs = listOf("torkoal", "mawile", "farigiraf", "indeedee-f", "kingambit", "incineroar"),
                useSp = true,
                megaStoneBySlug = mapOf("mawile" to "Mawilite")
            ),
            curatedEntry(
                id = "champ_antimeta_rotom",
                name = "Champions M-D — Anti-méta Motisma-L / Gigansel",
                regulationId = "champions_reg_md",
                supportedRegs = setOf("champions_reg_md", "champions_reg_md_solo"),
                categoryFr = "Anti-méta",
                origin = DiscoveryOrigin.POKEMETA_CURATED,
                originDetailFr = "Contre-méta Champions M-D",
                slugs = listOf("rotom-wash", "garganacl", "heatran", "latias", "scizor", "incineroar"),
                useSp = true,
                megaStoneBySlug = mapOf("scizor" to "Scizorite")
            ),
            curatedEntry(
                id = "champ_rain_swampert",
                name = "Champions M-D — Pluie Pondralugon / Méga-Laggron",
                regulationId = "champions_reg_md",
                supportedRegs = setOf("champions_reg_md", "champions_reg_md_solo"),
                categoryFr = "Météo",
                origin = DiscoveryOrigin.POKEMETA_CURATED,
                originDetailFr = "Archétype Pluie Champions M-D",
                slugs = listOf("pelipper", "archaludon", "swampert", "gholdengo", "incineroar", "rillaboom"),
                useSp = true,
                megaStoneBySlug = mapOf("swampert" to "Swampertite")
            ),
            curatedEntry(
                id = "champ_hyper_metagross",
                name = "Champions M-D — Hyper Offense Farfurex / Méga-Métalosse",
                regulationId = "champions_reg_md",
                supportedRegs = setOf("champions_reg_md", "champions_reg_md_solo"),
                categoryFr = "Hyper Offense",
                origin = DiscoveryOrigin.POKEMETA_CURATED,
                originDetailFr = "Pression rapide Champions M-D",
                slugs = listOf("sneasler", "rillaboom", "metagross", "dragapult", "whimsicott", "primarina"),
                useSp = true,
                megaStoneBySlug = mapOf("metagross" to "Metagrossite")
            ),
            // VGC Reg I / Reg G / Reg H
            curatedEntry(
                id = "sun",
                name = "Soleil — Groudon / Flotte-Mèche",
                regulationId = "vgc_reg_i",
                supportedRegs = setOf("vgc_reg_i", "vgc_reg_g"),
                categoryFr = "Météo",
                origin = DiscoveryOrigin.COMPETITIVE_TOURNAMENT,
                originDetailFr = "Archétype Soleil VGC",
                slugs = listOf("groudon", "flutter-mane", "chi-yu", "whimsicott", "incineroar", "raging-bolt")
            ),
            curatedEntry(
                id = "rain",
                name = "Pluie — Kyogre / Pondralugon",
                regulationId = "vgc_reg_i",
                supportedRegs = setOf("vgc_reg_i", "vgc_reg_g"),
                categoryFr = "Météo",
                origin = DiscoveryOrigin.COMPETITIVE_TOURNAMENT,
                originDetailFr = "Archétype Pluie VGC",
                slugs = listOf("kyogre", "archaludon", "urshifu-rapid-strike", "tornadus", "landorus", "amoonguss")
            ),
            curatedEntry(
                id = "trick_room",
                name = "Distorsion — Sylveroy-Glace / Wimessir",
                regulationId = "vgc_reg_i",
                supportedRegs = setOf("vgc_reg_i", "vgc_reg_g"),
                categoryFr = "Distorsion",
                origin = DiscoveryOrigin.COMPETITIVE_TOURNAMENT,
                originDetailFr = "Archétype Hard Trick Room VGC",
                slugs = listOf("calyrex-ice", "indeedee-f", "ursaluna-bloodmoon", "torkoal", "iron-hands", "amoonguss")
            ),
            curatedEntry(
                id = "rush",
                name = "Hyper Offense — Miraidon / Baojian",
                regulationId = "vgc_reg_i",
                supportedRegs = setOf("vgc_reg_i", "vgc_reg_g"),
                categoryFr = "Hyper Offense",
                origin = DiscoveryOrigin.COMPETITIVE_TOURNAMENT,
                originDetailFr = "Archétype Hyper Offense VGC",
                slugs = listOf("miraidon", "chien-pao", "flutter-mane", "chi-yu", "tornadus", "dragonite")
            ),
            curatedEntry(
                id = "balance",
                name = "Défensive — Terapagos / Félinferno",
                regulationId = "vgc_reg_i",
                supportedRegs = setOf("vgc_reg_i", "vgc_reg_g"),
                categoryFr = "Défensive",
                origin = DiscoveryOrigin.COMPETITIVE_TOURNAMENT,
                originDetailFr = "Archétype Balance / Bulky VGC",
                slugs = listOf("incineroar", "latias", "rillaboom", "terapagos", "urshifu-rapid-strike", "amoonguss")
            ),
            curatedEntry(
                id = "vgc_regh_balance",
                name = "VGC Reg H — Pondralugon / Bekipan",
                regulationId = "vgc_reg_h",
                supportedRegs = setOf("vgc_reg_h"),
                categoryFr = "Méta",
                origin = DiscoveryOrigin.COMPETITIVE_TOURNAMENT,
                originDetailFr = "Archétype Pluie VGC Reg H",
                slugs = listOf("archaludon", "pelipper", "gholdengo", "incineroar", "rillaboom", "amoonguss")
            ),
            // Smogon OU / BSS Solo
            curatedEntry(
                id = "ou_bulky_offense",
                name = "Smogon OU — Scalpereur / Fort-Ivoire",
                regulationId = "smogon_ou",
                supportedRegs = setOf("smogon_ou", "smogon_natdex"),
                categoryFr = "Offensive",
                origin = DiscoveryOrigin.COMPETITIVE_TOURNAMENT,
                originDetailFr = "Archétype Bulky Offense Smogon OU",
                slugs = listOf("kingambit", "great-tusk", "gholdengo", "dragapult", "landorus-therian", "primarina")
            ),
            curatedEntry(
                id = "ou_stall_defensive",
                name = "Smogon OU — Défensive Scorvol / Corvaillus",
                regulationId = "smogon_ou",
                supportedRegs = setOf("smogon_ou", "smogon_natdex"),
                categoryFr = "Défensive",
                origin = DiscoveryOrigin.POKEMETA_CURATED,
                originDetailFr = "Core défensif Smogon OU",
                slugs = listOf("gliscor", "corviknight", "dondozo", "clodsire", "garganacl", "ting-lu")
            ),
            curatedEntry(
                id = "bss_solo_offense",
                name = "BSS Solo — Dracolosse / Scalpereur",
                regulationId = "bss_solo",
                supportedRegs = setOf("bss_solo", "vgc_reg_h"),
                categoryFr = "Hyper Offense",
                origin = DiscoveryOrigin.POKEMETA_CURATED,
                originDetailFr = "Composition Solo 3v3 BSS",
                slugs = listOf("dragonite", "kingambit", "gholdengo", "ursaluna-bloodmoon", "sneasler", "primarina")
            )
        )

        (builtIn + additional).distinctBy { it.team.id }
    }

    /**
     * Selects and deterministically orders the Discovery feed for the active 12-hour window.
     */
    fun selectDiscoveryItems(
        regulation: RegulationRuleset,
        liveMeta: LiveMetaSnapshot? = null,
        nowEpochMs: Long = System.currentTimeMillis(),
        previousSnapshot: DiscoveryWindowSnapshot? = null,
        maxItems: Int = 6
    ): Pair<List<DiscoveryItem>, DiscoveryWindowSnapshot> {
        val windowIndex = currentWindowIndex(nowEpochMs)

        // 1) Filter to legal candidates for the active regulation (adapt SP/EV spread automatically)
        val legalForFormat = fullCatalog.mapNotNull { item ->
            val adaptedMembers = adaptMembersToRegulation(item.team.members, regulation)
            val report = RegulationEngine.validateTeam(adaptedMembers, regulation)
            val hasHardErrors = report.issues.any { it.severity == IssueSeverity.ERROR }
            if (!hasHardErrors) {
                item.copy(
                    team = item.team.copy(
                        regulationId = regulation.id,
                        members = adaptedMembers
                    )
                )
            } else {
                null
            }
        }

        // If a very restrictive/custom regulation matches fewer than 3 presets, complement with format-tagged catalog entries
        val pool = if (legalForFormat.size >= 3) {
            legalForFormat
        } else {
            val existingIds = legalForFormat.map { it.team.id }.toSet()
            val fallback = fullCatalog.filter { it.team.id !in existingIds }
                .filter { entry ->
                    val ownReg = RegulationsCatalog.findById(entry.team.regulationId)
                    RegulationEngine.validateTeam(entry.team.members, ownReg).issues.none { it.severity == IssueSeverity.ERROR }
                }
            (legalForFormat + fallback).distinctBy { it.team.id }
        }

        if (pool.isEmpty()) {
            return emptyList<DiscoveryItem>() to DiscoveryWindowSnapshot(windowIndex, regulation.id, emptyList())
        }

        // 2) If we already have a persisted valid order for THIS exact window & regulation, honor it for 100% restart stability
        if (previousSnapshot != null &&
            previousSnapshot.windowIndex == windowIndex &&
            previousSnapshot.regulationId == regulation.id &&
            previousSnapshot.orderedTeamIds.isNotEmpty()
        ) {
            val byId = pool.associateBy { it.team.id }
            val restored = previousSnapshot.orderedTeamIds.mapNotNull { byId[it] }
            if (restored.size >= minOf(maxItems, pool.size)) {
                return restored.take(maxItems) to previousSnapshot
            }
        }

        // 3) Compute a deterministic permutation for this 12h window, biased by Live Meta freshness & category diversity
        val prevOrderIds = previousSnapshot
            ?.takeIf { it.regulationId == regulation.id && it.windowIndex != windowIndex }
            ?.orderedTeamIds
            ?: computeRawOrder(pool, regulation.id, windowIndex - 1, liveMeta, maxItems).map { it.team.id }

        var selected = computeRawOrder(pool, regulation.id, windowIndex, liveMeta, maxItems)

        // 4) Guarantee no identical consecutive order when > 1 candidates exist
        if (selected.size > 1 && selected.map { it.team.id } == prevOrderIds.take(selected.size)) {
            selected = computeRawOrder(pool, regulation.id, windowIndex + 7919L, liveMeta, maxItems)
            if (selected.map { it.team.id } == prevOrderIds.take(selected.size)) {
                selected = selected.drop(1) + selected.first()
            }
        }

        val snapshot = DiscoveryWindowSnapshot(
            windowIndex = windowIndex,
            regulationId = regulation.id,
            orderedTeamIds = selected.map { it.team.id }
        )
        return selected to snapshot
    }

    private fun computeRawOrder(
        pool: List<DiscoveryItem>,
        regulationId: String,
        seedNonce: Long,
        liveMeta: LiveMetaSnapshot?,
        maxItems: Int
    ): List<DiscoveryItem> {
        val seed = seedNonce * 31_337L xor regulationId.hashCode().toLong()
        val rng = Random(seed)

        // Score each candidate with real Live Meta relevance + deterministic 12h shuffle jitter
        val scored = pool.map { item ->
            val metaBoost = if (liveMeta != null && liveMeta.pokemonStats.isNotEmpty()) {
                val avgUsage = item.team.members.map { m ->
                    liveMeta.pokemonStats[m.species.slug]?.usagePercent ?: 0.0
                }.average()
                (avgUsage / 100.0).coerceIn(0.0, 0.35)
            } else 0.0
            val formatAffinity = if (regulationId in item.supportedRegulationIds) 0.15 else 0.0
            val jitter = rng.nextDouble()
            item to (jitter + metaBoost + formatAffinity)
        }.sortedByDescending { it.second }.map { it.first }

        // Interleave distinct categories first to guarantee strong strategic diversity
        val chosen = mutableListOf<DiscoveryItem>()
        val usedCategories = mutableSetOf<String>()
        val usedIds = mutableSetOf<String>()

        for (item in scored) {
            if (chosen.size >= maxItems) break
            if (item.categoryFr !in usedCategories && usedIds.add(item.team.id)) {
                chosen.add(item)
                usedCategories.add(item.categoryFr)
            }
        }
        for (item in scored) {
            if (chosen.size >= maxItems) break
            if (usedIds.add(item.team.id)) {
                chosen.add(item)
            }
        }
        return chosen
    }

    private fun adaptMembersToRegulation(
        members: List<TeamMember>,
        regulation: RegulationRuleset
    ): List<TeamMember> = members.map { m ->
        val sp = if (regulation.useStatPoints) (m.spSpread ?: m.evs.toChampionsSp()) else null
        val allowMega = regulation.allowMega && m.activeMegaForm != null &&
            m.item.equals(m.activeMegaForm?.megaStone, ignoreCase = true)
        m.copy(
            level = regulation.defaultLevel,
            spSpread = sp,
            simulateMega = allowMega,
            simulateTera = if (regulation.allowTera) m.simulateTera else false
        )
    }

    fun originForTeamId(teamId: String): DiscoveryItem? =
        fullCatalog.firstOrNull { it.team.id == teamId }
}
