package com.promyth74.armax.ui.armory

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.promyth74.armax.arsenal.SkinStyle
import com.promyth74.armax.arsenal.WeaponRegistry
import com.promyth74.armax.arsenal.WeaponSkin
import com.promyth74.armax.arsenal.WeaponSpec
import com.promyth74.armax.assets.ModelCatalog
import com.promyth74.armax.core.theme.TacticalAmber
import com.promyth74.armax.core.theme.TacticalBg
import com.promyth74.armax.core.theme.TacticalBorder
import com.promyth74.armax.core.theme.TacticalCyan
import com.promyth74.armax.core.theme.TacticalGreen
import com.promyth74.armax.core.theme.TacticalInk
import com.promyth74.armax.core.theme.TacticalMuted
import com.promyth74.armax.core.theme.TacticalSurface
import com.promyth74.armax.core.ui.TacticalActionButton
import com.promyth74.armax.core.ui.TacticalBevelCard
import com.promyth74.armax.core.ui.TacticalStatusPill
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Full Phase 4 Armory & Skins screen showcasing all 7 weapons (MP5, UMP45, Desert Eagle,
 * Shotgun, RPG-7, AWM, M416), stats, reload/fire modes, drag-to-rotate preview, and skins
 * including custom PNG texture upload (`filesDir/custom_assets/weapon_skin.png`).
 */
