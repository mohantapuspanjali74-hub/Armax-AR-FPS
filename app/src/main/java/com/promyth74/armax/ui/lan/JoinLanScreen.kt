package com.promyth74.armax.ui.lan

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.WifiFind
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.journeyapps.barcodescanner.ScanContract
import com.promyth74.armax.core.theme.TacticalAmber
import com.promyth74.armax.core.theme.TacticalBg
import com.promyth74.armax.core.theme.TacticalBorder
import com.promyth74.armax.core.theme.TacticalCyan
import com.promyth74.armax.core.theme.TacticalGreen
import com.promyth74.armax.core.theme.TacticalInk
import com.promyth74.armax.core.theme.TacticalMuted
import com.promyth74.armax.core.ui.TacticalActionButton
import com.promyth74.armax.core.ui.TacticalBevelCard
import com.promyth74.armax.core.ui.TacticalStatusPill
import com.promyth74.armax.data.ArmaxSettings
import com.promyth74.armax.lan.LanConnectionState
import com.promyth74.armax.lan.LanNetworkManager
import com.promyth74.armax.lan.LanPlayer
import com.promyth74.armax.lan.QrPairingManager

@Composable
fun JoinLanScreen(
    settings: ArmaxSettings,
    onMatchStarted: () -> Unit,
    onBack: () -> Unit,
) {
    val lanManager = remember { LanNetworkManager() }
    val connectionState by lanManager.connectionState.collectAsStateWithLifecycle()
    val statusMsg by lanManager.statusMessage.collectAsStateWithLifecycle()
    val nearbyRooms by lanManager.nearbyRooms.collectAsStateWithLifecycle()
    val players by lanManager.players.collectAsStateWithLifecycle()
    val matchStarted by lanManager.matchStartedEvent.collectAsStateWithLifecycle()

    var manualIp by remember { mutableStateOf("192.168.43.1") }

    val localPlayer = remember(settings) {
        LanPlayer(
            id = lanManager.localPlayerId,
            callsign = settings.callsign,
            team = if (settings.teamPreference.name == "BLUE") "BLUE" else "RED",
            weaponId = settings.selectedWeaponId,
            skinId = settings.selectedSkinId,
            isReady = true,
        )
    }

    LaunchedEffect(Unit) {
        lanManager.startDiscovery()
    }

    LaunchedEffect(matchStarted) {
        if (matchStarted != null) {
            onMatchStarted()
        }
    }

    DisposableEffect(Unit) {
        onDispose { lanManager.stop() }
    }

    val qrScanner = rememberLauncherForActivityResult(
        contract = ScanContract(),
    ) { result ->
        val raw = result.contents ?: return@rememberLauncherForActivityResult
        val parsed = QrPairingManager.decodePayload(raw)
        if (parsed != null) {
            manualIp = parsed.ip
            lanManager.connectToHost(parsed.ip, parsed.tcpPort, localPlayer)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TacticalBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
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
                        tint = TacticalGreen,
                    )
                }
                Text("JOIN LAN (SCAN QR)", style = MaterialTheme.typography.titleLarge, color = TacticalInk)
            }
            TacticalStatusPill(
                text = connectionState.name,
                accentColor = when (connectionState) {
                    LanConnectionState.CONNECTED -> TacticalGreen
                    LanConnectionState.ERROR -> com.promyth74.armax.core.theme.TacticalCrimson
                    else -> TacticalCyan
                },
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TacticalActionButton(
                label = "SCAN HOST QR CODE (OFFLINE)",
                onClick = { qrScanner.launch(QrPairingManager.buildScanOptions()) },
                icon = Icons.Rounded.QrCodeScanner,
                accentColor = TacticalGreen,
                filled = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            )

            Text(statusMsg, style = MaterialTheme.typography.labelSmall, color = TacticalCyan)

            // Nearby auto-discovered rooms via UDP subnet broadcast
            TacticalBevelCard(
                accentColor = TacticalCyan,
                highlighted = nearbyRooms.isNotEmpty(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.WifiFind, null, tint = TacticalCyan)
                        Text(
                            "NEARBY LAN ROOMS (${nearbyRooms.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = TacticalCyan,
                        )
                    }
                    if (nearbyRooms.isEmpty()) {
                        Text(
                            "Listening on UDP ${LanNetworkManager.UDP_PORT}... Make sure Host & players share the same Wi-Fi or Hotspot.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TacticalMuted,
                        )
                    } else {
                        nearbyRooms.forEach { room ->
                            TacticalBevelCard(
                                accentColor = TacticalAmber,
                                cutPx = 10f,
                                onClick = {
                                    manualIp = room.ip
                                    lanManager.connectToHost(room.ip, room.tcpPort, localPlayer)
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column {
                                        Text(room.roomName, style = MaterialTheme.typography.titleMedium, color = TacticalInk)
                                        Text(
                                            "${room.hostName} · ${room.mode} · ${room.ip}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TacticalMuted,
                                        )
                                    }
                                    TacticalStatusPill("${room.playerCount} IN", TacticalGreen)
                                }
                            }
                        }
                    }
                }
            }

            // Manual IP fallback
            TacticalBevelCard(
                accentColor = TacticalAmber,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("MANUAL IP FALLBACK", style = MaterialTheme.typography.labelMedium, color = TacticalAmber)
                    OutlinedTextField(
                        value = manualIp,
                        onValueChange = { manualIp = it.trim() },
                        label = { Text("HOST IP (e.g. 192.168.43.1)") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = TacticalCyan,
                            unfocusedBorderColor = TacticalBorder,
                            focusedTextColor = TacticalInk,
                            unfocusedTextColor = TacticalInk,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    TacticalActionButton(
                        label = "CONNECT TCP ${LanNetworkManager.TCP_PORT}",
                        onClick = {
                            lanManager.connectToHost(manualIp, LanNetworkManager.TCP_PORT, localPlayer)
                        },
                        icon = Icons.Rounded.Link,
                        accentColor = TacticalAmber,
                        filled = false,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            if (players.isNotEmpty()) {
                TacticalBevelCard(
                    accentColor = TacticalGreen,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text("CONNECTED SQUAD (${players.size})", style = MaterialTheme.typography.labelMedium, color = TacticalGreen)
                        players.forEach { p ->
                            Text(
                                text = "• ${p.callsign} [${p.team}]",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TacticalInk,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
