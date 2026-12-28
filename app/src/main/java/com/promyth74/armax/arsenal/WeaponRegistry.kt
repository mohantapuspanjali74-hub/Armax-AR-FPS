package com.promyth74.armax.arsenal

enum class WeaponClass(val label: String) {
    SMG("SMG"),
    PISTOL("PISTOL"),
    AR("ASSAULT RIFLE"),
    SHOTGUN("SHOTGUN"),
    SNIPER("SNIPER"),
    LAUNCHER("LAUNCHER"),
}

enum class FireMode(val label: String) {
    AUTO("AUTO"),
    SEMI("SEMI"),
    BURST("BURST"),
    PUMP("PUMP"),
    BOLT("BOLT-ACTION"),
    SINGLE("SINGLE ROCKET"),
}

enum class SkinStyle {
    STANDARD,
    METALLIC,
    NEON,
    CAMO,
    CUSTOM_PNG,
}

data class WeaponSkin(
    val id: String,
    val name: String,
    val style: SkinStyle,
    val primaryTintHex: Long,
    val accentHex: Long,
    val unlocked: Boolean = true,
)

data class WeaponSpec(
    val id: String,
    val name: String,
    val weaponClass: WeaponClass,
    val glbFileName: String,
    val fireMode: FireMode,
    val rpm: Int,
    val bodyDamage: Int,
    val headshotDamage: Int,
    val magazineSize: Int,
    val reloadSeconds: Float,
    val recoilKick: Float,
    val spreadRadiusPx: Float,
    val pellets: Int = 1,
    val isExplosive: Boolean = false,
    val blastRadiusPx: Float = 0f,
    val supportsScope: Boolean = false,
    val scopeZoomLevels: List<Int> = emptyList(),
    // Normalized [0..1] display bars
    val statDamage: Float,
    val statFireRate: Float,
    val statRange: Float,
    val statMobility: Float,
) {
    val shotIntervalMs: Long
        get() = (60_000L / rpm.coerceAtLeast(1)).coerceAtLeast(50L)
}

/**
 * Authoritative registry of all 7 Armax Phase 4 weapons and selectable skins.
 */
object WeaponRegistry {

    const val CUSTOM_SKIN_REL_PATH = "custom_assets/weapon_skin.png"

