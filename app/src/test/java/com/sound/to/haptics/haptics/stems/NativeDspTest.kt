package com.sound.to.haptics.haptics.stems

import com.sound.to.haptics.haptics.stems.StemSeparator.Companion.BINS
import com.sound.to.haptics.haptics.stems.StemSeparator.Companion.F
import com.sound.to.haptics.haptics.stems.StemSeparator.Companion.N_FFT
import com.sound.to.haptics.haptics.stems.StemSeparator.Companion.SPAN
import com.sound.to.haptics.haptics.stems.StemSeparator.Companion.T
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import kotlin.random.Random

class NativeDspTest {
    private val fft = Fft(N_FFT)

    @Before
    fun loadHostLibrary() {
        val path = System.getProperty("sth.native.host")
        assumeTrue(path != null && File(path).exists() && NativeDsp.loadFrom(path))
    }

    private fun music(seed: Int): FloatArray {
        val random = Random(seed)
        return FloatArray(2 * SPAN) { i ->
            val t = i % SPAN
            (0.4 * kotlin.math.sin(t * 0.031) + 0.2 * kotlin.math.sin(t * 0.0047 + i / SPAN) + 0.3 * (random.nextDouble() - 0.5)).toFloat()
        }
    }

    @Test
    fun rustSpectrogramMatchesKotlinBitForBit() {
        val frames = 40
        val x = music(7)
        val kotlinRe = FloatArray(2 * T * BINS)
        val kotlinIm = FloatArray(2 * T * BINS)
        val kotlinMag = FloatArray(2 * T * F)
        StemDsp.stftKotlin(fft, x, frames, kotlinRe, kotlinIm, kotlinMag, FloatArray(N_FFT), FloatArray(N_FFT))
        val rustRe = FloatArray(2 * T * BINS)
        val rustIm = FloatArray(2 * T * BINS)
        val rustMag = FloatArray(2 * T * F)
        assertTrue(StemDsp.stftNative(fft, x, frames, rustRe, rustIm, rustMag))
        assertArrayEquals(kotlinRe, rustRe, 0f)
        assertArrayEquals(kotlinIm, rustIm, 0f)
        assertArrayEquals(kotlinMag, rustMag, 0f)
    }

    @Test
    fun rustResynthesisMatchesKotlinBitForBit() {
        val frames = 40
        val stems = 2
        val re = FloatArray(2 * T * BINS)
        val im = FloatArray(2 * T * BINS)
        val mag = FloatArray(2 * T * F)
        StemDsp.stftKotlin(fft, music(11), frames, re, im, mag, FloatArray(N_FFT), FloatArray(N_FFT))
        val est = FloatArray(stems * 2 * T * F) { i -> if (i < 2 * T * F) mag[i] * 0.8f else mag[i - 2 * T * F].let { it * it * 0.01f } }
        val leftover = Random(3)
        val kotlinAcc = FloatArray(stems * 2 * SPAN) { leftover.nextFloat() * 0.01f }
        val rustAcc = kotlinAcc.copyOf()
        StemDsp.istftKotlin(fft, re, im, est, stems, frames, kotlinAcc, FloatArray(N_FFT), FloatArray(N_FFT))
        assertTrue(StemDsp.istftNative(fft, re, im, est, stems, frames, rustAcc))
        assertArrayEquals(kotlinAcc, rustAcc, 0f)
    }

    @Test
    fun rustRejectsMismatchedBuffers() {
        assertTrue(!StemDsp.stftNative(fft, FloatArray(100), 4, FloatArray(10), FloatArray(10), FloatArray(10)))
    }

    @Test
    fun timesAFullSlice() {
        val x = music(5)
        val re = FloatArray(2 * T * BINS)
        val im = FloatArray(2 * T * BINS)
        val mag = FloatArray(2 * T * F)
        val acc = FloatArray(2 * SPAN)
        val scratchRe = FloatArray(N_FFT)
        val scratchIm = FloatArray(N_FFT)
        repeat(2) {
            StemDsp.stftKotlin(fft, x, T, re, im, mag, scratchRe, scratchIm)
            StemDsp.stftNative(fft, x, T, re, im, mag)
        }
        val kotlinStart = System.nanoTime()
        StemDsp.stftKotlin(fft, x, T, re, im, mag, scratchRe, scratchIm)
        StemDsp.istftKotlin(fft, re, im, mag, 1, T, acc, scratchRe, scratchIm)
        val kotlinMs = (System.nanoTime() - kotlinStart) / 1_000_000
        val rustStart = System.nanoTime()
        StemDsp.stftNative(fft, x, T, re, im, mag)
        StemDsp.istftNative(fft, re, im, mag, 1, T, acc)
        val rustMs = (System.nanoTime() - rustStart) / 1_000_000
        println("STEM_DSP_TIMING kotlin=${kotlinMs}ms rust=${rustMs}ms per 12s slice")
    }
}
