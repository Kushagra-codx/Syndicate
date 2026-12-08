package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ActivePlayer
import com.example.model.Team
import com.example.ui.components.DossierPrimaryButton
import com.example.ui.components.DossierTopBar
import com.example.ui.components.RoleEmblem
import com.example.ui.components.StampBadge
import com.example.ui.components.TeamBadge
import com.example.ui.theme.AgedBrass
import com.example.ui.theme.AgedBrassDeep
import com.example.ui.theme.DarkLinen
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.OxbloodBorder
import com.example.ui.theme.OxbloodCrimson
import com.example.ui.theme.OxbloodText
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.SootSurface
import com.example.ui.theme.WarmBrassMuted

@Composable
fun NarratorHandoffScreen(
    narratorName: String,
    wasAutoAssigned: Boolean,
    caseNumber: Int,
    onContinue: () -> Unit
) {
    PrivacyCurtainScreen(
        topLabel = "CASE NO. $caseNumber · CLASSIFIED BRIEFING",
        headline = "Hand phone to Narrator: $narratorName",
        badgeText = if (wasAutoAssigned) "RANDOMLY ASSIGNED NARRATOR" else "FIXED NARRATOR",
        description = "Ensure no other players can view the screen before opening the Narrator Master Sheet.",
        actionLabel = stringResource(R.string.continue_action),
        actionTestTag = "narrator_handoff_continue_button",
        useBrassAction = true,
        onAction = onContinue
    )
}

@Composable
fun ReturnToNarratorScreen(
    narratorName: String,
    caseNumber: Int,
    onBeginNight: () -> Unit
) {
    PrivacyCurtainScreen(
        topLabel = "CASE NO. $caseNumber · CARDS SEALED",
        headline = "Pass phone back to Narrator: $narratorName",
        badgeText = "ALL ROLES DISTRIBUTED",
        description = "Every suspect now knows their secret identity. Hand the device back to the Narrator to begin Night 1.",
        actionLabel = stringResource(R.string.begin_night_action),
        actionTestTag = "begin_night_one_button",
        useBrassAction = false,
        onAction = onBeginNight
    )
}

@Composable
private fun PrivacyCurtainScreen(
    topLabel: String,
    headline: String,
    badgeText: String,
    description: String,
    actionLabel: String,
    actionTestTag: String,
    useBrassAction: Boolean,
    onAction: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = ObsidianBase
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = topLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = WarmBrassMuted,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(thickness = 1.dp, color = AgedBrassDeep)
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .border(1.dp, AgedBrassDeep, RoundedCornerShape(6.dp))
                    .background(SootSurface, RoundedCornerShape(6.dp))
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_syndicate_seal_icon),
                    contentDescription = "Syndicate embossed brass seal",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(112.dp)
                        .clip(CircleShape)
                        .border(1.dp, AgedBrassDeep, CircleShape)
                )
                Spacer(modifier = Modifier.height(20.dp))
                StampBadge(
                    text = badgeText,
                    borderColor = AgedBrass,
                    textColor = ObsidianBase,
                    backgroundColor = AgedBrass
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = headline,
                    style = MaterialTheme.typography.displayMedium,
                    color = ParchmentCream,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmBrassMuted,
                    textAlign = TextAlign.Center
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
            ) {
                DossierPrimaryButton(
                    text = actionLabel,
                    onClick = onAction,
                    containerColor = if (useBrassAction) AgedBrass else OxbloodCrimson,
                    contentColor = if (useBrassAction) ObsidianBase else ParchmentCream,
                    borderColor = AgedBrass,
                    modifier = Modifier.testTag(actionTestTag)
                )
            }
        }
    }
}

