package com.promyth74.armax.ui

import android.Manifest
import android.annotation.SuppressLint
import android.view.MotionEvent
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.promyth74.armax.R
import com.promyth74.armax.ar.ArCameraEngine
import com.promyth74.armax.ar.GpsStatus
import com.promyth74.armax.ar.RuntimeCapabilityProbe
import com.promyth74.armax.ar.TrackingMode
import com.promyth74.armax.arsenal.WeaponRegistry
import com.promyth74.armax.core.camera.CameraPermissions
import com.promyth74.armax.core.theme.TacticalAmber
import com.promyth74.armax.core.theme.TacticalCrimson
import com.promyth74.armax.core.theme.TacticalCyan
import com.promyth74.armax.core.theme.TacticalGreen
import com.promyth74.armax.core.theme.TacticalInk
import com.promyth74.armax.core.theme.TacticalMuted
import com.promyth74.armax.core.ui.ArmaxScaffold
import com.promyth74.armax.core.ui.PermissionGateCard
import com.promyth74.armax.core.ui.TacticalActionButton
import com.promyth74.armax.core.ui.TacticalBevelCard
import com.promyth74.armax.core.ui.TacticalStatusPill
import com.promyth74.armax.data.ArmaxSettings
import com.promyth74.armax.haptics.HapticsEngine
import com.promyth74.armax.render.ActiveRenderBackend
import com.promyth74.armax.render.EnemyRenderEntity
import com.promyth74.armax.render.HybridWeaponOverlay
import com.promyth74.armax.render.WeaponAnimState
import com.promyth74.armax.ui.arena.CombatOverlayCanvas
import com.promyth74.armax.ui.arena.FloatingDamage
import com.promyth74.armax.ui.arena.HitboxSkeletonOverlay
import com.promyth74.armax.ui.arena.RpgProjectileVfx
import com.promyth74.armax.vision.OfflinePoseHitDetector
import com.promyth74.armax.vision.PoseDelegateMode
import com.promyth74.armax.vision.ShotHitResult
import kotlin.math.abs
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@SuppressLint("ClickableViewAccessibility")
@Composable
fun ArmaxHomeScreen(
    settings: ArmaxSettings = ArmaxSettings(),
    onSelectWeapon: ((String) -> Unit)? = null,
    onBack: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var refreshTick by remember { mutableIntStateOf(0) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var viewportW by remember { mutableFloatStateOf(0f) }
    var viewportH by remember { mutableFloatStateOf(0f) }
    var activeBackend by remember { mutableStateOf(ActiveRenderBackend.FALLBACK_25D) }

    val weapon = remember(settings.selectedWeaponId) { WeaponRegistry.weaponById(settings.selectedWeaponId) }
    val skin = remember(settings.selectedSkinId) { WeaponRegistry.skinById(settings.selectedSkinId) }

    // Combat animation & weapon states
    var ammo by remember(weapon.id) { mutableIntStateOf(weapon.magazineSize) }
    var reloadProgress by remember(weapon.id) { mutableFloatStateOf(0f) }
    var isReloading by remember(weapon.id) { mutableStateOf(false) }
    var scopeZoom by remember(weapon.id) { mutableIntStateOf(0) }
    var swayTimeSec by remember { mutableFloatStateOf(0f) }
    var recoilKick by remember { mutableFloatStateOf(0f) }
    var muzzleFlashAlpha by remember { mutableFloatStateOf(0f) }
    var screenShake by remember { mutableFloatStateOf(0f) }
    var hitMarkerType by remember { mutableStateOf<ShotHitResult?>(null) }
    var hitMarkerAlpha by remember { mutableFloatStateOf(0f) }
    var rpgVfx by remember { mutableStateOf<RpgProjectileVfx?>(null) }
    var floatingDamages by remember { mutableStateOf<List<FloatingDamage>>(emptyList()) }
    var damageCounter by remember { mutableLongStateOf(0L) }
    var playerHp by remember { mutableIntStateOf(100) }

    // Demo Solo AR enemies (Drone + Zombie) so player immediately sees 2.5D/3D targets
    var soloEnemies by remember {
        mutableStateOf(
            listOf(
                EnemyRenderEntity("drone_1", isDrone = true, normX = 0.28f, normY = 0.36f, scale = 0.92f, hpFraction = 1f),
                EnemyRenderEntity("zombie_1", isDrone = false, normX = 0.72f, normY = 0.50f, scale = 0.96f, hpFraction = 1f),
            ),
        )
    }

    val capabilities = remember(context, refreshTick) {
        RuntimeCapabilityProbe.inspect(context)
    }
    val haptics = remember(context) { HapticsEngine(context) }
    val hitDetector = remember(context) {
        OfflinePoseHitDetector(context).apply { initialize() }
    }
    val cameraEngine = remember(context, hitDetector) {
        ArCameraEngine(context, hitDetector)
    }

    val poseState by hitDetector.stateFlow.collectAsStateWithLifecycle()
    val engineStats by cameraEngine.statsFlow.collectAsStateWithLifecycle()
    val trackingPose by cameraEngine.trackingPoseFlow.collectAsStateWithLifecycle()

    LaunchedEffect(settings.selectedGameMode, settings.teamPreference, settings.teamColorTolerance) {
        hitDetector.updateMatchContext(
            gameMode = settings.selectedGameMode,
            shooterTeam = settings.teamPreference,
            teamColorTolerance = settings.teamColorTolerance,
        )
    }

    // Smooth 60Hz animation tick for sway, recoil decay, muzzle flash, damage numbers & RPG flight
    LaunchedEffect(Unit) {
        val dt = 0.016f
        while (true) {
            swayTimeSec += dt
            if (recoilKick > 0f) recoilKick = (recoilKick - dt * 5.2f).coerceAtLeast(0f)
            if (muzzleFlashAlpha > 0f) muzzleFlashAlpha = (muzzleFlashAlpha - dt * 11f).coerceAtLeast(0f)
            if (hitMarkerAlpha > 0f) hitMarkerAlpha = (hitMarkerAlpha - dt * 3.4f).coerceAtLeast(0f)
            if (screenShake > 0f) screenShake = (screenShake - dt * 4.5f).coerceAtLeast(0f)
            if (floatingDamages.isNotEmpty()) {
                floatingDamages = floatingDamages
                    .map { it.copy(age = it.age + dt * 1.15f) }
                    .filter { it.age < 1f }
            }
            rpgVfx?.let { vfx ->
                rpgVfx = if (vfx.blastAge < 0f) {
                    val nextP = vfx.progress + dt * 2.2f
                    if (nextP >= 1f) {
                        haptics.playExplosion(settings)
                        screenShake = 1.0f
                        RpgProjectileVfx(progress = 1f, blastAge = 0f)
                    } else {
                        vfx.copy(progress = nextP)
                    }
                } else {
                    val nextB = vfx.blastAge + dt * 2.0f
                    if (nextB >= 1f) null else vfx.copy(blastAge = nextB)
                }
            }
            delay(16L)
        }
    }

    // Low-HP heartbeat pulse
    LaunchedEffect(playerHp, settings.vibrationEnabled) {
        while (playerHp in 1..25) {
            haptics.playLowHpHeartbeat(settings)
            delay(950L)
        }
    }

    fun triggerReload() {
        if (isReloading || ammo >= weapon.magazineSize) return
        isReloading = true
        haptics.playReload(settings)
        scope.launch {
            val totalMs = (weapon.reloadSeconds * 1000f).toLong().coerceAtLeast(400L)
            val steps = 20
            val stepMs = totalMs / steps
            for (i in 1..steps) {
                reloadProgress = i.toFloat() / steps.toFloat()
                delay(stepMs)
            }
            ammo = weapon.magazineSize
            reloadProgress = 0f
            isReloading = false
        }
    }

    fun fireShot() {
        if (isReloading) return
        if (ammo <= 0) {
            triggerReload()
            return
        }
        ammo--
        recoilKick = weapon.recoilKick
        muzzleFlashAlpha = 1f
        screenShake = (weapon.recoilKick * 0.45f).coerceAtLeast(0.12f)
        haptics.playWeaponFire(weapon.weaponClass, settings)

        if (weapon.isExplosive) {
            rpgVfx = RpgProjectileVfx(progress = 0f, blastAge = -1f)
            val id = ++damageCounter
            floatingDamages = floatingDamages + FloatingDamage(id, "AOE -${weapon.bodyDamage}", 0.50f, 0.46f, 0f, isHeadshot = true)
            hitMarkerType = ShotHitResult.BODY
            hitMarkerAlpha = 1f
            return
        }

        val hit = hitDetector.evaluateShot(
            crosshairX = viewportW * 0.5f,
            crosshairY = viewportH * 0.5f,
            spreadRadius = weapon.spreadRadiusPx,
            pellets = weapon.pellets,
        )

        // If no live human pose hit, also check center proximity against AR drone/zombie demo targets
        val effectiveHit = if (hit != ShotHitResult.NONE) {
            hit
        } else {
            val hitDemo = soloEnemies.firstOrNull { e ->
                abs(e.normX - 0.5f) < 0.14f && abs(e.normY - 0.5f) < 0.18f
            }
            if (hitDemo != null) {
                soloEnemies = soloEnemies.map { e ->
                    if (e.id == hitDemo.id) {
                        val nextHp = (e.hpFraction - 0.25f)
                        e.copy(hpFraction = if (nextHp <= 0f) 1f else nextHp)
                    } else e
                }
                ShotHitResult.BODY
            } else {
                ShotHitResult.NONE
            }
        }

        hitMarkerType = effectiveHit
        if (effectiveHit != ShotHitResult.NONE) {
            hitMarkerAlpha = 1f
            val dmgText = when (effectiveHit) {
                ShotHitResult.HEAD -> "HEAD -${weapon.headshotDamage}"
                ShotHitResult.BODY -> "-${if (weapon.pellets > 1) weapon.bodyDamage * weapon.pellets else weapon.bodyDamage}"
                ShotHitResult.FRIENDLY -> "BLOCKED"
                ShotHitResult.NONE -> ""
            }
            val id = ++damageCounter
            floatingDamages = floatingDamages + FloatingDamage(
                id = id,
                text = dmgText,
                normX = 0.50f,
                normY = 0.44f,
                age = 0f,
                isHeadshot = effectiveHit == ShotHitResult.HEAD,
                isFriendly = effectiveHit == ShotHitResult.FRIENDLY,
            )
            when (effectiveHit) {
                ShotHitResult.HEAD -> haptics.playHeadshot(settings)
                ShotHitResult.BODY -> haptics.playHitMarker(settings)
                ShotHitResult.FRIENDLY -> Unit
                ShotHitResult.NONE -> Unit
            }
        }
    }

    val previewView = remember(context) {
        PreviewView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    LaunchedEffect(
        capabilities.hasCameraPermission,
        lifecycleOwner,
        previewView,
        settings.lowResPreview480p,
        settings.arCoreEnabled,
    ) {
        if (!capabilities.hasCameraPermission) return@LaunchedEffect
        cameraEngine.bind(
            lifecycleOwner = lifecycleOwner,
            previewView = previewView,
            lowRes480p = settings.lowResPreview480p,
            arCoreEnabled = settings.arCoreEnabled,
        ).onFailure { err ->
            cameraError = err.localizedMessage ?: "Camera unavailable"
        }
    }

    DisposableEffect(cameraEngine, hitDetector) {
        onDispose {
            cameraEngine.release()
            hitDetector.close()
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { refreshTick++ }

    val optionalLocationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { refreshTick++ }

    val shakeX = sin(swayTimeSec * 58f) * screenShake * 18f
    val shakeY = sin(swayTimeSec * 44f) * screenShake * 14f
    val lowHpPulse = if (playerHp <= 25) (0.5f + 0.5f * sin(swayTimeSec * 6.5f)) else 0f

    ArmaxScaffold(
        modifier = Modifier
            .onSizeChanged { size ->
                viewportW = size.width.toFloat()
                viewportH = size.height.toFloat()
                hitDetector.updateViewport(viewportW, viewportH)
            }
            .graphicsLayer {
                translationX = shakeX
                translationY = shakeY
            },
    ) {
        if (capabilities.hasCameraPermission) {
            AndroidView(
                factory = {
                    previewView.apply {
                        setOnTouchListener { view, event ->
                            if (event.action == MotionEvent.ACTION_UP) {
                                cameraEngine.focusAt(this, event.x, event.y)
                                view.performClick()
                            }
                            true
                        }
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                PermissionGateCard(
                    title = stringResource(R.string.camera_permission_title),
                    body = stringResource(R.string.camera_permission_body),
                    buttonLabel = stringResource(R.string.grant_camera),
                    onRequestPermission = {
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    },
                )
            }
        }

        // Hybrid 3D Filament / 2.5D Fallback Weapon + Enemies Layer
        HybridWeaponOverlay(
            weapon = weapon,
            skin = skin,
            renderMode = settings.renderMode,
            animState = WeaponAnimState(
                swayTimeSec = swayTimeSec,
                recoilKick = recoilKick,
                reloadProgress = reloadProgress,
                enemyScale = 1f,
            ),
            enemies = soloEnemies,
            onBackendChanged = { activeBackend = it },
        )

        // Optional AI Hitbox Skeleton Debug Overlay
        if (settings.showAiHitboxSkeleton) {
            HitboxSkeletonOverlay(state = poseState)
        }

        // Esports Combat HUD VFX Overlay
        CombatOverlayCanvas(
            crosshairSpreadPx = weapon.spreadRadiusPx * 0.35f + recoilKick * 34f,
            hitMarkerType = hitMarkerType,
            hitMarkerAlpha = hitMarkerAlpha,
            muzzleFlashAlpha = muzzleFlashAlpha,
            scopeZoom = scopeZoom,
            gyroTiltX = trackingPose.rollDeg * if (settings.gyroEnabled) settings.gyroSensitivity else 0f,
            gyroTiltY = trackingPose.pitchDeg * if (settings.gyroEnabled) settings.gyroSensitivity else 0f,
            rpgVfx = rpgVfx,
            floatingDamages = floatingDamages,
            threatAnglesDeg = listOf(-45f, 130f),
            lowHpAlpha = lowHpPulse,
        )

        // Top HUD status bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back to Lobby",
                                tint = TacticalCyan,
                            )
                        }
                    }
                    Column {
                        Text(
                            text = weapon.name.uppercase(),
                            style = MaterialTheme.typography.titleLarge,
                            color = TacticalInk,
                        )
                        Text(
                            text = "HP $playerHp · ${engineStats.previewLabel} · ${activeBackend.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TacticalMuted,
                        )
                    }
                }
                TacticalStatusPill(
                    text = if (scopeZoom > 0) "${scopeZoom}X SCOPE" else "POSE ${poseState.activeDelegate.label}",
                    accentColor = when {
                        scopeZoom > 0 -> TacticalAmber
                        poseState.activeDelegate == PoseDelegateMode.GPU -> TacticalGreen
                        poseState.activeDelegate == PoseDelegateMode.CPU -> TacticalAmber
                        else -> TacticalCrimson
                    },
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TacticalStatusPill(
                    text = trackingPose.mode.label,
                    accentColor = if (trackingPose.mode == TrackingMode.ARCORE_6DOF) TacticalGreen else TacticalCyan,
                )
                TacticalStatusPill(
                    text = "AI ${engineStats.analysisFps.toInt()} FPS · ${poseState.targets.size} TGT",
                    accentColor = TacticalCyan,
                )
            }

            if (capabilities.gpsStatus == GpsStatus.PERMISSION_NOT_GRANTED) {
                TextButton(
                    onClick = {
                        optionalLocationLauncher.launch(CameraPermissions.OPTIONAL_LOCATION.toTypedArray())
                    },
                ) {
                    Text(
                        text = stringResource(R.string.enable_gps_optional),
                        style = MaterialTheme.typography.labelSmall,
                        color = TacticalAmber,
                    )
                }
            }

            cameraError?.let { err ->
                TacticalStatusPill(text = "CAM: $err", accentColor = TacticalCrimson)
            }
        }

        // Bottom Combat HUD Controls
        TacticalBevelCard(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(12.dp),
            accentColor = TacticalCyan,
            highlighted = true,
            cutPx = 16f,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Quick weapon switcher (all 7 weapons)
                if (onSelectWeapon != null) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(WeaponRegistry.WEAPONS, key = { it.id }) { w ->
                            TacticalStatusPill(
                                text = w.name.uppercase(),
                                accentColor = if (w.id == weapon.id) TacticalAmber else TacticalMuted,
                                modifier = Modifier.clickable { onSelectWeapon(w.id) },
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (isReloading) "RELOADING ${(reloadProgress * 100).toInt()}%" else "AMMO $ammo / ${weapon.magazineSize}",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (ammo == 0) TacticalCrimson else TacticalAmber,
                    )
                    Text(
                        text = "${weapon.fireMode.label} · ${skin.name.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TacticalMuted,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TacticalActionButton(
                        label = "FIRE",
                        onClick = { fireShot() },
                        icon = Icons.Rounded.GpsFixed,
                        accentColor = TacticalAmber,
                        filled = true,
                        modifier = Modifier.weight(1.4f),
                    )
                    TacticalActionButton(
                        label = "RELOAD",
                        onClick = { triggerReload() },
                        icon = Icons.Rounded.Refresh,
                        accentColor = TacticalCyan,
                        filled = false,
                        modifier = Modifier.weight(1f),
                    )
                    if (weapon.supportsScope) {
                        TacticalActionButton(
                            label = when (scopeZoom) {
                                0 -> "4X"
                                4 -> "8X"
                                else -> "HIP"
                            },
                            onClick = {
                                scopeZoom = when (scopeZoom) {
                                    0 -> 4
                                    4 -> 8
                                    else -> 0
                                }
                            },
                            icon = Icons.Rounded.CenterFocusStrong,
                            accentColor = TacticalGreen,
                            filled = scopeZoom > 0,
                            modifier = Modifier.weight(0.8f),
                        )
                    }
                }
            }
        }
    }
}
