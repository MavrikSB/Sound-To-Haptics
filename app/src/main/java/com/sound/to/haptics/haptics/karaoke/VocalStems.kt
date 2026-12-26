package com.sound.to.haptics.haptics.karaoke

import com.sound.to.haptics.haptics.automix.VocalTracker
import com.sound.to.haptics.haptics.karaoke.StemSeparator.Companion.BASS
import com.sound.to.haptics.haptics.karaoke.StemSeparator.Companion.BINS
import com.sound.to.haptics.haptics.karaoke.StemSeparator.Companion.CHANNELS
import com.sound.to.haptics.haptics.karaoke.StemSeparator.Companion.DRUMS
import com.sound.to.haptics.haptics.karaoke.StemSeparator.Companion.OTHER
import com.sound.to.haptics.haptics.karaoke.StemSeparator.Companion.VOCALS

fun vocalStems(mask: VocalTracker.VocalMask, frames: Int): StemSeparator.Stems {
    require(mask.bins == BINS) { "vocal mask has ${mask.bins} bins, the stems $BINS" }
    val values = ByteArray(StemSeparator.STEMS * CHANNELS * BINS * frames)
    val shared = minOf(frames, mask.frames)
    for (channel in 0 until CHANNELS) {
        for (bin in 0 until BINS) {
            val from = (channel * BINS + bin) * mask.frames
            fun row(stem: Int) = ((stem * CHANNELS + channel) * BINS + bin) * frames
            val vocals = row(VOCALS)
            val drums = row(DRUMS)
            val bass = row(BASS)
            val other = row(OTHER)
            for (frame in 0 until frames) {
                val voice = if (frame < shared) mask.values[from + frame].toInt() and 0xFF else 0
                val rest = ((255 - voice) / 3).toByte()
                values[vocals + frame] = voice.toByte()
                values[drums + frame] = rest
                values[bass + frame] = rest
                values[other + frame] = rest
            }
        }
    }
    return StemSeparator.Stems(values, frames)
}
