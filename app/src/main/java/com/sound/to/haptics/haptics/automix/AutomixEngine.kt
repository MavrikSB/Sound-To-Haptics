package com.sound.to.haptics.haptics.automix

import android.media.MediaPlayer
import android.media.audiofx.Equalizer
import android.util.Log
import com.sound.to.haptics.haptics.AutoMix
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.roundToLong

data class MixPlan(
    val startMs: Long,
    val endMs: Long,
    val fadeMs: Long,
    val cueMs: Long,
    val rate: Double,
    val beatMs: Float,
    val easeBeatMs: Long,
    val render: MixRender,
    val smart: Boolean,
    val style: String,
    val outgoingBpm: Double = 0.0,
    val incomingBpm: Double = 0.0,
    val outgoingKey: String? = null,
    val incomingKey: String? = null,
    val beatSeconds: Double = 0.0,
    val marker: Boolean = true,
)

object AutomixEngine {
    private const val TAG = "AutomixEngine"
    const val ARM_LEAD_MS = 1_500L
    private const val FADE_STEP_MS = 30L
    private const val START_POLL_MS = 10L
    private const val DEFAULT_SMART_FALLBACK_SECONDS = 6.0

    fun plan(
        current: TrackAnalysis?,
        next: TrackAnalysis?,
        currentTrack: TransitionTrackInfo,
        nextTrack: TransitionTrackInfo,
        positionMs: Long,
        durationMs: Long,
        allowTempo: Boolean,
        fallbackBeatMs: Float = AutoMix.DEFAULT_BEAT_MS,
    ): MixPlan? {
        if (durationMs <= 0) return null
        if (current == null || next == null || !current.isUsable || !next.isUsable) {
            if (durationMs <= AutoMix.MIX_MS * 3) return null
            val fade = AutoMix.MIX_MS
            return MixPlan(
                startMs = durationMs - fade,
                endMs = durationMs,
                fadeMs = fade,
                cueMs = 0L,
                rate = 1.0,
                beatMs = fallbackBeatMs,
                easeBeatMs = 0L,
                render = MixRender(),
                smart = false,
                style = TransitionStyle.EQUAL_POWER.name,
            )
        }
        val plan = planTransition(
            analysis = current,
            nextAnalysis = next,
            currentTrack = currentTrack,
            nextTrack = nextTrack,
            currentTime = positionMs / 1000.0,
            duration = durationMs / 1000.0,
            fadeSeconds = DEFAULT_SMART_FALLBACK_SECONDS,
            mode = CrossfadeMode.SMART,
            advanced = true,
        )
        if (plan.blocked || plan.fadeMs <= 0L) return null
        val rate = if (allowTempo) plan.incomingPlaybackRate.takeIf { it.isFinite() && it > 0 } ?: 1.0 else 1.0
        val outBeat = current.beatInterval.takeIf { it > 0 } ?: if (current.bpm > 0) 60.0 / current.bpm else 0.0
        val inBeat = next.beatInterval.takeIf { it > 0 } ?: if (next.bpm > 0) 60.0 / next.bpm else 0.0
        val beatSeconds = plan.beatSeconds.takeIf { it > 0 } ?: outBeat
        return MixPlan(
            startMs = (plan.transitionStart * 1000).roundToLong(),
            endMs = (plan.transitionEnd * 1000).roundToLong(),
            fadeMs = plan.fadeMs,
            cueMs = (plan.incomingCueTime * 1000).roundToLong().coerceAtLeast(0L),
            rate = rate,
            beatMs = if (beatSeconds > 0) (beatSeconds * 1000).toFloat() else fallbackBeatMs,
            easeBeatMs = (inBeat * 1000).roundToLong(),
            render = MixRender.of(plan),
            smart = true,
            style = plan.transitionStyle.name,
            outgoingBpm = current.bpm,
            incomingBpm = next.bpm,
            outgoingKey = camelotOf(current.key),
            incomingKey = camelotOf(next.key),
            beatSeconds = plan.beatSeconds,
            marker = plan.markerVisible,
        )
    }

    fun shouldArm(plan: MixPlan, positionMs: Long): Boolean =
        positionMs >= plan.startMs - ARM_LEAD_MS && (positionMs < plan.endMs || !plan.smart)

