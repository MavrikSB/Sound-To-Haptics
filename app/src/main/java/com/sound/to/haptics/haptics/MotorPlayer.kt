package com.sound.to.haptics.haptics

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.Process
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import com.sound.to.haptics.haptics.stems.TransientTrack
import com.sound.to.haptics.haptics.timeline.HapticsForeground
import com.sound.to.haptics.haptics.timeline.NativeTransient
import com.sound.to.haptics.haptics.timeline.TimelinePlayer
import com.sound.to.haptics.haptics.timeline.TimelineStore
import com.sound.to.haptics.settings.AppSettings
import com.sound.to.haptics.settings.AppSettingsState
import kotlinx.coroutines.runBlocking
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.locks.LockSupport
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sin

object MotorTrack {
    const val STEP_MS = 5
    private const val RATE = 2000
    private const val PER_STEP = RATE * STEP_MS / 1000
    private const val GUESS_HZ = 170f
    private const val GUESS_Q = 8f
    private const val TOP = 0.8f
    private const val LOUDEST = 4f
    private const val HEARD = 0.02f
    private const val FAINT = 0.05f

    fun fileFor(ogg: File) = File(ogg.parentFile, ogg.nameWithoutExtension + ".motor")

    fun settingsKey(transient: Boolean, s: AppSettingsState = AppSettings.state.value): List<Any> =
        if (transient) listOf(s.hapticsMode, s.hapticStrength, s.beatsLevel, s.vocalsLevel, s.transientMotorHz, s.motorQ) else listOf(s.motorHz, s.motorQ)

    suspend fun load(context: Context, ogg: File, transient: Boolean): ByteArray? {
        val s = AppSettings.state.value
        if (transient) {
            val score = runCatching { TimelineStore.fileFor(ogg).readBytes() }.getOrNull() ?: return null
            return NativeTransient.pulses(score, s.hapticsMode.ordinal, s.hapticStrength, s.beatsLevel, s.vocalsLevel, s.transientMotorHz, s.motorQ, STEP_MS)
        }
        val hz = s.motorHz.takeIf { it > 0f } ?: GUESS_HZ
        val saved = fileFor(ogg)
        if (saved.length() > 4 && saved.lastModified() >= ogg.lastModified()) {
            val held = runCatching { saved.readBytes() }.getOrNull()
            if (held != null && ByteBuffer.wrap(held).float == hz) return held.copyOfRange(4, held.size)
        }
        val pcm = File(context.cacheDir, "motor_${System.nanoTime()}.pcm")
        return try {
            val ok = TransientTrack.runFfmpeg("-y -i \"${ogg.absolutePath}\" -vn -af \"pan=mono|c0=FR\" -ar $RATE -f s16le \"${pcm.absolutePath}\"")
            if (!ok || pcm.length() < 2) return null
            val samples = ByteBuffer.wrap(pcm.readBytes()).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().let { b -> ShortArray(b.remaining()).also(b::get) }
            val levels = levelsOf(samples, hz, s.motorQ.takeIf { it > 0f } ?: GUESS_Q)
            runCatching { saved.writeBytes(ByteBuffer.allocate(4 + levels.size).putFloat(hz).put(levels).array()) }
            levels
        } finally {
            pcm.delete()
        }
    }

    internal fun levelsOf(samples: ShortArray, hz: Float, q: Float): ByteArray {
        val tau = q / (PI * hz)
        val follow = 1 - exp(-1 / (RATE * tau))
        val turn = 2 * PI * hz / RATE
        var re = 0.0
        var im = 0.0
        val motion = FloatArray(samples.size / PER_STEP) { step ->
            var sum = 0.0
            for (i in step * PER_STEP until (step + 1) * PER_STEP) {
                val x = 2.0 * samples[i] / Short.MAX_VALUE
                re += follow * (x * cos(turn * i) - re)
                im += follow * (x * sin(turn * i) - im)
                sum += hypot(re, im)
            }
            (sum / PER_STEP).toFloat()
        }
        val heard = motion.filter { it > HEARD }.sorted()
        val gain = if (heard.isEmpty()) 1f else (TOP / heard[(heard.size * 98 / 100).coerceAtMost(heard.lastIndex)]).coerceIn(1f, LOUDEST)
        val push = (tau * 1000 / STEP_MS).toFloat()
        return ByteArray(motion.size) { i ->
            val now = motion[i] * gain
            val before = if (i == 0) 0f else motion[i - 1] * gain
            val level = (now + push * (now - before)).coerceIn(0f, 1f)
            if (level < FAINT) 0 else (level * 255).roundToInt().toByte()
        }
    }
}

