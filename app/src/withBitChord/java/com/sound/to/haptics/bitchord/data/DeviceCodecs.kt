package com.sound.to.haptics.bitchord.data

import android.media.MediaCodecList

object DeviceCodecs {
    val playsDolbyAtmos: Boolean by lazy {
        runCatching {
            MediaCodecList(MediaCodecList.ALL_CODECS).codecInfos.any { info ->
                !info.isEncoder && info.supportedTypes.any { it.equals("audio/eac3-joc", true) || it.equals("audio/eac3", true) }
            }
        }.getOrDefault(false)
    }
}
