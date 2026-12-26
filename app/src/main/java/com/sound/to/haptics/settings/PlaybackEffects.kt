package com.sound.to.haptics.settings

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.audiofx.Equalizer
import android.os.Handler
import android.os.Looper

data class EqInfo(val centersHz: List<Int>, val minMb: Int, val maxMb: Int, val presets: List<String>)

object SessionEffects {
    private var session = 0
    private var spatial = false
    private var equalizer: Equalizer? = null

    @Suppress("DEPRECATION")
    private var virtualizer: android.media.audiofx.Virtualizer? = null

    @Synchronized
    fun attach(sessionId: Int, withSpatial: Boolean) {
        session = sessionId
        spatial = withSpatial
        apply()
    }

    @Suppress("DEPRECATION")
    @Synchronized
    fun apply() {
        runCatching { equalizer?.release() }
        equalizer = null
        runCatching { virtualizer?.release() }
        virtualizer = null
        if (session == 0) return
        val s = AppSettings.state.value
        if (s.eqEnabled) {
            equalizer = runCatching {
                Equalizer(0, session).apply {
                    if (s.eqPreset in 0 until numberOfPresets) {
                        usePreset(s.eqPreset.toShort())
                    } else {
                        val range = bandLevelRange
                        s.eqBands.take(numberOfBands.toInt()).forEachIndexed { band, level ->
                            setBandLevel(band.toShort(), level.coerceIn(range[0].toInt(), range[1].toInt()).toShort())
                        }
                    }
                    enabled = true
                }
            }.getOrNull()
        }
        if (spatial && s.spatialAudio) {
            virtualizer = runCatching {
                android.media.audiofx.Virtualizer(0, session).apply {
                    if (strengthSupported) setStrength(750)
                    enabled = true
                }
            }.getOrNull()
        }
    }

    @Synchronized
    fun detach(sessionId: Int) {
        if (sessionId != session) return
        session = 0
        apply()
    }

    fun info(context: Context, sessionId: Int): EqInfo? {
        val id = sessionId.takeIf { it != 0 }
            ?: (context.getSystemService(Context.AUDIO_SERVICE) as AudioManager).generateAudioSessionId()
        return runCatching {
            val probe = Equalizer(-1, id)
            try {
                EqInfo(
                    centersHz = (0 until probe.numberOfBands).map { probe.getCenterFreq(it.toShort()) / 1000 },
                    minMb = probe.bandLevelRange[0].toInt(),
                    maxMb = probe.bandLevelRange[1].toInt(),
                    presets = (0 until probe.numberOfPresets).map { probe.getPresetName(it.toShort()) },
                )
            } finally {
                probe.release()
            }
        }.getOrNull()
    }

    fun presetLevels(context: Context, preset: Int): List<Int> {
        val id = (context.getSystemService(Context.AUDIO_SERVICE) as AudioManager).generateAudioSessionId()
        return runCatching {
            val probe = Equalizer(-1, id)
            try {
                probe.usePreset(preset.toShort())
                (0 until probe.numberOfBands).map { probe.getBandLevel(it.toShort()).toInt() }
            } finally {
                probe.release()
            }
        }.getOrDefault(emptyList())
    }
}

object OutputDevices {
    private val bluetoothTypes = setOf(
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
        AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
        AudioDeviceInfo.TYPE_HEARING_AID,
        26,
        27,
    )
    private val usbTypes = setOf(AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_USB_HEADSET, AudioDeviceInfo.TYPE_USB_ACCESSORY)

    fun isBluetooth(device: AudioDeviceInfo): Boolean = device.isSink && device.type in bluetoothTypes

    fun isUsb(device: AudioDeviceInfo): Boolean = device.isSink && device.type in usbTypes

    fun usbDac(audioManager: AudioManager): AudioDeviceInfo? =
        audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).firstOrNull(::isUsb)

    fun preferredUsbDac(audioManager: AudioManager): AudioDeviceInfo? =
        if (AppSettings.state.value.preferUsbDac) usbDac(audioManager) else null

    fun describe(context: Context, routed: AudioDeviceInfo?): String {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val device = routed ?: am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
        val name = when {
            device == null -> "Phone speaker"
            device.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "Phone speaker"
            else -> device.productName?.toString()?.takeIf { it.isNotBlank() } ?: typeName(device.type)
        }
        val rate = device?.sampleRates?.maxOrNull()?.takeIf { it > 0 } ?: 44_100
        val encoding = when (device?.encodings?.firstOrNull()) {
            AudioFormat.ENCODING_PCM_FLOAT -> "32-bit float"
            AudioFormat.ENCODING_PCM_24BIT_PACKED -> "24-bit PCM"
            AudioFormat.ENCODING_PCM_32BIT -> "32-bit PCM"
            else -> "16-bit PCM"
        }
        return "MediaPlayer · $name · ${rate / 1000.0} kHz · $encoding"
    }

    private fun typeName(type: Int): String = when (type) {
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLUETOOTH_SCO, 26, 27 -> "Bluetooth"
        AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET -> "Wired headphones"
        AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_USB_HEADSET, AudioDeviceInfo.TYPE_USB_ACCESSORY -> "USB audio"
        AudioDeviceInfo.TYPE_HDMI -> "HDMI"
        else -> "Audio output"
    }

    private const val SETTLE_MS = 1_200L

    fun watch(
        context: Context,
        onBluetoothConnected: () -> Unit,
        onUsbChanged: () -> Unit,
        onBluetoothLost: () -> Unit = {},
        onBluetoothSettled: () -> Unit = {},
        onNoisy: () -> Unit = {},
    ): () -> Unit {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val known = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).map { it.id }.toMutableSet()
        val handler = Handler(Looper.getMainLooper())
        var connected = false
        val settle = Runnable {
            onBluetoothSettled()
            if (connected && AppSettings.state.value.autoPlayOnBluetooth) onBluetoothConnected()
            connected = false
        }
        fun changed() {
            handler.removeCallbacks(settle)
            handler.postDelayed(settle, SETTLE_MS)
        }
        val callback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
                val fresh = addedDevices.filter { known.add(it.id) }
                if (fresh.any(::isUsb)) onUsbChanged()
                if (fresh.any(::isBluetooth)) {
                    connected = true
                    changed()
                }
            }

            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
                removedDevices.forEach { known.remove(it.id) }
                if (removedDevices.any(::isUsb)) onUsbChanged()
                if (removedDevices.any(::isBluetooth)) {
                    connected = false
                    onBluetoothLost()
                    changed()
                }
            }
        }
        am.registerAudioDeviceCallback(callback, handler)
        val noisy = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) = onNoisy()
        }
        context.registerReceiver(noisy, IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY))
        return {
            context.unregisterReceiver(noisy)
            am.unregisterAudioDeviceCallback(callback)
            handler.removeCallbacks(settle)
        }
    }
}
