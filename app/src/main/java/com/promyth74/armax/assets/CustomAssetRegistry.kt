package com.promyth74.armax.assets

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import com.promyth74.armax.ui.splash.CUSTOM_LOADING_BG_REL_PATH
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * First-person / preview 3D model transform calibration values (Scale, Offset X/Y/Z, Yaw/Pitch/Roll).
 * Persisted in `filesDir/custom_assets/model_transforms.json` so Meshy AI or custom `.glb` models
 * align cleanly in first-person AR view.
 */
@Serializable
data class ModelTransform(
    val scale: Float = 0.58f,
    val offsetX: Float = 0.34f,
    val offsetY: Float = -0.34f,
    val offsetZ: Float = -1.45f,
    val yawDeg: Float = -162f,
    val pitchDeg: Float = -18f,
    val rollDeg: Float = 0f,
) {
    fun clamped(): ModelTransform = copy(
        scale = scale.coerceIn(MIN_SCALE, MAX_SCALE),
        offsetX = offsetX.coerceIn(MIN_OFFSET, MAX_OFFSET),
        offsetY = offsetY.coerceIn(MIN_OFFSET, MAX_OFFSET),
        offsetZ = offsetZ.coerceIn(MIN_OFFSET_Z, MAX_OFFSET_Z),
        yawDeg = yawDeg.coerceIn(-180f, 180f),
        pitchDeg = pitchDeg.coerceIn(-180f, 180f),
        rollDeg = rollDeg.coerceIn(-180f, 180f),
    )

    companion object {
        const val MIN_SCALE = 0.15f
        const val MAX_SCALE = 3.00f
        const val MIN_OFFSET = -1.50f
        const val MAX_OFFSET = 1.50f
        const val MIN_OFFSET_Z = -3.00f
        const val MAX_OFFSET_Z = -0.30f

        fun defaultFor(modelId: String): ModelTransform = when (modelId) {
            "zombie", "drone", "supply_crate" -> ModelTransform(
                scale = 0.90f,
                offsetX = 0.0f,
                offsetY = 0.0f,
                offsetZ = -1.80f,
                yawDeg = 0f,
                pitchDeg = 0f,
                rollDeg = 0f,
            )
            else -> ModelTransform()
        }
    }
}

enum class BgmSlot(
    val id: String,
    val label: String,
    val subtitle: String,
) {
    LOBBY("lobby_bgm", "Lobby BGM", "Main menu, Armory & Studio loop"),
    COMBAT("combat_bgm", "Combat BGM", "Active match background track"),
    VICTORY_DEFEAT("victory_defeat_bgm", "Victory / Defeat BGM", "Match summary stinger loop"),
}

enum class SfxEvent(
    val id: String,
    val label: String,
    val category: String,
) {
    FIRE_MP5("fire_mp5", "MP5 Fire", "WEAPONS"),
    FIRE_UMP45("fire_ump45", "UMP45 Fire", "WEAPONS"),
    FIRE_DEAGLE("fire_deagle", "Desert Eagle Fire", "WEAPONS"),
    FIRE_SHOTGUN("fire_shotgun", "Shotgun Fire", "WEAPONS"),
    FIRE_RPG7("fire_rpg7", "RPG-7 Fire", "WEAPONS"),
    FIRE_AWM("fire_awm", "AWM Fire", "WEAPONS"),
    FIRE_M416("fire_m416", "M416 Fire", "WEAPONS"),
    RELOAD("reload", "Reload", "COMBAT"),
    EMPTY_CLICK("empty_click", "Empty Click", "COMBAT"),
    HIT_MARKER("hit_marker", "Hit Marker", "COMBAT"),
    HEADSHOT_DING("headshot_ding", "Headshot Ding", "COMBAT"),
    KILL_CONFIRM("kill_confirm", "Kill Confirm", "COMBAT"),
    MEDKIT_HEAL("medkit_heal", "Medkit / Heal", "SURVIVAL"),
    REVIVE("revive", "Revive Beacon", "SURVIVAL"),
    RPG_EXPLOSION("rpg_explosion", "RPG Explosion", "COMBAT"),
    ZOMBIE_GROWL("zombie_growl", "Zombie Growl", "ENEMIES"),
    DRONE_HUM("drone_hum", "Drone Hum", "ENEMIES"),
    ZONE_WARNING("zone_warning", "Zone Warning", "SURVIVAL"),
    UI_TAP("ui_tap", "UI Tap", "UI"),
    ;

    companion object {
        fun forWeaponFire(weaponId: String): SfxEvent = when (weaponId.lowercase(Locale.US)) {
            "mp5", "smg" -> FIRE_MP5
            "ump45" -> FIRE_UMP45
            "deagle", "pistol" -> FIRE_DEAGLE
            "shotgun" -> FIRE_SHOTGUN
            "rpg7" -> FIRE_RPG7
            "awm", "sniper" -> FIRE_AWM
            else -> FIRE_M416
        }
    }
}

