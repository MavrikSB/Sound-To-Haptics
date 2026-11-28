package com.sound.to.haptics.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RidgeCameraTest {
    private val camera = RidgeCamera()

    @Test
    fun faceOnGridCoversTheArtworkBox() {
        camera.aim(yawDeg = 0f, pitchDeg = 90f, scale = 500f, cx = 500f, cy = 500f)
        camera.project(-1f, 0f, -1f)
        assertEquals(0f, camera.x, 0.5f)
        assertEquals(1000f, camera.y, 0.5f)
        camera.project(1f, 0f, 1f)
        assertEquals(1000f, camera.x, 0.5f)
        assertEquals(0f, camera.y, 0.5f)
    }

    @Test
    fun raisedPointComesTowardTheViewer() {
        camera.aim(yawDeg = 0f, pitchDeg = 90f, scale = 500f, cx = 500f, cy = 500f)
        camera.project(1f, 0.5f, 0f)
        assertTrue(camera.k > 1f)
    }

    @Test
    fun turningAroundFlipsTheDrawOrder() {
        camera.aim(yawDeg = 0f, pitchDeg = 26f, scale = 1f, cx = 0f, cy = 0f)
        assertTrue(camera.backToFront)
        camera.aim(yawDeg = 180f, pitchDeg = 26f, scale = 1f, cx = 0f, cy = 0f)
        assertFalse(camera.backToFront)
    }
}
