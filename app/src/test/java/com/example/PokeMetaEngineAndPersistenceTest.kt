package com.example

import com.example.ai.AiTeamValidator
import com.example.ai.GeneratedMemberBlueprint
import com.example.ai.GeneratedTeamBlueprint
import com.example.data.DynamicDiscoveryEngine
import com.example.data.MetaDataset
import com.example.data.MoveCatalog
import com.example.data.PokemonDatabase
import com.example.data.RegulationSyncRepository
import com.example.data.RegulationsCatalog
import com.example.data.TeamStorageRepository
import com.example.engine.*
import com.example.model.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PokeMetaEngineAndPersistenceTest {

    // -------------------------------------------------------------------------
    // 1. Offline Persistence: Champions team + custom remote PokéAPI species
    // -------------------------------------------------------------------------
    @Test
    fun `offline save and reload preserves all species including remote PokeAPI species without Incineroar fallback`() {
        val slugs = listOf("latias", "zoroark", "primarina", "scizor", "salamence", "raichu")
        val teamMembers = slugs.mapIndexed { idx, slug ->
            val sp = requireNotNull(PokemonDatabase.findBySlugOrName(slug)) { "Species missing: $slug" }
            TeamMember(
                uid = "slot_$idx",
                species = sp,
                nickname = if (idx == 0) "Eon" else "",
                gender = if (idx == 0) "F" else "",
                isShiny = idx == 1,
                item = "Leftovers",
                ability = sp.abilities.first(),
                nature = Nature.TIMID,
                evs = StatSpread(4, 0, 0, 252, 0, 252),
                ivs = StatSpread(31, 0, 31, 31, 31, 31),
                spSpread = StatSpread(2, 0, 0, 32, 0, 32),
                teraType = sp.types.first(),
                moves = sp.notableMoves.take(4)
            )
        }

        // Synthetic remote PokéAPI species NOT in embedded PokemonDatabase
        val remoteSpecies = PokemonSpecies(
            id = 206,
            slug = "dunsparce",
            showdownName = "Dunsparce",
            nameEn = "Dunsparce",
            nameFr = "Insolourdo",
            types = listOf(PokemonType.NORMAL),
            baseStats = BaseStats(100, 70, 70, 65, 65, 45),
            abilities = listOf("Serene Grace", "Run Away", "Rattled"),
            notableMoves = listOf("Body Slam", "Protect", "Roost", "Glare"),
            isFromRemoteApi = true,
            learnset = setOf("bodyslam", "protect", "roost", "glare"),
            isLearnsetComplete = true,
            isDataComplete = true
        )
        val remoteMember = TeamMember(
            uid = "remote_slot",
            species = remoteSpecies,
            item = "Eviolite",
            ability = "Serene Grace",
            nature = Nature.CAREFUL,
            evs = StatSpread(252, 4, 0, 0, 252, 0),
            moves = listOf("Body Slam", "Protect", "Roost", "Glare")
        )

        val saved = listOf(
            SavedTeam(
                id = "team_champions_test",
                name = "Test Champions Offline",
                regulationId = RegulationsCatalog.DEFAULT_REGULATION_ID,
                members = teamMembers,
                archetypeTag = "TEST"
            ),
            SavedTeam(
                id = "team_remote_test",
                name = "Test Remote Species",
                regulationId = RegulationsCatalog.DEFAULT_REGULATION_ID,
                members = listOf(remoteMember),
                archetypeTag = "REMOTE"
            )
        )

        val json = TeamStorageRepository.serializeSavedTeamsToJson(saved)
        val restored = TeamStorageRepository.deserializeSavedTeamsFromJson(json)

        assertEquals(2, restored.size)
        val restoredSlugs = restored[0].members.map { it.species.slug }
        assertEquals(slugs, restoredSlugs)
        assertFalse(restoredSlugs.contains("incineroar"))
        assertEquals("Eon", restored[0].members[0].nickname)
        assertEquals("F", restored[0].members[0].gender)
        assertTrue(restored[0].members[1].isShiny)
        assertEquals(0, restored[0].members[0].ivs.atk)
        assertEquals(StatSpread(2, 0, 0, 32, 0, 32), restored[0].members[0].spSpread)

        val restoredRemote = restored[1].members.single()
        assertEquals("dunsparce", restoredRemote.species.slug)
        assertEquals("Insolourdo", restoredRemote.species.nameFr)
        assertEquals(206, restoredRemote.species.id)
        assertEquals(100, restoredRemote.species.baseStats.hp)
        assertTrue(restoredRemote.species.learnset.contains("bodyslam"))
    }

    // -------------------------------------------------------------------------
    // 2. Showdown Poképaste & Share Link round-trip + unresolved reporting
    // -------------------------------------------------------------------------
    @Test
    fun `pokepaste and share link round-trip preserves full metadata and reports unresolved species`() {
        val paste = """
            Eon (Latias) (F) @ Soul Dew
            Ability: Levitate
            Level: 50
            Shiny: Yes
            Tera Type: Steel
            EVs: 252 HP / 4 Def / 252 Spe
            IVs: 0 Atk
            Timid Nature
            - Mist Ball
            - Tailwind
            - Ice Beam
            - Protect

            MissingnoFake @ Leftovers
            Ability: Pressure
            - Protect
        """.trimIndent()

        val result = ShowdownParser.parsePokepasteDetailed(paste)
        assertEquals(1, result.members.size)
        assertEquals(1, result.unresolvedEntries.size)
        assertTrue(result.unresolvedEntries.first().rawName.contains("MissingnoFake"))

        val latias = result.members.first()
        assertEquals("latias", latias.species.slug)
        assertEquals("Eon", latias.nickname)
        assertEquals("F", latias.gender)
        assertTrue(latias.isShiny)
        assertEquals("Soul Dew", latias.item)
        assertEquals("Levitate", latias.ability)
        assertEquals(50, latias.level)
        assertEquals(PokemonType.STEEL, latias.teraType)
        assertEquals(0, latias.ivs.atk)
        assertEquals(Nature.TIMID, latias.nature)

        val exported = ShowdownParser.exportPokepaste(result.members, useStatPoints = false, includeTeraType = true)
        assertTrue(exported.contains("Eon (Latias) (F) @ Soul Dew"))
        assertTrue(exported.contains("Shiny: Yes"))
        assertTrue(exported.contains("IVs: 0 Atk"))
        assertTrue(exported.contains("Tera Type: Steel"))

        val shareLink = ShowdownParser.encodeShareLink("Equipe Eon", RegulationsCatalog.DEFAULT_REGULATION_ID, result.members)
        assertTrue(shareLink.startsWith("pokemeta://team?code="))
        val decoded = ShowdownParser.decodeShareLink(shareLink)
        assertNotNull(decoded)
        assertEquals("Equipe Eon", decoded!!.first)
        assertEquals("latias", decoded.third.first().species.slug)

        // Legacy emeraldnav:// prefix backward compatibility
        val legacyLink = shareLink.replace("pokemeta://", "emeraldnav://")
        assertNotNull(ShowdownParser.decodeShareLink(legacyLink))
    }

    // -------------------------------------------------------------------------
    // 3. Canonical Species Clause: Iron Paradoxes distinct vs Rotom forms same
    // -------------------------------------------------------------------------
    @Test
    fun `canonical species clause distinguishes Iron Paradoxes and catches duplicate Rotom forms`() {
        val hands = requireNotNull(PokemonDatabase.findBySlugOrName("iron-hands"))
        val bundle = requireNotNull(PokemonDatabase.findBySlugOrName("iron-bundle"))
        val valiant = requireNotNull(PokemonDatabase.findBySlugOrName("iron-valiant"))

        assertEquals("iron-hands", hands.baseSpeciesKey)
        assertEquals("iron-bundle", bundle.baseSpeciesKey)
        assertEquals("iron-valiant", valiant.baseSpeciesKey)

        val ironTeam = listOf(hands, bundle, valiant).mapIndexed { i, sp ->
            TeamMember(
                uid = "iron_$i",
                species = sp,
                item = listOf("Assault Vest", "Booster Energy", "Focus Sash")[i],
                ability = sp.abilities.first(),
                moves = sp.notableMoves.take(4)
            )
        }
        val ironValidation = RegulationEngine.validateTeam(ironTeam, RegulationsCatalog.VGC_REG_I)
        assertFalse(ironValidation.issues.any { it.messageFr.contains("Species Clause") })

        val rotomW = requireNotNull(PokemonDatabase.findBySlugOrName("rotom-wash"))
        val rotomH = requireNotNull(PokemonDatabase.findBySlugOrName("rotom-heat"))
        assertEquals("rotom", rotomW.baseSpeciesKey)
        assertEquals("rotom", rotomH.baseSpeciesKey)

        val rotomTeam = listOf(
            TeamMember("r1", rotomW, item = "Sitrus Berry", ability = "Levitate", moves = rotomW.notableMoves.take(4)),
            TeamMember("r2", rotomH, item = "Safety Goggles", ability = "Levitate", moves = rotomH.notableMoves.take(4))
        )
        val rotomValidation = RegulationEngine.validateTeam(rotomTeam, RegulationsCatalog.VGC_REG_H)
        assertTrue(rotomValidation.issues.any { it.messageFr.contains("Species Clause") })
        assertEquals(ValidationStatus.NON_CONFORME, rotomValidation.status)
    }

    // -------------------------------------------------------------------------
    // 4. Move Catalog & Dynamic Type/BP Resolution (Ice Punch & Weather Ball)
    // -------------------------------------------------------------------------
    @Test
    fun `Ice Punch and Weather Ball are recognized with dynamic Weather Ball type and power under Rain and Sun`() {
        val icePunch = MoveCatalog.findMove("Ice Punch")
        val weatherBall = MoveCatalog.findMove("Weather Ball")
        assertNotNull(icePunch)
        assertNotNull(weatherBall)
        assertEquals(PokemonType.ICE, icePunch!!.type)
        assertEquals(75, icePunch.power)
        assertEquals(PokemonType.NORMAL, weatherBall!!.type)
        assertEquals(50, weatherBall.power)

        val venusaur = requireNotNull(PokemonDatabase.findBySlugOrName("venusaur"))
        val scizor = requireNotNull(PokemonDatabase.findBySlugOrName("scizor"))
        val attacker = TeamMember(
            uid = "v1",
            species = venusaur,
            ability = "Chlorophyll",
            nature = Nature.MODEST,
            evs = StatSpread(4, 0, 0, 252, 0, 252),
            moves = listOf("Weather Ball", "Sludge Bomb", "Energy Ball", "Protect")
        )
        val defender = TeamMember(
            uid = "s1",
            species = scizor,
            ability = "Technician",
            nature = Nature.ADAMANT,
            evs = StatSpread(252, 252, 4, 0, 0, 0),
            moves = listOf("Bullet Punch", "U-turn", "Close Combat", "Protect")
        )

        val clearCtx = BattleContext(level = 50, weather = WeatherCondition.NONE)
        val sunCtx = BattleContext(level = 50, weather = WeatherCondition.SUN)
        val rainCtx = BattleContext(level = 50, weather = WeatherCondition.RAIN)

        val dmgClear = DamageCalculationEngine.calculateDamage(attacker, defender, "Weather Ball", clearCtx)
        val dmgSun = DamageCalculationEngine.calculateDamage(attacker, defender, "Weather Ball", sunCtx)
        val dmgRain = DamageCalculationEngine.calculateDamage(attacker, defender, "Weather Ball", rainCtx)

        assertEquals(PokemonType.NORMAL, dmgClear.effectiveType)
        assertEquals(PokemonType.FIRE, dmgSun.effectiveType)
        assertEquals(4.0, dmgSun.typeEffectiveness, 0.001)
        assertEquals(PokemonType.WATER, dmgRain.effectiveType)
        assertTrue("Weather Ball under Sun (4x Fire + Sun boost + 100 BP) must OHKO Scizor", dmgSun.minPercent >= 100.0)
        assertTrue("Weather Ball under Rain must deal much more than clear Weather Ball", dmgRain.maxDamage > dmgClear.maxDamage * 2)

        // AffinityEngine must reflect Fire offensive coverage from Weather Ball under Sun
        val offSun = AffinityEngine.analyzeTeam(listOf(attacker), weather = WeatherCondition.SUN).offensive
        assertTrue((offSun.superEffectiveCounts[PokemonType.STEEL] ?: 0) >= 1)
    }

    // -------------------------------------------------------------------------
    // 5. Trick Room impacts TurnOrderEngine, SpeedEngine & ThreatAssessment
    // -------------------------------------------------------------------------
    @Test
    fun `toggling Trick Room flips turn order and changes threat outspeedsCount`() {
        val reg = RegulationsCatalog.VGC_REG_I
        val torkoal = TeamMember(
            uid = "tk",
            species = requireNotNull(PokemonDatabase.findBySlugOrName("torkoal")),
            item = "Charcoal",
            ability = "Drought",
            nature = Nature.QUIET,
            evs = StatSpread(252, 0, 0, 252, 4, 0),
            ivs = StatSpread(31, 0, 31, 31, 31, 0),
            moves = listOf("Eruption", "Heat Wave", "Earth Power", "Protect")
        )
        val fastFlutter = TeamMember(
            uid = "fm",
            species = requireNotNull(PokemonDatabase.findBySlugOrName("flutter-mane")),
            item = "Focus Sash",
            ability = "Protosynthesis",
            nature = Nature.TIMID,
            evs = StatSpread(4, 0, 0, 252, 0, 252),
            moves = listOf("Moonblast", "Shadow Ball", "Icy Wind", "Protect")
        )

        val normalCtx = BattleContext.fromRegulation(reg, trickRoomActive = false)
        val trCtx = BattleContext.fromRegulation(reg, trickRoomActive = true)

        val torkoalSpeed = SpeedEngine.calculateEffectiveSpeed(torkoal, normalCtx).first
        val flutterSpeed = SpeedEngine.calculateEffectiveSpeed(fastFlutter, normalCtx).first

        val orderNormal = TurnOrderEngine.resolveOrder(
            TurnActor(torkoalSpeed, 0),
            TurnActor(flutterSpeed, 0),
            trickRoomActive = false
        )
        val orderTr = TurnOrderEngine.resolveOrder(
            TurnActor(torkoalSpeed, 0),
            TurnActor(flutterSpeed, 0),
            trickRoomActive = true
        )
        assertEquals(TurnOrderOutcome.SECOND_ACTS_FIRST, orderNormal)
        assertEquals(TurnOrderOutcome.FIRST_ACTS_FIRST, orderTr)

        // Priority bracket +1 still beats bracket 0 even under Trick Room
        val priorityOrder = TurnOrderEngine.resolveOrder(
            TurnActor(flutterSpeed, 1),
            TurnActor(torkoalSpeed, 0),
            trickRoomActive = true
        )
        assertEquals(TurnOrderOutcome.FIRST_ACTS_FIRST, priorityOrder)

        // Full analysis with slow team: Trick Room must reduce outspeedsCount for fast threats
        val slowAnalysisNormal = ThreatAndRecommenderEngine.runFullAnalysis(listOf(torkoal), reg, normalCtx)
        val slowAnalysisTr = ThreatAndRecommenderEngine.runFullAnalysis(listOf(torkoal), reg, trCtx)
        val fastThreatNormal = slowAnalysisNormal.threats.firstOrNull { it.entry.slug == "calyrex-shadow" }
        val fastThreatTr = slowAnalysisTr.threats.firstOrNull { it.entry.slug == "calyrex-shadow" }
        assertNotNull(fastThreatNormal)
        assertNotNull(fastThreatTr)
        assertEquals(1, fastThreatNormal!!.outspeedsCount)
        assertEquals(0, fastThreatTr!!.outspeedsCount)
    }

    // -------------------------------------------------------------------------
    // 6. Micro-adjustments only suggest learnable legal moves (never illegal)
    // -------------------------------------------------------------------------
    @Test
    fun `micro adjustments only suggest learnable moves for the target species`() {
        val reg = RegulationsCatalog.CHAMPIONS_REG_MD
        val preset = TeamStorageRepository.defaultChampionsPreset()
        val analysis = ThreatAndRecommenderEngine.runFullAnalysis(preset.members, reg)

        val moveAdjustments = analysis.microAdjustments.filter { it.kind == AdjustmentKind.MOVE }
        for (adj in moveAdjustments) {
            val member = preset.members.first { it.uid == adj.memberUid }
            assertEquals(
                "Suggested move ${adj.newValue} must be learnable by ${member.species.nameEn}",
                true,
                member.species.canLearnMove(adj.newValue)
            )
            assertFalse(
                "Suggested move must not duplicate an already equipped move",
                member.moves.any { it.equals(adj.newValue, ignoreCase = true) }
            )
        }
    }

    // -------------------------------------------------------------------------
    // 7. AI Team Validation Gate rejects illegal AI teams
    // -------------------------------------------------------------------------
    @Test
    fun `AiTeamValidator rejects illegal AI teams with banned species or unlearnable moves`() = runBlocking {
        val illegalBlueprint = GeneratedTeamBlueprint(
            teamName = "Illegal AI Squad",
            strategySummary = "Test",
            members = listOf(
                // Miraidon is banned in Champions Reg M-D (0 Restricted)
                GeneratedMemberBlueprint(
                    speciesSlug = "miraidon",
                    item = "Choice Specs",
                    ability = "Hadron Engine",
                    nature = "Timid",
                    teraType = "Electric",
                    evHp = 4, evAtk = 0, evDef = 0, evSpa = 252, evSpd = 0, evSpe = 252,
                    moves = listOf("Electro Drift", "Draco Meteor", "Volt Switch", "Protect")
                ),
                // Latias with illegal move Spore
                GeneratedMemberBlueprint(
                    speciesSlug = "latias",
                    item = "Soul Dew",
                    ability = "Levitate",
                    nature = "Timid",
                    teraType = "Steel",
                    evHp = 252, evAtk = 0, evDef = 0, evSpa = 4, evSpd = 0, evSpe = 252,
                    moves = listOf("Spore", "Mist Ball", "Tailwind", "Protect")
                )
            )
        )

        val result = AiTeamValidator.validateBlueprint(
            blueprint = illegalBlueprint,
            regulation = RegulationsCatalog.CHAMPIONS_REG_MD,
            speciesResolver = { slug -> PokemonDatabase.findBySlugOrName(slug) }
        )

        assertFalse("Illegal AI blueprint must NEVER be accepted", result.isAccepted)
        assertTrue(result.rejectionReasonsFr.isNotEmpty())
    }

    // -------------------------------------------------------------------------
    // 8. Incomplete / Unverified data can NEVER be marked CONFORME
    // -------------------------------------------------------------------------
    @Test
    fun `incomplete or unverified member data returns VERIFICATION_INCOMPLETE and never CONFORME`() {
        val incompleteSpecies = PokemonSpecies(
            id = 9999,
            slug = "unverified-mon",
            showdownName = "UnverifiedMon",
            nameEn = "UnverifiedMon",
            nameFr = "Inconnu",
            types = listOf(PokemonType.NORMAL),
            baseStats = BaseStats(80, 80, 80, 80, 80, 80),
            abilities = listOf("Pressure"),
            notableMoves = listOf("Protect"),
            isFromRemoteApi = true,
            learnset = emptySet(),
            isLearnsetComplete = false,
            isDataComplete = false
        )
        val member = TeamMember(
            uid = "inc1",
            species = incompleteSpecies,
            item = "Leftovers",
            ability = "Pressure",
            moves = listOf("Protect")
        )
        val report = RegulationEngine.validateTeam(listOf(member), RegulationsCatalog.VGC_REG_I)
        assertFalse("Unverified team must never have isCompliant == true", report.isCompliant)
        assertEquals(ValidationStatus.VERIFICATION_INCOMPLETE, report.status)
        assertEquals(LegalityStatus.UNVERIFIED, report.slotStatuses["inc1"]?.status)
    }

    // -------------------------------------------------------------------------
    // 9. Replacement before/after simulation preserves BattleContext
    // -------------------------------------------------------------------------
    @Test
    fun `replacement simulation uses the exact active BattleContext`() {
        val reg = RegulationsCatalog.CHAMPIONS_REG_MD
        val preset = TeamStorageRepository.defaultChampionsPreset()
        val ctx = BattleContext.fromRegulation(
            regulation = reg,
            userTailwind = true,
            trickRoomActive = true,
            weather = WeatherCondition.RAIN,
            terrain = TerrainCondition.ELECTRIC
        )

        val analysis = ThreatAndRecommenderEngine.runFullAnalysis(preset.members, reg, ctx)
        assertEquals(ctx, analysis.battleContext)
        val firstRep = (analysis.metaReplacements + analysis.antiMetaReplacements).firstOrNull()
        if (firstRep != null) {
            assertEquals(analysis.scores.overall, firstRep.beforeScores.overall)
            assertEquals(analysis.scores.defense, firstRep.beforeScores.defense)
            assertEquals(analysis.threats.count { it.severity == ThreatSeverity.CRITICAL }, firstRep.criticalThreatsBefore)
        }
    }

    // -------------------------------------------------------------------------
    // 10. Champions Reg M-D Default Rules, SP Math & Paradox Tie-Break
    // -------------------------------------------------------------------------
    @Test
    fun `Champions Reg M-D default team is 100 percent compliant and exact SP and Paradox tie-break math hold`() {
        val regMd = RegulationsCatalog.currentChampionsRegulation()
        assertEquals("champions_reg_md", regMd.id)
        assertTrue(regMd.useStatPoints)
        assertEquals(66, regMd.maxTotalSp)
        assertEquals(32, regMd.maxSingleSp)
        assertTrue(regMd.allowMega)
        assertFalse(regMd.allowTera)

        val preset = TeamStorageRepository.defaultChampionsPreset()
        val validation = RegulationEngine.validateTeam(preset.members, regMd)
        assertEquals(
            "Default Champions Reg M-D team must be CONFORME (issues: ${validation.issues.map { it.messageFr }})",
            ValidationStatus.CONFORME,
            validation.status
        )
        assertTrue(validation.isCompliant)

        // Exact Champions SP stat check: Level 50, base 100, IV 31, 32 SP, Neutral nature -> floor((200+31)*50/100)+5+32 = 115+5+32 = 152
        val spStat = StatCalculationEngine.calculateOtherStat(
            base = 100,
            iv = 31,
            ev = 0,
            level = 50,
            nature = Nature.SERIOUS,
            statKey = StatKey.ATK,
            useStatPoints = true,
            sp = 32
        )
        assertEquals(152, spStat)

        // Exact Protosynthesis/Quark Drive tie-break: Atk > Def > SpA > SpD > Spe
        val tiedStats = CalculatedStats(hp = 180, atk = 150, def = 150, spa = 150, spd = 150, spe = 150)
        val protoMon = TeamMember(
            uid = "proto",
            species = requireNotNull(PokemonDatabase.findBySlugOrName("flutter-mane")),
            item = "Booster Energy",
            ability = "Protosynthesis",
            moves = listOf("Moonblast", "Shadow Ball", "Icy Wind", "Protect")
        )
        assertEquals(
            StatKey.ATK,
            StatCalculationEngine.activeParadoxBoost(protoMon, tiedStats, BattleContext(level = 50))
        )

        // Sub-legendary outside Reg M-D pool (e.g., Landorus-Therian) is rejected in Reg M-D
        val lando = requireNotNull(PokemonDatabase.findBySlugOrName("landorus-therian"))
        val landoEval = RegulationEngine.evaluateSpecies(lando, regMd)
        assertFalse("Landorus-Therian must be banned in Champions Reg M-D", landoEval.isPlayable)
    }

    // -------------------------------------------------------------------------
    // 11. Zero spurious VERIFICATION_INCOMPLETE on preloaded teams, empty teams & sync
    // -------------------------------------------------------------------------
    @Test
    fun `all preloaded teams verify CONFORME, empty team returns EMPTY, and RegulationSync never downgrades M-D`() {
        // Every preloaded team must be 100% CONFORME in its own regulation
        for (preset in TeamStorageRepository.defaultPreloadedTeams()) {
            val reg = RegulationsCatalog.findById(preset.regulationId)
            val report = RegulationEngine.validateTeam(preset.members, reg)
            assertEquals(
                "Preset '${preset.name}' must be CONFORME (issues: ${report.issues.map { it.messageFr }})",
                ValidationStatus.CONFORME,
                report.status
            )
            assertTrue(report.isCompliant)
        }

        // Empty roster must return EMPTY, never VERIFICATION_INCOMPLETE
        val emptyReport = RegulationEngine.validateTeam(emptyList(), RegulationsCatalog.CHAMPIONS_REG_MD)
        assertEquals(ValidationStatus.EMPTY, emptyReport.status)

        // Older Champions format in Showdown formats.ts (e.g., Reg M-A) must NOT downgrade M-D or set unverified
        val olderFormatsTs = """
            name: "[Gen 9] Champions Reg M-A Doubles",
            name: "[Gen 9] Champions Reg M-B Doubles"
        """.trimIndent()
        val resolvedOld = com.example.data.RegulationSyncRepository.resolveDetectedRegulation(olderFormatsTs)
        assertEquals("Champions M-D", resolvedOld.shortName)
        assertTrue(resolvedOld.isOfficialRosterVerified)

        // Newer Champions format (e.g., Reg M-E) upgrades cleanly while remaining verified
        val newerFormatsTs = """name: "[Gen 9] Champions Reg M-E Doubles""""
        val resolvedNew = com.example.data.RegulationSyncRepository.resolveDetectedRegulation(newerFormatsTs)
        assertEquals("Champions M-E", resolvedNew.shortName)
        assertTrue(resolvedNew.isOfficialRosterVerified)
    }

    // -------------------------------------------------------------------------
    // 12. MoveCatalog deduplication & AiTeamValidator Champions SP -> EV sync
    // -------------------------------------------------------------------------
    @Test
    fun `move catalog deduplicates normalized ids and AiTeamValidator syncs EVs from Champions SP`() = runBlocking {
        MoveCatalog.registerDynamicMove(
            MoveData(
                id = "protect",
                nameEn = "Protect",
                nameFr = "Abri",
                type = PokemonType.NORMAL,
                category = MoveCategory.STATUS,
                power = 0,
                accuracy = 100
            )
        )
        MoveCatalog.registerDynamicMove(
            MoveData(
                id = "custom_test_move",
                nameEn = "Custom Test Move",
                nameFr = "Custom Test Move",
                type = PokemonType.DRAGON,
                category = MoveCategory.SPECIAL,
                power = 85,
                accuracy = 100
            )
        )
        val allMoves = MoveCatalog.allKnownMoves()
        val protectCount = allMoves.count { it.id.lowercase().replace(Regex("[^a-z0-9]"), "") == "protect" }
        assertEquals("Core move 'protect' must not be duplicated by dynamic moves", 1, protectCount)
        assertTrue("Dynamic move should be present in allKnownMoves()", allMoves.any { it.id == "custom_test_move" })

        val regMd = RegulationsCatalog.CHAMPIONS_REG_MD
        val presetMembers = TeamStorageRepository.defaultPreloadedTeams()
            .first { it.regulationId == regMd.id }
            .members
            .mapIndexed { idx, m ->
                val sp = if (idx == 0) StatSpread(32, 2, 0, 0, 32, 0) else m.effectiveSpSpread
                GeneratedMemberBlueprint(
                    speciesSlug = m.species.slug,
                    item = m.item,
                    ability = m.ability,
                    teraType = m.teraType.nameEn,
                    nature = m.nature.nameEn,
                    evHp = sp.hp,
                    evAtk = sp.atk,
                    evDef = sp.def,
                    evSpa = sp.spa,
                    evSpd = sp.spd,
                    evSpe = sp.spe,
                    moves = m.moves
                )
            }
        val spBlueprint = GeneratedTeamBlueprint(
            teamName = "Champions SP Sync Test",
            strategySummary = "Test SP vers EV.",
            members = presetMembers
        )
        val result = AiTeamValidator.validateBlueprint(
            blueprint = spBlueprint,
            regulation = regMd,
            speciesResolver = { slug -> PokemonDatabase.findBySlugOrName(slug) }
        )
        assertTrue(
            "Valid 6-member Champions SP team should be accepted (reasons: ${result.rejectionReasonsFr})",
            result.isAccepted
        )
        val firstMember = result.members.first()
        assertEquals(32, firstMember.spSpread?.hp)
        assertEquals(32, firstMember.spSpread?.spd)
        assertEquals(252, firstMember.evs.hp)
        assertEquals(252, firstMember.evs.spd)
        assertEquals(4, firstMember.evs.atk)
        assertTrue("Converted EVs must never exceed 510", firstMember.evs.total <= 510)
    }

    // -------------------------------------------------------------------------
    // 13. Pokémon Champions Reg M-D official roster enforcement & Gliscor Toxic Orb
    // -------------------------------------------------------------------------
    @Test
    fun `Champions Reg M-D rejects non-Champions species and Eviolite, Gliscor uses Toxic Orb, and Discovery teams are legal`() {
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
        for (slug in listOf("salamence", "salamence-mega", "heatran", "latias", "latios", "incineroar", "rillaboom", "primarina", "gliscor", "rotom-wash", "garganacl", "mawile", "dondozo", "tatsugiri")) {
            val sp = requireNotNull(PokemonDatabase.findBySlug(slug))
            assertTrue("$slug must be playable in Champions M-D", RegulationEngine.isSpeciesPlayable(sp, regMd))
        }

        // Eviolite is banned in Pokémon Champions
        val evioliteTest = TeamMember(
            uid = "evio1",
            species = requireNotNull(PokemonDatabase.findBySlug("incineroar")),
            item = "Eviolite",
            ability = "Intimidate",
            moves = listOf("Fake Out", "Flare Blitz", "Knock Off", "Parting Shot")
        )
        val evioliteReport = RegulationEngine.validateTeam(listOf(evioliteTest), regMd)
        assertFalse("Eviolite must make team non-compliant in Champions M-D", evioliteReport.isCompliant)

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

        // Showdown Champions formats-data.ts parser excludes Past/Illegal entries and maps slugs accurately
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
}
