package com.promyth74.armax.core.camera

import android.Manifest

/**
 * Canonical permission sets for Armax, modeled after `android/camera-samples`.
 *
 * Notice how LAN permissions are normal install-time permissions, while
 * location (GPS) is strictly OPTIONAL at runtime though recommended when enabled.
 */
object CameraPermissions {
    /** Required to render the live AR/non-AR camera feed. */
    val REQUIRED_GAMEPLAY: List<String> = listOf(Manifest.permission.CAMERA)

    /**
     * Optional location permissions. Armax remains fully playable on offline LAN
     * without GPS; granting location enables future compass/outdoor calibration features.
     */
    val OPTIONAL_LOCATION: List<String> = listOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION,
    )
}
