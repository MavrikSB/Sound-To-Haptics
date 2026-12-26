package com.sound.to.haptics.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sound.to.haptics.haptics.automix.AutomixModels
import com.sound.to.haptics.settings.AppSettings
import com.sound.to.haptics.ui.icons.SfIcons

internal const val AUTOMIX_MODEL_TITLE = "Automix and Karaoke models"

@Composable
internal fun AutomixModelsRow() {
    val model by AutomixModels.state.collectAsState()
    var confirmDelete by remember { mutableStateOf(false) }
    val modelMb = (AutomixModels.totalBytes / 1_000_000).toInt()
    when (val state = model) {
        is AutomixModels.State.Downloading -> SettingsRow(
            icon = SfIcons.Download,
            title = AUTOMIX_MODEL_TITLE,
            subtitle = "Downloading models ($modelMb MB)… ${(state.fraction * 100).toInt()}%. Songs crossfade normally until it finishes.",
        )
        AutomixModels.State.Failed -> ModelRow(
            icon = SfIcons.Download,
            subtitle = "Couldn't download the models. Check your connection and retry.",
            action = "Retry",
            onClick = AutomixModels::download,
        )
        AutomixModels.State.Ready -> ModelRow(
            icon = SfIcons.Downloaded,
            subtitle = "Downloaded, using ${(AutomixModels.presentBytes / 1_000_000).toInt()} MB on this device.",
            action = "Delete",
            actionColor = MaterialTheme.colorScheme.error,
            onClick = { confirmDelete = true },
        )
        AutomixModels.State.Missing -> ModelRow(
            icon = SfIcons.Download,
            subtitle = "Not all downloaded. Automix and Karaoke fetch what they need when you turn them on, or download everything now.",
            action = "Download (${(AutomixModels.missingBytes / 1_000_000).toInt()} MB)",
            onClick = AutomixModels::download,
        )
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete Automix and Karaoke models?") },
            text = {
                Text(
                    "This frees ${(AutomixModels.presentBytes / 1_000_000).toInt()} MB and turns Automix and Karaoke off. " +
                        "Turning either on again downloads what it needs.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    AppSettings.setAutomix(false)
                    com.sound.to.haptics.haptics.karaoke.Karaoke.setFeature(false)
                    AutomixModels.delete()
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun ModelRow(
    icon: ImageVector,
    subtitle: String,
    action: String,
    actionColor: Color = MaterialTheme.colorScheme.primary,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(horizontal = ROW_INSET, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(ICON_SIZE))
        Spacer(Modifier.width(ICON_GAP))
        Column(Modifier.weight(1f)) {
            Text(
                text = AUTOMIX_MODEL_TITLE,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 5)
            Text(
                text = action,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = actionColor,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}
