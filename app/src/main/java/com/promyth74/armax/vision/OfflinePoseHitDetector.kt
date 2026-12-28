package com.promyth74.armax.vision

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.SystemClock
import androidx.camera.core.ImageProxy
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarker
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarkerResult
import com.promyth74.armax.data.GameMode
import com.promyth74.armax.data.TeamPreference
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ShotHitResult(val label: String) {
    NONE("MISS"),
    BODY("BODY HIT"),
    HEAD("HEADSHOT"),
    FRIENDLY("FRIENDLY FIRE BLOCKED"),
}

enum class PoseDelegateMode(val label: String) {
    GPU("GPU"),
    CPU("CPU"),
    UNAVAILABLE("MODEL MISSING"),
}

/**
 * Normalized `[0..1]` upright-image hitbox representation of one detected player/target.
 */
data class PoseTarget(
    val headCenter: Point2D,
    val headRadius: Float,
    /** Ordered convex quad `[leftShoulder(11), rightShoulder(12), rightHip(24), leftHip(23)]`. */
    val torsoQuad: List<Point2D>,
    /** Skeleton landmark points (0..32) for optional AI debug overlay. */
    val landmarks: List<Point2D>,
    val detectedTeam: DetectedTeam = DetectedTeam.UNKNOWN,
)

data class PoseDetectionState(
    val targets: List<PoseTarget> = emptyList(),
    val imageWidth: Int = 480,
    val imageHeight: Int = 360,
    val inferenceTimeMs: Long = 0L,
    val activeDelegate: PoseDelegateMode = PoseDelegateMode.UNAVAILABLE,
)

/**
 * Markerless, zero-printing, 100% offline pose hit detector modeled after
 * `google-ai-edge/mediapipe-samples` (`examples/pose_landmarker/android`).
 *
 * - Loads bundled `assets/models/pose_landmarker_lite.task` strictly locally (no network).
 * - Tries GPU delegate first with automatic CPU fallback for older phones (e.g. OPPO F11).
 * - Projects Head region (landmarks `0..10`) and Torso polygon (`11, 12, 23, 24`) to screen space.
 * - Evaluates shots & shotgun multi-pellet spreads returning `NONE`, `BODY`, `HEAD`, or `FRIENDLY`.
 */
