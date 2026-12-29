package com.promyth74.armax.ui.studio

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.promyth74.armax.assets.AssetImportResult
import com.promyth74.armax.assets.BgmSlot
import com.promyth74.armax.assets.CustomAssetRegistry
import com.promyth74.armax.assets.ModelCatalog
import com.promyth74.armax.assets.ModelEntry
import com.promyth74.armax.assets.ModelTransform
import com.promyth74.armax.assets.SfxEvent
import com.promyth74.armax.audio.ArmaxAudioEngine
import com.promyth74.armax.core.theme.TacticalAmber
import com.promyth74.armax.core.theme.TacticalBg
import com.promyth74.armax.core.theme.TacticalBorder
import com.promyth74.armax.core.theme.TacticalCrimson
import com.promyth74.armax.core.theme.TacticalCyan
import com.promyth74.armax.core.theme.TacticalGreen
import com.promyth74.armax.core.theme.TacticalInk
import com.promyth74.armax.core.theme.TacticalMuted
import com.promyth74.armax.core.theme.TacticalSurface
import com.promyth74.armax.core.ui.TacticalActionButton
import com.promyth74.armax.core.ui.TacticalBevelCard
import com.promyth74.armax.core.ui.TacticalStatusPill
import com.promyth74.armax.render.ModelCalibrationPreview
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class StudioTab(
    val label: String,
    val icon: ImageVector,
    val accent: Color,
) {
    MODELS_3D("3D MODELS", Icons.Rounded.ViewInAr, TacticalCyan),
    SKINS_BG("SKINS & BG", Icons.Rounded.Image, TacticalAmber),
    BGM("BGM", Icons.Rounded.MusicNote, TacticalGreen),
    SFX("SFX (19)", Icons.Rounded.GraphicEq, TacticalCyan),
}

private sealed interface PendingSafTarget {
    data class ModelGlb(val entry: ModelEntry) : PendingSafTarget
    data object LoadingWallpaper : PendingSafTarget
    data class SkinTexture(val entry: ModelEntry) : PendingSafTarget
    data class BgmTrack(val slot: BgmSlot) : PendingSafTarget
    data class SfxClip(val event: SfxEvent) : PendingSafTarget
}

/**
 * Phase 8 Custom Assets Upload Studio powered by Android Storage Access Framework
 * (`ActivityResultContracts.OpenDocument`):
 * - **Workflow A Custom 3D `.glb` Models** (7 guns + Zombie + Drone + Supply Crate) with
 *   built-in **FPS Model Transform Calibrator** + **"Meshy AI Export Guide"**.
 * - **Custom 2.5D Gun/Enemy Skins & Loading Screen Wallpaper** (`.png/.jpg`).
 * - **Custom Background Music** (Lobby, Combat, Victory/Defeat `.mp3/.wav/.ogg`).
 * - **Custom Per-Event SFX** (all 19 game events with live SoundPool preview).
 */
