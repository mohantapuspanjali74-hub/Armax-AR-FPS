package com.promyth74.armax.lan

import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

enum class LanConnectionState {
    IDLE,
    HOSTING,
    CONNECTING,
    CONNECTED,
    DISCOVERING,
    ERROR,
}

@Serializable
data class LanPlayer(
    val id: String,
    val callsign: String,
    val team: String = "RED",
    val weaponId: String = "m416",
    val skinId: String = "standard",
    val isReady: Boolean = false,
    val isHost: Boolean = false,
)

@Serializable
data class LanRoomBeacon(
    val ip: String,
    val tcpPort: Int = LanNetworkManager.TCP_PORT,
    val udpPort: Int = LanNetworkManager.UDP_PORT,
    val roomName: String,
    val mode: String,
    val hostName: String,
    val playerCount: Int = 1,
    val lastSeenMs: Long = 0L,
)

/**
 * Reliable TCP control/authority messages (`port 50741`), modeled after KryoNet's
 * split TCP/UDP transport using pure Kotlin Coroutines + `kotlinx.serialization`.
 */
@Serializable
sealed interface LanTcpMessage {
    @Serializable
    @SerialName("join")
    data class Join(
        val player: LanPlayer,
    ) : LanTcpMessage

    @Serializable
    @SerialName("ready")
    data class Ready(
        val playerId: String,
        val isReady: Boolean,
    ) : LanTcpMessage

    @Serializable
    @SerialName("team")
    data class TeamUpdate(
        val playerId: String,
        val team: String,
    ) : LanTcpMessage

    @Serializable
    @SerialName("lobby_sync")
    data class LobbySync(
        val roomName: String,
        val hostName: String,
        val mode: String,
        val customRule: String,
        val players: List<LanPlayer>,
    ) : LanTcpMessage

    @Serializable
    @SerialName("match_start")
    data class MatchStart(
        val mode: String,
        val customRule: String,
        val safeZoneCenterLat: Double = 0.0,
        val safeZoneCenterLon: Double = 0.0,
    ) : LanTcpMessage

    @Serializable
    @SerialName("shot_event")
    data class ShotEvent(
        val shooterId: String,
        val targetId: String,
        val hitZone: String, // HEAD, BODY, FRIENDLY
        val weaponId: String,
        val damage: Int,
    ) : LanTcpMessage

    @Serializable
    @SerialName("survival_event")
    data class SurvivalEvent(
        val playerId: String,
        val event: String, // KNOCKED, REVIVED, RECALLED, ELIMINATED
    ) : LanTcpMessage

    @Serializable
    @SerialName("safe_zone_sync")
    data class SafeZoneSync(
        val phase: Int,
        val radiusMeters: Float,
        val tickDamagePerSec: Int,
    ) : LanTcpMessage

    @Serializable
    @SerialName("kill_feed")
    data class KillFeed(
        val killer: String,
        val victim: String,
        val weaponName: String,
        val isHeadshot: Boolean,
    ) : LanTcpMessage
}

/**
 * Lightweight 15Hz UDP telemetry & local subnet room discovery packets (`port 50742`).
 */
@Serializable
sealed interface LanUdpPacket {
    @Serializable
    @SerialName("beacon")
    data class RoomBeacon(
        val ip: String,
        val tcpPort: Int = LanNetworkManager.TCP_PORT,
        val udpPort: Int = LanNetworkManager.UDP_PORT,
        val roomName: String,
        val mode: String,
        val hostName: String,
        val playerCount: Int,
    ) : LanUdpPacket

    @Serializable
    @SerialName("state")
    data class PlayerState(
        val playerId: String,
        val callsign: String,
        val team: String,
        val lat: Double,
        val lon: Double,
        val headingDeg: Float,
        val hp: Int,
        val isKnocked: Boolean = false,
        val isEliminated: Boolean = false,
    ) : LanUdpPacket
}

