package com.promyth74.armax.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.RestartAlt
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
import androidx.compose.ui.unit.dp
import com.promyth74.armax.core.theme.TacticalAmber
import com.promyth74.armax.core.theme.TacticalBg
import com.promyth74.armax.core.theme.TacticalBorder
import com.promyth74.armax.core.theme.TacticalCrimson
import com.promyth74.armax.core.theme.TacticalCyan
import com.promyth74.armax.core.theme.TacticalInk
import com.promyth74.armax.core.theme.TacticalMuted
import com.promyth74.armax.core.theme.TacticalSurface
import com.promyth74.armax.core.ui.TacticalActionButton
import com.promyth74.armax.core.ui.TacticalBevelCard
import com.promyth74.armax.data.ArmaxSettings
import com.promyth74.armax.data.GraphicsPreset
import com.promyth74.armax.data.RenderMode
import com.promyth74.armax.data.SettingsSanitizer
import com.promyth74.armax.data.TeamPreference

@Composable
fun SettingsScreen(
    settings: ArmaxSettings,
    onUpdate: ((ArmaxSettings) -> ArmaxSettings) -> Unit,
    onReset: () -> Unit,
    onBack: () -> Unit,
) {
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
                .padding(horizontal = 8.dp, vertical = 10.dp),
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
                Text(
                    text = "SETTINGS & PROFILE",
                    style = MaterialTheme.typography.titleLarge,
                    color = TacticalInk,
                )
            }
            IconButton(onClick = onReset) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = "Reset defaults",
                    tint = TacticalCrimson,
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Profile & Team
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
                TacticalSliderRow(
                    label = "TEAM COLOR TOLERANCE",
                    value = settings.teamColorTolerance,
                    valueRange = 0.05f..0.60f,
                    display = "${(settings.teamColorTolerance * 100).toInt()}%",
                    accent = TacticalAmber,
                    onValueChange = { v -> onUpdate { it.copy(teamColorTolerance = v) } },
                )
            }

            // Graphics & Rendering
            SettingsSection(title = "GRAPHICS & RENDERING", accent = TacticalCyan) {
                ChipSelectorRow(
                    label = "GRAPHICS PRESET",
                    options = GraphicsPreset.entries,
                    selected = settings.graphicsPreset,
                    labelOf = { it.label },
                    onSelect = { preset -> onUpdate { it.copy(graphicsPreset = preset) } },
                )
                ChipSelectorRow(
                    label = "FPS CAP",
                    options = SettingsSanitizer.ALLOWED_FPS_CAPS,
                    selected = settings.fpsCap,
                    labelOf = { "${it} FPS" },
                    onSelect = { fps -> onUpdate { it.copy(fpsCap = fps) } },
                )
                ChipSelectorRow(
                    label = "3D / 2.5D RENDER MODE",
                    options = RenderMode.entries,
                    selected = settings.renderMode,
                    labelOf = { it.label },
                    onSelect = { mode -> onUpdate { it.copy(renderMode = mode) } },
                )
                TacticalToggleRow(
                    label = "LOW-END 480P CAMERA PREVIEW",
                    checked = settings.lowResPreview480p,
                    onCheckedChange = { checked -> onUpdate { it.copy(lowResPreview480p = checked) } },
                )
            }

            // Controls & Aim
            SettingsSection(title = "CONTROLS & AIM", accent = TacticalCyan) {
                TacticalSliderRow(
                    label = "AIM SENSITIVITY",
                    value = settings.sensitivity,
                    valueRange = 0.2f..2.5f,
                    display = String.format("%.2fx", settings.sensitivity),
                    accent = TacticalCyan,
                    onValueChange = { v -> onUpdate { it.copy(sensitivity = v) } },
                )
                TacticalToggleRow(
                    label = "GYROSCOPE AIM",
                    checked = settings.gyroEnabled,
                    onCheckedChange = { checked -> onUpdate { it.copy(gyroEnabled = checked) } },
                )
                if (settings.gyroEnabled) {
                    TacticalSliderRow(
                        label = "GYRO SENSITIVITY",
                        value = settings.gyroSensitivity,
                        valueRange = 0.2f..2.5f,
                        display = String.format("%.2fx", settings.gyroSensitivity),
                        accent = TacticalCyan,
                        onValueChange = { v -> onUpdate { it.copy(gyroSensitivity = v) } },
                    )
                }
                TacticalToggleRow(
                    label = "AUTO-FIRE",
                    checked = settings.autoFire,
                    onCheckedChange = { checked -> onUpdate { it.copy(autoFire = checked) } },
                )
                TacticalToggleRow(
                    label = "AIM ASSIST",
                    checked = settings.aimAssist,
                    onCheckedChange = { checked -> onUpdate { it.copy(aimAssist = checked) } },
                )
            }

            // Optional Sensors
            SettingsSection(title = "AR & SENSORS (OPTIONAL)", accent = TacticalAmber) {
                TacticalToggleRow(
                    label = "ARCORE TRACKING (OPTIONAL)",
                    checked = settings.arCoreEnabled,
                    onCheckedChange = { checked -> onUpdate { it.copy(arCoreEnabled = checked) } },
                )
                TacticalToggleRow(
                    label = "GPS CALIBRATION (RECOMMENDED)",
                    checked = settings.gpsEnabled,
                    onCheckedChange = { checked -> onUpdate { it.copy(gpsEnabled = checked) } },
                )
                TacticalToggleRow(
                    label = "SHOW AI HITBOX SKELETON",
                    checked = settings.showAiHitboxSkeleton,
                    onCheckedChange = { checked -> onUpdate { it.copy(showAiHitboxSkeleton = checked) } },
                )
            }

            // Audio Volumes
            SettingsSection(title = "AUDIO VOLUMES", accent = TacticalCyan) {
                TacticalSliderRow("MASTER", settings.masterVolume, 0f..1f, "${(settings.masterVolume * 100).toInt()}%", TacticalCyan) { v ->
                    onUpdate { it.copy(masterVolume = v) }
                }
                TacticalSliderRow("SFX", settings.sfxVolume, 0f..1f, "${(settings.sfxVolume * 100).toInt()}%", TacticalCyan) { v ->
                    onUpdate { it.copy(sfxVolume = v) }
                }
                TacticalSliderRow("UI", settings.uiVolume, 0f..1f, "${(settings.uiVolume * 100).toInt()}%", TacticalCyan) { v ->
                    onUpdate { it.copy(uiVolume = v) }
                }
                TacticalSliderRow("MUSIC", settings.musicVolume, 0f..1f, "${(settings.musicVolume * 100).toInt()}%", TacticalCyan) { v ->
                    onUpdate { it.copy(musicVolume = v) }
                }
            }

            // Per-event Haptics
            SettingsSection(title = "PER-EVENT VIBRATION", accent = TacticalAmber) {
                TacticalToggleRow(
                    label = "ENABLE HAPTICS",
                    checked = settings.vibrationEnabled,
                    onCheckedChange = { checked -> onUpdate { it.copy(vibrationEnabled = checked) } },
                )
                if (settings.vibrationEnabled) {
                    TacticalSliderRow("FIRE", settings.vibFire, 0f..1f, "${(settings.vibFire * 100).toInt()}%", TacticalAmber) { v ->
                        onUpdate { it.copy(vibFire = v) }
                    }
                    TacticalSliderRow("HIT MARKER", settings.vibHit, 0f..1f, "${(settings.vibHit * 100).toInt()}%", TacticalAmber) { v ->
                        onUpdate { it.copy(vibHit = v) }
                    }
                    TacticalSliderRow("RELOAD", settings.vibReload, 0f..1f, "${(settings.vibReload * 100).toInt()}%", TacticalAmber) { v ->
                        onUpdate { it.copy(vibReload = v) }
                    }
                    TacticalSliderRow("KILL", settings.vibKill, 0f..1f, "${(settings.vibKill * 100).toInt()}%", TacticalAmber) { v ->
                        onUpdate { it.copy(vibKill = v) }
                    }
                    TacticalSliderRow("DAMAGE TAKEN", settings.vibDamage, 0f..1f, "${(settings.vibDamage * 100).toInt()}%", TacticalCrimson) { v ->
                        onUpdate { it.copy(vibDamage = v) }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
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
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = TacticalInk)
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
private fun <T> ChipSelectorRow(
    label: String,
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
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
                    color = if (isSelected) TacticalCyan.copy(alpha = 0.2f) else TacticalSurface,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, if (isSelected) TacticalCyan else TacticalBorder),
                ) {
                    Text(
                        text = labelOf(option),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) TacticalCyan else TacticalMuted,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 7.dp),
                    )
                }
            }
        }
    }
}
