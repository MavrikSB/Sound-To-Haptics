package com.sound.to.haptics.haptics.stems

enum class HapticLayer(val label: String) {
    DRUMS("Drums"),
}

data class TransientMix(
    val drums: Float = 1f,
) {
    operator fun get(layer: HapticLayer): Float = when (layer) {
        HapticLayer.DRUMS -> drums
    }

    fun with(layer: HapticLayer, value: Float): TransientMix = value.coerceIn(0f, 1f).let { v ->
        when (layer) {
            HapticLayer.DRUMS -> copy(drums = v)
        }
    }
}
