package com.sound.to.haptics.haptics.timeline

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Process
import android.os.SystemClock
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.sound.to.haptics.R
import com.sound.to.haptics.settings.AppSettings
import java.util.concurrent.locks.LockSupport
import kotlin.math.roundToInt

class PlayerClock(private val player: MediaPlayer) {
    private var anchorUs = 0L
    private var anchorNs = 0L
    private var rate = 0f
    private var readNs = Long.MIN_VALUE

    @Synchronized
    fun positionMs(): Long? {
        val now = System.nanoTime()
        if (readNs == Long.MIN_VALUE || now - readNs > REFRESH_NS) {
            readNs = now
            rate = 0f
            if (!runCatching { player.isPlaying }.getOrDefault(false)) return null
            val ts = runCatching { player.timestamp }.getOrNull()
            if (ts != null && ts.mediaClockRate > 0f) {
                anchorUs = ts.anchorMediaTimeUs
                anchorNs = ts.anchorSystemNanoTime
                rate = ts.mediaClockRate
            } else {
                anchorUs = (runCatching { player.currentPosition }.getOrNull() ?: return null) * 1000L
                anchorNs = now
                rate = 1f
            }
        }
        if (rate == 0f) return null
        return (anchorUs + ((now - anchorNs) / 1000 * rate).toLong()) / 1000
    }

    private companion object {
        const val REFRESH_NS = 20_000_000L
    }
}

class TimelinePlayer(context: Context) {
    private enum class Tier { PRIMITIVE, WAVEFORM, BASIC, NONE }

    private val app = context.applicationContext
    private val vibrator: Vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (app.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        app.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    }

    private val amplitudes: Boolean by lazy { runCatching { vibrator.hasAmplitudeControl() }.getOrDefault(false) }

