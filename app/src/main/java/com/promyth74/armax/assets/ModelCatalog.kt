package com.promyth74.armax.assets

import android.content.Context
import java.io.File

enum class ModelCategory {
    WEAPON,
    ENEMY,
    PROP,
}

data class ModelEntry(
    val id: String,
    val displayName: String,
    val category: ModelCategory,
    val glbFileName: String,
    val glbAssetPath: String,
    val fallback25D: ProceduralFallback25D,
)

data class ResolvedModel(
    val entry: ModelEntry,
    val usingGlb3D: Boolean,
    val isCustomOverride: Boolean = false,
    val customFile: File? = null,
    val assetSizeBytes: Long,
)

/**
 * Workflow B starter asset catalog backed by CC0 `.glb` models from
 * `Touhid-HZ/shooter-asset-library` (Kenney / Quaternius), with automatic
 * Workflow A custom override lookup in `filesDir/custom_assets/models/<name>.glb`.
 */
object ModelCatalog {
    const val BASIC_MODELS_DIR = "models/basic"
    const val CUSTOM_MODELS_REL_DIR = "custom_assets/models"
    private const val GLB_MAGIC_BYTES = 0x46546C67 // "glTF" in little-endian ASCII

    val BASIC_ENTRIES: List<ModelEntry> = listOf(
        ModelEntry("mp5", "MP5", ModelCategory.WEAPON, "smg.glb", "$BASIC_MODELS_DIR/smg.glb", ProceduralFallbacks.SMG),
        ModelEntry("ump45", "UMP45", ModelCategory.WEAPON, "ump45.glb", "$BASIC_MODELS_DIR/ump45.glb", ProceduralFallbacks.UMP45),
        ModelEntry("deagle", "Desert Eagle", ModelCategory.WEAPON, "pistol.glb", "$BASIC_MODELS_DIR/pistol.glb", ProceduralFallbacks.PISTOL),
        ModelEntry("shotgun", "Shotgun", ModelCategory.WEAPON, "shotgun.glb", "$BASIC_MODELS_DIR/shotgun.glb", ProceduralFallbacks.SHOTGUN),
        ModelEntry("rpg7", "RPG-7", ModelCategory.WEAPON, "rpg7.glb", "$BASIC_MODELS_DIR/rpg7.glb", ProceduralFallbacks.RPG7),
        ModelEntry("awm", "AWM", ModelCategory.WEAPON, "sniper.glb", "$BASIC_MODELS_DIR/sniper.glb", ProceduralFallbacks.SNIPER),
        ModelEntry("m416", "M416", ModelCategory.WEAPON, "rifle.glb", "$BASIC_MODELS_DIR/rifle.glb", ProceduralFallbacks.RIFLE),
        ModelEntry("drone", "Eye Drone", ModelCategory.ENEMY, "drone.glb", "$BASIC_MODELS_DIR/drone.glb", ProceduralFallbacks.DRONE),
        ModelEntry("zombie", "Zombie", ModelCategory.ENEMY, "zombie.glb", "$BASIC_MODELS_DIR/zombie.glb", ProceduralFallbacks.ZOMBIE),
    )

    val SUPPLY_CRATE_ENTRY = ModelEntry(
        id = "supply_crate",
        displayName = "Supply Crate",
        category = ModelCategory.PROP,
        glbFileName = "supply_crate.glb",
        glbAssetPath = "$BASIC_MODELS_DIR/supply_crate.glb",
        fallback25D = ProceduralFallbacks.SUPPLY_CRATE,
    )

    val ALL_CUSTOM_ENTRIES: List<ModelEntry> = BASIC_ENTRIES + SUPPLY_CRATE_ENTRY

    fun resolveAll(context: Context): List<ResolvedModel> =
        BASIC_ENTRIES.map { resolve(context, it) }

    fun resolveById(context: Context, id: String): ResolvedModel {
        val canonical = when (id) {
            "pistol" -> "deagle"
            "rifle" -> "m416"
            "smg" -> "mp5"
            "sniper" -> "awm"
            else -> id
        }
        val entry = ALL_CUSTOM_ENTRIES.firstOrNull { it.id == canonical } ?: BASIC_ENTRIES.first()
        return resolve(context, entry)
    }

    fun resolve(context: Context, entry: ModelEntry): ResolvedModel {
        // 1. Check Workflow A user custom GLB override first
        val customCandidate = File(File(context.filesDir, CUSTOM_MODELS_REL_DIR), entry.glbFileName)
        if (customCandidate.exists() && customCandidate.canRead() && isValidGlbFile(customCandidate)) {
            return ResolvedModel(
                entry = entry,
                usingGlb3D = true,
                isCustomOverride = true,
                customFile = customCandidate,
                assetSizeBytes = customCandidate.length(),
            )
        }

        // 2. Fallback to Workflow B bundled CC0 GLB in assets/models/basic/
        return try {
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
    }

    fun isValidGlbFile(file: File): Boolean = try {
        val header = ByteArray(4)
        file.inputStream().use { stream ->
            stream.read(header) == 4 && isValidGlbHeader(header) && file.length() > 12L
        }
    } catch (_: Throwable) {
        false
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
