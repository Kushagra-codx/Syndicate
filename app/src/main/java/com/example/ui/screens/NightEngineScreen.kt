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
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.engine.SyndicateGameEngine
import com.example.model.ActivePlayer
import com.example.model.NightStep
import com.example.model.Role
import com.example.model.SyndicateUiState
import com.example.model.Team
import com.example.ui.components.DossierPrimaryButton
import com.example.ui.components.DossierTopBar
import com.example.ui.components.RoleEmblem
import com.example.ui.components.SpokenScriptCard
import com.example.ui.components.StampBadge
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
import com.example.ui.theme.VerdigrisBorder
import com.example.ui.theme.VerdigrisInk
import com.example.ui.theme.VerdigrisWash
import com.example.ui.theme.WarmBrassMuted

@Composable
fun NightEngineScreen(
    state: SyndicateUiState,
    onAdvanceFromNightfall: () -> Unit,
    onSelectMafiaTarget: (String) -> Unit,
    onConfirmMafiaStep: () -> Unit,
    onSelectDoctorTarget: (String) -> Unit,
    onConfirmDoctorStep: () -> Unit,
    onSelectDetectiveTarget: (String) -> Unit,
    onConfirmDetectiveStep: () -> Unit,
    onSetVigilanteFires: (Boolean) -> Unit,
    onSelectVigilanteTarget: (String) -> Unit,
    onConfirmVigilanteStep: () -> Unit,
    onProceedToMorning: () -> Unit,
    onOpenRoleGuide: () -> Unit,
    onOpenGodModePeek: () -> Unit,
    onRequestExitCase: () -> Unit
) {
    val night = state.nightState
    val livingPlayers = remember(state.activePlayers) { state.livingPlayers }
    val eliminatedPlayers = remember(state.activePlayers) { state.activePlayers.filterNot { it.isAlive } }
    val mafiaTargets = remember(state.activePlayers) { SyndicateGameEngine.eligibleMafiaTargets(state.activePlayers) }
    val doctorTargets = remember(state.activePlayers) { SyndicateGameEngine.eligibleDoctorTargets(state.activePlayers) }
    val detectiveTargets = remember(state.activePlayers) { SyndicateGameEngine.eligibleDetectiveTargets(state.activePlayers) }
    val vigilanteTargets = remember(state.activePlayers) { SyndicateGameEngine.eligibleVigilanteTargets(state.activePlayers) }

    val (bottomLabel, bottomEnabled, bottomTag, bottomAction) = when (night.step) {
        NightStep.NIGHTFALL -> Quadruple(
            "Wake Mafia",
            true,
            "nightfall_continue_button",
            onAdvanceFromNightfall
        )
        NightStep.MAFIA_WAKE -> Quadruple(
            "Confirm Mafia Target",
            night.mafiaTargetId != null || mafiaTargets.isEmpty(),
            "confirm_mafia_target_button",
            onConfirmMafiaStep
        )
        NightStep.DOCTOR_WAKE -> Quadruple(
            "Confirm Doctor Save",
            night.doctorSaveId != null || doctorTargets.isEmpty(),
            "confirm_doctor_save_button",
            onConfirmDoctorStep
        )
        NightStep.DETECTIVE_WAKE -> Quadruple(
            "Confirm Investigation",
            night.detectiveInvestigatedId != null || detectiveTargets.isEmpty(),
            "confirm_detective_button",
            onConfirmDetectiveStep
        )
        NightStep.VIGILANTE_WAKE -> Quadruple(
            if (night.vigilanteFiresTonight) "Confirm Shot & Resolve Night" else "Hold Fire & Resolve Night",
            !night.vigilanteFiresTonight || night.vigilanteTargetId != null,
            "confirm_vigilante_button",
            onConfirmVigilanteStep
        )
        NightStep.RESOLUTION -> Quadruple(
            "Proceed to Morning Report",
            true,
            "proceed_to_morning_button",
            onProceedToMorning
        )
    }

    val isCrimsonPrimary = night.step == NightStep.MAFIA_WAKE ||
        (night.step == NightStep.VIGILANTE_WAKE && night.vigilanteFiresTonight)

    Scaffold(
        containerColor = ObsidianBase,
        topBar = {
            DossierTopBar(
                title = "Night ${night.nightNumber}",
                subtitle = "NARRATOR ENGINE · ${livingPlayers.size} LIVING SUSPECTS",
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
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .align(Alignment.CenterHorizontally)
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        DossierPrimaryButton(
                            text = bottomLabel,
                            onClick = bottomAction,
                            enabled = bottomEnabled,
                            containerColor = if (isCrimsonPrimary) OxbloodCrimson else AgedBrass,
                            contentColor = if (isCrimsonPrimary) ParchmentCream else ObsidianBase,
                            borderColor = AgedBrass,
                            modifier = Modifier.testTag(bottomTag)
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
                when (night.step) {
                    NightStep.NIGHTFALL -> {
                        item(key = "script_nightfall") {
                            SpokenScriptCard(
                                script = "Narrator says: 'Night falls over the city. Everyone close your eyes and go to sleep.'",
                                stepLabel = "STEP 01 · NIGHTFALL",
                                accentColor = AgedBrass
                            )
                        }
                        item(key = "nightfall_schedule") {
                            NightScheduleBriefing(
                                activePlayers = state.activePlayers,
                                vigilanteBulletUsed = state.vigilanteBulletUsed
                            )
                        }
                    }

                    NightStep.MAFIA_WAKE -> {
                        item(key = "script_mafia") {
                            SpokenScriptCard(
                                script = "Narrator says: 'Mafia, open your eyes silently and point to your target.'",
                                stepLabel = "STEP 02 · MAFIA WAKE-UP",
                                accentColor = OxbloodText
                            )
                        }
                        item(key = "mafia_roster_hint") {
                            val livingMafiaNames = state.livingPlayers
                                .filter { it.role.team == Team.MAFIA }
                                .joinToString(", ") { "${it.name} (${it.role.title})" }
                            NarratorCueBanner(
                                label = "LIVING SYNDICATE (EYES ONLY)",
                                detail = livingMafiaNames,
                                accentColor = OxbloodText
                            )
                        }
                        items(mafiaTargets, key = { it.id }, contentType = { "night_target_row" }) { player ->
                            TargetSelectionRow(
                                player = player,
                                selected = night.mafiaTargetId == player.id,
                                selectedColor = OxbloodText,
                                selectedFill = OxbloodWash,
                                selectedStamp = "TARGET",
                                onClick = { onSelectMafiaTarget(player.id) },
                                testTag = "mafia_target_${player.id}"
                            )
                        }
                        if (eliminatedPlayers.isNotEmpty()) {
                            item(key = "eliminated_section_mafia") {
                                DimmedEliminatedRoster(eliminatedPlayers)
                            }
                        }
                    }

                    NightStep.DOCTOR_WAKE -> {
                        item(key = "script_doctor") {
                            SpokenScriptCard(
                                script = "Narrator says: 'Mafia sleep. Doctor, open your eyes and point to who you want to save.'",
                                stepLabel = "STEP 03 · DOCTOR WAKE-UP",
                                accentColor = AgedBrass
                            )
                        }
                        item(key = "doctor_rule_banner") {
                            val livingDoctors = state.livingPlayers.filter { it.role == Role.DOCTOR }
                            val doctorNames = livingDoctors.joinToString(", ") { it.name }
                            NarratorCueBanner(
                                label = "DOCTOR: ${doctorNames.uppercase()}",
                                detail = "Self-save is prohibited (Doctor excluded below). Repeat saves on other living players are allowed.",
                                accentColor = AgedBrass
                            )
                        }
                        items(doctorTargets, key = { it.id }, contentType = { "night_target_row" }) { player ->
                            TargetSelectionRow(
                                player = player,
                                selected = night.doctorSaveId == player.id,
                                selectedColor = VerdigrisInk,
                                selectedFill = VerdigrisWash,
                                selectedStamp = "PROTECTED",
                                onClick = { onSelectDoctorTarget(player.id) },
                                testTag = "doctor_target_${player.id}"
                            )
                        }
                        if (eliminatedPlayers.isNotEmpty()) {
                            item(key = "eliminated_section_doctor") {
                                DimmedEliminatedRoster(eliminatedPlayers)
                            }
                        }
                    }

                    NightStep.DETECTIVE_WAKE -> {
                        item(key = "script_detective") {
                            SpokenScriptCard(
                                script = "Narrator says: 'Doctor sleep. Detective, open your eyes and point to someone to investigate.'",
                                stepLabel = "STEP 04 · DETECTIVE CHECK",
                                accentColor = AgedBrass
                            )
                        }
                        val investigated = state.activePlayers.firstOrNull {
                            it.id == night.detectiveInvestigatedId
                        }
                        if (investigated != null) {
                            item(key = "detective_result_banner") {
                                DetectiveResultBanner(target = investigated)
                            }
                        }
                        items(detectiveTargets, key = { it.id }, contentType = { "night_target_row" }) { player ->
                            TargetSelectionRow(
                                player = player,
                                selected = night.detectiveInvestigatedId == player.id,
                                selectedColor = AgedBrass,
                                selectedFill = AgedBrassWash,
                                selectedStamp = "INSPECTED",
                                onClick = { onSelectDetectiveTarget(player.id) },
                                testTag = "detective_target_${player.id}"
                            )
                        }
                        if (eliminatedPlayers.isNotEmpty()) {
                            item(key = "eliminated_section_detective") {
                                DimmedEliminatedRoster(eliminatedPlayers)
                            }
                        }
                    }

                    NightStep.VIGILANTE_WAKE -> {
                        item(key = "script_vigilante") {
                            SpokenScriptCard(
                                script = "Narrator says: 'Detective sleep. Vigilante, open your eyes silently. Signal if you choose to use your single bullet tonight.'",
                                stepLabel = "STEP 05 · VIGILANTE SHOT",
                                accentColor = OxbloodText
                            )
                        }
                        item(key = "vigilante_toggle_card") {
                            val vigilanteNames = state.livingPlayers
                                .filter { it.role == Role.VIGILANTE }
                                .joinToString(", ") { it.name }
                            val haptic = LocalHapticFeedback.current
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = SootSurface,
                                border = BorderStroke(
                                    1.dp,
                                    if (night.vigilanteFiresTonight) OxbloodBorder else AgedBrassDeep
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RoleEmblem(
                                        role = Role.VIGILANTE,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Vigilante fires tonight?",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = ParchmentCream
                                        )
                                        Text(
                                            text = "$vigilanteNames · 1 bullet remaining for entire game",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = WarmBrassMuted
                                        )
                                    }
                                    Switch(
                                        checked = night.vigilanteFiresTonight,
                                        onCheckedChange = { checked ->
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSetVigilanteFires(checked)
                                        },
                                        modifier = Modifier.testTag("vigilante_fire_switch"),
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = ParchmentCream,
                                            checkedTrackColor = OxbloodCrimson,
                                            checkedBorderColor = AgedBrass,
                                            uncheckedThumbColor = WarmBrassMuted,
                                            uncheckedTrackColor = RecessedCharcoal,
                                            uncheckedBorderColor = AgedBrassDeep
                                        )
                                    )
                                }
                            }
                        }

                        if (night.vigilanteFiresTonight) {
                            items(vigilanteTargets, key = { it.id }, contentType = { "night_target_row" }) { player ->
                                TargetSelectionRow(
                                    player = player,
                                    selected = night.vigilanteTargetId == player.id,
                                    selectedColor = OxbloodText,
                                    selectedFill = OxbloodWash,
                                    selectedStamp = "SHOT",
                                    onClick = { onSelectVigilanteTarget(player.id) },
                                    testTag = "vigilante_target_${player.id}"
                                )
                            }
                            if (eliminatedPlayers.isNotEmpty()) {
                                item(key = "eliminated_section_vigilante") {
                                    DimmedEliminatedRoster(eliminatedPlayers)
                                }
                            }
                        } else {
                            item(key = "vigilante_hold_note") {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = DarkLinen,
                                    border = BorderStroke(1.dp, AgedBrassDeep),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Vigilante holds fire tonight. Their single bullet remains available for future nights.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = WarmBrassMuted,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                            }
                        }
                    }

                    NightStep.RESOLUTION -> {
                        val summary = night.resolutionSummary
                        item(key = "resolution_header") {
                            SpokenScriptCard(
                                script = "Narrator says: 'Everyone keep your eyes closed for a moment while night events settle.'",
                                stepLabel = "STEP 06 · NIGHT RESOLUTION",
                                accentColor = AgedBrass
                            )
                        }
                        item(key = "resolution_dossier") {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = SootSurface,
                                border = BorderStroke(1.dp, AgedBrass),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = "NIGHT ${night.nightNumber} CASE LOG (NARRATOR ONLY)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AgedBrass
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    if (summary == null || summary.eliminatedNames.isEmpty()) {
                                        Text(
                                            text = "No one was eliminated.",
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = VerdigrisInk
                                        )
                                        if (summary?.savedByDoctor == true) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "The Doctor successfully protected the targeted player tonight.",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = WarmBrassMuted
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = "Eliminated Tonight:",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = WarmBrassMuted
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        summary.eliminatedNames.forEach { name ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = name,
                                                    style = MaterialTheme.typography.headlineSmall,
                                                    color = OxbloodText
                                                )
                                                StampBadge(
                                                    text = "ELIMINATED",
                                                    borderColor = OxbloodBorder,
                                                    textColor = OxbloodText,
                                                    backgroundColor = OxbloodWash
                                                )
                                            }
                                        }
                                        if (summary.savedByDoctor) {
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = "Note: One other attack was blocked by the Doctor.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = VerdigrisInk
                                            )
                                        }
                                    }
                                    if (summary?.vigilanteFiredThisNight == true) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        HorizontalDivider(thickness = 1.dp, color = AgedBrassDeep)
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = "VIGILANTE BULLET EXPENDED — Vigilante step will be skipped on future nights.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = WarmBrassMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DimmedEliminatedRoster(eliminatedPlayers: List<ActivePlayer>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "ELIMINATED (AUTOMATICALLY EXCLUDED)",
            style = MaterialTheme.typography.labelSmall,
            color = DimmedInk
        )
        eliminatedPlayers.forEach { player ->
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
                        text = player.name,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            textDecoration = TextDecoration.LineThrough
                        ),
                        color = DimmedInk
                    )
                    Text(
                        text = "OUT ${player.eliminationRecord ?: ""}".trim().uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = OxbloodBorder
                    )
                }
            }
        }
    }
}

