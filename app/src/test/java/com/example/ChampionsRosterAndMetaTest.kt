package com.example

import com.example.data.DynamicDiscoveryEngine
import com.example.data.MetaDataset
import com.example.data.PokemonDatabase
import com.example.data.RegulationSyncRepository
import com.example.data.RegulationsCatalog
import com.example.engine.LegalityStatus
import com.example.engine.RegulationEngine
import com.example.engine.ValidationStatus
import com.example.model.TeamMember
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM unit tests verifying Pokémon Champions Regulation M-D legality,
 * roster completeness, Gliscor's Toxic Orb build, and Showdown roster parsing.
 */
class ChampionsRosterAndMetaTest {

    @Test
    fun championsRegMdRejectsAbsentSpeciesAndEviolite() {
        val regMd = RegulationsCatalog.CHAMPIONS_REG_MD
        val regMdSolo = RegulationsCatalog.CHAMPIONS_REG_MD_SOLO

        val nonChampionsSlugs = listOf(
            "weezing-galar", "amoonguss", "ursaluna", "ursaluna-bloodmoon",
            "gastrodon", "porygon2", "murkrow", "clefairy",
            "clodsire", "lapras", "dachsbun"
        )
        for (slug in nonChampionsSlugs) {
            val sp = requireNotNull(PokemonDatabase.findBySlug(slug)) { "Missing embedded species $slug" }
            val evalDuo = RegulationEngine.evaluateSpecies(sp, regMd)
            val evalSolo = RegulationEngine.evaluateSpecies(sp, regMdSolo)
            assertFalse("$slug must NOT be playable in Champions M-D Duo", evalDuo.isPlayable)
            assertEquals(LegalityStatus.OUT_OF_FORMAT, evalDuo.status)
            assertFalse("$slug must NOT be playable in Champions M-D Solo", evalSolo.isPlayable)
        }

        // Legal Champions M-D staples remain playable
        val legalStaples = listOf(
            "salamence", "salamence-mega", "heatran", "latias", "latios",
            "incineroar", "rillaboom", "primarina", "gliscor", "rotom-wash",
            "garganacl", "mawile", "dondozo", "tatsugiri", "metagross", "swampert"
        )
        for (slug in legalStaples) {
            val sp = requireNotNull(PokemonDatabase.findBySlug(slug)) { "Missing embedded species $slug" }
            assertTrue("$slug must be playable in Champions M-D", RegulationEngine.isSpeciesPlayable(sp, regMd))
        }

        // Eviolite is banned in Pokémon Champions
        val evioliteMember = TeamMember(
            uid = "evio1",
            species = requireNotNull(PokemonDatabase.findBySlug("incineroar")),
            item = "Eviolite",
            ability = "Intimidate",
            moves = listOf("Fake Out", "Flare Blitz", "Knock Off", "Parting Shot")
        )
        val evioliteReport = RegulationEngine.validateTeam(listOf(evioliteMember), regMd)
        assertFalse("Eviolite must make team non-compliant in Champions M-D", evioliteReport.isCompliant)
    }

    @Test
    fun gliscorUsesToxicOrbAndChampionsMetaAndDiscoveryAreCompliant() {
        val regMd = RegulationsCatalog.CHAMPIONS_REG_MD
        val nonChampionsSlugs = setOf(
            "weezing-galar", "amoonguss", "ursaluna", "ursaluna-bloodmoon",
            "gastrodon", "porygon2", "murkrow", "clefairy",
            "clodsire", "lapras", "dachsbun"
        )

        // Gliscor (Poison Heal) must hold Toxic Orb, NEVER Flame Orb
        val gliscorMeta = requireNotNull(MetaDataset.ALL_META_ENTRIES.firstOrNull { it.slug == "gliscor" })
        assertEquals("Poison Heal", gliscorMeta.ability)
        assertEquals("Toxic Orb", gliscorMeta.item)

        // Meta threats for Champions M-D must exclude all non-Champions species
        val championsThreats = MetaDataset.legalThreatsFor(regMd).map { it.slug }.toSet()
        for (slug in nonChampionsSlugs) {
            assertFalse("$slug must not appear in Champions M-D threats", slug in championsThreats)
        }

        // Every Discovery team surfaced for Champions M-D must be 100% CONFORME
        val (discoveryItems, _) = DynamicDiscoveryEngine.selectDiscoveryItems(regMd, maxItems = 10)
        assertTrue("Expected at least 5 legal Champions M-D discovery teams", discoveryItems.size >= 5)
        for (item in discoveryItems) {
            val report = RegulationEngine.validateTeam(item.team.members, regMd)
            assertEquals(
                "Discovery team '${item.team.name}' must be CONFORME (issues: ${report.issues.map { it.messageFr }})",
                ValidationStatus.CONFORME,
                report.status
            )
            for (m in item.team.members) {
                assertFalse(
                    "Discovery team '${item.team.name}' must not contain ${m.species.slug}",
                    m.species.slug in nonChampionsSlugs
                )
            }
        }
    }

