package com.sound.to.haptics.bitchord.data

import kotlin.math.pow

data class TrackLevels(val lufs: Float?, val silences: List<LongRange>) {
    fun encode(): String = (lufs?.toString() ?: "") + "|" + silences.joinToString(",") { "${it.first}-${it.last}" }

    fun silenceAt(positionMs: Long): LongRange? =
        silences.firstOrNull { positionMs >= it.first + EDGE_MS && positionMs < it.last - EDGE_MS }

    fun gainDb(targetLufs: Float = TARGET_LUFS): Float =
        lufs?.let { (targetLufs - it).coerceIn(MIN_GAIN_DB, MAX_GAIN_DB) } ?: 0f

    companion object {
        const val TARGET_LUFS = -14f
        private const val MIN_GAIN_DB = -12f
        private const val MAX_GAIN_DB = 9f
        private const val EDGE_MS = 250L
        private val LUFS = Regex("""I:\s+(-?\d+(?:\.\d+)?) LUFS""")
        private val START = Regex("""silence_start: (-?\d+(?:\.\d+)?)""")
        private val END = Regex("""silence_end: (-?\d+(?:\.\d+)?)""")

        fun parse(log: String): TrackLevels {
            val lufs = LUFS.findAll(log).lastOrNull()?.groupValues?.get(1)?.toFloatOrNull()?.takeIf { it > -70f }
            val starts = START.findAll(log).map { it.groupValues[1].toDouble() }.toList()
            val ends = END.findAll(log).map { it.groupValues[1].toDouble() }.toList()
            val silences = starts.mapIndexed { i, start ->
                val from = (start.coerceAtLeast(0.0) * 1000).toLong()
                val to = ends.getOrNull(i)?.let { (it * 1000).toLong() } ?: Long.MAX_VALUE
                from..to
            }
            return TrackLevels(lufs, silences)
        }

        fun decode(text: String?): TrackLevels? {
            if (text.isNullOrBlank() || '|' !in text) return null
            val (lufs, ranges) = text.split('|', limit = 2)
            val silences = ranges.split(',').mapNotNull { part ->
                val bounds = part.split('-').mapNotNull { it.toLongOrNull() }
                if (bounds.size == 2) bounds[0]..bounds[1] else null
            }
            return TrackLevels(lufs.toFloatOrNull(), silences)
        }

        fun dbToScale(db: Float): Float = 10f.pow(db / 20f)
    }
}
