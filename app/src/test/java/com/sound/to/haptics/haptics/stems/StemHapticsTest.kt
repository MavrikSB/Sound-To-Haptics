package com.sound.to.haptics.haptics.stems

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI

class StemHapticsTest {
    @Test
    fun punchFeelsOnlyTheDrums() {
        fun graph(mix: TransientMix, strength: Float = 1f) =
            TransientTrack.hapticGraph("[in]", mix, strength, "[out]", TransientShaping.PUNCH)
        val full = graph(TransientMix())
        assertTrue(full, full.startsWith("[in]pan=mono|c0=c0,") && full.endsWith("[out]"))
        assertTrue(full, !full.contains("c0=c1") && !full.contains("amix"))
        assertTrue(full, full.contains("agate=threshold=0.003:ratio=2:range=0.3"))
        assertTrue(full, full.contains("volume=1.000,volume="))
        assertTrue(graph(TransientMix(drums = 0.25f)).contains("volume=0.250,"))
        assertTrue(full, full.endsWith("lowpass=f=180,lowpass=f=180,lowpass=f=180,lowpass=f=180[out]"))
        assertTrue(graph(TransientMix(), strength = 0.5f).contains("volume=0.60,alimiter"))
        assertEquals(TransientMix(drums = 1f), TransientMix())
    }

    @Test
    fun continuousChainRunsTheContinuousFiltersOnTheStems() {
        val g = TransientTrack.hapticGraph("[in]", TransientMix(drums = 0.5f), 1f, "[out]", TransientShaping.CONTINUOUS)
        assertTrue(g, g.startsWith("[in]pan=stereo|c0=0.500*c0|c1=0*c1[ts_m];[ts_m]lowpass=f=115,pan=mono|c0=0.6*c0+0.6*c1"))
        assertTrue(g, g.endsWith("alimiter=limit=0.95:attack=5:release=70[out]"))
    }

    @Test
    fun fftRoundTripsAndFindsATone() {
        val n = 4096
        val fft = Fft(n)
        val re = FloatArray(n) { kotlin.math.cos(2 * PI * 64 * it / n).toFloat() }
        val im = FloatArray(n)
        val original = re.copyOf()
        fft.transform(re, im)
        assertEquals(64, (0 until n / 2).maxByOrNull { re[it] * re[it] + im[it] * im[it] })
        fft.transform(re, im, inverse = true)
        for (i in 0 until n) assertEquals(original[i], re[i], 1e-3f)
    }

    @Test
    fun separatorWindowOverlapsToAConstantAndFramesCoverTheSong() {
        val w = StemSeparator.WINDOW
        for (i in 0 until StemSeparator.HOP) {
            var sum = 0f
            for (k in 0 until StemSeparator.N_FFT / StemSeparator.HOP) sum += w[i + k * StemSeparator.HOP].let { it * it }
            assertEquals(1.5f, sum, 1e-3f)
        }
        for (len in listOf(1L, 1024L, 44_100L, 10_000_000L)) {
            val frames = StemSeparator.frameCount(len)
            assertTrue((frames - 1) * StemSeparator.HOP + StemSeparator.N_FFT >= StemSeparator.PAD + len)
        }
    }
}