    @Test
    fun showdownChampionsParserFiltersOutPastAndIllegalSpecies() {
        val sampleFormatsData = """
            export const FormatsData = {
                incineroar: { tier: "Champions OU" },
                weezinggalar: { isNonstandard: "Past", tier: "Illegal" },
                amoonguss: { isNonstandard: "Past" },
                rotomwash: { tier: "Champions OU" },
                salamencemega: { tier: "Champions OU" },
                porygon2: { isNonstandard: "Past", tier: "NFE" },
                porygonz: { tier: "Champions OU" },
            };
        """.trimIndent()
        val parsed = RegulationSyncRepository.parseChampionsAllowedSpecies(sampleFormatsData)
        assertTrue("incineroar" in parsed)
        assertTrue("rotom-wash" in parsed)
        assertTrue("salamence-mega" in parsed)
        assertTrue("porygon-z" in parsed)
        assertFalse("weezing-galar" in parsed)
        assertFalse("amoonguss" in parsed)
        assertFalse("porygon2" in parsed)
    }

    @Test
    fun nonCompliantChampionsTeamFindsCompatibleFormatsAndAutoAdaptsCleanly() {
        val regMd = RegulationsCatalog.CHAMPIONS_REG_MD
        val illegalTeam = listOf(
            TeamMember(
                uid = "s1",
                species = requireNotNull(PokemonDatabase.findBySlug("weezing-galar")),
                item = "Sitrus Berry",
                ability = "Neutralizing Gas",
                moves = listOf("Strange Steam", "Will-O-Wisp", "Taunt", "Protect")
            ),
            TeamMember(
                uid = "s2",
                species = requireNotNull(PokemonDatabase.findBySlug("gastrodon")),
                item = "Leftovers",
                ability = "Storm Drain",
                moves = listOf("Earth Power", "Ice Beam", "Recover", "Protect")
            ),
            TeamMember(
                uid = "s3",
                species = requireNotNull(PokemonDatabase.findBySlug("heatran")),
                item = "Eviolite",
                ability = "Flash Fire",
                moves = listOf("Heat Wave", "Earth Power", "Flash Cannon", "Protect")
            ),
            TeamMember(
                uid = "s4",
                species = requireNotNull(PokemonDatabase.findBySlug("incineroar")),
                item = "Safety Goggles",
                ability = "Intimidate",
                moves = listOf("Fake Out", "Flare Blitz", "Knock Off", "Parting Shot")
            )
        )

        val before = RegulationEngine.validateTeam(illegalTeam, regMd, includeOtherFormats = true)
        assertEquals(ValidationStatus.NON_CONFORME, before.status)
        assertTrue("Expected at least 3 errors (Weezing-Galar, Gastrodon, Eviolite)", before.errorCount >= 3)
        assertTrue(
            "Expected compatible non-Champions formats where Weezing-Galar + Gastrodon are legal",
            before.compatibleRegulationIds.isNotEmpty()
        )
        assertFalse(regMd.id in before.compatibleRegulationIds)

        val (adapted, changes) = RegulationEngine.adaptTeamToRegulation(illegalTeam, regMd)
        assertEquals(illegalTeam.size, adapted.size)
        assertTrue("Expected human-readable change summary", changes.isNotEmpty())
        assertTrue("Expected Weezing-Galar replacement in changes: $changes", changes.any { it.contains("Smogogo") })
        assertTrue("Expected Gastrodon replacement in changes: $changes", changes.any { it.contains("Tritosor") })

        val after = RegulationEngine.validateTeam(adapted, regMd, includeOtherFormats = true)
        assertEquals(
            "Auto-adapted team must be 100% CONFORME in Champions M-D (issues: ${after.issues.map { it.messageFr }})",
            ValidationStatus.CONFORME,
            after.status
        )
    }
}