@Composable
fun GodModeScreen(
    narratorName: String,
    activePlayers: List<ActivePlayer>,
    onBeginCardReveals: () -> Unit,
    onOpenRoleGuide: () -> Unit,
    onRequestExitCase: () -> Unit
) {
    val (mafiaCount, townCount, neutralCount) = remember(activePlayers) {
        Triple(
            activePlayers.count { it.role.team == Team.MAFIA },
            activePlayers.count { it.role.team == Team.TOWN },
            activePlayers.count { it.role.team == Team.NEUTRAL }
        )
    }

    Scaffold(
        containerColor = ObsidianBase,
        topBar = {
            DossierTopBar(
                title = stringResource(R.string.god_mode_title),
                subtitle = "EYES ONLY · NARRATOR: ${narratorName.uppercase()}",
                onOpenRoleGuide = onOpenRoleGuide,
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
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .align(Alignment.CenterHorizontally)
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        DossierPrimaryButton(
                            text = stringResource(R.string.begin_card_reveals_action),
                            onClick = onBeginCardReveals,
                            containerColor = OxbloodCrimson,
                            contentColor = ParchmentCream,
                            borderColor = AgedBrass,
                            modifier = Modifier.testTag("begin_card_reveals_button")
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
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "faction_summary") {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = DarkLinen,
                        border = BorderStroke(1.dp, AgedBrass),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "MAFIA: $mafiaCount",
                                style = MaterialTheme.typography.labelMedium,
                                color = OxbloodText
                            )
                            Text(
                                text = "TOWN: $townCount",
                                style = MaterialTheme.typography.labelMedium,
                                color = ParchmentCream
                            )
                            Text(
                                text = "NEUTRAL: $neutralCount",
                                style = MaterialTheme.typography.labelMedium,
                                color = AgedBrass
                            )
                        }
                    }
                }

                itemsIndexed(
                    items = activePlayers,
                    key = { _, p -> p.id },
                    contentType = { _, _ -> "god_mode_player_row" }
                ) { index, player ->
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = SootSurface,
                        border = BorderStroke(
                            1.dp,
                            if (player.role.team == Team.MAFIA) OxbloodBorder else AgedBrassDeep
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = (index + 1).toString().padStart(2, '0'),
                                style = MaterialTheme.typography.labelMedium,
                                color = WarmBrassMuted,
                                modifier = Modifier.width(28.dp)
                            )
                            RoleEmblem(
                                role = player.role,
                                modifier = Modifier.size(34.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = player.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ParchmentCream
                                )
                                Text(
                                    text = player.role.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = when (player.role.team) {
                                        Team.MAFIA -> OxbloodText
                                        Team.NEUTRAL -> AgedBrass
                                        Team.TOWN -> WarmBrassMuted
                                    }
                                )
                            }
                            TeamBadge(team = player.role.team)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CardRevealScreen(
    player: ActivePlayer,
    playerIndex: Int,
    totalPlayers: Int,
    onCardViewed: () -> Unit,
    onNextPlayer: () -> Unit,
    onOpenRoleGuide: () -> Unit,
    onRequestExitCase: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current.density
    var isHolding by remember(player.id) { mutableStateOf(false) }

    val flipRotationState = animateFloatAsState(
        targetValue = if (isHolding) 180f else 0f,
        animationSpec = spring(
            stiffness = Spring.StiffnessMediumLow,
            dampingRatio = 0.86f
        ),
        label = "card_flip_rotation"
    )
    // Only triggers recomposition once when crossing the 90-degree midpoint, not 60 times/sec
    val isFaceUp by remember(player.id) {
        derivedStateOf { flipRotationState.value >= 90f }
    }
    val isLastPlayer = playerIndex == totalPlayers - 1

    Scaffold(
        containerColor = ObsidianBase,
        topBar = {
            DossierTopBar(
                title = "Pass phone to ${player.name}",
                subtitle = "CONFIDENTIAL DOSSIER · CARD ${playerIndex + 1} OF $totalPlayers",
                onOpenRoleGuide = onOpenRoleGuide,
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
                            .widthIn(max = 520.dp)
                            .align(Alignment.CenterHorizontally)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = when {
                                isHolding -> stringResource(R.string.release_to_hide_prompt)
                                player.hasViewedCard -> "IDENTITY VIEWED · SEALED & READY TO PASS"
                                else -> "HOLD CARD ABOVE TO INSPECT YOUR SECRET ROLE"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (player.hasViewedCard) AgedBrass else WarmBrassMuted,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        DossierPrimaryButton(
                            text = if (isLastPlayer) "Finish Card Reveals" else stringResource(R.string.next_player_action),
                            onClick = onNextPlayer,
                            enabled = !isHolding,
                            containerColor = AgedBrass,
                            contentColor = ObsidianBase,
                            borderColor = AgedBrass,
                            modifier = Modifier.testTag("next_player_button")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            val maxCardHeight = (maxHeight * 0.88f).coerceAtMost(480.dp)
            val maxCardWidth = maxWidth.coerceAtMost(330.dp)

            Box(
                modifier = Modifier
                    .widthIn(max = maxCardWidth)
                    .height(maxCardHeight)
                    .aspectRatio(0.68f, matchHeightConstraintsFirst = true)
                    .testTag("hold_to_reveal_card")
                    .pointerInput(player.id) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            isHolding = true
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onCardViewed()
                            waitForUpOrCancellation()
                            isHolding = false
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }
                    .graphicsLayer {
                        rotationY = flipRotationState.value
                        cameraDistance = 14f * density
                    }
            ) {
                if (!isFaceUp) {
                    SealedCardCover(playerName = player.name)
                } else {
                    RevealedRoleCardFace(
                        player = player,
                        modifier = Modifier.graphicsLayer {
                            rotationY = 180f
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SealedCardCover(playerName: String) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(6.dp),
        color = SootSurface,
        border = BorderStroke(1.dp, AgedBrass)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
                .border(1.dp, AgedBrassDeep, RoundedCornerShape(4.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "SYNDICATE · TOP SECRET",
                style = MaterialTheme.typography.labelSmall,
                color = AgedBrass
            )

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Image(
                    painter = painterResource(id = R.drawable.img_syndicate_seal_icon),
                    contentDescription = "Sealed dossier emblem",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(116.dp)
                        .clip(CircleShape)
                        .border(1.dp, AgedBrassDeep, CircleShape)
                )
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = playerName,
                    style = MaterialTheme.typography.headlineLarge,
                    color = ParchmentCream,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                StampBadge(
                    text = "EYES ONLY",
                    borderColor = OxbloodBorder,
                    textColor = ParchmentCream,
                    backgroundColor = OxbloodCrimson
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                HorizontalDivider(thickness = 1.dp, color = AgedBrassDeep)
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.hold_to_reveal_prompt),
                    style = MaterialTheme.typography.labelMedium,
                    color = AgedBrass,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun RevealedRoleCardFace(
    player: ActivePlayer,
    modifier: Modifier = Modifier
) {
    val accentColor = when (player.role.team) {
        Team.MAFIA -> OxbloodText
        Team.NEUTRAL -> AgedBrass
        Team.TOWN -> AgedBrass
    }
    val innerFrameBorder = when (player.role.team) {
        Team.MAFIA -> OxbloodBorder
        Team.NEUTRAL -> AgedBrass
        Team.TOWN -> AgedBrassDeep
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        shape = RoundedCornerShape(6.dp),
        color = DarkLinen,
        border = BorderStroke(1.dp, AgedBrass)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
                .border(1.dp, innerFrameBorder, RoundedCornerShape(4.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = player.name.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = WarmBrassMuted
                )
                TeamBadge(team = player.role.team)
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                RoleEmblem(
                    role = player.role,
                    modifier = Modifier.size(104.dp)
                )
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = player.role.title,
                    style = MaterialTheme.typography.displayLarge,
                    color = accentColor,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(
                    modifier = Modifier.width(64.dp),
                    thickness = 1.dp,
                    color = innerFrameBorder
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = player.role.shortObjective,
                    style = MaterialTheme.typography.bodyLarge,
                    color = ParchmentCream,
                    textAlign = TextAlign.Center
                )
            }

            Text(
                text = stringResource(R.string.release_to_hide_prompt),
                style = MaterialTheme.typography.labelSmall,
                color = WarmBrassMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}
