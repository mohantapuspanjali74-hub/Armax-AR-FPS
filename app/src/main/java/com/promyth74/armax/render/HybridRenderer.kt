package com.promyth74.armax.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.opengl.Matrix
import android.view.Choreographer
import android.view.TextureView
import android.view.ViewGroup
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.filament.Engine
import com.google.android.filament.View
import com.google.android.filament.android.UiHelper
import com.google.android.filament.utils.ModelViewer
import com.google.android.filament.utils.Utils
import com.promyth74.armax.arsenal.WeaponSkin
import com.promyth74.armax.arsenal.WeaponSpec
import com.promyth74.armax.assets.CustomAssetRegistry
import com.promyth74.armax.assets.ModelCatalog
import com.promyth74.armax.assets.ModelTransform
import com.promyth74.armax.assets.ProceduralFallback25D
import com.promyth74.armax.assets.ResolvedModel
import com.promyth74.armax.data.RenderMode
import java.nio.ByteBuffer
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Shared frame animation parameters applied identically to both Filament 3D and 2.5D Fallback.
 */
data class WeaponAnimState(
    val swayTimeSec: Float = 0f,
    val recoilKick: Float = 0f,      // [0..1]
    val reloadProgress: Float = 0f,  // [0..1], 0 when idle
    val enemyScale: Float = 1f,
)

/**
 * Lightweight enemy descriptor rendered in 2.5D fallback or telemetry overlay.
 */
data class EnemyRenderEntity(
    val id: String,
    val isDrone: Boolean,
    val normX: Float,
    val normY: Float,
    val scale: Float = 1f,
    val hpFraction: Float = 1f,
)

enum class ActiveRenderBackend(val label: String) {
    FILAMENT_3D("3D FILAMENT"),
    FALLBACK_25D("2.5D FALLBACK"),
}

/**
 * Hybrid transparent `.glb` renderer combining:
 * - **Google Filament** translucent `TextureView` layered cleanly over CameraX, automatically
 *   loading Workflow A custom `.glb` overrides (`filesDir/custom_assets/models/`) when present
 *   or Workflow B CC0 starter `.glb` models (`assets/models/basic/`), with idle sway, recoil kick,
 *   reload tilt, and enemy scaling.
 * - **Instant 2.5D Canvas/Sprite fallback** when `RenderMode.FORCE_25D` is enabled in Settings,
 *   when a `.glb` is missing, or if Filament cannot initialize on low-RAM GPUs.
 */
