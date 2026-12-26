package com.sound.to.haptics.haptics

import com.sound.to.haptics.haptics.timeline.HapticTimeline
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object AutoMix {
    data class Blend(
        val title: String,
        val artist: String,
        val artwork: Any?,
        val progress: Float,
        val beatMs: Float,
        val playing: Boolean,
        val smart: Boolean = false,
        val style: String = "",
        val outgoingBpm: Double = 0.0,
        val incomingBpm: Double = 0.0,
        val outgoingKey: String? = null,
        val incomingKey: String? = null,
    )

    val state = MutableStateFlow<Blend?>(null)

    const val MIX_MS = 8_000L
    const val TRIGGER_SLACK_MS = 300L
    const val DEFAULT_BEAT_MS = 500f

    fun outGain(t: Float): Float = cos(t.coerceIn(0f, 1f) * PI.toFloat() / 2f)

    fun inGain(t: Float): Float = sin(t.coerceIn(0f, 1f) * PI.toFloat() / 2f)

    fun beatMs(timeline: HapticTimeline?): Float {
        val kicks = timeline?.events?.filter { it.kind == HapticTimeline.Kind.KICK }?.map { it.timeMs } ?: return DEFAULT_BEAT_MS
        val gaps = kicks.zipWithNext { a, b -> b - a }.filter { it in 250..1000 }.sorted()
        if (gaps.size < 8) return DEFAULT_BEAT_MS
        return gaps[gaps.size / 2].toFloat()
    }

    fun mixLength(remainingMs: Long): Long = minOf(MIX_MS, remainingMs).coerceAtLeast(1_000L)
}
