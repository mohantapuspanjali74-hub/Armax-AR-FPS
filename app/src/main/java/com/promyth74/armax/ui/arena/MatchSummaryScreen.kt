package com.promyth74.armax.ui.arena

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.promyth74.armax.core.theme.TacticalAmber
import com.promyth74.armax.core.theme.TacticalBg
import com.promyth74.armax.core.theme.TacticalBlueTeam
import com.promyth74.armax.core.theme.TacticalBorder
import com.promyth74.armax.core.theme.TacticalCrimson
import com.promyth74.armax.core.theme.TacticalCyan
import com.promyth74.armax.core.theme.TacticalInk
import com.promyth74.armax.core.theme.TacticalMuted
import com.promyth74.armax.core.ui.TacticalActionButton
import com.promyth74.armax.core.ui.TacticalBevelCard
import com.promyth74.armax.core.ui.TacticalStatusPill
import com.promyth74.armax.data.GameMode
import com.promyth74.armax.game.MatchSummary

/**
 * Esports end-of-match summary screen displaying Kills, Headshots, Accuracy, Damage,
 * mode-specific standings (Booyah #1, Red vs Blue, Wave reached), and instant Replay.
 */
@Composable
fun MatchSummaryScreen(
    summary: MatchSummary,
    onReplay: () -> Unit,
    onExitToLobby: () -> Unit,
) {
    val accent = if (summary.isVictory) TacticalAmber else TacticalCrimson

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TacticalBg.copy(alpha = 0.94f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        TacticalBevelCard(
            accentColor = accent,
            highlighted = true,
            cutPx = 26f,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = summary.headline,
                    tint = accent,
                    modifier = Modifier.height(52.dp),
                )
                TacticalStatusPill(
                    text = "${summary.mode.title.uppercase()} · ${summary.customRule.label}",
                    accentColor = TacticalCyan,
                )
                Text(
                    text = summary.headline,
                    style = MaterialTheme.typography.displaySmall,
                    color = accent,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center,
                )

                // Mode-specific highlight
                when (summary.mode) {
                    GameMode.TDM -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Text("RED ${summary.redScore}", style = MaterialTheme.typography.titleLarge, color = TacticalCrimson)
                            Text("VS", style = MaterialTheme.typography.labelMedium, color = TacticalMuted)
                            Text("BLUE ${summary.blueScore}", style = MaterialTheme.typography.titleLarge, color = TacticalBlueTeam)
                        }
                    }
                    GameMode.BR -> {
                        Text(
                            "RANK #${summary.placement} / ${summary.totalPlayers}",
                            style = MaterialTheme.typography.titleMedium,
                            color = TacticalInk,
                        )
                    }
                    GameMode.SOLO -> {
                        Text(
                            "WAVES CLEARED: ${summary.wavesCleared}",
                            style = MaterialTheme.typography.titleMedium,
                            color = TacticalInk,
                        )
                    }
                    GameMode.FFA -> {
                        Text(
                            "MATCH TIME: ${summary.durationSec.toInt()}s",
                            style = MaterialTheme.typography.titleMedium,
                            color = TacticalInk,
                        )
                    }
                }

                HorizontalDivider(color = TacticalBorder)

                // KPI Grid: Kills, Headshots, Accuracy, Damage
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    SummaryStat("KILLS", "${summary.kills}", TacticalAmber)
                    SummaryStat("HEADSHOTS", "${summary.headshots}", TacticalCrimson)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    SummaryStat("ACCURACY", "${summary.accuracyPercent}%", TacticalCyan)
                    SummaryStat("DAMAGE", "${summary.damageDealt}", TacticalInk)
                }

                Spacer(modifier = Modifier.height(6.dp))

                TacticalActionButton(
                    label = "PLAY AGAIN",
                    onClick = onReplay,
                    icon = Icons.Rounded.Replay,
                    accentColor = TacticalAmber,
                    filled = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                TacticalActionButton(
                    label = "RETURN TO LOBBY",
                    onClick = onExitToLobby,
                    icon = Icons.Rounded.Home,
                    accentColor = TacticalCyan,
                    filled = false,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun SummaryStat(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, style = MaterialTheme.typography.headlineMedium, color = color)
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TacticalMuted)
    }
}
