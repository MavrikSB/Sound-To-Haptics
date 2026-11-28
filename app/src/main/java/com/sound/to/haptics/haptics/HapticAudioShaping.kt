package com.sound.to.haptics.haptics

import java.util.Locale

object HapticAudioShaping {

    fun hapticGain(sensitivity: Float): String =
        "%.2f".format(Locale.US, sensitivity.coerceIn(0f, 1f) * 1.2f)

    fun lowpassHz(bassBoost: Float): Int =
        ((1f - bassBoost.coerceIn(0f, 1f)) * 70f + 60f).toInt()

    fun densityMix(density: Float): String =
        "%.2f".format(Locale.US, 0.5f + density.coerceIn(0f, 1f) * 0.15f)

    fun filterChain(
        sensitivity: Float,
        bassBoost: Float,
        density: Float,
        inputLabel: String,
        outputLabel: String,
    ): String {
        val gain = hapticGain(sensitivity)
        return "$inputLabel" +
            "lowpass=f=115,pan=mono|c0=0.6*c0+0.6*c1," +
            "bass=g=6.0:f=90:w=0.5," +
            "acompressor=threshold=0.10:ratio=4:attack=12:release=120:makeup=2.5,volume=$gain," +
            "alimiter=limit=0.95:attack=5:release=70" +
            outputLabel
    }

    fun analysisFilterChain(bassBoost: Float, density: Float, inputLabel: String, outputLabel: String): String {
        val lp = lowpassHz(bassBoost)
        val mix = densityMix(density)
        return "$inputLabel" +
            "lowpass=f=$lp,pan=mono|c0=${mix}*c0+${mix}*c1," +
            "aresample=44100:async=1,aformat=sample_fmts=s16:channel_layouts=mono" +
            outputLabel
    }
}
