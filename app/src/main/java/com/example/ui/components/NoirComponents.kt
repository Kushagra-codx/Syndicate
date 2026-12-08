package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ActivePlayer
import com.example.model.Role
import com.example.model.Team
import com.example.ui.theme.AgedBrass
import com.example.ui.theme.AgedBrassDeep
import com.example.ui.theme.AgedBrassWash
import com.example.ui.theme.DarkLinen
import com.example.ui.theme.DimmedInk
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.OxbloodBorder
import com.example.ui.theme.OxbloodCrimson
import com.example.ui.theme.OxbloodText
import com.example.ui.theme.OxbloodWash
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.RecessedCharcoal
import com.example.ui.theme.SootSurface
import com.example.ui.theme.WarmBrassMuted

@Composable
fun DossierTopBar(
    title: String,
    subtitle: String,
    onOpenRoleGuide: () -> Unit,
    modifier: Modifier = Modifier,
    showGodModePeek: Boolean = false,
    onOpenGodModePeek: (() -> Unit)? = null,
    showCloseCase: Boolean = false,
    onRequestCloseCase: (() -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(ObsidianBase)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = subtitle.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = WarmBrassMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = AgedBrass,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (showGodModePeek && onOpenGodModePeek != null) {
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenGodModePeek()
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("god_mode_peek_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Visibility,
                        contentDescription = "Open Narrator Master Sheet",
                        tint = AgedBrass
                    )
                }
            }
            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOpenRoleGuide()
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("role_guide_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                    contentDescription = "Open Role Guide",
                    tint = ParchmentCream
                )
            }
            if (showCloseCase && onRequestCloseCase != null) {
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onRequestCloseCase()
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("exit_case_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Return to Setup",
                        tint = OxbloodText
                    )
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = AgedBrassDeep)
    }
}

@Composable
fun StampBadge(
    text: String,
    modifier: Modifier = Modifier,
    borderColor: Color = AgedBrassDeep,
    textColor: Color = ParchmentCream,
    backgroundColor: Color = Color.Transparent
) {
    Box(
        modifier = modifier
            .background(backgroundColor, RoundedCornerShape(4.dp))
            .border(1.dp, borderColor, RoundedCornerShape(4.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            maxLines = 1
        )
    }
}

@Composable
fun TeamBadge(team: Team, modifier: Modifier = Modifier) {
    val (borderColor, textColor, bgColor) = when (team) {
        Team.MAFIA -> Triple(OxbloodBorder, OxbloodText, OxbloodWash)
        Team.NEUTRAL -> Triple(AgedBrass, AgedBrass, AgedBrassWash)
        Team.TOWN -> Triple(AgedBrassDeep, ParchmentCream, DarkLinen)
    }
    StampBadge(
        text = team.label,
        modifier = modifier,
        borderColor = borderColor,
        textColor = textColor,
        backgroundColor = bgColor
    )
}

@Composable
fun SpokenScriptCard(
    script: String,
    stepLabel: String,
    modifier: Modifier = Modifier,
    accentColor: Color = AgedBrass
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(4.dp),
        color = SootSurface,
        border = BorderStroke(1.dp, AgedBrassDeep)
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(accentColor)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.narrator_script_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor
                    )
                    Text(
                        text = stepLabel.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmBrassMuted
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = script,
                    style = MaterialTheme.typography.titleLarge,
                    color = ParchmentCream
                )
            }
        }
    }
}

@Composable
fun DossierPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = OxbloodCrimson,
    contentColor: Color = ParchmentCream,
    borderColor: Color = AgedBrass.copy(alpha = 0.65f)
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScaleState = animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.98f else 1f,
        animationSpec = spring(stiffness = 600f, dampingRatio = 0.8f),
        label = "button_press_scale"
    )

    Button(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onClick()
        },
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .graphicsLayer {
                val scale = pressScaleState.value
                scaleX = scale
                scaleY = scale
            },
        shape = RoundedCornerShape(4.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (enabled) borderColor else AgedBrassDeep.copy(alpha = 0.5f)
        ),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = RecessedCharcoal,
            disabledContentColor = DimmedInk
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge
        )
    }
}

