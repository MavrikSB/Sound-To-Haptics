package com.sound.to.haptics.ui.lockscreen

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.util.Log
import androidx.core.content.ContextCompat
import com.sound.to.haptics.bitchord.BitChordViewModel
import com.sound.to.haptics.settings.AppSettings

internal object LockScreenController {
    @Volatile
    var player: BitChordViewModel? = null

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val playing = player?.lockScreenPlaying == true
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> onScreenOff(context, playing)
                Intent.ACTION_SCREEN_ON -> onScreenOn(context, playing)
                Intent.ACTION_USER_PRESENT -> onUserPresent()
            }
        }
    }

    fun attach(context: Context, model: BitChordViewModel) {
        player = model
        val filter = IntentFilter(Intent.ACTION_SCREEN_OFF).apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    fun detach(context: Context, model: BitChordViewModel) {
        if (player !== model) return
        player = null
        runCatching { context.unregisterReceiver(receiver) }
    }

    @Volatile
    var isVisible: Boolean = false

    @Volatile
    var dismissedWhileLocked: Boolean = false

    @Volatile
    var lyricsOpen: Boolean = false

    private fun wanted(context: Context): Boolean =
        AppSettings.state.value.lockScreenPlayer && LockScreenAccess.granted(context)

    fun onScreenOff(context: Context, playing: Boolean) {
        dismissedWhileLocked = false
        if (!playing || !wanted(context)) return
        launch(context)
    }

    fun onScreenOn(context: Context, playing: Boolean) {
        if (!playing || dismissedWhileLocked || isVisible || !wanted(context)) return
        val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        if (keyguard?.isKeyguardLocked != true) return
        launch(context)
    }

    fun onUserPresent() {
        dismissedWhileLocked = false
    }

    private fun launch(context: Context) {
        runCatching {
            context.startActivity(
                Intent(context, LockScreenActivity::class.java).addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_NO_ANIMATION or
                        Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP,
                ),
            )
        }.onFailure { Log.d(TAG, "Lock screen player start refused", it) }
    }

    private const val TAG = "LockScreenPlayer"
}