@Composable
fun ArmoryScreen(
    selectedWeaponId: String,
    selectedSkinId: String,
    onSelectWeapon: (String) -> Unit,
    onSelectSkin: (String) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val weapon = remember(selectedWeaponId) { WeaponRegistry.weaponById(selectedWeaponId) }
    val skin = remember(selectedSkinId) { WeaponRegistry.skinById(selectedSkinId) }
    val resolvedModel = remember(context, weapon.id) { ModelCatalog.resolveById(context, weapon.id) }
    var yaw by remember(weapon.id) { mutableFloatStateOf(-14f) }
    var customSkinStatus by remember { mutableStateOf<String?>(null) }

    val skinPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val dest = File(context.filesDir, WeaponRegistry.CUSTOM_SKIN_REL_PATH)
                    dest.parentFile?.mkdirs()
                    val bmp = context.contentResolver.openInputStream(uri)?.use {
                        BitmapFactory.decodeStream(it)
                    } ?: return@runCatching false
                    FileOutputStream(dest).use { out ->
                        bmp.compress(Bitmap.CompressFormat.PNG, 92, out)
                    }
                    true
                }.getOrDefault(false)
            }
            if (ok) {
                onSelectSkin("custom_png")
                customSkinStatus = "Custom PNG skin saved & equipped."
            } else {
                customSkinStatus = "Failed to import PNG texture."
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
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = TacticalAmber,
                    )
                }
                Text(text = "ARMORY & SKINS", style = MaterialTheme.typography.titleLarge, color = TacticalInk)
            }
            TacticalStatusPill(
                text = if (resolvedModel.isCustomOverride) "CUSTOM GLB" else if (resolvedModel.usingGlb3D) "3D GLB" else "2.5D",
                accentColor = if (resolvedModel.usingGlb3D) TacticalGreen else TacticalAmber,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Interactive weapon card
            TacticalBevelCard(
                accentColor = Color(skin.accentHex),
                highlighted = true,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(weapon.name.uppercase(), style = MaterialTheme.typography.headlineMedium, color = TacticalInk)
                            Text(
                                "${weapon.weaponClass.label} · ${weapon.fireMode.label} · ${weapon.rpm} RPM",
                                style = MaterialTheme.typography.labelSmall,
                                color = TacticalAmber,
                            )
                        }
                        TacticalStatusPill(text = skin.name.uppercase(), accentColor = Color(skin.accentHex))
                    }

                    // Drag-to-rotate tinted preview
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .pointerInput(weapon.id) {
                                detectHorizontalDragGestures { _, dx ->
                                    yaw = ((yaw + dx * 0.6f + 180f) % 360f) - 180f
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth(0.84f)
                                .height(124.dp)
                                .graphicsLayer {
                                    rotationY = yaw
                                    cameraDistance = 12f * density
                                },
                        ) {
                            val w = size.width
                            val h = size.height
                            val primary = Color(skin.primaryTintHex)
                            val accent = Color(skin.accentHex)
                            resolvedModel.entry.fallback25D.layers.forEachIndexed { idx, layer ->
                                if (layer.points.size < 3) return@forEachIndexed
                                val p = Path().apply {
                                    val f = layer.points.first()
                                    moveTo(f.x * w, f.y * h)
                                    for (i in 1 until layer.points.size) {
                                        lineTo(layer.points[i].x * w, layer.points[i].y * h)
                                    }
                                    close()
                                }
                                drawPath(p, color = if (idx == 0) primary else Color(layer.fillHex))
                                drawPath(p, color = accent.copy(alpha = 0.8f), style = Stroke(width = 2.5f))
                            }
                        }
                    }

                    // Specs row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        SpecBadge("BODY DMG", if (weapon.pellets > 1) "${weapon.bodyDamage}×${weapon.pellets}" else "${weapon.bodyDamage}")
                        SpecBadge("HEAD DMG", "${weapon.headshotDamage}")
                        SpecBadge("MAG", "${weapon.magazineSize}")
                        SpecBadge("RELOAD", "${weapon.reloadSeconds}s")
                    }

                    // Stat bars
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        ArmoryStatBar("DAMAGE", weapon.statDamage, TacticalAmber)
                        ArmoryStatBar("FIRE RATE", weapon.statFireRate, TacticalCyan)
                        ArmoryStatBar("RANGE", weapon.statRange, TacticalCyan)
                        ArmoryStatBar("MOBILITY", weapon.statMobility, TacticalGreen)
                    }
                }
            }

            // Weapon selector strip (all 7 weapons)
            Text("SELECT WEAPON (${WeaponRegistry.WEAPONS.size})", style = MaterialTheme.typography.labelMedium, color = TacticalAmber)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(WeaponRegistry.WEAPONS, key = { it.id }) { item ->
                    val selected = item.id == weapon.id
                    Surface(
                        modifier = Modifier.clickable { onSelectWeapon(item.id) },
                        color = if (selected) TacticalAmber.copy(alpha = 0.2f) else TacticalSurface,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.2.dp, if (selected) TacticalAmber else TacticalBorder),
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Text(item.name.uppercase(), style = MaterialTheme.typography.labelLarge, color = if (selected) TacticalAmber else TacticalInk)
                            Text(item.weaponClass.label, style = MaterialTheme.typography.labelSmall, color = TacticalMuted)
                        }
                    }
                }
            }

            // Skin selector
            Text("SKINS & FINISHES", style = MaterialTheme.typography.labelMedium, color = TacticalCyan)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(WeaponRegistry.SKINS, key = { it.id }) { item ->
                    val selected = item.id == skin.id
                    val accent = Color(item.accentHex)
                    TacticalBevelCard(
                        accentColor = accent,
                        highlighted = selected,
                        cutPx = 10f,
                        onClick = { onSelectSkin(item.id) },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .height(18.dp)
                                    .padding(end = 2.dp)
                                    .background(Color(item.primaryTintHex), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 8.dp),
                            )
                            Text(
                                text = item.name.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) accent else TacticalInk,
                            )
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Equipped",
                                    tint = accent,
                                    modifier = Modifier.height(14.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Custom PNG skin import
            TacticalActionButton(
                label = "IMPORT CUSTOM PNG SKIN TEXTURE",
                onClick = {
                    skinPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                },
                icon = Icons.Rounded.Image,
                accentColor = TacticalCyan,
                filled = false,
                modifier = Modifier.fillMaxWidth(),
            )
            customSkinStatus?.let {
                Text(it, style = MaterialTheme.typography.labelSmall, color = TacticalGreen)
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SpecBadge(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TacticalMuted)
        Text(value, style = MaterialTheme.typography.titleMedium, color = TacticalInk)
    }
}

@Composable
private fun ArmoryStatBar(label: String, value: Float, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TacticalMuted, modifier = Modifier.fillMaxWidth(0.24f))
        Canvas(modifier = Modifier.weight(1f).height(5.dp)) {
            drawRect(color = TacticalBorder.copy(alpha = 0.7f))
            drawRect(color = color, size = Size(size.width * value.coerceIn(0f, 1f), size.height))
        }
        Text("${(value * 100).toInt()}", style = MaterialTheme.typography.labelSmall, color = TacticalInk)
    }
}
