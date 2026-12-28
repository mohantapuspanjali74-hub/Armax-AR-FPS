package com.promyth74.armax.ui.arena

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import com.promyth74.armax.core.theme.TacticalAmber
import com.promyth74.armax.core.theme.TacticalBlueTeam
import com.promyth74.armax.core.theme.TacticalCrimson
import com.promyth74.armax.core.theme.TacticalCyan
import com.promyth74.armax.core.theme.TacticalGreen
import com.promyth74.armax.core.theme.TacticalSurfaceGlass
import com.promyth74.armax.radar.OfflineGpsRadar
import com.promyth74.armax.radar.RadarBlip
import com.promyth74.armax.radar.RadarBlipType
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val CARDINAL_LABELS = listOf(
    0f to "N",
    45f to "NE",
    90f to "E",
    135f to "SE",
    180f to "S",
    225f to "SW",
    270f to "W",
    315f to "NW",
)

/**
 * BGMI / Free Fire style Top HUD Compass Bar (`N/NE/E...` + direction pings).
 */
@Composable
fun TopCompassBar(
    headingDeg: Float,
    blips: List<RadarBlip>,
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp),
    ) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val fovHalf = 65f

        // Subtle glass backing
        drawRect(color = TacticalSurfaceGlass.copy(alpha = 0.72f))
        drawLine(TacticalCyan.copy(alpha = 0.45f), Offset(0f, h), Offset(w, h), 1.5f)
        // Center heading caret
        drawLine(TacticalAmber, Offset(cx, 0f), Offset(cx, 7f), 3f)

        val paint = android.graphics.Paint().apply {
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
            textSize = 24f
            isFakeBoldText = true
            color = android.graphics.Color.argb(230, 237, 244, 251)
        }

        CARDINAL_LABELS.forEach { (deg, label) ->
            val rel = OfflineGpsRadar.relativeBearingDegrees(deg, headingDeg)
            if (abs(rel) <= fovHalf) {
                val x = cx + (rel / fovHalf) * (w * 0.46f)
                paint.color = if (label == "N") {
                    android.graphics.Color.argb(255, 255, 179, 0)
                } else {
                    android.graphics.Color.argb(215, 237, 244, 251)
                }
                drawContext.canvas.nativeCanvas.drawText(label, x, h - 5f, paint)
            }
        }

        // Direction pings (enemies, teammates, safe zone, airdrops, recall beacons)
        blips.forEach { blip ->
            if (abs(blip.relativeBearingDeg) <= fovHalf) {
                val x = cx + (blip.relativeBearingDeg / fovHalf) * (w * 0.46f)
                val color = colorForBlip(blip.type)
                drawCircle(color = color, radius = 5f, center = Offset(x, 6f))
            }
        }
    }
}

/**
 * Corner circular UAV Sweep Radar showing rotating scan beam, shrinking BR Safe Zone circle,
 * teammates, spotted enemies, airdrops, and recall beacons.
 */
@Composable
fun CornerUavRadar(
    blips: List<RadarBlip>,
    sweepAngleDeg: Float,
    safeZoneRadiusRatio: Float = 0.72f, // [0.15..1.0]
    maxRangeMeters: Double = 100.0,
    isBrMode: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(86.dp)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = minOf(size.width, size.height) / 2f - 2f

        // Obsidian radar disc
        drawCircle(color = TacticalSurfaceGlass.copy(alpha = 0.85f), radius = r, center = Offset(cx, cy))
        drawCircle(color = TacticalCyan.copy(alpha = 0.7f), radius = r, center = Offset(cx, cy), style = Stroke(width = 2f))
        drawCircle(color = TacticalCyan.copy(alpha = 0.25f), radius = r * 0.55f, center = Offset(cx, cy), style = Stroke(width = 1f))

        // Shrinking Battle Royale Safe Zone blue circle
        if (isBrMode) {
            val zoneR = (r * safeZoneRadiusRatio.coerceIn(0.12f, 0.95f))
            drawCircle(
                color = TacticalBlueTeam.copy(alpha = 0.75f),
                radius = zoneR,
                center = Offset(cx, cy),
                style = Stroke(width = 2.5f),
            )
        }

        // Rotating UAV sweep beam
        val sweepRad = Math.toRadians(sweepAngleDeg.toDouble() - 90.0)
        val sx = cx + cos(sweepRad).toFloat() * r
        val sy = cy + sin(sweepRad).toFloat() * r
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(Color.Transparent, TacticalCyan.copy(alpha = 0.85f)),
                start = Offset(cx, cy),
                end = Offset(sx, sy),
            ),
            start = Offset(cx, cy),
            end = Offset(sx, sy),
            strokeWidth = 2.5f,
        )

        // Blips plotted by Haversine distance & relative bearing (0° = top of radar)
        blips.forEach { blip ->
            val normDist = (blip.distanceMeters / maxRangeMeters.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 0.92f)
            val rad = Math.toRadians(blip.relativeBearingDeg.toDouble() - 90.0)
            val bx = cx + cos(rad).toFloat() * (r * normDist)
            val by = cy + sin(rad).toFloat() * (r * normDist)
            val c = colorForBlip(blip.type)

            if (blip.type == RadarBlipType.AIRDROP) {
                val tri = Path().apply {
                    moveTo(bx, by - 6f)
                    lineTo(bx + 5f, by + 4f)
                    lineTo(bx - 5f, by + 4f)
                    close()
                }
                drawPath(tri, color = c)
            } else {
                drawCircle(color = c, radius = 4f, center = Offset(bx, by))
            }
        }

        // Player arrow at center
        val centerTri = Path().apply {
            moveTo(cx, cy - 6f)
            lineTo(cx + 4.5f, cy + 5f)
            lineTo(cx - 4.5f, cy + 5f)
            close()
        }
        drawPath(centerTri, color = TacticalAmber)
    }
}

private fun colorForBlip(type: RadarBlipType): Color = when (type) {
    RadarBlipType.TEAMMATE -> TacticalGreen
    RadarBlipType.ENEMY -> TacticalCrimson
    RadarBlipType.SAFE_ZONE_CENTER -> TacticalBlueTeam
    RadarBlipType.AIRDROP -> TacticalAmber
    RadarBlipType.RECALL_BEACON -> TacticalCyan
}
