package com.sound.to.haptics.bitchord.data.lyrics

import org.junit.Assert.assertEquals
import org.junit.Test

class LyricsRepositoryTest {
    @Test
    fun lrcRoundTripsTimesAndText() {
        val lines = listOf(
            LyricLine(0L, "first"),
            LyricLine(12_340L, "second line"),
            LyricLine(65_010L, "third"),
        )
        val parsed = LyricsRepository.parseLrc(LyricsRepository.toLrc(lines))
        assertEquals(lines.map { it.text }, parsed.map { it.text })
        assertEquals(listOf(0L, 12_340L, 65_010L), parsed.map { it.timeMs })
    }

    @Test
    fun parsesMultipleTagsAndFractionWidths() {
        val parsed = LyricsRepository.parseLrc("[00:01.5][00:03.25]hook\n[ar:Someone]\n[01:02.123]tail\n")
        assertEquals(listOf(1_500L, 3_250L, 62_123L), parsed.map { it.timeMs })
        assertEquals(listOf("hook", "hook", "tail"), parsed.map { it.text })
    }

    @Test
    fun activeIndexFollowsThePlayhead() {
        val lines = listOf(LyricLine(1_000L, "a"), LyricLine(2_000L, "b"), LyricLine(5_000L, "c"))
        assertEquals(-1, LyricsRepository.activeIndex(lines, 500L))
        assertEquals(0, LyricsRepository.activeIndex(lines, 1_000L))
        assertEquals(1, LyricsRepository.activeIndex(lines, 4_999L))
        assertEquals(2, LyricsRepository.activeIndex(lines, 90_000L))
    }
}
