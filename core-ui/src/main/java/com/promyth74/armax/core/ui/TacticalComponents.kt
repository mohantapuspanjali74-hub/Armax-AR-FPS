package com.promyth74.armax.core.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.promyth74.armax.core.theme.TacticalAmber
import com.promyth74.armax.core.theme.TacticalBg
import com.promyth74.armax.core.theme.TacticalBorder
import com.promyth74.armax.core.theme.TacticalCyan
import com.promyth74.armax.core.theme.TacticalInk
import com.promyth74.armax.core.theme.TacticalSurface
import com.promyth74.armax.core.theme.TacticalSurfaceGlass

/**
 * Esports chamfered cyber-tactical shape (cuts top-right and bottom-left corners).
 */
fun tacticalBevelShape(cutPx: Float = 20f): Shape = GenericShape { size, _ ->
    val c = cutPx.coerceAtMost(minOf(size.width, size.height) * 0.25f)
    moveTo(0f, 0f)
    lineTo(size.width - c, 0f)
    lineTo(size.width, c)
    lineTo(size.width, size.height)
    lineTo(c, size.height)
    lineTo(0f, size.height - c)
    close()
}

/**
 * Beveled cyber-tactical card with subtle sheen and glowing border stroke.
 */
@Composable
fun TacticalBevelCard(
    modifier: Modifier = Modifier,
    accentColor: Color = TacticalCyan,
    highlighted: Boolean = false,
    cutPx: Float = 18f,
    containerColor: Color = TacticalSurface,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = tacticalBevelShape(cutPx)
    val borderColor = if (highlighted) accentColor else TacticalBorder
    val borderWidth = if (highlighted) 1.5.dp else 1.dp

    val clickModifier = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }

    Surface(
        modifier = modifier
            .clip(shape)
            .then(clickModifier),
        shape = shape,
        color = containerColor.copy(alpha = 0.92f),
        border = BorderStroke(borderWidth, borderColor.copy(alpha = if (highlighted) 0.95f else 0.7f)),
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            accentColor.copy(alpha = if (highlighted) 0.14f else 0.04f),
                            Color.Transparent,
                            accentColor.copy(alpha = if (highlighted) 0.06f else 0.01f),
                        ),
                    ),
                )
                .drawWithContent {
                    drawContent()
                    // Subtle cyber-tactical corner accent ticks
                    val tick = 10.dp.toPx()
                    val stroke = 2.dp.toPx()
                    val glow = accentColor.copy(alpha = if (highlighted) 0.95f else 0.45f)
                    drawLine(glow, Offset(0f, 0f), Offset(tick, 0f), stroke)
                    drawLine(glow, Offset(0f, 0f), Offset(0f, tick), stroke)
                    drawLine(glow, Offset(size.width, size.height), Offset(size.width - tick, size.height), stroke)
                    drawLine(glow, Offset(size.width, size.height), Offset(size.width, size.height - tick), stroke)
                },
            content = content,
        )
    }
}

/**
 * Esports primary/secondary action button with beveled chamfer and icon.
 */
@Composable
fun TacticalActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accentColor: Color = TacticalAmber,
    filled: Boolean = true,
    enabled: Boolean = true,
) {
    val shape = tacticalBevelShape(16f)
    val bgColor = when {
        !enabled -> TacticalSurface.copy(alpha = 0.5f)
        filled -> accentColor
        else -> TacticalSurfaceGlass
    }
    val fgColor = when {
        !enabled -> TacticalInk.copy(alpha = 0.35f)
        filled -> TacticalBg
        else -> accentColor
    }

    Surface(
        modifier = modifier
            .clip(shape)
            .clickable(enabled = enabled, onClick = onClick),
        shape = shape,
        color = bgColor,
        border = BorderStroke(
            width = if (filled) 0.dp else 1.2.dp,
            color = accentColor.copy(alpha = if (enabled) 0.85f else 0.3f),
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = fgColor,
                maxLines = 1,
            )
        }
    }
}

/**
 * Compact monospace status pill for HUD bars and lobby headers.
 */
@Composable
fun TacticalStatusPill(
    text: String,
    accentColor: Color = TacticalCyan,
    modifier: Modifier = Modifier,
) {
    val shape = tacticalBevelShape(8f)
    Surface(
        modifier = modifier,
        color = TacticalSurfaceGlass,
        shape = shape,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.65f)),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = accentColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            maxLines = 1,
        )
    }
}

/**
 * Custom geometric ARMAX tactical crosshair-chevron emblem.
 */
@Composable
fun ArmaxEmblem(
    size: Dp = 96.dp,
    primaryColor: Color = TacticalCyan,
    accentColor: Color = TacticalAmber,
    pulseProgress: Float = 0.5f,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val outerR = minOf(w, h) * 0.44f

        // Outer ambient glow ring
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    primaryColor.copy(alpha = 0.22f + 0.14f * pulseProgress),
                    Color.Transparent,
                ),
                center = Offset(cx, cy),
                radius = outerR * 1.25f,
            ),
            radius = outerR * 1.25f,
            center = Offset(cx, cy),
        )

        // Outer hexagon shield frame
        val hexPath = Path().apply {
            moveTo(cx, cy - outerR)
            lineTo(cx + outerR * 0.88f, cy - outerR * 0.46f)
            lineTo(cx + outerR * 0.88f, cy + outerR * 0.46f)
            lineTo(cx, cy + outerR)
            lineTo(cx - outerR * 0.88f, cy + outerR * 0.46f)
            lineTo(cx - outerR * 0.88f, cy - outerR * 0.46f)
            close()
        }
        drawPath(path = hexPath, color = TacticalSurface.copy(alpha = 0.9f))
        drawPath(path = hexPath, color = primaryColor, style = Stroke(width = w * 0.032f))

        // Stylized "A" tactical chevron core
        val aPath = Path().apply {
            moveTo(cx, cy - outerR * 0.58f)
            lineTo(cx + outerR * 0.46f, cy + outerR * 0.46f)
            lineTo(cx + outerR * 0.20f, cy + outerR * 0.46f)
            lineTo(cx, cy - outerR * 0.04f)
            lineTo(cx - outerR * 0.20f, cy + outerR * 0.46f)
            lineTo(cx - outerR * 0.46f, cy + outerR * 0.46f)
            close()
        }
        drawPath(path = aPath, color = accentColor)

        // Precision crossbar reticle lines
        val barStroke = w * 0.025f
        drawLine(primaryColor, Offset(cx - outerR * 0.72f, cy + outerR * 0.14f), Offset(cx - outerR * 0.18f, cy + outerR * 0.14f), barStroke, StrokeCap.Round)
        drawLine(primaryColor, Offset(cx + outerR * 0.18f, cy + outerR * 0.14f), Offset(cx + outerR * 0.72f, cy + outerR * 0.14f), barStroke, StrokeCap.Round)
        drawCircle(color = TacticalInk, radius = outerR * 0.08f, center = Offset(cx, cy + outerR * 0.14f))
    }
}
