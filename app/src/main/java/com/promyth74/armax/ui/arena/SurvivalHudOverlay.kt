package com.promyth74.armax.ui.arena

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Healing
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.promyth74.armax.core.theme.TacticalAmber
import com.promyth74.armax.core.theme.TacticalBlueTeam
import com.promyth74.armax.core.theme.TacticalBorder
import com.promyth74.armax.core.theme.TacticalCrimson
import com.promyth74.armax.core.theme.TacticalCyan
import com.promyth74.armax.core.theme.TacticalGreen
import com.promyth74.armax.core.theme.TacticalInk
import com.promyth74.armax.core.theme.TacticalMuted
import com.promyth74.armax.core.theme.TacticalSurface
import com.promyth74.armax.core.theme.TacticalSurfaceGlass
import com.promyth74.armax.core.ui.TacticalActionButton
import com.promyth74.armax.core.ui.TacticalBevelCard
import com.promyth74.armax.core.ui.TacticalStatusPill
import com.promyth74.armax.game.HealingItem
import com.promyth74.armax.game.LootDrop
import com.promyth74.armax.game.MatchState
import com.promyth74.armax.game.PlayerLifeState
import com.promyth74.armax.game.SurvivalState
import com.promyth74.armax.game.SurvivalSystem

/**
 * Full-screen canvas VFX for:
 * - Battle Royale Blue-Zone distortion edge vignette
 * - Circular healing cast progress ring around the crosshair
 * - DBNO red bleed-out pulse border
 */
@Composable
fun SurvivalScreenVfx(
    matchState: MatchState,
    pulsePhase: Float, // [0..1]
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height / 2f

        // 1. Blue-Zone distortion edge vignette when outside safe zone
        if (matchState.mode == com.promyth74.armax.data.GameMode.BR &&
            matchState.safeZone.isOutsideSafeZone
        ) {
            val alpha = 0.28f + 0.20f * pulsePhase
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Transparent,
                        TacticalBlueTeam.copy(alpha = alpha * 0.65f),
                        Color(0xFF0088FF).copy(alpha = alpha),
                    ),
                    center = Offset(cx, cy),
                    radius = size.maxDimension * 0.62f,
                ),
            )
        }

        // 2. DBNO red pulse vignette
        if (matchState.survival.lifeState == PlayerLifeState.KNOCKED_DBNO) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Transparent,
                        TacticalCrimson.copy(alpha = 0.35f + 0.32f * pulsePhase),
                    ),
                    center = Offset(cx, cy),
                    radius = size.maxDimension * 0.58f,
                ),
            )
        }

        // 3. Circular Healing Cast progress ring right around center crosshair
        matchState.survival.activeCast?.let { cast ->
            val ringDiameter = 148f
            val topLeft = Offset(cx - ringDiameter / 2f, cy - ringDiameter / 2f)
            val ringColor = when (cast.item) {
                HealingItem.MEDKIT -> TacticalGreen
                HealingItem.BANDAGE -> TacticalCyan
                HealingItem.ENERGY_DRINK -> TacticalAmber
            }
            drawArc(
                color = TacticalSurface.copy(alpha = 0.7f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = Size(ringDiameter, ringDiameter),
                style = Stroke(width = 10f),
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = 360f * cast.progress,
                useCenter = false,
                topLeft = topLeft,
                size = Size(ringDiameter, ringDiameter),
                style = Stroke(width = 10f, cap = StrokeCap.Round),
            )
        }
    }
}

/**
 * Compact Healing Wheel row: Medkit (6s), Bandage (3s), Energy Drink (3.5s) + live counts & boost bar.
 */
