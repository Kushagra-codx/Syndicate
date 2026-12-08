package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DeathCause
import com.example.model.NightCasualty
import com.example.model.SyndicateUiState
import com.example.ui.components.DossierOutlinedButton
import com.example.ui.components.DossierPrimaryButton
import com.example.ui.components.DossierTopBar
import com.example.ui.components.SpokenScriptCard
import com.example.ui.components.StampBadge
import com.example.ui.theme.AgedBrass
import com.example.ui.theme.AgedBrassDeep
import com.example.ui.theme.AgedBrassWash
import com.example.ui.theme.DarkLinen
import com.example.ui.theme.DimmedInk
import com.example.ui.theme.MonoTimerStyle
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.OxbloodBorder
import com.example.ui.theme.OxbloodCrimson
import com.example.ui.theme.OxbloodText
import com.example.ui.theme.OxbloodWash
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.RecessedCharcoal
import com.example.ui.theme.SootSurface
import com.example.ui.theme.WarmBrassMuted
import kotlinx.coroutines.delay

@Composable
fun DayPhaseScreen(
    state: SyndicateUiState,
    onToggleTimer: () -> Unit,
    onAddOneMinute: () -> Unit,
    onResetTimer: () -> Unit,
    onTickTimer: () -> Unit,
    onSelectVoteTarget: (String?) -> Unit,
    onConfirmElimination: () -> Unit,
    onSkipVote: () -> Unit,
    onOpenRoleGuide: () -> Unit,
    onOpenGodModePeek: () -> Unit,
    onRequestExitCase: () -> Unit
) {
    val day = state.dayState
    val livingPlayers = remember(state.activePlayers) { state.livingPlayers }
    val eliminatedPlayers = remember(state.activePlayers) { state.activePlayers.filterNot { it.isAlive } }
    val selectedTarget = remember(livingPlayers, day.selectedVoteTargetId) {
        livingPlayers.firstOrNull { it.id == day.selectedVoteTargetId }
    }
    val haptic = LocalHapticFeedback.current

    // Built-in 3-minute countdown timer driven by Compose LaunchedEffect
    LaunchedEffect(day.isTimerRunning, day.remainingSeconds) {
        if (day.isTimerRunning && day.remainingSeconds > 0) {
            delay(1000L)
            onTickTimer()
        }
    }

    // Silent-table haptic pulse when timer reaches 00:00
    LaunchedEffect(day.timerExpiredPulseCount) {
        if (day.timerExpiredPulseCount > 0) {
            repeat(3) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                delay(180L)
            }
        }
    }

    Scaffold(
        containerColor = ObsidianBase,
        topBar = {
            DossierTopBar(
                title = "Day ${day.dayNumber}",
                subtitle = "MORNING REPORT & VOTE · ${livingPlayers.size} LIVING",
                onOpenRoleGuide = onOpenRoleGuide,
                showGodModePeek = true,
                onOpenGodModePeek = onOpenGodModePeek,
                showCloseCase = true,
                onRequestCloseCase = onRequestExitCase
            )
        },
        bottomBar = {
            Surface(color = ObsidianBase) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                ) {
                    HorizontalDivider(thickness = 1.dp, color = AgedBrassDeep)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .align(Alignment.CenterHorizontally)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (selectedTarget != null) {
                            DossierPrimaryButton(
                                text = "Confirm Elimination: ${selectedTarget.name}",
                                onClick = onConfirmElimination,
                                containerColor = OxbloodCrimson,
                                contentColor = ParchmentCream,
                                borderColor = AgedBrass,
                                modifier = Modifier.testTag("confirm_vote_eliminate_button")
                            )
                        }
                        DossierOutlinedButton(
                            text = stringResource(R.string.skip_vote_action),
                            onClick = onSkipVote,
                            borderColor = AgedBrassDeep,
                            contentColor = ParchmentCream,
                            modifier = Modifier.testTag("skip_vote_button")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Morning Report Script
                item(key = "morning_script") {
                    SpokenScriptCard(
                        script = "Narrator says: 'Sun rises. Everyone wake up.'",
                        stepLabel = "MORNING REPORT · DAY ${day.dayNumber}",
                        accentColor = AgedBrass
                    )
                }

                // 1950s Noir Morning Report Casualty List
                item(key = "morning_newspaper", contentType = "morning_newspaper") {
                    MorningNewspaperCard(
                        dayNumber = day.dayNumber,
                        caseNumber = state.caseNumber,
                        casualties = day.morningCasualties
                    )
                }

                // Antique Brass Discussion Timer Card
                item(key = "discussion_timer") {
                    DiscussionTimerCard(
                        remainingSeconds = day.remainingSeconds,
                        isRunning = day.isTimerRunning,
                        onToggle = onToggleTimer,
                        onAddOneMinute = onAddOneMinute,
                        onReset = onResetTimer
                    )
                }

                // Day Voting Header
                item(key = "voting_header") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Day Elimination Vote",
                                style = MaterialTheme.typography.headlineSmall,
                                color = AgedBrass
                            )
                            Text(
                                text = "${livingPlayers.size} LIVING",
                                style = MaterialTheme.typography.labelSmall,
                                color = WarmBrassMuted
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap a living suspect to nominate them for elimination, or skip the vote below.",
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmBrassMuted
                        )
                    }
                }

                // Living Players Voting List (Dead Players Excluded)
                items(livingPlayers, key = { it.id }, contentType = { "day_vote_row" }) { player ->
                    val isSelected = day.selectedVoteTargetId == player.id
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (isSelected) OxbloodWash else SootSurface,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isSelected) OxbloodText else AgedBrassDeep
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectVoteTarget(player.id)
                            }
                            .testTag("day_vote_player_${player.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isSelected) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                contentDescription = if (isSelected) "Selected for vote" else "Not selected",
                                tint = if (isSelected) OxbloodText else WarmBrassMuted,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = player.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = ParchmentCream,
                                modifier = Modifier.weight(1f)
                            )
                            if (isSelected) {
                                StampBadge(
                                    text = "NOMINATED",
                                    borderColor = OxbloodText,
                                    textColor = OxbloodText,
                                    backgroundColor = ObsidianBase
                                )
                            } else {
                                StampBadge(
                                    text = "ALIVE",
                                    borderColor = AgedBrassDeep,
                                    textColor = WarmBrassMuted,
                                    backgroundColor = DarkLinen
                                )
                            }
                        }
                    }
                }

                // Dimmed non-interactive eliminated players reference
                if (eliminatedPlayers.isNotEmpty()) {
                    item(key = "day_eliminated_header") {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "ELIMINATED (EXCLUDED FROM VOTE)",
                            style = MaterialTheme.typography.labelSmall,
                            color = DimmedInk
                        )
                    }
                    items(eliminatedPlayers, key = { "dead_${it.id}" }, contentType = { "day_dead_row" }) { dead ->
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = RecessedCharcoal,
                            border = BorderStroke(1.dp, AgedBrassDeep.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = dead.name,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        textDecoration = TextDecoration.LineThrough
                                    ),
                                    color = DimmedInk
                                )
                                Text(
                                    text = "OUT ${dead.eliminationRecord ?: ""}".trim().uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OxbloodBorder
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiscussionTimerCard(
    remainingSeconds: Int,
    isRunning: Boolean,
    onToggle: () -> Unit,
    onAddOneMinute: () -> Unit,
    onReset: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val minutes = remainingSeconds / 60
    val seconds = remainingSeconds % 60
    val formatted = "${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
    val isUrgent = remainingSeconds <= 30

    Surface(
        shape = RoundedCornerShape(4.dp),
        color = SootSurface,
        border = BorderStroke(1.dp, if (isUrgent) OxbloodBorder else AgedBrass),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TOWN DISCUSSION TIMER",
                    style = MaterialTheme.typography.labelSmall,
                    color = WarmBrassMuted
                )
                StampBadge(
                    text = when {
                        remainingSeconds == 0 -> "TIME UP"
                        isRunning -> "RUNNING"
                        else -> "PAUSED"
                    },
                    borderColor = if (isUrgent) OxbloodBorder else AgedBrass,
                    textColor = if (isUrgent) OxbloodText else AgedBrass,
                    backgroundColor = if (isUrgent) OxbloodWash else AgedBrassWash
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = formatted,
                style = MonoTimerStyle,
                color = if (isUrgent) OxbloodText else AgedBrass,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("discussion_timer_text")
            )
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggle()
                    },
                    shape = RoundedCornerShape(4.dp),
                    color = AgedBrass,
                    border = BorderStroke(1.dp, AgedBrass),
                    modifier = Modifier
                        .weight(1.3f)
                        .heightIn(min = 48.dp)
                        .testTag("timer_toggle_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (isRunning) "Pause" else "Start",
                            style = MaterialTheme.typography.labelLarge,
                            color = ObsidianBase
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onAddOneMinute()
                    },
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(1.dp, AgedBrass),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("timer_add_min_button")
                ) {
                    Text(
                        text = "+1 Min",
                        style = MaterialTheme.typography.labelLarge,
                        color = ParchmentCream
                    )
                }
                OutlinedButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onReset()
                    },
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(1.dp, AgedBrassDeep),
                    modifier = Modifier
                        .weight(0.9f)
                        .heightIn(min = 48.dp)
                        .testTag("timer_reset_button")
                ) {
                    Text(
                        text = "Reset",
                        style = MaterialTheme.typography.labelLarge,
                        color = WarmBrassMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun MorningNewspaperCard(
    dayNumber: Int,
    caseNumber: Int,
    casualties: List<NightCasualty>
) {
    val deduplicatedCasualties = remember(casualties) {
        casualties.distinctBy { it.playerId }
    }
    val hasCasualties = deduplicatedCasualties.isNotEmpty()

    Surface(
        shape = RoundedCornerShape(4.dp),
        color = SootSurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (hasCasualties) OxbloodCrimson else AgedBrass
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("morning_newspaper_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "THE SYNDICATE CHRONICLE",
                    style = MaterialTheme.typography.labelMedium,
                    color = AgedBrass
                )
                Text(
                    text = "CASE $caseNumber · DAY $dayNumber",
                    style = MaterialTheme.typography.labelSmall,
                    color = WarmBrassMuted
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(thickness = 1.dp, color = AgedBrassDeep)
            Spacer(modifier = Modifier.height(12.dp))

            if (!hasCasualties) {
                Text(
                    text = "No one died last night.",
                    style = MaterialTheme.typography.titleLarge,
                    color = ParchmentCream
                )
            } else {
                deduplicatedCasualties.forEachIndexed { index, casualty ->
                    val (badgeBorder, badgeText, badgeFill) = when (casualty.cause) {
                        DeathCause.STANDARD_HIT,
                        DeathCause.OVERKILL -> Triple(OxbloodBorder, OxbloodText, OxbloodWash)
                        DeathCause.VIGILANTE_KILL -> Triple(AgedBrass, AgedBrass, OxbloodWash)
                        DeathCause.VIGILANTE_GUILT -> Triple(AgedBrass, AgedBrass, AgedBrassWash)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StampBadge(
                            text = casualty.cause.morningReportTag,
                            borderColor = badgeBorder,
                            textColor = badgeText,
                            backgroundColor = badgeFill
                        )
                        Text(
                            text = "— ${casualty.playerName}",
                            style = MaterialTheme.typography.titleLarge,
                            color = ParchmentCream
                        )
                    }

                    if (index < deduplicatedCasualties.lastIndex) {
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(thickness = 1.dp, color = AgedBrassDeep.copy(alpha = 0.5f))
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }
            }
        }
    }
}
