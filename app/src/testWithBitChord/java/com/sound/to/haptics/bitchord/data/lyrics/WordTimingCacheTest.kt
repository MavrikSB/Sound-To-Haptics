package com.sound.to.haptics.bitchord.data.lyrics

import com.sound.to.haptics.bitchord.data.lyrics.bc.EnhancedLrc
import com.sound.to.haptics.bitchord.data.lyrics.bc.LrcWriterAccess
import com.sound.to.haptics.bitchord.data.lyrics.bc.LyricWord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import com.sound.to.haptics.bitchord.data.lyrics.bc.LyricLine as TimedLine

class WordTimingCacheTest {
    @Test
    fun wordTimingsSurviveTheCache() {
        val timed = TimedLine(
            timeMs = 1_000L,
            text = "hello world",
            words = listOf(LyricWord(1_000L, 1_400L, "hello"), LyricWord(1_500L, 2_000L, "world")),
        )
        val lines = listOf(LyricLine(1_000L, "hello world", timed), LyricLine(3_000L, "plain line"))
        val saved = with(LrcWriterAccess) { lines.enhanced() }
        assertTrue(saved, saved.isNotBlank())
        val back = EnhancedLrc.parse(saved)
        val first = back.first { it.text == "hello world" }
        assertEquals(listOf("hello", "world"), first.words.map { it.text.trim() })
        assertEquals(1_000L, first.words.first().startMs)
        assertEquals(1_500L, first.words.last().startMs)
    }

    @Test
    fun sweepRevealsWordsAsTheyAreSung() {
        val timed = TimedLine(
            timeMs = 1_000L,
            text = "hello world",
            words = listOf(LyricWord(1_000L, 1_400L, "hello"), LyricWord(1_500L, 2_000L, "world")),
        )
        assertEquals(0f, timed.revealedChars(900L), 0.001f)
        assertTrue(timed.revealedChars(1_200L) in 0.1f..5f)
        assertTrue(timed.revealedChars(1_450L) >= 5f)
        assertTrue(timed.revealedChars(1_750L) > 6f)
    }
}