    val WEAPONS: List<WeaponSpec> = listOf(
        WeaponSpec(
            id = "mp5",
            name = "MP5",
            weaponClass = WeaponClass.SMG,
            glbFileName = "smg.glb",
            fireMode = FireMode.AUTO,
            rpm = 860,
            bodyDamage = 22,
            headshotDamage = 48,
            magazineSize = 30,
            reloadSeconds = 1.8f,
            recoilKick = 0.34f,
            spreadRadiusPx = 28f,
            statDamage = 0.44f,
            statFireRate = 0.94f,
            statRange = 0.48f,
            statMobility = 0.92f,
        ),
        WeaponSpec(
            id = "ump45",
            name = "UMP45",
            weaponClass = WeaponClass.SMG,
            glbFileName = "ump45.glb",
            fireMode = FireMode.AUTO,
            rpm = 650,
            bodyDamage = 31,
            headshotDamage = 64,
            magazineSize = 25,
            reloadSeconds = 2.1f,
            recoilKick = 0.45f,
            spreadRadiusPx = 24f,
            statDamage = 0.56f,
            statFireRate = 0.78f,
            statRange = 0.58f,
            statMobility = 0.86f,
        ),
        WeaponSpec(
            id = "deagle",
            name = "Desert Eagle",
            weaponClass = WeaponClass.PISTOL,
            glbFileName = "pistol.glb",
            fireMode = FireMode.SEMI,
            rpm = 260,
            bodyDamage = 58,
            headshotDamage = 135,
            magazineSize = 7,
            reloadSeconds = 1.9f,
            recoilKick = 0.78f,
            spreadRadiusPx = 18f,
            statDamage = 0.74f,
            statFireRate = 0.46f,
            statRange = 0.55f,
            statMobility = 0.96f,
        ),
        WeaponSpec(
            id = "shotgun",
            name = "Shotgun",
            weaponClass = WeaponClass.SHOTGUN,
            glbFileName = "shotgun.glb",
            fireMode = FireMode.PUMP,
            rpm = 82,
            bodyDamage = 18,
            headshotDamage = 32,
            magazineSize = 6,
            reloadSeconds = 2.6f,
            recoilKick = 0.95f,
            spreadRadiusPx = 76f,
            pellets = 8,
            statDamage = 0.96f,
            statFireRate = 0.28f,
            statRange = 0.28f,
            statMobility = 0.62f,
        ),
        WeaponSpec(
            id = "rpg7",
            name = "RPG-7",
            weaponClass = WeaponClass.LAUNCHER,
            glbFileName = "rpg7.glb",
            fireMode = FireMode.SINGLE,
            rpm = 24,
            bodyDamage = 140,
            headshotDamage = 140,
            magazineSize = 1,
            reloadSeconds = 3.2f,
            recoilKick = 1.00f,
            spreadRadiusPx = 12f,
            isExplosive = true,
            blastRadiusPx = 175f,
            statDamage = 1.00f,
            statFireRate = 0.14f,
            statRange = 0.80f,
            statMobility = 0.42f,
        ),
        WeaponSpec(
            id = "awm",
            name = "AWM",
            weaponClass = WeaponClass.SNIPER,
            glbFileName = "sniper.glb",
            fireMode = FireMode.BOLT,
            rpm = 38,
            bodyDamage = 120,
            headshotDamage = 300,
            magazineSize = 5,
            reloadSeconds = 3.0f,
            recoilKick = 0.90f,
            spreadRadiusPx = 4f,
            supportsScope = true,
            scopeZoomLevels = listOf(4, 8),
            statDamage = 0.98f,
            statFireRate = 0.20f,
            statRange = 1.00f,
            statMobility = 0.48f,
        ),
        WeaponSpec(
            id = "m416",
            name = "M416",
            weaponClass = WeaponClass.AR,
            glbFileName = "rifle.glb",
            fireMode = FireMode.AUTO,
            rpm = 720,
            bodyDamage = 34,
            headshotDamage = 78,
            magazineSize = 30,
            reloadSeconds = 2.2f,
            recoilKick = 0.50f,
            spreadRadiusPx = 20f,
            statDamage = 0.68f,
            statFireRate = 0.82f,
            statRange = 0.78f,
            statMobility = 0.72f,
        ),
    )

    val SKINS: List<WeaponSkin> = listOf(
        WeaponSkin("standard", "Obsidian Issue", SkinStyle.STANDARD, 0xFF475563, 0xFF00E5FF),
        WeaponSkin("metallic", "Titanium Chrome", SkinStyle.METALLIC, 0xFFB0BEC5, 0xFFEDF4FB),
        WeaponSkin("neon", "Cyber Pulse", SkinStyle.NEON, 0xFF0D2B42, 0xFF00E5FF),
        WeaponSkin("camo", "Desert Spec-Ops", SkinStyle.CAMO, 0xFF7D6E49, 0xFFFFB300),
        WeaponSkin("crimson", "Bloodline", SkinStyle.NEON, 0xFF2B121B, 0xFFFF2A4B),
        WeaponSkin("custom_png", "Custom PNG Skin", SkinStyle.CUSTOM_PNG, 0xFF334155, 0xFFFFB300),
    )

    fun weaponById(id: String): WeaponSpec {
        val normalized = when (id.lowercase()) {
            "smg" -> "mp5"
            "pistol" -> "deagle"
            "rifle" -> "m416"
            "sniper" -> "awm"
            else -> id.lowercase()
        }
        return WEAPONS.firstOrNull { it.id == normalized } ?: WEAPONS.last() // defaults to M416
    }

    fun skinById(id: String): WeaponSkin =
        SKINS.firstOrNull { it.id == id } ?: SKINS.first()
}
