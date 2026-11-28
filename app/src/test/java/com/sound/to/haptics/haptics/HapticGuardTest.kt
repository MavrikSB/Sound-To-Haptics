package com.sound.to.haptics.haptics

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HapticGuardTest {
    @Test
    fun restartsOnlyWhilePlaying() {
        assertTrue(HapticGuard.shouldRekick(playing = true, sinceLastMs = 10_000))
        assertFalse(HapticGuard.shouldRekick(playing = false, sinceLastMs = 10_000))
    }

    @Test
    fun doesNotRestartTwiceInQuickSuccession() {
        assertFalse(HapticGuard.shouldRekick(playing = true, sinceLastMs = 400))
    }
}