class OfflinePoseHitDetector(
    private val context: Context,
) {
    companion object {
        const val MODEL_ASSET_PATH = "models/pose_landmarker_lite.task"
        private const val MAX_POSES = 4
        private const val GOLDEN_ANGLE_RAD = 2.39996323f // ~137.5 degrees

        val SKELETON_BONES: List<Pair<Int, Int>> = listOf(
            11 to 12, 11 to 23, 12 to 24, 23 to 24,
            11 to 13, 13 to 15, 12 to 14, 14 to 16,
            23 to 25, 25 to 27, 24 to 26, 26 to 28,
        )

        /**
         * Maps normalized `[0..1]` upright camera coordinates into Compose `FILL_CENTER`
         * screen pixel coordinates, correctly compensating for aspect ratio cropping.
         */
        fun mapNormalizedToScreen(
            point: Point2D,
            imageWidth: Int,
            imageHeight: Int,
            screenWidth: Float,
            screenHeight: Float,
        ): Point2D {
            if (imageWidth <= 0 || imageHeight <= 0 || screenWidth <= 0f || screenHeight <= 0f) {
                return Point2D(point.x * screenWidth, point.y * screenHeight)
            }
            val scale = max(screenWidth / imageWidth.toFloat(), screenHeight / imageHeight.toFloat())
            val scaledW = imageWidth * scale
            val scaledH = imageHeight * scale
            val offsetX = (screenWidth - scaledW) / 2f
            val offsetY = (screenHeight - scaledH) / 2f
            return Point2D(
                x = point.x * scaledW + offsetX,
                y = point.y * scaledH + offsetY,
            )
        }

        /**
         * Maps a normalized radius into screen pixels using the same `FILL_CENTER` scale factor.
         */
        fun mapRadiusToScreen(
            normRadius: Float,
            imageWidth: Int,
            imageHeight: Int,
            screenWidth: Float,
            screenHeight: Float,
        ): Float {
            if (imageWidth <= 0 || imageHeight <= 0) return normRadius * min(screenWidth, screenHeight)
            val scale = max(screenWidth / imageWidth.toFloat(), screenHeight / imageHeight.toFloat())
            return normRadius * min(imageWidth, imageHeight) * scale
        }

        /**
         * Pure Kotlin point-in-polygon ray-casting test for convex/concave torso quads.
         */
        fun pointInQuad(px: Float, py: Float, quad: List<Point2D>): Boolean {
            if (quad.size < 3) return false
            var inside = false
            var j = quad.lastIndex
            for (i in quad.indices) {
                val xi = quad[i].x
                val yi = quad[i].y
                val xj = quad[j].x
                val yj = quad[j].y
                val intersect = ((yi > py) != (yj > py)) &&
                    (px < (xj - xi) * (py - yi) / ((yj - yi).takeIf { it != 0f } ?: 1e-6f) + xi)
                if (intersect) inside = !inside
                j = i
            }
            return inside
        }

        /**
         * Deterministic hit evaluation for a screen-space crosshair & optional pellet spread.
         * Prioritizes `HEAD` > `BODY`, and converts enemy hits to `FRIENDLY` in TDM when
         * the torso team matches [shooterTeam].
         */
        fun evaluateTargets(
            targets: List<PoseTarget>,
            imageWidth: Int,
            imageHeight: Int,
            screenWidth: Float,
            screenHeight: Float,
            crosshairX: Float,
            crosshairY: Float,
            spreadRadius: Float,
            pellets: Int,
            gameMode: GameMode,
            shooterTeam: TeamPreference,
        ): ShotHitResult {
            if (targets.isEmpty() || screenWidth <= 0f || screenHeight <= 0f) {
                return ShotHitResult.NONE
            }

            val sampleCount = pellets.coerceAtLeast(1)
            val rays = ArrayList<Point2D>(sampleCount)
            if (sampleCount == 1 || spreadRadius <= 0f) {
                rays.add(Point2D(crosshairX, crosshairY))
            } else {
                rays.add(Point2D(crosshairX, crosshairY))
                for (i in 1 until sampleCount) {
                    val r = spreadRadius * kotlin.math.sqrt(i.toFloat() / sampleCount.toFloat())
                    val angle = i * GOLDEN_ANGLE_RAD
                    rays.add(
                        Point2D(
                            x = crosshairX + cos(angle) * r,
                            y = crosshairY + sin(angle) * r,
                        ),
                    )
                }
            }

            var hitBody = false
            var hitFriendly = false

            for (target in targets) {
                val headScreen = mapNormalizedToScreen(
                    target.headCenter,
                    imageWidth,
                    imageHeight,
                    screenWidth,
                    screenHeight,
                )
                val headRadiusScreen = mapRadiusToScreen(
                    target.headRadius,
                    imageWidth,
                    imageHeight,
                    screenWidth,
                    screenHeight,
                )
                val torsoScreen = target.torsoQuad.map {
                    mapNormalizedToScreen(it, imageWidth, imageHeight, screenWidth, screenHeight)
                }
                val isFriendly = gameMode == GameMode.TDM &&
                    TeamColorSampler.isFriendlyFire(shooterTeam, target.detectedTeam)

                for (ray in rays) {
                    val distToHead = hypot(ray.x - headScreen.x, ray.y - headScreen.y)
                    if (distToHead <= headRadiusScreen) {
                        return if (isFriendly) ShotHitResult.FRIENDLY else ShotHitResult.HEAD
                    }
                    if (pointInQuad(ray.x, ray.y, torsoScreen)) {
                        if (isFriendly) {
                            hitFriendly = true
                        } else {
                            hitBody = true
                        }
                    }
                }
            }

            return when {
                hitBody -> ShotHitResult.BODY
                hitFriendly -> ShotHitResult.FRIENDLY
                else -> ShotHitResult.NONE
            }
        }
    }

    private var poseLandmarker: PoseLandmarker? = null
    private var activeDelegate: PoseDelegateMode = PoseDelegateMode.UNAVAILABLE
    private val latestBitmapRef = AtomicReference<Bitmap?>(null)

    @Volatile
    private var screenWidthPx: Float = 1080f

    @Volatile
    private var screenHeightPx: Float = 1920f

    @Volatile
    private var lastFrameStartMs: Long = 0L

    @Volatile
    private var currentGameMode: GameMode = GameMode.SOLO

    @Volatile
    private var currentShooterTeam: TeamPreference = TeamPreference.AUTO

    @Volatile
    private var colorTolerance: Float = 0.22f

    private val _stateFlow = MutableStateFlow(PoseDetectionState())
    val stateFlow: StateFlow<PoseDetectionState> = _stateFlow.asStateFlow()

    fun updateViewport(widthPx: Float, heightPx: Float) {
        screenWidthPx = widthPx
        screenHeightPx = heightPx
    }

    fun updateMatchContext(
        gameMode: GameMode,
        shooterTeam: TeamPreference,
        teamColorTolerance: Float,
    ) {
        currentGameMode = gameMode
        currentShooterTeam = shooterTeam
        colorTolerance = teamColorTolerance
    }

    /**
     * Initializes MediaPipe `PoseLandmarker` offline using bundled `pose_landmarker_lite.task`.
     * Attempts GPU delegate first, then seamlessly falls back to CPU delegate on error.
     */
    @Synchronized
    fun initialize(): PoseDelegateMode {
        if (poseLandmarker != null) return activeDelegate

        if (tryCreateLandmarker(Delegate.GPU)) {
            activeDelegate = PoseDelegateMode.GPU
        } else if (tryCreateLandmarker(Delegate.CPU)) {
            activeDelegate = PoseDelegateMode.CPU
        } else {
            activeDelegate = PoseDelegateMode.UNAVAILABLE
        }
        _stateFlow.value = _stateFlow.value.copy(activeDelegate = activeDelegate)
        return activeDelegate
    }

    private fun tryCreateLandmarker(delegate: Delegate): Boolean = try {
        val baseOptions = BaseOptions.builder()
            .setModelAssetPath(MODEL_ASSET_PATH)
            .setDelegate(delegate)
            .build()

        val options = PoseLandmarker.PoseLandmarkerOptions.builder()
            .setBaseOptions(baseOptions)
            .setRunningMode(RunningMode.LIVE_STREAM)
            .setNumPoses(MAX_POSES)
            .setMinPoseDetectionConfidence(0.50f)
            .setMinPosePresenceConfidence(0.50f)
            .setMinTrackingConfidence(0.50f)
            .setResultListener { result, mpImage ->
                onLivestreamResult(result, mpImage.width, mpImage.height)
            }
            .setErrorListener {
                // Keep gameplay uninterrupted on transient inference errors
            }
            .build()

        poseLandmarker = PoseLandmarker.createFromOptions(context, options)
        true
    } catch (_: Throwable) {
        poseLandmarker = null
        false
    }

    /**
     * Converts a CameraX RGBA `ImageProxy` into an upright Bitmap and dispatches async inference.
     */
    fun analyzeFrame(imageProxy: ImageProxy, isFrontCamera: Boolean) {
        val landmarker = poseLandmarker
        if (landmarker == null) {
            imageProxy.close()
            return
        }

        val frameTime = SystemClock.uptimeMillis()
        lastFrameStartMs = frameTime

        val rotationDegrees = imageProxy.imageInfo.rotationDegrees
        val width = imageProxy.width
        val height = imageProxy.height

        val rotatedBitmap = try {
            val bitmapBuffer = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            imageProxy.use { proxy ->
                bitmapBuffer.copyPixelsFromBuffer(proxy.planes[0].buffer)
            }
            val matrix = Matrix().apply {
                postRotate(rotationDegrees.toFloat())
                if (isFrontCamera) {
                    postScale(-1f, 1f)
                }
            }
            val upright = Bitmap.createBitmap(
                bitmapBuffer,
                0,
                0,
                bitmapBuffer.width,
                bitmapBuffer.height,
                matrix,
                true,
            )
            if (upright !== bitmapBuffer) {
                bitmapBuffer.recycle()
            }
            upright
        } catch (_: Throwable) {
            return
        }

        // Retain latest upright bitmap safely for TDM 5x5 torso HSV sampling.
        // On API 30+, avoid manual recycle() so async MediaPipe callbacks never read a recycled buffer.
        latestBitmapRef.set(rotatedBitmap)

        try {
            val mpImage = BitmapImageBuilder(rotatedBitmap).build()
            landmarker.detectAsync(mpImage, frameTime)
        } catch (_: Throwable) {
            // Never crash the live camera loop
        }
    }

    private fun onLivestreamResult(
        result: PoseLandmarkerResult,
        imageWidth: Int,
        imageHeight: Int,
    ) {
        val inferenceMs = (SystemClock.uptimeMillis() - lastFrameStartMs).coerceAtLeast(0L)
        val sampleBitmap = latestBitmapRef.get()
        val isTdm = currentGameMode == GameMode.TDM

        val targets = result.landmarks().mapNotNull { pose ->
            if (pose.size < 25) return@mapNotNull null

            val points = pose.map { Point2D(it.x(), it.y()) }

            // Head region derived from landmarks 0..10
            val headPoints = points.subList(0, 11)
            val minHX = headPoints.minOf { it.x }
            val maxHX = headPoints.maxOf { it.x }
            val minHY = headPoints.minOf { it.y }
            val maxHY = headPoints.maxOf { it.y }
            val headCenter = Point2D((minHX + maxHX) * 0.5f, (minHY + maxHY) * 0.5f)
            val rawRadius = max(maxHX - minHX, maxHY - minHY) * 0.65f
            val headRadius = rawRadius.coerceIn(0.035f, 0.22f)

            // Torso polygon: shoulders (11, 12) + hips (24, 23)
            val torsoQuad = listOf(points[11], points[12], points[24], points[23])

            val team = if (isTdm && sampleBitmap != null && !sampleBitmap.isRecycled) {
                runCatching {
                    TeamColorSampler.sampleTorsoTeam(sampleBitmap, torsoQuad, colorTolerance).team
                }.getOrDefault(DetectedTeam.UNKNOWN)
            } else {
                DetectedTeam.UNKNOWN
            }

            PoseTarget(
                headCenter = headCenter,
                headRadius = headRadius,
                torsoQuad = torsoQuad,
                landmarks = points,
                detectedTeam = team,
            )
        }

        _stateFlow.value = PoseDetectionState(
            targets = targets,
            imageWidth = imageWidth,
            imageHeight = imageHeight,
            inferenceTimeMs = inferenceMs,
            activeDelegate = activeDelegate,
        )
    }

    /**
     * Evaluates a shot fired at `(crosshairX, crosshairY)` in screen pixels.
     */
    fun evaluateShot(
        crosshairX: Float,
        crosshairY: Float,
        spreadRadius: Float = 0f,
        pellets: Int = 1,
    ): ShotHitResult {
        val state = _stateFlow.value
        return evaluateTargets(
            targets = state.targets,
            imageWidth = state.imageWidth,
            imageHeight = state.imageHeight,
            screenWidth = screenWidthPx,
            screenHeight = screenHeightPx,
            crosshairX = crosshairX,
            crosshairY = crosshairY,
            spreadRadius = spreadRadius,
            pellets = pellets,
            gameMode = currentGameMode,
            shooterTeam = currentShooterTeam,
        )
    }

    @Synchronized
    fun close() {
        try {
            poseLandmarker?.close()
        } catch (_: Throwable) {
            // Safe teardown
        } finally {
            poseLandmarker = null
        }
        latestBitmapRef.set(null)
    }
}
