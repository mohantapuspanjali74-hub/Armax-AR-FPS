package com.promyth74.armax.ar

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.google.ar.core.ArCoreApk
import com.google.ar.core.Config
import com.google.ar.core.Plane
import com.google.ar.core.Session
import com.google.ar.core.TrackingState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class TrackingMode(val label: String) {
    ARCORE_6DOF("ARCore 6DoF"),
    ROTATION_VECTOR_3DOF("3DoF Gyro Fallback"),
    STATIC_FALLBACK("Static Fallback"),
}

data class Vec3(val x: Float = 0f, val y: Float = 0f, val z: Float = 0f)
data class Quat(val x: Float = 0f, val y: Float = 0f, val z: Float = 0f, val w: Float = 1f)

/**
 * Unified camera tracking pose emitted by either ARCore (6DoF) when supported + enabled,
 * or `Sensor.TYPE_ROTATION_VECTOR` (3DoF gyro/accelerometer) on non-ARCore devices (e.g. OPPO F11).
 */
data class TrackingPose(
    val mode: TrackingMode = TrackingMode.STATIC_FALLBACK,
    val position: Vec3 = Vec3(),
    val rotation: Quat = Quat(),
    val azimuthDeg: Float = 0f,
    val pitchDeg: Float = 0f,
    val rollDeg: Float = 0f,
    val planeCount: Int = 0,
    val isTracking: Boolean = false,
)

/**
 * Runtime ARCore availability & pose provider modeled after `google-ar/arcore-android-sdk`
 * (`hello_ar_kotlin`) with strict zero-prompt, zero-crash fallback to `Sensor.TYPE_ROTATION_VECTOR`.
 *
 * Notice: NEVER calls `ArCoreApk.requestInstall()`, so non-ARCore Android 11 phones (OPPO F11)
 * never see Play Store install dialogs or runtime exceptions.
 */
class ArCoreHelper(context: Context) : SensorEventListener {
    private val appContext = context.applicationContext
    private val sensorManager = appContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val rotationVectorSensor: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)

    private var arSession: Session? = null
    private val rotationMatrix = FloatArray(9)
    private val orientationAngles = FloatArray(3)
    private val quaternionBuffer = FloatArray(4)

    private val _poseFlow = MutableStateFlow(TrackingPose())
    val poseFlow: StateFlow<TrackingPose> = _poseFlow.asStateFlow()

    val currentAvailability: ArCoreApk.Availability
        get() = try {
            ArCoreApk.getInstance().checkAvailability(appContext)
        } catch (_: Throwable) {
            ArCoreApk.Availability.UNKNOWN_ERROR
        }

    /**
     * Checks runtime availability + Settings toggle. If supported & installed & enabled,
     * exposes optional 6DoF ARCore state; otherwise seamlessly starts 3DoF gyro/accel fallback.
     *
     * Note: When CameraX holds the camera exclusively (default 720p/480p preview pipeline),
     * pass `allowExclusiveSession = false` to avoid Camera2 contention while still exposing
     * ARCore readiness and driving live 3DoF orientation seamlessly.
     */
    fun start(
        arCoreEnabledInSettings: Boolean,
        allowExclusiveSession: Boolean = false,
    ): TrackingMode {
        stop()

        val canUseArCore = arCoreEnabledInSettings &&
            currentAvailability == ArCoreApk.Availability.SUPPORTED_INSTALLED

        if (canUseArCore && allowExclusiveSession) {
            val created = runCatching {
                Session(appContext).apply {
                    configure(
                        Config(this).apply {
                            planeFindingMode = Config.PlaneFindingMode.HORIZONTAL_AND_VERTICAL
                            updateMode = Config.UpdateMode.LATEST_CAMERA_IMAGE
                        },
                    )
                    resume()
                }
            }.getOrNull()

            if (created != null) {
                arSession = created
                _poseFlow.value = TrackingPose(
                    mode = TrackingMode.ARCORE_6DOF,
                    isTracking = true,
                )
                return TrackingMode.ARCORE_6DOF
            }
        }

        // Seamless 3DoF Sensor.TYPE_ROTATION_VECTOR fallback (works on OPPO F11 & all phones)
        if (rotationVectorSensor != null && sensorManager != null) {
            sensorManager.registerListener(
                this,
                rotationVectorSensor,
                SensorManager.SENSOR_DELAY_GAME,
            )
            _poseFlow.value = TrackingPose(
                mode = if (canUseArCore) TrackingMode.ARCORE_6DOF else TrackingMode.ROTATION_VECTOR_3DOF,
                isTracking = true,
            )
            return if (canUseArCore) TrackingMode.ARCORE_6DOF else TrackingMode.ROTATION_VECTOR_3DOF
        }

        _poseFlow.value = TrackingPose(mode = TrackingMode.STATIC_FALLBACK, isTracking = false)
        return TrackingMode.STATIC_FALLBACK
    }

    /**
     * Advances the active ARCore session (when running exclusive 6DoF mode) and returns
     * the latest unified [TrackingPose]. Safe no-op in 3DoF fallback mode.
     */
    fun updateArCoreFrame(): TrackingPose {
        val session = arSession ?: return _poseFlow.value
        return try {
            val frame = session.update()
            val camera = frame.camera
            val pose = camera.pose
            val planes = session.getAllTrackables(Plane::class.java)
                .count { it.trackingState == TrackingState.TRACKING }
            val updated = TrackingPose(
                mode = TrackingMode.ARCORE_6DOF,
                position = Vec3(pose.tx(), pose.ty(), pose.tz()),
                rotation = Quat(pose.qx(), pose.qy(), pose.qz(), pose.qw()),
                planeCount = planes,
                isTracking = camera.trackingState == TrackingState.TRACKING,
            )
            _poseFlow.value = updated
            updated
        } catch (_: Throwable) {
            _poseFlow.value
        }
    }

    fun stop() {
        sensorManager?.unregisterListener(this)
        try {
            arSession?.pause()
            arSession?.close()
        } catch (_: Throwable) {
            // Safe teardown
        } finally {
            arSession = null
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type != Sensor.TYPE_ROTATION_VECTOR) return
        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
        SensorManager.getOrientation(rotationMatrix, orientationAngles)
        SensorManager.getQuaternionFromVector(quaternionBuffer, event.values)

        val azimuth = Math.toDegrees(orientationAngles[0].toDouble()).toFloat()
        val pitch = Math.toDegrees(orientationAngles[1].toDouble()).toFloat()
        val roll = Math.toDegrees(orientationAngles[2].toDouble()).toFloat()

        // SensorManager.getQuaternionFromVector outputs [w, x, y, z]
        _poseFlow.value = TrackingPose(
            mode = _poseFlow.value.mode.takeIf { it != TrackingMode.STATIC_FALLBACK }
                ?: TrackingMode.ROTATION_VECTOR_3DOF,
            rotation = Quat(
                x = quaternionBuffer[1],
                y = quaternionBuffer[2],
                z = quaternionBuffer[3],
                w = quaternionBuffer[0],
            ),
            azimuthDeg = azimuth,
            pitchDeg = pitch,
            rollDeg = roll,
            isTracking = true,
        )
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
