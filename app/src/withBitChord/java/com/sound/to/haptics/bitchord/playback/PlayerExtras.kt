package com.sound.to.haptics.bitchord.playback

import android.content.Context
import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.roundToInt

object SleepTimer {
    val deadline = MutableStateFlow<Long?>(null)
    val minutes = MutableStateFlow<Int?>(null)
    val afterTrack = MutableStateFlow(false)

    val PRESETS = listOf(15, 30, 45, 60)
    const val STEP_MINUTES = 5
    const val MAX_MINUTES = 720

    fun minutesAt(fraction: Float): Int {
        val raw = STEP_MINUTES + fraction.coerceIn(0f, 1f) * (MAX_MINUTES - STEP_MINUTES)
        return (raw / STEP_MINUTES).roundToInt() * STEP_MINUTES
    }

    fun fractionOf(minutes: Int): Float = (minutes - STEP_MINUTES).toFloat() / (MAX_MINUTES - STEP_MINUTES)

    fun start(minutes: Int) {
        afterTrack.value = false
        this.minutes.value = minutes
        deadline.value = SystemClock.elapsedRealtime() + minutes * 60_000L
    }

    fun startAfterTrack() {
        minutes.value = null
        deadline.value = null
        afterTrack.value = true
    }

    fun cancel() {
        minutes.value = null
        deadline.value = null
        afterTrack.value = false
    }

    fun remainingMs(): Long? = deadline.value?.let { (it - SystemClock.elapsedRealtime()).coerceAtLeast(0L) }
}

object RepeatModes {
    const val OFF = 0
    const val ALL = 1
    const val ONE = 2
}

object PlayerPrefs {
    const val MIN_LYRICS_OFFSET_MS = -5_000
    const val MAX_LYRICS_OFFSET_MS = 5_000

    private val _lyricsOffsetMs = MutableStateFlow(0)
    val lyricsOffsetMs: StateFlow<Int> = _lyricsOffsetMs
    private val _autoplay = MutableStateFlow(true)
    val autoplay: StateFlow<Boolean> = _autoplay

    private var prefs: android.content.SharedPreferences? = null

    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences("bitchord_player", Context.MODE_PRIVATE)
        prefs = p
        _lyricsOffsetMs.value = p.getInt("lyrics_offset_ms", 0)
        _autoplay.value = p.getBoolean("autoplay", true)
    }

    fun setLyricsOffsetMs(ms: Int) {
        val v = ms.coerceIn(MIN_LYRICS_OFFSET_MS, MAX_LYRICS_OFFSET_MS)
        _lyricsOffsetMs.value = v
        prefs?.edit()?.putInt("lyrics_offset_ms", v)?.apply()
    }

    fun setAutoplay(on: Boolean) {
        _autoplay.value = on
        prefs?.edit()?.putBoolean("autoplay", on)?.apply()
    }
}