    private val PITCH_CLASSES = mapOf(
        "C" to 0, "C♯" to 1, "D♭" to 1, "D" to 2, "D♯" to 3, "E♭" to 3, "E" to 4, "F" to 5,
        "F♯" to 6, "G♭" to 6, "G" to 7, "G♯" to 8, "A♭" to 8, "A" to 9, "A♯" to 10, "B♭" to 10, "B" to 11,
    )
    private val MAJOR_CAMELOT = intArrayOf(8, 3, 10, 5, 12, 7, 2, 9, 4, 11, 6, 1)
    private val MINOR_CAMELOT = intArrayOf(5, 12, 7, 2, 9, 4, 11, 6, 1, 8, 3, 10)

    fun camelotOf(key: String): String? {
        val parts = key.trim().replace('#', '♯').replace('b', '♭').split(' ')
        if (parts.size != 2) return null
        val pitch = PITCH_CLASSES[parts[0].replaceFirstChar { it.uppercase() }] ?: return null
        val minor = when (parts[1].lowercase()) {
            "minor" -> true
            "major" -> false
            else -> return null
        }
        val number = if (minor) MINOR_CAMELOT[pitch] else MAJOR_CAMELOT[pitch]
        return "$number${if (minor) "A" else "B"}"
    }

    fun progressOf(plan: MixPlan, incomingPositionMs: Long, incomingDurationMs: Long, outgoingRemainingMs: Long?): Float {
        val remainingIncoming = incomingDurationMs.takeIf { it > 0 }?.minus(plan.cueMs)?.coerceAtLeast(0L)
        val span = minOf(plan.fadeMs, remainingIncoming?.div(3) ?: Long.MAX_VALUE).coerceAtLeast(1L)
        val elapsed = (incomingPositionMs - plan.cueMs).coerceAtLeast(0L).toFloat()
        val wallSpan = if (plan.render.advanced) span * plan.rate.toFloat() else span.toFloat()
        val incomingProgress = (elapsed / wallSpan).coerceIn(0f, 1f)
        val endDriven = outgoingRemainingMs?.let { ((span - it).toFloat() / span).coerceIn(0f, 1f) } ?: 0f
        return maxOf(incomingProgress, endDriven)
    }

    fun incomingAt(plan: MixPlan, incomingPositionMs: Long, incomingDurationMs: Long): Float {
        val remainingIncoming = incomingDurationMs.takeIf { it > 0 }?.minus(plan.cueMs)?.coerceAtLeast(0L)
        val span = minOf(plan.fadeMs, remainingIncoming?.div(3) ?: Long.MAX_VALUE).coerceAtLeast(1L)
        val wallSpan = if (plan.render.advanced) span * plan.rate.toFloat() else span.toFloat()
        return ((incomingPositionMs - plan.cueMs).coerceAtLeast(0L) / wallSpan).coerceIn(0f, 1f)
    }

    private suspend fun seekAndWait(player: MediaPlayer, ms: Long) {
        withTimeoutOrNull(2_000L) {
            suspendCancellableCoroutine { cont ->
                player.setOnSeekCompleteListener {
                    it.setOnSeekCompleteListener(null)
                    if (cont.isActive) cont.resume(Unit)
                }
                runCatching { player.seekTo(ms.coerceAtLeast(0L), MediaPlayer.SEEK_CLOSEST) }.onFailure {
                    player.setOnSeekCompleteListener(null)
                    if (cont.isActive) cont.resume(Unit)
                }
            }
        }
    }

    suspend fun ease(player: MediaPlayer, rate: Double, beatMs: Long, active: () -> Boolean) {
        val steps = MixRender.rampSteps(rate)
        if (steps == 0) return
        val stepMs = if (beatMs > 0) beatMs else 500L
        val step = (rate - 1.0) / steps
        var current = rate
        var nextAt = (runCatching { player.currentPosition.toLong() }.getOrNull() ?: return) + stepMs
        while (active()) {
            val position = runCatching { player.currentPosition.toLong() }.getOrNull() ?: return
            val playing = runCatching { player.isPlaying }.getOrDefault(false)
            if (position >= nextAt && playing) {
                current -= step
                val done = abs(current - 1.0) < MixRender.EASE_DONE || (step > 0 && current < 1.0) || (step < 0 && current > 1.0)
                val target = if (done) 1f else current.toFloat()
                runCatching { player.playbackParams = player.playbackParams.setSpeed(target) }
                if (done) return
                nextAt += stepMs
            }
            delay(50L)
        }
    }