    private val clickPrimitive: Boolean by lazy {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && runCatching {
            vibrator.arePrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_CLICK)[0] &&
                vibrator.getPrimitiveDurations(VibrationEffect.Composition.PRIMITIVE_CLICK)[0] in 1..MAX_CLICK_MS
        }.getOrDefault(false)
    }

    private val thud: Boolean by lazy {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && runCatching {
            vibrator.arePrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_THUD)[0]
        }.getOrDefault(false)
    }

    private val tier: Tier by lazy {
        when {
            !vibrator.hasVibrator() -> Tier.NONE
            clickPrimitive -> Tier.PRIMITIVE
            amplitudes -> Tier.WAVEFORM
            else -> Tier.BASIC
        }
    }

    private val crisp: Boolean by lazy {
        runCatching {
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !vibrator.resonantFrequency.isNaN()) ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                    (vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_CLICK) ||
                        vibrator.areAllEffectsSupported(VibrationEffect.EFFECT_CLICK) == Vibrator.VIBRATION_EFFECT_SUPPORT_YES))
        }.getOrDefault(false)
    }

    private var worker: Thread? = null

    fun start(beats: List<Int>, clock: PlayerClock) {
        stop()
        if (tier == Tier.NONE) return
        taken = true
        HapticsForeground.hold(app)
        worker = Thread({ run(beats, clock) }, "timeline-haptics").also { it.start() }
    }

    fun stop() {
        val running = worker ?: return
        worker = null
        running.interrupt()
        runCatching { running.join(STOP_WAIT_MS) }
        runCatching { vibrator.cancel() }
        HapticsForeground.release(app)
        taken = false
    }

    private val attributes: Any = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        VibrationAttributes.createForUsage(VibrationAttributes.USAGE_MEDIA)
    } else {
        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
    }

    private fun play(effect: VibrationEffect) {
        if (Thread.currentThread().isInterrupted) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            vibrator.vibrate(effect, attributes as VibrationAttributes)
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(effect, attributes as AudioAttributes)
        }
    }

    private fun beat(level: Float): VibrationEffect = when {
        tier == Tier.PRIMITIVE && thud -> VibrationEffect.startComposition()
            .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, level)
            .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, level)
            .compose()
        tier == Tier.PRIMITIVE -> VibrationEffect.startComposition().addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, level).compose()
        tier == Tier.WAVEFORM -> VibrationEffect.createOneShot(PULSE_MS, (level * 255).roundToInt().coerceIn(1, 255))
        else -> VibrationEffect.createOneShot(if (crisp) BASIC_CLICK_MS else COARSE_CLICK_MS, VibrationEffect.DEFAULT_AMPLITUDE)
    }

    private fun run(beats: List<Int>, clock: PlayerClock) {
        runCatching { Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO) }
        var cursor = 0
        var last = Long.MIN_VALUE
        var settleUntil = 0L
        try {
            while (!Thread.currentThread().isInterrupted) {
                val pos = clock.positionMs()
                if (pos == null) {
                    if (last != Long.MIN_VALUE) runCatching { vibrator.cancel() }
                    last = Long.MIN_VALUE
                    park(15)
                    continue
                }
                val s = AppSettings.state.value
                val now = pos - s.hapticOffsetMs + LEAD_MS
                if (last == Long.MIN_VALUE || now < last - 40 || now > last + 300) {
                    settleUntil = SystemClock.uptimeMillis() + SETTLE_MS
                    cursor = beats.count { it < now }
                }
                last = now
                while (cursor < beats.size && beats[cursor] < now - LATE_MS) cursor++
                val wait = beats.getOrNull(cursor)?.let { it - now } ?: Long.MAX_VALUE
                if (wait <= 1) {
                    if (s.hapticStrength >= MIN_LEVEL && SystemClock.uptimeMillis() >= settleUntil) runCatching { play(beat(s.hapticStrength)) }
                    cursor++
                    continue
                }
                park(minOf(wait - 1, 15L).coerceAtLeast(0L))
            }
        } finally {
            runCatching { vibrator.cancel() }
        }
    }

    private fun park(ms: Long) {
        if (ms > 0) LockSupport.parkNanos(ms * 1_000_000L)
    }

    companion object {
        private const val LEAD_MS = 15L
        private const val LATE_MS = 30L
        private const val SETTLE_MS = 250L
        private const val STOP_WAIT_MS = 100L
        private const val MIN_LEVEL = 0.06f
        private const val MAX_CLICK_MS = 40
        private const val PULSE_MS = 18L
        private const val BASIC_CLICK_MS = 20L
        private const val COARSE_CLICK_MS = 35L

        @Volatile
        var taken = false
            private set
    }
}

object HapticsForeground {
    private val handler = Handler(Looper.getMainLooper())
    private var running = false
    private var stopper: Runnable? = null

    fun hold(context: Context) = handler.post {
        stopper?.let(handler::removeCallbacks)
        stopper = null
        if (!running) {
            running = runCatching { ContextCompat.startForegroundService(context, Intent(context, TimelineHapticsService::class.java)) }.isSuccess
        }
    }

    fun release(context: Context) = handler.post {
        stopper?.let(handler::removeCallbacks)
        stopper = Runnable {
            running = false
            context.stopService(Intent(context, TimelineHapticsService::class.java))
        }.also { handler.postDelayed(it, 15_000L) }
    }
}

class TimelineHapticsService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val channelId = "timeline_haptics"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            if (manager.getNotificationChannel(channelId) == null) {
                manager.createNotificationChannel(NotificationChannel(channelId, "Haptics", NotificationManager.IMPORTANCE_LOW))
            }
        }
        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("Haptics are on")
            .setContentText("Keeps vibration in sync while the screen is off.")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setOngoing(true)
            .setSilent(true)
            .build()
        val started = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        }.isSuccess
        if (!started) stopSelf()
        return START_NOT_STICKY
    }

    private companion object {
        const val NOTIFICATION_ID = 4711
    }
}
