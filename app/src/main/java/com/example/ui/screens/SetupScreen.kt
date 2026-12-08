package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.SyndicateGameEngine
import com.example.model.Role
import com.example.model.SyndicateUiState
import com.example.ui.components.DossierPrimaryButton
import com.example.ui.components.DossierTopBar
import com.example.ui.components.RoleEmblem
import com.example.ui.components.StampBadge
import com.example.ui.components.TeamBadge
import com.example.ui.theme.AgedBrass
import com.example.ui.theme.AgedBrassDeep
import com.example.ui.theme.AgedBrassWash
import com.example.ui.theme.DarkLinen
import com.example.ui.theme.DimmedInk
import com.example.ui.theme.MonoCountStyle
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.OxbloodCrimson
import com.example.ui.theme.OxbloodText
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.SootSurface
import com.example.ui.theme.WarmBrassMuted

@Composable
fun SetupScreen(
    state: SyndicateUiState,
    onPlayerNameInputChanged: (String) -> Unit,
    onAddPlayer: () -> Unit,
    onRemovePlayer: (String) -> Unit,
    onSelectFixedNarrator: (String) -> Unit,
    onSelectNoDedicatedNarrator: () -> Unit,
    onIncrementRole: (Role) -> Unit,
    onDecrementRole: (Role) -> Unit,
    onApplyRecommendedSetup: () -> Unit,
    onStartCase: () -> Unit,
    onOpenRoleGuide: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val highlightedRoles = remember(state.appliedRecommendation) {
        state.appliedRecommendation?.highlightedRoles.orEmpty()
    }
    val fixedNarratorName = remember(state.fixedNarratorId, state.roster) {
        state.fixedNarratorId?.let { id ->
            state.roster.firstOrNull { it.id == id }?.name
        }
    }

    Scaffold(
        containerColor = ObsidianBase,
        topBar = {
            DossierTopBar(
                title = stringResource(R.string.app_name),
                subtitle = "CASE FILE NO. ${state.caseNumber} · PASS & PLAY",
                onOpenRoleGuide = onOpenRoleGuide
            )
        },
        bottomBar = {
            Surface(
                color = ObsidianBase,
                modifier = Modifier.fillMaxWidth()
            ) {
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
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        val error = state.validationError
                        if (error != null) {
                            Text(
                                text = error,
                                style = MaterialTheme.typography.bodySmall,
                                color = OxbloodText,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        } else {
                            val narratorMode = if (fixedNarratorName != null) {
                                "FIXED NARRATOR: ${fixedNarratorName.uppercase()}"
                            } else {
                                "AUTO-ASSIGN RANDOM NARRATOR"
                            }
                            Text(
                                text = "READY · ${state.activePlayerCount} ACTIVE · ${state.roleAllocation.totalMafiaTeam} MAFIA · $narratorMode",
                                style = MaterialTheme.typography.labelSmall,
                                color = WarmBrassMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        }
                        DossierPrimaryButton(
                            text = stringResource(R.string.start_case_action),
                            onClick = onStartCase,
                            enabled = state.canStartCase,
                            containerColor = OxbloodCrimson,
                            contentColor = ParchmentCream,
                            borderColor = AgedBrass,
                            modifier = Modifier.testTag("deal_secret_cards_button")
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
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Monospace Dossier Counters Framed in Fine Brass Boxes
                item(key = "telemetry", contentType = "telemetry") {
                    RosterMathStrip(
                        totalPlayers = state.roster.size,
                        activePlayers = state.activePlayerCount,
                        isFixedNarrator = state.fixedNarratorId != null
                    )
                }

                // Section 1 Header: Suspect Roster
                item(key = "roster_header", contentType = "section_header") {
                    SectionHeading(
                        index = "01",
                        title = stringResource(R.string.roster_section_title),
                        trailingTag = "${state.roster.size} SAVED"
                    )
                }

                // Add Player Input Row
                item(key = "add_player_row", contentType = "add_player_row") {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = state.playerNameInput,
                                onValueChange = onPlayerNameInputChanged,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("player_name_input"),
                                singleLine = true,
                                placeholder = {
                                    Text(
                                        text = stringResource(R.string.add_player_placeholder),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = WarmBrassMuted
                                    )
                                },
                                textStyle = MaterialTheme.typography.bodyLarge.copy(color = ParchmentCream),
                                shape = RoundedCornerShape(4.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = AgedBrass,
                                    unfocusedBorderColor = AgedBrassDeep,
                                    focusedContainerColor = SootSurface,
                                    unfocusedContainerColor = SootSurface,
                                    cursorColor = AgedBrass
                                ),
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onAddPlayer()
                                    }
                                )
                            )
                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onAddPlayer()
                                },
                                shape = RoundedCornerShape(4.dp),
                                color = AgedBrass,
                                border = BorderStroke(1.dp, AgedBrass),
                                modifier = Modifier
                                    .heightIn(min = 56.dp)
                                    .testTag("add_player_button")
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 20.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = stringResource(R.string.add_player_action),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = ObsidianBase
                                    )
                                }
                            }
                        }
                        if (state.rosterInputError != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = state.rosterInputError,
                                style = MaterialTheme.typography.bodySmall,
                                color = OxbloodText
                            )
                        }
                    }
                }

                // No Dedicated Narrator Radio Option
                item(key = "no_dedicated_narrator", contentType = "narrator_auto_option") {
                    val isAutoSelected = state.fixedNarratorId == null
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (isAutoSelected) AgedBrassWash else SootSurface,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isAutoSelected) AgedBrass else AgedBrassDeep
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectNoDedicatedNarrator()
                            }
                            .testTag("no_dedicated_narrator_option")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isAutoSelected,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectNoDedicatedNarrator()
                                },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = AgedBrass,
                                    unselectedColor = WarmBrassMuted
                                )
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.no_dedicated_narrator),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ParchmentCream
                                )
                                Text(
                                    text = stringResource(R.string.no_dedicated_narrator_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WarmBrassMuted
                                )
                            }
                            if (isAutoSelected) {
                                StampBadge(
                                    text = "AUTO",
                                    borderColor = AgedBrass,
                                    textColor = ObsidianBase,
                                    backgroundColor = AgedBrass
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                        }
                    }
                }

                // Roster List or Dark Archival Empty State
                if (state.roster.isEmpty()) {
                    item(key = "empty_roster", contentType = "empty_roster") {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = SootSurface,
                            border = BorderStroke(1.dp, AgedBrassDeep),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "DOSSIER EMPTY",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AgedBrass
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Add at least 4 players above (1 Narrator + 3 Active suspects). Names save automatically on this device.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WarmBrassMuted
                                )
                            }
                        }
                    }
                } else {
                    itemsIndexed(
                        items = state.roster,
                        key = { _, p -> p.id },
                        contentType = { _, _ -> "roster_player_row" }
                    ) { index, player ->
                        val isNarrator = state.fixedNarratorId == player.id
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = if (isNarrator) AgedBrassWash else SootSurface,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isNarrator) AgedBrass else AgedBrassDeep
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectFixedNarrator(player.id)
                                }
                                .testTag("roster_player_row_$index")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .padding(start = 6.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isNarrator,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectFixedNarrator(player.id)
                                    },
                                    modifier = Modifier.testTag("narrator_radio_$index"),
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = AgedBrass,
                                        unselectedColor = WarmBrassMuted
                                    )
                                )
                                Text(
                                    text = (index + 1).toString().padStart(2, '0'),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isNarrator) AgedBrass else WarmBrassMuted,
                                    modifier = Modifier.width(28.dp)
                                )
                                Text(
                                    text = player.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ParchmentCream,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isNarrator) {
                                    StampBadge(
                                        text = stringResource(R.string.fixed_narrator_badge),
                                        borderColor = AgedBrass,
                                        textColor = ObsidianBase,
                                        backgroundColor = AgedBrass
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onRemovePlayer(player.id)
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("remove_player_$index")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Remove ${player.name}",
                                        tint = WarmBrassMuted
                                    )
                                }
                            }
                        }
                    }
                }

                // Section 2 Header: Role Allocation
                item(key = "roles_header", contentType = "section_header") {
                    Spacer(modifier = Modifier.height(6.dp))
                    SectionHeading(
                        index = "02",
                        title = stringResource(R.string.roles_section_title),
                        trailingTag = "${state.roleAllocation.totalSpecialRoles}/${state.activePlayerCount} ASSIGNED"
                    )
                }

                // One-Tap Recommended Balance Preset Button & Feedback Banners
                item(key = "recommend_best_setup_controls", contentType = "recommend_controls") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        RecommendSetupButton(
                            enabled = state.activePlayerCount >= 3,
                            activePlayerCount = state.activePlayerCount,
                            onClick = onApplyRecommendedSetup
                        )

                        AnimatedVisibility(visible = state.appliedRecommendation != null) {
                            val preset = state.appliedRecommendation
                            if (preset != null) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = AgedBrassWash,
                                    border = BorderStroke(1.dp, AgedBrass),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("recommended_applied_banner")
                                ) {
                                    Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                                        Box(
                                            modifier = Modifier
                                                .width(4.dp)
                                                .fillMaxHeight()
                                                .background(AgedBrass)
                                        )
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                        ) {
                                            Text(
                                                text = "RECOMMENDED SETTING APPLIED FOR ${preset.activePlayerCount} ACTIVE PLAYERS",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = AgedBrass
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = preset.summary,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = ParchmentCream
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = state.showRebalancePrompt && state.appliedRecommendation == null
                        ) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = SootSurface,
                                border = BorderStroke(1.dp, AgedBrass.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("rebalance_prompt_banner")
                            ) {
                                Text(
                                    text = "Roster changed. Tap 'Recommend Best Setup' to rebalance.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AgedBrass,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                )
                            }
                        }
                    }
                }

                // Live Role Steppers
                itemsIndexed(
                    items = Role.configurableRoles,
                    key = { _, role -> role.name },
                    contentType = { _, _ -> "role_stepper_row" }
                ) { _, role ->
                    val count = state.roleAllocation.countFor(role)
                    val canIncrement = remember(state.roleAllocation, state.activePlayerCount, role) {
                        SyndicateGameEngine.canIncrementRole(
                            allocation = state.roleAllocation,
                            role = role,
                            activePlayerCount = state.activePlayerCount
                        )
                    }
                    RoleStepperRow(
                        role = role,
                        count = count,
                        isRecommendedHighlight = role in highlightedRoles,
                        canIncrement = canIncrement,
                        canDecrement = count > 0,
                        onIncrement = { onIncrementRole(role) },
                        onDecrement = { onDecrementRole(role) }
                    )
                }

                // Auto-filled Citizen Row
                item(key = "citizen_autofill", contentType = "citizen_autofill") {
                    val isCitizenHighlighted = Role.CITIZEN in highlightedRoles
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (isCitizenHighlighted) AgedBrassWash else DarkLinen,
                        border = BorderStroke(
                            width = if (isCitizenHighlighted) 1.5.dp else 1.dp,
                            color = if (isCitizenHighlighted) AgedBrass else AgedBrassDeep
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RoleEmblem(
                                role = Role.CITIZEN,
                                modifier = Modifier.size(34.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = Role.CITIZEN.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = ParchmentCream
                                    )
                                    TeamBadge(team = Role.CITIZEN.team)
                                    if (isCitizenHighlighted) {
                                        StampBadge(
                                            text = "PRESET",
                                            borderColor = AgedBrass,
                                            textColor = ObsidianBase,
                                            backgroundColor = AgedBrass
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.citizen_auto_fill),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WarmBrassMuted
                                )
                            }
                            Text(
                                text = state.citizenCount.toString().padStart(2, '0'),
                                style = MonoCountStyle,
                                color = AgedBrass,
                                modifier = Modifier
                                    .padding(horizontal = 12.dp)
                                    .testTag("citizen_count_text")
                            )
                        }
                    }
                }

                // House Rules Footnote Card
                item(key = "house_rules_note", contentType = "house_rules") {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = SootSurface,
                        border = BorderStroke(1.dp, AgedBrassDeep),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "CASE RULES SUMMARY",
                                style = MaterialTheme.typography.labelSmall,
                                color = AgedBrass
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "• Symmetric scaling: 5–7 active (1 Mafia / 1 Doc), 8–11 (2 Mafia / 2 Docs), 12+ (3 Mafia / 3 Docs); Civilians always hold a majority.\n• Independent night turns: 2+ Mafia hits on one target trigger an Overkill that punctures Doctor protection.\n• Doctors may self-save, but never two nights in a row. Silent table mode: haptic feedback only.",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmBrassMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RosterMathStrip(
    totalPlayers: Int,
    activePlayers: Int,
    isFixedNarrator: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TelemetryBox(
            label = "ROSTER",
            value = totalPlayers.toString().padStart(2, '0'),
            caption = "ENTERED",
            borderColor = AgedBrassDeep,
            valueColor = ParchmentCream,
            modifier = Modifier.weight(1f)
        )
        TelemetryBox(
            label = "NARRATOR",
            value = if (totalPlayers > 0) "01" else "00",
            caption = if (isFixedNarrator) "FIXED" else "RANDOM",
            borderColor = AgedBrass,
            valueColor = AgedBrass,
            modifier = Modifier.weight(1f)
        )
        TelemetryBox(
            label = "ACTIVE",
            value = activePlayers.toString().padStart(2, '0'),
            caption = "ROLE CARDS",
            borderColor = AgedBrassDeep,
            valueColor = if (activePlayers >= 3) ParchmentCream else OxbloodText,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun TelemetryBox(
    label: String,
    value: String,
    caption: String,
    borderColor: Color,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = SootSurface,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = WarmBrassMuted
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MonoCountStyle,
                color = valueColor
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = caption,
                style = MaterialTheme.typography.labelSmall,
                color = AgedBrass
            )
        }
    }
}