@Composable
fun CustomAssetStudioScreen(
    audioEngine: ArmaxAudioEngine? = null,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val ownsAudioEngine = audioEngine == null
    val studioAudio = remember(context, audioEngine) {
        audioEngine ?: ArmaxAudioEngine(context)
    }
    DisposableEffect(studioAudio, ownsAudioEngine) {
        onDispose {
            if (ownsAudioEngine) {
                studioAudio.release()
            }
        }
    }

    var activeTab by remember { mutableStateOf(StudioTab.MODELS_3D) }
    var refreshToken by remember { mutableIntStateOf(0) }
    var statusBanner by remember { mutableStateOf("Offline storage: filesDir/custom_assets/") }
    var statusAccent by remember { mutableStateOf(TacticalCyan) }
    var pendingTarget by remember { mutableStateOf<PendingSafTarget?>(null) }
    var showMeshyGuide by remember { mutableStateOf(false) }
    var calibratingEntry by remember { mutableStateOf<ModelEntry?>(null) }
    var previewingBgm by remember { mutableStateOf<BgmSlot?>(null) }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        val target = pendingTarget ?: return@rememberLauncherForActivityResult
        pendingTarget = null
        if (uri == null) return@rememberLauncherForActivityResult

        scope.launch {
            val result = withContext(Dispatchers.IO) {
                when (target) {
                    is PendingSafTarget.ModelGlb -> CustomAssetRegistry.importModelGlb(context, uri, target.entry)
                    is PendingSafTarget.LoadingWallpaper -> CustomAssetRegistry.importImageAsPng(
                        context = context,
                        uri = uri,
                        targetFile = CustomAssetRegistry.loadingBgFile(context),
                        label = "Loading Wallpaper",
                        maxDimension = 1920,
                    )
                    is PendingSafTarget.SkinTexture -> CustomAssetRegistry.importImageAsPng(
                        context = context,
                        uri = uri,
                        targetFile = File(CustomAssetRegistry.skinsDir(context), "${target.entry.id}.png"),
                        label = "${target.entry.displayName} Skin",
                        maxDimension = 1024,
                    )
                    is PendingSafTarget.BgmTrack -> CustomAssetRegistry.importAudioFile(
                        context = context,
                        uri = uri,
                        directory = CustomAssetRegistry.bgmDir(context),
                        baseName = target.slot.id,
                        label = target.slot.label,
                        maxBytes = CustomAssetRegistry.MAX_BGM_BYTES,
                    )
                    is PendingSafTarget.SfxClip -> CustomAssetRegistry.importAudioFile(
                        context = context,
                        uri = uri,
                        directory = CustomAssetRegistry.sfxDir(context),
                        baseName = target.event.id,
                        label = target.event.label,
                        maxBytes = CustomAssetRegistry.MAX_SFX_BYTES,
                    )
                }
            }

            when (result) {
                is AssetImportResult.Success -> {
                    statusBanner = result.message
                    statusAccent = TacticalGreen
                    refreshToken++
                    if (target is PendingSafTarget.SfxClip) {
                        studioAudio.reloadSfxSlot(target.event)
                    }
                    if (target is PendingSafTarget.BgmTrack && previewingBgm == target.slot) {
                        studioAudio.playBgm(target.slot, forceRestart = true)
                    }
                }
                is AssetImportResult.Error -> {
                    statusBanner = result.reason
                    statusAccent = TacticalCrimson
                }
            }
        }
    }

    fun launchSaf(target: PendingSafTarget, mimeTypes: Array<String>) {
        studioAudio.playSfx(SfxEvent.UI_TAP)
        pendingTarget = target
        openDocumentLauncher.launch(mimeTypes)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TacticalBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    studioAudio.playSfx(SfxEvent.UI_TAP)
                    onBack()
                }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = TacticalCyan,
                    )
                }
                Column {
                    Text(
                        text = "CUSTOM ASSET STUDIO",
                        style = MaterialTheme.typography.titleLarge,
                        color = TacticalInk,
                    )
                    Text(
                        text = "WORKFLOW A · MODELS · SKINS · BGM · SFX",
                        style = MaterialTheme.typography.labelSmall,
                        color = TacticalMuted,
                    )
                }
            }
            Surface(
                modifier = Modifier
                    .padding(end = 6.dp)
                    .clickable {
                        studioAudio.playSfx(SfxEvent.UI_TAP)
                        showMeshyGuide = true
                    },
                color = TacticalAmber.copy(alpha = 0.18f),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, TacticalAmber),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = "Meshy AI Guide", tint = TacticalAmber, modifier = Modifier.size(16.dp))
                    Text("MESHY", style = MaterialTheme.typography.labelSmall, color = TacticalAmber, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Scrollable 4-Tab Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StudioTab.entries.forEach { tab ->
                val selected = tab == activeTab
                Surface(
                    modifier = Modifier.clickable {
                        studioAudio.playSfx(SfxEvent.UI_TAP)
                        activeTab = tab
                    },
                    color = if (selected) tab.accent.copy(alpha = 0.22f) else TacticalSurface,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) tab.accent else TacticalBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(tab.icon, contentDescription = tab.label, tint = if (selected) tab.accent else TacticalMuted, modifier = Modifier.size(16.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) tab.accent else TacticalMuted,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // Live import/validation feedback strip
        TacticalStatusPill(
            text = statusBanner,
            accentColor = statusAccent,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
        )

        // Tab Content
        when (activeTab) {
            StudioTab.MODELS_3D -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        TacticalActionButton(
                            label = "MESHY AI EXPORT GUIDE (3K–8K TRIS · .GLB)",
                            onClick = { showMeshyGuide = true },
                            icon = Icons.AutoMirrored.Rounded.HelpOutline,
                            accentColor = TacticalAmber,
                            filled = false,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    items(ModelCatalog.ALL_CUSTOM_ENTRIES, key = { it.id }) { entry ->
                        val resolved = remember(context, entry.id, refreshToken) {
                            ModelCatalog.resolve(context, entry)
                        }
                        val customTransform = remember(context, entry.id, refreshToken) {
                            CustomAssetRegistry.loadTransforms(context)[entry.id]
                        }
                        ModelSlotCard(
                            entry = entry,
                            isCustom = resolved.isCustomOverride,
                            usingGlb3D = resolved.usingGlb3D,
                            sizeBytes = resolved.assetSizeBytes,
                            hasCustomTransform = customTransform != null,
                            onUpload = {
                                // Use */* so Android SAF file pickers never gray out .glb files;
                                // CustomAssetRegistry validates the binary glTF magic header.
                                launchSaf(PendingSafTarget.ModelGlb(entry), arrayOf("*/*"))
                            },
                            onCalibrate = {
                                studioAudio.playSfx(SfxEvent.UI_TAP)
                                calibratingEntry = entry
                            },
                            onReset = {
                                scope.launch {
                                    withContext(Dispatchers.IO) {
                                        CustomAssetRegistry.customModelFile(context, entry).delete()
                                    }
                                    refreshToken++
                                    statusBanner = "Reset ${entry.displayName} to default model."
                                    statusAccent = TacticalAmber
                                }
                            },
                        )
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }

            StudioTab.SKINS_BG -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        LoadingWallpaperCard(
                            refreshToken = refreshToken,
                            onUpload = {
                                launchSaf(PendingSafTarget.LoadingWallpaper, arrayOf("image/png", "image/jpeg"))
                            },
                            onReset = {
                                scope.launch {
                                    withContext(Dispatchers.IO) {
                                        CustomAssetRegistry.loadingBgFile(context).delete()
                                    }
                                    refreshToken++
                                    statusBanner = "Reverted loading screen to default obsidian theme."
                                    statusAccent = TacticalAmber
                                }
                            },
                        )
                    }
                    item {
                        Text(
                            text = "2.5D GUN, ENEMY & CRATE SKINS (.PNG / .JPG)",
                            style = MaterialTheme.typography.labelMedium,
                            color = TacticalAmber,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                    items(ModelCatalog.ALL_CUSTOM_ENTRIES, key = { "skin_${it.id}" }) { entry ->
                        SkinTextureCard(
                            entry = entry,
                            refreshToken = refreshToken,
                            onUpload = {
                                launchSaf(PendingSafTarget.SkinTexture(entry), arrayOf("image/png", "image/jpeg"))
                            },
                            onReset = {
                                scope.launch {
                                    withContext(Dispatchers.IO) {
                                        File(CustomAssetRegistry.skinsDir(context), "${entry.id}.png").delete()
                                    }
                                    refreshToken++
                                    statusBanner = "Reset ${entry.displayName} skin texture."
                                    statusAccent = TacticalAmber
                                }
                            },
                        )
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }

            StudioTab.BGM -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        Text(
                            text = "CUSTOM LOOPING BGM (.MP3 / .WAV / .OGG · MAX 30 MB)",
                            style = MaterialTheme.typography.labelMedium,
                            color = TacticalGreen,
                        )
                    }
                    items(BgmSlot.entries, key = { it.id }) { slot ->
                        val file = remember(context, slot.id, refreshToken) {
                            CustomAssetRegistry.findBgmFile(context, slot)
                        }
                        val isPlaying = previewingBgm == slot
                        AudioSlotCard(
                            title = slot.label,
                            subtitle = slot.subtitle,
                            file = file,
                            fallbackLabel = "SILENT DEFAULT",
                            isPlaying = isPlaying,
                            accent = TacticalGreen,
                            onUpload = {
                                launchSaf(PendingSafTarget.BgmTrack(slot), arrayOf("audio/*"))
                            },
                            onPreviewToggle = {
                                if (isPlaying) {
                                    studioAudio.stopBgm()
                                    previewingBgm = null
                                } else if (file != null) {
                                    studioAudio.playBgm(slot, forceRestart = true)
                                    previewingBgm = slot
                                } else {
                                    statusBanner = "Upload a track first to preview ${slot.label}."
                                    statusAccent = TacticalAmber
                                }
                            },
                            onReset = {
                                if (previewingBgm == slot) {
                                    studioAudio.stopBgm()
                                    previewingBgm = null
                                }
                                scope.launch {
                                    withContext(Dispatchers.IO) {
                                        CustomAssetRegistry.deleteAudioSlot(CustomAssetRegistry.bgmDir(context), slot.id)
                                    }
                                    refreshToken++
                                    statusBanner = "Reset ${slot.label} to default."
                                    statusAccent = TacticalAmber
                                }
                            },
                        )
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }

            StudioTab.SFX -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        Text(
                            text = "PER-EVENT SFX (.MP3 / .WAV / .OGG · MAX 6 MB)",
                            style = MaterialTheme.typography.labelMedium,
                            color = TacticalCyan,
                        )
                    }
                    items(SfxEvent.entries, key = { it.id }) { event ->
                        val file = remember(context, event.id, refreshToken) {
                            CustomAssetRegistry.findSfxFile(context, event)
                        }
                        AudioSlotCard(
                            title = event.label,
                            subtitle = "${event.category} · ${event.id}",
                            file = file,
                            fallbackLabel = "BUILT-IN WAV",
                            isPlaying = false,
                            accent = TacticalCyan,
                            onUpload = {
                                launchSaf(PendingSafTarget.SfxClip(event), arrayOf("audio/*"))
                            },
                            onPreviewToggle = {
                                studioAudio.playSfx(event)
                            },
                            onReset = {
                                scope.launch {
                                    withContext(Dispatchers.IO) {
                                        CustomAssetRegistry.deleteAudioSlot(CustomAssetRegistry.sfxDir(context), event.id)
                                    }
                                    studioAudio.reloadSfxSlot(event)
                                    refreshToken++
                                    statusBanner = "Reset ${event.label} to built-in procedural WAV."
                                    statusAccent = TacticalAmber
                                }
                            },
                        )
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }

    if (showMeshyGuide) {
        MeshyExportGuideDialog(onDismiss = { showMeshyGuide = false })
    }

    calibratingEntry?.let { entry ->
        ModelTransformCalibratorDialog(
            entry = entry,
            reloadToken = refreshToken,
            onSave = { transform ->
                CustomAssetRegistry.saveTransform(context, entry.id, transform)
                refreshToken++
                statusBanner = "Saved FPS transform for ${entry.displayName}."
                statusAccent = TacticalGreen
                calibratingEntry = null
            },
            onReset = {
                CustomAssetRegistry.resetTransform(context, entry.id)
                refreshToken++
                statusBanner = "Reset FPS transform for ${entry.displayName}."
                statusAccent = TacticalAmber
            },
            onDismiss = { calibratingEntry = null },
        )
    }
}

@Composable
private fun ModelSlotCard(
    entry: ModelEntry,
    isCustom: Boolean,
    usingGlb3D: Boolean,
    sizeBytes: Long,
    hasCustomTransform: Boolean,
    onUpload: () -> Unit,
    onCalibrate: () -> Unit,
    onReset: () -> Unit,
) {
    val badgeText = when {
        isCustom -> "CUSTOM GLB · ${CustomAssetRegistry.formatBytes(sizeBytes)}"
        usingGlb3D -> "BASIC GLB · ${CustomAssetRegistry.formatBytes(sizeBytes)}"
        else -> "2.5D FALLBACK"
    }
    val badgeColor = when {
        isCustom -> TacticalGreen
        usingGlb3D -> TacticalCyan
        else -> TacticalAmber
    }

    TacticalBevelCard(
        accentColor = badgeColor,
        highlighted = isCustom,
        cutPx = 12f,
        modifier = Modifier.fillMaxWidth(),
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.displayName.uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        color = TacticalInk,
                    )
                    Text(
                        text = "${entry.category.name} · ${entry.glbFileName}" + if (hasCustomTransform) " · CALIBRATED" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = TacticalMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                TacticalStatusPill(text = badgeText, accentColor = badgeColor)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TacticalActionButton(
                    label = "UPLOAD .GLB",
                    onClick = onUpload,
                    icon = Icons.Rounded.UploadFile,
                    accentColor = TacticalCyan,
                    filled = true,
                    modifier = Modifier.weight(1.2f),
                )
                TacticalActionButton(
                    label = "CALIBRATE",
                    onClick = onCalibrate,
                    icon = Icons.Rounded.Tune,
                    accentColor = TacticalAmber,
                    filled = false,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = onReset,
                    enabled = isCustom,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = "Reset model",
                        tint = if (isCustom) TacticalCrimson else TacticalMuted.copy(alpha = 0.35f),
                    )
                }
            }
        }
    }
}

