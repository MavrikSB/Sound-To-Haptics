package com.sound.to.haptics.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.sound.to.haptics.settings.AppSettings
import com.sound.to.haptics.settings.AppSettingsState
import com.sound.to.haptics.ui.apple.AppleSegmented
import com.sound.to.haptics.ui.icons.SfIcons
import com.sound.to.haptics.ui.lockscreen.LockScreenAccess

internal fun SettingsGroupScope.lockScreenRows(settings: AppSettingsState) {
    val on = settings.lockScreenPlayer
    row("Lock screen player", "lock screen", "lockscreen", "keyguard", "player") { LockScreenPlayerRow(on) }
    row("Show while paused", "paused", "lock screen") {
        SettingsSwitchRow(SfIcons.PlayCircle, "Show while paused", settings.lockScreenWhenPaused, AppSettings::setLockScreenWhenPaused, "Also appears when a song is paused, not only while music plays", on)
    }
    row("Clock", "clock", "time", "lock screen") {
        Column {
            SettingsRow(icon = SfIcons.Clock, title = "Clock", subtitle = "A compact line beside the date, or the large clock above the artwork", enabled = on)
            AppleSegmented(
                options = listOf("Large", "Compact"),
                selectedIndex = if (settings.lockScreenLargeClock) 0 else 1,
                onSelect = { if (on) AppSettings.setLockScreenLargeClock(it == 0) },
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
            )
        }
    }
    row("Animated artwork", "animated", "video", "lock screen") {
        SettingsSwitchRow(SfIcons.Animation, "Animated artwork", settings.lockScreenAnimatedArtwork, AppSettings::setLockScreenAnimatedArtwork, "Plays motion covers on the lock screen", on)
    }
    row("Tall artwork", "artwork", "portrait", "cover", "lock screen") {
        SettingsSwitchRow(SfIcons.Fullscreen, "Tall artwork", settings.lockScreenTallArtwork, AppSettings::setLockScreenTallArtwork, "Crops still covers to a tall 3:4 frame instead of a square", on)
    }
    row("Flashlight and app buttons", "flashlight", "torch", "camera", "lock screen") {
        SettingsSwitchRow(SfIcons.SmartButton, "Flashlight and app buttons", settings.lockScreenQuickActions, AppSettings::setLockScreenQuickActions, "The two round buttons under the player: the flashlight, and one that unlocks into the app", on)
    }
    row("Keep screen awake", "awake", "screen on", "timeout", "lock screen") {
        SettingsSwitchRow(SfIcons.Brightness, "Keep screen awake", settings.lockScreenKeepAwake, AppSettings::setLockScreenKeepAwake, "Stops the screen timing out while the player shows. Uses more battery", on)
    }
}

@Composable
private fun LockScreenPlayerRow(on: Boolean) {
    val context = LocalContext.current
    var access by remember { mutableStateOf(LockScreenAccess.granted(context)) }
    var enableOnReturn by rememberSaveable { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        access = LockScreenAccess.granted(context)
        if (enableOnReturn) {
            enableOnReturn = false
            if (access) AppSettings.setLockScreenPlayer(true)
        }
    }
    Column {
        SettingsSwitchRow(
            icon = SfIcons.Lock,
            title = "Lock screen player",
            checked = on,
            onCheckedChange = { wanted ->
                if (!wanted || access) {
                    AppSettings.setLockScreenPlayer(wanted)
                } else {
                    enableOnReturn = true
                    LockScreenAccess.openNextMissing(context)
                }
            },
            subtitle = "Shows the song full screen over the lock screen while music plays. Swipe up to unlock",
        )
        if (on && !access) {
            SettingsRow(
                title = "Allow access",
                subtitle = "Needs \"Display over other apps\" to appear when the screen turns off",
                onClick = { LockScreenAccess.openNextMissing(context) },
            )
        }
    }
}
