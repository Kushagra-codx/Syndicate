package com.example.model

import androidx.compose.runtime.Immutable

enum class Team(val label: String) {
    MAFIA("MAFIA"),
    TOWN("TOWN"),
    NEUTRAL("NEUTRAL")
}

enum class Role(
    val title: String,
    val team: Team,
    val shortObjective: String,
    val guideDescription: String,
    val registersAsMafia: Boolean,
    val isSpecialConfigurable: Boolean
) {
    MAFIA(
        title = "Mafia",
        team = Team.MAFIA,
        shortObjective = "Each living Mafia member selects an individual target at night. Two hits on one target trigger an Overkill.",
        guideDescription = "Each living Syndicate operative acts independently at night to pick a target. Two or more hits on the same victim cause a Mob Overkill that punctures Doctor protection.",
        registersAsMafia = true,
        isSpecialConfigurable = true
    ),
    GODFATHER(
        title = "Godfather",
        team = Team.MAFIA,
        shortObjective = "Strike independently with the Syndicate at night while reading as Innocent to the Detective.",
        guideDescription = "Acts as a Syndicate hitman at night (counting toward Overkills), but registers as Innocent when investigated by the Detective.",
        registersAsMafia = false,
        isSpecialConfigurable = true
    ),
    DOCTOR(
        title = "Doctor",
        team = Team.TOWN,
        shortObjective = "Protect one living player each night from a single hit. Self-save allowed, but never two nights in a row.",
        guideDescription = "Each living Doctor protects one living player at night, stopping a single hit. Doctors may self-save, but cannot self-save on consecutive nights. Medical protection cannot stop a Mob Overkill (2+ hits).",
        registersAsMafia = false,
        isSpecialConfigurable = true
    ),
    DETECTIVE(
        title = "Detective",
        team = Team.TOWN,
        shortObjective = "Investigate one suspect each night to learn whether they are Mafia or Innocent.",
        guideDescription = "Wakes each night to inspect one living player. Receives a silent signal from the Narrator indicating Mafia or Innocent (Godfather appears Innocent).",
        registersAsMafia = false,
        isSpecialConfigurable = true
    ),
    VIGILANTE(
        title = "Vigilante",
        team = Team.TOWN,
        shortObjective = "Hold one bullet for the entire case. Shooting an unprotected Town member costs your own life at dawn.",
        guideDescription = "May fire once during the entire game at night. Blocked if a Doctor protects the target. If your shot kills a Town member, you also die at dawn from guilt. Shooting Mafia or the Jester leaves you alive.",
        registersAsMafia = false,
        isSpecialConfigurable = true
    ),
    JESTER(
        title = "Jester",
        team = Team.NEUTRAL,
        shortObjective = "Provoke the town into voting you out during the Day phase to win immediately.",
        guideDescription = "Acts alone. Wins immediately ONLY if eliminated by the Day phase vote. If killed by Mafia or Vigilante at night, you are eliminated normally and the match continues.",
        registersAsMafia = false,
        isSpecialConfigurable = true
    ),
    CITIZEN(
        title = "Citizen",
        team = Team.TOWN,
        shortObjective = "Use sharp observation and Day debates to expose and vote out every Syndicate member.",
        guideDescription = "No night ability. Participates in Day discussion and voting to eliminate all Mafia and Godfather players.",
        registersAsMafia = false,
        isSpecialConfigurable = false
    );

    companion object {
        val configurableRoles: List<Role> = listOf(
            MAFIA, GODFATHER, DOCTOR, DETECTIVE, VIGILANTE, JESTER
        )
    }
}

@Immutable
data class RosterPlayer(
    val id: String,
    val name: String
)