@Composable
fun HybridWeaponOverlay(
    weapon: WeaponSpec,
    skin: WeaponSkin,
    renderMode: RenderMode,
    animState: WeaponAnimState,
    enemies: List<EnemyRenderEntity> = emptyList(),
    onBackendChanged: ((ActiveRenderBackend) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val resolvedWeapon = remember(context, weapon.id) { ModelCatalog.resolveById(context, weapon.id) }
    val modelTransform = remember(context, weapon.id) { CustomAssetRegistry.getTransform(context, weapon.id) }
    val customWeaponSkin = rememberCustomSkinBitmap(context, weapon.id)
    var filamentFailed by remember(renderMode) { mutableStateOf(false) }

    val useFilament = renderMode != RenderMode.FORCE_25D &&
        resolvedWeapon.usingGlb3D &&
        !filamentFailed

    LaunchedEffect(useFilament) {
        onBackendChanged?.invoke(
            if (useFilament) ActiveRenderBackend.FILAMENT_3D else ActiveRenderBackend.FALLBACK_25D,
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Render floating 2.5D AR enemies (drones / zombies) with distance scaling & optional custom skin
        if (enemies.isNotEmpty()) {
            val droneModel = remember(context) { ModelCatalog.resolveById(context, "drone") }
            val zombieModel = remember(context) { ModelCatalog.resolveById(context, "zombie") }
            val droneSkin = rememberCustomSkinBitmap(context, "drone")
            val zombieSkin = rememberCustomSkinBitmap(context, "zombie")
            EnemyLayer25D(
                enemies = enemies,
                droneSpec = droneModel.entry.fallback25D,
                zombieSpec = zombieModel.entry.fallback25D,
                droneSkinBitmap = droneSkin,
                zombieSkinBitmap = zombieSkin,
                swayTimeSec = animState.swayTimeSec,
                globalScale = animState.enemyScale,
            )
        }

        if (useFilament) {
            FilamentWeaponView(
                resolvedModel = resolvedWeapon,
                animState = animState,
                modelTransform = modelTransform,
                onFailure = { filamentFailed = true },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            WeaponFallback25DView(
                spec = resolvedWeapon.entry.fallback25D,
                skin = skin,
                customSkinBitmap = customWeaponSkin,
                animState = animState,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/**
 * Live 3D Filament / 2.5D fallback preview used by the Custom Asset Studio's
 * FPS Model Transform Calibrator so users can align any Meshy AI `.glb` model interactively.
 */
@Composable
fun ModelCalibrationPreview(
    modelId: String,
    transform: ModelTransform,
    reloadToken: Int = 0,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val resolved = remember(context, modelId, reloadToken) {
        ModelCatalog.resolveById(context, modelId)
    }
    val customSkin = rememberCustomSkinBitmap(context, modelId, reloadToken)
    var filamentFailed by remember(modelId, reloadToken) { mutableStateOf(false) }

    if (resolved.usingGlb3D && !filamentFailed) {
        FilamentWeaponView(
            resolvedModel = resolved,
            animState = WeaponAnimState(),
            modelTransform = transform,
            onFailure = { filamentFailed = true },
            modifier = modifier,
        )
    } else {
        Box(modifier = modifier) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val normScale = (transform.scale / 0.58f).coerceIn(0.35f, 2.4f)
                        scaleX = normScale
                        scaleY = normScale
                        translationX = transform.offsetX * size.width * 0.35f
                        translationY = -transform.offsetY * size.height * 0.35f
                        rotationY = transform.yawDeg
                        rotationX = transform.pitchDeg
                        rotationZ = transform.rollDeg
                        cameraDistance = 12f * density
                    },
            ) {
                val spec = resolved.entry.fallback25D
                val w = size.width * 0.62f
                val h = size.height * 0.62f
                val ox = (size.width - w) / 2f
                val oy = (size.height - h) / 2f
                val accent = Color(spec.accentHex)

                spec.layers.forEachIndexed { idx, layer ->
                    if (layer.points.size < 3) return@forEachIndexed
                    val path = Path().apply {
                        val f = layer.points.first()
                        moveTo(ox + f.x * w, oy + f.y * h)
                        for (i in 1 until layer.points.size) {
                            val p = layer.points[i]
                            lineTo(ox + p.x * w, oy + p.y * h)
                        }
                        close()
                    }
                    if (idx == 0 && customSkin != null) {
                        clipPath(path) {
                            drawImage(
                                image = customSkin.asImageBitmap(),
                                dstOffset = IntOffset(ox.toInt(), oy.toInt()),
                                dstSize = IntSize(w.toInt().coerceAtLeast(1), h.toInt().coerceAtLeast(1)),
                            )
                        }
                    } else {
                        drawPath(path, color = Color(layer.fillHex))
                    }
                    drawPath(path, color = accent.copy(alpha = 0.85f), style = Stroke(width = 2.5f))
                }
            }
        }
    }
}

@Composable
private fun rememberCustomSkinBitmap(
    context: Context,
    slotId: String,
    reloadToken: Int = 0,
): Bitmap? {
    var bitmap by remember(slotId, reloadToken) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(context, slotId, reloadToken) {
        bitmap = withContext(Dispatchers.IO) {
            val file = CustomAssetRegistry.findSkinFile(context, slotId) ?: return@withContext null
            runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
        }
    }
    return bitmap
}

@Composable
private fun FilamentWeaponView(
    resolvedModel: ResolvedModel,
    animState: WeaponAnimState,
    modelTransform: ModelTransform,
    onFailure: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val glbBytes = remember(resolvedModel) { mutableStateOf<ByteArray?>(null) }

    LaunchedEffect(resolvedModel) {
        glbBytes.value = withContext(Dispatchers.IO) {
            runCatching {
                val custom = resolvedModel.customFile
                if (custom != null && custom.exists()) {
                    custom.readBytes()
                } else {
                    context.assets.open(resolvedModel.entry.glbAssetPath).use { it.readBytes() }
                }
            }.getOrNull()
        }
    }

    var viewerRef by remember { mutableStateOf<ModelViewer?>(null) }
    var engineRef by remember { mutableStateOf<Engine?>(null) }
    val transformMatrix = remember { FloatArray(16) }

    val choreographer = remember { Choreographer.getInstance() }
    val latestAnim by rememberUpdatedState(animState)
    val latestTransform by rememberUpdatedState(modelTransform)

    val frameCallback = remember {
        object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                val mv = viewerRef ?: return
                val anim = latestAnim
                val tf = latestTransform.clamped()
                runCatching {
                    // Apply calibrated FPS transform + smooth idle sway, recoil kick, and reload tilt
                    mv.asset?.let { asset ->
                        val tm = mv.engine.transformManager
                        val inst = tm.getInstance(asset.root)
                        if (inst != 0) {
                            val swayX = sin(anim.swayTimeSec * 1.8f) * 0.03f
                            val swayY = cos(anim.swayTimeSec * 3.1f) * 0.018f
                            val recoilZ = anim.recoilKick * 0.16f
                            val recoilPitch = anim.recoilKick * 12f
                            val reloadTilt = sin(anim.reloadProgress * Math.PI.toFloat()) * 42f
                            val reloadDrop = -sin(anim.reloadProgress * Math.PI.toFloat()) * 0.25f

                            Matrix.setIdentityM(transformMatrix, 0)
                            Matrix.translateM(
                                transformMatrix, 0,
                                tf.offsetX + swayX,
                                tf.offsetY + swayY + reloadDrop,
                                tf.offsetZ + recoilZ,
                            )
                            Matrix.rotateM(transformMatrix, 0, tf.pitchDeg + recoilPitch - reloadTilt * 0.4f, 1f, 0f, 0f)
                            Matrix.rotateM(transformMatrix, 0, tf.yawDeg, 0f, 1f, 0f)
                            Matrix.rotateM(transformMatrix, 0, tf.rollDeg + reloadTilt, 0f, 0f, 1f)
                            Matrix.scaleM(transformMatrix, 0, tf.scale, tf.scale, tf.scale)
                            tm.setTransform(inst, transformMatrix)
                        }
                    }
                    mv.render(frameTimeNanos)
                }
                choreographer.postFrameCallback(this)
            }
        }
    }

    LaunchedEffect(glbBytes.value, viewerRef) {
        val bytes = glbBytes.value ?: return@LaunchedEffect
        val mv = viewerRef ?: return@LaunchedEffect
        runCatching {
            val buffer = ByteBuffer.allocateDirect(bytes.size).apply {
                put(bytes)
                rewind()
            }
            mv.loadModelGlb(buffer)
            mv.transformToUnitCube()
        }.onFailure {
            onFailure()
        }
    }

    DisposableEffect(Unit) {
        choreographer.postFrameCallback(frameCallback)
        onDispose {
            choreographer.removeFrameCallback(frameCallback)
            runCatching { viewerRef?.destroyModel() }
            runCatching { engineRef?.destroy() }
            viewerRef = null
            engineRef = null
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            val textureView = TextureView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
                isOpaque = false
            }
            try {
                Utils.init()
                val engine = Engine.create()
                val uiHelper = UiHelper(UiHelper.ContextErrorPolicy.DONT_CHECK).apply {
                    isOpaque = false
                }
                val modelViewer = ModelViewer(textureView, engine, uiHelper).apply {
                    view.blendMode = View.BlendMode.TRANSLUCENT
                    scene.skybox = null
                    renderer.clearOptions = renderer.clearOptions.apply {
                        clear = true
                    }
                }
                engineRef = engine
                viewerRef = modelViewer
            } catch (_: Throwable) {
                onFailure()
            }
            textureView
        },
    )
}

@Composable
private fun WeaponFallback25DView(
    spec: ProceduralFallback25D,
    skin: WeaponSkin,
    customSkinBitmap: Bitmap?,
    animState: WeaponAnimState,
    modifier: Modifier = Modifier,
) {
    val swayX = sin(animState.swayTimeSec * 1.8f) * 8f
    val swayY = cos(animState.swayTimeSec * 3.1f) * 5f
    val reloadArc = sin(animState.reloadProgress * Math.PI.toFloat())
    val primaryTint = Color(skin.primaryTintHex)
    val accentTint = Color(skin.accentHex)

    Box(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = size.width * 0.16f + swayX + animState.recoilKick * 24f
                    translationY = size.height * 0.30f + swayY + animState.recoilKick * 14f + reloadArc * 95f
                    rotationZ = -8f - animState.recoilKick * 11f - reloadArc * 38f
                    rotationY = -18f + animState.recoilKick * 6f
                    cameraDistance = 12f * density
                },
        ) {
            val w = size.width * 0.68f
            val h = size.height * 0.34f
            val ox = size.width * 0.16f
            val oy = size.height * 0.36f

            spec.layers.forEachIndexed { idx, layer ->
                if (layer.points.size < 3) return@forEachIndexed
                val faceColor = if (idx == 0) primaryTint else Color(layer.fillHex)
                val depthColor = Color(layer.depthFillHex)

                val backPath = Path().apply {
                    val f = layer.points.first()
                    moveTo(ox + (f.x + layer.depthOffsetX) * w, oy + (f.y + layer.depthOffsetY) * h)
                    for (i in 1 until layer.points.size) {
                        val p = layer.points[i]
                        lineTo(ox + (p.x + layer.depthOffsetX) * w, oy + (p.y + layer.depthOffsetY) * h)
                    }
                    close()
                }
                drawPath(backPath, color = depthColor)

                val frontPath = Path().apply {
                    val f = layer.points.first()
                    moveTo(ox + f.x * w, oy + f.y * h)
                    for (i in 1 until layer.points.size) {
                        val p = layer.points[i]
                        lineTo(ox + p.x * w, oy + p.y * h)
                    }
                    close()
                }
                if (idx == 0 && customSkinBitmap != null) {
                    clipPath(frontPath) {
                        drawImage(
                            image = customSkinBitmap.asImageBitmap(),
                            dstOffset = IntOffset(ox.toInt(), oy.toInt()),
                            dstSize = IntSize(w.toInt().coerceAtLeast(1), h.toInt().coerceAtLeast(1)),
                        )
                    }
                } else {
                    drawPath(frontPath, color = faceColor)
                }
                drawPath(
                    frontPath,
                    color = accentTint.copy(alpha = 0.72f),
                    style = Stroke(width = 2.5f),
                )
            }
        }
    }
}

