package com.promyth74.armax.ui.studio

import androidx.compose.runtime.Composable
import com.promyth74.armax.audio.ArmaxAudioEngine

/**
 * Backward-compatible entry wrapper delegating to the full Phase 8 [CustomAssetStudioScreen].
 */
@Composable
fun CustomAssetsScreen(
    audioEngine: ArmaxAudioEngine? = null,
    onBack: () -> Unit,
) {
    CustomAssetStudioScreen(
        audioEngine = audioEngine,
        onBack = onBack,
    )
}
