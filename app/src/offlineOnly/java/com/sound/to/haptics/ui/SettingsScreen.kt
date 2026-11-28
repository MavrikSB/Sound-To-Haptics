package com.sound.to.haptics.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.foundation.background
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sound.to.haptics.BuildConfig
import com.sound.to.haptics.settings.AppSettings
import com.sound.to.haptics.settings.HapticEngine
import com.sound.to.haptics.settings.ThemeMode
import com.sound.to.haptics.settings.ThemeStyle
import com.sound.to.haptics.ui.apple.AppleAlert
import com.sound.to.haptics.ui.apple.AppleCheckRow
import com.sound.to.haptics.ui.apple.AppleDivider
import kotlinx.coroutines.launch
import com.sound.to.haptics.ui.apple.AppleGroup
import com.sound.to.haptics.ui.apple.AppleLargeTitle
import com.sound.to.haptics.ui.apple.ApplePageHeader
import com.sound.to.haptics.ui.apple.AppleRow
import com.sound.to.haptics.ui.apple.AppleSliderRow
import com.sound.to.haptics.ui.apple.AppleToggleRow
import com.sound.to.haptics.ui.components.LocalBottomChromeInset

private enum class SettingsPage(val title: String) {
    ROOT("Settings"),
    APPEARANCE("Appearance"),
    HAPTICS("Haptics"),
    PLAYBACK("Playback"),
    STORAGE("Storage"),
}

