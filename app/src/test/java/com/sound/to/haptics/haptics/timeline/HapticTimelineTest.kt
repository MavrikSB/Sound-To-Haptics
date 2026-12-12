package com.sound.to.haptics.haptics.timeline

import com.sound.to.haptics.haptics.stems.NativeDsp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin

class HapticTimelineTest {
    private fun kicks(rate: Int, seconds: Int, everyMs: Int): FloatArray {
        val x = FloatArray(rate * seconds)
        var start = 500
        while (start < seconds * 1000 - 200) {
            val s0 = start * rate / 1000
            var phase = 0.0
            for (i in 0 until rate / 8) {
                val t = i.toDouble() / rate
                phase += 2 * Math.PI * (50 + 100 * exp(-t * 40)) / rate
                if (s0 + i < x.size) x[s0 + i] += (0.9 * exp(-t * 25) * sin(phase)).toFloat()
            }
            start += everyMs
        }
        return x
    }

    @Test
    fun rustTimelineRoundTrips() {
        val path = System.getProperty("sth.native.host")
        assumeTrue(path != null && File(path).exists() && NativeDsp.loadFrom(path))
        val bytes = NativeTransient.analyze(kicks(22050, 4, 500), null, null, null, 22050, false, HapticTimeline.SOURCE_DEVICE)
        assertNotNull(bytes)
        val timeline = HapticTimeline.parse(bytes!!)
        assertNotNull(timeline)
        timeline!!
        assertEquals(HapticTimeline.SOURCE_DEVICE, timeline.source)
        assertEquals(4000, timeline.durationMs)
        val expected = (500 until 3800 step 500).toList()
        assertEquals(expected.size, timeline.events.size)
        timeline.events.zip(expected).forEach { (e, t) ->
            assertTrue("event at ${e.timeMs} expected near $t", abs(e.timeMs - t) <= 8)
            assertEquals(HapticTimeline.Kind.KICK, e.kind)
        }
    }

    @Test
    fun malformedInputIsRejected() {
        assertNull(HapticTimeline.parse(ByteArray(0)))
        assertNull(HapticTimeline.parse("NOPE".toByteArray() + ByteArray(40)))
        val header = byteArrayOf('S'.code.toByte(), 'T'.code.toByte(), 'H'.code.toByte(), 'T'.code.toByte(), 1, 0, HapticTimeline.ALGO_VERSION.toByte(), 0, 0, 0, 0, 0, -24, 3, 0, 0)
        assertNull(HapticTimeline.parse(header + byteArrayOf(-1, -1, -1, 127) + ByteArray(8)))
        val empty = HapticTimeline.parse(header + ByteArray(8))
        assertNotNull(empty)
        assertEquals(1000, empty!!.durationMs)
        assertTrue(empty.events.isEmpty() && empty.textures.isEmpty())
    }
}
