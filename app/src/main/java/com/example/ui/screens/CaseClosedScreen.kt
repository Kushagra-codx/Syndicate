package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ActivePlayer
import com.example.model.WinningFaction
import com.example.ui.components.DossierPrimaryButton
import com.example.ui.components.DossierTopBar
import com.example.ui.components.RoleEmblem
import com.example.ui.components.StampBadge
import com.example.ui.components.TeamBadge
import com.example.ui.theme.AgedBrass
import com.example.ui.theme.AgedBrassDeep
import com.example.ui.theme.AgedBrassWash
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
fun CaseClosedScreen(
    caseNumber: Int,
    winner: WinningFaction,
    closingReason: String,
    narratorName: String,
    players: List<ActivePlayer>,
    onPlayAgainSameRoster: () -> Unit,
    onOpenRoleGuide: () -> Unit
) {
    val (accentColor, borderColor, bgColor) = when (winner) {
        WinningFaction.MAFIA -> Triple(OxbloodText, OxbloodCrimson, OxbloodWash)
        WinningFaction.JESTER -> Triple(AgedBrass, AgedBrass, AgedBrassWash)
        WinningFaction.TOWN -> Triple(AgedBrass, VerdigrisBorder, VerdigrisWash)
    }

    Scaffold(
        containerColor = ObsidianBase,
        topBar = {
            DossierTopBar(
                title = stringResource(R.string.case_closed_title),
                subtitle = "CASE FILE NO. $caseNumber · FINAL VERDICT",
                onOpenRoleGuide = onOpenRoleGuide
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
                            text = stringResource(R.string.play_again_same_roster),
                            onClick = onPlayAgainSameRoster,
                            containerColor = OxbloodCrimson,
                            contentColor = ParchmentCream,
                            borderColor = AgedBrass,
                            modifier = Modifier.testTag("play_again_button")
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
                item(key = "verdict_banner") {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = bgColor,
                        border = BorderStroke(1.5.dp, borderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("winner_verdict_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            StampBadge(
                                text = "CASE CLOSED · ${winner.stamp}",
                                borderColor = accentColor,
                                textColor = accentColor,
                                backgroundColor = ObsidianBase
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = winner.headline,
                                style = MaterialTheme.typography.displayLarge,
                                color = accentColor,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = closingReason,
                                style = MaterialTheme.typography.bodyMedium,
                                color = ParchmentCream,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            HorizontalDivider(thickness = 1.dp, color = AgedBrassDeep)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "CASE NARRATED BY ${narratorName.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = WarmBrassMuted
                            )
                        }
                    }
                }

                item(key = "dossier_reveal_header") {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "FULL SUSPECT DOSSIER",
                        style = MaterialTheme.typography.labelMedium,
                        color = AgedBrass
                    )
                }

                items(players, key = { it.id }, contentType = { "case_closed_player_row" }) { player ->
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (player.isAlive) SootSurface else RecessedCharcoal,
                        border = BorderStroke(
                            1.dp,
                            if (player.isAlive) AgedBrassDeep else OxbloodBorder.copy(alpha = 0.55f)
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
                                role = player.role,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = player.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ParchmentCream
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = player.role.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = WarmBrassMuted
                                    )
                                    TeamBadge(team = player.role.team)
                                }
                            }
                            if (player.isAlive) {
                                StampBadge(
                                    text = "SURVIVED",
                                    borderColor = AgedBrass,
                                    textColor = AgedBrass,
                                    backgroundColor = AgedBrassWash
                                )
                            } else {
                                StampBadge(
                                    text = "OUT ${player.eliminationRecord ?: ""}".trim(),
                                    borderColor = OxbloodBorder,
                                    textColor = OxbloodText,
                                    backgroundColor = OxbloodWash
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
