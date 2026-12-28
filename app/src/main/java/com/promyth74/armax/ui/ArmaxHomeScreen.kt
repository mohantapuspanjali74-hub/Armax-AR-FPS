package com.promyth74.armax.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.promyth74.armax.R
import com.promyth74.armax.ar.ArCoreMode
import com.promyth74.armax.ar.GpsStatus
import com.promyth74.armax.ar.RuntimeCapabilityProbe
import com.promyth74.armax.assets.ModelCatalog
import com.promyth74.armax.assets.ResolvedModel
import com.promyth74.armax.core.camera.CameraPermissions
import com.promyth74.armax.core.camera.CameraXPreviewSurface
import com.promyth74.armax.core.theme.TacticalAmber
import com.promyth74.armax.core.theme.TacticalBorder
import com.promyth74.armax.core.theme.TacticalCrimson
import com.promyth74.armax.core.theme.TacticalCyan
import com.promyth74.armax.core.theme.TacticalGreen
import com.promyth74.armax.core.theme.TacticalInk
import com.promyth74.armax.core.theme.TacticalMuted
import com.promyth74.armax.core.theme.TacticalSurfaceGlass
import com.promyth74.armax.core.ui.ArmaxScaffold
import com.promyth74.armax.core.ui.CrosshairOverlay
import com.promyth74.armax.core.ui.PermissionGateCard

@Composable
fun ArmaxHomeScreen(
    onBack: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    var refreshTick by remember { mutableIntStateOf(0) }
    var cameraError by remember { mutableStateOf<String?>(null) }

    val capabilities = remember(context, refreshTick) {
        RuntimeCapabilityProbe.inspect(context)
    }
    val models = remember(context, refreshTick) {
        ModelCatalog.resolveAll(context)
    }
    var selectedModel by remember(models) { mutableStateOf(models.firstOrNull()) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { refreshTick++ }

    val optionalLocationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { refreshTick++ }

    ArmaxScaffold {
        if (capabilities.hasCameraPermission) {
            CameraXPreviewSurface(
                modifier = Modifier.fillMaxSize(),
                onBindError = { cameraError = it.localizedMessage ?: "Camera unavailable" },
            )
            CrosshairOverlay()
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
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                            text = "SOLO ARENA · OFFLINE AR FPS · PROMYTH 74",
                            style = MaterialTheme.typography.labelSmall,
                            color = TacticalMuted,
                        )
                    }
                }
                StatusChip(
                    text = if (capabilities.hasPoseModelAsset) "POSE READY" else "POSE PENDING CI",
                    accent = if (capabilities.hasPoseModelAsset) TacticalGreen else TacticalAmber,
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StatusChip(
                    text = capabilities.arCoreMode.label,
                    accent = when (capabilities.arCoreMode) {
                        ArCoreMode.SUPPORTED_INSTALLED -> TacticalGreen
                        ArCoreMode.SUPPORTED_NEEDS_INSTALL -> TacticalAmber
                        ArCoreMode.UNSUPPORTED_FALLBACK -> TacticalCyan
                    },
                )
                StatusChip(
                    text = "GPS: ${capabilities.gpsStatus.label}",
                    accent = when (capabilities.gpsStatus) {
                        GpsStatus.ENABLED -> TacticalGreen
                        GpsStatus.PERMISSION_NOT_GRANTED,
                        GpsStatus.PROVIDER_DISABLED -> TacticalMuted
                    },
                )
            }

            if (capabilities.gpsStatus == GpsStatus.PERMISSION_NOT_GRANTED) {
                TextButton(
                    onClick = {
                        optionalLocationLauncher.launch(CameraPermissions.OPTIONAL_LOCATION.toTypedArray())
                    },
                    modifier = Modifier.padding(top = 0.dp),
                ) {
                    Text(
                        text = stringResource(R.string.enable_gps_optional),
                        style = MaterialTheme.typography.labelMedium,
                        color = TacticalAmber,
                    )
                }
            }

            cameraError?.let { err ->
                StatusChip(text = "CAM: $err", accent = TacticalCrimson)
            }
        }

        // Bottom Workflow B starter model & 2.5D fallback strip
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(16.dp),
            color = TacticalSurfaceGlass,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, TacticalBorder),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "WORKFLOW B MODELS (${capabilities.loadedGlbCount}/${capabilities.totalModelCount} GLB)",
                        style = MaterialTheme.typography.labelMedium,
                        color = TacticalInk,
                    )
                    Text(
                        text = "2.5D FALLBACK ACTIVE",
                        style = MaterialTheme.typography.labelSmall,
                        color = TacticalCyan,
                    )
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(models, key = { it.entry.id }) { model ->
                        ModelTile(
                            model = model,
                            selected = selectedModel?.entry?.id == model.entry.id,
                            onClick = { selectedModel = model },
                        )
                    }
                }

                selectedModel?.let { active ->
                    val modeLabel = if (active.usingGlb3D) {
                        "3D GLB (${active.assetSizeBytes / 1024} KB)"
                    } else {
                        "Procedural 2.5D Fallback"
                    }
                    Text(
                        text = "${active.entry.displayName} · $modeLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = TacticalMuted,
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusChip(
    text: String,
    accent: Color,
) {
    Surface(
        color = TacticalSurfaceGlass,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun ModelTile(
    model: ResolvedModel,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val borderColor = if (selected) TacticalCyan else TacticalBorder
    val badgeColor = if (model.usingGlb3D) TacticalGreen else TacticalAmber

    Surface(
        modifier = Modifier
            .size(width = 88.dp, height = 84.dp)
            .clickable(onClick = onClick),
        color = Color(0xCC111920),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Fallback25DRenderer(
                spec = model.entry.fallback25D,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
            )
            Text(
                text = model.entry.displayName.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = TacticalInk,
                maxLines = 1,
            )
            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(badgeColor),
            )
        }
    }
}
