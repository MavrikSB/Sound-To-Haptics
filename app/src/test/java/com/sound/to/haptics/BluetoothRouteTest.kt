package com.sound.to.haptics

import android.media.AudioDeviceInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BluetoothRouteTest {
    @Test
    fun prefersA2dpOverCallLink() {
        assertEquals(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, BluetoothRoute.pick(listOf(AudioDeviceInfo.TYPE_BLUETOOTH_SCO, AudioDeviceInfo.TYPE_BLUETOOTH_A2DP)))
    }

    @Test
    fun ignoresCallOnlyLink() {
        assertNull(BluetoothRoute.pick(listOf(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, AudioDeviceInfo.TYPE_BLUETOOTH_SCO)))
    }
}
