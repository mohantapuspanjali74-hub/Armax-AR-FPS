package com.promyth74.armax.ui.lan

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.promyth74.armax.core.theme.TacticalAmber
import com.promyth74.armax.core.theme.TacticalBg
import com.promyth74.armax.core.theme.TacticalBlueTeam
import com.promyth74.armax.core.theme.TacticalCrimson
import com.promyth74.armax.core.theme.TacticalCyan
import com.promyth74.armax.core.theme.TacticalGreen
import com.promyth74.armax.core.theme.TacticalInk
import com.promyth74.armax.core.theme.TacticalMuted
import com.promyth74.armax.core.ui.TacticalActionButton
import com.promyth74.armax.core.ui.TacticalBevelCard
import com.promyth74.armax.core.ui.TacticalStatusPill
import com.promyth74.armax.data.ArmaxSettings
import com.promyth74.armax.lan.LanNetworkManager
import com.promyth74.armax.lan.LanPlayer
import com.promyth74.armax.lan.LanQrPayload
import com.promyth74.armax.lan.QrPairingManager

@Composable
fun HostLanScreen(
    settings: ArmaxSettings,
    onStartMatch: () -> Unit,
    onBack: () -> Unit,
) {
    val lanManager = remember { LanNetworkManager() }
    val localIp by lanManager.localIp.collectAsStateWithLifecycle()
    val statusMsg by lanManager.statusMessage.collectAsStateWithLifecycle()
    val players by lanManager.players.collectAsStateWithLifecycle()

    val roomName = "${settings.callsign}-ARENA"

    LaunchedEffect(Unit) {
        lanManager.startHost(
            roomName = roomName,
            hostPlayer = LanPlayer(
                id = lanManager.localPlayerId,
                callsign = settings.callsign,
                team = if (settings.teamPreference.name == "BLUE") "BLUE" else "RED",
                weaponId = settings.selectedWeaponId,
                skinId = settings.selectedSkinId,
                isReady = true,
                isHost = true,
            ),
            mode = settings.selectedGameMode.id,
            customRule = settings.customMatchRule,
        )
    }

    DisposableEffect(Unit) {
        onDispose { lanManager.stop() }
    }

    val qrBitmap = remember(localIp, settings.selectedGameMode, settings.callsign) {
        QrPairingManager.generateQrBitmap(
            LanQrPayload(
                ip = localIp,
                tcpPort = LanNetworkManager.TCP_PORT,
                udpPort = LanNetworkManager.UDP_PORT,
                roomName = roomName,
                mode = settings.selectedGameMode.id,
                hostName = settings.callsign,
            ),
            sizePx = 512,
        )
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
                        tint = TacticalCyan,
                    )
                }
                Text("HOST LAN (QR)", style = MaterialTheme.typography.titleLarge, color = TacticalInk)
            }
            TacticalStatusPill("TCP ${LanNetworkManager.TCP_PORT}", TacticalGreen)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TacticalBevelCard(
                accentColor = TacticalCyan,
                highlighted = true,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.WifiTethering, null, tint = TacticalGreen)
                        Text(roomName, style = MaterialTheme.typography.titleMedium, color = TacticalInk)
                    }
                    Text(
                        text = "${settings.selectedGameMode.title.uppercase()} · ${settings.customMatchRule}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TacticalAmber,
                    )

                    if (qrBitmap != null) {
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "Host LAN QR Code",
                                modifier = Modifier
                                    .size(220.dp)
                                    .padding(10.dp),
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier.size(200.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("QR UNAVAILABLE", style = MaterialTheme.typography.labelMedium, color = TacticalMuted)
                        }
                    }

                    Text(
                        text = "MANUAL IP: $localIp:${LanNetworkManager.TCP_PORT} (UDP ${LanNetworkManager.UDP_PORT})",
                        style = MaterialTheme.typography.labelMedium,
                        color = TacticalCyan,
                    )
                    Text(
                        text = statusMsg,
                        style = MaterialTheme.typography.labelSmall,
                        color = TacticalMuted,
                    )
                }
            }

            // Connected squad roster
            TacticalBevelCard(
                accentColor = TacticalAmber,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        "LOBBY ROSTER (${players.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = TacticalAmber,
                    )
                    players.forEach { p ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${p.callsign}${if (p.isHost) " [HOST]" else ""}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TacticalInk,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TacticalStatusPill(
                                    text = p.team,
                                    accentColor = if (p.team == "BLUE") TacticalBlueTeam else TacticalCrimson,
                                )
                                TacticalStatusPill(
                                    text = if (p.isReady) "READY" else "WAIT",
                                    accentColor = if (p.isReady) TacticalGreen else TacticalMuted,
                                )
                            }
                        }
                    }
                }
            }

            TacticalActionButton(
                label = "START LAN MATCH",
                onClick = {
                    lanManager.triggerHostMatchStart()
                    onStartMatch()
                },
                icon = Icons.Rounded.PlayArrow,
                accentColor = TacticalAmber,
                filled = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            )
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
