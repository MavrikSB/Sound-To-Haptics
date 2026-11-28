package com.sound.to.haptics.haptics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HapticLegSyncTest {
    @Test
    fun lateHapticsAreMovedForward() {
        assertEquals(250.0, HapticLegSync.correction(audioMs = 10_250.0, hapticMs = 10_000.0)!!, 0.001)
    }

    @Test
    fun earlyHapticsAreMovedBack() {
        assertEquals(-180.0, HapticLegSync.correction(audioMs = 5_000.0, hapticMs = 5_180.0)!!, 0.001)
    }

    @Test
    fun smallDriftIsLeftAlone() {
        assertNull(HapticLegSync.correction(audioMs = 5_000.0, hapticMs = 5_020.0))
    }
}
