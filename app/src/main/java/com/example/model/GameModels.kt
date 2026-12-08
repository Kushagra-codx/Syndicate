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
        shortObjective = "Eliminate one suspect each night until the Syndicate equals or outnumbers the city.",
        guideDescription = "Wakes each night with fellow Syndicate members to choose one target for elimination.",
        registersAsMafia = true,
        isSpecialConfigurable = true
    ),
    GODFATHER(
        title = "Godfather",
        team = Team.MAFIA,
        shortObjective = "Command the Syndicate from the shadows; Detective checks read you as Innocent.",
        guideDescription = "Wakes with the Mafia each night to choose a target, but registers as Innocent when investigated by the Detective.",
        registersAsMafia = false,
        isSpecialConfigurable = true
    ),
    DOCTOR(
        title = "Doctor",
        team = Team.TOWN,
        shortObjective = "Protect one other living player each night from elimination—you cannot save yourself.",
        guideDescription = "Wakes each night to shield one other player from Mafia or Vigilante elimination. Cannot self-save, but may protect the same other player on consecutive nights.",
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
        shortObjective = "Hold one single bullet for the entire case to execute a suspect under cover of night.",
        guideDescription = "May choose to fire once during the entire game at night. The shot eliminates the target unless protected by the Doctor.",
        registersAsMafia = false,
        isSpecialConfigurable = true
    ),
    JESTER(
        title = "Jester",
        team = Team.NEUTRAL,
        shortObjective = "Provoke the town into voting you out during the Day phase to win immediately.",
        guideDescription = "Acts alone. If voted out during the Day vote, the game ends immediately and the Jester claims sole victory.",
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
    val hasViewedCard: Boolean = false
)

enum class NightStep {
    NIGHTFALL,
    MAFIA_WAKE,
    DOCTOR_WAKE,
    DETECTIVE_WAKE,
    VIGILANTE_WAKE,
    RESOLUTION
}

@Immutable
data class NightResolutionSummary(
    val nightNumber: Int,
    val eliminatedPlayerIds: List<String>,
    val eliminatedNames: List<String>,
    val savedByDoctor: Boolean,
    val vigilanteFiredThisNight: Boolean
)

@Immutable
data class NightTurnState(
    val nightNumber: Int = 1,
    val step: NightStep = NightStep.NIGHTFALL,
    val mafiaTargetId: String? = null,
    val doctorSaveId: String? = null,
    val detectiveInvestigatedId: String? = null,
    val vigilanteFiresTonight: Boolean = false,
    val vigilanteTargetId: String? = null,
    val resolutionSummary: NightResolutionSummary? = null
)

@Immutable
data class DayPhaseState(
    val dayNumber: Int = 1,
    val morningDeaths: List<String> = emptyList(),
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
        summary = "The Syndicate now equals or outnumbers the remaining citizens and seizes control."
    )
}

@Immutable
sealed interface GamePhase {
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
    val phase: GamePhase = GamePhase.Setup,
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

    val validationError: String?
        get() = when {
            roster.size < 4 -> "Add at least 4 players (1 Narrator + 3 Active)."
            roleAllocation.totalSpecialRoles > activePlayerCount ->
                "Special roles (${roleAllocation.totalSpecialRoles}) exceed active players ($activePlayerCount)."
            roleAllocation.totalMafiaTeam < 1 ->
                "Include at least 1 Mafia or Godfather."
            roleAllocation.totalMafiaTeam * 2 >= activePlayerCount ->
                "Mafia team (${roleAllocation.totalMafiaTeam}) must be less than half of active players ($activePlayerCount)."
            else -> null
        }

    val canStartCase: Boolean
        get() = validationError == null

    val livingPlayers: List<ActivePlayer>
        get() = activePlayers.filter { it.isAlive }
}
