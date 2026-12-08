package com.example.engine

import com.example.model.ActivePlayer
import com.example.model.NightResolutionSummary
import com.example.model.NightStep
import com.example.model.NightTurnState
import com.example.model.RecommendedPreset
import com.example.model.Role
import com.example.model.RoleAllocation
import com.example.model.RosterPlayer
import com.example.model.Team
import com.example.model.WinningFaction
import java.security.SecureRandom
import kotlin.random.Random

data class DealOutcome(
    val narrator: RosterPlayer,
    val wasAutoAssigned: Boolean,
    val activePlayers: List<ActivePlayer>
)

data class NightResolutionOutcome(
    val updatedPlayers: List<ActivePlayer>,
    val summary: NightResolutionSummary,
    val vigilanteBulletUsed: Boolean,
    val winningFaction: WinningFaction?
)

object SyndicateGameEngine {

    private val secureRandom = SecureRandom()

    fun canIncrementRole(
        allocation: RoleAllocation,
        role: Role,
        activePlayerCount: Int
    ): Boolean {
        if (!role.isSpecialConfigurable) return false
        if (activePlayerCount <= 0) return false
        if (allocation.totalSpecialRoles + 1 > activePlayerCount) return false

        if (role.team == Team.MAFIA) {
            val nextMafiaTeam = allocation.totalMafiaTeam + 1
            if (nextMafiaTeam * 2 >= activePlayerCount) return false
        }
        return true
    }

    /**
     * Play-tested mathematically balanced preset table based on active players
     * (total roster minus dedicated or auto-assigned narrator).
     */
    fun recommendBestSetup(activePlayerCount: Int): RecommendedPreset? {
        if (activePlayerCount < 3) return null

        val allocation = when {
            activePlayerCount == 3 -> RoleAllocation(
                mafia = 1, godfather = 0, doctor = 1, detective = 0, vigilante = 0, jester = 0
            )
            activePlayerCount == 4 -> RoleAllocation(
                mafia = 1, godfather = 0, doctor = 1, detective = 0, vigilante = 0, jester = 0
            )
            activePlayerCount == 5 -> RoleAllocation(
                mafia = 1, godfather = 0, doctor = 1, detective = 1, vigilante = 0, jester = 0
            )
            activePlayerCount == 6 -> RoleAllocation(
                mafia = 1, godfather = 0, doctor = 1, detective = 1, vigilante = 1, jester = 0
            )
            activePlayerCount == 7 -> RoleAllocation(
                mafia = 1, godfather = 1, doctor = 1, detective = 1, vigilante = 0, jester = 0
            )
            activePlayerCount == 8 -> RoleAllocation(
                mafia = 1, godfather = 1, doctor = 1, detective = 1, vigilante = 0, jester = 1
            )
            activePlayerCount == 9 -> RoleAllocation(
                mafia = 2, godfather = 1, doctor = 1, detective = 1, vigilante = 1, jester = 0
            )
            else -> RoleAllocation(
                mafia = 2, godfather = 1, doctor = 1, detective = 1, vigilante = 1, jester = 1
            )
        }

        val citizens = (activePlayerCount - allocation.totalSpecialRoles).coerceAtLeast(0)
        val summaryParts = buildList {
            if (allocation.mafia > 0) add("${allocation.mafia} Mafia")
            if (allocation.godfather > 0) add("${allocation.godfather} Godfather")
            if (allocation.doctor > 0) add("${allocation.doctor} Doc")
            if (allocation.detective > 0) add("${allocation.detective} Det")
            if (allocation.vigilante > 0) add("${allocation.vigilante} Vig")
            if (allocation.jester > 0) add("${allocation.jester} Jester")
            if (citizens > 0) add(if (citizens == 1) "1 Citizen" else "$citizens Citizens")
        }

        val highlighted = buildSet {
            Role.configurableRoles.forEach { role ->
                if (allocation.countFor(role) > 0) add(role)
            }
            if (citizens > 0) add(Role.CITIZEN)
        }

        return RecommendedPreset(
            activePlayerCount = activePlayerCount,
            allocation = allocation,
            citizenCount = citizens,
            summary = "$activePlayerCount Players: ${summaryParts.joinToString(", ")}",
            highlightedRoles = highlighted
        )
    }

    /**
     * Unbiased modern Fisher-Yates (Durstenfeld) shuffle.
     * Iterates i from lastIndex down to 1, swapping index i with a uniform random index in [0..i].
     */
    fun <T> fisherYatesShuffle(
        items: List<T>,
        nextIntBound: (Int) -> Int = { bound -> secureRandom.nextInt(bound) }
    ): List<T> {
        val mutable = items.toMutableList()
        for (i in mutable.lastIndex downTo 1) {
            val j = nextIntBound(i + 1)
            val tmp = mutable[i]
            mutable[i] = mutable[j]
            mutable[j] = tmp
        }
        return mutable
    }

