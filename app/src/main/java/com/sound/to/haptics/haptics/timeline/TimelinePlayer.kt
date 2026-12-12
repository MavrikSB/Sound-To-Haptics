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
import com.sound.to.haptics.haptics.timeline.HapticTimeline.Kind
import com.sound.to.haptics.settings.AppSettings
import com.sound.to.haptics.settings.AppSettingsState
import com.sound.to.haptics.settings.HapticsMode
import java.util.concurrent.locks.LockSupport
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.roundToInt

fun interface MediaClock {
    fun positionMs(): Long?
}

class PlayerClock(private val player: MediaPlayer) : MediaClock {
    private var anchorUs = 0L
    private var anchorNs = 0L
    private var rate = 0f
    private var readNs = Long.MIN_VALUE

    @Synchronized
    override fun positionMs(): Long? {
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

    @Volatile
    var muted = false

    private var worker: Thread? = null

    fun start(timeline: HapticTimeline, clock: MediaClock) {
        stop()
        if (tier == Tier.NONE) return
        HapticsForeground.hold(app)
        worker = Thread({ Runner(timeline, clock).run() }, "timeline-haptics").also { it.start() }
    }

    fun stop() {
        val running = worker ?: return
        worker = null
        running.interrupt()
        runCatching { running.join(STOP_WAIT_MS) }
        runCatching { vibrator.cancel() }
        HapticsForeground.release(app)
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

    private fun effectFor(c: Cue, level: Float): VibrationEffect? = when {
        c.shape != null && amplitudes -> {
            val amps = IntArray(c.shape.size) { (c.shape[it] * level * 255).roundToInt().coerceIn(0, 255) }
            if (amps.all { it == 0 }) null else VibrationEffect.createWaveform(LongArray(amps.size) { RUMBLE_STEP_MS.toLong() }, amps, -1)
        }
        c.shape != null -> VibrationEffect.createOneShot(minOf(c.shape.size * RUMBLE_STEP_MS, BASIC_RUMBLE_MS).toLong(), VibrationEffect.DEFAULT_AMPLITUDE)
        tier == Tier.PRIMITIVE && c.kind == Kind.KICK && thud -> VibrationEffect.startComposition()
            .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, level)
            .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, level)
            .compose()
        tier == Tier.PRIMITIVE -> VibrationEffect.startComposition().addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, level).compose()
        tier == Tier.WAVEFORM -> VibrationEffect.createOneShot(if (c.kind == Kind.KICK) KICK_PULSE_MS else PULSE_MS, (level * 255).roundToInt().coerceIn(1, 255))
        else -> VibrationEffect.createOneShot(if (crisp) BASIC_CLICK_MS else COARSE_CLICK_MS, VibrationEffect.DEFAULT_AMPLITUDE)
    }

    private inner class Runner(timeline: HapticTimeline, private val clock: MediaClock) {
        private val source = if (tier == Tier.BASIC) sparse(timeline.events) else timeline.events
        private val full = cues(source, vocalsOnly = false)
        private val vocals = cues(source, vocalsOnly = true)

        private fun eventsFor(s: AppSettingsState) = if (s.hapticsMode == HapticsMode.VOCALS) vocals else full

        private fun position(): Long? =
            if (muted || owner.let { it != null && it !== this@TimelinePlayer }) null else clock.positionMs()

        fun run() {
            runCatching { Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO) }
            var cursor = 0
            var last = Long.MIN_VALUE
            var settleUntil = 0L
            var events = full
            try {
                while (!Thread.currentThread().isInterrupted) {
                    val pos = position()
                    if (pos == null) {
                        if (last != Long.MIN_VALUE) runCatching { vibrator.cancel() }
                        last = Long.MIN_VALUE
                        park(15)
                        continue
                    }
                    val s = AppSettings.state.value
                    val now = pos - s.hapticOffsetMs + LEAD_MS
                    val wanted = eventsFor(s)
                    val jumped = last == Long.MIN_VALUE || now < last - 40 || now > last + 300
                    if (jumped) settleUntil = SystemClock.uptimeMillis() + SETTLE_MS
                    if (jumped || wanted !== events) cursor = lowerBound(wanted, now)
                    events = wanted
                    last = now
                    while (cursor < events.size && events[cursor].timeMs < now - LATE_MS) cursor++
                    val next = events.getOrNull(cursor)
                    val wait = next?.let { it.timeMs - now } ?: Long.MAX_VALUE
                    if (next != null && wait <= 1) {
                        val level = next.strength * s.hapticStrength.coerceIn(0f, 1f)
                        if (level >= MIN_LEVEL && SystemClock.uptimeMillis() >= settleUntil) {
                            runCatching { effectFor(next, level)?.let(::play) }
                        }
                        cursor++
                        continue
                    }
                    park(minOf(wait - 1, 15L).coerceAtLeast(0L))
                }
            } finally {
                runCatching { vibrator.cancel() }
            }
        }

        private fun lowerBound(events: List<Cue>, now: Long): Int {
            var lo = 0
            var hi = events.size
            while (lo < hi) {
                val mid = (lo + hi) ushr 1
                if (events[mid].timeMs < now) lo = mid + 1 else hi = mid
            }
            return lo
        }
    }

    private fun sparse(events: List<HapticTimeline.Event>): List<HapticTimeline.Event> {
        var last = Int.MIN_VALUE / 2
        return events.filter { e ->
            (e.kind == Kind.KICK || e.kind == Kind.SNARE || e.kind == Kind.VOCAL) && e.strength >= 0.6f && e.timeMs - last >= 150 && run { last = e.timeMs; true }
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
        private const val PULSE_MS = 14L
        private const val KICK_PULSE_MS = 18L
        private const val BASIC_CLICK_MS = 20L
        private const val COARSE_CLICK_MS = 35L
        private const val TAP_FLOOR = 0.6f
        private const val RUMBLE_STEP_MS = 10
        private const val RUMBLE_SCALE = 0.85f
        private const val PHRASE_GAP_MS = 700
        private const val PHRASE_TAIL_MS = 350
        private const val ATTACK_MS = 60
        private const val RESUME_ATTACK_MS = 30
        private const val RELEASE_MS = 60
        private const val MIN_RUMBLE_MS = 80
        private const val CLEAR_BEFORE_TAP_MS = 15
        private const val AFTER_KICK_MS = 140
        private const val AFTER_SNARE_MS = 60
        private const val BASIC_RUMBLE_MS = 120
        private const val DEEP_PERIOD_MS = 90f
        private const val HIGH_PERIOD_MS = 30f
        private const val DEEP_DEPTH = 0.45f
        private const val HIGH_DEPTH = 0.1f

        internal class Cue(val timeMs: Int, val kind: Kind, val strength: Float, val shape: FloatArray?)

        internal fun cues(events: List<HapticTimeline.Event>, vocalsOnly: Boolean): List<Cue> {
            val taps = if (vocalsOnly) emptyList() else events.filter { it.kind != Kind.VOCAL }.sortedBy { it.timeMs }
            val out = taps.mapTo(ArrayList()) { Cue(it.timeMs, it.kind, TAP_FLOOR + (1f - TAP_FLOOR) * it.strength.coerceIn(0f, 1f), null) }
            val voice = events.filter { it.kind == Kind.VOCAL }.sortedBy { it.timeMs }
            var i = 0
            while (i < voice.size) {
                var j = i
                while (j + 1 < voice.size && voice[j + 1].timeMs - voice[j].timeMs <= PHRASE_GAP_MS) j++
                val phrase = voice.subList(i, j + 1)
                val start = phrase.first().timeMs
                val end = phrase.last().timeMs + PHRASE_TAIL_MS
                val inside = taps.filter { it.timeMs in (start - AFTER_KICK_MS) until end }
                var from = start
                var first = true
                for (k in 0..inside.size) {
                    val tap = inside.getOrNull(k)
                    val to = if (tap == null) end else minOf(end, tap.timeMs - CLEAR_BEFORE_TAP_MS)
                    if (to - from >= MIN_RUMBLE_MS) out += Cue(from, Kind.VOCAL, 1f, rumble(phrase, from, to, end, if (first) ATTACK_MS else RESUME_ATTACK_MS))
                    if (to - from >= MIN_RUMBLE_MS) first = false
                    if (tap != null) from = maxOf(from, tap.timeMs + if (tap.kind == Kind.KICK) AFTER_KICK_MS else AFTER_SNARE_MS)
                }
                i = j + 1
            }
            return out.sortedBy { it.timeMs }
        }

        internal fun rumble(phrase: List<HapticTimeline.Event>, from: Int, to: Int, end: Int, attackMs: Int): FloatArray {
            val n = (to - from) / RUMBLE_STEP_MS
            val last = phrase.last().timeMs
            return FloatArray(n + 1) { step ->
                if (step == n) return@FloatArray 0f
                val t = from + step * RUMBLE_STEP_MS
                val k = phrase.indexOfLast { it.timeMs <= t }.coerceAtLeast(0)
                val a = phrase[k]
                val b = phrase.getOrNull(k + 1)
                val f = if (b == null) 0f else ((t - a.timeMs).toFloat() / (b.timeMs - a.timeMs)).coerceIn(0f, 1f)
                val level = a.strength + ((b?.strength ?: a.strength) - a.strength) * f
                val pitch = (a.sharpness + ((b?.sharpness ?: a.sharpness) - a.sharpness) * f).coerceIn(0f, 1f)
                val tail = if (t <= last) 1f else (1f - (t - last).toFloat() / (end - last)).coerceIn(0f, 1f)
                val period = DEEP_PERIOD_MS + (HIGH_PERIOD_MS - DEEP_PERIOD_MS) * pitch
                val depth = DEEP_DEPTH + (HIGH_DEPTH - DEEP_DEPTH) * pitch
                val wobble = 1f - depth * (0.5f + 0.5f * sin(2f * PI.toFloat() * (t - phrase.first().timeMs) / period))
                val attack = ((step + 1f) * RUMBLE_STEP_MS / attackMs).coerceAtMost(1f)
                val release = ((n - step).toFloat() * RUMBLE_STEP_MS / RELEASE_MS).coerceAtMost(1f)
                (RUMBLE_SCALE * level * tail * wobble * attack * release).coerceIn(0f, 1f)
            }
        }

        @Volatile
        private var owner: TimelinePlayer? = null

        fun exclusive(player: TimelinePlayer?) {
            owner = player
        }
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
                manager.createNotificationChannel(NotificationChannel(channelId, "Transient haptics", NotificationManager.IMPORTANCE_LOW))
            }
        }
        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("Transient haptics are on")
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
