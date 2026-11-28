package com.sound.to.haptics.haptics

import android.os.SystemClock
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

object HapticGuard {
    private const val MIN_GAP_MS = 1_500L
    private val _rekicks = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val rekicks: SharedFlow<Unit> = _rekicks.asSharedFlow()
    private var lastRequest = 0L

    fun shouldRekick(playing: Boolean, sinceLastMs: Long): Boolean = playing && sinceLastMs >= MIN_GAP_MS

    fun onAppRefocused(playing: Boolean) {
        val now = SystemClock.uptimeMillis()
        if (!shouldRekick(playing, now - lastRequest)) return
        lastRequest = now
        _rekicks.tryEmit(Unit)
    }
}
