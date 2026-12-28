package com.promyth74.armax.lan

import android.graphics.Bitmap
import com.google.zxing.BarcodeFormat
import com.journeyapps.barcodescanner.BarcodeEncoder
import com.journeyapps.barcodescanner.ScanOptions
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Offline QR pairing payload encoded by the Host and scanned by Joining players.
 */
@Serializable
data class LanQrPayload(
    val ip: String,
    val tcpPort: Int = LanNetworkManager.TCP_PORT,
    val udpPort: Int = LanNetworkManager.UDP_PORT,
    val roomName: String,
    val mode: String,
    val hostName: String,
)

/**
 * Offline QR generator & scanner config powered by `journeyapps/zxing-android-embedded`
 * (`BarcodeEncoder` + `ScanContract`). Requires zero internet access.
 */
object QrPairingManager {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encodePayload(payload: LanQrPayload): String = json.encodeToString(payload)

    fun decodePayload(raw: String): LanQrPayload? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        return runCatching {
            val parsed = json.decodeFromString<LanQrPayload>(trimmed)
            if (parsed.ip.isBlank() || parsed.tcpPort !in 1..65535) null else parsed
        }.getOrNull()
    }

    /**
     * Generates a crisp offline QR bitmap using ZXing `BarcodeEncoder`.
     */
    fun generateQrBitmap(payload: LanQrPayload, sizePx: Int = 512): Bitmap? = try {
        val content = encodePayload(payload)
        BarcodeEncoder().encodeBitmap(content, BarcodeFormat.QR_CODE, sizePx, sizePx)
    } catch (_: Throwable) {
        null
    }

    /**
     * Builds offline QR scanner options for `ActivityResultLauncher<ScanOptions>` (`ScanContract`).
     */
    fun buildScanOptions(): ScanOptions = ScanOptions().apply {
        setDesiredBarcodeFormats(ScanOptions.QR_CODE)
        setPrompt("Scan Armax Host QR Code")
        setCameraId(0)
        setBeepEnabled(true)
        setOrientationLocked(false)
        setBarcodeImageEnabled(false)
    }
}
