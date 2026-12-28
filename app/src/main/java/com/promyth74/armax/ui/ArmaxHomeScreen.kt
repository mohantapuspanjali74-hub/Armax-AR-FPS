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
import com.promyth74.armax.core.theme.TacticalBlueTeam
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
import com.promyth74.armax.data.GameMode
import com.promyth74.armax.game.CustomMatchRule
import com.promyth74.armax.game.EnemyKind
import com.promyth74.armax.game.LootType
import com.promyth74.armax.game.MatchEngine
import com.promyth74.armax.game.PlayerLifeState
import com.promyth74.armax.game.SurvivalSystem
import com.promyth74.armax.haptics.HapticsEngine
import com.promyth74.armax.radar.OfflineGpsRadar
import com.promyth74.armax.radar.RadarBlip
import com.promyth74.armax.radar.RadarBlipType
import com.promyth74.armax.render.ActiveRenderBackend
import com.promyth74.armax.render.EnemyRenderEntity
import com.promyth74.armax.render.HybridWeaponOverlay
import com.promyth74.armax.render.WeaponAnimState
import com.promyth74.armax.ui.arena.CombatOverlayCanvas
import com.promyth74.armax.ui.arena.CornerUavRadar
import com.promyth74.armax.ui.arena.DbnoAndRecallBanner
import com.promyth74.armax.ui.arena.FloatingDamage
import com.promyth74.armax.ui.arena.HealingWheelBar
import com.promyth74.armax.ui.arena.HitboxSkeletonOverlay
import com.promyth74.armax.ui.arena.LootPickupBanner
import com.promyth74.armax.ui.arena.MatchSummaryScreen
import com.promyth74.armax.ui.arena.RpgProjectileVfx
import com.promyth74.armax.ui.arena.SurvivalScreenVfx
import com.promyth74.armax.ui.arena.TopCompassBar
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

    val rule = remember(settings.customMatchRule) {
        runCatching { CustomMatchRule.valueOf(settings.customMatchRule) }
            .getOrDefault(CustomMatchRule.STANDARD)
    }

    val effectiveWeaponId = remember(rule, settings.selectedWeaponId) {
        MatchEngine.enforcedWeaponForRule(rule, settings.selectedWeaponId)
    }
    val weapon = remember(effectiveWeaponId) { WeaponRegistry.weaponById(effectiveWeaponId) }
    val skin = remember(settings.selectedSkinId) { WeaponRegistry.skinById(settings.selectedSkinId) }

    var refreshTick by remember { mutableIntStateOf(0) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var viewportW by remember { mutableFloatStateOf(0f) }
    var viewportH by remember { mutableFloatStateOf(0f) }
    var activeBackend by remember { mutableStateOf(ActiveRenderBackend.FALLBACK_25D) }

    // Full Phase 5 MatchEngine state
    var matchState by remember(settings.selectedGameMode, rule, settings.callsign, settings.teamPreference) {
        mutableStateOf(
            MatchEngine.startMatch(
                mode = settings.selectedGameMode,
                customRule = rule,
                playerCallsign = settings.callsign,
                playerTeam = settings.teamPreference,
                gpsEnabled = settings.gpsEnabled,
            ),
        )
    }

    var holdingRevive by remember { mutableStateOf(false) }
    val blueZoneAcc = remember { FloatArray(1) }
    val regenAcc = remember { FloatArray(1) }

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
    val gpsRadar = remember(context) { OfflineGpsRadar(context) }

    val poseState by hitDetector.stateFlow.collectAsStateWithLifecycle()
    val engineStats by cameraEngine.statsFlow.collectAsStateWithLifecycle()
    val trackingPose by cameraEngine.trackingPoseFlow.collectAsStateWithLifecycle()
    val radarState by gpsRadar.stateFlow.collectAsStateWithLifecycle()

    LaunchedEffect(settings.gpsEnabled) {
        gpsRadar.start(settings.gpsEnabled)
    }

    DisposableEffect(gpsRadar) {
        onDispose { gpsRadar.stop() }
    }

    // Build radar blips from live Solo enemies & BR loot/safe zone
    val radarBlips = remember(matchState.enemies, matchState.availableLoot, radarState.headingDeg) {
        val enemyBlips = matchState.enemies.map { e ->
            RadarBlip(
                id = e.id,
                label = e.kind.name,
                type = RadarBlipType.ENEMY,
                distanceMeters = (e.distanceNorm * 80.0).coerceAtLeast(4.0),
                relativeBearingDeg = OfflineGpsRadar.relativeBearingDegrees(e.worldYawDeg, radarState.headingDeg),
            )
        }
        val lootBlip = matchState.availableLoot?.let { drop ->
            listOf(
                RadarBlip(
                    id = drop.id,
                    label = drop.type.label,
                    type = RadarBlipType.AIRDROP,
                    distanceMeters = 32.0,
                    relativeBearingDeg = OfflineGpsRadar.relativeBearingDegrees(25f, radarState.headingDeg),
                ),
            )
        } ?: emptyList()
        enemyBlips + lootBlip
    }

    LaunchedEffect(settings.selectedGameMode, settings.teamPreference, settings.teamColorTolerance) {
        hitDetector.updateMatchContext(
            gameMode = settings.selectedGameMode,
            shooterTeam = settings.teamPreference,
            teamColorTolerance = settings.teamColorTolerance,
        )
    }

    // 60Hz game loop driving MatchEngine, SurvivalSystem, VFX, and animations
    LaunchedEffect(matchState.isFinished) {
        if (matchState.isFinished) return@LaunchedEffect
        val dt = 0.032f
        while (!matchState.isFinished) {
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

            var updated = MatchEngine.tick(
                state = matchState,
                dtSec = dt,
                playerTeam = settings.teamPreference,
                blueZoneAccumulator = blueZoneAcc,
                regenAccumulator = regenAcc,
            )
            if (holdingRevive) {
                updated = updated.copy(survival = SurvivalSystem.advanceRevive(updated.survival, dt))
            }
            if (updated.pendingDamageToPlayer > 0) {
                haptics.playDamageTaken(settings)
                screenShake = 0.55f
            }
            matchState = updated
            delay(32L)
        }
    }

    // Low-HP heartbeat pulse
    LaunchedEffect(matchState.survival.isLowHp, settings.vibrationEnabled) {
        while (matchState.survival.isLowHp) {
            haptics.playLowHpHeartbeat(settings)
            delay(950L)
        }
    }

    fun triggerReload() {
        if (isReloading || ammo >= weapon.magazineSize || matchState.survival.lifeState != PlayerLifeState.ALIVE) return
        isReloading = true
        haptics.playReload(settings)
        scope.launch {
            val speedBoost = matchState.survival.speedAndReloadMultiplier
            val totalMs = ((weapon.reloadSeconds / speedBoost) * 1000f).toLong().coerceAtLeast(350L)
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
        if (isReloading || matchState.survival.lifeState != PlayerLifeState.ALIVE) return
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
            val closestEnemy = matchState.enemies.minByOrNull { it.distanceNorm }
            matchState = MatchEngine.registerShot(
                state = matchState,
                hitResult = ShotHitResult.BODY,
                rawBodyDamage = weapon.bodyDamage,
                rawHeadshotDamage = weapon.headshotDamage,
                playerTeam = settings.teamPreference,
                targetEnemyId = closestEnemy?.id,
            )
            val id = ++damageCounter
            floatingDamages = floatingDamages + FloatingDamage(id, "AOE -${weapon.bodyDamage}", 0.50f, 0.46f, 0f, isHeadshot = true)
            hitMarkerType = ShotHitResult.BODY
            hitMarkerAlpha = 1f
            return
        }

        // 1. Check live MediaPipe markerless pose detection first
        val poseHit = hitDetector.evaluateShot(
            crosshairX = viewportW * 0.5f,
            crosshairY = viewportH * 0.5f,
            spreadRadius = weapon.spreadRadiusPx,
            pellets = weapon.pellets,
        )

        // 2. Check 360-degree orientation-projected Solo Drone/Zombie enemies
        var hitEnemyId: String? = null
        val effectiveHit = if (poseHit != ShotHitResult.NONE) {
            poseHit
        } else {
            val hitEnemy = matchState.enemies.firstOrNull { enemy ->
                val sx = MatchEngine.projectEnemyScreenX(enemy.worldYawDeg, trackingPose.azimuthDeg)
                    ?: return@firstOrNull false
                abs(sx - 0.5f) < 0.14f && abs(enemy.verticalNorm - 0.5f) < 0.22f
            }
            if (hitEnemy != null) {
                hitEnemyId = hitEnemy.id
                if (abs(hitEnemy.verticalNorm - 0.42f) < 0.08f) ShotHitResult.HEAD else ShotHitResult.BODY
            } else {
                ShotHitResult.NONE
            }
        }

        matchState = MatchEngine.registerShot(
            state = matchState,
            hitResult = effectiveHit,
            rawBodyDamage = if (weapon.pellets > 1) weapon.bodyDamage * weapon.pellets else weapon.bodyDamage,
            rawHeadshotDamage = weapon.headshotDamage,
            playerTeam = settings.teamPreference,
            targetEnemyId = hitEnemyId,
        )

        hitMarkerType = effectiveHit
        if (effectiveHit != ShotHitResult.NONE) {
            hitMarkerAlpha = 1f
            val dmgText = when {
                effectiveHit == ShotHitResult.FRIENDLY -> "BLOCKED"
                rule == CustomMatchRule.HEADSHOTS_ONLY && effectiveHit == ShotHitResult.BODY -> "HEAD ONLY"
                effectiveHit == ShotHitResult.HEAD -> "HEAD -${weapon.headshotDamage}"
                else -> "-${if (weapon.pellets > 1) weapon.bodyDamage * weapon.pellets else weapon.bodyDamage}"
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
                else -> Unit
            }
        }
    }

    // Project 360-degree Solo enemies into screen space based on live 3DoF/6DoF azimuth
    val projectedEnemies = remember(matchState.enemies, trackingPose.azimuthDeg) {
        matchState.enemies.mapNotNull { enemy ->
            val sx = MatchEngine.projectEnemyScreenX(enemy.worldYawDeg, trackingPose.azimuthDeg)
                ?: return@mapNotNull null
            EnemyRenderEntity(
                id = enemy.id,
                isDrone = enemy.kind == EnemyKind.DRONE,
                normX = sx,
                normY = enemy.verticalNorm,
                scale = enemy.approachScale,
                hpFraction = enemy.hpFraction,
            )
        }
    }
    val offscreenAngles = remember(matchState.enemies, trackingPose.azimuthDeg) {
        MatchEngine.offscreenThreatAngles(matchState.enemies, trackingPose.azimuthDeg)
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
    val pulsePhase = 0.5f + 0.5f * sin(swayTimeSec * 6.5f)
    val lowHpPulse = if (matchState.survival.isLowHp) pulsePhase else 0f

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

        // Hybrid 3D Filament / 2.5D Fallback Weapon + 360° Enemies Layer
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
            enemies = projectedEnemies,
            onBackendChanged = { activeBackend = it },
        )

        if (settings.showAiHitboxSkeleton) {
            HitboxSkeletonOverlay(state = poseState)
        }

        // Survival VFX (Blue-Zone vignette, DBNO red pulse, circular heal cast ring)
        SurvivalScreenVfx(matchState = matchState, pulsePhase = pulsePhase)

        // Combat VFX Overlay (crosshair, hit markers, muzzle flash, RPG, AWM scope, damage, edge arrows)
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
            threatAnglesDeg = offscreenAngles,
            lowHpAlpha = lowHpPulse,
        )

        // Top HUD status & live mode scoreboard
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            // BGMI-style Top HUD Compass Bar + UAV Sweep Radar
            TopCompassBar(
                headingDeg = radarState.headingDeg,
                blips = radarBlips,
            )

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
                            text = "${weapon.name.uppercase()} · HP ${matchState.survival.hp}",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (matchState.survival.isLowHp) TacticalCrimson else TacticalInk,
                        )
                        Text(
                            text = "${matchState.mode.title.uppercase()} · ${radarState.mode.label} · ${activeBackend.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TacticalMuted,
                        )
                    }
                }
                CornerUavRadar(
                    blips = radarBlips,
                    sweepAngleDeg = (swayTimeSec * 90f) % 360f,
                    safeZoneRadiusRatio = (matchState.safeZone.radiusMeters / 120f).coerceIn(0.15f, 0.95f),
                    isBrMode = matchState.mode == GameMode.BR,
                )
            }

            // Mode-specific live HUD pills
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                when (matchState.mode) {
                    GameMode.SOLO -> {
                        TacticalStatusPill("WAVE ${matchState.wave}", TacticalAmber)
                        TacticalStatusPill("${matchState.enemies.size} HOSTILES", TacticalCrimson)
                    }
                    GameMode.BR -> {
                        TacticalStatusPill("ALIVE ${matchState.aliveCount}", TacticalAmber)
                        TacticalStatusPill(
                            "ZONE P${matchState.safeZone.phase} · ${matchState.safeZone.radiusMeters.toInt()}m",
                            if (matchState.safeZone.isOutsideSafeZone) TacticalCrimson else TacticalBlueTeam,
                        )
                    }
                    GameMode.TDM -> {
                        TacticalStatusPill("RED ${matchState.redScore}", TacticalCrimson)
                        TacticalStatusPill("BLUE ${matchState.blueScore}", TacticalBlueTeam)
                    }
                    GameMode.FFA -> {
                        val timeLeft = (matchState.timeLimitSec - matchState.elapsedSec).toInt().coerceAtLeast(0)
                        TacticalStatusPill("TARGET ${matchState.kills}/${matchState.killLimit}", TacticalAmber)
                        TacticalStatusPill("${timeLeft}s", TacticalCyan)
                    }
                }
                TacticalStatusPill(
                    text = trackingPose.mode.label,
                    accentColor = if (trackingPose.mode == TrackingMode.ARCORE_6DOF) TacticalGreen else TacticalCyan,
                )
            }

            matchState.lastBannerMessage?.let { msg ->
                TacticalStatusPill(text = msg, accentColor = TacticalAmber)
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

        // Bottom Combat HUD, Healing Wheel, Loot Banner, DBNO/Recall Banner
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            matchState.availableLoot?.let { loot ->
                LootPickupBanner(
                    loot = loot,
                    onCollect = {
                        val (nextState, picked) = MatchEngine.collectLoot(matchState)
                        matchState = nextState
                        if (picked == LootType.AWM) onSelectWeapon?.invoke("awm")
                        if (picked == LootType.RPG7) onSelectWeapon?.invoke("rpg7")
                        if (picked == LootType.AMMO) ammo = weapon.magazineSize
                    },
                )
            }

            DbnoAndRecallBanner(
                survival = matchState.survival,
                onHoldReviveTick = { holdingRevive = true },
                onReleaseRevive = {
                    holdingRevive = false
                    matchState = matchState.copy(survival = SurvivalSystem.cancelRevive(matchState.survival))
                },
                onUseRecallBeacon = {
                    matchState = matchState.copy(survival = SurvivalSystem.triggerRecallBeacon(matchState.survival))
                },
            )

            // Healing Wheel (Medkit 6s, Bandage 3s, Energy Drink 3.5s)
            if (matchState.survival.lifeState == PlayerLifeState.ALIVE) {
                HealingWheelBar(
                    survival = matchState.survival,
                    onSelectHeal = { item ->
                        matchState = matchState.copy(
                            survival = SurvivalSystem.startHealCast(matchState.survival, item),
                        )
                    },
                    onCancelHeal = {
                        matchState = matchState.copy(
                            survival = SurvivalSystem.cancelHealCast(matchState.survival),
                        )
                    },
                )
            }

            TacticalBevelCard(
                modifier = Modifier.fillMaxWidth(),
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
                    if (onSelectWeapon != null && rule != CustomMatchRule.AWM_ONLY && rule != CustomMatchRule.RPG_CHAOS) {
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
                            text = if (isReloading) {
                                "RELOADING ${(reloadProgress * 100).toInt()}%"
                            } else {
                                "AMMO $ammo / ${weapon.magazineSize}"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = if (ammo == 0) TacticalCrimson else TacticalAmber,
                        )
                        Text(
                            text = "BOOST ${matchState.survival.boost.toInt()}% · POSE ${poseState.activeDelegate.label}",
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

        // Match Summary overlay (keeps cameraEngine & hitDetector alive for instant Replay)
        matchState.summary?.let { summary ->
            MatchSummaryScreen(
                summary = summary,
                onReplay = {
                    blueZoneAcc[0] = 0f
                    regenAcc[0] = 0f
                    ammo = weapon.magazineSize
                    isReloading = false
                    reloadProgress = 0f
                    matchState = MatchEngine.startMatch(
                        mode = settings.selectedGameMode,
                        customRule = rule,
                        playerCallsign = settings.callsign,
                        playerTeam = settings.teamPreference,
                        gpsEnabled = settings.gpsEnabled,
                    )
                },
                onExitToLobby = { onBack?.invoke() },
            )
        }
    }
}
