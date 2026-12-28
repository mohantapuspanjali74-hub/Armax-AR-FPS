package com.promyth74.armax.ui.splash

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.promyth74.armax.core.theme.TacticalAmber
import com.promyth74.armax.core.theme.TacticalBg
import com.promyth74.armax.core.theme.TacticalBorder
import com.promyth74.armax.core.theme.TacticalCyan
import com.promyth74.armax.core.theme.TacticalInk
import com.promyth74.armax.core.theme.TacticalMuted
import com.promyth74.armax.core.ui.ArmaxEmblem
import com.promyth74.armax.core.ui.TacticalStatusPill
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

const val CUSTOM_LOADING_BG_REL_PATH = "custom_assets/loading_bg.png"

private val COMBAT_TIPS = listOf(
    "TIP // Headshots with Sniper & Rifle multiply damage in LAN arenas.",
    "TIP // Armax runs 100% offline over Wi-Fi or phone hotspot — zero data required.",
    "TIP // Non-ARCore phones automatically engage smooth 2.5D fallback rendering.",
    "TIP // Upload a custom loading screen anytime in Custom Assets Studio.",
    "TIP // GPS is optional, though recommended when enabled for outdoor calibration.",
)

private val BOOT_STAGES = listOf(
    "INITIALIZING ARMAX CORE",
    "VERIFYING WORKFLOW B MODELS",
    "CHECKING OPTIONAL ARCORE / GPS",
    "SYNCING LOCAL DATASTORE PROFILE",
    "SYSTEMS NOMINAL · DEPLOYING",
)

@Composable
fun SplashLoadingScreen(
    onFinished: () -> Unit,
) {
    val context = LocalContext.current
    var customBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var tipIndex by remember { mutableIntStateOf(0) }
    val progress = remember { Animatable(0f) }

    val pulseTransition = rememberInfiniteTransition(label = "splashPulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "emblemPulse",
    )
    val scanlineOffset by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "scanline",
    )

    // Load user-uploaded custom loading background from filesDir/custom_assets/loading_bg.png if present.
    LaunchedEffect(context) {
        customBitmap = withContext(Dispatchers.IO) {
            val file = File(context.filesDir, CUSTOM_LOADING_BG_REL_PATH)
            if (file.exists() && file.canRead() && file.length() > 0L) {
                runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
            } else {
                null
            }
        }
    }

    // Rotate combat tips
    LaunchedEffect(Unit) {
        while (true) {
            delay(1800)
            tipIndex = (tipIndex + 1) % COMBAT_TIPS.size
        }
    }

    // Drive tactical loading bar and enter lobby automatically
    LaunchedEffect(Unit) {
        progress.animateTo(1f, animationSpec = tween(durationMillis = 2800, easing = FastOutSlowInEasing))
        delay(240)
        onFinished()
    }

    val stageIndex = (progress.value * BOOT_STAGES.lastIndex).toInt().coerceIn(0, BOOT_STAGES.lastIndex)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TacticalBg)
            .clickable(enabled = progress.value >= 0.55f, onClick = onFinished),
    ) {
        val loadedBg = customBitmap
        if (loadedBg != null) {
            Image(
                bitmap = loadedBg.asImageBitmap(),
                contentDescription = "Custom Loading Background",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            // Dark scrim so ARMAX emblem & loading telemetry remain crisp over any custom wallpaper
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                TacticalBg.copy(alpha = 0.72f),
                                TacticalBg.copy(alpha = 0.55f),
                                TacticalBg.copy(alpha = 0.92f),
                            ),
                        ),
                    ),
            )
        } else {
            TacticalGridBackdrop(scanlineProgress = scanlineOffset)
        }

        // Top badge row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TacticalStatusPill(
                text = if (loadedBg != null) "CUSTOM BG ACTIVE" else "OFFLINE BUILD · v0.2",
                accentColor = if (loadedBg != null) TacticalAmber else TacticalCyan,
            )
            TacticalStatusPill(text = "LAN FPS", accentColor = TacticalAmber)
        }

        // Center ARMAX emblem + signature
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ArmaxEmblem(
                size = 116.dp,
                primaryColor = TacticalCyan,
                accentColor = TacticalAmber,
                pulseProgress = pulse,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "ARMAX",
                style = MaterialTheme.typography.displaySmall,
                color = TacticalInk,
                fontWeight = FontWeight.Black,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .width(24.dp)
                        .height(1.5.dp)
                        .background(TacticalAmber),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "MADE BY PROMYTH 74",
                    style = MaterialTheme.typography.labelMedium,
                    color = TacticalAmber,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .width(24.dp)
                        .height(1.5.dp)
                        .background(TacticalAmber),
                )
            }
        }

        // Bottom segmented tactical progress bar + rotating combat tip
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = BOOT_STAGES[stageIndex],
                    style = MaterialTheme.typography.labelSmall,
                    color = TacticalCyan,
                )
                Text(
                    text = "${(progress.value * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = TacticalAmber,
                )
            }

            SegmentedTacticalBar(progress = progress.value)

            AnimatedContent(
                targetState = COMBAT_TIPS[tipIndex],
                transitionSpec = { fadeIn(tween(350)) togetherWith fadeOut(tween(250)) },
                label = "combatTip",
            ) { tip ->
                Text(
                    text = tip,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TacticalMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                )
            }

            if (progress.value >= 0.55f) {
                Text(
                    text = "TAP TO ENTER LOBBY",
                    style = MaterialTheme.typography.labelSmall,
                    color = TacticalInk.copy(alpha = 0.55f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun SegmentedTacticalBar(progress: Float) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(10.dp),
    ) {
        val segments = 20
        val gap = 4.dp.toPx()
        val segWidth = (size.width - gap * (segments - 1)) / segments
        val litCount = (progress * segments).toInt()

        for (i in 0 until segments) {
            val x = i * (segWidth + gap)
            val color = when {
                i < litCount && i >= segments - 4 -> TacticalAmber
                i < litCount -> TacticalCyan
                else -> TacticalBorder.copy(alpha = 0.65f)
            }
            drawRoundRect(
                color = color,
                topLeft = Offset(x, 0f),
                size = Size(segWidth, size.height),
                cornerRadius = CornerRadius(2f, 2f),
            )
        }
    }
}

@Composable
private fun TacticalGridBackdrop(scanlineProgress: Float) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    TacticalCyan.copy(alpha = 0.14f),
                    TacticalAmber.copy(alpha = 0.05f),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.5f, size.height * 0.42f),
                radius = size.maxDimension * 0.55f,
            ),
        )

        val step = 48.dp.toPx()
        var x = 0f
        while (x < size.width) {
            drawLine(
                color = TacticalBorder.copy(alpha = 0.25f),
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = 1f,
            )
            x += step
        }
        var y = 0f
        while (y < size.height) {
            drawLine(
                color = TacticalBorder.copy(alpha = 0.25f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1f,
            )
            y += step
        }

        // Subtle sweeping radar scanline
        val scanY = size.height * scanlineProgress
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, TacticalCyan.copy(alpha = 0.45f), Color.Transparent),
            ),
            start = Offset(0f, scanY),
            end = Offset(size.width, scanY),
            strokeWidth = 3f,
        )
    }
}
