package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.RosterRepository
import com.example.model.GamePhase
import com.example.ui.components.GodModePeekBottomSheet
import com.example.ui.components.RoleGuideBottomSheet
import com.example.ui.screens.CardRevealScreen
import com.example.ui.screens.CaseClosedScreen
import com.example.ui.screens.DayPhaseScreen
import com.example.ui.screens.GodModeScreen
import com.example.ui.screens.NarratorHandoffScreen
import com.example.ui.screens.NightEngineScreen
import com.example.ui.screens.ReturnToNarratorScreen
import com.example.ui.screens.SetupScreen
import com.example.ui.screens.TitleScreen
import com.example.ui.theme.AgedBrass
import com.example.ui.theme.OxbloodText
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.SootSurface
import com.example.ui.theme.SyndicateTheme
import com.example.ui.theme.WarmBrassMuted
import com.example.viewmodel.SyndicateViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        val rosterRepository = RosterRepository(applicationContext)

        setContent {
            SyndicateTheme {
                val viewModel: SyndicateViewModel = viewModel(
                    factory = SyndicateViewModel.Factory(rosterRepository)
                )
                SyndicateAppRoot(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun SyndicateAppRoot(
    viewModel: SyndicateViewModel
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val narratorName = state.assignedNarrator?.name ?: "Narrator"
    val openRoleGuide = remember(viewModel) { { viewModel.setRoleGuideOpen(true) } }
    val closeRoleGuide = remember(viewModel) { { viewModel.setRoleGuideOpen(false) } }
    val openGodModePeek = remember(viewModel) { { viewModel.setGodModePeekOpen(true) } }
    val closeGodModePeek = remember(viewModel) { { viewModel.setGodModePeekOpen(false) } }

    // Intercept system back during active games to preserve secrecy & prevent accidental resets
    BackHandler(enabled = state.phase !is GamePhase.Title && state.phase !is GamePhase.Setup) {
        when {
            state.isRoleGuideOpen -> viewModel.setRoleGuideOpen(false)
            state.isGodModePeekOpen -> viewModel.setGodModePeekOpen(false)
            state.phase is GamePhase.CaseClosed -> viewModel.playAgainSameRoster()
            else -> viewModel.requestExitCase()
        }
    }

    Crossfade(
        targetState = state.phase,
        animationSpec = tween(durationMillis = 320),
        label = "syndicate_phase_transition"
    ) { phase ->
        when (phase) {
            GamePhase.Title -> {
                TitleScreen(
                    caseNumber = state.caseNumber,
                    isActive = state.phase == GamePhase.Title,
                    onPlayClick = viewModel::enterSetupFromTitle
                )
            }

            GamePhase.Setup -> {
                SetupScreen(
                    state = state,
                    onPlayerNameInputChanged = viewModel::onPlayerNameInputChanged,
                    onAddPlayer = viewModel::addPlayer,
                    onRemovePlayer = viewModel::removePlayer,
                    onSelectFixedNarrator = viewModel::selectFixedNarrator,
                    onSelectNoDedicatedNarrator = viewModel::selectNoDedicatedNarrator,
                    onIncrementRole = viewModel::incrementRole,
                    onDecrementRole = viewModel::decrementRole,
                    onApplyRecommendedSetup = viewModel::applyRecommendedSetup,
                    onStartCase = viewModel::startCase,
                    onOpenRoleGuide = openRoleGuide
                )
            }

            GamePhase.NarratorHandoff -> {
                NarratorHandoffScreen(
                    narratorName = narratorName,
                    wasAutoAssigned = state.wasNarratorAutoAssigned,
                    caseNumber = state.caseNumber,
                    onContinue = viewModel::openGodMode
                )
            }

            GamePhase.GodMode -> {
                GodModeScreen(
                    narratorName = narratorName,
                    activePlayers = state.activePlayers,
                    onBeginCardReveals = viewModel::beginCardReveals,
                    onOpenRoleGuide = openRoleGuide,
                    onRequestExitCase = viewModel::requestExitCase
                )
            }

            is GamePhase.CardReveal -> {
                val player = state.activePlayers.getOrNull(phase.playerIndex)
                if (player != null) {
                    CardRevealScreen(
                        player = player,
                        playerIndex = phase.playerIndex,
                        totalPlayers = state.activePlayers.size,
                        onCardViewed = viewModel::markCurrentPlayerCardViewed,
                        onNextPlayer = viewModel::advanceToNextPlayerCard,
                        onOpenRoleGuide = openRoleGuide,
                        onRequestExitCase = viewModel::requestExitCase
                    )
                }
            }

            GamePhase.ReturnToNarrator -> {
                ReturnToNarratorScreen(
                    narratorName = narratorName,
                    caseNumber = state.caseNumber,
                    onBeginNight = viewModel::beginFirstNight
                )
            }

            GamePhase.Night -> {
                NightEngineScreen(
                    state = state,
                    onAdvanceFromNightfall = viewModel::advanceFromNightfall,
                    onSelectMafiaActorIndex = viewModel::selectMafiaActorIndex,
                    onSelectMafiaTarget = viewModel::selectMafiaTarget,
                    onConfirmMafiaStep = viewModel::confirmMafiaStep,
                    onSelectDoctorActorIndex = viewModel::selectDoctorActorIndex,
                    onSelectDoctorTarget = viewModel::selectDoctorTarget,
                    onConfirmDoctorStep = viewModel::confirmDoctorStep,
                    onSelectDetectiveTarget = viewModel::selectDetectiveTarget,
                    onConfirmDetectiveStep = viewModel::confirmDetectiveStep,
                    onSetVigilanteFires = viewModel::setVigilanteFiresTonight,
                    onSelectVigilanteTarget = viewModel::selectVigilanteTarget,
                    onConfirmVigilanteStep = viewModel::confirmVigilanteStep,
                    onProceedToMorning = viewModel::proceedToMorningReport,
                    onOpenRoleGuide = openRoleGuide,
                    onOpenGodModePeek = openGodModePeek,
                    onRequestExitCase = viewModel::requestExitCase
                )
            }

            GamePhase.Day -> {
                DayPhaseScreen(
                    state = state,
                    onToggleTimer = viewModel::toggleDiscussionTimer,
                    onAddOneMinute = viewModel::addOneMinuteToTimer,
                    onResetTimer = viewModel::resetDiscussionTimer,
                    onTickTimer = viewModel::tickTimerOneSecond,
                    onSelectVoteTarget = viewModel::selectDayVoteTarget,
                    onConfirmElimination = viewModel::confirmDayElimination,
                    onSkipVote = viewModel::skipDayVote,
                    onOpenRoleGuide = openRoleGuide,
                    onOpenGodModePeek = openGodModePeek,
                    onRequestExitCase = viewModel::requestExitCase
                )
            }

            is GamePhase.CaseClosed -> {
                CaseClosedScreen(
                    caseNumber = state.caseNumber,
                    winner = phase.winner,
                    closingReason = phase.closingReason,
                    narratorName = narratorName,
                    players = state.activePlayers,
                    onPlayAgainSameRoster = viewModel::playAgainSameRoster,
                    onOpenRoleGuide = openRoleGuide
                )
            }
        }
    }

    if (state.isRoleGuideOpen) {
        RoleGuideBottomSheet(
            onDismiss = closeRoleGuide
        )
    }

    if (state.isGodModePeekOpen && state.activePlayers.isNotEmpty()) {
        GodModePeekBottomSheet(
            narratorName = narratorName,
            players = state.activePlayers,
            vigilanteBulletUsed = state.vigilanteBulletUsed,
            onDismiss = closeGodModePeek
        )
    }

    if (state.showExitCaseDialog) {
        AlertDialog(
            onDismissRequest = viewModel::dismissExitCase,
            containerColor = SootSurface,
            shape = RoundedCornerShape(6.dp),
            title = {
                Text(
                    text = stringResource(R.string.exit_case_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = AgedBrass
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.exit_case_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmBrassMuted
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmExitToSetup) {
                    Text(
                        text = stringResource(R.string.exit_case_confirm),
                        style = MaterialTheme.typography.labelLarge,
                        color = OxbloodText
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissExitCase) {
                    Text(
                        text = stringResource(R.string.cancel_action),
                        style = MaterialTheme.typography.labelLarge,
                        color = ParchmentCream
                    )
                }
            }
        )
    }
}
