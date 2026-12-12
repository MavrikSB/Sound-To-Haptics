package com.sound.to.haptics.ui.bitchord

import org.junit.Assert.assertEquals
import org.junit.Test

class NerdStatsLineTest {
    @Test
    fun opusStreamShowsStereoAt48k() {
        assertEquals("Opus · 48 kHz · Stereo · 160 kbps", nerdStatsLine("Opus · 160 kbps", null))
    }

    @Test
    fun dolbyStreamShowsSurround() {
        assertEquals("Dolby Atmos · 48 kHz · 5.1 Surround · 768 kbps", nerdStatsLine("Dolby Atmos · 768 kbps", null))
    }

    @Test
    fun unknownSourceFallsBackToPickedBitrate() {
        assertEquals("Vorbis · 44.1 kHz · Stereo · 128 kbps", nerdStatsLine(null, 128))
    }
}