    fun dealRoles(
        roster: List<RosterPlayer>,
        fixedNarratorId: String?,
        allocation: RoleAllocation,
        random: Random? = null
    ): DealOutcome {
        require(roster.size >= 4) { "At least 4 players required to deal a case." }

        val nextIntBound: (Int) -> Int = if (random != null) {
            { bound -> random.nextInt(bound) }
        } else {
            { bound -> secureRandom.nextInt(bound) }
        }

        // Safeguard: Exclude Fixed Narrator (or randomly drawn Narrator) BEFORE role distribution
        val fixed = fixedNarratorId?.let { id -> roster.firstOrNull { it.id == id } }
        val (narrator, autoAssigned) = if (fixed != null) {
            fixed to false
        } else {
            roster[nextIntBound(roster.size)] to true
        }

        val participants = roster.filterNot { it.id == narrator.id }
        val activeCount = participants.size
        val citizenCount = (activeCount - allocation.totalSpecialRoles).coerceAtLeast(0)

        val exactRolePool = buildList {
            repeat(allocation.mafia) { add(Role.MAFIA) }
            repeat(allocation.godfather) { add(Role.GODFATHER) }
            repeat(allocation.doctor) { add(Role.DOCTOR) }
            repeat(allocation.detective) { add(Role.DETECTIVE) }
            repeat(allocation.vigilante) { add(Role.VIGILANTE) }
            repeat(allocation.jester) { add(Role.JESTER) }
            repeat(citizenCount) { add(Role.CITIZEN) }
        }

        val shuffledRoles = fisherYatesShuffle(exactRolePool, nextIntBound)

        val activePlayers = participants.mapIndexed { index, rosterPlayer ->
            ActivePlayer(
                id = rosterPlayer.id,
                name = rosterPlayer.name,
                role = shuffledRoles[index],
                isAlive = true,
                eliminationRecord = null,
                hasViewedCard = false
            )
        }

        return DealOutcome(
            narrator = narrator,
            wasAutoAssigned = autoAssigned,
            activePlayers = activePlayers
        )
    }

    fun eligibleMafiaTargets(players: List<ActivePlayer>): List<ActivePlayer> {
        return players.filter { it.isAlive && it.role.team != Team.MAFIA }
    }

    /**
     * Doctor house rule: Cannot self-save, can protect other living players repeatedly.
     */
    fun eligibleDoctorTargets(players: List<ActivePlayer>): List<ActivePlayer> {
        val living = players.filter { it.isAlive }
        val livingDoctors = living.filter { it.role == Role.DOCTOR }
        return if (livingDoctors.size == 1) {
            val soleDoctorId = livingDoctors.first().id
            living.filterNot { it.id == soleDoctorId }
        } else {
            living
        }
    }

    fun eligibleDetectiveTargets(players: List<ActivePlayer>): List<ActivePlayer> {
        val living = players.filter { it.isAlive }
        val livingDetectives = living.filter { it.role == Role.DETECTIVE }
        return if (livingDetectives.size == 1) {
            val soleDetectiveId = livingDetectives.first().id
            living.filterNot { it.id == soleDetectiveId }
        } else {
            living
        }
    }

    fun eligibleVigilanteTargets(players: List<ActivePlayer>): List<ActivePlayer> {
        val living = players.filter { it.isAlive }
        val livingVigilantes = living.filter { it.role == Role.VIGILANTE }
        return if (livingVigilantes.size == 1) {
            val soleVigilanteId = livingVigilantes.first().id
            living.filterNot { it.id == soleVigilanteId }
        } else {
            living
        }
    }

    fun hasLivingDoctor(players: List<ActivePlayer>): Boolean =
        players.any { it.isAlive && it.role == Role.DOCTOR } &&
            eligibleDoctorTargets(players).isNotEmpty()

    fun hasLivingDetective(players: List<ActivePlayer>): Boolean =
        players.any { it.isAlive && it.role == Role.DETECTIVE } &&
            eligibleDetectiveTargets(players).isNotEmpty()

    fun hasActiveVigilante(players: List<ActivePlayer>, vigilanteBulletUsed: Boolean): Boolean =
        !vigilanteBulletUsed &&
            players.any { it.isAlive && it.role == Role.VIGILANTE } &&
            eligibleVigilanteTargets(players).isNotEmpty()

