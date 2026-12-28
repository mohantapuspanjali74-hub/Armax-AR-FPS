package com.promyth74.armax.radar

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Looper
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class RadarBlipType {
    TEAMMATE,
    ENEMY,
    SAFE_ZONE_CENTER,
    AIRDROP,
    RECALL_BEACON,
}

data class RadarGeoPoint(
    val id: String,
    val label: String,
    val type: RadarBlipType,
    val lat: Double,
    val lon: Double,
)

data class RadarBlip(
    val id: String,
    val label: String,
    val type: RadarBlipType,
    val distanceMeters: Double,
    val relativeBearingDeg: Float, // [-180..+180], 0 = directly ahead
)

enum class RadarMode(val label: String) {
    GNSS_AND_COMPASS("GPS + COMPASS"),
    COMPASS_ONLY("COMPASS ONLY"),
    INDOOR_VIRTUAL("INDOOR VIRTUAL"),
}

data class RadarState(
    val mode: RadarMode = RadarMode.INDOOR_VIRTUAL,
    val headingDeg: Float = 0f, // [0..360), 0 = North
    val lat: Double? = null,
    val lon: Double? = null,
    val accuracyMeters: Float? = null,
)

/**
 * Offline GNSS satellite + compass direction radar.
 *
 * - Uses `FusedLocationProviderClient` (works offline via GNSS satellites) when enabled + permitted.
 * - Uses `Sensor.TYPE_ROTATION_VECTOR` for smooth compass azimuth (`0°..360°`).
 * - Computes exact **Haversine distance (meters)** and **relative bearing (`-180°..+180°`)**
 *   to teammates, spotted enemies, safe zone center, airdrops, and recall beacons.
 * - Gracefully degrades to Compass-Only or Indoor Virtual Arena if GPS is off/unavailable.
 */
class OfflineGpsRadar(context: Context) : SensorEventListener {
    companion object {
        private const val EARTH_RADIUS_METERS = 6_371_000.0

        /**
         * Exact Haversine great-circle distance in meters between two WGS84 coordinates.
         */
        fun haversineDistanceMeters(
            lat1: Double,
            lon1: Double,
            lat2: Double,
            lon2: Double,
        ): Double {
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val rLat1 = Math.toRadians(lat1)
            val rLat2 = Math.toRadians(lat2)

            val sinLat = sin(dLat / 2.0)
            val sinLon = sin(dLon / 2.0)
            val a = sinLat * sinLat + cos(rLat1) * cos(rLat2) * sinLon * sinLon
            val c = 2.0 * atan2(sqrt(a), sqrt((1.0 - a).coerceAtLeast(0.0)))
            return EARTH_RADIUS_METERS * c
        }

        /**
         * Initial compass bearing in degrees `[0..360)` from point 1 to point 2 (`0° = North`).
         */
        fun bearingDegrees(
            lat1: Double,
            lon1: Double,
            lat2: Double,
            lon2: Double,
        ): Float {
            val rLat1 = Math.toRadians(lat1)
            val rLat2 = Math.toRadians(lat2)
            val dLon = Math.toRadians(lon2 - lon1)
            val y = sin(dLon) * cos(rLat2)
            val x = cos(rLat1) * sin(rLat2) - sin(rLat1) * cos(rLat2) * cos(dLon)
            val deg = Math.toDegrees(atan2(y, x))
            return ((deg + 360.0) % 360.0).toFloat()
        }

        /**
         * Wraps relative bearing into `[-180°..+180°]` where `0°` is straight ahead.
         */
        fun relativeBearingDegrees(targetBearingDeg: Float, headingDeg: Float): Float {
            var delta = (targetBearingDeg - headingDeg + 180f) % 360f
            if (delta < 0f) delta += 360f
            return delta - 180f
        }

        fun computeRadarBlips(
            myLat: Double,
            myLon: Double,
            myHeadingDeg: Float,
            points: List<RadarGeoPoint>,
        ): List<RadarBlip> = points.map { point ->
            val dist = haversineDistanceMeters(myLat, myLon, point.lat, point.lon)
            val bearing = bearingDegrees(myLat, myLon, point.lat, point.lon)
            val rel = relativeBearingDegrees(bearing, myHeadingDeg)
            RadarBlip(
                id = point.id,
                label = point.label,
                type = point.type,
                distanceMeters = dist,
                relativeBearingDeg = rel,
            )
        }
    }

    private val appContext = context.applicationContext
    private val sensorManager = appContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val rotationVector: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val fusedClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(appContext)

    private val rotMatrix = FloatArray(9)
    private val orientation = FloatArray(3)
    private var locationActive = false

    private val _stateFlow = MutableStateFlow(RadarState())
    val stateFlow: StateFlow<RadarState> = _stateFlow.asStateFlow()

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            val loc = result.lastLocation ?: return
            _stateFlow.value = _stateFlow.value.copy(
                mode = RadarMode.GNSS_AND_COMPASS,
                lat = loc.latitude,
                lon = loc.longitude,
                accuracyMeters = loc.accuracy,
            )
        }
    }

    @SuppressLint("MissingPermission")
    fun start(gpsEnabledInSettings: Boolean) {
        stop()

        val hasCompass = rotationVector != null && sensorManager != null
        if (hasCompass) {
            sensorManager?.registerListener(this, rotationVector, SensorManager.SENSOR_DELAY_UI)
        }

        val hasFineLocation = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED

        if (gpsEnabledInSettings && hasFineLocation) {
            val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1000L)
                .setMinUpdateIntervalMillis(500L)
                .build()
            runCatching {
                fusedClient.requestLocationUpdates(request, locationCallback, Looper.getMainLooper())
                locationActive = true
                _stateFlow.value = _stateFlow.value.copy(mode = RadarMode.GNSS_AND_COMPASS)
            }.onFailure {
                _stateFlow.value = _stateFlow.value.copy(
                    mode = if (hasCompass) RadarMode.COMPASS_ONLY else RadarMode.INDOOR_VIRTUAL,
                )
            }
        } else {
            _stateFlow.value = _stateFlow.value.copy(
                mode = if (hasCompass) RadarMode.COMPASS_ONLY else RadarMode.INDOOR_VIRTUAL,
            )
        }
    }

    fun stop() {
        sensorManager?.unregisterListener(this)
        if (locationActive) {
            runCatching { fusedClient.removeLocationUpdates(locationCallback) }
            locationActive = false
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type != Sensor.TYPE_ROTATION_VECTOR) return
        SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
        SensorManager.getOrientation(rotMatrix, orientation)
        val azimuthDeg = ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
        _stateFlow.value = _stateFlow.value.copy(headingDeg = azimuthDeg)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
