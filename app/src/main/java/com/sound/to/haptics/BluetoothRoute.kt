package com.sound.to.haptics

import android.media.AudioDeviceInfo
import android.media.AudioManager
import com.sound.to.haptics.settings.OutputDevices

object BluetoothRoute {
    private val MEDIA_TYPES = listOf(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLE_HEADSET, 27, AudioDeviceInfo.TYPE_HEARING_AID)

    fun pick(types: List<Int>): Int? = MEDIA_TYPES.firstOrNull { it in types }

    fun mediaDevice(audioManager: AudioManager): AudioDeviceInfo? {
        val outputs = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        val type = pick(outputs.map { it.type }) ?: return null
        return outputs.first { it.type == type }
    }

    fun external(device: AudioDeviceInfo?): Boolean? =
        device?.let { OutputDevices.isBluetooth(it) || OutputDevices.isUsb(it) }
}
