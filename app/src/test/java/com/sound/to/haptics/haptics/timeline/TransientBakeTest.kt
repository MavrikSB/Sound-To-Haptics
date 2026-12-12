package com.sound.to.haptics.haptics.timeline

import com.sound.to.haptics.haptics.timeline.HapticTimeline.Kind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.sin

class TransientBakeTest {
    private val rate = TransientBake.VOCAL_RATE

    private fun peak(x: FloatArray, fromMs: Int, toMs: Int) =
        (fromMs * rate / 1000 until toMs * rate / 1000).maxOf { abs(x[it]) }

    @Test
    fun kicksLandOnTheirBeatAndSilenceStaysSilent() {
        val out = TransientBake.render(FloatArray(0), listOf(HapticTimeline.Event(1000, Kind.KICK, 0.2f, 0.2f)), 3000, 1f)
        assertTrue(out.size >= 5000 * rate / 1000)
        assertEquals(0f, peak(out, 0, 999), 0f)
        assertTrue(peak(out, 1000, 1060) > 0.5f)
        assertEquals(0f, peak(out, 1200, 3000), 0f)
    }

    @Test
    fun vocalsFollowTheStemAndDuckUnderTaps() {
        val voice = FloatArray(3 * rate) { 0.3f * sin(2 * Math.PI * 200 * it / rate).toFloat() }
        val out = TransientBake.render(voice, listOf(HapticTimeline.Event(1500, Kind.SNARE, 1f, 0.7f), HapticTimeline.Event(1500, Kind.VOCAL, 1f, 0.5f)), 3000, 1f)
        assertTrue(peak(out, 200, 1400) in 0.6f..0.75f)
        val noTap = TransientBake.render(voice, emptyList(), 3000, 1f)
        assertTrue(peak(out, 1504, 1510) - peak(noTap, 1504, 1510) < 0.5f)
        assertEquals(0f, peak(TransientBake.render(voice, emptyList(), 3000, 0f), 0, 3000), 0f)
        val bleed = FloatArray(3 * rate) { 0.01f * sin(2 * Math.PI * 200 * it / rate).toFloat() }
        assertTrue(peak(TransientBake.render(bleed, emptyList(), 3000, 1f), 0, 3000) < 0.06f)
    }
}
