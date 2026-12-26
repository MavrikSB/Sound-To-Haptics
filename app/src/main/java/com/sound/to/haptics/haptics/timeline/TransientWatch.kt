package com.sound.to.haptics.haptics.timeline

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.os.Build
import android.os.Handler
import android.os.Looper
import com.sound.to.haptics.haptics.HapticGuard
import com.sound.to.haptics.settings.AppSettings
import com.sound.to.haptics.settings.HapticEngine
import com.sound.to.haptics.settings.PlaybackActivity

object TransientWatch {
    private const val SETTLE_MS = 450L
    private val handler = Handler(Looper.getMainLooper())
    private val revive = Runnable {
        if (AppSettings.state.value.hapticEngine == HapticEngine.TRANSIENT) HapticGuard.onAppRefocused(PlaybackActivity.isPlaying.value)
    }
    private var installed = false
    private var ringing = false

    fun interrupted() {
        handler.removeCallbacks(revive)
        handler.postDelayed(revive, SETTLE_MS)
    }

    internal fun vibratesPhone(usage: Int): Boolean = usage == AudioAttributes.USAGE_NOTIFICATION ||
        usage == AudioAttributes.USAGE_NOTIFICATION_RINGTONE ||
        usage == AudioAttributes.USAGE_NOTIFICATION_EVENT ||
        usage == AudioAttributes.USAGE_ALARM

    fun install(context: Context) {
        if (installed) return
        installed = true
        context.registerReceiver(
            object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) = interrupted()
            },
            IntentFilter(Intent.ACTION_USER_PRESENT),
        )
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        context.getSystemService(AudioManager::class.java)?.registerAudioPlaybackCallback(
            object : AudioManager.AudioPlaybackCallback() {
                override fun onPlaybackConfigChanged(configs: MutableList<AudioPlaybackConfiguration>) {
                    val now = configs.any { vibratesPhone(it.audioAttributes.usage) }
                    if (ringing && !now) interrupted()
                    ringing = now
                }
            },
            handler,
        )
    }
}
