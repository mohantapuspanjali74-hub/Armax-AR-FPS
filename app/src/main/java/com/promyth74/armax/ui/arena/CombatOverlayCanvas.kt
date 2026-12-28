package com.promyth74.armax.ui.arena

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import com.promyth74.armax.core.theme.TacticalAmber
import com.promyth74.armax.core.theme.TacticalCrimson
import com.promyth74.armax.core.theme.TacticalCyan
import com.promyth74.armax.core.theme.TacticalGreen
import com.promyth74.armax.core.theme.TacticalInk
import com.promyth74.armax.vision.ShotHitResult
import kotlin.math.cos
import kotlin.math.sin

data class FloatingDamage(
    val id: Long,
    val text: String,
    val normX: Float,
    val normY: Float,
    val age: Float, // [0..1]
    val isHeadshot: Boolean,
    val isFriendly: Boolean = false,
)

data class RpgProjectileVfx(
    val progress: Float, // [0..1] flight from launcher to crosshair
    val blastAge: Float, // [0..1] expanding shockwave after impact, < 0 before impact
)

/**
 * Esports-grade combat HUD VFX overlay:
 * - Dynamic expanding crosshair (driven by spread + recoil)
 * - Body / Headshot / Friendly-fire hit markers
 * - Muzzle flash glow
 * - RPG-7 visible rocket projectile + AoE blast shockwave
 * - AWM 4x / 8x mil-dot scope vignette + gyro fine-aim indicator
 * - Floating damage numbers
 * - Directional edge arrows for incoming fire & off-screen enemies
 * - Low-HP pulsing crimson edge vignette
 */
