package com.example.engine

import androidx.compose.runtime.Immutable
import com.example.model.ActivePlayer
import com.example.model.BulletinCategory
import com.example.model.DeathCause
import com.example.model.MorningBulletinItem
import com.example.model.NightCasualty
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

@Immutable
data class DealOutcome(
    val narrator: RosterPlayer,
    val wasAutoAssigned: Boolean,
    val activePlayers: List<ActivePlayer>
)

@Immutable
data class NightResolutionOutcome(
    val updatedPlayers: List<ActivePlayer>,
    val summary: NightResolutionSummary,
    val vigilanteBulletUsed: Boolean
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

        val nextAllocation = allocation.withCount(role, allocation.countFor(role) + 1)
        if (role.team == Team.MAFIA && nextAllocation.totalMafiaTeam * 2 >= activePlayerCount) {
            return false
        }
        // Ensure Town/Civilians always hold a strict numerical majority at setup
        val nextTownCount = activePlayerCount - nextAllocation.totalNonTownRoles
        if (nextTownCount * 2 <= activePlayerCount) {
            return false
        }
        return true
    }

    /**
     * Symmetric dynamic role distribution scaled to active player count:
     * - 5 to 7 Players: 1 Mafia, 1 Doctor, 1 Detective, remainder Civilians.
     * - 8 to 11 Players: 2 Mafia, 2 Doctors, 1 Detective, remainder Civilians.
     * - 12+ Players: 3 Mafia, 3 Doctors, 1 Detective, remainder Civilians.
     * (3 to 4 Players: 1 Mafia, 1 Doctor, remainder Civilians to preserve strict majority.)
     */
    fun recommendBestSetup(activePlayerCount: Int): RecommendedPreset? {
        if (activePlayerCount < 3) return null

        val allocation = when {
            activePlayerCount <= 4 -> RoleAllocation(
                mafia = 1, godfather = 0, doctor = 1, detective = 0, vigilante = 0, jester = 0
            )
            activePlayerCount <= 7 -> RoleAllocation(
                mafia = 1, godfather = 0, doctor = 1, detective = 1, vigilante = 0, jester = 0
            )
            activePlayerCount <= 11 -> RoleAllocation(
                mafia = 2, godfather = 0, doctor = 2, detective = 1, vigilante = 0, jester = 0
            )
            else -> RoleAllocation(
                mafia = 3, godfather = 0, doctor = 3, detective = 1, vigilante = 0, jester = 0
            )
        }

        val citizens = (activePlayerCount - allocation.totalSpecialRoles).coerceAtLeast(0)
        val summaryParts = buildList {
            if (allocation.mafia > 0) add("${allocation.mafia} Mafia")
            if (allocation.godfather > 0) add("${allocation.godfather} Godfather")
            if (allocation.doctor > 0) {
                add(if (allocation.doctor == 1) "1 Doctor" else "${allocation.doctor} Doctors")
            }
            if (allocation.detective > 0) add("${allocation.detective} Detective")
            if (allocation.vigilante > 0) add("${allocation.vigilante} Vigilante")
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
            summary = "$activePlayerCount Active Players: ${summaryParts.joinToString(", ")}",
            highlightedRoles = highlighted
        )
    }

    /**
     * Unbiased modern Fisher-Yates (Durstenfeld) shuffle.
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
                hasViewedCard = false,
                selfSavedLastNight = false
            )
        }

        return DealOutcome(
            narrator = narrator,
            wasAutoAssigned = autoAssigned,
            activePlayers = activePlayers
        )
    }

    fun livingMafiaActors(players: List<ActivePlayer>): List<ActivePlayer> =
        players.filter { it.isAlive && it.role.team == Team.MAFIA }

    fun livingDoctorActors(players: List<ActivePlayer>): List<ActivePlayer> =
        players.filter { it.isAlive && it.role == Role.DOCTOR }

    fun eligibleMafiaTargets(players: List<ActivePlayer>): List<ActivePlayer> =
        players.filter { it.isAlive && it.role.team != Team.MAFIA }

    /**
     * Multi-Doctor targeting rule:
     * Doctors can protect any living player—including themselves—except a Doctor
     * cannot protect themselves two nights in a row.
     */
    fun eligibleDoctorTargetsForActor(
        players: List<ActivePlayer>,
        actingDoctor: ActivePlayer
    ): List<ActivePlayer> {
        val living = players.filter { it.isAlive }
        return if (actingDoctor.selfSavedLastNight) {
            living.filterNot { it.id == actingDoctor.id }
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

    fun hasLivingMafia(players: List<ActivePlayer>): Boolean =
        livingMafiaActors(players).isNotEmpty() && eligibleMafiaTargets(players).isNotEmpty()

    fun hasLivingDoctor(players: List<ActivePlayer>): Boolean =
        livingDoctorActors(players).any { actor ->
            eligibleDoctorTargetsForActor(players, actor).isNotEmpty()
        }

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
                NightStep.MAFIA_WAKE -> if (hasLivingMafia(players)) return candidate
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

    /**
     * Mathematical Night Resolution Engine:
     * a. Tally incoming Mafia hits per target (`hitCount`).
     * b. Collect all valid Doctor protections into `protectedSet`.
     * c. Overkill (hitCount >= 2) punctures medical protection; single hit + unprotected dies;
     *    single hit + protected is intercepted by the Doctor.
     * d. Eliminate casualties simultaneously at dawn, update Doctor self-save cooldowns,
     *    and build 1950s noir Morning Newspaper headlines.
     */
    fun resolveNight(
        players: List<ActivePlayer>,
        nightState: NightTurnState,
        vigilanteBulletUsed: Boolean
    ): NightResolutionOutcome {
        val livingById = players.filter { it.isAlive }.associateBy { it.id }

        // a. Tally all incoming Mafia hits per living target
        val mafiaHitCounts = linkedMapOf<String, Int>()
        val livingMafiaIds = livingMafiaActors(players).map { it.id }.toSet()
        nightState.mafiaTargetsByActor.forEach { (actorId, targetId) ->
            if (actorId in livingMafiaIds && targetId in livingById) {
                mafiaHitCounts[targetId] = (mafiaHitCounts[targetId] ?: 0) + 1
            }
        }

        // b. Collect all valid protected targets into protectedSet (enforcing Doctor self-save cooldown)
        val validDoctorProtections = mutableMapOf<String, String>()
        val protectedSet = mutableSetOf<String>()
        livingDoctorActors(players).forEach { doctor ->
            val targetId = nightState.doctorProtectionsByActor[doctor.id]
            if (targetId != null && targetId in livingById) {
                val illegalConsecutiveSelfSave = doctor.selfSavedLastNight && targetId == doctor.id
                if (!illegalConsecutiveSelfSave) {
                    validDoctorProtections[doctor.id] = targetId
                    protectedSet.add(targetId)
                }
            }
        }

        // Optional Vigilante shot tracked strictly separately from Mafia hits
        val actingVigilante = players.firstOrNull { it.isAlive && it.role == Role.VIGILANTE }
        val vigilanteFired = !vigilanteBulletUsed &&
            actingVigilante != null &&
            nightState.vigilanteFiresTonight &&
            nightState.vigilanteTargetId != null &&
            nightState.vigilanteTargetId in livingById
        val vigilanteTarget = if (vigilanteFired) livingById[nightState.vigilanteTargetId] else null

        // c. Resolve Mafia outcomes simultaneously across all living players
        val casualtiesById = linkedMapOf<String, NightCasualty>()
        val savedPlayerIds = linkedSetOf<String>()

        players.filter { it.isAlive }.forEach { player ->
            val mafiaHits = mafiaHitCounts[player.id] ?: 0
            val isProtected = player.id in protectedSet

            when {
                // Overkill Rule (hitCount >= 2): punctures medical protection even if protected by 1+ Doctors
                mafiaHits >= 2 -> {
                    casualtiesById[player.id] = NightCasualty(
                        playerId = player.id,
                        playerName = player.name,
                        hitCount = mafiaHits,
                        cause = DeathCause.OVERKILL,
                        puncturedProtection = isProtected
                    )
                }
                // Single Mafia hit
                mafiaHits == 1 -> {
                    if (isProtected) {
                        savedPlayerIds.add(player.id)
                    } else {
                        casualtiesById[player.id] = NightCasualty(
                            playerId = player.id,
                            playerName = player.name,
                            hitCount = 1,
                            cause = DeathCause.STANDARD_HIT,
                            puncturedProtection = false
                        )
                    }
                }
            }
        }

        // Separate Vigilante Resolution & Guilt Mechanic (never added to mafiaHits)
        if (vigilanteFired && actingVigilante != null && vigilanteTarget != null) {
            val targetProtectedByDoctor = vigilanteTarget.id in protectedSet
            if (targetProtectedByDoctor) {
                // Doctor blocks the Vigilante shot; both target (from this shot) and Vigilante survive
                savedPlayerIds.add(vigilanteTarget.id)
            } else {
                // Target is not protected -> target dies (deduplicated: preserve Mafia casualty if already killed by Mafia)
                if (vigilanteTarget.id !in casualtiesById) {
                    casualtiesById[vigilanteTarget.id] = NightCasualty(
                        playerId = vigilanteTarget.id,
                        playerName = vigilanteTarget.name,
                        hitCount = 1,
                        cause = DeathCause.VIGILANTE_KILL,
                        puncturedProtection = false
                    )
                }

                // Immediately check dead target's faction:
                // - Mafia (Mafia / Godfather): Vigilante survives
                // - Jester (Neutral): Vigilante survives
                // - Town (Citizen, Doctor, Detective, etc.): Vigilante ALSO dies immediately at dawn due to guilt
                if (vigilanteTarget.role.team == Team.TOWN) {
                    if (actingVigilante.id !in casualtiesById) {
                        casualtiesById[actingVigilante.id] = NightCasualty(
                            playerId = actingVigilante.id,
                            playerName = actingVigilante.name,
                            hitCount = 0,
                            cause = DeathCause.VIGILANTE_GUILT,
                            puncturedProtection = false
                        )
                    }
                }
            }
        }

        val casualties = casualtiesById.values.toList()

        // d. Eliminate casualties simultaneously and update Doctor consecutive self-save state
        val updatedPlayers = players.map { player ->
            val casualty = casualtiesById[player.id]
            val selfSavedTonight = player.role == Role.DOCTOR &&
                validDoctorProtections[player.id] == player.id

            when {
                player.isAlive && casualty != null -> {
                    val causeTag = when (casualty.cause) {
                        DeathCause.OVERKILL -> "Mob Overkill"
                        DeathCause.STANDARD_HIT -> "Standard Hit"
                        DeathCause.VIGILANTE_KILL -> "Killed by Vigilante"
                        DeathCause.VIGILANTE_GUILT -> "Vigilante Guilt"
                    }
                    player.copy(
                        isAlive = false,
                        eliminationRecord = "Night ${nightState.nightNumber} · $causeTag",
                        selfSavedLastNight = false
                    )
                }
                player.isAlive && player.role == Role.DOCTOR -> {
                    player.copy(selfSavedLastNight = selfSavedTonight)
                }
                else -> player
            }
        }

        val savedPlayerNames = savedPlayerIds.mapNotNull { livingById[it]?.name }
        val bulletins = generateMorningBulletins(casualties = casualties)

        val summary = NightResolutionSummary(
            nightNumber = nightState.nightNumber,
            casualties = casualties,
            savedPlayerIds = savedPlayerIds.toList(),
            savedPlayerNames = savedPlayerNames,
            hitCountsByTarget = mafiaHitCounts.toMap(),
            protectedTargetIds = protectedSet.toSet(),
            bulletins = bulletins,
            vigilanteFiredThisNight = vigilanteFired
        )

        return NightResolutionOutcome(
            updatedPlayers = updatedPlayers,
            summary = summary,
            vigilanteBulletUsed = vigilanteBulletUsed || vigilanteFired
        )
    }

    /**
     * Clean Morning Report casualty list (no flavor paragraphs and no Doctor Save announcements).
     */
    fun generateMorningBulletins(
        casualties: List<NightCasualty>
    ): List<MorningBulletinItem> {
        if (casualties.isEmpty()) {
            return listOf(
                MorningBulletinItem(
                    category = BulletinCategory.SILENT_NIGHT,
                    headline = "No one died last night."
                )
            )
        }

        return casualties.map { casualty ->
            val category = when (casualty.cause) {
                DeathCause.OVERKILL -> BulletinCategory.OVERKILL
                DeathCause.STANDARD_HIT,
                DeathCause.VIGILANTE_KILL -> BulletinCategory.REGULAR_HIT
                DeathCause.VIGILANTE_GUILT -> BulletinCategory.VIGILANTE_GUILT
            }
            MorningBulletinItem(
                category = category,
                headline = "${casualty.cause.morningReportTag} — ${casualty.playerName}",
                targetPlayerId = casualty.playerId,
                targetPlayerName = casualty.playerName
            )
        }
    }

    /**
     * Parity & Win Condition Check:
     * - Jester voted out during Day -> Jester Wins immediately.
     * - Town Wins: All Mafia members (Mafia + Godfather) are eliminated.
     * - Mafia Wins: Living Mafia members >= Living Town members (Mafia parity achieved).
     */
    fun evaluateWinCondition(
        players: List<ActivePlayer>,
        votedOutDuringDay: ActivePlayer?
    ): WinningFaction? {
        if (votedOutDuringDay?.role == Role.JESTER) {
            return WinningFaction.JESTER
        }

        val living = players.filter { it.isAlive }
        val livingMafiaCount = living.count { it.role.team == Team.MAFIA }
        val livingTownCount = living.count { it.role.team == Team.TOWN }

        if (livingMafiaCount == 0) {
            return WinningFaction.TOWN
        }

        if (livingMafiaCount >= livingTownCount) {
            return WinningFaction.MAFIA
        }

        return null
    }
}