@Composable
private fun LoadingWallpaperCard(
    refreshToken: Int,
    onUpload: () -> Unit,
    onReset: () -> Unit,
) {
    val context = LocalContext.current
    val file = remember(context, refreshToken) { CustomAssetRegistry.loadingBgFile(context) }
    var bmp by remember(refreshToken) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(file, refreshToken) {
        bmp = withContext(Dispatchers.IO) {
            if (file.exists() && file.length() > 0L) {
                runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
            } else {
                null
            }
        }
    }

    TacticalBevelCard(
        accentColor = TacticalCyan,
        highlighted = bmp != null,
        cutPx = 14f,
        modifier = Modifier.fillMaxWidth(),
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
                Text("LOADING SCREEN WALLPAPER", style = MaterialTheme.typography.titleMedium, color = TacticalInk)
                TacticalStatusPill(
                    text = if (bmp != null) CustomAssetRegistry.formatBytes(file.length()) else "DEFAULT",
                    accentColor = if (bmp != null) TacticalGreen else TacticalMuted,
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .background(TacticalSurface),
                contentAlignment = Alignment.Center,
            ) {
                val preview = bmp
                if (preview != null) {
                    Image(
                        bitmap = preview.asImageBitmap(),
                        contentDescription = "Loading background preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Text("DEFAULT OBSIDIAN BACKDROP", style = MaterialTheme.typography.labelSmall, color = TacticalMuted)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                TacticalActionButton(
                    label = "UPLOAD .PNG / .JPG",
                    onClick = onUpload,
                    icon = Icons.Rounded.Image,
                    accentColor = TacticalCyan,
                    filled = true,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onReset, enabled = bmp != null) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = "Reset wallpaper",
                        tint = if (bmp != null) TacticalCrimson else TacticalMuted.copy(alpha = 0.35f),
                    )
                }
            }
        }
    }
}