internal class SongClock {
    private var startMs = 0.0
    private var startAt = 0.0
    private var held = false
    private val errors = ArrayDeque<Double>()
    private var strays = 0

    var rate = 1f
        private set

    val steady: Boolean get() = errors.size >= SURE && errors.takeLast(SURE).let { it.max() - it.min() <= STEADY_MS }
    val settled: Boolean get() = steady && strays == 0 && errors.size >= KEEP

    fun forget() {
        held = false
        strays = 0
        errors.clear()
    }

    fun hear(positionMs: Double, atMs: Double, speed: Float): Boolean {
        if (!held || abs(speed - rate) > 0.0005f) {
            lock(positionMs, atMs, speed)
            return true
        }
        val error = positionMs - (startMs + (atMs - startAt) * rate)
        if (abs(error - middle()) > JUMP_MS) {
            if (++strays < STRAYS) return false
            lock(positionMs, atMs, speed)
            return true
        }
        strays = 0
        errors += error
        if (errors.size > KEEP) errors.removeFirst()
        return false
    }

    fun positionAt(atMs: Double): Double = startMs + (atMs - startAt) * rate + middle()

    private fun middle(): Double = if (errors.isEmpty()) 0.0 else errors.sorted()[errors.size / 2]

    private fun lock(positionMs: Double, atMs: Double, speed: Float) {
        forget()
        startMs = positionMs
        startAt = atMs
        rate = speed
        held = true
        errors += 0.0
    }

    private companion object {
        const val KEEP = 9
        const val SURE = 4
        const val STEADY_MS = 12.0
        const val JUMP_MS = 40.0
        const val STRAYS = 3
    }
}

internal class MotorChunk(val timings: LongArray, val amplitudes: IntArray, val nextMs: Double) {
    val silent: Boolean get() = amplitudes.all { it == 0 }

    companion object {
        private const val SEAM_FROM = 1500 / MotorTrack.STEP_MS
        private const val SEAM_TO = 2500 / MotorTrack.STEP_MS
        private const val TAIL = 500 / MotorTrack.STEP_MS
        private const val QUIET = 20 / MotorTrack.STEP_MS
        private const val HOLD_MS = 1_000L
        private const val CHANGE = 20
        private const val RISE = 50
        private const val SHORTEST = 3

        fun of(levels: ByteArray, fromMs: Double, rate: Float): MotorChunk {
            val step = MotorTrack.STEP_MS
            val from = Math.floorDiv(fromMs.toLong(), step.toLong()).toInt()
            fun at(k: Int) = levels.getOrElse(k) { 0 }.toInt() and 0xFF
            val seams = from + SEAM_FROM until from + SEAM_TO
            val seam = seams.firstOrNull { k -> (k until k + QUIET).all { at(it) == 0 } } ?: seams.minBy(::at)
            val end = seam + TAIL
            val timings = ArrayList<Long>()
            val amplitudes = ArrayList<Int>()
            var sent = 0L
            var k = from
            while (k < end) {
                val first = at(k)
                var next = k + 1
                var sum = first
                while (next < end) {
                    val v = at(next)
                    val same = abs(v - first) < CHANGE && (v == 0) == (first == 0)
                    if (!same && !(first > 0 && next - k < SHORTEST && v - first < RISE)) break
                    sum += v
                    next++
                }
                val until = ((next * step - fromMs) / rate).roundToLong()
                if (until > sent) {
                    timings += until - sent
                    amplitudes += (sum.toFloat() / (next - k)).roundToInt()
                    sent = until
                }
                k = next
            }
            timings += HOLD_MS
            amplitudes += 0
            return MotorChunk(timings.toLongArray(), amplitudes.toIntArray(), (seam * step - fromMs) / rate)
        }
    }
}

class MotorPlayer(context: Context) {
    private val app = context.applicationContext
    private val vibrator: Vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (app.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        app.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    }

    val available: Boolean by lazy { runCatching { vibrator.hasVibrator() && vibrator.hasAmplitudeControl() }.getOrDefault(false) }

    @Volatile
    var muted = false

    @Volatile
    private var ear: ((Long) -> Double?)? = null

    @Volatile
    private var restart = false

    @Volatile
    private var stale = false
    private var worker: Thread? = null
    private var followed: MediaPlayer? = null
    val active: Boolean get() = worker != null

