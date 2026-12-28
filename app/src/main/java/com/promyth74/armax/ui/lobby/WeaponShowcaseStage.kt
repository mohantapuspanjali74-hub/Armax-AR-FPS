package com.promyth74.armax.ui.lobby

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.promyth74.armax.assets.ResolvedModel
import com.promyth74.armax.core.theme.TacticalAmber
import com.promyth74.armax.core.theme.TacticalBorder
import com.promyth74.armax.core.theme.TacticalCyan
import com.promyth74.armax.core.theme.TacticalGreen
import com.promyth74.armax.core.theme.TacticalInk
import com.promyth74.armax.core.theme.TacticalMuted
import com.promyth74.armax.core.theme.TacticalSurface
import com.promyth74.armax.core.ui.TacticalBevelCard
import com.promyth74.armax.core.ui.TacticalStatusPill
import com.promyth74.armax.ui.Fallback25DRenderer
import kotlin.math.cos
import kotlin.math.sin

data class WeaponStats(
    val damage: Float,
    val fireRate: Float,
    val range: Float,
    val mobility: Float,
)

private fun statsForWeapon(id: String): WeaponStats = when (id) {
    "pistol" -> WeaponStats(damage = 0.42f, fireRate = 0.58f, range = 0.40f, mobility = 0.96f)
    "rifle" -> WeaponStats(damage = 0.68f, fireRate = 0.78f, range = 0.74f, mobility = 0.70f)
    "shotgun" -> WeaponStats(damage = 0.96f, fireRate = 0.34f, range = 0.28f, mobility = 0.62f)
    "smg" -> WeaponStats(damage = 0.50f, fireRate = 0.94f, range = 0.48f, mobility = 0.88f)
    "sniper" -> WeaponStats(damage = 0.98f, fireRate = 0.24f, range = 0.98f, mobility = 0.50f)
    else -> WeaponStats(damage = 0.60f, fireRate = 0.60f, range = 0.60f, mobility = 0.70f)
}

/**
 * Interactive center lobby weapon showcase stage with drag-to-rotate 2.5D/3D preview.
 */
@Composable
fun WeaponShowcaseStage(
    weapons: List<ResolvedModel>,
    selectedWeapon: ResolvedModel,
    onSelectWeapon: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var yawDegrees by remember(selectedWeapon.entry.id) { mutableFloatStateOf(-12f) }
    val stats = remember(selectedWeapon.entry.id) { statsForWeapon(selectedWeapon.entry.id) }

    val transition = rememberInfiniteTransition(label = "stageHover")
    val hoverOffset by transition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "hover",
    )
    val radarPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "radar",
    )

    TacticalBevelCard(
        modifier = modifier.fillMaxWidth(),
        accentColor = TacticalCyan,
        highlighted = true,
        cutPx = 24f,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Stage top row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = selectedWeapon.entry.displayName.uppercase(),
                        style = MaterialTheme.typography.titleLarge,
                        color = TacticalInk,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RotateRight,
                            contentDescription = "Drag to rotate",
                            tint = TacticalCyan,
                            modifier = Modifier.height(14.dp),
                        )
                        Text(
                            text = "DRAG TO ROTATE · YAW ${yawDegrees.toInt()}°",
                            style = MaterialTheme.typography.labelSmall,
                            color = TacticalMuted,
                        )
                    }
                }
                TacticalStatusPill(
                    text = if (selectedWeapon.usingGlb3D) {
                        "GLB ${selectedWeapon.assetSizeBytes / 1024}KB"
                    } else {
                        "2.5D FALLBACK"
                    },
                    accentColor = if (selectedWeapon.usingGlb3D) TacticalGreen else TacticalAmber,
                )
            }

            // Interactive pedestal + rotatable gun preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .pointerInput(selectedWeapon.entry.id) {
                        detectHorizontalDragGestures { _, dragAmount ->
                            yawDegrees = ((yawDegrees + dragAmount * 0.55f + 180f) % 360f) - 180f
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                // Pedestal & rotating radar ticks
                Canvas(modifier = Modifier.fillMaxWidth().height(176.dp)) {
                    val cx = size.width / 2f
                    val pedY = size.height * 0.78f
                    val rx = size.width * 0.34f
                    val ry = 22.dp.toPx()

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                TacticalCyan.copy(alpha = 0.22f),
                                TacticalAmber.copy(alpha = 0.06f),
                                Color.Transparent,
                            ),
                            center = Offset(cx, size.height * 0.45f),
                            radius = size.width * 0.38f,
                        ),
                        radius = size.width * 0.38f,
                        center = Offset(cx, size.height * 0.45f),
                    )

                    drawOval(
                        color = TacticalCyan.copy(alpha = 0.55f),
                        topLeft = Offset(cx - rx, pedY - ry),
                        size = Size(rx * 2f, ry * 2f),
                        style = Stroke(width = 2.5f),
                    )
                    drawOval(
                        color = TacticalAmber.copy(alpha = 0.35f),
                        topLeft = Offset(cx - rx * 0.72f, pedY - ry * 0.72f),
                        size = Size(rx * 1.44f, ry * 1.44f),
                        style = Stroke(width = 1.5f),
                    )

                    // Orbiting tick marks on pedestal
                    for (i in 0 until 8) {
                        val angleRad = Math.toRadians((radarPhase + i * 45.0))
                        val tx = cx + cos(angleRad).toFloat() * rx
                        val ty = pedY + sin(angleRad).toFloat() * ry
                        drawCircle(
                            color = if (i % 2 == 0) TacticalAmber else TacticalCyan,
                            radius = 3f,
                            center = Offset(tx, ty),
                        )
                    }
                }

                // Weapon silhouette with real-time horizontal rotation
                Fallback25DRenderer(
                    spec = selectedWeapon.entry.fallback25D,
                    modifier = Modifier
                        .fillMaxWidth(0.78f)
                        .height(132.dp)
                        .graphicsLayer {
                            rotationY = yawDegrees
                            translationY = hoverOffset
                            cameraDistance = 12f * density
                        },
                )
            }

            // Compact stat bars
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StatBar("DMG", stats.damage, TacticalAmber, Modifier.weight(1f))
                StatBar("ROF", stats.fireRate, TacticalCyan, Modifier.weight(1f))
                StatBar("RNG", stats.range, TacticalCyan, Modifier.weight(1f))
                StatBar("MOB", stats.mobility, TacticalGreen, Modifier.weight(1f))
            }

            // Quick weapon picker strip
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(weapons, key = { it.entry.id }) { weapon ->
                    val active = weapon.entry.id == selectedWeapon.entry.id
                    Surface(
                        modifier = Modifier.clickable { onSelectWeapon(weapon.entry.id) },
                        color = if (active) TacticalCyan.copy(alpha = 0.18f) else TacticalSurface,
                        shape = RoundedCornerShape(6.dp),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (active) TacticalCyan else TacticalBorder,
                        ),
                    ) {
                        Text(
                            text = weapon.entry.displayName.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) TacticalCyan else TacticalMuted,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBar(
    label: String,
    value: Float,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = TacticalMuted)
            Text(
                text = "${(value * 100).toInt()}",
                style = MaterialTheme.typography.labelSmall,
                color = TacticalInk,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp),
        ) {
            Canvas(modifier = Modifier.fillMaxWidth().height(4.dp)) {
                drawRect(color = TacticalBorder.copy(alpha = 0.7f))
                drawRect(
                    color = color,
                    size = Size(size.width * value.coerceIn(0f, 1f), size.height),
                )
            }
        }
    }
}
