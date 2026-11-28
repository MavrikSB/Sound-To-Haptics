package com.sound.to.haptics.bitchord.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TrackLevelsTest {
    private val log = """
        [silencedetect @ 0x1] silence_start: 0
        [silencedetect @ 0x1] silence_end: 2.5 | silence_duration: 2.5
        [silencedetect @ 0x1] silence_start: 180.25
        [Parsed_ebur128_2 @ 0x2] Summary:
          Integrated loudness:
            I:          -9.8 LUFS
    """.trimIndent()

    @Test
    fun parsesLoudnessAndSilences() {
        val levels = TrackLevels.parse(log)
        assertEquals(-9.8f, levels.lufs!!, 0.01f)
        assertEquals(listOf(0L..2_500L, 180_250L..Long.MAX_VALUE), levels.silences)
        assertEquals(levels, TrackLevels.decode(levels.encode()))
    }

    @Test
    fun gainAndSilenceLookup() {
        val levels = TrackLevels(-9.8f, listOf(0L..2_500L))
        assertEquals(-4.2f, levels.gainDb(), 0.01f)
        assertEquals(9f, TrackLevels(-40f, emptyList()).gainDb(), 0.01f)
        assertEquals(0L..2_500L, levels.silenceAt(1_000))
        assertNull(levels.silenceAt(2_400))
        assertNull(TrackLevels.decode("garbage"))
        assertEquals(0.5f, TrackLevels.dbToScale(-6.02f), 0.01f)
    }
}
