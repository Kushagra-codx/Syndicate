package com.example

import com.example.engine.SyndicateGameEngine
import com.example.model.ActivePlayer
import com.example.model.BulletinCategory
import com.example.model.DeathCause
import com.example.model.NightStep
import com.example.model.NightTurnState
import com.example.model.Role
import com.example.model.RoleAllocation
import com.example.model.RosterPlayer
import com.example.model.WinningFaction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SyndicateGameEngineTest {

    private fun sampleRoster(count: Int): List<RosterPlayer> =
        (1..count).map { RosterPlayer(id = "p$it", name = "Player $it") }

    @Test
    fun dynamicScaling_symmetricMafiaAndDoctorCountsAcrossAllTiers() {
        // 5 to 7 Players: 1 Mafia, 1 Doctor, remainder Civilians/Detective
        for (count in 5..7) {
            val preset = SyndicateGameEngine.recommendBestSetup(count)!!
            assertEquals(1, preset.allocation.mafia)
            assertEquals(1, preset.allocation.doctor)
            assertEquals(1, preset.allocation.detective)
            val townTotal = count - preset.allocation.totalNonTownRoles
            assertTrue("Civilians/Town must hold strict majority for $count players", townTotal * 2 > count)
        }

        // 8 to 11 Players: 2 Mafia, 2 Doctors, remainder Civilians/Detective
        for (count in 8..11) {
            val preset = SyndicateGameEngine.recommendBestSetup(count)!!
            assertEquals(2, preset.allocation.mafia)
            assertEquals(2, preset.allocation.doctor)
            assertEquals(1, preset.allocation.detective)
            val townTotal = count - preset.allocation.totalNonTownRoles
            assertTrue("Civilians/Town must hold strict majority for $count players", townTotal * 2 > count)
        }

        // 12+ Players: 3 Mafia, 3 Doctors, remainder Civilians/Detective
        for (count in listOf(12, 13, 15)) {
            val preset = SyndicateGameEngine.recommendBestSetup(count)!!
            assertEquals(3, preset.allocation.mafia)
            assertEquals(3, preset.allocation.doctor)
            assertEquals(1, preset.allocation.detective)
            val townTotal = count - preset.allocation.totalNonTownRoles
            assertTrue("Civilians/Town must hold strict majority for $count players", townTotal * 2 > count)
        }
    }

    @Test
    fun rosterMath_ninePlayersWithFixedNarrator_dealsEightActiveRoleCards() {
        val roster = sampleRoster(9)
        val preset = SyndicateGameEngine.recommendBestSetup(8)!!
        val outcome = SyndicateGameEngine.dealRoles(
            roster = roster,
            fixedNarratorId = "p1",
            allocation = preset.allocation,
            random = Random(42)
        )
        assertEquals("p1", outcome.narrator.id)
        assertFalse(outcome.wasAutoAssigned)
        assertEquals(8, outcome.activePlayers.size)
        assertTrue(outcome.activePlayers.none { it.id == "p1" })
        assertEquals(2, outcome.activePlayers.count { it.role == Role.MAFIA })
        assertEquals(2, outcome.activePlayers.count { it.role == Role.DOCTOR })
        assertEquals(1, outcome.activePlayers.count { it.role == Role.DETECTIVE })
        assertEquals(3, outcome.activePlayers.count { it.role == Role.CITIZEN })
    }

    @Test
    fun noDedicatedNarrator_autoAssignsOneRandomPlayerAsNarrator() {
        val roster = sampleRoster(7)
        val allocation = RoleAllocation(mafia = 1, doctor = 1, detective = 1)
        val outcome = SyndicateGameEngine.dealRoles(
            roster = roster,
            fixedNarratorId = null,
            allocation = allocation,
            random = Random(7)
        )
        assertTrue(outcome.wasAutoAssigned)
        assertEquals(6, outcome.activePlayers.size)
        assertTrue(outcome.activePlayers.none { it.id == outcome.narrator.id })
    }

    @Test
    fun setupValidation_civiliansAlwaysHoldMajority() {
        // 6 active players: 2 Mafia + 1 Jester leaves 3 Town (3*2 == 6, not strict majority -> blocked)
        val twoMafia = RoleAllocation(mafia = 2, doctor = 1, detective = 1)
        assertFalse(SyndicateGameEngine.canIncrementRole(twoMafia, Role.MAFIA, activePlayerCount = 6))
        assertFalse(SyndicateGameEngine.canIncrementRole(twoMafia, Role.GODFATHER, activePlayerCount = 6))
        assertFalse(SyndicateGameEngine.canIncrementRole(twoMafia, Role.JESTER, activePlayerCount = 6))
        assertTrue(SyndicateGameEngine.canIncrementRole(twoMafia, Role.DOCTOR, activePlayerCount = 6))
    }

    @Test
    fun doctorSelfSaveAllowedOnce_blockedOnConsecutiveNight_restoredAfterwards() {
        val doc1 = ActivePlayer("d1", "Dr. Clara", Role.DOCTOR, isAlive = true, selfSavedLastNight = false)
        val doc2 = ActivePlayer("d2", "Dr. Arthur", Role.DOCTOR, isAlive = true, selfSavedLastNight = false)
        val playersNight1 = listOf(
            ActivePlayer("m1", "Sal", Role.MAFIA),
            doc1,
            doc2,
            ActivePlayer("c1", "Evelyn", Role.CITIZEN),
            ActivePlayer("dead1", "Ghost", Role.CITIZEN, isAlive = false)
        )

        // Night 1: Dr. Clara CAN target herself; dead players excluded
        val night1Targets = SyndicateGameEngine.eligibleDoctorTargetsForActor(playersNight1, doc1)
        assertTrue(night1Targets.any { it.id == "d1" })
        assertFalse(night1Targets.any { it.id == "dead1" })

        // Night 1 resolution: Dr. Clara self-saves, Dr. Arthur protects Evelyn, Sal hits Dr. Clara
        val outcome1 = SyndicateGameEngine.resolveNight(
            players = playersNight1,
            nightState = NightTurnState(
                nightNumber = 1,
                mafiaTargetsByActor = mapOf("m1" to "d1"),
                doctorProtectionsByActor = mapOf("d1" to "d1", "d2" to "c1")
            ),
            vigilanteBulletUsed = false
        )
        val updatedDoc1 = outcome1.updatedPlayers.first { it.id == "d1" }
        val updatedDoc2 = outcome1.updatedPlayers.first { it.id == "d2" }
        assertTrue(updatedDoc1.isAlive)
        assertTrue(updatedDoc1.selfSavedLastNight)
        assertFalse(updatedDoc2.selfSavedLastNight)

        // Night 2: Dr. Clara CANNOT self-save, Dr. Arthur still CAN self-save
        val night2TargetsDoc1 = SyndicateGameEngine.eligibleDoctorTargetsForActor(outcome1.updatedPlayers, updatedDoc1)
        assertFalse(night2TargetsDoc1.any { it.id == "d1" })
        val night2TargetsDoc2 = SyndicateGameEngine.eligibleDoctorTargetsForActor(outcome1.updatedPlayers, updatedDoc2)
        assertTrue(night2TargetsDoc2.any { it.id == "d2" })

        // Night 2 resolution: Dr. Clara protects Evelyn -> cooldown clears for Night 3
        val outcome2 = SyndicateGameEngine.resolveNight(
            players = outcome1.updatedPlayers,
            nightState = NightTurnState(
                nightNumber = 2,
                mafiaTargetsByActor = mapOf("m1" to "c1"),
                doctorProtectionsByActor = mapOf("d1" to "c1", "d2" to "d2")
            ),
            vigilanteBulletUsed = false
        )
        assertFalse(outcome2.updatedPlayers.first { it.id == "d1" }.selfSavedLastNight)
        assertTrue(outcome2.updatedPlayers.first { it.id == "d2" }.selfSavedLastNight)
    }

    @Test
    fun overkillRule_twoMafiaHitsPunctureMultipleDoctorProtections_andGenerateExactHeadline() {
        val players = listOf(
            ActivePlayer("m1", "Vito", Role.MAFIA),
            ActivePlayer("m2", "Marco", Role.MAFIA),
            ActivePlayer("d1", "Dr. Clara", Role.DOCTOR),
            ActivePlayer("d2", "Dr. Arthur", Role.DOCTOR),
            ActivePlayer("c1", "Elena", Role.CITIZEN),
            ActivePlayer("c2", "Bruno", Role.CITIZEN),
            ActivePlayer("c3", "Lydia", Role.CITIZEN),
            ActivePlayer("det", "Marlowe", Role.DETECTIVE)
        )

        // Both Mafia target Elena; BOTH Doctors protect Elena -> Overkill punctures protection!
        val outcome = SyndicateGameEngine.resolveNight(
            players = players,
            nightState = NightTurnState(
                nightNumber = 1,
                mafiaTargetsByActor = mapOf("m1" to "c1", "m2" to "c1"),
                doctorProtectionsByActor = mapOf("d1" to "c1", "d2" to "c1")
            ),
            vigilanteBulletUsed = false
        )

        assertEquals(listOf("c1"), outcome.summary.eliminatedPlayerIds)
        assertFalse(outcome.summary.savedByDoctor)
        assertTrue(outcome.summary.hasOverkill)
        val casualty = outcome.summary.casualties.single()
        assertEquals(DeathCause.OVERKILL, casualty.cause)
        assertEquals(2, casualty.hitCount)
        assertTrue(casualty.puncturedProtection)
        assertFalse(outcome.updatedPlayers.first { it.id == "c1" }.isAlive)
        assertEquals("Night 1 · Mob Overkill", outcome.updatedPlayers.first { it.id == "c1" }.eliminationRecord)

        val headline = outcome.summary.bulletins.single()
        assertEquals(BulletinCategory.OVERKILL, headline.category)
        assertEquals("ELIMINATED — Elena", headline.headline)
    }

    @Test
    fun splitMafiaHits_oneSavedOneKilledSimultaneously_omitsDoctorSaveFromMorningReport() {
        val players = listOf(
            ActivePlayer("m1", "Vito", Role.MAFIA),
            ActivePlayer("m2", "Marco", Role.MAFIA),
            ActivePlayer("d1", "Dr. Clara", Role.DOCTOR),
            ActivePlayer("d2", "Dr. Arthur", Role.DOCTOR),
            ActivePlayer("c1", "Elena", Role.CITIZEN),
            ActivePlayer("c2", "Bruno", Role.CITIZEN),
            ActivePlayer("c3", "Lydia", Role.CITIZEN),
            ActivePlayer("det", "Marlowe", Role.DETECTIVE)
        )

        // m1 hits Elena (protected by d1 -> saved), m2 hits Bruno (unprotected -> dies)
        val outcome = SyndicateGameEngine.resolveNight(
            players = players,
            nightState = NightTurnState(
                nightNumber = 1,
                mafiaTargetsByActor = mapOf("m1" to "c1", "m2" to "c2"),
                doctorProtectionsByActor = mapOf("d1" to "c1", "d2" to "c3")
            ),
            vigilanteBulletUsed = false
        )

        assertEquals(listOf("c2"), outcome.summary.eliminatedPlayerIds)
        assertEquals(listOf("c1"), outcome.summary.savedPlayerIds)
        assertTrue(outcome.updatedPlayers.first { it.id == "c1" }.isAlive)
        assertFalse(outcome.updatedPlayers.first { it.id == "c2" }.isAlive)
        assertEquals(DeathCause.STANDARD_HIT, outcome.summary.casualties.single().cause)

        // Morning report lists ONLY the casualty, with NO Doctor Save announcement
        assertEquals(1, outcome.summary.bulletins.size)
        assertEquals("ELIMINATED — Bruno", outcome.summary.bulletins[0].headline)
    }

    @Test
    fun silentNight_noHitsGeneratesCleanNoOneDiedLine() {
        val players = listOf(
            ActivePlayer("m1", "Vito", Role.MAFIA),
            ActivePlayer("d1", "Dr. Clara", Role.DOCTOR),
            ActivePlayer("c1", "Elena", Role.CITIZEN),
            ActivePlayer("c2", "Bruno", Role.CITIZEN),
            ActivePlayer("det", "Marlowe", Role.DETECTIVE)
        )

        val outcome = SyndicateGameEngine.resolveNight(
            players = players,
            nightState = NightTurnState(nightNumber = 1),
            vigilanteBulletUsed = false
        )
        assertTrue(outcome.summary.casualties.isEmpty())
        assertEquals(1, outcome.summary.bulletins.size)
        assertEquals(BulletinCategory.SILENT_NIGHT, outcome.summary.bulletins.single().category)
        assertEquals("No one died last night.", outcome.summary.bulletins.single().headline)
    }

    @Test
    fun godfatherRegistersAsInnocent_whileMafiaRegistersAsMafia() {
        val mafia = ActivePlayer("1", "Sal", Role.MAFIA)
        val godfather = ActivePlayer("2", "Don", Role.GODFATHER)
        assertTrue(SyndicateGameEngine.registersAsMafia(mafia))
        assertFalse(SyndicateGameEngine.registersAsMafia(godfather))
    }

    @Test
    fun vigilanteShootsUnprotectedTown_bothTargetAndVigilanteDieAtDawnWithGuiltBulletin() {
        val players = listOf(
            ActivePlayer("m1", "Mafia", Role.MAFIA),
            ActivePlayer("d1", "Doc", Role.DOCTOR),
            ActivePlayer("v1", "Marcus", Role.VIGILANTE),
            ActivePlayer("c1", "Cit1", Role.CITIZEN),
            ActivePlayer("c2", "Cit2", Role.CITIZEN)
        )
        val nightState = NightTurnState(
            nightNumber = 1,
            mafiaTargetsByActor = mapOf("m1" to "c1"),
            doctorProtectionsByActor = mapOf("d1" to "c1"),
            vigilanteFiresTonight = true,
            vigilanteTargetId = "c2"
        )
        val outcome = SyndicateGameEngine.resolveNight(
            players = players,
            nightState = nightState,
            vigilanteBulletUsed = false
        )
        assertEquals(listOf("c2", "v1"), outcome.summary.eliminatedPlayerIds)
        assertTrue(outcome.summary.savedByDoctor)
        assertTrue(outcome.vigilanteBulletUsed)
        assertFalse(outcome.updatedPlayers.first { it.id == "c2" }.isAlive)
        assertFalse(outcome.updatedPlayers.first { it.id == "v1" }.isAlive)
        assertEquals("Night 1 · Vigilante Guilt", outcome.updatedPlayers.first { it.id == "v1" }.eliminationRecord)

        val targetCasualty = outcome.summary.casualties.first { it.playerId == "c2" }
        assertEquals(DeathCause.VIGILANTE_KILL, targetCasualty.cause)

        val guiltCasualty = outcome.summary.casualties.first { it.playerId == "v1" }
        assertEquals(DeathCause.VIGILANTE_GUILT, guiltCasualty.cause)

        assertEquals(
            listOf("KILLED BY VIGILANTE — Cit2", "GUILT — Marcus"),
            outcome.summary.bulletins.map { it.headline }
        )

        // Next night skips Vigilante because bullet is spent (and Vigilante died)
        val afterDet = SyndicateGameEngine.nextNightStep(
            current = NightStep.DETECTIVE_WAKE,
            players = outcome.updatedPlayers,
            vigilanteBulletUsed = outcome.vigilanteBulletUsed
        )
        assertEquals(NightStep.RESOLUTION, afterDet)
    }

    @Test
    fun mafiaAndVigilanteKillSameTarget_deduplicatesCasualtyList() {
        val players = listOf(
            ActivePlayer("m1", "Sal", Role.MAFIA),
            ActivePlayer("v1", "Marcus", Role.VIGILANTE),
            ActivePlayer("c1", "Elena", Role.CITIZEN),
            ActivePlayer("c2", "Bruno", Role.CITIZEN),
            ActivePlayer("c3", "Lydia", Role.CITIZEN)
        )
        val outcome = SyndicateGameEngine.resolveNight(
            players = players,
            nightState = NightTurnState(
                nightNumber = 1,
                mafiaTargetsByActor = mapOf("m1" to "c1"),
                vigilanteFiresTonight = true,
                vigilanteTargetId = "c1"
            ),
            vigilanteBulletUsed = false
        )
        // Elena appears only ONCE in casualties, plus Marcus dies from guilt
        assertEquals(listOf("c1", "v1"), outcome.summary.eliminatedPlayerIds)
        assertEquals(1, outcome.summary.casualties.count { it.playerId == "c1" })
        assertEquals(
            listOf("ELIMINATED — Elena", "GUILT — Marcus"),
            outcome.summary.bulletins.map { it.headline }
        )
    }

    @Test
    fun vigilanteShootsProtectedTown_andMafiaAlsoHitsSameTarget_doesNotTriggerOverkill_bothSurvive() {
        val players = listOf(
            ActivePlayer("m1", "Sal", Role.MAFIA),
            ActivePlayer("d1", "Dr. Clara", Role.DOCTOR),
            ActivePlayer("v1", "Marcus", Role.VIGILANTE),
            ActivePlayer("c1", "Elena", Role.CITIZEN),
            ActivePlayer("c2", "Bruno", Role.CITIZEN)
        )
        // 1 Mafia + 1 Vigilante hit Elena, protected by Doctor:
        // Vigilante target is NOT counted in mafiaHits, so NOT an Overkill -> Doctor saves Elena & Marcus survives!
        val outcome = SyndicateGameEngine.resolveNight(
            players = players,
            nightState = NightTurnState(
                nightNumber = 1,
                mafiaTargetsByActor = mapOf("m1" to "c1"),
                doctorProtectionsByActor = mapOf("d1" to "c1"),
                vigilanteFiresTonight = true,
                vigilanteTargetId = "c1"
            ),
            vigilanteBulletUsed = false
        )
        assertTrue(outcome.summary.casualties.isEmpty())
        assertTrue(outcome.summary.savedByDoctor)
        assertEquals(1, outcome.summary.hitCountsByTarget["c1"])
        assertTrue(outcome.updatedPlayers.first { it.id == "c1" }.isAlive)
        assertTrue(outcome.updatedPlayers.first { it.id == "v1" }.isAlive)
        assertTrue(outcome.vigilanteBulletUsed)
    }

    @Test
    fun vigilanteShootsMafiaOrJester_targetDies_vigilanteSurvives_andJesterDoesNotWinAtNight() {
        val playersMafiaTarget = listOf(
            ActivePlayer("m1", "Sal", Role.MAFIA),
            ActivePlayer("m2", "Vito", Role.MAFIA),
            ActivePlayer("v1", "Marcus", Role.VIGILANTE),
            ActivePlayer("c1", "Elena", Role.CITIZEN),
            ActivePlayer("c2", "Bruno", Role.CITIZEN),
            ActivePlayer("c3", "Lydia", Role.CITIZEN)
        )
        val mafiaShotOutcome = SyndicateGameEngine.resolveNight(
            players = playersMafiaTarget,
            nightState = NightTurnState(
                nightNumber = 1,
                vigilanteFiresTonight = true,
                vigilanteTargetId = "m1"
            ),
            vigilanteBulletUsed = false
        )
        assertEquals(listOf("m1"), mafiaShotOutcome.summary.eliminatedPlayerIds)
        assertFalse(mafiaShotOutcome.updatedPlayers.first { it.id == "m1" }.isAlive)
        assertTrue(mafiaShotOutcome.updatedPlayers.first { it.id == "v1" }.isAlive)

        // Vigilante shoots Jester at night -> Jester dies, Vigilante survives, game continues (no Jester win!)
        val playersJesterTarget = listOf(
            ActivePlayer("m1", "Sal", Role.MAFIA),
            ActivePlayer("v1", "Marcus", Role.VIGILANTE),
            ActivePlayer("j1", "Fool", Role.JESTER),
            ActivePlayer("c1", "Elena", Role.CITIZEN),
            ActivePlayer("c2", "Bruno", Role.CITIZEN)
        )
        val jesterVigOutcome = SyndicateGameEngine.resolveNight(
            players = playersJesterTarget,
            nightState = NightTurnState(
                nightNumber = 1,
                vigilanteFiresTonight = true,
                vigilanteTargetId = "j1"
            ),
            vigilanteBulletUsed = false
        )
        assertEquals(listOf("j1"), jesterVigOutcome.summary.eliminatedPlayerIds)
        assertFalse(jesterVigOutcome.updatedPlayers.first { it.id == "j1" }.isAlive)
        assertTrue(jesterVigOutcome.updatedPlayers.first { it.id == "v1" }.isAlive)
        assertNull(
            SyndicateGameEngine.evaluateWinCondition(jesterVigOutcome.updatedPlayers, votedOutDuringDay = null)
        )

        // Mafia kills Jester at night -> Jester dies normally, game continues (no Jester win!)
        val jesterMafiaOutcome = SyndicateGameEngine.resolveNight(
            players = playersJesterTarget,
            nightState = NightTurnState(
                nightNumber = 1,
                mafiaTargetsByActor = mapOf("m1" to "j1")
            ),
            vigilanteBulletUsed = false
        )
        assertEquals(listOf("j1"), jesterMafiaOutcome.summary.eliminatedPlayerIds)
        assertFalse(jesterMafiaOutcome.updatedPlayers.first { it.id == "j1" }.isAlive)
        assertNull(
            SyndicateGameEngine.evaluateWinCondition(jesterMafiaOutcome.updatedPlayers, votedOutDuringDay = null)
        )
    }

    @Test
    fun winDetection_jesterVotedOut_townWins_mafiaParityWins() {
        val jester = ActivePlayer("j1", "Jester", Role.JESTER, isAlive = false)
        val playersAfterJesterVote = listOf(
            ActivePlayer("m1", "Mafia", Role.MAFIA, isAlive = true),
            ActivePlayer("c1", "Cit1", Role.CITIZEN, isAlive = true),
            ActivePlayer("c2", "Cit2", Role.CITIZEN, isAlive = true),
            jester
        )
        assertEquals(
            WinningFaction.JESTER,
            SyndicateGameEngine.evaluateWinCondition(playersAfterJesterVote, votedOutDuringDay = jester)
        )

        val playersNoMafia = listOf(
            ActivePlayer("m1", "Mafia", Role.MAFIA, isAlive = false),
            ActivePlayer("c1", "Cit1", Role.CITIZEN, isAlive = true),
            ActivePlayer("c2", "Cit2", Role.CITIZEN, isAlive = true)
        )
        assertEquals(
            WinningFaction.TOWN,
            SyndicateGameEngine.evaluateWinCondition(playersNoMafia, votedOutDuringDay = null)
        )

        // Mafia parity: 2 living Mafia >= 2 living Town
        val playersMafiaParity = listOf(
            ActivePlayer("m1", "Mafia1", Role.MAFIA, isAlive = true),
            ActivePlayer("m2", "Mafia2", Role.MAFIA, isAlive = true),
            ActivePlayer("c1", "Cit1", Role.CITIZEN, isAlive = true),
            ActivePlayer("d1", "Doc1", Role.DOCTOR, isAlive = true)
        )
        assertEquals(
            WinningFaction.MAFIA,
            SyndicateGameEngine.evaluateWinCondition(playersMafiaParity, votedOutDuringDay = null)
        )

        val playersOngoing = listOf(
            ActivePlayer("m1", "Mafia", Role.MAFIA, isAlive = true),
            ActivePlayer("c1", "Cit1", Role.CITIZEN, isAlive = true),
            ActivePlayer("c2", "Cit2", Role.CITIZEN, isAlive = true)
        )
        assertNull(
            SyndicateGameEngine.evaluateWinCondition(playersOngoing, votedOutDuringDay = null)
        )
    }

    @Test
    fun fisherYatesShuffle_preservesExactMultisetAndProducesVariedPermutations() {
        val deck = listOf(
            Role.MAFIA, Role.MAFIA, Role.DOCTOR, Role.DOCTOR,
            Role.DETECTIVE, Role.CITIZEN, Role.CITIZEN, Role.CITIZEN
        )
        val distinctOrderings = mutableSetOf<List<Role>>()
        repeat(60) {
            val shuffled = SyndicateGameEngine.fisherYatesShuffle(deck)
            assertEquals(deck.size, shuffled.size)
            assertEquals(deck.groupingBy { it }.eachCount(), shuffled.groupingBy { it }.eachCount())
            distinctOrderings.add(shuffled)
        }
        assertTrue("Expected unbiased Fisher-Yates shuffle to produce varied orderings", distinctOrderings.size > 30)
    }
}
