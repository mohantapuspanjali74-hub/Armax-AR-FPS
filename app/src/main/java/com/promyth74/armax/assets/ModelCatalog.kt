package com.promyth74.armax.assets

import android.content.Context

enum class ModelCategory {
    WEAPON,
    ENEMY,
}

data class ModelEntry(
    val id: String,
    val displayName: String,
    val category: ModelCategory,
    val glbAssetPath: String,
    val fallback25D: ProceduralFallback25D,
)

data class ResolvedModel(
    val entry: ModelEntry,
    val usingGlb3D: Boolean,
    val assetSizeBytes: Long,
)

/**
 * Workflow B starter asset catalog backed by CC0 `.glb` models from
 * `Touhid-HZ/shooter-asset-library` (Kenney / Quaternius).
 *
 * Guarantees zero crashes: if any `.glb` file is missing or fails the glTF 2.0
 * magic header check (`glTF`), Armax transparently falls back to [ProceduralFallback25D].
 */
object ModelCatalog {
    const val BASIC_MODELS_DIR = "models/basic"
    private const val GLB_MAGIC_BYTES = 0x46546C67 // "glTF" in little-endian ASCII

    val BASIC_ENTRIES: List<ModelEntry> = listOf(
        ModelEntry("pistol", "Pistol", ModelCategory.WEAPON, "$BASIC_MODELS_DIR/pistol.glb", ProceduralFallbacks.PISTOL),
        ModelEntry("rifle", "Assault Rifle", ModelCategory.WEAPON, "$BASIC_MODELS_DIR/rifle.glb", ProceduralFallbacks.RIFLE),
        ModelEntry("shotgun", "Shotgun", ModelCategory.WEAPON, "$BASIC_MODELS_DIR/shotgun.glb", ProceduralFallbacks.SHOTGUN),
        ModelEntry("smg", "SMG", ModelCategory.WEAPON, "$BASIC_MODELS_DIR/smg.glb", ProceduralFallbacks.SMG),
        ModelEntry("sniper", "Sniper Rifle", ModelCategory.WEAPON, "$BASIC_MODELS_DIR/sniper.glb", ProceduralFallbacks.SNIPER),
        ModelEntry("drone", "Eye Drone", ModelCategory.ENEMY, "$BASIC_MODELS_DIR/drone.glb", ProceduralFallbacks.DRONE),
        ModelEntry("zombie", "Zombie", ModelCategory.ENEMY, "$BASIC_MODELS_DIR/zombie.glb", ProceduralFallbacks.ZOMBIE),
    )

    fun resolveAll(context: Context): List<ResolvedModel> =
        BASIC_ENTRIES.map { resolve(context, it) }

    fun resolve(context: Context, entry: ModelEntry): ResolvedModel = try {
        val header = ByteArray(4)
        var totalSize = 0L
        context.assets.open(entry.glbAssetPath).use { stream ->
            val readHeader = stream.read(header)
            if (readHeader == 4 && isValidGlbHeader(header)) {
                totalSize = 4L
                val buffer = ByteArray(8192)
                while (true) {
                    val count = stream.read(buffer)
                    if (count <= 0) break
                    totalSize += count
                }
                ResolvedModel(entry = entry, usingGlb3D = totalSize > 12L, assetSizeBytes = totalSize)
            } else {
                ResolvedModel(entry = entry, usingGlb3D = false, assetSizeBytes = 0L)
            }
        }
    } catch (_: Throwable) {
        ResolvedModel(entry = entry, usingGlb3D = false, assetSizeBytes = 0L)
    }

    /**
     * Checks the 4-byte little-endian glTF binary magic header (`0x46546C67` = "glTF").
     */
    fun isValidGlbHeader(header: ByteArray): Boolean {
        if (header.size < 4) return false
        val magic = (header[0].toInt() and 0xFF) or
            ((header[1].toInt() and 0xFF) shl 8) or
            ((header[2].toInt() and 0xFF) shl 16) or
            ((header[3].toInt() and 0xFF) shl 24)
        return magic == GLB_MAGIC_BYTES
    }
}