@Composable
private fun SkinTextureCard(
    entry: ModelEntry,
    refreshToken: Int,
    onUpload: () -> Unit,
    onReset: () -> Unit,
) {
    val context = LocalContext.current
    val file = remember(context, entry.id, refreshToken) {
        CustomAssetRegistry.findSkinFile(context, entry.id)
    }
    var bmp by remember(entry.id, refreshToken) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(file, refreshToken) {
        bmp = withContext(Dispatchers.IO) {
            if (file != null && file.exists()) {
                runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
            } else {
                null
            }
        }
    }

    TacticalBevelCard(
        accentColor = if (file != null) TacticalAmber else TacticalBorder,
        highlighted = file != null,
        cutPx = 10f,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(TacticalSurface, RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center,
            ) {
                val thumb = bmp
                if (thumb != null) {
                    Image(
                        bitmap = thumb.asImageBitmap(),
                        contentDescription = "${entry.displayName} skin",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(Icons.Rounded.Image, contentDescription = null, tint = TacticalMuted, modifier = Modifier.size(20.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(entry.displayName.uppercase(), style = MaterialTheme.typography.bodyMedium, color = TacticalInk)
                Text(
                    text = if (file != null) "CUSTOM · ${CustomAssetRegistry.formatBytes(file.length())}" else "DEFAULT TEXTURE",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (file != null) TacticalGreen else TacticalMuted,
                )
            }
            IconButton(onClick = onUpload) {
                Icon(Icons.Rounded.UploadFile, contentDescription = "Upload skin", tint = TacticalAmber)
            }
            IconButton(onClick = onReset, enabled = file != null) {
                Icon(
                    Icons.Rounded.RestartAlt,
                    contentDescription = "Reset skin",
                    tint = if (file != null) TacticalCrimson else TacticalMuted.copy(alpha = 0.35f),
                )
            }
        }
    }
}

@Composable
private fun AudioSlotCard(
    title: String,
    subtitle: String,
    file: File?,
    fallbackLabel: String,
    isPlaying: Boolean,
    accent: Color,
    onUpload: () -> Unit,
    onPreviewToggle: () -> Unit,
    onReset: () -> Unit,
) {
    TacticalBevelCard(
        accentColor = if (file != null) TacticalGreen else accent,
        highlighted = file != null || isPlaying,
        cutPx = 10f,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title.uppercase(), style = MaterialTheme.typography.bodyMedium, color = TacticalInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = if (file != null) {
                        "${file.extension.uppercase(Locale.US)} · ${CustomAssetRegistry.formatBytes(file.length())}"
                    } else {
                        "$fallbackLabel · $subtitle"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (file != null) TacticalGreen else TacticalMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onPreviewToggle) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Stop preview" else "Play preview",
                    tint = if (isPlaying) TacticalAmber else accent,
                )
            }
            IconButton(onClick = onUpload) {
                Icon(Icons.Rounded.UploadFile, contentDescription = "Upload audio", tint = TacticalCyan)
            }
            IconButton(onClick = onReset, enabled = file != null) {
                Icon(
                    Icons.Rounded.RestartAlt,
                    contentDescription = "Reset audio",
                    tint = if (file != null) TacticalCrimson else TacticalMuted.copy(alpha = 0.35f),
                )
            }
        }
    }
}

