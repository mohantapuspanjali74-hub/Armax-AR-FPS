package com.promyth74.armax.hud

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * All 13 customizable tactical HUD elements supported by the BGMI / Free Fire style
 * [com.promyth74.armax.ui.hud.CustomHudEditorScreen] and applied live in matches.
 */
@Serializable
enum class HudElementId(
    val label: String,
    val shortLabel: String,
) {
    FIRE_LEFT("Fire Left", "FIRE L"),
    FIRE_RIGHT("Fire Right", "FIRE R"),
    SCOPE_ADS("Scope / ADS", "ADS"),
    RELOAD("Reload", "RLD"),
    WEAPON_SLOT_1("Weapon Slot 1", "SLOT 1"),
    WEAPON_SLOT_2("Weapon Slot 2", "SLOT 2"),
    WEAPON_SLOT_3("Weapon Slot 3", "SLOT 3"),
    MEDKIT_WHEEL("Medkit Wheel", "HEAL"),
    REVIVE_RECALL("Revive / Recall", "REVIVE"),
    TOP_COMPASS("Top Compass", "COMPASS"),
    CORNER_RADAR("Corner UAV Radar", "RADAR"),
    KILL_FEED("Kill Feed", "KILL FEED"),
    HP_ARMOR_BAR("HP / Armor Bar", "HP / ARMOR"),
}

@Serializable
enum class HudPresetSlot(
    val index: Int,
    val label: String,
) {
    TWO_FINGER(0, "2-FINGER"),
    THREE_FINGER_CLAW(1, "3-FINGER CLAW"),
    FOUR_FINGER_CLAW(2, "4-FINGER CLAW"),
    ;

    companion object {
        fun fromName(raw: String?): HudPresetSlot =
            entries.firstOrNull { it.name == raw } ?: TWO_FINGER
    }
}

/**
 * Normalized position (`0..1` center anchor), scale (`0.50..1.80`), and opacity (`0.20..1.00`)
 * for a single HUD element.
 */
@Serializable
data class HudElementConfig(
    val id: HudElementId,
    val xNorm: Float,
    val yNorm: Float,
    val scale: Float = 1.0f,
    val opacity: Float = 0.92f,
) {
    fun clamped(): HudElementConfig = copy(
        xNorm = xNorm.coerceIn(MIN_POS, MAX_POS),
        yNorm = yNorm.coerceIn(MIN_POS, MAX_POS),
        scale = scale.coerceIn(MIN_SCALE, MAX_SCALE),
        opacity = opacity.coerceIn(MIN_OPACITY, MAX_OPACITY),
    )

    companion object {
        const val MIN_POS = 0.05f
        const val MAX_POS = 0.95f
        const val MIN_SCALE = 0.50f
        const val MAX_SCALE = 1.80f
        const val MIN_OPACITY = 0.20f
        const val MAX_OPACITY = 1.00f
    }
}

@Serializable
data class HudLayoutProfile(
    val preset: HudPresetSlot,
    val elements: List<HudElementConfig>,
) {
    fun configFor(id: HudElementId): HudElementConfig =
        elements.firstOrNull { it.id == id }
            ?: HudLayoutPresets.defaultFor(preset).elements.first { it.id == id }

    fun withUpdated(updated: HudElementConfig): HudLayoutProfile {
        val clamped = updated.clamped()
        val replaced = elements.map { if (it.id == clamped.id) clamped else it }
        val finalElements = if (elements.any { it.id == clamped.id }) replaced else replaced + clamped
        return copy(elements = finalElements)
    }

    fun sanitized(): HudLayoutProfile {
        val defaults = HudLayoutPresets.defaultFor(preset).elements.associateBy { it.id }
        val existing = elements.associateBy { it.id }
        return copy(
            elements = HudElementId.entries.map { id ->
                (existing[id] ?: defaults.getValue(id)).clamped()
            },
        )
    }
}

@Serializable
data class AllHudPresets(
    val twoFinger: HudLayoutProfile = HudLayoutPresets.defaultFor(HudPresetSlot.TWO_FINGER),
    val threeFingerClaw: HudLayoutProfile = HudLayoutPresets.defaultFor(HudPresetSlot.THREE_FINGER_CLAW),
    val fourFingerClaw: HudLayoutProfile = HudLayoutPresets.defaultFor(HudPresetSlot.FOUR_FINGER_CLAW),
) {
    fun profileFor(slot: HudPresetSlot): HudLayoutProfile = when (slot) {
        HudPresetSlot.TWO_FINGER -> twoFinger.sanitized()
        HudPresetSlot.THREE_FINGER_CLAW -> threeFingerClaw.sanitized()
        HudPresetSlot.FOUR_FINGER_CLAW -> fourFingerClaw.sanitized()
    }

    fun withProfile(profile: HudLayoutProfile): AllHudPresets {
        val clean = profile.sanitized()
        return when (clean.preset) {
            HudPresetSlot.TWO_FINGER -> copy(twoFinger = clean)
            HudPresetSlot.THREE_FINGER_CLAW -> copy(threeFingerClaw = clean)
            HudPresetSlot.FOUR_FINGER_CLAW -> copy(fourFingerClaw = clean)
        }
    }
}

