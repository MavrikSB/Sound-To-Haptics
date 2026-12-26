package com.sound.to.haptics.haptics

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

object ChristmasTune {
    private const val BEAT_MS = 300
    private const val GAP_MS = 45L
    private const val LOW_NOTE = 62
    private const val HIGH_NOTE = 72
    private const val SOFTEST = 95
    private const val STRONGEST = 255

    private val notes = listOf(
        62 to 1f,
        67 to 1f, 67 to 0.5f, 69 to 0.5f, 67 to 0.5f, 66 to 0.5f,
        64 to 1f, 64 to 1f, 64 to 1f,
        69 to 1f, 69 to 0.5f, 71 to 0.5f, 69 to 0.5f, 67 to 0.5f,
        66 to 1f, 62 to 1f, 62 to 1f,
        71 to 1f, 71 to 0.5f, 72 to 0.5f, 71 to 0.5f, 69 to 0.5f,
        67 to 1f, 64 to 1f, 62 to 0.5f, 62 to 0.5f,
        64 to 1f, 69 to 1f, 66 to 1f,
        67 to 2f,
    )

    internal val timings: LongArray = notes.flatMap { (_, beats) -> listOf((beats * BEAT_MS).toLong() - GAP_MS, GAP_MS) }.toLongArray()

    internal val amplitudes: IntArray = notes.flatMap { (note, _) ->
        listOf(SOFTEST + (STRONGEST - SOFTEST) * (note - LOW_NOTE) / (HIGH_NOTE - LOW_NOTE), 0)
    }.toIntArray()

    fun play(context: Context) {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        val effect = VibrationEffect.createWaveform(timings, amplitudes, -1)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            vibrator.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(effect, AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build())
        }
    }
}
