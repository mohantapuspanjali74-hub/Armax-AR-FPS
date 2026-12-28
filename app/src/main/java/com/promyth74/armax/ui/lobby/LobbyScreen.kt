package com.promyth74.armax.ui.lobby

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.promyth74.armax.ar.ArCoreMode
import com.promyth74.armax.ar.GpsStatus
import com.promyth74.armax.ar.RuntimeCapabilityProbe
import com.promyth74.armax.assets.ModelCatalog
import com.promyth74.armax.assets.ModelCategory
import com.promyth74.armax.core.theme.TacticalAmber
import com.promyth74.armax.core.theme.TacticalBg
import com.promyth74.armax.core.theme.TacticalBlueTeam
import com.promyth74.armax.core.theme.TacticalBorder
import com.promyth74.armax.core.theme.TacticalCrimson
import com.promyth74.armax.core.theme.TacticalCyan
import com.promyth74.armax.core.theme.TacticalGreen
import com.promyth74.armax.core.theme.TacticalInk
import com.promyth74.armax.core.theme.TacticalMuted
import com.promyth74.armax.core.ui.ArmaxEmblem
import com.promyth74.armax.core.ui.TacticalActionButton
import com.promyth74.armax.core.ui.TacticalBevelCard
import com.promyth74.armax.core.ui.TacticalStatusPill
import com.promyth74.armax.data.ArmaxSettings
import com.promyth74.armax.data.GameMode
import com.promyth74.armax.data.TeamPreference

