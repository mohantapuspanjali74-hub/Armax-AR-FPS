package com.promyth74.armax.ar

import android.content.Context
import android.os.SystemClock
import android.util.Size
import android.view.Surface
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.promyth74.armax.core.camera.DisplayRotationHelper
import com.promyth74.armax.vision.OfflinePoseHitDetector
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine

data class CameraEngineStats(
    val previewLabel: String = "720p (1280x720)",
    val analysisLabel: String = "480x360",
    val analysisFps: Float = 0f,
    val boundOk: Boolean = false,
)

/**
 * Core AR camera engine combining:
 * - CameraX `Preview` capped at **720p (`1280x720`)** (or **480p (`640x480`)** low-end mode from Settings)
 * - CameraX `ImageAnalysis` at **`480x360`** with **`STRATEGY_KEEP_ONLY_LATEST`** backpressure
 *   on a dedicated single-thread executor (pattern from `android/camera-samples`)
 * - Optional ARCore (`ArCoreHelper`) with seamless `Sensor.TYPE_ROTATION_VECTOR` 3DoF fallback
 * - Optional live feed straight into [OfflinePoseHitDetector]
 */
class ArCameraEngine(
    context: Context,
    private val hitDetector: OfflinePoseHitDetector,
) {
    private val appContext = context.applicationContext
    private val analysisExecutor: ExecutorService = Executors.newSingleThreadExecutor()

    val arCoreHelper = ArCoreHelper(appContext)
    val thermalGuard = ThermalEcoGuard(appContext)

    private var cameraProvider: ProcessCameraProvider? = null
    private var activeCamera: Camera? = null

    private var lastFrameMs = 0L
    private var smoothedFps = 0f

    private val _statsFlow = MutableStateFlow(CameraEngineStats())
    val statsFlow: StateFlow<CameraEngineStats> = _statsFlow.asStateFlow()

    val trackingPoseFlow: StateFlow<TrackingPose> = arCoreHelper.poseFlow
    val thermalStateFlow: StateFlow<ThermalStateLevel> = thermalGuard.stateFlow

    fun setThermalEcoGuardEnabled(enabled: Boolean) {
        thermalGuard.setEnabled(enabled)
    }

    suspend fun bind(
        lifecycleOwner: LifecycleOwner,
        previewView: PreviewView,
        lowRes480p: Boolean,
        arCoreEnabled: Boolean,
        thermalEcoGuardEnabled: Boolean = true,
        lensFacing: Int = CameraSelector.LENS_FACING_BACK,
    ): Result<Unit> = runCatching {
        val targetPreviewSize = if (lowRes480p) Size(640, 480) else Size(1280, 720)
        val previewLabel = if (lowRes480p) "480p (640x480)" else "720p (1280x720)"
        val targetAnalysisSize = Size(480, 360)
        val rotation = DisplayRotationHelper.currentSurfaceRotation(appContext)

        thermalGuard.setEnabled(thermalEcoGuardEnabled)
        thermalGuard.start()

        // Start optional ARCore / 3DoF gyro fallback without blocking CameraX
        arCoreHelper.start(
            arCoreEnabledInSettings = arCoreEnabled,
            allowExclusiveSession = false,
        )

        val provider = cameraProvider ?: appContext.awaitCameraProvider().also {
            cameraProvider = it
        }

        val previewSelector = ResolutionSelector.Builder()
            .setResolutionStrategy(
                ResolutionStrategy(
                    targetPreviewSize,
                    ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER,
                ),
            )
            .build()

        val analysisSelector = ResolutionSelector.Builder()
            .setResolutionStrategy(
                ResolutionStrategy(
                    targetAnalysisSize,
                    ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER,
                ),
            )
            .build()

        val preview = Preview.Builder()
            .setResolutionSelector(previewSelector)
            .setTargetRotation(rotation)
            .build()
            .also { it.surfaceProvider = previewView.surfaceProvider }

        val imageAnalysis = ImageAnalysis.Builder()
            .setResolutionSelector(analysisSelector)
            .setTargetRotation(rotation)
            .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
            .also { analysis ->
                analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                    processFrame(imageProxy, lensFacing == CameraSelector.LENS_FACING_FRONT)
                }
            }

        val cameraSelector = CameraSelector.Builder()
            .requireLensFacing(lensFacing)
            .build()

        provider.unbindAll()
        activeCamera = provider.bindToLifecycle(
            lifecycleOwner,
            cameraSelector,
            preview,
            imageAnalysis,
        )

        _statsFlow.value = CameraEngineStats(
            previewLabel = previewLabel,
            analysisLabel = "480x360",
            analysisFps = smoothedFps,
            boundOk = true,
        )
    }

    private fun processFrame(imageProxy: ImageProxy, isFrontCamera: Boolean) {
        val now = SystemClock.uptimeMillis()
        if (!thermalGuard.shouldProcessFrame(now)) {
            imageProxy.close()
            return
        }
        if (lastFrameMs > 0L) {
            val dt = (now - lastFrameMs).coerceAtLeast(1L)
            val instFps = 1000f / dt.toFloat()
            smoothedFps = if (smoothedFps == 0f) instFps else (smoothedFps * 0.8f + instFps * 0.2f)
            _statsFlow.value = _statsFlow.value.copy(analysisFps = smoothedFps)
        }
        lastFrameMs = now

        hitDetector.analyzeFrame(imageProxy, isFrontCamera)
    }

    fun focusAt(previewView: PreviewView, x: Float, y: Float) {
        val camera = activeCamera ?: return
        val point = previewView.meteringPointFactory.createPoint(x, y)
        val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF)
            .setAutoCancelDuration(3, TimeUnit.SECONDS)
            .build()
        camera.cameraControl.startFocusAndMetering(action)
    }

    fun release() {
        thermalGuard.stop()
        arCoreHelper.stop()
        cameraProvider?.unbindAll()
        activeCamera = null
        analysisExecutor.shutdownNow()
    }
}

private suspend fun Context.awaitCameraProvider(): ProcessCameraProvider =
    suspendCancellableCoroutine { continuation ->
        val future = ProcessCameraProvider.getInstance(this)
        future.addListener(
            {
                try {
                    continuation.resume(future.get())
                } catch (t: Throwable) {
                    continuation.resumeWithException(t)
                }
            },
            ContextCompat.getMainExecutor(this),
        )
    }
