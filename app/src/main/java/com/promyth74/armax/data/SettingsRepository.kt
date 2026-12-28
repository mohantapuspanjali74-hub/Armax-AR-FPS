package com.promyth74.armax.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.armaxSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "armax_settings",
)

enum class TeamPreference(val label: String) {
    AUTO("AUTO"),
    RED("RED SQUAD"),
    BLUE("BLUE SQUAD"),
}

enum class GraphicsPreset(val label: String) {
    LOW("LOW"),
    BALANCED("BALANCED"),
    HIGH("HIGH"),
    ULTRA("ULTRA"),
}

enum class RenderMode(val label: String) {
    AUTO_3D_FALLBACK("AUTO (3D + 2.5D)"),
    FORCE_3D_GLB("3D GLB"),
    FORCE_25D("2.5D LITE"),
}

enum class GameMode(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
) {
    FFA("FFA", "Free-For-All", "Every operator for themselves", "LAN"),
    TDM("TDM", "Team Deathmatch", "Red vs Blue squad battle", "RED/BLUE"),
    BR("BR", "Battle Royale", "Last squad standing wins", "ARENA"),
    SOLO("SOLO", "Solo Ops", "Drones & Zombies waves", "OFFLINE"),
    ;

    companion object {
        fun fromId(id: String): GameMode =
            entries.firstOrNull { it.id == id } ?: SOLO
    }
}

/**
 * Full persisted player profile and tactical settings state.
 */
data class ArmaxSettings(
    val callsign: String = "OPERATOR-74",
    val teamPreference: TeamPreference = TeamPreference.AUTO,
    val graphicsPreset: GraphicsPreset = GraphicsPreset.BALANCED,
    val fpsCap: Int = 60,
    val renderMode: RenderMode = RenderMode.AUTO_3D_FALLBACK,
    val sensitivity: Float = 1.0f,
    val gyroEnabled: Boolean = true,
    val gyroSensitivity: Float = 1.0f,
    val autoFire: Boolean = false,
    val aimAssist: Boolean = true,
    val arCoreEnabled: Boolean = true,
    val gpsEnabled: Boolean = false,
    val teamColorTolerance: Float = 0.22f,
    val masterVolume: Float = 0.85f,
    val sfxVolume: Float = 0.90f,
    val uiVolume: Float = 0.70f,
    val musicVolume: Float = 0.50f,
    val vibrationEnabled: Boolean = true,
    val vibFire: Float = 0.85f,
    val vibHit: Float = 0.65f,
    val vibReload: Float = 0.50f,
    val vibKill: Float = 1.00f,
    val vibDamage: Float = 0.90f,
    val selectedWeaponId: String = "m416",
    val selectedSkinId: String = "standard",
    val selectedGameMode: GameMode = GameMode.SOLO,
    val customMatchRule: String = "STANDARD",
    val lowResPreview480p: Boolean = false,
    val showAiHitboxSkeleton: Boolean = false,
)

object SettingsSanitizer {
    val ALLOWED_FPS_CAPS = listOf(30, 45, 60, 90, 120)

    fun sanitizeCallsign(raw: String): String {
        val cleaned = raw.trim()
            .uppercase()
            .filter { it.isLetterOrDigit() || it == '-' || it == '_' }
            .take(16)
        return cleaned.ifBlank { "OPERATOR-74" }
    }

    fun clampFpsCap(fps: Int): Int =
        ALLOWED_FPS_CAPS.minByOrNull { kotlin.math.abs(it - fps) } ?: 60

    fun clampSensitivity(value: Float): Float = value.coerceIn(0.2f, 2.5f)

    fun clampColorTolerance(value: Float): Float = value.coerceIn(0.05f, 0.60f)

    fun clampNormalized(value: Float): Float = value.coerceIn(0f, 1f)
}

/**
 * Jetpack DataStore Preferences repository persisting all Armax profile,
 * gameplay, sensor, graphics, audio, and per-event haptic preferences offline.
 */
class SettingsRepository(private val context: Context) {

