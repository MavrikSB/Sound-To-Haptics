package com.sound.to.haptics.bitchord.data.lyrics

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.sound.to.haptics.bitchord.data.lyrics.bc.withInstrumentalGaps
import com.sound.to.haptics.bitchord.data.lyrics.bc.LyricsSource as BcSource
import com.sound.to.haptics.bitchord.data.lyrics.bc.LyricsRepository as BcLyrics
import java.io.File

data class LyricLine(
    val timeMs: Long,
    val text: String,
    val timed: com.sound.to.haptics.bitchord.data.lyrics.bc.LyricLine? = null,
)

data class Lyrics(
    val videoId: String,
    val lines: List<LyricLine>,
    val synced: Boolean,
    val source: String,
)

sealed interface LyricsResult {
    data class Found(val lyrics: Lyrics) : LyricsResult
    data object Unavailable : LyricsResult
}

class LyricsRepository(context: Context) {
    private val dir = File(context.applicationContext.cacheDir, "lyrics/v4")
    private val memory = HashMap<String, Lyrics>()
    private val misses = HashSet<String>()

    suspend fun load(videoId: String, title: String, artist: String, durationMs: Long): LyricsResult = try {
        loadInternal(videoId, title, artist, durationMs)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "lyrics lookup failed for $videoId", e)
        LyricsResult.Unavailable
    }

    private suspend fun loadInternal(videoId: String, title: String, artist: String, durationMs: Long): LyricsResult {
        if (videoId.isBlank()) return LyricsResult.Unavailable
        synchronized(memory) { memory[videoId] }?.let { return LyricsResult.Found(it) }
        readCache(videoId)?.let { cached ->
            synchronized(memory) { memory[videoId] = cached }
            return LyricsResult.Found(cached)
        }
        if (synchronized(misses) { videoId in misses }) return LyricsResult.Unavailable

        val settings = com.sound.to.haptics.settings.AppSettings.state.value
        val off = BcSource.offered.filter { it.name in settings.lyricsSourcesOff }.toSet()
        val found = BcLyrics.lyrics(
            videoId, title, artist, durationMs,
            sources = BcSource.offered.toSet() - off,
            order = priority(settings.lyricsSourceOrder),
            prioritizeSyllableSync = settings.lyricsSourceOrder.isEmpty(),
        )
        val lyrics = found?.let { toLyrics(videoId, it) }
        if (lyrics == null) {
            synchronized(misses) { misses += videoId }
            return LyricsResult.Unavailable
        }
        synchronized(memory) { memory[videoId] = lyrics }
        writeCache(lyrics)
        return LyricsResult.Found(lyrics)
    }

    suspend fun loadFrom(source: String, videoId: String, title: String, artist: String, durationMs: Long): Lyrics? {
        val which = BcSource.offered.firstOrNull { it.label == source } ?: return null
        val found = BcLyrics.fetchOne(which, videoId, title, artist, durationMs)?.let { toLyrics(videoId, it) } ?: return null
        synchronized(memory) { memory[videoId] = found }
        synchronized(misses) { misses -= videoId }
        withContext(Dispatchers.IO) { File(dir, "$videoId.lrc").delete(); File(dir, "$videoId.elrc").delete(); File(dir, "$videoId.txt").delete() }
        writeCache(found)
        return found
    }

    private fun toLyrics(videoId: String, result: BcLyrics.Result): Lyrics? {
        val synced = result.lines.any { it.timeMs > 0 }
        val lines = (if (synced) result.lines.withInstrumentalGaps() else result.lines)
            .map { LyricLine(it.timeMs, it.text, it.takeIf { line -> line.isWordSynced || line.background != null }) }
            .let { if (synced) it.sortedBy(LyricLine::timeMs).withBreaks() else it.filter { l -> l.text.isNotBlank() } }
        if (lines.none { it.text.isNotBlank() }) return null
        return Lyrics(videoId, lines, synced, result.source.label)
    }

    private suspend fun readCache(videoId: String): Lyrics? = withContext(Dispatchers.IO) {
        val lrc = File(dir, "$videoId.lrc")
        val elrc = File(dir, "$videoId.elrc")
        val txt = File(dir, "$videoId.txt")
        val timed = if (elrc.isFile) {
            runCatching {
                com.sound.to.haptics.bitchord.data.lyrics.bc.EnhancedLrc.parse(elrc.readText())
                    .map { LyricLine(it.timeMs, it.text, it.takeIf { line -> line.isWordSynced }) }
                    .sortedBy(LyricLine::timeMs)
                    .withBreaks()
            }.getOrNull()?.takeIf { lines -> lines.any { it.timed?.isWordSynced == true } }
        } else {
            null
        }
        when {
            timed != null -> Lyrics(videoId, timed, synced = true, source = "Cached")
            lrc.isFile -> parseLrc(lrc.readText())
                .takeIf { it.isNotEmpty() }
                ?.let { Lyrics(videoId, it, synced = true, source = "Cached") }
            txt.isFile -> txt.readLines().map(String::trim).filter(String::isNotEmpty)
                .map { LyricLine(0L, it) }
                .takeIf { it.isNotEmpty() }
                ?.let { Lyrics(videoId, it, synced = false, source = "Cached") }
            else -> null
        }
    }

    private suspend fun writeCache(lyrics: Lyrics) = withContext(Dispatchers.IO) {
        runCatching {
            dir.mkdirs()
            if (lyrics.synced) {
                File(dir, "${lyrics.videoId}.lrc").writeText(toLrc(lyrics.lines))
                val enhanced = with(com.sound.to.haptics.bitchord.data.lyrics.bc.LrcWriterAccess) { lyrics.lines.enhanced() }
                val elrc = File(dir, "${lyrics.videoId}.elrc")
                if (enhanced.isNotBlank()) elrc.writeText(enhanced) else elrc.delete()
            } else {
                File(dir, "${lyrics.videoId}.txt").writeText(lyrics.lines.joinToString("\n") { it.text })
            }
        }.onFailure { Log.w(TAG, "could not cache lyrics", it) }
    }

    companion object {
        private const val TAG = "BitChordLyrics"
        private const val MIN_SYNCED_LINES = 4
        val SOURCES: List<String> = BcSource.offered.map { it.label }

        fun priority(saved: List<String>): List<BcSource> =
            BcSource.ordered(saved.mapNotNull { name -> BcSource.entries.firstOrNull { it.name == name } })

        private val WORD_TAG = Regex("""<\d{1,3}:\d{2}(?:[.:]\d{1,3})?>""")
        private val LRC_TAG = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")

        fun parseLrc(text: String): List<LyricLine> = text.lineSequence().flatMap { raw ->
            val tags = LRC_TAG.findAll(raw).toList()
            if (tags.isEmpty()) return@flatMap emptySequence()
            val body = raw.substring(tags.last().range.last + 1).replace(WORD_TAG, "").trim()
            tags.asSequence().map { m ->
                val min = m.groupValues[1].toLong()
                val sec = m.groupValues[2].toLong()
                val fracRaw = m.groupValues[3]
                val frac = when (fracRaw.length) {
                    0 -> 0L
                    1 -> fracRaw.toLong() * 100
                    2 -> fracRaw.toLong() * 10
                    else -> fracRaw.take(3).toLong()
                }
                LyricLine(min * 60_000 + sec * 1_000 + frac, body)
            }
        }.sortedBy { it.timeMs }.toList().withBreaks()

        internal fun List<LyricLine>.withBreaks(): List<LyricLine> {
            val sungStamps = filter { it.text.isNotEmpty() }.mapTo(HashSet()) { it.timeMs }
            val out = ArrayList<LyricLine>(size)
            for (line in this) {
                if (line.text.isEmpty()) {
                    if (line.timeMs in sungStamps) continue
                    if (out.lastOrNull()?.text?.isEmpty() == true) continue
                    if (out.isEmpty() && line.timeMs == 0L) continue
                }
                out += line
            }
            while (out.lastOrNull()?.text?.isEmpty() == true) out.removeAt(out.lastIndex)
            return out
        }

        fun toLrc(lines: List<LyricLine>): String = lines.joinToString("\n") { line ->
            val t = line.timeMs.coerceAtLeast(0)
            val min = t / 60_000
            val sec = (t / 1_000) % 60
            val cs = (t % 1_000) / 10
            String.format(java.util.Locale.ROOT, "[%02d:%02d.%02d]%s", min, sec, cs,line.text.replace('\n', ' '))
        }

        private fun String.isNoiseCue(): Boolean {
            val t = trim().lowercase()
            return t.isEmpty() || t == "[music]" || t == "[applause]" || t == "(music)" || t.all { it == '♪' || it.isWhitespace() }
        }

        fun activeIndex(lines: List<LyricLine>, positionMs: Long): Int {
            var lo = 0
            var hi = lines.lastIndex
            var found = -1
            while (lo <= hi) {
                val mid = (lo + hi) ushr 1
                if (lines[mid].timeMs <= positionMs) {
                    found = mid
                    lo = mid + 1
                } else {
                    hi = mid - 1
                }
            }
            return found
        }
    }
}