object HudLayoutPresets {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun defaultFor(slot: HudPresetSlot): HudLayoutProfile = when (slot) {
        HudPresetSlot.TWO_FINGER -> HudLayoutProfile(
            preset = slot,
            elements = listOf(
                HudElementConfig(HudElementId.TOP_COMPASS, 0.50f, 0.08f, 1.00f, 0.90f),
                HudElementConfig(HudElementId.CORNER_RADAR, 0.86f, 0.16f, 0.95f, 0.92f),
                HudElementConfig(HudElementId.KILL_FEED, 0.24f, 0.16f, 0.88f, 0.82f),
                HudElementConfig(HudElementId.HP_ARMOR_BAR, 0.50f, 0.93f, 1.00f, 0.92f),
                HudElementConfig(HudElementId.FIRE_LEFT, 0.14f, 0.68f, 0.95f, 0.82f),
                HudElementConfig(HudElementId.FIRE_RIGHT, 0.84f, 0.72f, 1.25f, 0.95f),
                HudElementConfig(HudElementId.SCOPE_ADS, 0.86f, 0.56f, 1.00f, 0.90f),
                HudElementConfig(HudElementId.RELOAD, 0.72f, 0.81f, 0.95f, 0.88f),
                HudElementConfig(HudElementId.WEAPON_SLOT_1, 0.30f, 0.84f, 0.90f, 0.90f),
                HudElementConfig(HudElementId.WEAPON_SLOT_2, 0.50f, 0.84f, 0.90f, 0.90f),
                HudElementConfig(HudElementId.WEAPON_SLOT_3, 0.70f, 0.88f, 0.85f, 0.85f),
                HudElementConfig(HudElementId.MEDKIT_WHEEL, 0.14f, 0.81f, 0.92f, 0.90f),
                HudElementConfig(HudElementId.REVIVE_RECALL, 0.50f, 0.72f, 1.00f, 0.95f),
            ),
        )

        HudPresetSlot.THREE_FINGER_CLAW -> HudLayoutProfile(
            preset = slot,
            elements = listOf(
                HudElementConfig(HudElementId.TOP_COMPASS, 0.50f, 0.08f, 0.95f, 0.88f),
                HudElementConfig(HudElementId.CORNER_RADAR, 0.86f, 0.17f, 0.92f, 0.90f),
                HudElementConfig(HudElementId.KILL_FEED, 0.32f, 0.16f, 0.82f, 0.78f),
                HudElementConfig(HudElementId.HP_ARMOR_BAR, 0.50f, 0.93f, 0.96f, 0.92f),
                HudElementConfig(HudElementId.FIRE_LEFT, 0.13f, 0.28f, 1.30f, 0.92f),
                HudElementConfig(HudElementId.FIRE_RIGHT, 0.84f, 0.72f, 1.05f, 0.85f),
                HudElementConfig(HudElementId.SCOPE_ADS, 0.86f, 0.52f, 1.15f, 0.92f),
                HudElementConfig(HudElementId.RELOAD, 0.74f, 0.66f, 0.95f, 0.88f),
                HudElementConfig(HudElementId.WEAPON_SLOT_1, 0.30f, 0.85f, 0.88f, 0.88f),
                HudElementConfig(HudElementId.WEAPON_SLOT_2, 0.50f, 0.85f, 0.88f, 0.88f),
                HudElementConfig(HudElementId.WEAPON_SLOT_3, 0.70f, 0.85f, 0.84f, 0.84f),
                HudElementConfig(HudElementId.MEDKIT_WHEEL, 0.13f, 0.78f, 0.95f, 0.88f),
                HudElementConfig(HudElementId.REVIVE_RECALL, 0.50f, 0.70f, 1.00f, 0.95f),
            ),
        )

        HudPresetSlot.FOUR_FINGER_CLAW -> HudLayoutProfile(
            preset = slot,
            elements = listOf(
                HudElementConfig(HudElementId.TOP_COMPASS, 0.50f, 0.08f, 0.92f, 0.85f),
                HudElementConfig(HudElementId.CORNER_RADAR, 0.50f, 0.17f, 0.88f, 0.88f),
                HudElementConfig(HudElementId.KILL_FEED, 0.50f, 0.26f, 0.78f, 0.75f),
                HudElementConfig(HudElementId.HP_ARMOR_BAR, 0.50f, 0.93f, 0.95f, 0.92f),
                HudElementConfig(HudElementId.FIRE_LEFT, 0.13f, 0.26f, 1.35f, 0.94f),
                HudElementConfig(HudElementId.FIRE_RIGHT, 0.86f, 0.76f, 0.90f, 0.70f),
                HudElementConfig(HudElementId.SCOPE_ADS, 0.87f, 0.26f, 1.28f, 0.94f),
                HudElementConfig(HudElementId.RELOAD, 0.85f, 0.44f, 1.02f, 0.90f),
                HudElementConfig(HudElementId.WEAPON_SLOT_1, 0.30f, 0.85f, 0.86f, 0.88f),
                HudElementConfig(HudElementId.WEAPON_SLOT_2, 0.50f, 0.85f, 0.86f, 0.88f),
                HudElementConfig(HudElementId.WEAPON_SLOT_3, 0.70f, 0.85f, 0.82f, 0.82f),
                HudElementConfig(HudElementId.MEDKIT_WHEEL, 0.13f, 0.78f, 0.92f, 0.86f),
                HudElementConfig(HudElementId.REVIVE_RECALL, 0.50f, 0.70f, 1.00f, 0.95f),
            ),
        )
    }

    fun encodeAll(presets: AllHudPresets): String = json.encodeToString(presets)

    fun decodeAll(raw: String?): AllHudPresets {
        if (raw.isNullOrBlank()) return AllHudPresets()
        return runCatching {
            val decoded = json.decodeFromString<AllHudPresets>(raw)
            AllHudPresets(
                twoFinger = decoded.twoFinger.sanitized(),
                threeFingerClaw = decoded.threeFingerClaw.sanitized(),
                fourFingerClaw = decoded.fourFingerClaw.sanitized(),
            )
        }.getOrDefault(AllHudPresets())
    }
}
