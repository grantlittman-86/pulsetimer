package com.grantlittman.wearapp.presentation.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text

@Composable
fun ScreenOffCuesScreen(
    batteryExempt: Boolean,
    settingsUnavailable: Boolean,
    onOpenSettings: () -> Unit,
    onContinue: () -> Unit
) {
    ScalingLazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text("Screen-off troubleshooting", style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center, modifier = Modifier.padding(top = 24.dp))
        }
        item {
            Text(
                "If cues arrive late with the screen off, battery restrictions may be involved.",
                textAlign = TextAlign.Center
            )
        }
        item {
            Text(
                if (batteryExempt) "Battery optimization is already disabled for PulseTimer. This does not guarantee on-time cues. If delays continue, contact support with your watch model and app version."
                else if (settingsUnavailable) "This watch does not offer a battery optimization setting for PulseTimer. That alone does not mean cues will be delayed. If you experience delays, contact support with your watch model and app version."
                else "You can allow PulseTimer to run without battery optimization. This may help screen-off timing but uses more battery during a running timer.",
                style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center
            )
        }
        if (!batteryExempt && !settingsUnavailable) {
            item {
                Button(onClick = onOpenSettings, label = { Text("Open settings") },
                    modifier = Modifier.fillMaxWidth())
            }
        }
        item {
            Button(onClick = onContinue, label = {
                Text("Back")
            }, modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp))
        }
    }
}
