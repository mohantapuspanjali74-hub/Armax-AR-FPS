package com.promyth74.armax.ar

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.google.ar.core.ArCoreApk
import com.promyth74.armax.assets.ModelCatalog

enum class ArCoreMode(val label: String) {
    SUPPORTED_INSTALLED("ARCore Ready"),
    SUPPORTED_NEEDS_INSTALL("ARCore Installable"),
    UNSUPPORTED_FALLBACK("2.5D Fallback (No ARCore)"),
}

enum class GpsStatus(val label: String) {
    ENABLED("GPS Ready (Recommended)"),
    PERMISSION_NOT_GRANTED("Optional · Off"),
    PROVIDER_DISABLED("Optional · Disabled"),
}

data class RuntimeCapabilities(
    val arCoreMode: ArCoreMode,
    val gpsStatus: GpsStatus,
    val hasCameraPermission: Boolean,
    val hasPoseModelAsset: Boolean,
    val loadedGlbCount: Int,
    val totalModelCount: Int,
) {
    val isPlayableOffline: Boolean
        get() = hasCameraPermission // ARCore and GPS are strictly optional
}

object RuntimeCapabilityProbe {
    const val POSE_MODEL_ASSET_PATH = "models/pose_landmarker_lite.task"

    fun inspect(context: Context): RuntimeCapabilities {
        val cameraGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA,
        ) == PackageManager.PERMISSION_GRANTED

        val arMode = probeArCore(context)
        val gpsStatus = probeGps(context)
        val posePresent = assetExists(context, POSE_MODEL_ASSET_PATH)
        val resolvedModels = ModelCatalog.resolveAll(context)
        val glbCount = resolvedModels.count { it.usingGlb3D }

        return RuntimeCapabilities(
            arCoreMode = arMode,
            gpsStatus = gpsStatus,
            hasCameraPermission = cameraGranted,
            hasPoseModelAsset = posePresent,
            loadedGlbCount = glbCount,
            totalModelCount = resolvedModels.size,
        )
    }

    /**
     * Strictly optional ARCore availability check. Never throws or blocks gameplay
     * on non-ARCore devices such as OPPO F11 (Android 11).
     */
    private fun probeArCore(context: Context): ArCoreMode = try {
        when (ArCoreApk.getInstance().checkAvailability(context)) {
            ArCoreApk.Availability.SUPPORTED_INSTALLED -> ArCoreMode.SUPPORTED_INSTALLED
            ArCoreApk.Availability.SUPPORTED_APK_TOO_OLD,
            ArCoreApk.Availability.SUPPORTED_NOT_INSTALLED -> ArCoreMode.SUPPORTED_NEEDS_INSTALL
            else -> ArCoreMode.UNSUPPORTED_FALLBACK
        }
    } catch (_: Throwable) {
        ArCoreMode.UNSUPPORTED_FALLBACK
    }

    /**
     * Strictly optional GPS check. Returns recommended status when enabled,
     * never blocking offline LAN matches when denied or turned off.
     */
    private fun probeGps(context: Context): GpsStatus {
        val fineGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        if (!fineGranted) return GpsStatus.PERMISSION_NOT_GRANTED

        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        val gpsEnabled = try {
            locationManager?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true
        } catch (_: Throwable) {
            false
        }
        return if (gpsEnabled) GpsStatus.ENABLED else GpsStatus.PROVIDER_DISABLED
    }

    private fun assetExists(context: Context, assetPath: String): Boolean = try {
        context.assets.open(assetPath).use { true }
    } catch (_: Throwable) {
        false
    }
}
