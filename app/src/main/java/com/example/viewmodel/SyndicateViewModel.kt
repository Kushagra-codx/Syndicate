package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.data.RosterStorage
import com.example.engine.SyndicateGameEngine
import com.example.model.ActivePlayer
import com.example.model.DayPhaseState
import com.example.model.GamePhase
import com.example.model.NightStep
import com.example.model.NightTurnState
import com.example.model.Role
import com.example.model.RosterPlayer
import com.example.model.SyndicateUiState
import com.example.model.WinningFaction
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

class SyndicateViewModel(
    private val rosterStorage: RosterStorage
) : ViewModel() {

    private val _uiState = MutableStateFlow(loadInitialState())
    val uiState: StateFlow<SyndicateUiState> = _uiState.asStateFlow()

    private fun loadInitialState(): SyndicateUiState {
        val persisted = rosterStorage.loadSetup()
        val activeCount = (persisted.roster.size - 1).coerceAtLeast(0)
        val recommended = SyndicateGameEngine.recommendBestSetup(activeCount)
        val initialAllocation = if (
            recommended != null &&
            (persisted.roleAllocation.totalSpecialRoles > activeCount ||
                persisted.roleAllocation.totalMafiaTeam * 2 >= activeCount ||
                (activeCount - persisted.roleAllocation.totalNonTownRoles) * 2 <= activeCount)
        ) {
            recommended.allocation
        } else {
            persisted.roleAllocation
        }
        return SyndicateUiState(
            roster = persisted.roster,
            fixedNarratorId = persisted.fixedNarratorId,
            roleAllocation = initialAllocation,
            appliedRecommendation = if (recommended != null && initialAllocation == recommended.allocation) {
                recommended
            } else {
                null
            },
            caseNumber = persisted.caseNumber
        )
    }

    // --- Title Screen Transition ---

    fun enterSetupFromTitle() {
        _uiState.update { it.copy(phase = GamePhase.Setup) }
    }

    // --- Setup & Roster Actions ---

    fun onPlayerNameInputChanged(value: String) {
        _uiState.update { it.copy(playerNameInput = value, rosterInputError = null) }
    }

    fun addPlayer() {
        val current = _uiState.value
        val trimmed = current.playerNameInput.trim()
        if (trimmed.isEmpty()) {
            _uiState.update { it.copy(rosterInputError = "Enter a player name.") }
            return
        }
        if (current.roster.any { it.name.equals(trimmed, ignoreCase = true) }) {
            _uiState.update { it.copy(rosterInputError = "\"$trimmed\" is already on the roster.") }
            return
        }

        val updatedRoster = current.roster + RosterPlayer(
            id = UUID.randomUUID().toString(),
            name = trimmed
        )
        rosterStorage.saveRosterAndNarrator(updatedRoster, current.fixedNarratorId)

        val newActiveCount = (updatedRoster.size - 1).coerceAtLeast(0)
        val scaledPreset = SyndicateGameEngine.recommendBestSetup(newActiveCount)
        val nextAllocation = scaledPreset?.allocation ?: current.roleAllocation
        if (scaledPreset != null) {
            rosterStorage.saveRoleAllocation(nextAllocation)
        }

        _uiState.update {
            it.copy(
                roster = updatedRoster,
                playerNameInput = "",
                rosterInputError = null,
                roleAllocation = nextAllocation,
                appliedRecommendation = scaledPreset,
                showRebalancePrompt = false
            )
        }
    }

    fun removePlayer(playerId: String) {
        val current = _uiState.value
        val updatedRoster = current.roster.filterNot { it.id == playerId }
        val updatedNarratorId = if (current.fixedNarratorId == playerId) null else current.fixedNarratorId
        rosterStorage.saveRosterAndNarrator(updatedRoster, updatedNarratorId)

        val newActiveCount = (updatedRoster.size - 1).coerceAtLeast(0)
        val scaledPreset = SyndicateGameEngine.recommendBestSetup(newActiveCount)
        val nextAllocation = scaledPreset?.allocation ?: current.roleAllocation
        if (scaledPreset != null) {
            rosterStorage.saveRoleAllocation(nextAllocation)
        }

        _uiState.update {
            it.copy(
                roster = updatedRoster,
                fixedNarratorId = updatedNarratorId,
                rosterInputError = null,
                roleAllocation = nextAllocation,
                appliedRecommendation = scaledPreset,
                showRebalancePrompt = false
            )
        }
    }

    fun selectFixedNarrator(playerId: String) {
        val current = _uiState.value
        if (current.roster.none { it.id == playerId }) return
        rosterStorage.saveRosterAndNarrator(current.roster, playerId)
        _uiState.update { it.copy(fixedNarratorId = playerId) }
    }

    fun selectNoDedicatedNarrator() {
        val current = _uiState.value
        rosterStorage.saveRosterAndNarrator(current.roster, null)
        _uiState.update { it.copy(fixedNarratorId = null) }
    }

    fun applyRecommendedSetup() {
        val current = _uiState.value
        val preset = SyndicateGameEngine.recommendBestSetup(current.activePlayerCount) ?: return
        rosterStorage.saveRoleAllocation(preset.allocation)
        _uiState.update {
            it.copy(
                roleAllocation = preset.allocation,
                appliedRecommendation = preset,
                showRebalancePrompt = false
            )
        }
    }

    fun incrementRole(role: Role) {
        val current = _uiState.value
        if (!SyndicateGameEngine.canIncrementRole(current.roleAllocation, role, current.activePlayerCount)) {
            return
        }
        val next = current.roleAllocation.withCount(role, current.roleAllocation.countFor(role) + 1)
        rosterStorage.saveRoleAllocation(next)
        _uiState.update {
            it.copy(
                roleAllocation = next,
                appliedRecommendation = null,
                showRebalancePrompt = false
            )
        }
    }

    fun decrementRole(role: Role) {
        val current = _uiState.value
        val count = current.roleAllocation.countFor(role)
        if (count <= 0) return
        val next = current.roleAllocation.withCount(role, count - 1)
        rosterStorage.saveRoleAllocation(next)
        _uiState.update {
            it.copy(
                roleAllocation = next,
                appliedRecommendation = null,
                showRebalancePrompt = false
            )
        }
    }

    fun startCase() {
        val current = _uiState.value
        if (!current.canStartCase) return

        val deal = SyndicateGameEngine.dealRoles(
            roster = current.roster,
            fixedNarratorId = current.fixedNarratorId,
            allocation = current.roleAllocation
        )

        _uiState.update {
            it.copy(
                assignedNarrator = deal.narrator,
                wasNarratorAutoAssigned = deal.wasAutoAssigned,
                activePlayers = deal.activePlayers,
                vigilanteBulletUsed = false,
                nightState = NightTurnState(nightNumber = 1, step = NightStep.NIGHTFALL),
                dayState = DayPhaseState(dayNumber = 1),
                phase = GamePhase.NarratorHandoff,
                isGodModePeekOpen = false,
                showExitCaseDialog = false
            )
        }
    }

    // --- Narrator Hand-off, God Mode & Card Reveal ---

    fun openGodMode() {
        _uiState.update { it.copy(phase = GamePhase.GodMode) }
    }

    fun beginCardReveals() {
        if (_uiState.value.activePlayers.isEmpty()) return
        _uiState.update { it.copy(phase = GamePhase.CardReveal(playerIndex = 0)) }
    }

    fun markCurrentPlayerCardViewed() {
        val phase = _uiState.value.phase as? GamePhase.CardReveal ?: return
        _uiState.update { state ->
            val updated = state.activePlayers.mapIndexed { index, player ->
                if (index == phase.playerIndex) player.copy(hasViewedCard = true) else player
            }
            state.copy(activePlayers = updated)
        }
    }

    fun advanceToNextPlayerCard() {
        val current = _uiState.value
        val phase = current.phase as? GamePhase.CardReveal ?: return
        val nextIndex = phase.playerIndex + 1
        if (nextIndex < current.activePlayers.size) {
            _uiState.update { it.copy(phase = GamePhase.CardReveal(playerIndex = nextIndex)) }
        } else {
            _uiState.update { it.copy(phase = GamePhase.ReturnToNarrator) }
        }
    }

    fun beginFirstNight() {
        _uiState.update {
            it.copy(
                nightState = NightTurnState(nightNumber = 1, step = NightStep.NIGHTFALL),
                phase = GamePhase.Night
            )
        }
    }

    // --- Interactive Narrator Night Engine (Independent Multi-Mafia & Multi-Doctor) ---

    fun advanceFromNightfall() {
        advanceNightStep()
    }

    fun selectMafiaActorIndex(index: Int) {
        val livingMafia = SyndicateGameEngine.livingMafiaActors(_uiState.value.activePlayers)
        if (index !in livingMafia.indices) return
        _uiState.update {
            it.copy(nightState = it.nightState.copy(currentMafiaActorIndex = index))
        }
    }

    fun selectMafiaTarget(actorId: String, targetId: String) {
        val current = _uiState.value
        val livingMafia = SyndicateGameEngine.livingMafiaActors(current.activePlayers)
        if (livingMafia.none { it.id == actorId }) return
        val eligibleTargets = SyndicateGameEngine.eligibleMafiaTargets(current.activePlayers)
        if (eligibleTargets.none { it.id == targetId }) return

        _uiState.update { state ->
            val updatedMap = state.nightState.mafiaTargetsByActor + (actorId to targetId)
            state.copy(nightState = state.nightState.copy(mafiaTargetsByActor = updatedMap))
        }
    }

    fun confirmMafiaStep() {
        val current = _uiState.value
        val livingMafia = SyndicateGameEngine.livingMafiaActors(current.activePlayers)
        val eligibleTargets = SyndicateGameEngine.eligibleMafiaTargets(current.activePlayers)
        if (livingMafia.isEmpty() || eligibleTargets.isEmpty()) {
            advanceNightStep()
            return
        }

        val safeIndex = current.nightState.currentMafiaActorIndex.coerceIn(0, livingMafia.lastIndex)
        val currentActor = livingMafia[safeIndex]
        if (current.nightState.mafiaTargetsByActor[currentActor.id] == null) return

        // Advance to next living Mafia operative who still needs to act (or next in order)
        val nextUnchosenIndex = livingMafia.indexOfFirst { actor ->
            current.nightState.mafiaTargetsByActor[actor.id] == null
        }
        if (safeIndex < livingMafia.lastIndex) {
            _uiState.update {
                it.copy(nightState = it.nightState.copy(currentMafiaActorIndex = safeIndex + 1))
            }
        } else if (nextUnchosenIndex != -1) {
            _uiState.update {
                it.copy(nightState = it.nightState.copy(currentMafiaActorIndex = nextUnchosenIndex))
            }
        } else {
            advanceNightStep()
        }
    }

    fun selectDoctorActorIndex(index: Int) {
        val livingDoctors = SyndicateGameEngine.livingDoctorActors(_uiState.value.activePlayers)
        if (index !in livingDoctors.indices) return
        _uiState.update {
            it.copy(nightState = it.nightState.copy(currentDoctorActorIndex = index))
        }
    }

    fun selectDoctorTarget(actorId: String, targetId: String) {
        val current = _uiState.value
        val actingDoctor = SyndicateGameEngine.livingDoctorActors(current.activePlayers)
            .firstOrNull { it.id == actorId } ?: return
        val eligibleTargets = SyndicateGameEngine.eligibleDoctorTargetsForActor(
            players = current.activePlayers,
            actingDoctor = actingDoctor
        )
        if (eligibleTargets.none { it.id == targetId }) return

        _uiState.update { state ->
            val updatedMap = state.nightState.doctorProtectionsByActor + (actorId to targetId)
            state.copy(nightState = state.nightState.copy(doctorProtectionsByActor = updatedMap))
        }
    }

    fun confirmDoctorStep() {
        val current = _uiState.value
        val livingDoctors = SyndicateGameEngine.livingDoctorActors(current.activePlayers)
        if (livingDoctors.isEmpty()) {
            advanceNightStep()
            return
        }

        val safeIndex = current.nightState.currentDoctorActorIndex.coerceIn(0, livingDoctors.lastIndex)
        val currentDoctor = livingDoctors[safeIndex]
        val currentEligible = SyndicateGameEngine.eligibleDoctorTargetsForActor(
            players = current.activePlayers,
            actingDoctor = currentDoctor
        )
        if (currentEligible.isNotEmpty() &&
            current.nightState.doctorProtectionsByActor[currentDoctor.id] == null
        ) {
            return
        }

        val nextUnchosenIndex = livingDoctors.indexOfFirst { doctor ->
            val targets = SyndicateGameEngine.eligibleDoctorTargetsForActor(current.activePlayers, doctor)
            targets.isNotEmpty() && current.nightState.doctorProtectionsByActor[doctor.id] == null
        }

        if (safeIndex < livingDoctors.lastIndex) {
            _uiState.update {
                it.copy(nightState = it.nightState.copy(currentDoctorActorIndex = safeIndex + 1))
            }
        } else if (nextUnchosenIndex != -1) {
            _uiState.update {
                it.copy(nightState = it.nightState.copy(currentDoctorActorIndex = nextUnchosenIndex))
            }
        } else {
            advanceNightStep()
        }
    }

    fun selectDetectiveTarget(playerId: String) {
        _uiState.update {
            it.copy(nightState = it.nightState.copy(detectiveInvestigatedId = playerId))
        }
    }

    fun confirmDetectiveStep() {
        if (_uiState.value.nightState.detectiveInvestigatedId == null &&
            SyndicateGameEngine.eligibleDetectiveTargets(_uiState.value.activePlayers).isNotEmpty()
        ) return
        advanceNightStep()
    }

    fun setVigilanteFiresTonight(fires: Boolean) {
        _uiState.update {
            it.copy(
                nightState = it.nightState.copy(
                    vigilanteFiresTonight = fires,
                    vigilanteTargetId = if (fires) it.nightState.vigilanteTargetId else null
                )
            )
        }
    }

    fun selectVigilanteTarget(playerId: String) {
        _uiState.update {
            it.copy(
                nightState = it.nightState.copy(
                    vigilanteFiresTonight = true,
                    vigilanteTargetId = playerId
                )
            )
        }
    }

    fun confirmVigilanteStep() {
        val ns = _uiState.value.nightState
        if (ns.vigilanteFiresTonight && ns.vigilanteTargetId == null) return
        advanceNightStep()
    }

    private fun advanceNightStep() {
        val current = _uiState.value
        val nextStep = SyndicateGameEngine.nextNightStep(
            current = current.nightState.step,
            players = current.activePlayers,
            vigilanteBulletUsed = current.vigilanteBulletUsed
        )

        if (nextStep == NightStep.RESOLUTION) {
            val outcome = SyndicateGameEngine.resolveNight(
                players = current.activePlayers,
                nightState = current.nightState,
                vigilanteBulletUsed = current.vigilanteBulletUsed
            )
            _uiState.update {
                it.copy(
                    activePlayers = outcome.updatedPlayers,
                    vigilanteBulletUsed = outcome.vigilanteBulletUsed,
                    nightState = it.nightState.copy(
                        step = NightStep.RESOLUTION,
                        resolutionSummary = outcome.summary
                    )
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    nightState = it.nightState.copy(
                        step = nextStep,
                        currentMafiaActorIndex = if (nextStep == NightStep.MAFIA_WAKE) 0 else it.nightState.currentMafiaActorIndex,
                        currentDoctorActorIndex = if (nextStep == NightStep.DOCTOR_WAKE) 0 else it.nightState.currentDoctorActorIndex
                    )
                )
            }
        }
    }

    /**
     * Transition to Day: Runs parity and win condition checks strictly at the transition to Day.
     */
    fun proceedToMorningReport() {
        val current = _uiState.value
        val summary = current.nightState.resolutionSummary
        val winnerAtDawn = SyndicateGameEngine.evaluateWinCondition(
            players = current.activePlayers,
            votedOutDuringDay = null
        )

        if (winnerAtDawn != null) {
            val leadHeadline = summary?.bulletins?.firstOrNull()?.headline
            val closingReason = if (leadHeadline != null) {
                "$leadHeadline ${winnerAtDawn.summary}"
            } else {
                winnerAtDawn.summary
            }
            _uiState.update {
                it.copy(
                    phase = GamePhase.CaseClosed(
                        winner = winnerAtDawn,
                        closingReason = closingReason
                    ),
                    isGodModePeekOpen = false
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                dayState = DayPhaseState(
                    dayNumber = current.nightState.nightNumber,
                    morningDeaths = summary?.eliminatedNames.orEmpty(),
                    morningCasualties = summary?.casualties.orEmpty(),
                    morningBulletins = summary?.bulletins.orEmpty(),
                    savedFromDeath = summary?.savedByDoctor == true && summary.eliminatedNames.isEmpty(),
                    remainingSeconds = DayPhaseState.DEFAULT_DISCUSSION_SECONDS,
                    isTimerRunning = false,
                    selectedVoteTargetId = null
                ),
                phase = GamePhase.Day
            )
        }
    }

    // --- Day Phase, Timer & Voting ---

    fun toggleDiscussionTimer() {
        _uiState.update { state ->
            val currentDay = state.dayState
            if (!currentDay.isTimerRunning && currentDay.remainingSeconds == 0) {
                state.copy(
                    dayState = currentDay.copy(
                        remainingSeconds = DayPhaseState.DEFAULT_DISCUSSION_SECONDS,
                        isTimerRunning = true
                    )
                )
            } else {
                state.copy(dayState = currentDay.copy(isTimerRunning = !currentDay.isTimerRunning))
            }
        }
    }

    fun addOneMinuteToTimer() {
        _uiState.update { state ->
            state.copy(
                dayState = state.dayState.copy(
                    remainingSeconds = state.dayState.remainingSeconds + 60
                )
            )
        }
    }

    fun resetDiscussionTimer() {
        _uiState.update { state ->
            state.copy(
                dayState = state.dayState.copy(
                    remainingSeconds = DayPhaseState.DEFAULT_DISCUSSION_SECONDS,
                    isTimerRunning = false
                )
            )
        }
    }

    fun tickTimerOneSecond() {
        _uiState.update { state ->
            val day = state.dayState
            if (!day.isTimerRunning || day.remainingSeconds <= 0) return@update state
            val nextSeconds = (day.remainingSeconds - 1).coerceAtLeast(0)
            state.copy(
                dayState = day.copy(
                    remainingSeconds = nextSeconds,
                    isTimerRunning = nextSeconds > 0,
                    timerExpiredPulseCount = if (nextSeconds == 0) {
                        day.timerExpiredPulseCount + 1
                    } else {
                        day.timerExpiredPulseCount
                    }
                )
            )
        }
    }

    fun selectDayVoteTarget(playerId: String?) {
        _uiState.update { state ->
            val toggled = if (state.dayState.selectedVoteTargetId == playerId) null else playerId
            state.copy(dayState = state.dayState.copy(selectedVoteTargetId = toggled))
        }
    }

    fun confirmDayElimination() {
        val current = _uiState.value
        val targetId = current.dayState.selectedVoteTargetId ?: return
        val target = current.activePlayers.firstOrNull { it.id == targetId && it.isAlive } ?: return

        val updatedPlayers = current.activePlayers.map { player ->
            if (player.id == targetId) {
                player.copy(
                    isAlive = false,
                    eliminationRecord = "Day ${current.dayState.dayNumber} · Voted Out",
                    selfSavedLastNight = false
                )
            } else {
                player
            }
        }

        val winner = SyndicateGameEngine.evaluateWinCondition(
            players = updatedPlayers,
            votedOutDuringDay = target
        )

        if (winner != null) {
            val detail = when (winner) {
                WinningFaction.JESTER -> "${target.name} (Jester) was voted out on Day ${current.dayState.dayNumber} and claims victory!"
                else -> "${target.name} (${target.role.title}) was voted out on Day ${current.dayState.dayNumber}. ${winner.summary}"
            }
            _uiState.update {
                it.copy(
                    activePlayers = updatedPlayers,
                    dayState = it.dayState.copy(isTimerRunning = false, selectedVoteTargetId = null),
                    phase = GamePhase.CaseClosed(winner = winner, closingReason = detail),
                    isGodModePeekOpen = false
                )
            }
        } else {
            startNextNight(updatedPlayers, current.dayState.dayNumber + 1)
        }
    }

    fun skipDayVote() {
        val current = _uiState.value
        startNextNight(current.activePlayers, current.dayState.dayNumber + 1)
    }

    private fun startNextNight(players: List<ActivePlayer>, nextNightNumber: Int) {
        _uiState.update {
            it.copy(
                activePlayers = players,
                dayState = it.dayState.copy(isTimerRunning = false, selectedVoteTargetId = null),
                nightState = NightTurnState(
                    nightNumber = nextNightNumber,
                    step = NightStep.NIGHTFALL
                ),
                phase = GamePhase.Night
            )
        }
    }

    // --- End Screen & Overlays ---

    fun playAgainSameRoster() {
        val nextCase = _uiState.value.caseNumber + 1
        rosterStorage.saveCaseNumber(nextCase)
        _uiState.update {
            it.copy(
                caseNumber = nextCase,
                assignedNarrator = null,
                wasNarratorAutoAssigned = false,
                activePlayers = emptyList(),
                vigilanteBulletUsed = false,
                nightState = NightTurnState(),
                dayState = DayPhaseState(),
                phase = GamePhase.Setup,
                isGodModePeekOpen = false,
                showExitCaseDialog = false
            )
        }
    }

    fun setRoleGuideOpen(open: Boolean) {
        _uiState.update { it.copy(isRoleGuideOpen = open) }
    }

    fun setGodModePeekOpen(open: Boolean) {
        _uiState.update { it.copy(isGodModePeekOpen = open) }
    }

    fun requestExitCase() {
        if (_uiState.value.phase != GamePhase.Setup) {
            _uiState.update { it.copy(showExitCaseDialog = true) }
        }
    }

    fun dismissExitCase() {
        _uiState.update { it.copy(showExitCaseDialog = false) }
    }

    fun confirmExitToSetup() {
        _uiState.update {
            it.copy(
                assignedNarrator = null,
                wasNarratorAutoAssigned = false,
                activePlayers = emptyList(),
                vigilanteBulletUsed = false,
                nightState = NightTurnState(),
                dayState = DayPhaseState(),
                phase = GamePhase.Setup,
                isGodModePeekOpen = false,
                showExitCaseDialog = false
            )
        }
    }

    class Factory(
        private val rosterStorage: RosterStorage
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(SyndicateViewModel::class.java)) {
                return SyndicateViewModel(rosterStorage) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