@Composable
fun SettingsScreen(
    onClearHapticCache: () -> Unit,
    onClearLibrary: () -> Unit = {},
) {
    val settings by AppSettings.state.collectAsState()
    var page by rememberSaveable { mutableStateOf(SettingsPage.ROOT) }
    var showClearCacheDialog by remember { mutableStateOf(false) }
    var showClearLibraryDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var showDeleteModelDialog by remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val model by com.sound.to.haptics.haptics.stems.StemModel.state.collectAsState()
    androidx.compose.runtime.LaunchedEffect(Unit) { com.sound.to.haptics.haptics.stems.StemModel.refresh(context) }
    val back = { page = SettingsPage.ROOT }
    if (page != SettingsPage.ROOT) BackHandler(onBack = back)

    AdaptiveContentWidth(Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = page,
            transitionSpec = {
                val forward = targetState != SettingsPage.ROOT
                (slideInHorizontally(tween(320)) { if (forward) it else -it / 3 } + fadeIn(tween(200))) togetherWith
                    (slideOutHorizontally(tween(320)) { if (forward) -it / 3 else it } + fadeOut(tween(200)))
            },
            label = "settingsPage",
        ) { current ->
            when (current) {
                SettingsPage.ROOT -> SettingsColumn {
                    AppleLargeTitle("Settings")
                    AppleGroup {
                        AppleRow("Appearance", icon = Icons.Rounded.Contrast, value = settings.themeStyle.label, onClick = { page = SettingsPage.APPEARANCE })
                        AppleDivider()
                        AppleRow("Haptics", icon = Icons.Rounded.Vibration, value = settings.hapticEngine.label.substringBefore(" ("), onClick = { page = SettingsPage.HAPTICS })
                        AppleDivider()
                        AppleRow("Playback", icon = Icons.Rounded.PlayCircle, onClick = { page = SettingsPage.PLAYBACK })
                        AppleDivider()
                        AppleRow("Storage", icon = Icons.Rounded.Storage, onClick = { page = SettingsPage.STORAGE })
                    }
                    val updateScope = androidx.compose.runtime.rememberCoroutineScope()
                    val updateContext = androidx.compose.ui.platform.LocalContext.current
                    AppleGroup(header = "Updates", footer = "Checks GitHub for a newer release every time the app opens.") {
                        AppleToggleRow("Automatic Updates", settings.autoUpdates, AppSettings::setAutoUpdates)
                        AppleDivider(inset = 16.dp)
                        AppleRow("Check for Updates", onClick = { updateScope.launch { com.sound.to.haptics.update.AppUpdater.checkNow(updateContext) } })
                    }
                    AppleGroup {
                        AppleRow("Reset Settings", accent = true, onClick = { showResetDialog = true })
                    }
                    Spacer(Modifier.height(28.dp))
                    Text(
                        "Sound To Haptics ${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                SettingsPage.APPEARANCE -> SettingsColumn {
                    ApplePageHeader("Appearance", "Settings", back)
                    AppleGroup(header = "Appearance") {
                        ThemeMode.entries.forEachIndexed { i, mode ->
                            if (i > 0) AppleDivider(inset = 16.dp)
                            AppleCheckRow(mode.label, settings.themeMode == mode, onClick = { AppSettings.setThemeMode(mode) })
                        }
                    }
                    AppleGroup(header = "Glass") {
                        com.sound.to.haptics.ui.GlassTintSetting()
                    }
                    AppleGroup(header = "Theme Style", footer = settings.themeStyle.description) {
                        ThemeStyle.entries.forEachIndexed { i, style ->
                            if (i > 0) AppleDivider(inset = 16.dp)
                            AppleCheckRow(style.label, settings.themeStyle == style, onClick = { AppSettings.setThemeStyle(style) })
                        }
                    }
                }

                SettingsPage.HAPTICS -> SettingsColumn {
                    ApplePageHeader("Haptics", "Settings", back)
                    AppleGroup(header = "Feel") {
                        AppleSliderRow("Strength", "${(settings.hapticStrength * 100).toInt()}%", settings.hapticStrength, AppSettings::setHapticStrength, icon = Icons.Rounded.Vibration)
                        AppleDivider()
                        AppleSliderRow("Bass", "${(settings.bassEmphasis * 100).toInt()}%", settings.bassEmphasis, AppSettings::setBassEmphasis, icon = Icons.Rounded.GraphicEq)
                        AppleDivider()
                        AppleSliderRow("Density", "${(settings.hapticDensity * 100).toInt()}%", settings.hapticDensity, AppSettings::setHapticDensity, icon = Icons.Rounded.Waves)
                    }
                    val modelReady = model is com.sound.to.haptics.haptics.stems.StemModel.State.Ready
                    AppleGroup(
                        header = "Engine",
                        footer = if (modelReady) settings.hapticEngine.description else "Transient needs the AI model. Download it below.",
                    ) {
                        HapticEngine.entries.forEachIndexed { i, engine ->
                            if (i > 0) AppleDivider(inset = 16.dp)
                            AppleCheckRow(
                                engine.label,
                                settings.hapticEngine == engine,
                                onClick = { AppSettings.setHapticEngine(engine) },
                                enabled = engine != HapticEngine.TRANSIENT || modelReady,
                            )
                        }
                    }
                    AiModelGroup(model, onDelete = { showDeleteModelDialog = true })
                }

                SettingsPage.PLAYBACK -> SettingsColumn {
                    ApplePageHeader("Playback", "Settings", back)
                    AppleGroup {
                        AppleToggleRow("Keep Screen On While Playing", settings.keepScreenOnWhilePlaying, AppSettings::setKeepScreenOnWhilePlaying)
                    }
                    AppleGroup(footer = "Shorter animations across the app.") {
                        AppleToggleRow("Reduce Motion", settings.reduceMotion, AppSettings::setReduceMotion)
                    }
                }

                SettingsPage.STORAGE -> SettingsColumn {
                    ApplePageHeader("Storage", "Settings", back)
                    AppleGroup(header = "Confirmations") {
                        AppleToggleRow("Before Clearing Cache", settings.confirmBeforeClearingCache, AppSettings::setConfirmBeforeClearingCache)
                        AppleDivider(inset = 16.dp)
                        AppleToggleRow("Before Clearing Library", settings.confirmBeforeClearingLibrary, AppSettings::setConfirmBeforeClearingLibrary)
                    }
                    AppleGroup(footer = "Cached haptic tracks are rebuilt the next time a BitChord song plays.") {
                        AppleRow("Clear Cached Haptic Files", destructive = true, onClick = {
                            if (settings.confirmBeforeClearingCache) showClearCacheDialog = true else onClearHapticCache()
                        })
                    }
                    AppleGroup(footer = "Removes every converted song and its haptic track from this device.") {
                        AppleRow("Clear Offline Library", destructive = true, onClick = {
                            if (settings.confirmBeforeClearingLibrary) showClearLibraryDialog = true else onClearLibrary()
                        })
                    }
                }
            }
        }
    }

    if (showClearCacheDialog) {
        AppleAlert(
            title = "Clear Cached Haptics?",
            message = "Cached haptic files for BitChord tracks will be deleted. They're rebuilt the next time you play those songs.",
            confirmLabel = "Clear",
            destructive = true,
            onConfirm = { onClearHapticCache(); showClearCacheDialog = false },
            onDismiss = { showClearCacheDialog = false },
        )
    }
    if (showClearLibraryDialog) {
        AppleAlert(
            title = "Clear Offline Library?",
            message = "Every converted song and its beat analysis will be removed from this device.",
            confirmLabel = "Delete",
            destructive = true,
            onConfirm = { onClearLibrary(); showClearLibraryDialog = false },
            onDismiss = { showClearLibraryDialog = false },
        )
    }
    if (showDeleteModelDialog) {
        AppleAlert(
            title = "Delete the AI Model?",
            message = "Transient haptics need it, so the engine switches back to Continuous. Transient tracks you've built stay on this device; you can download the model again any time.",
            confirmLabel = "Delete",
            destructive = true,
            onConfirm = { com.sound.to.haptics.haptics.stems.StemModel.delete(context); showDeleteModelDialog = false },
            onDismiss = { showDeleteModelDialog = false },
        )
    }
    if (showResetDialog) {
        AppleAlert(
            title = "Reset Settings?",
            message = "Appearance, background and motion go back to their defaults. Cached haptic files are kept.",
            confirmLabel = "Reset",
            onConfirm = { AppSettings.resetToDefaults(); showResetDialog = false },
            onDismiss = { showResetDialog = false },
        )
    }
}

