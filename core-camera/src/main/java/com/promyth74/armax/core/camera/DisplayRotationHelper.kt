package com.promyth74.armax.core.camera

import android.content.Context
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface

/**
 * Resolves display surface rotation safely across Android 11–15 (API 30–35).
 */
object DisplayRotationHelper {
    fun currentSurfaceRotation(context: Context): Int {
        val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        return displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
    }
}
