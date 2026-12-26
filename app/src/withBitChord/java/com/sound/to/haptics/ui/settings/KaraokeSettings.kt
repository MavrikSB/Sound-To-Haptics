package com.sound.to.haptics.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.sound.to.haptics.haptics.karaoke.Karaoke
import com.sound.to.haptics.haptics.karaoke.KaraokeDevice
import com.sound.to.haptics.ui.apple.AppleAlert
import com.sound.to.haptics.ui.apple.AppleSwitch
import com.sound.to.haptics.ui.icons.SfIcons
import com.sound.to.haptics.settings.AppSettings

@Composable
internal fun KaraokeSettingRow() {
    val context = LocalContext.current
    remember { Karaoke.install(context) }
    val settings by AppSettings.state.collectAsState()
    val unsupported by Karaoke.unsupported.collectAsState()
    val vocalsOnly by KaraokeDevice.vocalsOnly.collectAsState()
    val shortfalls by KaraokeDevice.shortfalls.collectAsState()
    var asking by rememberSaveable { mutableStateOf(false) }
    val setKaraoke = { on: Boolean -> if (on) asking = true else Karaoke.setFeature(false) }
    SettingsRow(
        icon = SfIcons.Artist,
        title = "Karaoke",
        badge = "Beta",
        subtitle = when {
            unsupported -> "This phone isn\u2019t fast enough to run Karaoke"
            vocalsOnly -> (listOf("A mic in the lyrics turns the vocals up or down. Drums, bass and instruments need a faster phone") + shortfalls.map { "\u2022 " + it.text }).joinToString("\n")
            else -> "A mic in the lyrics turns the vocals, drums, bass and instruments up or down"
        },
        trailing = { AppleSwitch(settings.karaokeFeature, setKaraoke) },
        onClick = { setKaraoke(!settings.karaokeFeature) },
    )
    if (asking) {
        AppleAlert(
            title = "Turn on Karaoke?",
            message = "Automix stops while Karaoke is on. Karaoke separates each song on your phone as it plays, so your phone may get hot, and it may not work on mid-range or budget phones.",
            confirmLabel = "Turn on",
            onConfirm = {
                asking = false
                Karaoke.setFeature(true)
            },
            onDismiss = { asking = false },
        )
    }
}

private val KaraokeDevice.Shortfall.text: String
    get() = when (this) {
        KaraokeDevice.Shortfall.LowRamDevice -> "Android marks this phone as low on memory"
        is KaraokeDevice.Shortfall.Memory -> "Memory: ${"%.1f".format(bytes / 1e9)} GB (needs ${KaraokeDevice.REQUIRED_MEMORY_GB} GB)"
        is KaraokeDevice.Shortfall.Cores -> "CPU cores: $count (needs ${KaraokeDevice.REQUIRED_CORES})"
        KaraokeDevice.Shortfall.Not64Bit -> "32-bit only (needs 64-bit)"
        is KaraokeDevice.Shortfall.TooSlow -> speed?.let {
            "Speed: ${"%.2f".format(it)}\u00d7 playback on $threads threads (needs ${"%.1f".format(KaraokeDevice.REQUIRED_SPEED)}\u00d7)"
        } ?: "Too slow to keep up with playback"
    }
