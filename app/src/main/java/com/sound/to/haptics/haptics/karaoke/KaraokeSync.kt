package com.sound.to.haptics.haptics.karaoke

import kotlin.math.abs

internal class KaraokeSync {
    private val recent = ArrayDeque<Long>(WINDOW)
    private var tries = 0
    private var exact = true

    fun clear() = recent.clear()

    fun disturbed() {
        clear()
        tries = 0
        exact = true
    }

    fun mustJump(drift: Long, alone: Boolean = false): Boolean {
        val fine = exact && !alone && tries < FINE_TRIES
        val jump = abs(drift) > if (fine) FINE_SAMPLES else JUMP_SAMPLES
        if (jump) tries++ else exact = false
        return jump
    }

    fun settled(drift: Long): Long? {
        if (recent.size == WINDOW) recent.removeFirst()
        recent.addLast(drift)
        return if (recent.size < WINDOW) null else recent.sorted()[WINDOW / 2]
    }

    companion object {
        const val WINDOW = 5
        const val MAX_NUDGE = KaraokePcm.RATE * 4L / 1000
        const val JUMP_SAMPLES = KaraokePcm.RATE * 40 / 1000
        const val FINE_SAMPLES = KaraokePcm.RATE * 6 / 1000
        private const val FINE_TRIES = 4
        private const val CLOSE_SAMPLES = KaraokePcm.RATE / 1000
        private const val GLIDE_SECONDS = 4

        fun rateFor(drift: Long): Int =
            if (abs(drift) < CLOSE_SAMPLES) KaraokePcm.RATE
            else KaraokePcm.RATE - (drift / GLIDE_SECONDS).coerceIn(-MAX_NUDGE, MAX_NUDGE).toInt()
    }
}