@Composable
private fun SettingsColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = LocalBottomChromeInset.current + 24.dp),
        content = content,
    )
}

@Composable
private fun AiModelGroup(model: com.sound.to.haptics.haptics.stems.StemModel.State, onDelete: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val size = "${com.sound.to.haptics.haptics.stems.StemModel.SIZE_BYTES / 1_000_000} MB"
    val footer = when (model) {
        is com.sound.to.haptics.haptics.stems.StemModel.State.Failed -> "The download failed: ${model.message}. Try again."
        com.sound.to.haptics.haptics.stems.StemModel.State.Unsupported -> "This phone doesn't have enough memory to run the AI model, go back to Continuous mode or close some backround apps."
        else -> "Spleeter (Made by Deezer) finds each song's drums and bass on the selected song using stem splitting algorithms, then runs locally on this phone, so Transient can feel them apart."
    }
    AppleGroup(header = "AI Model", footer = footer) {
        when (model) {
            com.sound.to.haptics.haptics.stems.StemModel.State.Ready -> {
                AppleRow("Spleeter 4-Stem", icon = androidx.compose.material.icons.Icons.Rounded.AutoAwesome, value = "Installed · $size")
                AppleDivider()
                AppleRow("Delete AI Model", destructive = true, onClick = onDelete)
            }
            is com.sound.to.haptics.haptics.stems.StemModel.State.Downloading -> {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
                    androidx.compose.foundation.layout.Row {
                        Text("Downloading…", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.weight(1f))
                        Text("${(model.progress * 100).toInt()}%", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(10.dp))
                    androidx.compose.foundation.layout.Box(
                        Modifier.fillMaxWidth().height(6.dp)
                            .then(Modifier.background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.15f), androidx.compose.foundation.shape.CircleShape)),
                    ) {
                        androidx.compose.foundation.layout.Box(
                            Modifier.fillMaxWidth(model.progress.coerceIn(0f, 1f)).height(6.dp)
                                .background(com.sound.to.haptics.ui.theme.GlassAccentRed, androidx.compose.foundation.shape.CircleShape),
                        )
                    }
                }
            }
            com.sound.to.haptics.haptics.stems.StemModel.State.Unsupported ->
                AppleRow("Spleeter 4-Stem", icon = androidx.compose.material.icons.Icons.Rounded.AutoAwesome, value = "Not supported", enabled = false)
            else -> AppleRow(
                "Download AI Model",
                icon = androidx.compose.material.icons.Icons.Rounded.AutoAwesome,
                subtitle = size,
                accent = true,
                onClick = { com.sound.to.haptics.haptics.stems.StemModel.startDownload(context) },
            )
        }
    }
}