@Composable
private fun EnemyLayer25D(
    enemies: List<EnemyRenderEntity>,
    droneSpec: ProceduralFallback25D,
    zombieSpec: ProceduralFallback25D,
    droneSkinBitmap: Bitmap?,
    zombieSkinBitmap: Bitmap?,
    swayTimeSec: Float,
    globalScale: Float,
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val sw = size.width
        val sh = size.height

        enemies.forEachIndexed { idx, entity ->
            val spec = if (entity.isDrone) droneSpec else zombieSpec
            val customSkin = if (entity.isDrone) droneSkinBitmap else zombieSkinBitmap
            val bobY = if (entity.isDrone) sin(swayTimeSec * 2.6f + idx) * 14f else 0f
            val boxW = 140f * entity.scale * globalScale
            val boxH = (if (entity.isDrone) 120f else 190f) * entity.scale * globalScale
            val ox = entity.normX * sw - boxW / 2f
            val oy = entity.normY * sh - boxH / 2f + bobY
            val accent = Color(spec.accentHex)

            spec.layers.forEachIndexed { layerIdx, layer ->
                if (layer.points.size < 3) return@forEachIndexed
                val path = Path().apply {
                    val f = layer.points.first()
                    moveTo(ox + f.x * boxW, oy + f.y * boxH)
                    for (i in 1 until layer.points.size) {
                        val p = layer.points[i]
                        lineTo(ox + p.x * boxW, oy + p.y * boxH)
                    }
                    close()
                }
                if (layerIdx == 0 && customSkin != null) {
                    clipPath(path) {
                        drawImage(
                            image = customSkin.asImageBitmap(),
                            dstOffset = IntOffset(ox.toInt(), oy.toInt()),
                            dstSize = IntSize(boxW.toInt().coerceAtLeast(1), boxH.toInt().coerceAtLeast(1)),
                        )
                    }
                } else {
                    drawPath(path, color = Color(layer.fillHex))
                }
                drawPath(path, color = accent.copy(alpha = 0.8f), style = Stroke(width = 2f))
            }

            // Compact enemy HP bar
            val barW = boxW * 0.65f
            val barX = ox + (boxW - barW) / 2f
            val barY = oy - 14f
            drawRect(
                color = Color(0xAA0B0F17),
                topLeft = Offset(barX, barY),
                size = androidx.compose.ui.geometry.Size(barW, 6f),
            )
            drawRect(
                color = accent,
                topLeft = Offset(barX, barY),
                size = androidx.compose.ui.geometry.Size(barW * entity.hpFraction.coerceIn(0f, 1f), 6f),
            )
        }
    }
}
