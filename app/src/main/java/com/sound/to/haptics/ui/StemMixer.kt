package com.sound.to.haptics.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Adjust
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sound.to.haptics.haptics.stems.HapticLayer
import com.sound.to.haptics.settings.AppSettings
import com.sound.to.haptics.ui.apple.AppleDivider
import com.sound.to.haptics.ui.apple.AppleSliderRow
import com.sound.to.haptics.ui.theme.GlassAccentRed
import kotlin.math.roundToInt

private val HapticLayer.icon
    get() = when (this) {
        HapticLayer.DRUMS -> Icons.Rounded.Adjust
    }

private val HapticLayer.feel
    get() = when (this) {
        HapticLayer.DRUMS -> "The song's drums, felt as they play"
    }

@Composable
fun TransientMixerSection(ready: Boolean, applying: Boolean = false) {
    val settings by AppSettings.state.collectAsState()
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = GlassAccentRed, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Layers", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.weight(1f))
            if (applying) {
                com.sound.to.haptics.ui.apple.AppleSpinner(color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text("Applying…", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (!ready) {
            Text(
                "This song's Transient track is still being prepared.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
            return@Column
        }
        HapticLayer.entries.forEachIndexed { i, layer ->
            if (i > 0) AppleDivider()
            val value = settings.transientMix[layer]
            AppleSliderRow(
                title = layer.label,
                subtitle = layer.feel,
                valueText = if (value <= 0.01f) "Off" else "${(value * 100).roundToInt()}%",
                value = value,
                onValueChange = { AppSettings.setTransientLayer(layer, it) },
                icon = layer.icon,
            )
        }
    }
}
