package com.promyth74.armax.ui

import android.Manifest
import android.annotation.SuppressLint
import android.view.MotionEvent
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.promyth74.armax.core.camera.CameraPermissions
import com.promyth74.armax.core.theme.TacticalAmber
import com.promyth74.armax.core.theme.TacticalCrimson
import com.promyth74.armax.core.theme.TacticalCyan
import com.promyth74.armax.core.theme.TacticalGreen
import com.promyth74.armax.core.theme.TacticalMuted
import com.promyth74.armax.core.ui.ArmaxScaffold
import com.promyth74.armax.core.ui.CrosshairOverlay
import com.promyth74.armax.core.ui.PermissionGateCard
import com.promyth74.armax.core.ui.TacticalActionButton
import com.promyth74.armax.core.ui.TacticalBevelCard
import com.promyth74.armax.core.ui.TacticalStatusPill
import com.promyth74.armax.data.ArmaxSettings
import com.promyth74.armax.ui.arena.HitboxSkeletonOverlay
import com.promyth74.armax.vision.OfflinePoseHitDetector
import com.promyth74.armax.vision.PoseDelegateMode
import com.promyth74.armax.vision.ShotHitResult

@SuppressLint("ClickableViewAccessibility")
@Composable
fun ArmaxHomeScreen(
    settings: ArmaxSettings = ArmaxSettings(),
    onBack: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var refreshTick by remember { mutableIntStateOf(0) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var viewportW by remember { mutableStateOf(0f) }
    var viewportH by remember { mutableStateOf(0f) }
    var lastShotResult by remember { mutableStateOf<ShotHitResult?>(null) }

    val capabilities = remember(context, refreshTick) {
        RuntimeCapabilityProbe.inspect(context)
    }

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

    ArmaxScaffold(
        modifier = Modifier.onSizeChanged { size ->
            viewportW = size.width.toFloat()
            viewportH = size.height.toFloat()
            hitDetector.updateViewport(viewportW, viewportH)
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

            // Optional "Show AI Hitbox Skeleton" debug overlay from Settings
            if (settings.showAiHitboxSkeleton) {
                HitboxSkeletonOverlay(state = poseState)
            }

            CrosshairOverlay(
                color = when (lastShotResult) {
                    ShotHitResult.HEAD -> TacticalCrimson
                    ShotHitResult.BODY -> TacticalAmber
                    ShotHitResult.FRIENDLY -> TacticalGreen
                    else -> TacticalCyan
                },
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

        // Top HUD status bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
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
                    Column {
                        Text(
                            text = "ARMAX",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TacticalCyan,
                        )
                        Text(
                            text = "${settings.selectedGameMode.title.uppercase()} · ${engineStats.previewLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TacticalMuted,
                        )
                    }
                }
                TacticalStatusPill(
                    text = "POSE ${poseState.activeDelegate.label}",
                    accentColor = when (poseState.activeDelegate) {
                        PoseDelegateMode.GPU -> TacticalGreen
                        PoseDelegateMode.CPU -> TacticalAmber
                        PoseDelegateMode.UNAVAILABLE -> TacticalCrimson
                    },
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TacticalStatusPill(
                    text = trackingPose.mode.label,
                    accentColor = when (trackingPose.mode) {
                        TrackingMode.ARCORE_6DOF -> TacticalGreen
                        TrackingMode.ROTATION_VECTOR_3DOF -> TacticalCyan
                        TrackingMode.STATIC_FALLBACK -> TacticalAmber
                    },
                )
                TacticalStatusPill(
                    text = "AI ${engineStats.analysisFps.toInt()} FPS · ${poseState.targets.size} TGT",
                    accentColor = TacticalCyan,
                )
                if (settings.showAiHitboxSkeleton) {
                    TacticalStatusPill(text = "SKELETON ON", accentColor = TacticalAmber)
                }
            }

            if (capabilities.gpsStatus == GpsStatus.PERMISSION_NOT_GRANTED) {
                TextButton(
                    onClick = {
                        optionalLocationLauncher.launch(CameraPermissions.OPTIONAL_LOCATION.toTypedArray())
                    },
                ) {
                    Text(
                        text = stringResource(R.string.enable_gps_optional),
                        style = MaterialTheme.typography.labelMedium,
                        color = TacticalAmber,
                    )
                }
            }

            cameraError?.let { err ->
                TacticalStatusPill(text = "CAM: $err", accentColor = TacticalCrimson)
            }
        }

        // Bottom tactical vision test panel
        TacticalBevelCard(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(14.dp),
            accentColor = TacticalCyan,
            highlighted = true,
            cutPx = 16f,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "WEAPON: ${settings.selectedWeaponId.uppercase()} · TEAM: ${settings.teamPreference.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TacticalMuted,
                    )
                    lastShotResult?.let { hit ->
                        TacticalStatusPill(
                            text = hit.label,
                            accentColor = when (hit) {
                                ShotHitResult.HEAD -> TacticalCrimson
                                ShotHitResult.BODY -> TacticalAmber
                                ShotHitResult.FRIENDLY -> TacticalGreen
                                ShotHitResult.NONE -> TacticalMuted
                            },
                        )
                    }
                }

                TacticalActionButton(
                    label = "FIRE TEST (${if (settings.selectedWeaponId == "shotgun") "8 PELLETS" else "SINGLE SHOT"})",
                    onClick = {
                        val isShotgun = settings.selectedWeaponId == "shotgun"
                        lastShotResult = hitDetector.evaluateShot(
                            crosshairX = viewportW * 0.5f,
                            crosshairY = viewportH * 0.5f,
                            spreadRadius = if (isShotgun) 72f else 0f,
                            pellets = if (isShotgun) 8 else 1,
                        )
                    },
                    icon = Icons.Rounded.GpsFixed,
                    accentColor = TacticalAmber,
                    filled = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
