package com.promyth74.armax.haptics

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.promyth74.armax.arsenal.WeaponClass
import com.promyth74.armax.data.ArmaxSettings
import com.promyth74.armax.data.HapticLevel

/**
 * Tactile haptics engine supporting Android 12+ (`VibratorManager`) and Android 11 (`Vibrator`,
 * e.g. OPPO F11) with distinct `VibrationEffect` waveforms per weapon class and combat event.
 */
class HapticsEngine(context: Context) {
    private val vibrator: Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (_: Throwable) {
        null
    }

    fun playWeaponFire(weaponClass: WeaponClass, settings: ArmaxSettings) {
        if (!settings.vibrationEnabled || settings.vibFire <= 0.02f) return
        val intensity = settings.vibFire.coerceIn(0f, 1f)
        val effect = when (weaponClass) {
            WeaponClass.SMG -> oneShot(28L, (140 * intensity).toInt())
            WeaponClass.AR -> oneShot(42L, (175 * intensity).toInt())
            WeaponClass.PISTOL -> oneShot(55L, (220 * intensity).toInt())
            WeaponClass.SHOTGUN -> waveform(
                timings = longArrayOf(0, 65, 25, 45),
                amplitudes = intArrayOf(0, scale(255, intensity), 0, scale(150, intensity)),
            )
            WeaponClass.SNIPER -> waveform(
                timings = longArrayOf(0, 85, 35, 35),
                amplitudes = intArrayOf(0, scale(255, intensity), 0, scale(110, intensity)),
            )
            WeaponClass.LAUNCHER -> waveform(
                timings = longArrayOf(0, 40, 20, 120),
                amplitudes = intArrayOf(0, scale(180, intensity), 0, scale(255, intensity)),
            )
        }
        dispatch(effect)
    }

    fun playHitMarker(settings: ArmaxSettings) {
        if (!settings.vibrationEnabled || settings.vibHit <= 0.02f) return
        dispatch(oneShot(24L, scale(185, settings.vibHit)))
    }

    fun playHeadshot(settings: ArmaxSettings) {
        if (!settings.vibrationEnabled || settings.vibKill <= 0.02f) return
        val level = settings.vibKill.coerceIn(0f, 1f)
        dispatch(
            waveform(
                timings = longArrayOf(0, 35, 28, 60),
                amplitudes = intArrayOf(0, scale(255, level), 0, scale(255, level)),
            ),
        )
    }

    fun playReload(settings: ArmaxSettings) {
        if (!settings.vibrationEnabled || settings.vibReload <= 0.02f) return
        val level = settings.vibReload.coerceIn(0f, 1f)
        dispatch(
            waveform(
                timings = longArrayOf(0, 22, 90, 30),
                amplitudes = intArrayOf(0, scale(120, level), 0, scale(180, level)),
            ),
        )
    }

    fun playDamageTaken(settings: ArmaxSettings) {
        if (!settings.vibrationEnabled || settings.vibDamage <= 0.02f) return
        val level = settings.vibDamage.coerceIn(0f, 1f)
        dispatch(
            waveform(
                timings = longArrayOf(0, 90, 40, 70),
                amplitudes = intArrayOf(0, scale(240, level), 0, scale(160, level)),
            ),
        )
    }

    fun playExplosion(settings: ArmaxSettings) {
        if (!settings.vibrationEnabled || settings.vibExplosion <= 0.02f) return
        val level = settings.vibExplosion.coerceIn(0f, 1f)
        dispatch(
            waveform(
                timings = longArrayOf(0, 140, 35, 110, 35, 70),
                amplitudes = intArrayOf(0, scale(255, level), 0, scale(210, level), 0, scale(120, level)),
            ),
        )
    }

    fun playLowHpHeartbeat(settings: ArmaxSettings) {
        if (!settings.vibrationEnabled || settings.vibDamage <= 0.02f) return
        val level = settings.vibDamage.coerceIn(0f, 1f)
        // Classic lub-dub pulse
        dispatch(
            waveform(
                timings = longArrayOf(0, 55, 85, 40),
                amplitudes = intArrayOf(0, scale(190, level), 0, scale(130, level)),
            ),
        )
    }

    fun previewLevel(level: HapticLevel) {
        if (level == HapticLevel.OFF) return
        val amp = scale(230, level.factor).coerceAtLeast(1)
        val dur = when (level) {
            HapticLevel.LIGHT -> 20L
            HapticLevel.MEDIUM -> 38L
            HapticLevel.HEAVY -> 60L
            HapticLevel.OFF -> return
        }
        dispatch(oneShot(dur, amp))
    }

    private fun oneShot(durationMs: Long, amplitude: Int): VibrationEffect =
        VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255))

    private fun waveform(timings: LongArray, amplitudes: IntArray): VibrationEffect =
        VibrationEffect.createWaveform(timings, amplitudes, -1)

    private fun scale(base: Int, factor: Float): Int =
        (base * factor.coerceIn(0f, 1f)).toInt().coerceIn(0, 255)

    private fun dispatch(effect: VibrationEffect) {
        val vib = vibrator ?: return
        try {
            if (vib.hasVibrator()) {
                vib.vibrate(effect)
            }
        } catch (_: Throwable) {
            // Ignore haptic errors on devices without hardware vibrators
        }
    }
}
