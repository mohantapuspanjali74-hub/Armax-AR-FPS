package com.promyth74.armax.audio

import com.promyth74.armax.assets.SfxEvent
import java.io.ByteArrayOutputStream
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure Kotlin PCM-16 mono WAV synthesizer producing crisp built-in fallback audio cues
 * for all 19 Armax combat, survival, enemy, and UI events when no custom user SFX is uploaded.
 * Zero network, zero external asset bloat, 100% deterministic and offline.
 */
object ProceduralSfxGenerator {
    const val SAMPLE_RATE = 22_050

    fun synthesizeWav(event: SfxEvent): ByteArray {
        val pcm = when (event) {
            SfxEvent.FIRE_MP5 -> gunshot(durationSec = 0.09, baseHz = 280.0, decay = 36.0, noiseMix = 0.72, seed = 11)
            SfxEvent.FIRE_UMP45 -> gunshot(durationSec = 0.12, baseHz = 210.0, decay = 28.0, noiseMix = 0.68, seed = 22)
            SfxEvent.FIRE_DEAGLE -> gunshot(durationSec = 0.18, baseHz = 170.0, decay = 20.0, noiseMix = 0.78, seed = 33)
            SfxEvent.FIRE_SHOTGUN -> gunshot(durationSec = 0.26, baseHz = 120.0, decay = 13.0, noiseMix = 0.88, seed = 44)
            SfxEvent.FIRE_RPG7 -> rpgLaunch()
            SfxEvent.FIRE_AWM -> gunshot(durationSec = 0.34, baseHz = 135.0, decay = 10.0, noiseMix = 0.82, seed = 66)
            SfxEvent.FIRE_M416 -> gunshot(durationSec = 0.14, baseHz = 240.0, decay = 25.0, noiseMix = 0.76, seed = 77)
            SfxEvent.RELOAD -> doubleClick(820.0, 1280.0, 0.24)
            SfxEvent.EMPTY_CLICK -> shortTick(1900.0, 0.045)
            SfxEvent.HIT_MARKER -> shortTick(1450.0, 0.055)
            SfxEvent.HEADSHOT_DING -> bellTone(freqHz = 1760.0, harmonicHz = 3520.0, durationSec = 0.22, decay = 12.0)
            SfxEvent.KILL_CONFIRM -> twoToneChime(784.0, 1046.5, 0.26)
            SfxEvent.MEDKIT_HEAL -> risingTriad(440.0, 554.37, 659.25, 0.38)
            SfxEvent.REVIVE -> risingTriad(392.0, 523.25, 783.99, 0.45)
            SfxEvent.RPG_EXPLOSION -> explosion()
            SfxEvent.ZOMBIE_GROWL -> growl()
            SfxEvent.DRONE_HUM -> droneHum()
            SfxEvent.ZONE_WARNING -> warningPing()
            SfxEvent.UI_TAP -> shortTick(1120.0, 0.032)
        }
        return wrapAsWav(pcm, SAMPLE_RATE)
    }

    private fun gunshot(
        durationSec: Double,
        baseHz: Double,
        decay: Double,
        noiseMix: Double,
        seed: Int,
    ): ShortArray {
        val count = (SAMPLE_RATE * durationSec).toInt().coerceAtLeast(1)
        val rng = Random(seed)
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-t * decay)
            val body = sin(2.0 * PI * (baseHz * (1.0 - t * 2.0).coerceAtLeast(0.35)) * t)
            val noise = rng.nextDouble(-1.0, 1.0)
            val sample = ((body * (1.0 - noiseMix) + noise * noiseMix) * env * 0.85)
            out[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun rpgLaunch(): ShortArray {
        val duration = 0.42
        val count = (SAMPLE_RATE * duration).toInt()
        val rng = Random(55)
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val thump = sin(2.0 * PI * 95.0 * t) * exp(-t * 14.0)
            val whooshEnv = sin(PI * (t / duration).coerceIn(0.0, 1.0))
            val whoosh = rng.nextDouble(-1.0, 1.0) * whooshEnv * 0.55
            val sample = (thump * 0.6 + whoosh).coerceIn(-1.0, 1.0)
            out[i] = (sample * Short.MAX_VALUE * 0.82).toInt().toShort()
        }
        return out
    }