    private object Keys {
        val CALLSIGN = stringPreferencesKey("callsign")
        val TEAM_PREF = stringPreferencesKey("team_preference")
        val GRAPHICS_PRESET = stringPreferencesKey("graphics_preset")
        val FPS_CAP = intPreferencesKey("fps_cap")
        val RENDER_MODE = stringPreferencesKey("render_mode")
        val SENSITIVITY = floatPreferencesKey("sensitivity")
        val GYRO_ENABLED = booleanPreferencesKey("gyro_enabled")
        val GYRO_SENSITIVITY = floatPreferencesKey("gyro_sensitivity")
        val AUTO_FIRE = booleanPreferencesKey("auto_fire")
        val AIM_ASSIST = booleanPreferencesKey("aim_assist")
        val ARCORE_ENABLED = booleanPreferencesKey("arcore_enabled")
        val GPS_ENABLED = booleanPreferencesKey("gps_enabled")
        val TEAM_COLOR_TOLERANCE = floatPreferencesKey("team_color_tolerance")
        val MASTER_VOLUME = floatPreferencesKey("master_volume")
        val SFX_VOLUME = floatPreferencesKey("sfx_volume")
        val UI_VOLUME = floatPreferencesKey("ui_volume")
        val MUSIC_VOLUME = floatPreferencesKey("music_volume")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val VIB_FIRE = floatPreferencesKey("vib_fire")
        val VIB_HIT = floatPreferencesKey("vib_hit")
        val VIB_RELOAD = floatPreferencesKey("vib_reload")
        val VIB_KILL = floatPreferencesKey("vib_kill")
        val VIB_DAMAGE = floatPreferencesKey("vib_damage")
        val SELECTED_WEAPON_ID = stringPreferencesKey("selected_weapon_id")
        val SELECTED_SKIN_ID = stringPreferencesKey("selected_skin_id")
        val SELECTED_GAME_MODE = stringPreferencesKey("selected_game_mode")
        val CUSTOM_MATCH_RULE = stringPreferencesKey("custom_match_rule")
        val LOW_RES_PREVIEW_480P = booleanPreferencesKey("low_res_preview_480p")
        val SHOW_AI_HITBOX_SKELETON = booleanPreferencesKey("show_ai_hitbox_skeleton")
    }

