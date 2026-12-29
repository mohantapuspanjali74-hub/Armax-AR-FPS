package com.promyth74.armax.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import com.promyth74.armax.assets.BgmSlot
import com.promyth74.armax.assets.CustomAssetRegistry
import com.promyth74.armax.assets.SfxEvent
import com.promyth74.armax.data.ArmaxSettings
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

/**
 * Unified offline audio engine for Armax:
 * - Zero-latency **`SoundPool`** loading user-uploaded custom SFX overrides from
 *   `filesDir/custom_assets/sfx/<event>.{mp3,wav,ogg}` first, falling back cleanly to
 *   synthesized built-in WAV cues generated via [ProceduralSfxGenerator].
 * - Looping **`MediaPlayer`** for Lobby, Combat, and Victory/Defeat BGM overrides in
 *   `filesDir/custom_assets/bgm/<slot>.{mp3,wav,ogg}`, strictly respecting Settings volumes.
 */
class ArmaxAudioEngine(context: Context) {
    private val appContext = context.applicationContext
    private val ioExecutor = Executors.newSingleThreadExecutor()
    private val fallbackDir = File(appContext.cacheDir, "armax_sfx").apply { mkdirs() }

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(10)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()

    private val loadedIds = ConcurrentHashMap<SfxEvent, Int>()
    private val readyIds = ConcurrentHashMap.newKeySet<Int>()

    private var bgmPlayer: MediaPlayer? = null
    private var currentBgmSlot: BgmSlot? = null

    @Volatile
    private var masterVolume: Float = 0.85f

    @Volatile
    private var sfxVolume: Float = 0.90f

    @Volatile
    private var uiVolume: Float = 0.70f

    @Volatile
    private var musicVolume: Float = 0.50f

    @Volatile
    private var released = false

    init {
        soundPool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                readyIds.add(sampleId)
            }
        }
        ioExecutor.execute {
            SfxEvent.entries.forEach { event ->
                if (!released) {
                    loadEventInternal(event)
                }
            }
        }
    }

    fun updateVolumes(settings: ArmaxSettings) {
        masterVolume = settings.masterVolume.coerceIn(0f, 1f)
        sfxVolume = settings.sfxVolume.coerceIn(0f, 1f)
        uiVolume = settings.uiVolume.coerceIn(0f, 1f)
        musicVolume = settings.musicVolume.coerceIn(0f, 1f)
        val bgmGain = (masterVolume * musicVolume).coerceIn(0f, 1f)
        runCatching { bgmPlayer?.setVolume(bgmGain, bgmGain) }
    }

    fun playWeaponFire(weaponId: String) {
        playSfx(SfxEvent.forWeaponFire(weaponId))
    }

    fun playSfx(event: SfxEvent, rate: Float = 1.0f) {
        if (released) return
        val gain = (masterVolume * if (event == SfxEvent.UI_TAP) uiVolume else sfxVolume).coerceIn(0f, 1f)
        if (gain <= 0.01f) return
        val sampleId = loadedIds[event] ?: return
        if (!readyIds.contains(sampleId)) return
        runCatching {
            soundPool.play(sampleId, gain, gain, 1, 0, rate.coerceIn(0.5f, 2.0f))
        }
    }

    /**
     * Immediately reloads a single SFX slot after a user uploads or resets a custom file in Studio.
     */
    fun reloadSfxSlot(event: SfxEvent) {
        if (released) return
        ioExecutor.execute {
            loadedIds.remove(event)?.let { oldId ->
                readyIds.remove(oldId)
                runCatching { soundPool.unload(oldId) }
            }
            loadEventInternal(event)
        }
    }

    private fun loadEventInternal(event: SfxEvent) {
        val customFile = CustomAssetRegistry.findSfxFile(appContext, event)
        val fileToLoad = if (customFile != null && customFile.exists()) {
            customFile
        } else {
            ensureFallbackWav(event)
        } ?: return

        runCatching {
            val id = soundPool.load(fileToLoad.absolutePath, 1)
            if (id != 0) {
                loadedIds[event] = id
            }
        }
    }

    private fun ensureFallbackWav(event: SfxEvent): File? = runCatching {
        val out = File(fallbackDir, "${event.id}.wav")
        if (!out.exists() || out.length() < 44L) {
            out.writeBytes(ProceduralSfxGenerator.synthesizeWav(event))
        }
        out
    }.getOrNull()

    /**
     * Plays the custom looping BGM for [slot] if uploaded by the user.
     * Gracefully stays silent when no custom track is present.
     */
    fun playBgm(slot: BgmSlot, forceRestart: Boolean = false) {
        if (released) return
        if (!forceRestart && currentBgmSlot == slot && bgmPlayer?.isPlaying == true) {
            return
        }
        stopBgm()
        val file = CustomAssetRegistry.findBgmFile(appContext, slot) ?: return
        val gain = (masterVolume * musicVolume).coerceIn(0f, 1f)
        runCatching {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
                setDataSource(file.absolutePath)
                isLooping = true
                setVolume(gain, gain)
                prepare()
                start()
            }
            bgmPlayer = player
            currentBgmSlot = slot
        }.onFailure {
            stopBgm()
        }
    }

    fun isBgmPlaying(slot: BgmSlot): Boolean =
        currentBgmSlot == slot && runCatching { bgmPlayer?.isPlaying == true }.getOrDefault(false)

    fun stopBgm() {
        currentBgmSlot = null
        val old = bgmPlayer
        bgmPlayer = null
        if (old != null) {
            runCatching {
                if (old.isPlaying) old.stop()
            }
            runCatching { old.release() }
        }
    }

    fun release() {
        released = true
        stopBgm()
        readyIds.clear()
        loadedIds.clear()
        runCatching { soundPool.release() }
        ioExecutor.shutdownNow()
    }
}