@Composable
private fun SectionHeading(
    index: String,
    title: String,
    trailingTag: String
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = index,
                    style = MaterialTheme.typography.labelMedium,
                    color = OxbloodText
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = AgedBrass
                )
            }
            Text(
                text = trailingTag,
                style = MaterialTheme.typography.labelSmall,
                color = WarmBrassMuted
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        HorizontalDivider(thickness = 1.dp, color = AgedBrassDeep)
    }
}

@Composable
private fun RecommendSetupButton(
    enabled: Boolean,
    activePlayerCount: Int,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.985f else 1f,
        animationSpec = spring(stiffness = 600f, dampingRatio = 0.8f),
        label = "recommend_button_scale"
    )

    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onClick()
        },
        enabled = enabled,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(4.dp),
        color = if (enabled) AgedBrassWash else SootSurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (enabled) AgedBrass else AgedBrassDeep.copy(alpha = 0.5f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .graphicsLayer {
                val scale = scaleState.value
                scaleX = scale
                scaleY = scale
            }
            .testTag("recommend_best_setup_button")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "✨ Recommend Best Setup",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (enabled) AgedBrass else DimmedInk
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (enabled) {
                        "Auto-balance roles for $activePlayerCount active players"
                    } else {
                        "Add at least 4 players to enable balanced presets"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (enabled) WarmBrassMuted else DimmedInk
                )
            }
            if (enabled) {
                StampBadge(
                    text = "AUTO-FILL",
                    borderColor = AgedBrass,
                    textColor = AgedBrass,
                    backgroundColor = ObsidianBase
                )
            }
        }
    }
}

