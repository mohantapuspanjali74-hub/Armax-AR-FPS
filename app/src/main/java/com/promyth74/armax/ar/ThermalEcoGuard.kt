package com.promyth74.armax.ar

import android.content.Context
import android.os.PowerManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThermalStateLevel(val label: String, val targetFpsLabel: String) {
    COOL("COOL", "FULL AI"),
    WARM("WARM", "15 FPS ECO"),
    HOT("HOT", "8 FPS ECO"),
    CRITICAL("CRITICAL", "4 FPS ECO"),
}

/**
 * Thermal / Eco Guard monitoring Android's `PowerManager` thermal status (API 29+,
 * works cleanly on Android 11 OPPO F11 and Android 15 iQOO Z10x) to auto-throttle
 * MediaPipe Pose inference FPS before overheating or throttling gameplay.
 */
class ThermalEcoGuard(context: Context) {
    private val powerManager =
        context.applicationContext.getSystemService(Context.POWER_SERVICE) as? PowerManager

    @Volatile
    private var enabled: Boolean = true

    @Volatile
    private var currentRawStatus: Int = PowerManager.THERMAL_STATUS_NONE

    @Volatile
    private var lastAllowedInferenceMs: Long = 0L

    private val _stateFlow = MutableStateFlow(ThermalStateLevel.COOL)
    val stateFlow: StateFlow<ThermalStateLevel> = _stateFlow.asStateFlow()

    private val thermalListener = PowerManager.OnThermalStatusChangedListener { status ->
        currentRawStatus = status
        _stateFlow.value = mapStatusToLevel(status)
    }

    fun setEnabled(ecoGuardEnabled: Boolean) {
        enabled = ecoGuardEnabled
    }

    fun start() {
        runCatching {
            val pm = powerManager ?: return
            currentRawStatus = pm.currentThermalStatus
            _stateFlow.value = mapStatusToLevel(currentRawStatus)
            pm.addThermalStatusListener(thermalListener)
        }
    }

    fun stop() {
        runCatching {
            powerManager?.removeThermalStatusListener(thermalListener)
        }
    }

    /**
     * Returns `true` if a frame at [nowUptimeMs] should run through MediaPipe Pose,
     * or `false` to skip it for thermal savings.
     */
    fun shouldProcessFrame(nowUptimeMs: Long): Boolean {
        if (!enabled) {
            lastAllowedInferenceMs = nowUptimeMs
            return true
        }
        val minIntervalMs = minIntervalForStatus(currentRawStatus)
        if (minIntervalMs <= 0L || nowUptimeMs - lastAllowedInferenceMs >= minIntervalMs) {
            lastAllowedInferenceMs = nowUptimeMs
            return true
        }
        return false
    }

    companion object {
        fun mapStatusToLevel(status: Int): ThermalStateLevel = when {
            status >= PowerManager.THERMAL_STATUS_CRITICAL -> ThermalStateLevel.CRITICAL
            status >= PowerManager.THERMAL_STATUS_SEVERE -> ThermalStateLevel.HOT
            status >= PowerManager.THERMAL_STATUS_MODERATE -> ThermalStateLevel.WARM
            else -> ThermalStateLevel.COOL
        }

        fun minIntervalForStatus(status: Int): Long = when {
            status >= PowerManager.THERMAL_STATUS_CRITICAL -> 250L // ~4 FPS
            status >= PowerManager.THERMAL_STATUS_SEVERE -> 125L   // ~8 FPS
            status >= PowerManager.THERMAL_STATUS_MODERATE -> 66L  // ~15 FPS
            else -> 0L                                              // Unthrottled
        }
    }
}
