package com.example

import com.example.engine.SyndicateGameEngine
import com.example.model.ActivePlayer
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
    fun rosterMath_ninePlayersWithFixedNarrator_dealsEightActiveRoleCards() {
        val roster = sampleRoster(9)
        val allocation = RoleAllocation(
            mafia = 1,
            godfather = 1,
            doctor = 1,
            detective = 1,
            vigilante = 1,
            jester = 1
        )
        val outcome = SyndicateGameEngine.dealRoles(
            roster = roster,
            fixedNarratorId = "p1",
            allocation = allocation,
            random = Random(42)
        )
        assertEquals("p1", outcome.narrator.id)
        assertFalse(outcome.wasAutoAssigned)
        assertEquals(8, outcome.activePlayers.size)
        assertTrue(outcome.activePlayers.none { it.id == "p1" })
        assertEquals(2, outcome.activePlayers.count { it.role == Role.CITIZEN })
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
    fun mafiaValidation_strictlyLessThanHalfActivePlayers() {
        // 6 active players -> max Mafia-team is 2 (2 * 2 = 4 < 6; 3 * 2 = 6 not < 6)
        val twoMafia = RoleAllocation(mafia = 1, godfather = 1, doctor = 1, detective = 1)
        assertFalse(SyndicateGameEngine.canIncrementRole(twoMafia, Role.MAFIA, activePlayerCount = 6))
        assertFalse(SyndicateGameEngine.canIncrementRole(twoMafia, Role.GODFATHER, activePlayerCount = 6))
        assertTrue(SyndicateGameEngine.canIncrementRole(twoMafia, Role.JESTER, activePlayerCount = 6))
    }

    @Test
    fun doctorCannotSelfSave_andDeadPlayersExcluded() {
        val players = listOf(
            ActivePlayer("1", "Alex", Role.MAFIA, isAlive = true),
            ActivePlayer("2", "Blake", Role.DOCTOR, isAlive = true),
            ActivePlayer("3", "Casey", Role.CITIZEN, isAlive = true),
            ActivePlayer("4", "Dana", Role.CITIZEN, isAlive = false)
        )
        val doctorTargets = SyndicateGameEngine.eligibleDoctorTargets(players)
        assertEquals(listOf("1", "3"), doctorTargets.map { it.id })
    }

    @Test
    fun godfatherRegistersAsInnocent_whileMafiaRegistersAsMafia() {
        val mafia = ActivePlayer("1", "Sal", Role.MAFIA)
        val godfather = ActivePlayer("2", "Don", Role.GODFATHER)
        assertTrue(SyndicateGameEngine.registersAsMafia(mafia))
        assertFalse(SyndicateGameEngine.registersAsMafia(godfather))
    }

    @Test
    fun nightResolution_doctorSavePreventsElimination_andVigilanteConsumesBullet() {
        val players = listOf(
            ActivePlayer("m1", "Mafia", Role.MAFIA),
            ActivePlayer("d1", "Doc", Role.DOCTOR),
            ActivePlayer("v1", "Vig", Role.VIGILANTE),
            ActivePlayer("c1", "Cit1", Role.CITIZEN),
            ActivePlayer("c2", "Cit2", Role.CITIZEN)
        )
        val nightState = NightTurnState(
            nightNumber = 1,
            mafiaTargetId = "c1",
            doctorSaveId = "c1",
            vigilanteFiresTonight = true,
            vigilanteTargetId = "c2"
        )
        val outcome = SyndicateGameEngine.resolveNight(
            players = players,
            nightState = nightState,
            vigilanteBulletUsed = false
        )
        assertEquals(listOf("c2"), outcome.summary.eliminatedPlayerIds)
        assertTrue(outcome.summary.savedByDoctor)
        assertTrue(outcome.vigilanteBulletUsed)
        assertTrue(outcome.updatedPlayers.first { it.id == "c1" }.isAlive)
        assertFalse(outcome.updatedPlayers.first { it.id == "c2" }.isAlive)

        // Next night skips Vigilante because bullet is spent
        val afterDet = SyndicateGameEngine.nextNightStep(
            current = NightStep.DETECTIVE_WAKE,
            players = outcome.updatedPlayers,
            vigilanteBulletUsed = outcome.vigilanteBulletUsed
        )
        assertEquals(NightStep.RESOLUTION, afterDet)
    }

    @Test
    fun winDetection_jesterVotedOut_townWins_mafiaWins() {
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

        val playersMafiaParity = listOf(
            ActivePlayer("m1", "Mafia", Role.MAFIA, isAlive = true),
            ActivePlayer("g1", "Godfather", Role.GODFATHER, isAlive = true),
            ActivePlayer("c1", "Cit1", Role.CITIZEN, isAlive = true),
            ActivePlayer("c2", "Cit2", Role.CITIZEN, isAlive = true)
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
    fun recommendBestSetup_matchesExactRuleTableFor4Through12ActivePlayers() {
        val p4 = SyndicateGameEngine.recommendBestSetup(4)!!
        assertEquals(RoleAllocation(mafia = 1, godfather = 0, doctor = 1, detective = 0, vigilante = 0, jester = 0), p4.allocation)
        assertEquals(2, p4.citizenCount)

        val p5 = SyndicateGameEngine.recommendBestSetup(5)!!
        assertEquals(RoleAllocation(mafia = 1, godfather = 0, doctor = 1, detective = 1, vigilante = 0, jester = 0), p5.allocation)
        assertEquals(2, p5.citizenCount)

        val p6 = SyndicateGameEngine.recommendBestSetup(6)!!
        assertEquals(RoleAllocation(mafia = 1, godfather = 0, doctor = 1, detective = 1, vigilante = 1, jester = 0), p6.allocation)
        assertEquals(2, p6.citizenCount)

        val p7 = SyndicateGameEngine.recommendBestSetup(7)!!
        assertEquals(RoleAllocation(mafia = 1, godfather = 1, doctor = 1, detective = 1, vigilante = 0, jester = 0), p7.allocation)
        assertEquals(3, p7.citizenCount)

        val p8 = SyndicateGameEngine.recommendBestSetup(8)!!
        assertEquals(RoleAllocation(mafia = 1, godfather = 1, doctor = 1, detective = 1, vigilante = 0, jester = 1), p8.allocation)
        assertEquals(3, p8.citizenCount)

        val p9 = SyndicateGameEngine.recommendBestSetup(9)!!
        assertEquals(RoleAllocation(mafia = 2, godfather = 1, doctor = 1, detective = 1, vigilante = 1, jester = 0), p9.allocation)
        assertEquals(3, p9.citizenCount)

        val p10 = SyndicateGameEngine.recommendBestSetup(10)!!
        assertEquals(RoleAllocation(mafia = 2, godfather = 1, doctor = 1, detective = 1, vigilante = 1, jester = 1), p10.allocation)
        assertEquals(3, p10.citizenCount)

        val p12 = SyndicateGameEngine.recommendBestSetup(12)!!
        assertEquals(RoleAllocation(mafia = 2, godfather = 1, doctor = 1, detective = 1, vigilante = 1, jester = 1), p12.allocation)
        assertEquals(5, p12.citizenCount)
    }

    @Test
    fun fisherYatesShuffle_preservesExactMultisetAndProducesVariedPermutations() {
        val deck = listOf(
            Role.MAFIA, Role.GODFATHER, Role.DOCTOR, Role.DETECTIVE,
            Role.JESTER, Role.CITIZEN, Role.CITIZEN, Role.CITIZEN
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

    @Test
    fun dealRoles_strictlyExcludesNarratorAcrossRepeatedRandomDeals() {
        val roster = sampleRoster(8)
        val preset = SyndicateGameEngine.recommendBestSetup(7)!!
        repeat(50) {
            val fixedDeal = SyndicateGameEngine.dealRoles(roster, fixedNarratorId = "p3", allocation = preset.allocation)
            assertEquals("p3", fixedDeal.narrator.id)
            assertFalse(fixedDeal.wasAutoAssigned)
            assertEquals(7, fixedDeal.activePlayers.size)
            assertTrue(fixedDeal.activePlayers.none { it.id == "p3" })

            val autoDeal = SyndicateGameEngine.dealRoles(roster, fixedNarratorId = null, allocation = preset.allocation)
            assertTrue(autoDeal.wasAutoAssigned)
            assertEquals(7, autoDeal.activePlayers.size)
            assertTrue(autoDeal.activePlayers.none { it.id == autoDeal.narrator.id })
        }
    }
}