sealed interface AssetImportResult {
    data class Success(val file: File, val sizeBytes: Long, val message: String) : AssetImportResult
    data class Error(val reason: String) : AssetImportResult
}

/**
 * Central storage manager for Workflow A custom assets under `filesDir/custom_assets/`:
 * - `models/<glbFileName>` (10 custom `.glb` slots: 7 guns + Zombie + Drone + Supply Crate)
 * - `model_transforms.json` (Scale, Offset X/Y/Z, Yaw/Pitch/Roll per model)
 * - `skins/<id>.png` (10 custom 2.5D weapon/enemy/crate skin textures)
 * - `loading_bg.png` (Splash loading screen wallpaper)
 * - `bgm/<slot>.{mp3,wav,ogg}` (Lobby, Combat, Victory/Defeat music)
 * - `sfx/<event>.{mp3,wav,ogg}` (19 per-event SFX overrides)
 */
object CustomAssetRegistry {
    const val CUSTOM_ROOT_DIR = "custom_assets"
    const val CUSTOM_SKINS_REL_DIR = "custom_assets/skins"
    const val CUSTOM_BGM_REL_DIR = "custom_assets/bgm"
    const val CUSTOM_SFX_REL_DIR = "custom_assets/sfx"
    const val TRANSFORMS_REL_PATH = "custom_assets/model_transforms.json"

    const val MAX_GLB_BYTES = 25L * 1024L * 1024L       // 25 MB max
    const val MAX_IMAGE_BYTES = 12L * 1024L * 1024L     // 12 MB max
    const val MAX_BGM_BYTES = 30L * 1024L * 1024L       // 30 MB max
    const val MAX_SFX_BYTES = 6L * 1024L * 1024L        // 6 MB max

    val ALLOWED_AUDIO_EXTS = setOf("mp3", "wav", "ogg")

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun modelsDir(context: Context): File = File(context.filesDir, ModelCatalog.CUSTOM_MODELS_REL_DIR)
    fun skinsDir(context: Context): File = File(context.filesDir, CUSTOM_SKINS_REL_DIR)
    fun bgmDir(context: Context): File = File(context.filesDir, CUSTOM_BGM_REL_DIR)
    fun sfxDir(context: Context): File = File(context.filesDir, CUSTOM_SFX_REL_DIR)
    fun loadingBgFile(context: Context): File = File(context.filesDir, CUSTOM_LOADING_BG_REL_PATH)

    fun customModelFile(context: Context, entry: ModelEntry): File =
        File(modelsDir(context), entry.glbFileName)

    fun findSkinFile(context: Context, slotId: String): File? {
        val f = File(skinsDir(context), "$slotId.png")
        return if (f.exists() && f.length() > 0L) f else null
    }

    fun findBgmFile(context: Context, slot: BgmSlot): File? = findAudioFile(bgmDir(context), slot.id)
    fun findSfxFile(context: Context, event: SfxEvent): File? = findAudioFile(sfxDir(context), event.id)

    private fun findAudioFile(dir: File, baseName: String): File? {
        for (ext in ALLOWED_AUDIO_EXTS) {
            val f = File(dir, "$baseName.$ext")
            if (f.exists() && f.length() > 0L) return f
        }
        return null
    }