@Immutable
data class RoleAllocation(
    val mafia: Int = 1,
    val godfather: Int = 0,
    val doctor: Int = 1,
    val detective: Int = 1,
    val vigilante: Int = 0,
    val jester: Int = 0
) {
    val totalMafiaTeam: Int get() = mafia + godfather
    val totalNonTownRoles: Int get() = mafia + godfather + jester
    val totalSpecialRoles: Int get() = mafia + godfather + doctor + detective + vigilante + jester

    fun countFor(role: Role): Int = when (role) {
        Role.MAFIA -> mafia
        Role.GODFATHER -> godfather
        Role.DOCTOR -> doctor
        Role.DETECTIVE -> detective
        Role.VIGILANTE -> vigilante
        Role.JESTER -> jester
        Role.CITIZEN -> 0
    }

    fun withCount(role: Role, value: Int): RoleAllocation {
        val clamped = value.coerceAtLeast(0)
        return when (role) {
            Role.MAFIA -> copy(mafia = clamped)
            Role.GODFATHER -> copy(godfather = clamped)
            Role.DOCTOR -> copy(doctor = clamped)
            Role.DETECTIVE -> copy(detective = clamped)
            Role.VIGILANTE -> copy(vigilante = clamped)
            Role.JESTER -> copy(jester = clamped)
            Role.CITIZEN -> this
        }
    }
}

@Immutable
data class ActivePlayer(
    val id: String,
    val name: String,
    val role: Role,
    val isAlive: Boolean = true,
    val eliminationRecord: String? = null,
    val hasViewedCard: Boolean = false,
    val selfSavedLastNight: Boolean = false
)

enum class NightStep {
    NIGHTFALL,
    MAFIA_WAKE,
    DOCTOR_WAKE,
    DETECTIVE_WAKE,
    VIGILANTE_WAKE,
    RESOLUTION
}

enum class DeathCause(
    val badgeLabel: String,
    val morningReportTag: String
) {
    STANDARD_HIT("STANDARD HIT", "ELIMINATED"),
    OVERKILL("MOB OVERKILL", "ELIMINATED"),
    VIGILANTE_KILL("KILLED BY VIGILANTE", "KILLED BY VIGILANTE"),
    VIGILANTE_GUILT("VIGILANTE GUILT", "GUILT")
}

@Immutable
data class NightCasualty(
    val playerId: String,
    val playerName: String,
    val hitCount: Int,
    val cause: DeathCause,
    val puncturedProtection: Boolean = false
)

enum class BulletinCategory(val tag: String) {
    OVERKILL("MOB OVERKILL"),
    REGULAR_HIT("HOMICIDE"),
    VIGILANTE_GUILT("VIGILANTE GUILT"),
    SUCCESSFUL_SAVE("DOCTOR SAVE"),
    SILENT_NIGHT("SILENT NIGHT")
}

@Immutable
data class MorningBulletinItem(
    val category: BulletinCategory,
    val headline: String,
    val targetPlayerId: String? = null,
    val targetPlayerName: String? = null
)

@Immutable
data class NightResolutionSummary(
    val nightNumber: Int,
    val casualties: List<NightCasualty> = emptyList(),
    val savedPlayerIds: List<String> = emptyList(),
    val savedPlayerNames: List<String> = emptyList(),
    val hitCountsByTarget: Map<String, Int> = emptyMap(),
    val protectedTargetIds: Set<String> = emptySet(),
    val bulletins: List<MorningBulletinItem> = emptyList(),
    val vigilanteFiredThisNight: Boolean = false
) {
    val eliminatedPlayerIds: List<String> get() = casualties.map { it.playerId }
    val eliminatedNames: List<String> get() = casualties.map { it.playerName }
    val savedByDoctor: Boolean get() = savedPlayerIds.isNotEmpty()
    val hasOverkill: Boolean get() = casualties.any { it.cause == DeathCause.OVERKILL }
}

@Immutable
data class NightTurnState(
    val nightNumber: Int = 1,
    val step: NightStep = NightStep.NIGHTFALL,
    val mafiaTargetsByActor: Map<String, String> = emptyMap(),
    val currentMafiaActorIndex: Int = 0,
    val doctorProtectionsByActor: Map<String, String> = emptyMap(),
    val currentDoctorActorIndex: Int = 0,
    val detectiveInvestigatedId: String? = null,
    val vigilanteFiresTonight: Boolean = false,
    val vigilanteTargetId: String? = null,
    val resolutionSummary: NightResolutionSummary? = null
)

