package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.data.RosterStorage
import com.example.engine.SyndicateGameEngine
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
        return SyndicateUiState(
            roster = persisted.roster,
            fixedNarratorId = persisted.fixedNarratorId,
            roleAllocation = persisted.roleAllocation,
            caseNumber = persisted.caseNumber
        )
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
        _uiState.update {
            it.copy(
                roster = updatedRoster,
                playerNameInput = "",
                rosterInputError = null,
                appliedRecommendation = null,
                showRebalancePrompt = newActiveCount >= 3
            )
        }
    }

    fun removePlayer(playerId: String) {
        val current = _uiState.value
        val updatedRoster = current.roster.filterNot { it.id == playerId }
        val updatedNarratorId = if (current.fixedNarratorId == playerId) null else current.fixedNarratorId
        rosterStorage.saveRosterAndNarrator(updatedRoster, updatedNarratorId)
        val newActiveCount = (updatedRoster.size - 1).coerceAtLeast(0)
        _uiState.update {
            it.copy(
                roster = updatedRoster,
                fixedNarratorId = updatedNarratorId,
                rosterInputError = null,
                appliedRecommendation = null,
                showRebalancePrompt = newActiveCount >= 3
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

    // --- Interactive Narrator Night Engine ---

    fun advanceFromNightfall() {
        advanceNightStep()
    }

    fun selectMafiaTarget(playerId: String) {
        _uiState.update {
            it.copy(nightState = it.nightState.copy(mafiaTargetId = playerId))
        }
    }

    fun confirmMafiaStep() {
        if (_uiState.value.nightState.mafiaTargetId == null &&
            SyndicateGameEngine.eligibleMafiaTargets(_uiState.value.activePlayers).isNotEmpty()
        ) return
        advanceNightStep()
    }

    fun selectDoctorTarget(playerId: String) {
        _uiState.update {
            it.copy(nightState = it.nightState.copy(doctorSaveId = playerId))
        }
    }

    fun confirmDoctorStep() {
        if (_uiState.value.nightState.doctorSaveId == null &&
            SyndicateGameEngine.eligibleDoctorTargets(_uiState.value.activePlayers).isNotEmpty()
        ) return
        advanceNightStep()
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
                it.copy(nightState = it.nightState.copy(step = nextStep))
            }
        }
    }

    fun proceedToMorningReport() {
        val current = _uiState.value
        val summary = current.nightState.resolutionSummary
        val winnerAfterNight = SyndicateGameEngine.evaluateWinCondition(
            players = current.activePlayers,
            votedOutDuringDay = null
        )

        if (winnerAfterNight != null) {
            val nightDeathsText = summary?.eliminatedNames?.takeIf { it.isNotEmpty() }
                ?.joinToString(" & ")?.let { "Night ${current.nightState.nightNumber} claimed $it. " }
                ?: ""
            _uiState.update {
                it.copy(
                    phase = GamePhase.CaseClosed(
                        winner = winnerAfterNight,
                        closingReason = nightDeathsText + winnerAfterNight.summary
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
                    eliminationRecord = "Day ${current.dayState.dayNumber}"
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

    private fun startNextNight(players: List<com.example.model.ActivePlayer>, nextNightNumber: Int) {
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
