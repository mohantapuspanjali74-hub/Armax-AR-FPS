package com.promyth74.armax.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.promyth74.armax.BuildConfig
import com.promyth74.armax.ar.ArCoreMode
import com.promyth74.armax.ar.RuntimeCapabilityProbe
import com.promyth74.armax.core.theme.TacticalAmber
import com.promyth74.armax.core.theme.TacticalBg
import com.promyth74.armax.core.theme.TacticalBorder
import com.promyth74.armax.core.theme.TacticalCrimson
import com.promyth74.armax.core.theme.TacticalCyan
import com.promyth74.armax.core.theme.TacticalGreen
import com.promyth74.armax.core.theme.TacticalInk
import com.promyth74.armax.core.theme.TacticalMuted
import com.promyth74.armax.core.theme.TacticalSurface
import com.promyth74.armax.core.ui.ArmaxEmblem
import com.promyth74.armax.core.ui.TacticalActionButton
import com.promyth74.armax.core.ui.TacticalBevelCard
import com.promyth74.armax.core.ui.TacticalStatusPill
import com.promyth74.armax.data.ArCorePreference
import com.promyth74.armax.data.ArmaxSettings
import com.promyth74.armax.data.GpsRadarMode
import com.promyth74.armax.data.GraphicsPreset
import com.promyth74.armax.data.GyroMode
import com.promyth74.armax.data.HapticLevel
import com.promyth74.armax.data.RenderMode
import com.promyth74.armax.data.SettingsSanitizer
import com.promyth74.armax.data.TeamPreference
import com.promyth74.armax.haptics.HapticsEngine

private enum class SettingsTab(
    val label: String,
    val icon: ImageVector,
    val accent: Color,
) {
    GRAPHICS("GRAPHICS", Icons.Rounded.Speed, TacticalCyan),
    CONTROLS("CONTROLS", Icons.Rounded.Tune, TacticalAmber),
    AR_GPS("AR & GPS", Icons.Rounded.GpsFixed, TacticalGreen),
    AUDIO("AUDIO", Icons.AutoMirrored.Rounded.VolumeUp, TacticalCyan),
    HAPTICS("HAPTICS", Icons.Rounded.Vibration, TacticalAmber),
    ABOUT("ABOUT", Icons.Rounded.Info, TacticalCyan),
}

/**
 * Complete tabbed BGMI / Free Fire style Settings screen:
 * Graphics & Performance, Controls & Sensitivity, AR & GPS, Audio,
 * Vibration / Haptics, and About & Credits.
 */
