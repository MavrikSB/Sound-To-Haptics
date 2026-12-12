package com.sound.to.haptics.haptics.stems

enum class HapticLayer(val label: String) {
    DRUMS("Drums"),
    BASS("Bass"),
    MELODY("Melody"),
}

data class TransientMix(
    val drums: Float = 1f,
    val bass: Float = 1f,
    val melody: Float = 0.6f,
) {
    operator fun get(layer: HapticLayer): Float = when (layer) {
        HapticLayer.DRUMS -> drums
        HapticLayer.BASS -> bass
        HapticLayer.MELODY -> melody
    }

    fun with(layer: HapticLayer, value: Float): TransientMix = value.coerceIn(0f, 1f).let { v ->
        when (layer) {
            HapticLayer.DRUMS -> copy(drums = v)
            HapticLayer.BASS -> copy(bass = v)
            HapticLayer.MELODY -> copy(melody = v)
        }
    }
}
