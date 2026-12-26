package com.sound.to.haptics.haptics.timeline

import com.sound.to.haptics.haptics.automix.AutomixModels
import com.sound.to.haptics.haptics.automix.VocalTracker
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.coroutineContext

object SungShare {
    private const val RATE = 22050
    private const val HOP = 512
    private const val BINS = 1025
    private const val REACH = 959
    private const val STEP = 916
    private const val EDGE = 22
    private const val SHORTEST = 2049
    private const val LONGEST = RATE * 60 * 15
    private const val THREADS = 4

    internal class Window(val start: Int, val from: Int, val until: Int)

    internal fun windows(frames: Int): List<Window> {
        val out = ArrayList<Window>()
        var start = 0
        while (true) {
            val last = start + REACH + 1 >= frames
            out += Window(start, if (start == 0) 0 else start + EDGE, if (last) frames else start + STEP + EDGE)
            if (last) return out
            start += STEP
        }
    }

    suspend fun of(samples: FloatArray, onProgress: (Float) -> Unit): ByteArray? {
        if (samples.size !in SHORTEST..LONGEST || !AutomixModels.isPresent(AutomixModels.VOCALS)) return null
        val frames = samples.size / HOP + 1
        val share = ByteArray(frames * BINS)
        val tracker = VocalTracker({ AutomixModels.path(AutomixModels.VOCALS) }, { THREADS })
        try {
            for (window in windows(frames)) {
                coroutineContext.ensureActive()
                val from = window.start * HOP
                val piece = samples.copyOfRange(from, minOf(samples.size, from + REACH * HOP))
                val mask = tracker.mask(piece, piece, RATE.toDouble()) ?: return null
                if (window.until - window.start > mask.frames) return null
                for (bin in 0 until BINS) {
                    val left = bin * mask.frames - window.start
                    val right = left + mask.bins * mask.frames
                    for (t in window.from until window.until) {
                        val both = (mask.values[left + t].toInt() and 0xFF) + (mask.values[right + t].toInt() and 0xFF)
                        share[t * BINS + bin] = (both / 2).toByte()
                    }
                }
                onProgress(window.until.toFloat() / frames)
            }
        } finally {
            tracker.release()
        }
        return share
    }
}