@Composable
fun SettingsScreen(
    settings: ArmaxSettings,
    onUpdate: ((ArmaxSettings) -> ArmaxSettings) -> Unit,
    onReset: () -> Unit,
    onOpenHudEditor: () -> Unit = {},
    onOpenCustomAssets: () -> Unit = {},
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val haptics = remember(context) { HapticsEngine(context) }
    val capabilities = remember(context) { RuntimeCapabilityProbe.inspect(context) }

    var activeTab by remember { mutableStateOf(SettingsTab.GRAPHICS) }
    var callsignDraft by remember(settings.callsign) { mutableStateOf(settings.callsign) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TacticalBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = TacticalCyan,
                    )
                }
                Column {
                    Text(
                        text = "SETTINGS",
                        style = MaterialTheme.typography.titleLarge,
                        color = TacticalInk,
                    )
                    Text(
                        text = "${settings.callsign} · ${settings.activeHudPreset.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TacticalMuted,
                    )
                }
            }
            IconButton(onClick = onReset) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = "Reset defaults",
                    tint = TacticalCrimson,
                )
            }
        }

        // Scrollable 6-Tab Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SettingsTab.entries.forEach { tab ->
                val isSelected = tab == activeTab
                Surface(
                    modifier = Modifier.clickable { activeTab = tab },
                    color = if (isSelected) tab.accent.copy(alpha = 0.20f) else TacticalSurface,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) tab.accent else TacticalBorder,
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = if (isSelected) tab.accent else TacticalMuted,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) tab.accent else TacticalMuted,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Tab Body
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (activeTab) {
                SettingsTab.GRAPHICS -> {
                    SettingsSection(title = "GRAPHICS & PERFORMANCE", accent = TacticalCyan) {
                        ChipSelectorRow(
                            label = "QUALITY PRESET",
                            options = listOf(GraphicsPreset.LOW, GraphicsPreset.BALANCED, GraphicsPreset.HIGH),
                            selected = if (settings.graphicsPreset == GraphicsPreset.ULTRA) GraphicsPreset.HIGH else settings.graphicsPreset,
                            labelOf = { it.label },
                            onSelect = { preset -> onUpdate { it.copy(graphicsPreset = preset) } },
                        )
                        ChipSelectorRow(
                            label = "FPS CAP",
                            options = SettingsSanitizer.CORE_FPS_CAPS,
                            selected = if (settings.fpsCap <= 45) 30 else 60,
                            labelOf = { "$it FPS" },
                            onSelect = { fps -> onUpdate { it.copy(fpsCap = fps) } },
                        )
                        ChipSelectorRow(
                            label = "CAMERA PREVIEW RESOLUTION",
                            options = listOf(false, true),
                            selected = settings.lowResPreview480p,
                            labelOf = { is480p -> if (is480p) "480P (LOW-END)" else "720P (STANDARD)" },
                            onSelect = { is480p -> onUpdate { it.copy(lowResPreview480p = is480p) } },
                        )
                        ChipSelectorRow(
                            label = "RENDERER ENGINE",
                            options = RenderMode.entries,
                            selected = settings.renderMode,
                            labelOf = {
                                when (it) {
                                    RenderMode.AUTO_3D_FALLBACK -> "AUTO"
                                    RenderMode.FORCE_3D_GLB -> "3D GLB"
                                    RenderMode.FORCE_25D -> "2.5D SPRITE"
                                }
                            },
                            onSelect = { mode -> onUpdate { it.copy(renderMode = mode) } },
                        )
                        TacticalToggleRow(
                            label = "THERMAL / ECO GUARD",
                            subtitle = "Auto-throttles MediaPipe AI FPS if device heats up (Android 11+)",
                            checked = settings.thermalEcoGuard,
                            onCheckedChange = { checked -> onUpdate { it.copy(thermalEcoGuard = checked) } },
                        )
                    }

                    SettingsSection(title = "OPERATOR PROFILE", accent = TacticalAmber) {
                        OutlinedTextField(
                            value = callsignDraft,
                            onValueChange = { callsignDraft = it.take(16) },
                            label = { Text("CALLSIGN") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = TacticalCyan,
                                unfocusedBorderColor = TacticalBorder,
                                focusedTextColor = TacticalInk,
                                unfocusedTextColor = TacticalInk,
                                focusedLabelColor = TacticalCyan,
                                unfocusedLabelColor = TacticalMuted,
                                cursorColor = TacticalAmber,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        TacticalActionButton(
                            label = "SAVE CALLSIGN",
                            onClick = { onUpdate { it.copy(callsign = callsignDraft) } },
                            accentColor = TacticalAmber,
                            filled = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        ChipSelectorRow(
                            label = "TEAM PREFERENCE",
                            options = TeamPreference.entries,
                            selected = settings.teamPreference,
                            labelOf = { it.label },
                            onSelect = { team -> onUpdate { it.copy(teamPreference = team) } },
                        )
                    }
                }

                SettingsTab.CONTROLS -> {
                    SettingsSection(title = "CUSTOM HUD LAYOUT", accent = TacticalAmber) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = "ACTIVE PRESET: ${settings.activeHudPreset.label}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TacticalInk,
                                )
                                Text(
                                    text = "13 draggable controls · 3 saveable claw layouts",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TacticalMuted,
                                )
                            }
                        }
                        TacticalActionButton(
                            label = "OPEN HUD EDITOR",
                            onClick = onOpenHudEditor,
                            icon = Icons.Rounded.DashboardCustomize,
                            accentColor = TacticalAmber,
                            filled = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    SettingsSection(title = "COMBAT CONTROLS", accent = TacticalCyan) {
                        ChipSelectorRow(
                            label = "GYROSCOPE",
                            options = GyroMode.entries,
                            selected = settings.gyroMode,
                            labelOf = { it.label },
                            onSelect = { mode -> onUpdate { it.copy(gyroMode = mode) } },
                        )
                        TacticalToggleRow(
                            label = "AUTO-FIRE",
                            subtitle = "Automatically fire when crosshair locks target",
                            checked = settings.autoFire,
                            onCheckedChange = { checked -> onUpdate { it.copy(autoFire = checked) } },
                        )
                        TacticalToggleRow(
                            label = "AIM ASSIST",
                            subtitle = "Magnetic cone assistance on mobile AR touch/gyro",
                            checked = settings.aimAssist,
                            onCheckedChange = { checked -> onUpdate { it.copy(aimAssist = checked) } },
                        )
                        if (settings.aimAssist) {
                            TacticalSliderRow(
                                label = "AIM ASSIST RADIUS",
                                value = settings.aimAssistRadius,
                                valueRange = 0.04f..0.30f,
                                display = "${(settings.aimAssistRadius * 100).toInt()}%",
                                accent = TacticalCyan,
                                onValueChange = { v -> onUpdate { it.copy(aimAssistRadius = v) } },
                            )
                        }
                    }

                    SettingsSection(title = "SENSITIVITY TUNING", accent = TacticalAmber) {
                        TacticalSliderRow(
                            label = "CAMERA",
                            value = settings.sensitivity,
                            valueRange = 0.2f..2.5f,
                            display = String.format("%.2fx", settings.sensitivity),
                            accent = TacticalCyan,
                            onValueChange = { v -> onUpdate { it.copy(sensitivity = v) } },
                        )
                        TacticalSliderRow(
                            label = "ADS (IRON / RED DOT)",
                            value = settings.adsSensitivity,
                            valueRange = 0.2f..2.5f,
                            display = String.format("%.2fx", settings.adsSensitivity),
                            accent = TacticalCyan,
                            onValueChange = { v -> onUpdate { it.copy(adsSensitivity = v) } },
                        )
                        TacticalSliderRow(
                            label = "4X SCOPE",
                            value = settings.scope4xSensitivity,
                            valueRange = 0.2f..2.5f,
                            display = String.format("%.2fx", settings.scope4xSensitivity),
                            accent = TacticalAmber,
                            onValueChange = { v -> onUpdate { it.copy(scope4xSensitivity = v) } },
                        )
                        TacticalSliderRow(
                            label = "8X SCOPE",
                            value = settings.scope8xSensitivity,
                            valueRange = 0.2f..2.5f,
                            display = String.format("%.2fx", settings.scope8xSensitivity),
                            accent = TacticalAmber,
                            onValueChange = { v -> onUpdate { it.copy(scope8xSensitivity = v) } },
                        )
                        if (settings.gyroMode != GyroMode.OFF) {
                            TacticalSliderRow(
                                label = "GYROSCOPE SENSITIVITY",
                                value = settings.gyroSensitivity,
                                valueRange = 0.2f..2.5f,
                                display = String.format("%.2fx", settings.gyroSensitivity),
                                accent = TacticalGreen,
                                onValueChange = { v -> onUpdate { it.copy(gyroSensitivity = v) } },
                            )
                        }
                    }
                }

                SettingsTab.AR_GPS -> {
                    SettingsSection(title = "ARCORE & TRACKING", accent = TacticalGreen) {
                        val badgeColor = when (capabilities.arCoreMode) {
                            ArCoreMode.SUPPORTED_INSTALLED -> TacticalGreen
                            ArCoreMode.SUPPORTED_NEEDS_INSTALL -> TacticalAmber
                            ArCoreMode.UNSUPPORTED_FALLBACK -> TacticalCyan
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "HARDWARE STATUS",
                                style = MaterialTheme.typography.labelSmall,
                                color = TacticalMuted,
                            )
                            TacticalStatusPill(
                                text = capabilities.arCoreMode.label.uppercase(),
                                accentColor = badgeColor,
                            )
                        }
                        ChipSelectorRow(
                            label = "ARCORE MODE (OPTIONAL)",
                            options = ArCorePreference.entries,
                            selected = settings.arCorePreference,
                            labelOf = { it.label },
                            onSelect = { pref -> onUpdate { it.copy(arCorePreference = pref) } },
                        )
                        TacticalToggleRow(
                            label = "DEBUG AI HITBOX SKELETON",
                            subtitle = "Draw live MediaPipe head & torso hit polygons",
                            checked = settings.showAiHitboxSkeleton,
                            onCheckedChange = { checked -> onUpdate { it.copy(showAiHitboxSkeleton = checked) } },
                        )
                    }

                    SettingsSection(title = "GPS RADAR & TEAM DETECTION", accent = TacticalCyan) {
                        ChipSelectorRow(
                            label = "GPS RADAR",
                            options = GpsRadarMode.entries,
                            selected = settings.gpsRadarMode,
                            labelOf = { it.label },
                            onSelect = { mode -> onUpdate { it.copy(gpsRadarMode = mode) } },
                        )
                        Text(
                            text = "GPS is optional and works offline via GNSS satellites. Compass Only mode runs indoors with 3DoF sensors.",
                            style = MaterialTheme.typography.labelSmall,
                            color = TacticalMuted,
                        )
                        TacticalSliderRow(
                            label = "TEAM HSV FRIENDLY-FIRE TOLERANCE",
                            value = settings.teamColorTolerance,
                            valueRange = 0.05f..0.60f,
                            display = "${(settings.teamColorTolerance * 100).toInt()}%",
                            accent = TacticalAmber,
                            onValueChange = { v -> onUpdate { it.copy(teamColorTolerance = v) } },
                        )
                    }
                }

                SettingsTab.AUDIO -> {
                    SettingsSection(title = "VOLUME MIXER", accent = TacticalCyan) {
                        TacticalSliderRow("MASTER", settings.masterVolume, 0f..1f, "${(settings.masterVolume * 100).toInt()}%", TacticalCyan) { v ->
                            onUpdate { it.copy(masterVolume = v) }
                        }
                        TacticalSliderRow("SFX (GUNFIRE & IMPACTS)", settings.sfxVolume, 0f..1f, "${(settings.sfxVolume * 100).toInt()}%", TacticalAmber) { v ->
                            onUpdate { it.copy(sfxVolume = v) }
                        }
                        TacticalSliderRow("BGM (MUSIC)", settings.musicVolume, 0f..1f, "${(settings.musicVolume * 100).toInt()}%", TacticalCyan) { v ->
                            onUpdate { it.copy(musicVolume = v) }
                        }
                        TacticalSliderRow("UI CLICKS", settings.uiVolume, 0f..1f, "${(settings.uiVolume * 100).toInt()}%", TacticalMuted) { v ->
                            onUpdate { it.copy(uiVolume = v) }
                        }
                    }

                    SettingsSection(title = "CUSTOM AUDIO STUDIO", accent = TacticalAmber) {
                        Text(
                            text = "Import custom loading backgrounds, weapon skins, and audio clips directly into offline device storage.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TacticalMuted,
                        )
                        TacticalActionButton(
                            label = "OPEN CUSTOM AUDIO STUDIO",
                            onClick = onOpenCustomAssets,
                            icon = Icons.Rounded.GraphicEq,
                            accentColor = TacticalAmber,
                            filled = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                SettingsTab.HAPTICS -> {
                    SettingsSection(title = "VIBRATION / HAPTICS", accent = TacticalAmber) {
                        TacticalToggleRow(
                            label = "MASTER VIBRATION",
                            subtitle = "Android 11+ waveform feedback with live preview taps",
                            checked = settings.vibrationEnabled,
                            onCheckedChange = { checked -> onUpdate { it.copy(vibrationEnabled = checked) } },
                        )
                        if (settings.vibrationEnabled) {
                            HapticLevelSelector(
                                label = "GUNFIRE",
                                selected = HapticLevel.fromFactor(settings.vibFire),
                                accent = TacticalAmber,
                                onSelect = { level ->
                                    haptics.previewLevel(level)
                                    onUpdate { it.copy(vibFire = level.factor) }
                                },
                            )
                            HapticLevelSelector(
                                label = "HIT CONFIRM",
                                selected = HapticLevel.fromFactor(settings.vibHit),
                                accent = TacticalCyan,
                                onSelect = { level ->
                                    haptics.previewLevel(level)
                                    onUpdate { it.copy(vibHit = level.factor) }
                                },
                            )
                            HapticLevelSelector(
                                label = "HEADSHOT",
                                selected = HapticLevel.fromFactor(settings.vibKill),
                                accent = TacticalGreen,
                                onSelect = { level ->
                                    haptics.previewLevel(level)
                                    onUpdate { it.copy(vibKill = level.factor) }
                                },
                            )
                            HapticLevelSelector(
                                label = "DAMAGE TAKEN",
                                selected = HapticLevel.fromFactor(settings.vibDamage),
                                accent = TacticalCrimson,
                                onSelect = { level ->
                                    haptics.previewLevel(level)
                                    onUpdate { it.copy(vibDamage = level.factor) }
                                },
                            )
                            HapticLevelSelector(
                                label = "EXPLOSIONS (RPG-7)",
                                selected = HapticLevel.fromFactor(settings.vibExplosion),
                                accent = TacticalAmber,
                                onSelect = { level ->
                                    haptics.previewLevel(level)
                                    onUpdate { it.copy(vibExplosion = level.factor) }
                                },
                            )
                        }
                    }
                }

                SettingsTab.ABOUT -> {
                    SettingsSection(title = "ABOUT ARMAX", accent = TacticalCyan) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ArmaxEmblem(size = 72.dp)
                            Text(
                                text = "ARMAX",
                                style = MaterialTheme.typography.headlineMedium,
                                color = TacticalInk,
                            )
                            TacticalStatusPill(
                                text = "VERSION ${BuildConfig.VERSION_NAME}",
                                accentColor = TacticalCyan,
                            )
                            Text(
                                text = "Created by promyth 74",
                                style = MaterialTheme.typography.titleMedium,
                                color = TacticalAmber,
                            )
                            Text(
                                text = "Offline AR FPS · LAN Multiplayer · Android 11–15 (API 30–35)",
                                style = MaterialTheme.typography.labelSmall,
                                color = TacticalMuted,
                            )
                        }
                    }

                    SettingsSection(title = "OPEN-SOURCE ATTRIBUTIONS", accent = TacticalAmber) {
                        AttributionLine("android/camera-samples", "CameraX Compose viewfinder & backpressure")
                        AttributionLine("MediaPipe Tasks Vision", "Offline pose landmark hit detection")
                        AttributionLine("Google Filament", "Real-time translucent 3D GLB rendering")
                        AttributionLine("Google ARCore SDK", "Optional 6DoF tracking & fallback probe")
                        AttributionLine("ZXing Android Embedded", "Offline QR code room pairing")
                        AttributionLine("Kenney / Quaternius CC0", "Starter weapon, drone & zombie GLB assets")
                        AttributionLine("Play Services Location", "Optional offline GNSS satellite radar")
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}

@Composable
private fun AttributionLine(name: String, role: String) {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(text = name, style = MaterialTheme.typography.bodyMedium, color = TacticalInk)
        Text(text = role, style = MaterialTheme.typography.labelSmall, color = TacticalMuted)
    }
}

@Composable
private fun SettingsSection(
    title: String,
    accent: Color,
    content: @Composable ColumnScope.() -> Unit,
) {
    TacticalBevelCard(
        accentColor = accent,
        cutPx = 14f,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = accent,
            )
            content()
        }
    }
}