@Composable
private fun ModelTransformCalibratorDialog(
    entry: ModelEntry,
    reloadToken: Int,
    onSave: (ModelTransform) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var transform by remember(entry.id) {
        mutableStateOf(CustomAssetRegistry.getTransform(context, entry.id))
    }

    Dialog(onDismissRequest = onDismiss) {
        TacticalBevelCard(
            accentColor = TacticalAmber,
            highlighted = true,
            cutPx = 18f,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "FPS CALIBRATOR · ${entry.displayName.uppercase()}",
                    style = MaterialTheme.typography.titleMedium,
                    color = TacticalAmber,
                )

                // Live 3D Filament / 2.5D fallback preview box with center crosshair
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .background(TacticalBg, RoundedCornerShape(8.dp)),
                ) {
                    ModelCalibrationPreview(
                        modelId = entry.id,
                        transform = transform,
                        reloadToken = reloadToken,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        drawLine(TacticalCyan.copy(alpha = 0.45f), Offset(cx - 16f, cy), Offset(cx + 16f, cy), 1.5f)
                        drawLine(TacticalCyan.copy(alpha = 0.45f), Offset(cx, cy - 16f), Offset(cx, cy + 16f), 1.5f)
                    }
                }

                CalibSlider("SCALE", transform.scale, ModelTransform.MIN_SCALE..ModelTransform.MAX_SCALE, String.format(Locale.US, "%.2fx", transform.scale), TacticalCyan) {
                    transform = transform.copy(scale = it)
                }
                CalibSlider("OFFSET X", transform.offsetX, ModelTransform.MIN_OFFSET..ModelTransform.MAX_OFFSET, String.format(Locale.US, "%.2f", transform.offsetX), TacticalCyan) {
                    transform = transform.copy(offsetX = it)
                }
                CalibSlider("OFFSET Y", transform.offsetY, ModelTransform.MIN_OFFSET..ModelTransform.MAX_OFFSET, String.format(Locale.US, "%.2f", transform.offsetY), TacticalCyan) {
                    transform = transform.copy(offsetY = it)
                }
                CalibSlider("OFFSET Z (DEPTH)", transform.offsetZ, ModelTransform.MIN_OFFSET_Z..ModelTransform.MAX_OFFSET_Z, String.format(Locale.US, "%.2f", transform.offsetZ), TacticalCyan) {
                    transform = transform.copy(offsetZ = it)
                }
                CalibSlider("YAW (ROT Y)", transform.yawDeg, -180f..180f, "${transform.yawDeg.toInt()}°", TacticalAmber) {
                    transform = transform.copy(yawDeg = it)
                }
                CalibSlider("PITCH (ROT X)", transform.pitchDeg, -180f..180f, "${transform.pitchDeg.toInt()}°", TacticalAmber) {
                    transform = transform.copy(pitchDeg = it)
                }
                CalibSlider("ROLL (ROT Z)", transform.rollDeg, -180f..180f, "${transform.rollDeg.toInt()}°", TacticalAmber) {
                    transform = transform.copy(rollDeg = it)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    TacticalActionButton(
                        label = "RESET",
                        onClick = {
                            transform = ModelTransform.defaultFor(entry.id)
                            onReset()
                        },
                        icon = Icons.Rounded.RestartAlt,
                        accentColor = TacticalCrimson,
                        filled = false,
                        modifier = Modifier.weight(1f),
                    )
                    TacticalActionButton(
                        label = "SAVE",
                        onClick = { onSave(transform.clamped()) },
                        icon = Icons.Rounded.Save,
                        accentColor = TacticalGreen,
                        filled = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                TacticalActionButton(
                    label = "CANCEL",
                    onClick = onDismiss,
                    accentColor = TacticalMuted,
                    filled = false,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun CalibSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    display: String,
    accent: Color,
    onChange: (Float) -> Unit,
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TacticalMuted)
            Text(display, style = MaterialTheme.typography.labelSmall, color = accent)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = TacticalBorder,
            ),
        )
    }
}