    fun nextNightStep(
        current: NightStep,
        players: List<ActivePlayer>,
        vigilanteBulletUsed: Boolean
    ): NightStep {
        val orderedAfter = when (current) {
            NightStep.NIGHTFALL -> listOf(
                NightStep.MAFIA_WAKE,
                NightStep.DOCTOR_WAKE,
                NightStep.DETECTIVE_WAKE,
                NightStep.VIGILANTE_WAKE,
                NightStep.RESOLUTION
            )
            NightStep.MAFIA_WAKE -> listOf(
                NightStep.DOCTOR_WAKE,
                NightStep.DETECTIVE_WAKE,
                NightStep.VIGILANTE_WAKE,
                NightStep.RESOLUTION
            )
            NightStep.DOCTOR_WAKE -> listOf(
                NightStep.DETECTIVE_WAKE,
                NightStep.VIGILANTE_WAKE,
                NightStep.RESOLUTION
            )
            NightStep.DETECTIVE_WAKE -> listOf(
                NightStep.VIGILANTE_WAKE,
                NightStep.RESOLUTION
            )
            NightStep.VIGILANTE_WAKE,
            NightStep.RESOLUTION -> listOf(NightStep.RESOLUTION)
        }

        for (candidate in orderedAfter) {
            when (candidate) {
                NightStep.MAFIA_WAKE -> if (eligibleMafiaTargets(players).isNotEmpty()) return candidate
                NightStep.DOCTOR_WAKE -> if (hasLivingDoctor(players)) return candidate
                NightStep.DETECTIVE_WAKE -> if (hasLivingDetective(players)) return candidate
                NightStep.VIGILANTE_WAKE -> if (hasActiveVigilante(players, vigilanteBulletUsed)) return candidate
                NightStep.RESOLUTION -> return NightStep.RESOLUTION
                NightStep.NIGHTFALL -> Unit
            }
        }
        return NightStep.RESOLUTION
    }

    /**
     * Godfather wakes with Mafia but registers as Innocent to the Detective.
     */
    fun registersAsMafia(target: ActivePlayer): Boolean = target.role.registersAsMafia

    fun resolveNight(
        players: List<ActivePlayer>,
        nightState: NightTurnState,
        vigilanteBulletUsed: Boolean
    ): NightResolutionOutcome {
        val doctorSaveId = nightState.doctorSaveId
        val mafiaTargetId = nightState.mafiaTargetId
        val vigilanteFired = !vigilanteBulletUsed &&
            nightState.vigilanteFiresTonight &&
            nightState.vigilanteTargetId != null
        val vigilanteTargetId = if (vigilanteFired) nightState.vigilanteTargetId else null

        val savedIds = mutableSetOf<String>()
        val eliminatedIds = linkedSetOf<String>()

        if (mafiaTargetId != null) {
            if (mafiaTargetId == doctorSaveId) {
                savedIds.add(mafiaTargetId)
            } else {
                eliminatedIds.add(mafiaTargetId)
            }
        }

        if (vigilanteTargetId != null) {
            if (vigilanteTargetId == doctorSaveId) {
                savedIds.add(vigilanteTargetId)
            } else {
                eliminatedIds.add(vigilanteTargetId)
            }
        }

        val updatedPlayers = players.map { player ->
            if (player.isAlive && player.id in eliminatedIds) {
                player.copy(
                    isAlive = false,
                    eliminationRecord = "Night ${nightState.nightNumber}"
                )
            } else {
                player
            }
        }

        val eliminatedNames = updatedPlayers
            .filter { it.id in eliminatedIds }
            .map { it.name }

        val summary = NightResolutionSummary(
            nightNumber = nightState.nightNumber,
            eliminatedPlayerIds = eliminatedIds.toList(),
            eliminatedNames = eliminatedNames,
            savedByDoctor = savedIds.isNotEmpty(),
            vigilanteFiredThisNight = vigilanteFired
        )

        val winner = evaluateWinCondition(
            players = updatedPlayers,
            votedOutDuringDay = null
        )

        return NightResolutionOutcome(
            updatedPlayers = updatedPlayers,
            summary = summary,
            vigilanteBulletUsed = vigilanteBulletUsed || vigilanteFired,
            winningFaction = winner
        )
    }

    fun evaluateWinCondition(
        players: List<ActivePlayer>,
        votedOutDuringDay: ActivePlayer?
    ): WinningFaction? {
        // 1. Jester voted out during Day -> immediate Jester victory
        if (votedOutDuringDay?.role == Role.JESTER) {
            return WinningFaction.JESTER
        }

        val living = players.filter { it.isAlive }
        val livingMafiaTeam = living.count { it.role.team == Team.MAFIA }
        val livingNonMafia = living.size - livingMafiaTeam

        // 2. 0 Mafia/Godfather alive -> Town Wins
        if (livingMafiaTeam == 0) {
            return WinningFaction.TOWN
        }

        // 3. Living Mafia-team >= Living Non-Mafia -> Mafia Wins
        if (livingMafiaTeam >= livingNonMafia) {
            return WinningFaction.MAFIA
        }

        return null
    }
}
