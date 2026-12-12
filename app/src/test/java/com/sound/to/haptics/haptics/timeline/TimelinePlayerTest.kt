package com.sound.to.haptics.haptics.timeline

import com.sound.to.haptics.haptics.timeline.HapticTimeline.Kind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TimelinePlayerTest {
    private fun e(t: Int, k: Kind, strength: Float = 1f, sharp: Float = 0.5f) = HapticTimeline.Event(t, k, strength, sharp)

    @Test
    fun tapsAreNeverWeakerThanTheFloor() {
        val cues = TimelinePlayer.cues(listOf(e(0, Kind.KICK, 0.2f), e(500, Kind.SNARE, 1f)), vocalsOnly = false)
        assertEquals(listOf(0, 500), cues.map { it.timeMs })
        assertTrue(cues[0].strength >= 0.65f)
        assertEquals(1f, cues[1].strength, 1e-6f)
    }

    @Test
    fun aSungPhraseIsOneRumbleThatPausesForTaps() {
        val events = listOf(e(1000, Kind.VOCAL), e(1600, Kind.VOCAL), e(2000, Kind.KICK), e(2300, Kind.VOCAL))
        val cues = TimelinePlayer.cues(events, vocalsOnly = false)
        val rumbles = cues.filter { it.shape != null }
        assertEquals(listOf(1000, 2140), rumbles.map { it.timeMs })
        assertEquals((2000 - 15 - 1000) / 10 + 1, rumbles[0].shape!!.size)
        assertEquals(0f, rumbles[0].shape!!.last())
        assertEquals((2300 + 350 - 2140) / 10 + 1, rumbles[1].shape!!.size)
        assertEquals(listOf(1000, 2000, 2140), cues.map { it.timeMs })
    }

    @Test
    fun vocalsOnlyIgnoresTapsAndSplitsPhrasesOnLongGaps() {
        val events = listOf(e(0, Kind.VOCAL), e(500, Kind.VOCAL), e(3000, Kind.VOCAL), e(600, Kind.KICK))
        val cues = TimelinePlayer.cues(events, vocalsOnly = true)
        assertEquals(listOf(0, 3000), cues.map { it.timeMs })
        assertTrue(cues.all { it.shape != null })
    }

    @Test
    fun deepVoicesWobbleMoreThanHighOnes() {
        fun swing(pitch: Float): Float {
            val shape = TimelinePlayer.rumble(listOf(e(0, Kind.VOCAL, 0.8f, pitch), e(1000, Kind.VOCAL, 0.8f, pitch)), 0, 1000, 1350, 60)
            val body = shape.copyOfRange(10, 90)
            return body.max() - body.min()
        }
        assertTrue(swing(0f) > swing(1f) * 2)
        assertTrue(swing(1f) > 0f)
    }
}