@Composable
fun LobbyScreen(
    settings: ArmaxSettings,
    onSelectWeapon: (String) -> Unit,
    onSelectMode: (GameMode) -> Unit,
    onSelectRule: (String) -> Unit = {},
    onPlaySolo: () -> Unit,
    onHostLan: () -> Unit,
    onJoinLan: () -> Unit,
    onOpenArmory: () -> Unit,
    onOpenCustomAssets: () -> Unit,
    onOpenHudEditor: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val context = LocalContext.current
    val capabilities = remember(context) { RuntimeCapabilityProbe.inspect(context) }
    val allModels = remember(context) { ModelCatalog.resolveAll(context) }
    val weapons = remember(allModels) { allModels.filter { it.entry.category == ModelCategory.WEAPON } }
    val selectedWeapon = remember(weapons, settings.selectedWeaponId) {
        weapons.firstOrNull { it.entry.id == settings.selectedWeaponId } ?: weapons.first()
    }
    var showCredits by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TacticalBg),
    ) {
        // Subtle obsidian diagonal ambient lighting
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        TacticalCyan.copy(alpha = 0.09f),
                        Color.Transparent,
                        TacticalAmber.copy(alpha = 0.07f),
                    ),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height),
                ),
            )
            drawLine(
                color = TacticalBorder.copy(alpha = 0.3f),
                start = Offset(0f, size.height * 0.25f),
                end = Offset(size.width, size.height * 0.12f),
                strokeWidth = 2f,
            )
            drawLine(
                color = TacticalAmber.copy(alpha = 0.18f),
                start = Offset(0f, size.height * 0.88f),
                end = Offset(size.width, size.height * 0.72f),
                strokeWidth = 2f,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Top operator header bar
            TacticalBevelCard(
                accentColor = TacticalAmber,
                cutPx = 14f,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ArmaxEmblem(size = 38.dp, primaryColor = TacticalCyan, accentColor = TacticalAmber)
                        Column {
                            Text(
                                text = settings.callsign,
                                style = MaterialTheme.typography.titleMedium,
                                color = TacticalInk,
                            )
                            Text(
                                text = "ARMAX · ${settings.teamPreference.label} · ${settings.fpsCap} FPS",
                                style = MaterialTheme.typography.labelSmall,
                                color = when (settings.teamPreference) {
                                    TeamPreference.RED -> TacticalCrimson
                                    TeamPreference.BLUE -> TacticalBlueTeam
                                    TeamPreference.AUTO -> TacticalAmber
                                },
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { showCredits = true }) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = "Credits",
                                tint = TacticalAmber,
                            )
                        }
                        IconButton(onClick = onOpenSettings) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Settings",
                                tint = TacticalCyan,
                            )
                        }
                    }
                }
            }

            // Runtime readiness strip (strictly optional ARCore + GPS)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TacticalStatusPill(
                    text = when (capabilities.arCoreMode) {
                        ArCoreMode.SUPPORTED_INSTALLED -> "ARCORE: ON"
                        ArCoreMode.SUPPORTED_NEEDS_INSTALL -> "ARCORE: OPT"
                        ArCoreMode.UNSUPPORTED_FALLBACK -> "MODE: 2.5D"
                    },
                    accentColor = when (capabilities.arCoreMode) {
                        ArCoreMode.SUPPORTED_INSTALLED -> TacticalGreen
                        ArCoreMode.SUPPORTED_NEEDS_INSTALL -> TacticalAmber
                        ArCoreMode.UNSUPPORTED_FALLBACK -> TacticalCyan
                    },
                )
                TacticalStatusPill(
                    text = if (capabilities.gpsStatus == GpsStatus.ENABLED) "GPS: ON" else "GPS: OPT",
                    accentColor = if (capabilities.gpsStatus == GpsStatus.ENABLED) TacticalGreen else TacticalMuted,
                )
                TacticalStatusPill(
                    text = "GLB ${capabilities.loadedGlbCount}/${capabilities.totalModelCount}",
                    accentColor = if (capabilities.loadedGlbCount == capabilities.totalModelCount) TacticalGreen else TacticalAmber,
                )
            }

            // Center interactive weapon showcase stage (drag-to-rotate)
            WeaponShowcaseStage(
                weapons = weapons,
                selectedWeapon = selectedWeapon,
                onSelectWeapon = onSelectWeapon,
            )

            // Mode selector header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "SELECT COMBAT MODE",
                    style = MaterialTheme.typography.labelMedium,
                    color = TacticalAmber,
                )
                Text(
                    text = "ACTIVE: ${settings.selectedGameMode.title.uppercase()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TacticalCyan,
                )
            }

            // 2x2 mode selector grid
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ModeCard(
                        mode = GameMode.FFA,
                        icon = Icons.Rounded.Whatshot,
                        accent = TacticalAmber,
                        selected = settings.selectedGameMode == GameMode.FFA,
                        onClick = { onSelectMode(GameMode.FFA) },
                        modifier = Modifier.weight(1f),
                    )
                    ModeCard(
                        mode = GameMode.TDM,
                        icon = Icons.Rounded.Groups,
                        accent = TacticalCrimson,
                        selected = settings.selectedGameMode == GameMode.TDM,
                        onClick = { onSelectMode(GameMode.TDM) },
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ModeCard(
                        mode = GameMode.BR,
                        icon = Icons.Rounded.MilitaryTech,
                        accent = TacticalCyan,
                        selected = settings.selectedGameMode == GameMode.BR,
                        onClick = { onSelectMode(GameMode.BR) },
                        modifier = Modifier.weight(1f),
                    )
                    ModeCard(
                        mode = GameMode.SOLO,
                        icon = Icons.Rounded.SmartToy,
                        accent = TacticalGreen,
                        selected = settings.selectedGameMode == GameMode.SOLO,
                        onClick = { onSelectMode(GameMode.SOLO) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Custom Match Rules (Host / Solo modifiers)
            androidx.compose.foundation.lazy.LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(
                    items = com.promyth74.armax.game.CustomMatchRule.entries,
                    key = { it.name },
                ) { rule ->
                    val selected = settings.customMatchRule == rule.name
                    TacticalStatusPill(
                        text = rule.label,
                        accentColor = if (selected) TacticalAmber else TacticalMuted,
                        modifier = Modifier.clickable { onSelectRule(rule.name) },
                    )
                }
            }

            // Primary deploy buttons (Play Solo, Host LAN QR, Join LAN Scan QR)
            TacticalActionButton(
                label = "PLAY ${settings.selectedGameMode.title.uppercase()}",
                onClick = onPlaySolo,
                icon = Icons.Rounded.PlayArrow,
                accentColor = TacticalAmber,
                filled = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TacticalActionButton(
                    label = "HOST LAN (QR)",
                    onClick = onHostLan,
                    icon = Icons.Rounded.QrCode2,
                    accentColor = TacticalCyan,
                    filled = false,
                    modifier = Modifier.weight(1f),
                )
                TacticalActionButton(
                    label = "JOIN LAN (SCAN)",
                    onClick = onJoinLan,
                    icon = Icons.Rounded.QrCodeScanner,
                    accentColor = TacticalGreen,
                    filled = false,
                    modifier = Modifier.weight(1f),
                )
            }

            // Secondary lobby navigation tiles
            Text(
                text = "COMMAND MODULES",
                style = MaterialTheme.typography.labelMedium,
                color = TacticalMuted,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                NavModuleTile(
                    label = "ARMORY &\nSKINS",
                    icon = Icons.Rounded.Shield,
                    accent = TacticalAmber,
                    onClick = onOpenArmory,
                    modifier = Modifier.weight(1f),
                )
                NavModuleTile(
                    label = "CUSTOM\nASSETS",
                    icon = Icons.Rounded.Brush,
                    accent = TacticalCyan,
                    onClick = onOpenCustomAssets,
                    modifier = Modifier.weight(1f),
                )
                NavModuleTile(
                    label = "HUD\nEDITOR",
                    icon = Icons.Rounded.DashboardCustomize,
                    accent = TacticalGreen,
                    onClick = onOpenHudEditor,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                NavModuleTile(
                    label = "SETTINGS",
                    icon = Icons.Rounded.Settings,
                    accent = TacticalCyan,
                    onClick = onOpenSettings,
                    modifier = Modifier.weight(1f),
                )
                NavModuleTile(
                    label = "CREDITS",
                    icon = Icons.Rounded.Info,
                    accent = TacticalAmber,
                    onClick = { showCredits = true },
                    modifier = Modifier.weight(1f),
                )
            }

            Text(
                text = "ARMAX · CREATED & DIRECTED BY PROMYTH 74 · 100% OFFLINE LAN",
                style = MaterialTheme.typography.labelSmall,
                color = TacticalMuted.copy(alpha = 0.7f),
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(vertical = 4.dp),
            )
        }
    }

    if (showCredits) {
        CreditsModal(onDismiss = { showCredits = false })
    }
}

@Composable
private fun ModeCard(
    mode: GameMode,
    icon: ImageVector,
    accent: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TacticalBevelCard(
        modifier = modifier,
        accentColor = accent,
        highlighted = selected,
        cutPx = 14f,
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = mode.title,
                    tint = if (selected) accent else TacticalMuted,
                    modifier = Modifier.size(20.dp),
                )
                TacticalStatusPill(text = mode.badge, accentColor = if (selected) accent else TacticalMuted)
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = mode.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (selected) TacticalInk else TacticalInk.copy(alpha = 0.85f),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
            Text(
                text = mode.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = TacticalMuted,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun NavModuleTile(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TacticalBevelCard(
        modifier = modifier.height(74.dp),
        accentColor = accent,
        highlighted = false,
        cutPx = 12f,
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TacticalInk,
                maxLines = 2,
            )
        }
    }
}