@Composable
fun HealingWheelBar(
    survival: SurvivalState,
    onSelectHeal: (HealingItem) -> Unit,
    onCancelHeal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HealingItem.entries.forEach { item ->
            val count = survival.countFor(item)
            val isCasting = survival.activeCast?.item == item
            val accent = when (item) {
                HealingItem.MEDKIT -> TacticalGreen
                HealingItem.BANDAGE -> TacticalCyan
                HealingItem.ENERGY_DRINK -> TacticalAmber
            }
            val icon = when (item) {
                HealingItem.MEDKIT -> Icons.Rounded.MedicalServices
                HealingItem.BANDAGE -> Icons.Rounded.Healing
                HealingItem.ENERGY_DRINK -> Icons.Rounded.Bolt
            }

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clickable(enabled = count > 0 || isCasting) {
                        if (isCasting) onCancelHeal() else onSelectHeal(item)
                    },
                color = if (isCasting) accent.copy(alpha = 0.25f) else TacticalSurfaceGlass,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(
                    width = if (isCasting) 1.5.dp else 1.dp,
                    color = if (isCasting) accent else if (count > 0) accent.copy(alpha = 0.55f) else TacticalBorder,
                ),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = item.label,
                        tint = if (count > 0 || isCasting) accent else TacticalMuted,
                        modifier = Modifier.size(16.dp),
                    )
                    Column {
                        Text(
                            text = if (isCasting) "${String.format("%.1f", survival.activeCast?.remainingSec ?: 0f)}s" else item.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isCasting) accent else TacticalInk,
                            maxLines = 1,
                        )
                        Text(
                            text = "×$count",
                            style = MaterialTheme.typography.labelSmall,
                            color = TacticalMuted,
                        )
                    }
                }
            }
        }
    }
}

/**
 * DBNO Bleed-out / SOS Beacon banner with 5s Hold Revive and Recall Beacon actions.
 */
@Composable
fun DbnoAndRecallBanner(
    survival: SurvivalState,
    onHoldReviveTick: () -> Unit,
    onReleaseRevive: () -> Unit,
    onUseRecallBeacon: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (survival.lifeState) {
        PlayerLifeState.KNOCKED_DBNO -> {
            TacticalBevelCard(
                accentColor = TacticalCrimson,
                highlighted = true,
                modifier = modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = "SOS",
                            tint = TacticalCrimson,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "KNOCKED · SOS BEACON · ${survival.bleedOutRemainingSec.toInt()}s",
                            style = MaterialTheme.typography.titleMedium,
                            color = TacticalCrimson,
                        )
                    }
                    Surface(
                        color = TacticalGreen.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.5.dp, TacticalGreen),
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onPress = {
                                        onHoldReviveTick()
                                        tryAwaitRelease()
                                        onReleaseRevive()
                                    },
                                )
                            },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalHospital,
                                contentDescription = "Revive",
                                tint = TacticalGreen,
                                modifier = Modifier.size(18.dp),
                            )
                            val pct = ((survival.reviveHoldSec / SurvivalSystem.REVIVE_HOLD_SEC) * 100).toInt()
                            Text(
                                text = "  HOLD TO REVIVE (5s) · $pct%",
                                style = MaterialTheme.typography.labelLarge,
                                color = TacticalGreen,
                            )
                        }
                    }
                }
            }
        }
        PlayerLifeState.ELIMINATED -> {
            if (survival.recallTimerSec > 0f) {
                TacticalStatusPill(
                    text = "RECALLING IN ${survival.recallTimerSec.toInt()}s...",
                    accentColor = TacticalAmber,
                    modifier = modifier,
                )
            } else if (survival.recallBeacons > 0) {
                TacticalActionButton(
                    label = "USE RECALL BEACON (×${survival.recallBeacons})",
                    onClick = onUseRecallBeacon,
                    accentColor = TacticalAmber,
                    filled = true,
                    modifier = modifier.fillMaxWidth(),
                )
            }
        }
        PlayerLifeState.ALIVE -> Unit
    }
}

@Composable
fun LootPickupBanner(
    loot: LootDrop,
    onCollect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TacticalActionButton(
        label = "${if (loot.isAirdrop) "AIRDROP" else "LOOT"}: ${loot.type.label} [TAKE]",
        onClick = onCollect,
        accentColor = if (loot.isAirdrop) TacticalAmber else TacticalGreen,
        filled = false,
        modifier = modifier.fillMaxWidth(),
    )
}