@Composable
private fun TacticalToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium, color = TacticalInk)
            if (subtitle != null) {
                Text(text = subtitle, style = MaterialTheme.typography.labelSmall, color = TacticalMuted)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = TacticalBg,
                checkedTrackColor = TacticalCyan,
                uncheckedThumbColor = TacticalMuted,
                uncheckedTrackColor = TacticalSurface,
                uncheckedBorderColor = TacticalBorder,
            ),
        )
    }
}

@Composable
private fun TacticalSliderRow(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    display: String,
    accent: Color,
    onValueChange: (Float) -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = TacticalMuted)
            Text(text = display, style = MaterialTheme.typography.labelSmall, color = accent)
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = TacticalBorder,
            ),
        )
    }
}

@Composable
private fun HapticLevelSelector(
    label: String,
    selected: HapticLevel,
    accent: Color,
    onSelect: (HapticLevel) -> Unit,
) {
    ChipSelectorRow(
        label = label,
        options = HapticLevel.entries,
        selected = selected,
        labelOf = { it.label },
        accent = accent,
        onSelect = onSelect,
    )
}

@Composable
private fun <T> ChipSelectorRow(
    label: String,
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    accent: Color = TacticalCyan,
    onSelect: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TacticalMuted)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            options.forEach { option ->
                val isSelected = option == selected
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelect(option) },
                    color = if (isSelected) accent.copy(alpha = 0.2f) else TacticalSurface,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, if (isSelected) accent else TacticalBorder),
                ) {
                    Text(
                        text = labelOf(option),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) accent else TacticalMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 7.dp),
                    )
                }
            }
        }
    }
}
