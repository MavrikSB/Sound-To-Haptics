package com.sound.to.haptics.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class WaveSpectrumTest {
    private fun tone(hz: Double, rate: Int = 11_025, seconds: Int = 2) =
        ShortArray(rate * seconds) { (sin(2 * PI * hz * it / rate) * 12_000).toInt().toShort() }

    @Test
    fun lowToneLightsTheLeftOfTheRidge() {
        val row = WaveSpectrum(tone(80.0), 11_025).row(5)
        val loudest = row.indices.maxByOrNull { row[it] }!!
        assertTrue("peak at $loudest", loudest < WaveSpectrum.POINTS / 3)
    }

    @Test
    fun highToneLightsTheRightOfTheRidge() {
        val row = WaveSpectrum(tone(3_000.0), 11_025).row(5)
        val loudest = row.indices.maxByOrNull { row[it] }!!
        assertTrue("peak at $loudest", loudest > WaveSpectrum.POINTS * 2 / 3)
    }

    @Test
    fun beforeTheSongAndPastItsEndTheRidgeIsFlat() {
        val spectrum = WaveSpectrum(tone(200.0), 11_025)
        assertEquals(0f, spectrum.row(-3).maxOrNull()!!, 0f)
        assertEquals(0f, spectrum.row(10_000).maxOrNull()!!, 0f)
    }
}