/**
 * Offline Host-on-Hotspot / Local Wi-Fi networking engine (zero internet or cloud servers).
 * - **TCP (`50741`):** Reliable lobby join/ready, Red/Blue team sync, mode & custom rules,
 *   weapon/skin IDs, damage/hit verification, knockdown/revive/recall events, safe zone sync, kill feed.
 * - **UDP (`50742`):** 15Hz player GPS/compass/HP/DBNO state + local subnet broadcast discovery.
 */
class LanNetworkManager {
    companion object {
        const val TCP_PORT = 50741
        const val UDP_PORT = 50742
        const val UDP_TICK_MS = 67L // ~15 Hz
        const val BEACON_INTERVAL_MS = 1200L
        const val ROOM_STALE_MS = 5500L

        val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            classDiscriminator = "type"
        }

        fun encodeTcp(msg: LanTcpMessage): String = json.encodeToString(msg)
        fun decodeTcp(raw: String): LanTcpMessage? =
            runCatching { json.decodeFromString<LanTcpMessage>(raw) }.getOrNull()

        fun encodeUdp(packet: LanUdpPacket): String = json.encodeToString(packet)
        fun decodeUdp(raw: String): LanUdpPacket? =
            runCatching { json.decodeFromString<LanUdpPacket>(raw) }.getOrNull()

