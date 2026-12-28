package com.promyth74.armax.ui.studio

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.promyth74.armax.core.theme.TacticalAmber
import com.promyth74.armax.core.theme.TacticalBg
import com.promyth74.armax.core.theme.TacticalCrimson
import com.promyth74.armax.core.theme.TacticalCyan
import com.promyth74.armax.core.theme.TacticalInk
import com.promyth74.armax.core.theme.TacticalMuted
import com.promyth74.armax.core.ui.TacticalActionButton
import com.promyth74.armax.core.ui.TacticalBevelCard
import com.promyth74.armax.ui.splash.CUSTOM_LOADING_BG_REL_PATH
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Custom Assets Studio allowing users to set `filesDir/custom_assets/loading_bg.png`
 * which is automatically picked up by [com.promyth74.armax.ui.splash.SplashLoadingScreen].
 */
@Composable
fun CustomAssetsScreen(
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val targetFile = remember(context) { File(context.filesDir, CUSTOM_LOADING_BG_REL_PATH) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var statusText by remember { mutableStateOf("Default tactical obsidian background active.") }

    LaunchedEffect(targetFile) {
        previewBitmap = withContext(Dispatchers.IO) {
            if (targetFile.exists() && targetFile.length() > 0L) {
                runCatching { BitmapFactory.decodeFile(targetFile.absolutePath) }.getOrNull()
            } else {
                null
            }
        }
        if (previewBitmap != null) {
            statusText = "Custom loading background loaded from custom_assets/loading_bg.png"
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val saved = withContext(Dispatchers.IO) {
                runCatching {
                    targetFile.parentFile?.mkdirs()
                    val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    } ?: return@runCatching null
                    FileOutputStream(targetFile).use { out ->
                        decoded.compress(Bitmap.CompressFormat.PNG, 92, out)
                    }
                    decoded
                }.getOrNull()
            }
            if (saved != null) {
                previewBitmap = saved
                statusText = "Saved! Restart Armax or re-open Splash to view your custom screen."
            } else {
                statusText = "Could not import selected image."
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TacticalBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = TacticalCyan,
                )
            }
            Text(
                text = "CUSTOM ASSETS STUDIO",
                style = MaterialTheme.typography.titleLarge,
                color = TacticalInk,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            TacticalBevelCard(
                accentColor = TacticalCyan,
                highlighted = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp),
            ) {
                val bmp = previewBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Custom Loading Screen Preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "NO CUSTOM LOADING BACKGROUND SET",
                            style = MaterialTheme.typography.labelMedium,
                            color = TacticalMuted,
                        )
                    }
                }
            }

            Text(
                text = statusText,
                style = MaterialTheme.typography.bodyMedium,
                color = TacticalAmber,
            )

            TacticalActionButton(
                label = "UPLOAD LOADING BACKGROUND",
                onClick = {
                    photoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                },
                icon = Icons.Rounded.Image,
                accentColor = TacticalCyan,
                filled = true,
                modifier = Modifier.fillMaxWidth(),
            )

            TacticalActionButton(
                label = "CLEAR CUSTOM BACKGROUND",
                onClick = {
                    scope.launch {
                        withContext(Dispatchers.IO) { targetFile.delete() }
                        previewBitmap = null
                        statusText = "Reverted to default Armax obsidian tactical backdrop."
                    }
                },
                icon = Icons.Rounded.Delete,
                accentColor = TacticalCrimson,
                filled = false,
                enabled = previewBitmap != null,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "STORAGE PATH: filesDir/custom_assets/loading_bg.png\nCustom 3D GLB skin imports arrive in a later phase.",
                style = MaterialTheme.typography.labelSmall,
                color = TacticalMuted,
            )
        }
    }
}
