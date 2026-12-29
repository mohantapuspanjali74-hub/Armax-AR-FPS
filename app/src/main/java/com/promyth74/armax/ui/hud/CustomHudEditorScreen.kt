package com.promyth74.armax.ui.hud

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.promyth74.armax.core.theme.TacticalAmber
import com.promyth74.armax.core.theme.TacticalBg
import com.promyth74.armax.core.theme.TacticalBorder
import com.promyth74.armax.core.theme.TacticalCrimson
import com.promyth74.armax.core.theme.TacticalCyan
import com.promyth74.armax.core.theme.TacticalGreen
import com.promyth74.armax.core.theme.TacticalInk
import com.promyth74.armax.core.theme.TacticalMuted
import com.promyth74.armax.core.theme.TacticalSurface
import com.promyth74.armax.core.theme.TacticalSurfaceGlass
import com.promyth74.armax.core.ui.TacticalActionButton
import com.promyth74.armax.core.ui.TacticalBevelCard
import com.promyth74.armax.core.ui.TacticalStatusPill
import com.promyth74.armax.data.ArmaxSettings
import com.promyth74.armax.hud.AllHudPresets
import com.promyth74.armax.hud.HudElementConfig
import com.promyth74.armax.hud.HudElementId
import com.promyth74.armax.hud.HudLayoutPresets
import com.promyth74.armax.hud.HudLayoutProfile
import com.promyth74.armax.hud.HudPresetSlot

/**
 * Fullscreen BGMI / Free Fire style interactive Custom HUD Editor.
 *
 * - Tap any of the 13 HUD elements to select and drag its position across the tactical grid.
 * - Adjust Scale (`50%–180%`) and Opacity (`20%–100%`) per element.
 * - Manage 3 saveable presets: `2-FINGER`, `3-FINGER CLAW`, and `4-FINGER CLAW`.
 * - Full Undo stack + Reset to Default + persistent Save to DataStore.
 */