@Composable
private fun NightScheduleBriefing(
    activePlayers: List<ActivePlayer>,
    vigilanteBulletUsed: Boolean
) {
    val hasDoctor = SyndicateGameEngine.hasLivingDoctor(activePlayers)
    val hasDetective = SyndicateGameEngine.hasLivingDetective(activePlayers)
    val hasVigilante = SyndicateGameEngine.hasActiveVigilante(activePlayers, vigilanteBulletUsed)

    Surface(
        shape = RoundedCornerShape(4.dp),
        color = SootSurface,
        border = BorderStroke(1.dp, AgedBrassDeep),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "TONIGHT'S WAKE SEQUENCE (AUTO-SKIPPING ELIMINATED ROLES)",
                style = MaterialTheme.typography.labelSmall,
                color = AgedBrass
            )
            Spacer(modifier = Modifier.height(10.dp))
            ScheduleItem("01", "Mafia & Godfather", true, "Active")
            ScheduleItem("02", "Doctor", hasDoctor, if (hasDoctor) "Active" else "Skipped (Eliminated / Not in Play)")
            ScheduleItem("03", "Detective", hasDetective, if (hasDetective) "Active" else "Skipped (Eliminated / Not in Play)")
            ScheduleItem(
                "04",
                "Vigilante",
                hasVigilante,
                when {
                    hasVigilante -> "Active (1 Bullet Left)"
                    vigilanteBulletUsed -> "Skipped (Bullet Already Used)"
                    else -> "Skipped (Eliminated / Not in Play)"
                }
            )
        }
    }
}

