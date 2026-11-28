package com.sound.to.haptics.debug

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.nio.ByteBuffer
import java.nio.ByteOrder

class StemLabTest {
    @get:Rule val tmp = TemporaryFolder()

    @Test
    fun wavWrapsThePcmWithAValidHeader() {
        val data = ByteArray(4000) { it.toByte() }
        val pcm = tmp.newFile("a.pcm").apply { writeBytes(data) }
        val wav = tmp.newFile("a.wav")
        StemLab.writeWav(pcm, wav)
        val bytes = wav.readBytes()
        assertEquals(44 + data.size, bytes.size)
        val h = ByteBuffer.wrap(bytes, 0, 44).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals("RIFF", String(bytes, 0, 4))
        assertEquals(36 + data.size, h.getInt(4))
        assertEquals("WAVE", String(bytes, 8, 4))
        assertEquals(2, h.getShort(22).toInt())
        assertEquals(44100, h.getInt(24))
        assertEquals(4, h.getShort(32).toInt())
        assertEquals(16, h.getShort(34).toInt())
        assertEquals(data.size, h.getInt(40))
        assertArrayEquals(data, bytes.copyOfRange(44, bytes.size))
    }

    @Test
    fun peaksAreTheLoudestSamplePer10msScaledToTheStem() {
        val frame = 441
        val bb = ByteBuffer.allocate(3 * frame * 4).order(ByteOrder.LITTLE_ENDIAN)
        for (f in 0 until 3) repeat(frame) { i ->
            val v = when (f) { 0 -> 0; 1 -> if (i == 7) -16384 else 100; else -> 8192 }
            bb.putShort(v.toShort()); bb.putShort(v.toShort())
        }
        val pcm = tmp.newFile("p.pcm").apply { writeBytes(bb.array()) }
        assertArrayEquals(floatArrayOf(0f, 1f, 0.5f), StemLab.peaks(pcm), 1e-3f)
    }
}