@Immutable
data class DayPhaseState(
    val dayNumber: Int = 1,
    val morningDeaths: List<String> = emptyList(),
    val morningCasualties: List<NightCasualty> = emptyList(),
    val morningBulletins: List<MorningBulletinItem> = emptyList(),
    val savedFromDeath: Boolean = false,
    val remainingSeconds: Int = DEFAULT_DISCUSSION_SECONDS,
    val isTimerRunning: Boolean = false,
    val selectedVoteTargetId: String? = null,
    val timerExpiredPulseCount: Int = 0
) {
    companion object {
        const val DEFAULT_DISCUSSION_SECONDS = 180
    }
}

enum class WinningFaction(
    val headline: String,
    val stamp: String,
    val summary: String
) {
    JESTER(
        headline = "Jester Wins!",
        stamp = "FOOLED THE COURT",
        summary = "The town fell straight into the Jester's trap and voted them out during the Day."
    ),
    TOWN(
        headline = "Town Wins!",
        stamp = "SYNDICATE DISMANTLED",
        summary = "Every Mafia operative and Godfather has been eliminated. Order returns to the city."
    ),
    MAFIA(
        headline = "Mafia Wins!",
        stamp = "CITY CAPTURED",
        summary = "The Syndicate now equals or outnumbers the remaining Town members and seizes control."
    )
}

@Immutable
sealed interface GamePhase {
    data object Title : GamePhase
    data object Setup : GamePhase
    data object NarratorHandoff : GamePhase
    data object GodMode : GamePhase
    data class CardReveal(val playerIndex: Int) : GamePhase
    data object ReturnToNarrator : GamePhase
    data object Night : GamePhase
    data object Day : GamePhase
    data class CaseClosed(
        val winner: WinningFaction,
        val closingReason: String
    ) : GamePhase
}

@Immutable
data class RecommendedPreset(
    val activePlayerCount: Int,
    val allocation: RoleAllocation,
    val citizenCount: Int,
    val summary: String,
    val highlightedRoles: Set<Role>
)

@Immutable
data class SyndicateUiState(
    val roster: List<RosterPlayer> = emptyList(),
    val playerNameInput: String = "",
    val rosterInputError: String? = null,
    val fixedNarratorId: String? = null,
    val roleAllocation: RoleAllocation = RoleAllocation(),
    val appliedRecommendation: RecommendedPreset? = null,
    val showRebalancePrompt: Boolean = false,
    val phase: GamePhase = GamePhase.Title,
    val assignedNarrator: RosterPlayer? = null,
    val wasNarratorAutoAssigned: Boolean = false,
    val activePlayers: List<ActivePlayer> = emptyList(),
    val vigilanteBulletUsed: Boolean = false,
    val nightState: NightTurnState = NightTurnState(),
    val dayState: DayPhaseState = DayPhaseState(),
    val caseNumber: Int = 1954,
    val isRoleGuideOpen: Boolean = false,
    val isGodModePeekOpen: Boolean = false,
    val showExitCaseDialog: Boolean = false
) {
    val activePlayerCount: Int
        get() = (roster.size - 1).coerceAtLeast(0)

    val citizenCount: Int
        get() = (activePlayerCount - roleAllocation.totalSpecialRoles).coerceAtLeast(0)

    val townTeamCount: Int
        get() = (activePlayerCount - roleAllocation.totalNonTownRoles).coerceAtLeast(0)

    val validationError: String?
        get() = when {
            roster.size < 4 -> "Add at least 4 players (1 Narrator + 3 Active)."
            roleAllocation.totalSpecialRoles > activePlayerCount ->
                "Special roles (${roleAllocation.totalSpecialRoles}) exceed active players ($activePlayerCount)."
            roleAllocation.totalMafiaTeam < 1 ->
                "Include at least 1 Mafia or Godfather."
            roleAllocation.totalMafiaTeam * 2 >= activePlayerCount ->
                "Mafia team (${roleAllocation.totalMafiaTeam}) must be less than half of active players ($activePlayerCount)."
            townTeamCount * 2 <= activePlayerCount ->
                "Civilians/Town ($townTeamCount) must hold a numerical majority of active players ($activePlayerCount)."
            else -> null
        }

    val canStartCase: Boolean
        get() = validationError == null

    val livingPlayers: List<ActivePlayer>
        get() = activePlayers.filter { it.isAlive }
}