@Composable
private fun RoleStepperRow(
    role: Role,
    count: Int,
    isRecommendedHighlight: Boolean,
    canIncrement: Boolean,
    canDecrement: Boolean,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = if (isRecommendedHighlight) AgedBrassWash else SootSurface,
        border = BorderStroke(
            width = if (isRecommendedHighlight) 1.5.dp else 1.dp,
            color = when {
                isRecommendedHighlight -> AgedBrass
                count > 0 -> AgedBrass.copy(alpha = 0.7f)
                else -> AgedBrassDeep
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RoleEmblem(
                role = role,
                modifier = Modifier.size(34.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = role.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = ParchmentCream
                    )
                    TeamBadge(team = role.team)
                    if (isRecommendedHighlight) {
                        StampBadge(
                            text = "PRESET",
                            borderColor = AgedBrass,
                            textColor = ObsidianBase,
                            backgroundColor = AgedBrass
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = role.shortObjective,
                    style = MaterialTheme.typography.bodySmall,
                    color = WarmBrassMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.border(
                    width = 1.dp,
                    color = if (isRecommendedHighlight) AgedBrass else AgedBrassDeep,
                    shape = RoundedCornerShape(4.dp)
                )
            ) {
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onDecrement()
                    },
                    enabled = canDecrement,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("decrement_${role.name.lowercase()}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Remove,
                        contentDescription = "Decrease ${role.title}",
                        tint = if (canDecrement) ParchmentCream else DimmedInk
                    )
                }
                Text(
                    text = count.toString(),
                    style = MonoCountStyle,
                    color = if (count > 0) AgedBrass else DimmedInk,
                    modifier = Modifier
                        .widthIn(min = 26.dp)
                        .padding(horizontal = 4.dp)
                        .testTag("count_${role.name.lowercase()}")
                )
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onIncrement()
                    },
                    enabled = canIncrement,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("increment_${role.name.lowercase()}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = "Increase ${role.title}",
                        tint = if (canIncrement) AgedBrass else DimmedInk
                    )
                }
            }
        }
    }
}