@Composable
private fun MeshyExportGuideDialog(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        TacticalBevelCard(
            accentColor = TacticalAmber,
            highlighted = true,
            cutPx = 18f,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("MESHY AI EXPORT GUIDE", style = MaterialTheme.typography.titleLarge, color = TacticalAmber)
                HorizontalDivider(color = TacticalBorder)
                GuideRow("POLY COUNT", "3,000 – 8,000 triangles (Low Poly preset) for smooth 60 FPS on Android 11–15.")
                GuideRow("FORMAT", "Binary .glb (glTF 2.0) with embedded textures (single packed file under 25 MB).")
                GuideRow("TEXTURES", "1024×1024 PBR albedo/roughness map works great in Google Filament.")
                GuideRow("PIVOT & SCALE", "Export facing +Z / upright, then dial in exact FPS view with the built-in Calibrator.")
                GuideRow("OFFLINE SAFE", "Imported models are copied directly into filesDir/custom_assets/models/ for zero-internet play.")
                TacticalActionButton(
                    label = "GOT IT",
                    onClick = onDismiss,
                    accentColor = TacticalCyan,
                    filled = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun GuideRow(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.labelSmall, color = TacticalCyan, fontWeight = FontWeight.Bold)
        Text(body, style = MaterialTheme.typography.bodyMedium, color = TacticalInk)
    }
}