    class Run(
        private val out: MediaPlayer,
        private val into: MediaPlayer,
        val plan: MixPlan,
        private val outVolume: (Float) -> Unit,
    ) {
        @Volatile var started = false
            private set
        private var outEq: Shaper? = null
        private var inEq: Shaper? = null

        fun pause() {
            if (started) runCatching { into.pause() }
        }

        fun resume() {
            if (started && !runCatching { into.isPlaying }.getOrDefault(true)) runCatching { into.start() }
        }

        suspend fun run(publish: (progress: Float, playing: Boolean) -> Unit) {
            try {
                runCatching { into.setVolume(0f, 0f) }
                if (plan.cueMs > 0) seekAndWait(into, plan.cueMs)
                if (plan.render.usesFilters) {
                    outEq = Shaper.on(out)
                    inEq = Shaper.on(into)
                    inEq?.apply(plan.render.style(0f).incoming)
                }
                while (true) {
                    val position = runCatching { out.currentPosition.toLong() }.getOrNull() ?: return
                    if (position >= plan.startMs) break
                    delay(START_POLL_MS)
                }
                if (plan.rate != 1.0) {
                    runCatching { into.playbackParams = into.playbackParams.setSpeed(plan.rate.toFloat()) }
                        .onFailure { Log.w(TAG, "incoming tempo match failed", it) }
                }
                if (!runCatching { into.isPlaying }.getOrDefault(false)) runCatching { into.start() }
                started = true
                Log.d(TAG, "mix ${plan.style} smart=${plan.smart} fade=${plan.fadeMs}ms cue=${plan.cueMs}ms rate=${plan.rate}")
                while (true) {
                    val inPosition = runCatching { into.currentPosition.toLong() }.getOrNull() ?: break
                    val inDuration = runCatching { into.duration.toLong() }.getOrDefault(0L)
                    val outRemaining = runCatching { out.duration.toLong() - out.currentPosition.toLong() }.getOrNull()
                    val progress = progressOf(plan, inPosition, inDuration, outRemaining)
                    val rise = plan.render.rise(progress)
                    val fall = plan.render.fall(progress)
                    val trim = MixRender.headroom(rise, fall)
                    runCatching { into.setVolume(rise * trim, rise * trim) }
                    outVolume(fall * trim)
                    if (outEq != null || inEq != null) {
                        val filters = plan.render.filters(incomingAt(plan, inPosition, inDuration), progress)
                        inEq?.apply(filters.incoming)
                        outEq?.apply(filters.outgoing)
                    }
                    val playing = runCatching { out.isPlaying || into.isPlaying }.getOrDefault(false)
                    publish(progress, playing)
                    if (progress >= 1f) break
                    delay(FADE_STEP_MS)
                }
            } finally {
                release()
            }
        }

        fun release() {
            inEq?.close()
            inEq = null
            outEq?.close()
            outEq = null
        }
    }

    private class Shaper(private val eq: Equalizer) {
        private val bands = eq.numberOfBands.toInt()
        private val centers = DoubleArray(bands) { eq.getCenterFreq(it.toShort()) / 1000.0 }
        private val range = eq.bandLevelRange
        private val levels = IntArray(bands) { Int.MIN_VALUE }

        fun apply(tone: MixRender.Tone) {
            for (band in 0 until bands) {
                val level = MixRender.bandGainMb(centers[band], tone, range[0].toInt(), range[1].toInt())
                if (abs(level - levels[band]) < 30 && levels[band] != Int.MIN_VALUE) continue
                levels[band] = level
                runCatching { eq.setBandLevel(band.toShort(), level.toShort()) }
            }
        }

        fun close() {
            runCatching {
                for (band in 0 until bands) eq.setBandLevel(band.toShort(), 0)
                eq.enabled = false
            }
            runCatching { eq.release() }
        }

        companion object {
            fun on(player: MediaPlayer): Shaper? = runCatching {
                Shaper(Equalizer(0, player.audioSessionId).apply { enabled = true })
            }.onFailure { Log.w(TAG, "equalizer unavailable for automix", it) }.getOrNull()
        }
    }
}