    private fun explosion(): ShortArray {
        val duration = 0.68
        val count = (SAMPLE_RATE * duration).toInt()
        val rng = Random(99)
        var lowpass = 0.0
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-t * 4.8)
            val raw = rng.nextDouble(-1.0, 1.0)
            lowpass = lowpass * 0.88 + raw * 0.12
            val sub = sin(2.0 * PI * 52.0 * t) * exp(-t * 3.5)
            val sample = ((lowpass * 1.6 + sub * 0.7) * env).coerceIn(-1.0, 1.0)
            out[i] = (sample * Short.MAX_VALUE * 0.92).toInt().toShort()
        }
        return out
    }

    private fun growl(): ShortArray {
        val duration = 0.48
        val count = (SAMPLE_RATE * duration).toInt()
        val rng = Random(123)
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = sin(PI * (t / duration))
            val freq = 88.0 + sin(2.0 * PI * 9.0 * t) * 14.0
            val saw = ((t * freq) % 1.0) * 2.0 - 1.0
            val grit = rng.nextDouble(-0.25, 0.25)
            out[i] = (((saw * 0.55 + grit) * env).coerceIn(-1.0, 1.0) * Short.MAX_VALUE * 0.68).toInt().toShort()
        }
        return out
    }

    private fun droneHum(): ShortArray {
        val duration = 0.36
        val count = (SAMPLE_RATE * duration).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = sin(PI * (t / duration))
            val s = sin(2.0 * PI * 195.0 * t) * 0.5 + sin(2.0 * PI * 292.0 * t) * 0.3 +
                sin(2.0 * PI * (390.0 + sin(2.0 * PI * 12.0 * t) * 25.0) * t) * 0.2
            out[i] = ((s * env).coerceIn(-1.0, 1.0) * Short.MAX_VALUE * 0.55).toInt().toShort()
        }
        return out
    }

    private fun warningPing(): ShortArray {
        val duration = 0.32
        val count = (SAMPLE_RATE * duration).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val freq = if (t < 0.16) 880.0 else 660.0
            val localT = if (t < 0.16) t else t - 0.16
            val env = exp(-localT * 10.0)
            out[i] = ((sin(2.0 * PI * freq * t) * env).coerceIn(-1.0, 1.0) * Short.MAX_VALUE * 0.65).toInt().toShort()
        }
        return out
    }

    private fun shortTick(freqHz: Double, durationSec: Double): ShortArray {
        val count = (SAMPLE_RATE * durationSec).toInt().coerceAtLeast(1)
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-t * 60.0)
            out[i] = ((sin(2.0 * PI * freqHz * t) * env).coerceIn(-1.0, 1.0) * Short.MAX_VALUE * 0.72).toInt().toShort()
        }
        return out
    }

    private fun doubleClick(freq1: Double, freq2: Double, durationSec: Double): ShortArray {
        val count = (SAMPLE_RATE * durationSec).toInt()
        val mid = (count * 0.55).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val isSecond = i >= mid
            val localT = (if (isSecond) i - mid else i).toDouble() / SAMPLE_RATE
            val env = exp(-localT * 42.0)
            val freq = if (isSecond) freq2 else freq1
            out[i] = ((sin(2.0 * PI * freq * localT) * env).coerceIn(-1.0, 1.0) * Short.MAX_VALUE * 0.70).toInt().toShort()
        }
        return out
    }

    private fun bellTone(freqHz: Double, harmonicHz: Double, durationSec: Double, decay: Double): ShortArray {
        val count = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-t * decay)
            val s = sin(2.0 * PI * freqHz * t) * 0.65 + sin(2.0 * PI * harmonicHz * t) * 0.35
            out[i] = ((s * env).coerceIn(-1.0, 1.0) * Short.MAX_VALUE * 0.78).toInt().toShort()
        }
        return out
    }

    private fun twoToneChime(f1: Double, f2: Double, durationSec: Double): ShortArray {
        val count = (SAMPLE_RATE * durationSec).toInt()
        val mid = count / 2
        val out = ShortArray(count)
        for (i in 0 until count) {
            val isSecond = i >= mid
            val localT = (if (isSecond) i - mid else i).toDouble() / SAMPLE_RATE
            val env = exp(-localT * 14.0)
            val f = if (isSecond) f2 else f1
            out[i] = ((sin(2.0 * PI * f * localT) * env).coerceIn(-1.0, 1.0) * Short.MAX_VALUE * 0.75).toInt().toShort()
        }
        return out
    }

    private fun risingTriad(f1: Double, f2: Double, f3: Double, durationSec: Double): ShortArray {
        val count = (SAMPLE_RATE * durationSec).toInt()
        val step = (count / 3).coerceAtLeast(1)
        val out = ShortArray(count)
        for (i in 0 until count) {
            val seg = (i / step).coerceIn(0, 2)
            val localT = (i - seg * step).toDouble() / SAMPLE_RATE
            val env = exp(-localT * 11.0)
            val f = when (seg) {
                0 -> f1
                1 -> f2
                else -> f3
            }
            out[i] = ((sin(2.0 * PI * f * localT) * env).coerceIn(-1.0, 1.0) * Short.MAX_VALUE * 0.70).toInt().toShort()
        }
        return out
    }

    /**
     * Wraps signed 16-bit little-endian mono PCM samples in a standard 44-byte RIFF/WAVE header.
     */
    fun wrapAsWav(samples: ShortArray, sampleRate: Int): ByteArray {
        val dataSize = samples.size * 2
        val totalSize = 36 + dataSize
        val baos = ByteArrayOutputStream(44 + dataSize)

        fun writeAscii(s: String) {
            s.forEach { baos.write(it.code) }
        }
        fun writeIntLE(v: Int) {
            baos.write(v and 0xFF)
            baos.write((v shr 8) and 0xFF)
            baos.write((v shr 16) and 0xFF)
            baos.write((v shr 24) and 0xFF)
        }
        fun writeShortLE(v: Int) {
            baos.write(v and 0xFF)
            baos.write((v shr 8) and 0xFF)
        }

        writeAscii("RIFF")
        writeIntLE(totalSize)
        writeAscii("WAVE")
        writeAscii("fmt ")
        writeIntLE(16)            // PCM fmt chunk size
        writeShortLE(1)           // PCM audio format
        writeShortLE(1)           // Mono
        writeIntLE(sampleRate)
        writeIntLE(sampleRate * 2) // Byte rate
        writeShortLE(2)           // Block align
        writeShortLE(16)          // Bits per sample
        writeAscii("data")
        writeIntLE(dataSize)
        for (sample in samples) {
            writeShortLE(sample.toInt())
        }
        return baos.toByteArray()
    }
}