@Composable
fun DossierOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    borderColor: Color = AgedBrassDeep,
    contentColor: Color = ParchmentCream
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScaleState = animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.985f else 1f,
        animationSpec = spring(stiffness = 600f, dampingRatio = 0.8f),
        label = "outlined_button_press_scale"
    )

    OutlinedButton(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .graphicsLayer {
                val scale = pressScaleState.value
                scaleX = scale
                scaleY = scale
            },
        shape = RoundedCornerShape(4.dp),
        border = BorderStroke(1.dp, if (enabled) borderColor else AgedBrassDeep.copy(alpha = 0.4f)),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = SootSurface,
            contentColor = contentColor,
            disabledContentColor = DimmedInk
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoleGuideBottomSheet(
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianBase,
        contentColor = ParchmentCream,
        shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = stringResource(R.string.role_guide_subtitle),
                style = MaterialTheme.typography.labelSmall,
                color = WarmBrassMuted
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.role_guide_title),
                style = MaterialTheme.typography.headlineMedium,
                color = AgedBrass
            )
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(thickness = 1.dp, color = AgedBrassDeep)
            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.heightIn(max = 460.dp)
            ) {
                items(
                    items = Role.entries,
                    key = { it.name },
                    contentType = { "role_guide_row" }
                ) { role ->
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = SootSurface,
                        border = BorderStroke(1.dp, AgedBrassDeep)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            RoleEmblem(
                                role = role,
                                modifier = Modifier
                                    .size(36.dp)
                                    .padding(top = 2.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = role.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = ParchmentCream
                                    )
                                    TeamBadge(team = role.team)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = role.guideDescription,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WarmBrassMuted
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            DossierOutlinedButton(
                text = "Close Role Guide",
                onClick = onDismiss,
                borderColor = AgedBrass,
                contentColor = AgedBrass,
                modifier = Modifier.testTag("close_role_guide_button")
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GodModePeekBottomSheet(
    narratorName: String,
    players: List<ActivePlayer>,
    vigilanteBulletUsed: Boolean,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianBase,
        contentColor = ParchmentCream,
        shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "EYES ONLY · NARRATOR: ${narratorName.uppercase()}",
                style = MaterialTheme.typography.labelSmall,
                color = OxbloodText
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.god_mode_title),
                style = MaterialTheme.typography.headlineMedium,
                color = AgedBrass
            )
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(thickness = 1.dp, color = AgedBrassDeep)
            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.heightIn(max = 420.dp)
            ) {
                items(
                    items = players,
                    key = { it.id },
                    contentType = { "god_mode_peek_row" }
                ) { player ->
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (player.isAlive) SootSurface else RecessedCharcoal,
                        border = BorderStroke(
                            1.dp,
                            if (player.isAlive) AgedBrassDeep else OxbloodBorder.copy(alpha = 0.55f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = player.name,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        textDecoration = if (player.isAlive) TextDecoration.None else TextDecoration.LineThrough
                                    ),
                                    color = if (player.isAlive) ParchmentCream else DimmedInk
                                )
                                val sub = buildString {
                                    append(player.role.title)
                                    if (player.role == Role.VIGILANTE) {
                                        append(if (vigilanteBulletUsed) " · Bullet Spent" else " · 1 Bullet Left")
                                    }
                                    if (!player.isAlive && player.eliminationRecord != null) {
                                        append(" · Out ${player.eliminationRecord}")
                                    }
                                }
                                Text(
                                    text = sub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = when {
                                        !player.isAlive -> OxbloodText.copy(alpha = 0.85f)
                                        player.role.team == Team.MAFIA -> OxbloodText
                                        else -> WarmBrassMuted
                                    }
                                )
                            }
                            if (player.isAlive) {
                                TeamBadge(team = player.role.team)
                            } else {
                                StampBadge(
                                    text = "OUT",
                                    borderColor = OxbloodBorder,
                                    textColor = OxbloodText,
                                    backgroundColor = OxbloodWash
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            DossierPrimaryButton(
                text = "Conceal Master Sheet",
                onClick = onDismiss,
                containerColor = AgedBrass,
                contentColor = ObsidianBase,
                borderColor = AgedBrass,
                modifier = Modifier.testTag("close_god_mode_peek_button")
            )
        }
    }
}
