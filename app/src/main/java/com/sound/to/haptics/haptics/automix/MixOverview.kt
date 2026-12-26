package com.sound.to.haptics.haptics.automix

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.roundToInt

data class MixTrack(
    val file: File,
    val title: String,
    val artist: String,
    val artwork: Any?,
    val durationMs: Long,
    val analysis: TrackAnalysis?,
    val pending: Boolean,
) {
    val key: String? get() = analysis?.key?.let(AutomixEngine::camelotOf)
}

data class MixPreview(val outgoing: MixTrack, val incoming: MixTrack, val plan: MixPlan?) {
    val outStart: Double = (plan?.startMs ?: (outgoing.durationMs - FALLBACK_MS).coerceAtLeast(0L)) / 1000.0
    val outEnd: Double = maxOf((plan?.endMs ?: outgoing.durationMs) / 1000.0, outStart + 0.5)
    private val rate = plan?.rate ?: 1.0
    val inStart: Double = (plan?.cueMs ?: 0L) / 1000.0
    val inEnd: Double = inStart + (outEnd - outStart) * rate

    val pending: Boolean get() = outgoing.pending || incoming.pending

    private val beatSeconds = plan?.beatSeconds?.takeIf { it > 0 && outgoing.analysis != null } ?: 0.0
    val beats: Int = if (beatSeconds > 0) ((outEnd - outStart) / beatSeconds).roundToInt() else 0
    val beatMarks: FloatArray = MixOverview.beatMarks(outgoing.analysis?.downbeats.orEmpty(), outStart, outEnd, beatSeconds)
    val fadeOut: FloatArray = curve { plan!!.render.fall(it) }
    val fadeIn: FloatArray = curve { plan!!.render.rise(it) }
    val bassSwapAt: Float = plan?.render?.let {
        when {
            it.style == TransitionStyle.DJ_FILTER && it.filterVariant == FilterTransitionVariant.BASS_HANDOFF -> it.filterSwapAt.toFloat()
            it.bassSwap -> it.swapAt.toFloat()
            else -> null
        }
    } ?: -1f

    private fun curve(level: (Float) -> Float): FloatArray =
        if (plan == null) FloatArray(0) else FloatArray(FADER_POINTS) { level(it / (FADER_POINTS - 1f)).coerceIn(0f, 1f) }

    private companion object {
        const val FALLBACK_MS = 8_000L
        const val FADER_POINTS = 64
    }
}

object MixOverview {
    val open = MutableStateFlow(false)

    private val _preview = MutableStateFlow<MixPreview?>(null)
    val preview: StateFlow<MixPreview?> = _preview.asStateFlow()

    private val _window = MutableStateFlow<ClosedFloatingPointRange<Float>?>(null)
    val window: StateFlow<ClosedFloatingPointRange<Float>?> = _window.asStateFlow()

    fun publish(outgoing: MixTrack, incoming: MixTrack, plan: MixPlan?) {
        val pending = outgoing.pending || incoming.pending
        if (plan == null && !pending) return clear()
        _preview.value = MixPreview(outgoing, incoming, plan)
        _window.value = windowOf(plan, outgoing.durationMs, pending)
    }

    fun clear() {
        _preview.value = null
        _window.value = null
    }

    internal fun windowOf(plan: MixPlan?, durationMs: Long, pending: Boolean): ClosedFloatingPointRange<Float>? {
        if (plan == null || durationMs <= 0 || !plan.marker || pending) return null
        val start = (plan.startMs.toFloat() / durationMs).coerceIn(0f, 1f)
        val end = (plan.endMs.toFloat() / durationMs).coerceIn(0f, 1f)
        return if (end > start) start..end else null
    }

    internal fun beatMarks(downbeats: List<Double>, start: Double, end: Double, beatSeconds: Double): FloatArray {
        if (beatSeconds <= 0) return FloatArray(0)
        val anchor = downbeats.lastOrNull { it <= start } ?: start
        val first = anchor + ceil((start - anchor) / beatSeconds) * beatSeconds
        return generateSequence(first) { it + beatSeconds }
            .takeWhile { it <= end + 1e-6 }
            .map { ((it - start) / (end - start)).toFloat() }
            .toList().toFloatArray()
    }
}

class MixWaveform(val from: Double, val to: Double, val low: FloatArray, val mid: FloatArray, val high: FloatArray) {
    companion object {
        private const val LOW_HZ = 200.0
        private const val HIGH_HZ = 2_500.0
        private const val WARM_UP_SECONDS = 0.05
        private const val BINS_PER_SECOND = 40.0
        private const val MAX_BINS = 3_000

        fun decode(source: PcmSource, from: Double, to: Double): MixWaveform? {
            val (pcm, at) = source.decode((from - WARM_UP_SECONDS).coerceAtLeast(0.0), to, mono = true) ?: return null
            return build(pcm.left, pcm.sampleRate, at, from, to)
        }

        internal fun build(samples: FloatArray, rate: Double, at: Double, from: Double, to: Double): MixWaveform? {
            if (rate <= 0 || to <= from || samples.isEmpty()) return null
            val bins = ((to - from) * BINS_PER_SECOND).toInt().coerceIn(64, MAX_BINS)
            val low = FloatArray(bins)
            val mid = FloatArray(bins)
            val high = FloatArray(bins)
            val lowA = (1.0 - exp(-2.0 * PI * LOW_HZ / rate)).toFloat()
            val highA = (1.0 - exp(-2.0 * PI * HIGH_HZ / rate)).toFloat()
            val binsPerSecond = bins / (to - from)
            val firstBin = (at - from) * binsPerSecond
            val binStep = binsPerSecond / rate
            var l1 = 0f
            var l2 = 0f
            var h1 = 0f
            var h2 = 0f
            for (index in samples.indices) {
                val x = samples[index]
                l1 += lowA * (x - l1)
                l2 += lowA * (l1 - l2)
                h1 += highA * (x - h1)
                h2 += highA * (h1 - h2)
                val position = firstBin + index * binStep
                if (position < 0.0) continue
                val bin = position.toInt()
                if (bin >= bins) break
                low[bin] = maxOf(low[bin], abs(l2))
                mid[bin] = maxOf(mid[bin], abs(h2 - l2))
                high[bin] = maxOf(high[bin], abs(x - h2))
            }
            normalize(low, 1f)
            normalize(mid, 0.82f)
            normalize(high, 0.5f)
            return MixWaveform(from, to, low, mid, high)
        }

        private fun normalize(band: FloatArray, ceiling: Float) {
            val sorted = band.filter { it > 0f }.sorted()
            if (sorted.isEmpty()) return
            val reference = sorted[(sorted.size * 0.97).toInt().coerceAtMost(sorted.size - 1)]
            if (reference <= 1e-6f) return
            for (index in band.indices) band[index] = (band[index] / reference * ceiling).coerceAtMost(ceiling * 1.08f)
        }
    }
}
