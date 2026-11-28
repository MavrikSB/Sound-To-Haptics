package com.sound.to.haptics.haptics

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class HapticLayoutTest {
    private fun temp(bytes: ByteArray) = File.createTempFile("layout", ".ogg").apply { writeBytes(bytes); deleteOnExit() }

    @Test
    fun taggedFileIsCurrent() {
        val body = ByteArray(5000) { 7 } + "HAPTIC_LAYOUT=LRH".toByteArray() + ByteArray(5000)
        assertTrue(HapticLayout.isCurrent(temp(body)))
    }

    @Test
    fun untaggedFileIsNotCurrent() {
        assertFalse(HapticLayout.isCurrent(temp(ByteArray(9000) { 1 } + "ANDROID_HAPTIC=1".toByteArray())))
    }

    @Test
    fun continuousTagIsSeparateFromTransientTag() {
        val continuous = temp(ByteArray(3000) + "HAPTIC_LAYOUT=LRM".toByteArray())
        assertTrue(HapticLayout.isContinuousCurrent(continuous))
        assertFalse(HapticLayout.isCurrent(continuous))
        assertFalse(HapticLayout.isContinuousCurrent(temp(ByteArray(3000) + "HAPTIC_LAYOUT=LRH".toByteArray())))
    }

    @Test
    fun continuousMotorChannelIsTheRightMusicChannel() {
        assertTrue(HapticLayout.CONTINUOUS_GRAPH.contains("[cd]pan=mono|c0=c1[ch]"))
    }

    @Test
    fun missingFileIsNotCurrent() {
        assertFalse(HapticLayout.isCurrent(File("does-not-exist.ogg")))
    }

    @Test
    fun hapticChannelIsWrittenLast() {
        assertTrue(HapticLayout.JOIN.endsWith("map=0.0-FL|0.1-FC|1.0-FR"))
    }
}
