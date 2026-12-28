package com.promyth74.armax.core.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.promyth74.armax.core.theme.TacticalCyan

/**
 * Minimal high-contrast tactical crosshair overlay for AR/FPS aiming.
 */
@Composable
fun CrosshairOverlay(
    modifier: Modifier = Modifier,
    color: Color = TacticalCyan,
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val innerGap = 14f
        val armLength = 34f
        val strokeWidth = 3f

        drawCircle(
            color = color.copy(alpha = 0.35f),
            radius = 48f,
            center = center,
            style = Stroke(width = 2f),
        )
        drawCircle(
            color = color,
            radius = 3.5f,
            center = center,
        )
        drawLine(color, Offset(center.x - armLength, center.y), Offset(center.x - innerGap, center.y), strokeWidth, StrokeCap.Round)
        drawLine(color, Offset(center.x + innerGap, center.y), Offset(center.x + armLength, center.y), strokeWidth, StrokeCap.Round)
        drawLine(color, Offset(center.x, center.y - armLength), Offset(center.x, center.y - innerGap), strokeWidth, StrokeCap.Round)
        drawLine(color, Offset(center.x, center.y + innerGap), Offset(center.x, center.y + armLength), strokeWidth, StrokeCap.Round)
    }
}
