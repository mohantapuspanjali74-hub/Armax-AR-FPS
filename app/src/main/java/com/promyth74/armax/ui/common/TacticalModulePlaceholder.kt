package com.promyth74.armax.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.promyth74.armax.assets.ModelCatalog
import com.promyth74.armax.core.theme.TacticalAmber
import com.promyth74.armax.core.theme.TacticalBg
import com.promyth74.armax.core.theme.TacticalCyan
import com.promyth74.armax.core.theme.TacticalGreen
import com.promyth74.armax.core.theme.TacticalInk
import com.promyth74.armax.core.theme.TacticalMuted
import com.promyth74.armax.core.ui.TacticalBevelCard
import com.promyth74.armax.core.ui.TacticalStatusPill
import com.promyth74.armax.ui.Fallback25DRenderer

@Composable
fun TacticalModulePlaceholder(
    title: String,
    phaseLabel: String,
    description: String,
    accent: Color = TacticalCyan,
    onBack: () -> Unit,
) {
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
                    tint = accent,
                )
            }
            Text(text = title, style = MaterialTheme.typography.titleLarge, color = TacticalInk)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TacticalBevelCard(
                accentColor = accent,
                highlighted = true,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    TacticalStatusPill(text = phaseLabel, accentColor = accent)
                    Text(text = title, style = MaterialTheme.typography.headlineMedium, color = TacticalInk)
                    Text(text = description, style = MaterialTheme.typography.bodyMedium, color = TacticalMuted)
                }
            }
        }
    }
}

@Composable
fun ArmoryScreen(
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val models = remember(context) { ModelCatalog.resolveAll(context) }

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
                    tint = TacticalAmber,
                )
            }
            Text(text = "ARMORY & SKINS", style = MaterialTheme.typography.titleLarge, color = TacticalInk)
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(models, key = { it.entry.id }) { model ->
                TacticalBevelCard(
                    accentColor = if (model.usingGlb3D) TacticalGreen else TacticalAmber,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Fallback25DRenderer(
                            spec = model.entry.fallback25D,
                            modifier = Modifier
                                .height(56.dp)
                                .fillMaxWidth(0.28f),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = model.entry.displayName.uppercase(),
                                style = MaterialTheme.typography.titleMedium,
                                color = TacticalInk,
                            )
                            Text(
                                text = model.entry.glbAssetPath,
                                style = MaterialTheme.typography.labelSmall,
                                color = TacticalMuted,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            TacticalStatusPill(
                                text = if (model.usingGlb3D) "3D GLB · ${model.assetSizeBytes / 1024} KB" else "2.5D FALLBACK",
                                accentColor = if (model.usingGlb3D) TacticalGreen else TacticalAmber,
                            )
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}
