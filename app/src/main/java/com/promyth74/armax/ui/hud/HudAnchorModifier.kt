package com.promyth74.armax.ui.hud

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import com.promyth74.armax.hud.HudElementConfig
import kotlin.math.roundToInt

/**
 * Anchors [content] so its visual center sits at the normalized `[0..1]` coordinates
 * defined by [config], while applying [config.scale] (`50%..180%`) and [config.opacity]
 * (`20%..100%`) around that center pivot.
 *
 * Uses a dedicated [Layout] wrapper so hit-testing (`clickable` / `pointerInput`) placed
 * inside [content] remains strictly bounded to the element's own visual rectangle rather
 * than expanding to the full parent viewport.
 *
 * Shared between [CustomHudEditorScreen] and [com.promyth74.armax.ui.ArmaxHomeScreen]
 * so editor preview and live gameplay match pixel-for-pixel.
 */
@Composable
fun HudAnchorBox(
    config: HudElementConfig,
    parentWidthPx: Float,
    parentHeightPx: Float,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Layout(
        modifier = modifier,
        content = {
            Box(
                modifier = Modifier.graphicsLayer {
                    scaleX = config.scale
                    scaleY = config.scale
                    alpha = config.opacity
                },
            ) {
                content()
            }
        },
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val placeable = measurables.first().measure(loose)
        val pw = parentWidthPx.roundToInt().coerceAtLeast(placeable.width)
        val ph = parentHeightPx.roundToInt().coerceAtLeast(placeable.height)
        val cx = (config.xNorm * pw).roundToInt()
        val cy = (config.yNorm * ph).roundToInt()
        val maxX = (pw - placeable.width).coerceAtLeast(0)
        val maxY = (ph - placeable.height).coerceAtLeast(0)
        val x = (cx - placeable.width / 2).coerceIn(0, maxX)
        val y = (cy - placeable.height / 2).coerceIn(0, maxY)
        layout(pw, ph) {
            placeable.placeRelative(x, y)
        }
    }
}
