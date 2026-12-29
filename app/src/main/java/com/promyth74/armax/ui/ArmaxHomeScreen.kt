package com.promyth74.armax.ui

import android.Manifest
import android.annotation.SuppressLint
import android.view.MotionEvent
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.promyth74.armax.R
import com.promyth74.armax.ar.ArCameraEngine
import com.promyth74.armax.ar.GpsStatus
import com.promyth74.armax.ar.RuntimeCapabilityProbe
import com.promyth74.armax.ar.ThermalStateLevel
import com.promyth74.armax.ar.TrackingMode
import com.promyth74.armax.arsenal.WeaponRegistry
import com.promyth74.armax.core.camera.CameraPermissions
import com.promyth74.armax.core.theme.TacticalAmber
import com.promyth74.armax.core.theme.TacticalBlueTeam
import com.promyth74.armax.core.theme.TacticalBorder
import com.promyth74.armax.core.theme.TacticalCrimson
import com.promyth74.armax.core.theme.TacticalCyan
import com.promyth74.armax.core.theme.TacticalGreen
import com.promyth74.armax.core.theme.TacticalInk
import com.promyth74.armax.core.theme.TacticalMuted
import com.promyth74.armax.core.theme.TacticalSurfaceGlass
import com.promyth74.armax.core.ui.ArmaxScaffold
import com.promyth74.armax.core.ui.PermissionGateCard
import com.promyth74.armax.core.ui.TacticalBevelCard
import com.promyth74.armax.core.ui.TacticalStatusPill
import com.promyth74.armax.data.ArmaxSettings
import com.promyth74.armax.data.GameMode
import com.promyth74.armax.data.GpsRadarMode
import com.promyth74.armax.data.GyroMode
import com.promyth74.armax.game.CustomMatchRule
import com.promyth74.armax.game.EnemyKind
import com.promyth74.armax.game.LootType
import com.promyth74.armax.game.MatchEngine
import com.promyth74.armax.game.PlayerLifeState
import com.promyth74.armax.game.SurvivalSystem
import com.promyth74.armax.haptics.HapticsEngine
import com.promyth74.armax.hud.HudElementId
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
import com.promyth74.armax.assets.BgmSlot
import com.promyth74.armax.assets.SfxEvent
import com.promyth74.armax.audio.ArmaxAudioEngine
import com.promyth74.armax.ui.arena.HealingWheelBar
import com.promyth74.armax.ui.arena.HitboxSkeletonOverlay
import com.promyth74.armax.ui.arena.LootPickupBanner
import com.promyth74.armax.ui.arena.MatchSummaryScreen
import com.promyth74.armax.ui.arena.RpgProjectileVfx
import com.promyth74.armax.ui.arena.SurvivalScreenVfx
import com.promyth74.armax.ui.arena.TopCompassBar
import com.promyth74.armax.ui.hud.HudAnchorBox
import com.promyth74.armax.vision.OfflinePoseHitDetector
import com.promyth74.armax.vision.ShotHitResult
import kotlin.math.abs
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@SuppressLint("ClickableViewAccessibility")
@Composable
fun ArmaxHomeScreen(
    settings: ArmaxSettings = ArmaxSettings(),
    audioEngine: ArmaxAudioEngine? = null,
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
    val thermalState by cameraEngine.thermalStateFlow.collectAsStateWithLifecycle()
    val radarState by gpsRadar.stateFlow.collectAsStateWithLifecycle()

    val hudProfile = remember(settings.hudLayoutsJson, settings.activeHudPreset) {
        settings.currentHudPresets().profileFor(settings.activeHudPreset)
    }

    LaunchedEffect(settings.thermalEcoGuard) {
        cameraEngine.setThermalEcoGuardEnabled(settings.thermalEcoGuard)
    }

    LaunchedEffect(settings.gpsRadarMode) {
        when (settings.gpsRadarMode) {
            GpsRadarMode.ON -> gpsRadar.start(true)
            GpsRadarMode.COMPASS_ONLY -> gpsRadar.start(false)
            GpsRadarMode.OFF -> gpsRadar.stop()
        }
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

    // Switch BGM cleanly between Combat and Victory/Defeat summary
    LaunchedEffect(matchState.summary != null) {
        if (matchState.summary != null) {
            audioEngine?.playBgm(BgmSlot.VICTORY_DEFEAT)
        } else {
            audioEngine?.playBgm(BgmSlot.COMBAT)
        }
    }

    // Play subtle enemy ambient cues when new Solo waves spawn
    LaunchedEffect(matchState.wave, matchState.mode) {
        if (matchState.mode == GameMode.SOLO) {
            val hasZombie = matchState.enemies.any { it.kind == EnemyKind.ZOMBIE }
            val hasDrone = matchState.enemies.any { it.kind == EnemyKind.DRONE }
            if (hasZombie) audioEngine?.playSfx(SfxEvent.ZOMBIE_GROWL)
            else if (hasDrone) audioEngine?.playSfx(SfxEvent.DRONE_HUM)
        }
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
                        audioEngine?.playSfx(SfxEvent.RPG_EXPLOSION)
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

            val wasOutside = matchState.safeZone.isOutsideSafeZone
            val prevKills = matchState.kills
            val prevLifeState = matchState.survival.lifeState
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
            if (prevLifeState == PlayerLifeState.KNOCKED_DBNO && updated.survival.lifeState == PlayerLifeState.ALIVE) {
                audioEngine?.playSfx(SfxEvent.REVIVE)
            }
            if (!wasOutside && updated.safeZone.isOutsideSafeZone && updated.mode == GameMode.BR) {
                audioEngine?.playSfx(SfxEvent.ZONE_WARNING)
            }
            if (updated.kills > prevKills) {
                audioEngine?.playSfx(SfxEvent.KILL_CONFIRM)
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
        audioEngine?.playSfx(SfxEvent.RELOAD)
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
            audioEngine?.playSfx(SfxEvent.EMPTY_CLICK)
            triggerReload()
            return
        }
        ammo--
        recoilKick = weapon.recoilKick
        muzzleFlashAlpha = 1f
        screenShake = (weapon.recoilKick * 0.45f).coerceAtLeast(0.12f)
        haptics.playWeaponFire(weapon.weaponClass, settings)
        audioEngine?.playWeaponFire(weapon.id)

        if (weapon.isExplosive) {
            rpgVfx = RpgProjectileVfx(progress = 0f, blastAge = -1f)
            val closestEnemy = matchState.enemies.minByOrNull { it.distanceNorm }
            val prevKills = matchState.kills
            val nextState = MatchEngine.registerShot(
                state = matchState,
                hitResult = ShotHitResult.BODY,
                rawBodyDamage = weapon.bodyDamage,
                rawHeadshotDamage = weapon.headshotDamage,
                playerTeam = settings.teamPreference,
                targetEnemyId = closestEnemy?.id,
            )
            matchState = nextState
            if (nextState.kills > prevKills) {
                audioEngine?.playSfx(SfxEvent.KILL_CONFIRM)
            }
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
            val hitHalfX = if (settings.aimAssist) settings.aimAssistRadius.coerceIn(0.08f, 0.24f) else 0.08f
            val hitEnemy = matchState.enemies.firstOrNull { enemy ->
                val sx = MatchEngine.projectEnemyScreenX(enemy.worldYawDeg, trackingPose.azimuthDeg)
                    ?: return@firstOrNull false
                abs(sx - 0.5f) < hitHalfX && abs(enemy.verticalNorm - 0.5f) < 0.22f
            }
            if (hitEnemy != null) {
                hitEnemyId = hitEnemy.id
                if (abs(hitEnemy.verticalNorm - 0.42f) < 0.08f) ShotHitResult.HEAD else ShotHitResult.BODY
            } else {
                ShotHitResult.NONE
            }
        }

        val prevKills = matchState.kills
        val nextState = MatchEngine.registerShot(
            state = matchState,
            hitResult = effectiveHit,
            rawBodyDamage = if (weapon.pellets > 1) weapon.bodyDamage * weapon.pellets else weapon.bodyDamage,
            rawHeadshotDamage = weapon.headshotDamage,
            playerTeam = settings.teamPreference,
            targetEnemyId = hitEnemyId,
        )
        matchState = nextState
        if (nextState.kills > prevKills) {
            audioEngine?.playSfx(SfxEvent.KILL_CONFIRM)
        }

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
                ShotHitResult.HEAD -> {
                    haptics.playHeadshot(settings)
                    audioEngine?.playSfx(SfxEvent.HEADSHOT_DING)
                }
                ShotHitResult.BODY -> {
                    haptics.playHitMarker(settings)
                    audioEngine?.playSfx(SfxEvent.HIT_MARKER)
                }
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
        settings.thermalEcoGuard,
    ) {
        if (!capabilities.hasCameraPermission) return@LaunchedEffect
        cameraEngine.bind(
            lifecycleOwner = lifecycleOwner,
            previewView = previewView,
            lowRes480p = settings.lowResPreview480p,
            arCoreEnabled = settings.arCoreEnabled,
            thermalEcoGuardEnabled = settings.thermalEcoGuard,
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

        // Compute active gyro multiplier based on GyroMode & scope sensitivity
        val gyroActive = settings.gyroMode == GyroMode.ALWAYS_ON ||
            (settings.gyroMode == GyroMode.SCOPE_ON && scopeZoom > 0)
        val activeAimSensitivity = when (scopeZoom) {
            4 -> settings.scope4xSensitivity
            8 -> settings.scope8xSensitivity
            else -> settings.adsSensitivity
        }
        val gyroFactor = if (gyroActive) settings.gyroSensitivity * activeAimSensitivity else 0f

        // Combat VFX Overlay (crosshair, hit markers, muzzle flash, RPG, AWM scope, damage, edge arrows)
        CombatOverlayCanvas(
            crosshairSpreadPx = weapon.spreadRadiusPx * 0.35f + recoilKick * 34f,
            hitMarkerType = hitMarkerType,
            hitMarkerAlpha = hitMarkerAlpha,
            muzzleFlashAlpha = muzzleFlashAlpha,
            scopeZoom = scopeZoom,
            gyroTiltX = trackingPose.rollDeg * gyroFactor,
            gyroTiltY = trackingPose.pitchDeg * gyroFactor,
            rpgVfx = rpgVfx,
            floatingDamages = floatingDamages,
            threatAnglesDeg = offscreenAngles,
            lowHpAlpha = lowHpPulse,
        )

        // Back arrow & optional GPS / camera status in safe top-left edge
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(start = 4.dp, top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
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
            if (thermalState != ThermalStateLevel.COOL) {
                TacticalStatusPill(
                    text = "${thermalState.label} · ${thermalState.targetFpsLabel}",
                    accentColor = if (thermalState == ThermalStateLevel.CRITICAL) TacticalCrimson else TacticalAmber,
                )
            }
            cameraError?.let { err ->
                TacticalStatusPill(text = "CAM: $err", accentColor = TacticalCrimson)
            }
        }

        // Dynamic BGMI / Free Fire customizable HUD driven by active HudLayoutProfile
        val density = LocalDensity.current
        val quickSlotWeapons = remember(weapon.id) {
            val base = WeaponRegistry.WEAPONS.take(3).toMutableList()
            if (base.none { it.id == weapon.id }) {
                base[0] = weapon
            }
            base
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val parentW = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
            val parentH = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

            // 1. TOP_COMPASS (hidden when GPS Radar Mode is OFF)
            if (settings.gpsRadarMode != GpsRadarMode.OFF) {
                HudAnchorBox(
                    config = hudProfile.configFor(HudElementId.TOP_COMPASS),
                    parentWidthPx = parentW,
                    parentHeightPx = parentH,
                ) {
                    TopCompassBar(
                        headingDeg = radarState.headingDeg,
                        blips = radarBlips,
                        modifier = Modifier.width(260.dp),
                    )
                }
            }

            // 2. CORNER_RADAR (hidden when GPS Radar Mode is OFF)
            if (settings.gpsRadarMode != GpsRadarMode.OFF) {
                HudAnchorBox(
                    config = hudProfile.configFor(HudElementId.CORNER_RADAR),
                    parentWidthPx = parentW,
                    parentHeightPx = parentH,
                ) {
                    CornerUavRadar(
                        blips = radarBlips,
                        sweepAngleDeg = (swayTimeSec * 90f) % 360f,
                        safeZoneRadiusRatio = (matchState.safeZone.radiusMeters / 120f).coerceIn(0.15f, 0.95f),
                        isBrMode = matchState.mode == GameMode.BR,
                    )
                }
            }

            // 3. KILL_FEED (mode score, tracking badge, banner messages)
            HudAnchorBox(
                config = hudProfile.configFor(HudElementId.KILL_FEED),
                parentWidthPx = parentW,
                parentHeightPx = parentH,
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        when (matchState.mode) {
                            GameMode.SOLO -> {
                                TacticalStatusPill("W${matchState.wave}", TacticalAmber)
                                TacticalStatusPill("${matchState.enemies.size} HOSTILES", TacticalCrimson)
                            }
                            GameMode.BR -> {
                                TacticalStatusPill("ALIVE ${matchState.aliveCount}", TacticalAmber)
                                TacticalStatusPill(
                                    "Z${matchState.safeZone.phase} ${matchState.safeZone.radiusMeters.toInt()}m",
                                    if (matchState.safeZone.isOutsideSafeZone) TacticalCrimson else TacticalBlueTeam,
                                )
                            }
                            GameMode.TDM -> {
                                TacticalStatusPill("R ${matchState.redScore}", TacticalCrimson)
                                TacticalStatusPill("B ${matchState.blueScore}", TacticalBlueTeam)
                            }
                            GameMode.FFA -> {
                                val timeLeft = (matchState.timeLimitSec - matchState.elapsedSec).toInt().coerceAtLeast(0)
                                TacticalStatusPill("${matchState.kills}/${matchState.killLimit}", TacticalAmber)
                                TacticalStatusPill("${timeLeft}s", TacticalCyan)
                            }
                        }
                        TacticalStatusPill(
                            text = if (trackingPose.mode == TrackingMode.ARCORE_6DOF) "6DoF" else "3DoF",
                            accentColor = if (trackingPose.mode == TrackingMode.ARCORE_6DOF) TacticalGreen else TacticalCyan,
                        )
                    }
                    matchState.lastBannerMessage?.let { msg ->
                        TacticalStatusPill(text = msg, accentColor = TacticalAmber)
                    }
                    if (capabilities.gpsStatus == GpsStatus.PERMISSION_NOT_GRANTED && settings.gpsRadarMode == GpsRadarMode.ON) {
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
                }
            }

            // 4. HP_ARMOR_BAR (HP, Boost, Weapon & Ammo readout)
            HudAnchorBox(
                config = hudProfile.configFor(HudElementId.HP_ARMOR_BAR),
                parentWidthPx = parentW,
                parentHeightPx = parentH,
            ) {
                TacticalBevelCard(
                    accentColor = if (matchState.survival.isLowHp) TacticalCrimson else TacticalCyan,
                    cutPx = 10f,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "HP ${matchState.survival.hp}",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (matchState.survival.isLowHp) TacticalCrimson else TacticalGreen,
                        )
                        Text(
                            text = if (isReloading) "RLD ${(reloadProgress * 100).toInt()}%" else "$ammo/${weapon.magazineSize}",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (ammo == 0) TacticalCrimson else TacticalAmber,
                        )
                        Text(
                            text = "${weapon.name.uppercase()} · ${activeBackend.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TacticalMuted,
                            maxLines = 1,
                        )
                    }
                }
            }

            // 5. FIRE_LEFT
            HudAnchorBox(
                config = hudProfile.configFor(HudElementId.FIRE_LEFT),
                parentWidthPx = parentW,
                parentHeightPx = parentH,
            ) {
                CircularHudActionButton(
                    label = "FIRE",
                    icon = Icons.Rounded.GpsFixed,
                    accentColor = TacticalAmber,
                    filled = true,
                    sizeDp = 58,
                    onClick = { fireShot() },
                )
            }

            // 6. FIRE_RIGHT
            HudAnchorBox(
                config = hudProfile.configFor(HudElementId.FIRE_RIGHT),
                parentWidthPx = parentW,
                parentHeightPx = parentH,
            ) {
                CircularHudActionButton(
                    label = "FIRE",
                    icon = Icons.Rounded.GpsFixed,
                    accentColor = TacticalAmber,
                    filled = true,
                    sizeDp = 64,
                    onClick = { fireShot() },
                )
            }

            // 7. SCOPE_ADS
            if (weapon.supportsScope) {
                HudAnchorBox(
                    config = hudProfile.configFor(HudElementId.SCOPE_ADS),
                    parentWidthPx = parentW,
                    parentHeightPx = parentH,
                ) {
                    CircularHudActionButton(
                        label = when (scopeZoom) {
                            0 -> "4X"
                            4 -> "8X"
                            else -> "HIP"
                        },
                        icon = Icons.Rounded.CenterFocusStrong,
                        accentColor = TacticalGreen,
                        filled = scopeZoom > 0,
                        sizeDp = 50,
                        onClick = {
                            scopeZoom = when (scopeZoom) {
                                0 -> 4
                                4 -> 8
                                else -> 0
                            }
                        },
                    )
                }
            }

            // 8. RELOAD
            HudAnchorBox(
                config = hudProfile.configFor(HudElementId.RELOAD),
                parentWidthPx = parentW,
                parentHeightPx = parentH,
            ) {
                CircularHudActionButton(
                    label = "RLD",
                    icon = Icons.Rounded.Refresh,
                    accentColor = TacticalCyan,
                    filled = false,
                    sizeDp = 48,
                    onClick = { triggerReload() },
                )
            }

            // 9–11. WEAPON_SLOT_1..3
            if (onSelectWeapon != null && rule != CustomMatchRule.AWM_ONLY && rule != CustomMatchRule.RPG_CHAOS) {
                val slotIds = listOf(
                    HudElementId.WEAPON_SLOT_1,
                    HudElementId.WEAPON_SLOT_2,
                    HudElementId.WEAPON_SLOT_3,
                )
                slotIds.forEachIndexed { idx, slotId ->
                    val slotWeapon = quickSlotWeapons.getOrNull(idx) ?: return@forEachIndexed
                    val selected = slotWeapon.id == weapon.id
                    HudAnchorBox(
                        config = hudProfile.configFor(slotId),
                        parentWidthPx = parentW,
                        parentHeightPx = parentH,
                    ) {
                        Surface(
                            modifier = Modifier
                                .width(84.dp)
                                .clickable { onSelectWeapon(slotWeapon.id) },
                            color = if (selected) TacticalAmber.copy(alpha = 0.25f) else TacticalSurfaceGlass,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, if (selected) TacticalAmber else TacticalBorder),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = slotWeapon.name.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) TacticalAmber else TacticalInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            // 12. MEDKIT_WHEEL
            if (matchState.survival.lifeState == PlayerLifeState.ALIVE) {
                HudAnchorBox(
                    config = hudProfile.configFor(HudElementId.MEDKIT_WHEEL),
                    parentWidthPx = parentW,
                    parentHeightPx = parentH,
                ) {
                    HealingWheelBar(
                        survival = matchState.survival,
                        onSelectHeal = { item ->
                            audioEngine?.playSfx(SfxEvent.MEDKIT_HEAL)
                            matchState = matchState.copy(
                                survival = SurvivalSystem.startHealCast(matchState.survival, item),
                            )
                        },
                        onCancelHeal = {
                            matchState = matchState.copy(
                                survival = SurvivalSystem.cancelHealCast(matchState.survival),
                            )
                        },
                        modifier = Modifier.width(232.dp),
                    )
                }
            }

            // 13. REVIVE_RECALL (shows automatically when DBNO or Eliminated)
            HudAnchorBox(
                config = hudProfile.configFor(HudElementId.REVIVE_RECALL),
                parentWidthPx = parentW,
                parentHeightPx = parentH,
            ) {
                DbnoAndRecallBanner(
                    survival = matchState.survival,
                    onHoldReviveTick = { holdingRevive = true },
                    onReleaseRevive = {
                        holdingRevive = false
                        matchState = matchState.copy(survival = SurvivalSystem.cancelRevive(matchState.survival))
                    },
                    onUseRecallBeacon = {
                        audioEngine?.playSfx(SfxEvent.REVIVE)
                        matchState = matchState.copy(survival = SurvivalSystem.triggerRecallBeacon(matchState.survival))
                    },
                    modifier = Modifier.widthIn(max = 280.dp),
                )
            }

            // Loot / Airdrop pickup prompt (context-sensitive)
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
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 72.dp),
                )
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

@Composable
private fun CircularHudActionButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: androidx.compose.ui.graphics.Color,
    filled: Boolean,
    sizeDp: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .size(sizeDp.dp)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = if (filled) accentColor.copy(alpha = 0.28f) else TacticalSurfaceGlass,
        border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.9f)),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accentColor,
                modifier = Modifier.size((sizeDp * 0.36f).dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TacticalInk,
                maxLines = 1,
            )
        }
    }
}