    val settingsFlow: Flow<ArmaxSettings> = context.armaxSettingsDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            ArmaxSettings(
                callsign = prefs[Keys.CALLSIGN] ?: "OPERATOR-74",
                teamPreference = enumOrDefault(prefs[Keys.TEAM_PREF], TeamPreference.AUTO),
                graphicsPreset = enumOrDefault(prefs[Keys.GRAPHICS_PRESET], GraphicsPreset.BALANCED),
                fpsCap = SettingsSanitizer.clampFpsCap(prefs[Keys.FPS_CAP] ?: 60),
                renderMode = enumOrDefault(prefs[Keys.RENDER_MODE], RenderMode.AUTO_3D_FALLBACK),
                sensitivity = SettingsSanitizer.clampSensitivity(prefs[Keys.SENSITIVITY] ?: 1.0f),
                gyroEnabled = prefs[Keys.GYRO_ENABLED] ?: true,
                gyroSensitivity = SettingsSanitizer.clampSensitivity(prefs[Keys.GYRO_SENSITIVITY] ?: 1.0f),
                autoFire = prefs[Keys.AUTO_FIRE] ?: false,
                aimAssist = prefs[Keys.AIM_ASSIST] ?: true,
                arCoreEnabled = prefs[Keys.ARCORE_ENABLED] ?: true,
                gpsEnabled = prefs[Keys.GPS_ENABLED] ?: false,
                teamColorTolerance = SettingsSanitizer.clampColorTolerance(prefs[Keys.TEAM_COLOR_TOLERANCE] ?: 0.22f),
                masterVolume = SettingsSanitizer.clampNormalized(prefs[Keys.MASTER_VOLUME] ?: 0.85f),
                sfxVolume = SettingsSanitizer.clampNormalized(prefs[Keys.SFX_VOLUME] ?: 0.90f),
                uiVolume = SettingsSanitizer.clampNormalized(prefs[Keys.UI_VOLUME] ?: 0.70f),
                musicVolume = SettingsSanitizer.clampNormalized(prefs[Keys.MUSIC_VOLUME] ?: 0.50f),
                vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
                vibFire = SettingsSanitizer.clampNormalized(prefs[Keys.VIB_FIRE] ?: 0.85f),
                vibHit = SettingsSanitizer.clampNormalized(prefs[Keys.VIB_HIT] ?: 0.65f),
                vibReload = SettingsSanitizer.clampNormalized(prefs[Keys.VIB_RELOAD] ?: 0.50f),
                vibKill = SettingsSanitizer.clampNormalized(prefs[Keys.VIB_KILL] ?: 1.00f),
                vibDamage = SettingsSanitizer.clampNormalized(prefs[Keys.VIB_DAMAGE] ?: 0.90f),
                selectedWeaponId = prefs[Keys.SELECTED_WEAPON_ID] ?: "m416",
                selectedSkinId = prefs[Keys.SELECTED_SKIN_ID] ?: "standard",
                selectedGameMode = GameMode.fromId(prefs[Keys.SELECTED_GAME_MODE] ?: GameMode.SOLO.id),
                customMatchRule = prefs[Keys.CUSTOM_MATCH_RULE] ?: "STANDARD",
                lowResPreview480p = prefs[Keys.LOW_RES_PREVIEW_480P] ?: false,
                showAiHitboxSkeleton = prefs[Keys.SHOW_AI_HITBOX_SKELETON] ?: false,
            )
        }

    suspend fun update(transform: (ArmaxSettings) -> ArmaxSettings) {
        context.armaxSettingsDataStore.edit { prefs ->
            val current = ArmaxSettings(
                callsign = prefs[Keys.CALLSIGN] ?: "OPERATOR-74",
                teamPreference = enumOrDefault(prefs[Keys.TEAM_PREF], TeamPreference.AUTO),
                graphicsPreset = enumOrDefault(prefs[Keys.GRAPHICS_PRESET], GraphicsPreset.BALANCED),
                fpsCap = SettingsSanitizer.clampFpsCap(prefs[Keys.FPS_CAP] ?: 60),
                renderMode = enumOrDefault(prefs[Keys.RENDER_MODE], RenderMode.AUTO_3D_FALLBACK),
                sensitivity = SettingsSanitizer.clampSensitivity(prefs[Keys.SENSITIVITY] ?: 1.0f),
                gyroEnabled = prefs[Keys.GYRO_ENABLED] ?: true,
                gyroSensitivity = SettingsSanitizer.clampSensitivity(prefs[Keys.GYRO_SENSITIVITY] ?: 1.0f),
                autoFire = prefs[Keys.AUTO_FIRE] ?: false,
                aimAssist = prefs[Keys.AIM_ASSIST] ?: true,
                arCoreEnabled = prefs[Keys.ARCORE_ENABLED] ?: true,
                gpsEnabled = prefs[Keys.GPS_ENABLED] ?: false,
                teamColorTolerance = SettingsSanitizer.clampColorTolerance(prefs[Keys.TEAM_COLOR_TOLERANCE] ?: 0.22f),
                masterVolume = SettingsSanitizer.clampNormalized(prefs[Keys.MASTER_VOLUME] ?: 0.85f),
                sfxVolume = SettingsSanitizer.clampNormalized(prefs[Keys.SFX_VOLUME] ?: 0.90f),
                uiVolume = SettingsSanitizer.clampNormalized(prefs[Keys.UI_VOLUME] ?: 0.70f),
                musicVolume = SettingsSanitizer.clampNormalized(prefs[Keys.MUSIC_VOLUME] ?: 0.50f),
                vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
                vibFire = SettingsSanitizer.clampNormalized(prefs[Keys.VIB_FIRE] ?: 0.85f),
                vibHit = SettingsSanitizer.clampNormalized(prefs[Keys.VIB_HIT] ?: 0.65f),
                vibReload = SettingsSanitizer.clampNormalized(prefs[Keys.VIB_RELOAD] ?: 0.50f),
                vibKill = SettingsSanitizer.clampNormalized(prefs[Keys.VIB_KILL] ?: 1.00f),
                vibDamage = SettingsSanitizer.clampNormalized(prefs[Keys.VIB_DAMAGE] ?: 0.90f),
                selectedWeaponId = prefs[Keys.SELECTED_WEAPON_ID] ?: "m416",
                selectedSkinId = prefs[Keys.SELECTED_SKIN_ID] ?: "standard",
                selectedGameMode = GameMode.fromId(prefs[Keys.SELECTED_GAME_MODE] ?: GameMode.SOLO.id),
                customMatchRule = prefs[Keys.CUSTOM_MATCH_RULE] ?: "STANDARD",
                lowResPreview480p = prefs[Keys.LOW_RES_PREVIEW_480P] ?: false,
                showAiHitboxSkeleton = prefs[Keys.SHOW_AI_HITBOX_SKELETON] ?: false,
            )
            val updated = transform(current)
            prefs[Keys.CALLSIGN] = SettingsSanitizer.sanitizeCallsign(updated.callsign)
            prefs[Keys.TEAM_PREF] = updated.teamPreference.name
            prefs[Keys.GRAPHICS_PRESET] = updated.graphicsPreset.name
            prefs[Keys.FPS_CAP] = SettingsSanitizer.clampFpsCap(updated.fpsCap)
            prefs[Keys.RENDER_MODE] = updated.renderMode.name
            prefs[Keys.SENSITIVITY] = SettingsSanitizer.clampSensitivity(updated.sensitivity)
            prefs[Keys.GYRO_ENABLED] = updated.gyroEnabled
            prefs[Keys.GYRO_SENSITIVITY] = SettingsSanitizer.clampSensitivity(updated.gyroSensitivity)
            prefs[Keys.AUTO_FIRE] = updated.autoFire
            prefs[Keys.AIM_ASSIST] = updated.aimAssist
            prefs[Keys.ARCORE_ENABLED] = updated.arCoreEnabled
            prefs[Keys.GPS_ENABLED] = updated.gpsEnabled
            prefs[Keys.TEAM_COLOR_TOLERANCE] = SettingsSanitizer.clampColorTolerance(updated.teamColorTolerance)
            prefs[Keys.MASTER_VOLUME] = SettingsSanitizer.clampNormalized(updated.masterVolume)
            prefs[Keys.SFX_VOLUME] = SettingsSanitizer.clampNormalized(updated.sfxVolume)
            prefs[Keys.UI_VOLUME] = SettingsSanitizer.clampNormalized(updated.uiVolume)
            prefs[Keys.MUSIC_VOLUME] = SettingsSanitizer.clampNormalized(updated.musicVolume)
            prefs[Keys.VIBRATION_ENABLED] = updated.vibrationEnabled
            prefs[Keys.VIB_FIRE] = SettingsSanitizer.clampNormalized(updated.vibFire)
            prefs[Keys.VIB_HIT] = SettingsSanitizer.clampNormalized(updated.vibHit)
            prefs[Keys.VIB_RELOAD] = SettingsSanitizer.clampNormalized(updated.vibReload)
            prefs[Keys.VIB_KILL] = SettingsSanitizer.clampNormalized(updated.vibKill)
            prefs[Keys.VIB_DAMAGE] = SettingsSanitizer.clampNormalized(updated.vibDamage)
            prefs[Keys.SELECTED_WEAPON_ID] = updated.selectedWeaponId
            prefs[Keys.SELECTED_SKIN_ID] = updated.selectedSkinId
            prefs[Keys.SELECTED_GAME_MODE] = updated.selectedGameMode.id
            prefs[Keys.CUSTOM_MATCH_RULE] = updated.customMatchRule
            prefs[Keys.LOW_RES_PREVIEW_480P] = updated.lowResPreview480p
            prefs[Keys.SHOW_AI_HITBOX_SKELETON] = updated.showAiHitboxSkeleton
        }
    }

    suspend fun resetDefaults() {
        context.armaxSettingsDataStore.edit { it.clear() }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, fallback: T): T {
        if (raw.isNullOrBlank()) return fallback
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(fallback)
    }
}