    fun loadTransforms(context: Context): Map<String, ModelTransform> {
        val file = File(context.filesDir, TRANSFORMS_REL_PATH)
        if (!file.exists()) return emptyMap()
        return decodeTransforms(runCatching { file.readText() }.getOrNull())
    }

    fun getTransform(context: Context, modelId: String): ModelTransform =
        loadTransforms(context)[modelId]?.clamped() ?: ModelTransform.defaultFor(modelId)

    fun saveTransform(context: Context, modelId: String, transform: ModelTransform) {
        val current = loadTransforms(context).toMutableMap()
        current[modelId] = transform.clamped()
        val file = File(context.filesDir, TRANSFORMS_REL_PATH)
        file.parentFile?.mkdirs()
        file.writeText(encodeTransforms(current))
    }

    fun resetTransform(context: Context, modelId: String) {
        val current = loadTransforms(context).toMutableMap()
        current.remove(modelId)
        val file = File(context.filesDir, TRANSFORMS_REL_PATH)
        file.parentFile?.mkdirs()
        file.writeText(encodeTransforms(current))
    }

    fun encodeTransforms(map: Map<String, ModelTransform>): String = json.encodeToString(map)

    fun decodeTransforms(raw: String?): Map<String, ModelTransform> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            json.decodeFromString<Map<String, ModelTransform>>(raw)
                .mapValues { (_, v) -> v.clamped() }
        }.getOrDefault(emptyMap())
    }

    fun importModelGlb(context: Context, uri: Uri, entry: ModelEntry): AssetImportResult {
        val size = queryFileSize(context, uri)
        if (size != null && size > MAX_GLB_BYTES) {
            return AssetImportResult.Error("File too large (${formatBytes(size)} > 25 MB limit).")
        }
        val dest = customModelFile(context, entry)
        val temp = File(dest.parentFile ?: context.filesDir, "${entry.glbFileName}.tmp")
        return runCatching {
            dest.parentFile?.mkdirs()
            context.contentResolver.openInputStream(uri)?.use { input ->
                var total = 0L
                val buf = ByteArray(16 * 1024)
                FileOutputStream(temp).use { output ->
                    while (true) {
                        val n = input.read(buf)
                        if (n <= 0) break
                        total += n
                        if (total > MAX_GLB_BYTES) {
                            temp.delete()
                            return AssetImportResult.Error("GLB exceeds 25 MB limit.")
                        }
                        output.write(buf, 0, n)
                    }
                }
                if (!ModelCatalog.isValidGlbFile(temp)) {
                    temp.delete()
                    return AssetImportResult.Error("Invalid .glb file (missing glTF binary header).")
                }
                if (dest.exists()) dest.delete()
                if (!temp.renameTo(dest)) {
                    temp.copyTo(dest, overwrite = true)
                    temp.delete()
                }
                AssetImportResult.Success(dest, dest.length(), "Imported ${entry.displayName} (${formatBytes(dest.length())})")
            } ?: AssetImportResult.Error("Unable to open selected file.")
        }.getOrElse { err ->
            temp.delete()
            AssetImportResult.Error(err.localizedMessage ?: "Failed to import .glb")
        }
    }

    fun importImageAsPng(
        context: Context,
        uri: Uri,
        targetFile: File,
        label: String,
        maxDimension: Int = 1920,
    ): AssetImportResult {
        val size = queryFileSize(context, uri)
        if (size != null && size > MAX_IMAGE_BYTES) {
            return AssetImportResult.Error("Image too large (${formatBytes(size)} > 12 MB limit).")
        }
        return runCatching {
            targetFile.parentFile?.mkdirs()
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: return AssetImportResult.Error("Could not decode PNG/JPG image.")

            val scaled = scaleDownIfNeeded(decoded, maxDimension)
            FileOutputStream(targetFile).use { out ->
                scaled.compress(Bitmap.CompressFormat.PNG, 92, out)
            }
            if (scaled !== decoded) {
                decoded.recycle()
            }
            AssetImportResult.Success(targetFile, targetFile.length(), "Saved $label (${formatBytes(targetFile.length())})")
        }.getOrElse { err ->
            AssetImportResult.Error(err.localizedMessage ?: "Image import failed.")
        }
    }

    fun importAudioFile(
        context: Context,
        uri: Uri,
        directory: File,
        baseName: String,
        label: String,
        maxBytes: Long,
    ): AssetImportResult {
        val size = queryFileSize(context, uri)
        if (size != null && size > maxBytes) {
            return AssetImportResult.Error("Audio too large (${formatBytes(size)} > ${formatBytes(maxBytes)} limit).")
        }
        val ext = resolveAudioExtension(context, uri)
            ?: return AssetImportResult.Error("Unsupported audio format. Use .mp3, .wav, or .ogg.")
        val dest = File(directory, "$baseName.$ext")
        val temp = File(directory, "$baseName.$ext.tmp")
        return runCatching {
            directory.mkdirs()
            context.contentResolver.openInputStream(uri)?.use { input ->
                var total = 0L
                val buf = ByteArray(16 * 1024)
                FileOutputStream(temp).use { output ->
                    while (true) {
                        val n = input.read(buf)
                        if (n <= 0) break
                        total += n
                        if (total > maxBytes) {
                            temp.delete()
                            return AssetImportResult.Error("Audio exceeds ${formatBytes(maxBytes)} limit.")
                        }
                        output.write(buf, 0, n)
                    }
                }
                if (total < 64L) {
                    temp.delete()
                    return AssetImportResult.Error("Audio file is empty or corrupted.")
                }
                // Remove any prior override with a different extension
                ALLOWED_AUDIO_EXTS.forEach { oldExt ->
                    val old = File(directory, "$baseName.$oldExt")
                    if (old.exists()) old.delete()
                }
                if (!temp.renameTo(dest)) {
                    temp.copyTo(dest, overwrite = true)
                    temp.delete()
                }
                AssetImportResult.Success(dest, dest.length(), "Saved $label (${formatBytes(dest.length())})")
            } ?: AssetImportResult.Error("Unable to read selected audio.")
        }.getOrElse { err ->
            temp.delete()
            AssetImportResult.Error(err.localizedMessage ?: "Audio import failed.")
        }
    }

    fun deleteAudioSlot(directory: File, baseName: String) {
        ALLOWED_AUDIO_EXTS.forEach { ext ->
            val f = File(directory, "$baseName.$ext")
            if (f.exists()) f.delete()
        }
    }

    fun resolveAudioExtension(context: Context, uri: Uri): String? {
        val displayName = queryDisplayName(context, uri)?.lowercase(Locale.US)
        if (displayName != null) {
            when {
                displayName.endsWith(".mp3") -> return "mp3"
                displayName.endsWith(".wav") -> return "wav"
                displayName.endsWith(".ogg") -> return "ogg"
            }
        }
        val mime = context.contentResolver.getType(uri)?.lowercase(Locale.US) ?: return null
        return when {
            mime.contains("mpeg") || mime.contains("mp3") -> "mp3"
            mime.contains("wav") || mime.contains("x-wav") -> "wav"
            mime.contains("ogg") || mime.contains("vorbis") -> "ogg"
            else -> null
        }
    }

    fun formatBytes(bytes: Long): String = when {
        bytes <= 0L -> "0 B"
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
        else -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
    }

    private fun scaleDownIfNeeded(src: Bitmap, maxDim: Int): Bitmap {
        val longest = maxOf(src.width, src.height)
        if (longest <= maxDim) return src
        val ratio = maxDim.toFloat() / longest.toFloat()
        val w = (src.width * ratio).toInt().coerceAtLeast(1)
        val h = (src.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, w, h, true)
    }

    private fun queryFileSize(context: Context, uri: Uri): Long? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val idx = c.getColumnIndex(OpenableColumns.SIZE)
                if (idx >= 0 && !c.isNull(idx)) c.getLong(idx) else null
            } else {
                null
            }
        }
    }.getOrNull()

    private fun queryDisplayName(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && !c.isNull(idx)) c.getString(idx) else null
            } else {
                null
            }
        }
    }.getOrNull()
}
