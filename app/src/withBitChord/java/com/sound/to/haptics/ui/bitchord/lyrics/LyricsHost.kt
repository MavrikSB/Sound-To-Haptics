package com.sound.to.haptics.ui.bitchord.lyrics

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.sound.to.haptics.bitchord.playback.PlayerPrefs
import com.sound.to.haptics.settings.AppSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

internal object PlayerSettings {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private fun <T> setting(pick: (com.sound.to.haptics.settings.AppSettingsState) -> T): StateFlow<T> =
        AppSettings.state.map(pick).stateIn(scope, SharingStarted.Eagerly, pick(AppSettings.state.value))

    val reduceAnimation: StateFlow<Boolean> = setting { it.reduceMotion }
    val reduceDynamicBlur: StateFlow<Boolean> = setting { it.reduceDynamicBlur }
    val lyricsBlur: StateFlow<Boolean> = setting { it.lyricsBlur }
    val lyricsOffsetMs: StateFlow<Int> = PlayerPrefs.lyricsOffsetMs.map { -it }.stateIn(scope, SharingStarted.Eagerly, -PlayerPrefs.lyricsOffsetMs.value)
}

internal enum class Haptic { Select, Tap, ToggleOn }

internal class Haptics(private val view: View) {
    fun play(kind: Haptic) {
        view.performHapticFeedback(if (kind == Haptic.Select) HapticFeedbackConstants.CLOCK_TICK else HapticFeedbackConstants.CONTEXT_CLICK)
    }
}

@Composable
internal fun rememberHaptics(): Haptics {
    val view = LocalView.current
    return remember(view) { Haptics(view) }
}

@Composable
internal fun rememberIsForeground(): Boolean {
    val owner = LocalContext.current as? androidx.lifecycle.LifecycleOwner ?: return true
    var resumed by remember(owner) { mutableStateOf(owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, _ -> resumed = owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED) }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    return resumed
}