@Composable
private fun ScheduleItem(index: String, title: String, active: Boolean, status: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = index,
            style = MaterialTheme.typography.labelMedium,
            color = if (active) AgedBrass else DimmedInk,
            modifier = Modifier.width(28.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = if (active) ParchmentCream else DimmedInk,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = status,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) WarmBrassMuted else DimmedInk
        )
    }
}

@Composable
private fun NarratorCueBanner(
    label: String,
    detail: String,
    accentColor: Color
) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = DarkLinen,
        border = BorderStroke(1.dp, AgedBrassDeep),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = accentColor
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = ParchmentCream
            )
        }
    }
}

@Composable
private fun DetectiveResultBanner(target: ActivePlayer) {
    val isMafiaResult = SyndicateGameEngine.registersAsMafia(target)
    val borderColor = if (isMafiaResult) OxbloodCrimson else VerdigrisBorder
    val bgColor = if (isMafiaResult) OxbloodWash else VerdigrisWash
    val textColor = if (isMafiaResult) OxbloodText else VerdigrisInk

    Surface(
        shape = RoundedCornerShape(4.dp),
        color = bgColor,
        border = BorderStroke(1.5.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("detective_result_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isMafiaResult) Icons.Outlined.ThumbDown else Icons.Outlined.ThumbUp,
                contentDescription = if (isMafiaResult) "Mafia result thumbs down" else "Innocent result thumbs up",
                tint = textColor,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isMafiaResult) {
                        "${target.name} is MAFIA"
                    } else {
                        "${target.name} is INNOCENT"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    color = textColor
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isMafiaResult) {
                        "Give the Detective a silent THUMBS DOWN signal."
                    } else {
                        "Give the Detective a silent THUMBS UP signal."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = ParchmentCream
                )
                if (target.role == Role.GODFATHER) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "NARRATOR NOTE: ${target.name} is the Godfather and registers as Innocent.",
                        style = MaterialTheme.typography.labelSmall,
                        color = AgedBrass
                    )
                }
            }
        }
    }
}

@Composable
private fun TargetSelectionRow(
    player: ActivePlayer,
    selected: Boolean,
    selectedColor: Color,
    selectedFill: Color,
    selectedStamp: String,
    onClick: () -> Unit,
    testTag: String
) {
    val haptic = LocalHapticFeedback.current
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = if (selected) selectedFill else SootSurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) selectedColor else AgedBrassDeep
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (selected) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                contentDescription = if (selected) "Selected" else "Not selected",
                tint = if (selected) selectedColor else WarmBrassMuted,
                modifier = Modifier.size(22.dp)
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
                    color = WarmBrassMuted
                )
            }
            if (selected) {
                StampBadge(
                    text = selectedStamp,
                    borderColor = selectedColor,
                    textColor = selectedColor,
                    backgroundColor = ObsidianBase
                )
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)
