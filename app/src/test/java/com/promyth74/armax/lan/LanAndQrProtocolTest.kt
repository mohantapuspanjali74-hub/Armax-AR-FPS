package com.promyth74.armax.lan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class LanAndQrProtocolTest {

    @Test
    fun qrPayloadRoundTripsAndRejectsInvalidInput() {
        val payload = LanQrPayload(
            ip = "192.168.43.1",
            tcpPort = LanNetworkManager.TCP_PORT,
            udpPort = LanNetworkManager.UDP_PORT,
            roomName = "ARMAX-SQUAD",
            mode = "TDM",
            hostName = "PROMYTH74",
        )
        val encoded = QrPairingManager.encodePayload(payload)
        val decoded = QrPairingManager.decodePayload(encoded)
        assertNotNull(decoded)
        assertEquals(payload, decoded)
        assertNull(QrPairingManager.decodePayload("not-json"))
        assertNull(QrPairingManager.decodePayload("""{"ip":"","tcpPort":50741,"udpPort":50742,"roomName":"x","mode":"FFA","hostName":"h"}"""))
    }

    @Test
    fun tcpAndUdpPacketsRoundTripCleanly() {
        val join = LanTcpMessage.Join(
            LanPlayer(id = "p1", callsign = "ALPHA", team = "RED", weaponId = "awm", skinId = "neon", isReady = true),
        )
        val decodedJoin = LanNetworkManager.decodeTcp(LanNetworkManager.encodeTcp(join)) as? LanTcpMessage.Join
        assertNotNull(decodedJoin)
        assertEquals("ALPHA", decodedJoin?.player?.callsign)
        assertEquals("awm", decodedJoin?.player?.weaponId)

        val statePkt = LanUdpPacket.PlayerState(
            playerId = "p2",
            callsign = "BRAVO",
            team = "BLUE",
            lat = 20.2961,
            lon = 85.8245,
            headingDeg = 142.5f,
            hp = 80,
            isKnocked = false,
        )
        val decodedState = LanNetworkManager.decodeUdp(LanNetworkManager.encodeUdp(statePkt)) as? LanUdpPacket.PlayerState
        assertNotNull(decodedState)
        assertEquals(80, decodedState?.hp)
        assertEquals("BLUE", decodedState?.team)
    }
}
