package com.sound.to.haptics.haptics.karaoke

import java.util.concurrent.ConcurrentHashMap
import kotlin.math.floor
import kotlin.math.roundToInt

class TrackMasks(private val compute: (index: Int, urgent: Boolean, held: Boolean) -> Result) {

    class Window(val startSeconds: Double, val stems: StemSeparator.Stems, val rough: Boolean = false) {
        val endSeconds: Double get() = startSeconds + stems.frames / MODEL_FPS
    }

    sealed interface Result {
        class Ready(val window: Window) : Result
        data object NotYet : Result
        data object PastEnd : Result
        data object Failed : Result
    }

    private val windows = ConcurrentHashMap<Int, Window>()
    @Volatile private var wantedSeconds = 0.0
    @Volatile private var lastIndex = Int.MAX_VALUE
    @Volatile private var computeSeconds = 0.0

    @Volatile var failed = false
        private set

    val ended: Boolean get() = neededIndices().none { it <= lastIndex && !windows.containsKey(it) }

    fun playheadAt(seconds: Double) {
        wantedSeconds = seconds
    }

    val ready: Boolean get() = windowFor(wantedSeconds) != null

    fun step(): Boolean {
        if (failed) return false
        val playing = indexAt(wantedSeconds)
        windows.keys.filter { it < playing }.forEach(windows::remove)
        for (index in neededIndices()) {
            if (index > lastIndex || windows[index]?.rough == false) continue
            val held = windows.containsKey(index)
            val urgent = !held && !ready
            val began = System.nanoTime()
            when (val result = compute(index, urgent, held)) {
                is Result.Ready -> {
                    windows[index] = result.window
                    if (urgent) computeSeconds = (System.nanoTime() - began) / 1e9
                    return true
                }
                Result.NotYet -> Unit
                Result.PastEnd -> lastIndex = index - 1
                Result.Failed -> { failed = true; return false }
            }
        }
        return false
    }

    fun sharesAt(trackSample: Long, sampleRate: Int, channel: Int, into: FloatArray): Boolean {
        val seconds = trackSample.toDouble() / sampleRate
        wantedSeconds = seconds
        val window = windowFor(seconds) ?: return false
        val stems = window.stems
        val frame = ((seconds - window.startSeconds) * MODEL_FPS).roundToInt()
        if (frame !in 0 until stems.frames) return false
        val scale = sampleRate / MODEL_RATE
        val bins = StemSeparator.BINS
        for (bin in 0 until bins) {
            val source = (bin * scale + 0.5).toInt().coerceAtMost(bins - 1)
            for (stem in 0 until StemSeparator.STEMS) {
                into[stem * bins + bin] = stems.share(stem, channel, source, frame) / 255f
            }
        }
        return true
    }

    private fun neededIndices(): IntRange {
        val ahead = if (windowFor(wantedSeconds) != null) 0.0 else computeSeconds
        val first = indexAt(wantedSeconds + ahead)
        return first..first + 2
    }

    private fun indexAt(seconds: Double): Int = floor(seconds / STEP_SECONDS).toInt().let { k ->
        if (k > 0 && seconds - k * STEP_SECONDS < EDGE_SECONDS) k - 1 else k
    }

    private fun windowFor(seconds: Double): Window? {
        val k = floor(seconds / STEP_SECONDS).toInt()
        val own = windows[k]?.takeIf { seconds >= it.startSeconds && seconds < it.endSeconds }
        val earlier = windows[k - 1]?.takeIf { seconds >= it.startSeconds && seconds < it.endSeconds - EDGE_SECONDS }
        return if (own != null && (seconds - own.startSeconds >= EDGE_SECONDS || earlier == null)) own else earlier ?: own
    }

    companion object {
        const val STEP_SECONDS = 7.3
        const val EDGE_SECONDS = 0.25
        const val MODEL_RATE = StemSeparator.RATE
        const val MODEL_FPS = MODEL_RATE / StemSeparator.HOP
    }
}
