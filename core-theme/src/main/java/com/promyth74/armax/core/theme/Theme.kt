package com.promyth74.armax.core.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val ArmaxDarkScheme = darkColorScheme(
    primary = TacticalCyan,
    onPrimary = TacticalBg,
    secondary = TacticalAmber,
    onSecondary = TacticalBg,
    error = TacticalCrimson,
    onError = TacticalInk,
    background = TacticalBg,
    onBackground = TacticalInk,
    surface = TacticalSurface,
    onSurface = TacticalInk,
    surfaceVariant = TacticalSurfaceGlass,
    onSurfaceVariant = TacticalMuted,
    outline = TacticalBorder,
)

@Composable
fun ArmaxTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ArmaxDarkScheme,
        typography = ArmaxTypography,
        content = content,
    )
}
