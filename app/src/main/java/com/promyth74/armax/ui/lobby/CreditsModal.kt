package com.promyth74.armax.ui.lobby

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.promyth74.armax.core.theme.TacticalAmber
import com.promyth74.armax.core.theme.TacticalBorder
import com.promyth74.armax.core.theme.TacticalCyan
import com.promyth74.armax.core.theme.TacticalInk
import com.promyth74.armax.core.theme.TacticalMuted
import com.promyth74.armax.core.ui.ArmaxEmblem
import com.promyth74.armax.core.ui.TacticalActionButton
import com.promyth74.armax.core.ui.TacticalBevelCard

@Composable
fun CreditsModal(
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        TacticalBevelCard(
            accentColor = TacticalAmber,
            highlighted = true,
            cutPx = 22f,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ArmaxEmblem(size = 72.dp, primaryColor = TacticalCyan, accentColor = TacticalAmber)
                Text(
                    text = "ARMAX",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TacticalInk,
                )
                Text(
                    text = "Armax — Created & Directed by promyth 74",
                    style = MaterialTheme.typography.titleMedium,
                    color = TacticalAmber,
                    textAlign = TextAlign.Center,
                )
                HorizontalDivider(color = TacticalBorder)
                Text(
                    text = "ARCHITECTURE\nNative Android · Kotlin 2.0 · Jetpack Compose · CameraX",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TacticalMuted,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "WORKFLOW B 3D ASSETS (CC0 1.0)\nKenney & Quaternius via Touhid-HZ/shooter-asset-library",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TacticalMuted,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "OFFLINE VISION\nMediaPipe Pose Landmarker (Lite)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TacticalMuted,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(6.dp))
                TacticalActionButton(
                    label = "CLOSE",
                    onClick = onDismiss,
                    accentColor = TacticalCyan,
                    filled = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
