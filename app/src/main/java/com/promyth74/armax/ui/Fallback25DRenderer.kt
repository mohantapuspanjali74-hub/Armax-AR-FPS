package com.promyth74.armax.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import com.promyth74.armax.assets.ProceduralFallback25D

/**
 * Renders a [ProceduralFallback25D] silhouette with rear extrusion depth and accent outline.
 * Used automatically whenever a `.glb` file is missing or on low-end fallback views.
 */
@Composable
fun Fallback25DRenderer(
    spec: ProceduralFallback25D,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val accent = Color(spec.accentHex)

        spec.layers.forEach { layer ->
            if (layer.points.size < 3) return@forEach

            // Back extruded depth pass for 2.5D feel
            val backPath = Path().apply {
                val first = layer.points.first()
                moveTo((first.x + layer.depthOffsetX) * w, (first.y + layer.depthOffsetY) * h)
                for (i in 1 until layer.points.size) {
                    val p = layer.points[i]
                    lineTo((p.x + layer.depthOffsetX) * w, (p.y + layer.depthOffsetY) * h)
                }
                close()
            }
            drawPath(path = backPath, color = Color(layer.depthFillHex))

            // Front face pass
            val frontPath = Path().apply {
                val first = layer.points.first()
                moveTo(first.x * w, first.y * h)
                for (i in 1 until layer.points.size) {
                    val p = layer.points[i]
                    lineTo(p.x * w, p.y * h)
                }
                close()
            }
            drawPath(path = frontPath, color = Color(layer.fillHex))
            drawPath(
                path = frontPath,
                color = accent.copy(alpha = 0.55f),
                style = Stroke(width = 2f),
            )
        }
    }
}