    fun isFollowing(player: MediaPlayer?): Boolean = player != null && worker != null && followed === player

    fun follow(player: MediaPlayer, ogg: File, transient: Boolean) {
        if (isFollowing(player)) return
        stop()
        if (!available) return
        followed = player
        HapticsForeground.hold(app)
        worker = Thread({ runCatching { run(player, ogg, transient) }.onFailure { if (it !is InterruptedException) Log.w(TAG, "stopped", it) } }, "motor-haptics").also { it.start() }
    }

    fun listenTo(position: ((Long) -> Double?)?) {
        ear = position
        resync()
    }

    fun resync() {
        restart = true
        worker?.let(LockSupport::unpark)
    }

    fun renew() {
        stale = true
        worker?.let(LockSupport::unpark)
    }

    fun stop() {
        val running = worker ?: return
        worker = null
        followed = null
        running.interrupt()
        runCatching { running.join(STOP_WAIT_MS) }
        runCatching { vibrator.cancel() }
        HapticsForeground.release(app)
    }

    private fun run(player: MediaPlayer, ogg: File, transient: Boolean) {
        runCatching { Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO) }
        File(app.cacheDir, "haptic_only").deleteRecursively()
        val clock = SongClock()
        var wanted: List<Any>? = null
        var levels = ByteArray(0)
        var offset = 0
        var vibrating = false
        var listenAt = 0.0
        var nextAt = 0.0
        fun hush() {
            if (vibrating) runCatching { vibrator.cancel() }
            vibrating = false
            nextAt = 0.0
        }
        try {
            while (!Thread.currentThread().isInterrupted) {
                val s = AppSettings.state.value
                val key = MotorTrack.settingsKey(transient)
                if (key != wanted) {
                    wanted = key
                    levels = runBlocking { MotorTrack.load(app, ogg, transient) } ?: ByteArray(0)
                    nextAt = 0.0
                }
                if (offset != s.hapticOffsetMs) {
                    offset = s.hapticOffsetMs
                    nextAt = 0.0
                }
                if (restart) {
                    restart = false
                    hush()
                    clock.forget()
                    listenAt = 0.0
                }
                if (stale) {
                    stale = false
                    nextAt = 0.0
                }
                if (muted || TimelinePlayer.taken || !runCatching { player.isPlaying }.getOrDefault(false)) {
                    hush()
                    clock.forget()
                    park(POLL_MS)
                    continue
                }
                var now = System.nanoTime() / 1e6
                if (now >= listenAt) {
                    val other = ear
                    val at = System.nanoTime()
                    val jumped = if (other != null) {
                        other(at)?.let { clock.hear(it, at / 1e6, 1f) }
                    } else {
                        runCatching { player.timestamp }.getOrNull()?.takeIf { it.mediaClockRate > 0f }
                            ?.let { clock.hear(it.anchorMediaTimeUs / 1e3, it.anchorSystemNanoTime / 1e6, it.mediaClockRate) }
                    }
                    if (jumped == true) hush()
                    listenAt = now + if (clock.settled) CHECK_MS else POLL_MS
                    now = System.nanoTime() / 1e6
                }
                if (!clock.steady) {
                    hush()
                } else if (now >= nextAt) {
                    val chunk = MotorChunk.of(levels, clock.positionAt(now) - offset + LEAD_MS, clock.rate)
                    if (chunk.silent) hush() else vibrating = play(chunk)
                    nextAt = now + chunk.nextMs
                }
                park(minOf(POLL_MS, listenAt - now, if (clock.steady) nextAt - now else POLL_MS))
            }
        } finally {
            hush()
        }
    }

    private fun play(chunk: MotorChunk): Boolean = !Thread.currentThread().isInterrupted && runCatching {
        val effect = VibrationEffect.createWaveform(chunk.timings, chunk.amplitudes, chunk.timings.size - 1)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            vibrator.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_MEDIA))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(effect, AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
        }
    }.onFailure { Log.w(TAG, "vibration refused", it) }.isSuccess

    private fun park(ms: Double) {
        if (ms > 0) LockSupport.parkNanos((ms * 1e6).toLong())
    }

    private companion object {
        const val TAG = "MotorPlayer"
        const val LEAD_MS = 18
        const val POLL_MS = 40.0
        const val CHECK_MS = 250.0
        const val STOP_WAIT_MS = 100L
    }
}