@Composable
fun CustomHudEditorScreen(
    settings: ArmaxSettings,
    onSaveLayout: (HudPresetSlot, AllHudPresets) -> Unit,
    onBack: () -> Unit,
) {
    var allPresets by remember(settings.hudLayoutsJson) {
        mutableStateOf(settings.currentHudPresets())
    }
    var activeSlot by remember(settings.activeHudPreset) {
        mutableStateOf(settings.activeHudPreset)
    }
    var activeProfile by remember(activeSlot) {
        mutableStateOf(allPresets.profileFor(activeSlot))
    }
    var selectedId by remember { mutableStateOf(HudElementId.FIRE_RIGHT) }
    var inspectorExpanded by remember { mutableStateOf(true) }
    var savedBannerVisible by remember { mutableStateOf(false) }

    val undoStack = remember { mutableStateListOf<HudLayoutProfile>() }

    fun pushUndoSnapshot() {
        if (undoStack.size >= 30) {
            undoStack.removeAt(0)
        }
        undoStack.add(activeProfile)
    }

    fun commitProfile(updated: HudLayoutProfile) {
        activeProfile = updated
        allPresets = allPresets.withProfile(updated)
        savedBannerVisible = false
    }

    fun switchPreset(target: HudPresetSlot) {
        if (target == activeSlot) return
        allPresets = allPresets.withProfile(activeProfile)
        undoStack.clear()
        activeSlot = target
        activeProfile = allPresets.profileFor(target)
        savedBannerVisible = false
    }

    val selectedConfig = activeProfile.configFor(selectedId)
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(TacticalBg),
    ) {
        val parentW = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val parentH = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

        // Tactical preview grid & subtle center crosshair
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 48.dp.toPx()
            val gridColor = TacticalCyan.copy(alpha = 0.08f)
            var x = 0f
            while (x <= size.width) {
                drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                x += step
            }
            var y = 0f
            while (y <= size.height) {
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                y += step
            }
            val cx = size.width / 2f
            val cy = size.height / 2f
            // Center symmetry guides
            drawLine(TacticalAmber.copy(alpha = 0.16f), Offset(cx, 0f), Offset(cx, size.height), strokeWidth = 1.5f)
            drawLine(TacticalAmber.copy(alpha = 0.16f), Offset(0f, cy), Offset(size.width, cy), strokeWidth = 1.5f)
            // Faint crosshair preview
            drawCircle(TacticalCyan.copy(alpha = 0.35f), radius = 18.dp.toPx(), center = Offset(cx, cy))
            drawCircle(TacticalAmber.copy(alpha = 0.70f), radius = 2.5.dp.toPx(), center = Offset(cx, cy))
        }

        // Render all 13 draggable, selectable, scaled & faded HUD elements
        HudElementId.entries.forEach { elementId ->
            val config = activeProfile.configFor(elementId)
            val isSelected = elementId == selectedId
            val currentConfig by rememberUpdatedState(config)
            val currentProfile by rememberUpdatedState(activeProfile)
            val currentW by rememberUpdatedState(parentW)
            val currentH by rememberUpdatedState(parentH)

            HudAnchorBox(
                config = config,
                parentWidthPx = parentW,
                parentHeightPx = parentH,
            ) {
                Box(
                    modifier = Modifier
                        .clickable { selectedId = elementId }
                        .pointerInput(elementId) {
                            detectDragGestures(
                                onDragStart = {
                                    selectedId = elementId
                                    pushUndoSnapshot()
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    // Compensate drag vector when element is scaled by HudAnchorBox
                                    val scaledDx = (dragAmount.x * currentConfig.scale) / currentW
                                    val scaledDy = (dragAmount.y * currentConfig.scale) / currentH
                                    val moved = currentConfig.copy(
                                        xNorm = currentConfig.xNorm + scaledDx,
                                        yNorm = currentConfig.yNorm + scaledDy,
                                    ).clamped()
                                    commitProfile(currentProfile.withUpdated(moved))
                                },
                            )
                        },
                ) {
                    HudPreviewElement(
                        id = elementId,
                        isSelected = isSelected,
                    )
                }
            }
        }

        // Top compact floating bar (Back, Preset Badge, Collapse Inspector Eye Toggle)
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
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
                TacticalStatusPill(
                    text = if (savedBannerVisible) "SAVED · ${activeSlot.label}" else "HUD EDITOR · ${activeSlot.label}",
                    accentColor = if (savedBannerVisible) TacticalGreen else TacticalAmber,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                IconButton(
                    onClick = { inspectorExpanded = !inspectorExpanded },
                ) {
                    Icon(
                        imageVector = if (inspectorExpanded) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = if (inspectorExpanded) "Hide Inspector" else "Show Inspector",
                        tint = TacticalCyan,
                    )
                }
            }
        }

        // Collapsible Tactical Inspector Card
        if (inspectorExpanded) {
            TacticalBevelCard(
                accentColor = TacticalCyan,
                cutPx = 14f,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = selectedId.label.uppercase(),
                                style = MaterialTheme.typography.titleMedium,
                                color = TacticalAmber,
                            )
                            Text(
                                text = "X ${(selectedConfig.xNorm * 100).toInt()}%  ·  Y ${(selectedConfig.yNorm * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = TacticalMuted,
                            )
                        }
                        Text(
                            text = "DRAG TO MOVE",
                            style = MaterialTheme.typography.labelSmall,
                            color = TacticalCyan,
                        )
                    }

                    // 3 Saveable Preset Chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        HudPresetSlot.entries.forEach { slot ->
                            val active = slot == activeSlot
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { switchPreset(slot) },
                                color = if (active) TacticalAmber.copy(alpha = 0.22f) else TacticalSurface,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(
                                    width = if (active) 1.5.dp else 1.dp,
                                    color = if (active) TacticalAmber else TacticalBorder,
                                ),
                            ) {
                                Text(
                                    text = slot.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) TacticalAmber else TacticalMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 7.dp),
                                )
                            }
                        }
                    }

                    // Scale Slider (50% - 180%)
                    EditorSlider(
                        label = "SCALE",
                        value = selectedConfig.scale,
                        valueRange = HudElementConfig.MIN_SCALE..HudElementConfig.MAX_SCALE,
                        display = "${(selectedConfig.scale * 100).toInt()}%",
                        accent = TacticalCyan,
                        onChangeStarted = { pushUndoSnapshot() },
                        onValueChange = { scale ->
                            commitProfile(activeProfile.withUpdated(selectedConfig.copy(scale = scale)))
                        },
                    )

                    // Opacity Slider (20% - 100%)
                    EditorSlider(
                        label = "OPACITY",
                        value = selectedConfig.opacity,
                        valueRange = HudElementConfig.MIN_OPACITY..HudElementConfig.MAX_OPACITY,
                        display = "${(selectedConfig.opacity * 100).toInt()}%",
                        accent = TacticalAmber,
                        onChangeStarted = { pushUndoSnapshot() },
                        onValueChange = { opacity ->
                            commitProfile(activeProfile.withUpdated(selectedConfig.copy(opacity = opacity)))
                        },
                    )

                    // Undo / Reset / Save action row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TacticalActionButton(
                            label = "UNDO",
                            onClick = {
                                if (undoStack.isNotEmpty()) {
                                    val prev = undoStack.removeAt(undoStack.lastIndex)
                                    commitProfile(prev)
                                }
                            },
                            icon = Icons.AutoMirrored.Rounded.Undo,
                            accentColor = if (undoStack.isNotEmpty()) TacticalCyan else TacticalMuted,
                            filled = false,
                            modifier = Modifier.weight(1f),
                        )
                        TacticalActionButton(
                            label = "RESET",
                            onClick = {
                                pushUndoSnapshot()
                                commitProfile(HudLayoutPresets.defaultFor(activeSlot))
                            },
                            icon = Icons.Rounded.RestartAlt,
                            accentColor = TacticalCrimson,
                            filled = false,
                            modifier = Modifier.weight(1f),
                        )
                        TacticalActionButton(
                            label = "SAVE",
                            onClick = {
                                val updatedAll = allPresets.withProfile(activeProfile)
                                allPresets = updatedAll
                                onSaveLayout(activeSlot, updatedAll)
                                savedBannerVisible = true
                            },
                            icon = Icons.Rounded.Save,
                            accentColor = TacticalGreen,
                            filled = true,
                            modifier = Modifier.weight(1.1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    display: String,
    accent: Color,
    onChangeStarted: () -> Unit,
    onValueChange: (Float) -> Unit,
) {
    var snapshotTaken by remember { mutableStateOf(false) }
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
            onValueChange = { next ->
                if (!snapshotTaken) {
                    snapshotTaken = true
                    onChangeStarted()
                }
                onValueChange(next)
            },
            onValueChangeFinished = { snapshotTaken = false },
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
private fun HudPreviewElement(
    id: HudElementId,
    isSelected: Boolean,
) {
    val borderColor = if (isSelected) TacticalCyan else TacticalBorder
    val borderWidth = if (isSelected) 2.dp else 1.dp

    when (id) {
        HudElementId.FIRE_LEFT, HudElementId.FIRE_RIGHT -> {
            Surface(
                modifier = Modifier.size(60.dp),
                shape = CircleShape,
                color = TacticalAmber.copy(alpha = if (isSelected) 0.32f else 0.20f),
                border = BorderStroke(borderWidth, if (isSelected) TacticalCyan else TacticalAmber),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(Icons.Rounded.GpsFixed, contentDescription = id.label, tint = TacticalAmber, modifier = Modifier.size(22.dp))
                    Text(id.shortLabel, style = MaterialTheme.typography.labelSmall, color = TacticalInk, maxLines = 1)
                }
            }
        }
        HudElementId.SCOPE_ADS -> {
            Surface(
                modifier = Modifier.size(48.dp),
                shape = CircleShape,
                color = TacticalGreen.copy(alpha = 0.20f),
                border = BorderStroke(borderWidth, if (isSelected) TacticalCyan else TacticalGreen),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(Icons.Rounded.CenterFocusStrong, contentDescription = id.label, tint = TacticalGreen, modifier = Modifier.size(18.dp))
                    Text(id.shortLabel, style = MaterialTheme.typography.labelSmall, color = TacticalInk, maxLines = 1)
                }
            }
        }
        HudElementId.RELOAD -> {
            Surface(
                modifier = Modifier.size(46.dp),
                shape = CircleShape,
                color = TacticalSurfaceGlass,
                border = BorderStroke(borderWidth, if (isSelected) TacticalCyan else TacticalCyan.copy(alpha = 0.65f)),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = id.label, tint = TacticalCyan, modifier = Modifier.size(18.dp))
                    Text(id.shortLabel, style = MaterialTheme.typography.labelSmall, color = TacticalInk, maxLines = 1)
                }
            }
        }
        HudElementId.CORNER_RADAR -> {
            Surface(
                modifier = Modifier.size(72.dp),
                shape = CircleShape,
                color = TacticalSurfaceGlass,
                border = BorderStroke(borderWidth, borderColor),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(Icons.Rounded.Radar, contentDescription = id.label, tint = TacticalCyan, modifier = Modifier.size(22.dp))
                    Text(id.shortLabel, style = MaterialTheme.typography.labelSmall, color = TacticalCyan, maxLines = 1)
                }
            }
        }
        HudElementId.TOP_COMPASS -> {
            Surface(
                modifier = Modifier
                    .width(210.dp)
                    .height(26.dp),
                shape = RoundedCornerShape(4.dp),
                color = TacticalSurfaceGlass,
                border = BorderStroke(borderWidth, borderColor),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("NW · N · NE · E  [COMPASS]", style = MaterialTheme.typography.labelSmall, color = TacticalAmber, maxLines = 1)
                }
            }
        }
        HudElementId.HP_ARMOR_BAR -> {
            Surface(
                modifier = Modifier
                    .width(196.dp)
                    .height(26.dp),
                shape = RoundedCornerShape(6.dp),
                color = TacticalSurfaceGlass,
                border = BorderStroke(borderWidth, borderColor),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("HP 100 · ARMOR 80", style = MaterialTheme.typography.labelSmall, color = TacticalGreen, maxLines = 1)
                }
            }
        }
        HudElementId.KILL_FEED -> {
            Surface(
                modifier = Modifier
                    .width(138.dp)
                    .height(34.dp),
                shape = RoundedCornerShape(6.dp),
                color = TacticalSurfaceGlass,
                border = BorderStroke(borderWidth, borderColor),
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                    Text("KILL FEED · WAVE", style = MaterialTheme.typography.labelSmall, color = TacticalCrimson, maxLines = 1)
                }
            }
        }
        HudElementId.MEDKIT_WHEEL -> {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = TacticalGreen.copy(alpha = 0.22f),
                border = BorderStroke(borderWidth, if (isSelected) TacticalCyan else TacticalGreen),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Rounded.MedicalServices, contentDescription = id.label, tint = TacticalGreen, modifier = Modifier.size(16.dp))
                    Text(id.shortLabel, style = MaterialTheme.typography.labelSmall, color = TacticalInk, maxLines = 1)
                }
            }
        }
        HudElementId.REVIVE_RECALL -> {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = TacticalCrimson.copy(alpha = 0.22f),
                border = BorderStroke(borderWidth, if (isSelected) TacticalCyan else TacticalCrimson),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Rounded.LocalHospital, contentDescription = id.label, tint = TacticalAmber, modifier = Modifier.size(16.dp))
                    Text(id.shortLabel, style = MaterialTheme.typography.labelSmall, color = TacticalInk, maxLines = 1)
                }
            }
        }
        HudElementId.WEAPON_SLOT_1,
        HudElementId.WEAPON_SLOT_2,
        HudElementId.WEAPON_SLOT_3,
        -> {
            Surface(
                modifier = Modifier
                    .width(74.dp)
                    .height(34.dp),
                shape = RoundedCornerShape(6.dp),
                color = TacticalSurfaceGlass,
                border = BorderStroke(borderWidth, if (isSelected) TacticalCyan else TacticalAmber.copy(alpha = 0.7f)),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(id.shortLabel, style = MaterialTheme.typography.labelSmall, color = TacticalAmber, maxLines = 1)
                }
            }
        }
    }
}
