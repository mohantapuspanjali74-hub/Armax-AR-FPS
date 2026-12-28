package com.promyth74.armax.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.promyth74.armax.core.theme.TacticalBg

/**
 * Full-bleed edge-to-edge AR viewport scaffold modeled after `CameraSampleScaffold`.
 */
@Composable
fun ArmaxScaffold(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TacticalBg),
        content = content,
    )
}