        /**
         * Resolves best local non-loopback IPv4 address (handles phone hotspots & Wi-Fi routers).
         */
        fun resolveLocalIpv4(): String {
            return try {
                val interfaces = NetworkInterface.getNetworkInterfaces() ?: return "127.0.0.1"
                val candidates = mutableListOf<String>()
                for (iface in interfaces) {
                    if (!iface.isUp || iface.isLoopback) continue
                    for (addr in iface.inetAddresses) {
                        if (addr is Inet4Address && !addr.isLoopbackAddress) {
                            val ip = addr.hostAddress ?: continue
                            if (ip.startsWith("192.168.") || ip.startsWith("10.") || ip.startsWith("172.")) {
                                return ip
                            }
                            candidates.add(ip)
                        }
                    }
                }
                candidates.firstOrNull() ?: "127.0.0.1"
            } catch (_: Throwable) {
                "127.0.0.1"
            }
        }
    }

    val localPlayerId: String = UUID.randomUUID().toString().take(8)

    private var scope: CoroutineScope? = null
    private var serverSocket: ServerSocket? = null
    private var clientSocket: Socket? = null
    private var clientWriter: BufferedWriter? = null
    private var udpSocket: DatagramSocket? = null
    private var telemetryJob: Job? = null

    private val hostClients = ConcurrentHashMap<String, BufferedWriter>()
    private val discoveredMap = ConcurrentHashMap<String, LanRoomBeacon>()
    private val telemetryMap = ConcurrentHashMap<String, LanUdpPacket.PlayerState>()

    private val _connectionState = MutableStateFlow(LanConnectionState.IDLE)
    val connectionState: StateFlow<LanConnectionState> = _connectionState.asStateFlow()

    private val _localIp = MutableStateFlow(resolveLocalIpv4())
    val localIp: StateFlow<String> = _localIp.asStateFlow()

    private val _statusMessage = MutableStateFlow("Offline LAN idle")
    val statusMessage: StateFlow<String> = _statusMessage.asStateFlow()

    private val _players = MutableStateFlow<List<LanPlayer>>(emptyList())
    val players: StateFlow<List<LanPlayer>> = _players.asStateFlow()

    private val _nearbyRooms = MutableStateFlow<List<LanRoomBeacon>>(emptyList())
    val nearbyRooms: StateFlow<List<LanRoomBeacon>> = _nearbyRooms.asStateFlow()

    private val _remoteTelemetry = MutableStateFlow<Map<String, LanUdpPacket.PlayerState>>(emptyMap())
    val remoteTelemetry: StateFlow<Map<String, LanUdpPacket.PlayerState>> = _remoteTelemetry.asStateFlow()

    private val _killFeed = MutableStateFlow<List<String>>(emptyList())
    val killFeed: StateFlow<List<String>> = _killFeed.asStateFlow()

    private val _matchStartedEvent = MutableStateFlow<LanTcpMessage.MatchStart?>(null)
    val matchStartedEvent: StateFlow<LanTcpMessage.MatchStart?> = _matchStartedEvent.asStateFlow()

    private var currentRoomName: String = "ARMAX-ROOM"
    private var currentHostName: String = "HOST"
    private var currentMode: String = "TDM"
    private var currentRule: String = "STANDARD"
    private var currentHostIp: String = "127.0.0.1"

    fun startHost(
        roomName: String,
        hostPlayer: LanPlayer,
        mode: String,
        customRule: String,
    ) {
        stop()
        val activeScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope = activeScope

        val ip = resolveLocalIpv4()
        _localIp.value = ip
        currentHostIp = ip
        currentRoomName = roomName
        currentHostName = hostPlayer.callsign
        currentMode = mode
        currentRule = customRule
        _players.value = listOf(hostPlayer.copy(id = localPlayerId, isHost = true, isReady = true))
        _connectionState.value = LanConnectionState.HOSTING
        _statusMessage.value = "Hosting on $ip:$TCP_PORT"

        // TCP authoritative server socket
        activeScope.launch {
            runCatching {
                val ss = ServerSocket(TCP_PORT)
                serverSocket = ss
                while (isActive && !ss.isClosed) {
                    val sock = ss.accept()
                    launch { handleHostClient(sock) }
                }
            }.onFailure { err ->
                if (_connectionState.value == LanConnectionState.HOSTING) {
                    _connectionState.value = LanConnectionState.ERROR
                    _statusMessage.value = "Host socket error: ${err.localizedMessage}"
                }
            }
        }

        // UDP listener + 1s room discovery beacon broadcast
        startUdpListener(activeScope)
        activeScope.launch {
            while (isActive) {
                broadcastRoomBeacon()
                delay(BEACON_INTERVAL_MS)
            }
        }
    }

    fun startDiscovery() {
        if (_connectionState.value == LanConnectionState.HOSTING ||
            _connectionState.value == LanConnectionState.CONNECTED
        ) {
            return
        }
        stop()
        val activeScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope = activeScope
        _localIp.value = resolveLocalIpv4()
        _connectionState.value = LanConnectionState.DISCOVERING
        _statusMessage.value = "Scanning local subnet UDP $UDP_PORT..."

        startUdpListener(activeScope)
        activeScope.launch {
            while (isActive) {
                val now = System.currentTimeMillis()
                discoveredMap.entries.removeIf { now - it.value.lastSeenMs > ROOM_STALE_MS }
                _nearbyRooms.value = discoveredMap.values.sortedBy { it.roomName }
                delay(1000L)
            }
        }
    }

    fun connectToHost(
        hostIp: String,
        tcpPort: Int = TCP_PORT,
        localPlayer: LanPlayer,
    ) {
        stop()
        val activeScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope = activeScope
        currentHostIp = hostIp
        _connectionState.value = LanConnectionState.CONNECTING
        _statusMessage.value = "Connecting to $hostIp:$tcpPort..."

        startUdpListener(activeScope)

        activeScope.launch {
            runCatching {
                val sock = Socket(hostIp, tcpPort)
                clientSocket = sock
                val writer = BufferedWriter(OutputStreamWriter(sock.getOutputStream()))
                clientWriter = writer
                val reader = BufferedReader(InputStreamReader(sock.getInputStream()))

                _connectionState.value = LanConnectionState.CONNECTED
                _statusMessage.value = "Connected to $hostIp:$tcpPort"

                // Reliable TCP join packet
                writeLine(writer, encodeTcp(LanTcpMessage.Join(localPlayer.copy(id = localPlayerId))))

                while (isActive && !sock.isClosed) {
                    val line = reader.readLine() ?: break
                    decodeTcp(line)?.let { handleIncomingTcp(it, fromClientId = null) }
                }
            }.onFailure { err ->
                _connectionState.value = LanConnectionState.ERROR
                _statusMessage.value = "Join failed: ${err.localizedMessage}"
            }
        }
    }

    fun triggerHostMatchStart(safeZoneLat: Double = 0.0, safeZoneLon: Double = 0.0) {
        val msg = LanTcpMessage.MatchStart(
            mode = currentMode,
            customRule = currentRule,
            safeZoneCenterLat = safeZoneLat,
            safeZoneCenterLon = safeZoneLon,
        )
        _matchStartedEvent.value = msg
        broadcastTcp(msg)
    }

    fun sendTcp(message: LanTcpMessage) {
        val activeScope = scope ?: return
        activeScope.launch {
            if (_connectionState.value == LanConnectionState.HOSTING) {
                broadcastTcp(message)
            } else {
                clientWriter?.let { writeLine(it, encodeTcp(message)) }
            }
        }
    }

    /**
     * Starts 15Hz lightweight UDP state broadcasts (lat/lon, compass heading, HP/DBNO).
     */
    fun startTelemetryLoop(stateProvider: () -> LanUdpPacket.PlayerState) {
        telemetryJob?.cancel()
        val activeScope = scope ?: return
        telemetryJob = activeScope.launch {
            while (isActive) {
                val packet = stateProvider()
                val raw = encodeUdp(packet)
                val target = if (_connectionState.value == LanConnectionState.HOSTING) {
                    "255.255.255.255"
                } else {
                    currentHostIp
                }
                sendUdpDatagram(raw, target, UDP_PORT)
                delay(UDP_TICK_MS)
            }
        }
    }

    private fun startUdpListener(activeScope: CoroutineScope) {
        activeScope.launch {
            runCatching {
                val ds = DatagramSocket(UDP_PORT).apply {
                    broadcast = true
                    reuseAddress = true
                }
                udpSocket = ds
                val buf = ByteArray(2048)
                while (isActive && !ds.isClosed) {
                    val dgram = DatagramPacket(buf, buf.size)
                    ds.receive(dgram)
                    val text = String(dgram.data, 0, dgram.length, Charsets.UTF_8)
                    when (val pkt = decodeUdp(text)) {
                        is LanUdpPacket.RoomBeacon -> {
                            if (pkt.ip != _localIp.value) {
                                discoveredMap[pkt.ip] = LanRoomBeacon(
                                    ip = pkt.ip,
                                    tcpPort = pkt.tcpPort,
                                    udpPort = pkt.udpPort,
                                    roomName = pkt.roomName,
                                    mode = pkt.mode,
                                    hostName = pkt.hostName,
                                    playerCount = pkt.playerCount,
                                    lastSeenMs = System.currentTimeMillis(),
                                )
                                _nearbyRooms.value = discoveredMap.values.sortedBy { it.roomName }
                            }
                        }
                        is LanUdpPacket.PlayerState -> {
                            if (pkt.playerId != localPlayerId) {
                                telemetryMap[pkt.playerId] = pkt
                                _remoteTelemetry.value = telemetryMap.toMap()
                            }
                        }
                        null -> Unit
                    }
                }
            }
        }
    }

    private fun broadcastRoomBeacon() {
        val beacon = LanUdpPacket.RoomBeacon(
            ip = _localIp.value,
            tcpPort = TCP_PORT,
            udpPort = UDP_PORT,
            roomName = currentRoomName,
            mode = currentMode,
            hostName = currentHostName,
            playerCount = _players.value.size,
        )
        sendUdpDatagram(encodeUdp(beacon), "255.255.255.255", UDP_PORT)
    }

    private fun sendUdpDatagram(payload: String, host: String, port: Int) {
        runCatching {
            val bytes = payload.toByteArray(Charsets.UTF_8)
            val addr = InetAddress.getByName(host)
            val ds = udpSocket ?: DatagramSocket().apply { broadcast = true }
            ds.send(DatagramPacket(bytes, bytes.size, addr, port))
            if (ds !== udpSocket) ds.close()
        }
    }

    private fun handleHostClient(socket: Socket) {
        var clientId: String? = null
        runCatching {
            val writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream()))
            val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
            while (!socket.isClosed) {
                val line = reader.readLine() ?: break
                val msg = decodeTcp(line) ?: continue
                if (msg is LanTcpMessage.Join) {
                    clientId = msg.player.id
                    hostClients[msg.player.id] = writer
                }
                handleIncomingTcp(msg, clientId)
            }
        }
        clientId?.let { id ->
            hostClients.remove(id)
            _players.value = _players.value.filterNot { it.id == id }
            broadcastLobbySync()
        }
        runCatching { socket.close() }
    }

    private fun handleIncomingTcp(msg: LanTcpMessage, fromClientId: String?) {
        when (msg) {
            is LanTcpMessage.Join -> {
                if (_connectionState.value == LanConnectionState.HOSTING) {
                    val updated = _players.value.filterNot { it.id == msg.player.id } + msg.player
                    _players.value = updated
                    broadcastLobbySync()
                }
            }
            is LanTcpMessage.Ready -> {
                if (_connectionState.value == LanConnectionState.HOSTING) {
                    _players.value = _players.value.map {
                        if (it.id == msg.playerId) it.copy(isReady = msg.isReady) else it
                    }
                    broadcastLobbySync()
                }
            }
            is LanTcpMessage.TeamUpdate -> {
                if (_connectionState.value == LanConnectionState.HOSTING) {
                    _players.value = _players.value.map {
                        if (it.id == msg.playerId) it.copy(team = msg.team) else it
                    }
                    broadcastLobbySync()
                }
            }
            is LanTcpMessage.LobbySync -> {
                _players.value = msg.players
                currentRoomName = msg.roomName
                currentHostName = msg.hostName
                currentMode = msg.mode
                currentRule = msg.customRule
            }
            is LanTcpMessage.MatchStart -> {
                _matchStartedEvent.value = msg
            }
            is LanTcpMessage.KillFeed -> {
                val tag = if (msg.isHeadshot) " [HS]" else ""
                val entry = "${msg.killer} → ${msg.victim} (${msg.weaponName})$tag"
                _killFeed.value = (listOf(entry) + _killFeed.value).take(5)
                if (_connectionState.value == LanConnectionState.HOSTING && fromClientId != null) {
                    broadcastTcp(msg)
                }
            }
            is LanTcpMessage.ShotEvent,
            is LanTcpMessage.SurvivalEvent,
            is LanTcpMessage.SafeZoneSync -> {
                if (_connectionState.value == LanConnectionState.HOSTING && fromClientId != null) {
                    broadcastTcp(msg)
                }
            }
        }
    }

    private fun broadcastLobbySync() {
        broadcastTcp(
            LanTcpMessage.LobbySync(
                roomName = currentRoomName,
                hostName = currentHostName,
                mode = currentMode,
                customRule = currentRule,
                players = _players.value,
            ),
        )
    }

    private fun broadcastTcp(message: LanTcpMessage) {
        val raw = encodeTcp(message)
        hostClients.values.forEach { writer ->
            writeLine(writer, raw)
        }
    }

    private fun writeLine(writer: BufferedWriter, raw: String) {
        runCatching {
            synchronized(writer) {
                writer.write(raw)
                writer.newLine()
                writer.flush()
            }
        }
    }

    fun stop() {
        telemetryJob?.cancel()
        telemetryJob = null
        hostClients.clear()
        discoveredMap.clear()
        telemetryMap.clear()
        _nearbyRooms.value = emptyList()
        _remoteTelemetry.value = emptyMap()
        _matchStartedEvent.value = null
        runCatching { clientSocket?.close() }
        runCatching { serverSocket?.close() }
        runCatching { udpSocket?.close() }
        clientSocket = null
        clientWriter = null
        serverSocket = null
        udpSocket = null
        scope?.cancel()
        scope = null
        _connectionState.value = LanConnectionState.IDLE
        _statusMessage.value = "Offline LAN idle"
    }
}
