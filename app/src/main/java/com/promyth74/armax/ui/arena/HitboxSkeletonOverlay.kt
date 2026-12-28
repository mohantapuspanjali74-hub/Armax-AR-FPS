package com.promyth74.armax.ui.arena

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import com.promyth74.armax.core.theme.TacticalAmber
import com.promyth74.armax.core.theme.TacticalBlueTeam
import com.promyth74.armax.core.theme.TacticalCrimson
import com.promyth74.armax.core.theme.TacticalCyan
import com.promyth74.armax.vision.DetectedTeam
import com.promyth74.armax.vision.OfflinePoseHitDetector
import com.promyth74.armax.vision.PoseDetectionState

/**
 * Optional "Show AI Hitbox Skeleton" debug overlay rendered over the live CameraX preview.
 * Draws head hitbox circle (landmarks 0..10), torso quad (11, 12, 23, 24) tinted by
 * [com.promyth74.armax.vision.TeamColorSampler], and pose skeleton bones.
 */
@Composable
fun HitboxSkeletonOverlay(
    state: PoseDetectionState,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val sw = size.width
        val sh = size.height
        val iw = state.imageWidth
        val ih = state.imageHeight

        state.targets.forEach { target ->
            val teamColor = when (target.detectedTeam) {
                DetectedTeam.RED -> TacticalCrimson
                DetectedTeam.BLUE -> TacticalBlueTeam
                DetectedTeam.UNKNOWN -> TacticalAmber
            }

            // Torso quad polygon
            if (target.torsoQuad.size >= 4) {
                val torsoScreen = target.torsoQuad.map {
                    OfflinePoseHitDetector.mapNormalizedToScreen(it, iw, ih, sw, sh)
                }
                val path = Path().apply {
                    moveTo(torsoScreen[0].x, torsoScreen[0].y)
                    for (i in 1 until torsoScreen.size) {
                        lineTo(torsoScreen[i].x, torsoScreen[i].y)
                    }
                    close()
                }
                drawPath(path = path, color = teamColor.copy(alpha = 0.22f))
                drawPath(path = path, color = teamColor, style = Stroke(width = 3f))
            }

            // Skeleton bones
            OfflinePoseHitDetector.SKELETON_BONES.forEach { (startIdx, endIdx) ->
                if (startIdx < target.landmarks.size && endIdx < target.landmarks.size) {
                    val p1 = OfflinePoseHitDetector.mapNormalizedToScreen(
                        target.landmarks[startIdx], iw, ih, sw, sh,
                    )
                    val p2 = OfflinePoseHitDetector.mapNormalizedToScreen(
                        target.landmarks[endIdx], iw, ih, sw, sh,
                    )
                    drawLine(
                        color = TacticalCyan.copy(alpha = 0.85f),
                        start = Offset(p1.x, p1.y),
                        end = Offset(p2.x, p2.y),
                        strokeWidth = 2.5f,
                    )
                }
            }

            // Head hitbox circle (landmarks 0..10)
            val headScreen = OfflinePoseHitDetector.mapNormalizedToScreen(
                target.headCenter, iw, ih, sw, sh,
            )
            val headRadius = OfflinePoseHitDetector.mapRadiusToScreen(
                target.headRadius, iw, ih, sw, sh,
            )
            drawCircle(
                color = TacticalCrimson.copy(alpha = 0.20f),
                radius = headRadius,
                center = Offset(headScreen.x, headScreen.y),
            )
            drawCircle(
                color = TacticalCrimson,
                radius = headRadius,
                center = Offset(headScreen.x, headScreen.y),
                style = Stroke(width = 3f),
            )
        }
    }
}