@Composable
fun CombatOverlayCanvas(
    crosshairSpreadPx: Float,
    hitMarkerType: ShotHitResult?,
    hitMarkerAlpha: Float,
    muzzleFlashAlpha: Float,
    scopeZoom: Int, // 0 = hipfire, 4 or 8 = AWM scope
    gyroTiltX: Float,
    gyroTiltY: Float,
    rpgVfx: RpgProjectileVfx?,
    floatingDamages: List<FloatingDamage>,
    threatAnglesDeg: List<Float>,
    lowHpAlpha: Float,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height / 2f

        // 1. Low-HP crimson pulse vignette
        if (lowHpAlpha > 0.01f) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Transparent,
                        TacticalCrimson.copy(alpha = (0.55f * lowHpAlpha).coerceIn(0f, 0.7f)),
                    ),
                    center = Offset(cx, cy),
                    radius = size.maxDimension * 0.62f,
                ),
            )
        }

        // 2. Muzzle flash glow near lower-right barrel tip
        if (muzzleFlashAlpha > 0.02f) {
            val muzzleCenter = Offset(size.width * 0.64f, size.height * 0.60f)
            val flashRadius = 90f + muzzleFlashAlpha * 110f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = muzzleFlashAlpha),
                        TacticalAmber.copy(alpha = muzzleFlashAlpha * 0.85f),
                        TacticalCrimson.copy(alpha = muzzleFlashAlpha * 0.3f),
                        Color.Transparent,
                    ),
                    center = muzzleCenter,
                    radius = flashRadius,
                ),
                radius = flashRadius,
                center = muzzleCenter,
            )
        }

        // 3. RPG-7 visible rocket projectile + AoE blast shockwave
        rpgVfx?.let { vfx ->
            if (vfx.blastAge < 0f) {
                val startX = size.width * 0.72f
                val startY = size.height * 0.72f
                val px = startX + (cx - startX) * vfx.progress
                val py = startY + (cy - startY) * vfx.progress
                val rocketRadius = 18f * (1f - vfx.progress * 0.45f)

                // Exhaust smoke trail
                drawLine(
                    color = TacticalAmber.copy(alpha = 0.65f),
                    start = Offset(startX + (cx - startX) * (vfx.progress - 0.18f).coerceAtLeast(0f), startY + (cy - startY) * (vfx.progress - 0.18f).coerceAtLeast(0f)),
                    end = Offset(px, py),
                    strokeWidth = rocketRadius * 0.9f,
                    cap = StrokeCap.Round,
                )
                drawCircle(color = TacticalCrimson, radius = rocketRadius, center = Offset(px, py))
                drawCircle(color = Color.White, radius = rocketRadius * 0.45f, center = Offset(px, py))
            } else {
                val blastAlpha = (1f - vfx.blastAge).coerceIn(0f, 1f)
                val blastRadius = 60f + vfx.blastAge * 260f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = blastAlpha * 0.9f),
                            TacticalAmber.copy(alpha = blastAlpha * 0.75f),
                            TacticalCrimson.copy(alpha = blastAlpha * 0.45f),
                            Color.Transparent,
                        ),
                        center = Offset(cx, cy),
                        radius = blastRadius,
                    ),
                    radius = blastRadius,
                    center = Offset(cx, cy),
                )
                drawCircle(
                    color = TacticalAmber.copy(alpha = blastAlpha),
                    radius = blastRadius * 0.85f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 6f * blastAlpha),
                )
            }
        }

        // 4. AWM 4x / 8x Mil-Dot Scope Vignette
        if (scopeZoom > 0) {
            val scopeR = minOf(size.width, size.height) * 0.44f
            val aimOffsetX = gyroTiltX.coerceIn(-18f, 18f)
            val aimOffsetY = gyroTiltY.coerceIn(-18f, 18f)
            val scx = cx + aimOffsetX
            val scy = cy + aimOffsetY

            // Dark outer vignette ring
            drawCircle(
                brush = Brush.radialGradient(
                    0.0f to Color.Transparent,
                    0.68f to Color.Transparent,
                    0.74f to Color(0xF505070B),
                    1.0f to Color(0xFF05070B),
                    center = Offset(cx, cy),
                    radius = scopeR * 1.45f,
                ),
                radius = size.maxDimension,
                center = Offset(cx, cy),
            )
            // Outer glass bezel
            drawCircle(
                color = TacticalCyan.copy(alpha = 0.65f),
                radius = scopeR,
                center = Offset(cx, cy),
                style = Stroke(width = 4f),
            )
            // Mil-dot stadia lines
            drawLine(Color.Black.copy(alpha = 0.9f), Offset(cx - scopeR, scy), Offset(cx + scopeR, scy), 2.5f)
            drawLine(Color.Black.copy(alpha = 0.9f), Offset(scx, cy - scopeR), Offset(scx, cy + scopeR), 2.5f)
            for (i in -4..4) {
                if (i == 0) continue
                val tick = i * (scopeR / 6f)
                drawCircle(color = TacticalInk.copy(alpha = 0.85f), radius = 3.5f, center = Offset(scx + tick, scy))
                drawCircle(color = TacticalInk.copy(alpha = 0.85f), radius = 3.5f, center = Offset(scx, scy + tick))
            }
            // Illuminated red center dot
            drawCircle(color = TacticalCrimson, radius = 5f, center = Offset(scx, scy))
        } else {
            // 5. Dynamic expanding crosshair
            val gap = (12f + crosshairSpreadPx).coerceIn(10f, 92f)
            val arm = 26f
            val chColor = TacticalCyan
            drawLine(chColor, Offset(cx - gap - arm, cy), Offset(cx - gap, cy), 3.2f, StrokeCap.Round)
            drawLine(chColor, Offset(cx + gap, cy), Offset(cx + gap + arm, cy), 3.2f, StrokeCap.Round)
            drawLine(chColor, Offset(cx, cy - gap - arm), Offset(cx, cy - gap), 3.2f, StrokeCap.Round)
            drawLine(chColor, Offset(cx, cy + gap), Offset(cx, cy + gap + arm), 3.2f, StrokeCap.Round)
            drawCircle(color = TacticalAmber, radius = 3.5f, center = Offset(cx, cy))
        }

        // 6. Hit marker (Body / Headshot / Friendly blocked)
        if (hitMarkerType != null && hitMarkerAlpha > 0.02f) {
            val hmColor = when (hitMarkerType) {
                ShotHitResult.HEAD -> TacticalCrimson
                ShotHitResult.BODY -> TacticalAmber
                ShotHitResult.FRIENDLY -> TacticalGreen
                ShotHitResult.NONE -> Color.Transparent
            }
            val inner = 10f
            val outer = if (hitMarkerType == ShotHitResult.HEAD) 32f else 24f
            val stroke = if (hitMarkerType == ShotHitResult.HEAD) 5.5f else 4f
            val c = hmColor.copy(alpha = hitMarkerAlpha)
            drawLine(c, Offset(cx - outer, cy - outer), Offset(cx - inner, cy - inner), stroke, StrokeCap.Round)
            drawLine(c, Offset(cx + outer, cy - outer), Offset(cx + inner, cy - inner), stroke, StrokeCap.Round)
            drawLine(c, Offset(cx - outer, cy + outer), Offset(cx - inner, cy + inner), stroke, StrokeCap.Round)
            drawLine(c, Offset(cx + outer, cy + outer), Offset(cx + inner, cy + inner), stroke, StrokeCap.Round)
        }

        // 7. Directional edge arrows for incoming fire & off-screen enemies
        val ringR = minOf(size.width, size.height) * 0.36f
        threatAnglesDeg.forEach { deg ->
            val rad = Math.toRadians(deg.toDouble() - 90.0)
            val ux = cos(rad).toFloat()
            val uy = sin(rad).toFloat()
            val tipX = cx + ux * (ringR + 24f)
            val tipY = cy + uy * (ringR + 24f)
            val leftX = cx + ux * ringR - uy * 14f
            val leftY = cy + uy * ringR + ux * 14f
            val rightX = cx + ux * ringR + uy * 14f
            val rightY = cy + uy * ringR - ux * 14f

            val arrow = Path().apply {
                moveTo(tipX, tipY)
                lineTo(leftX, leftY)
                lineTo(rightX, rightY)
                close()
            }
            drawPath(arrow, color = TacticalCrimson.copy(alpha = 0.85f))
        }

        // 8. Floating damage numbers
        if (floatingDamages.isNotEmpty()) {
            val paint = android.graphics.Paint().apply {
                isAntiAlias = true
                textAlign = android.graphics.Paint.Align.CENTER
                isFakeBoldText = true
            }
            floatingDamages.forEach { dmg ->
                val alpha = ((1f - dmg.age) * 255).toInt().coerceIn(0, 255)
                paint.textSize = if (dmg.isHeadshot) 48f else 38f
                paint.color = when {
                    dmg.isFriendly -> android.graphics.Color.argb(alpha, 0, 230, 118)
                    dmg.isHeadshot -> android.graphics.Color.argb(alpha, 255, 42, 75)
                    else -> android.graphics.Color.argb(alpha, 255, 179, 0)
                }
                val x = dmg.normX * size.width
                val y = dmg.normY * size.height - dmg.age * 110f
                drawContext.canvas.nativeCanvas.drawText(dmg.text, x, y, paint)
            }
        }
    }
}
