package com.sound.to.haptics.bitchord.data.sources

import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

object StreamContainer {
    const val HLS = "hls"
    const val DASH = "dash"

    private val declared = ConcurrentHashMap<String, String>()

    fun declare(url: String, transport: String) {
        val kind = transport.lowercase(Locale.ROOT).takeIf { it == HLS || it == DASH } ?: return
        if (declared.size >= MAX_REMEMBERED) declared.clear()
        declared[url] = kind
    }

    fun manifestOf(url: String): String? =
        declared[url] ?: when (url.substringBefore('?').substringAfterLast('.').lowercase(Locale.ROOT)) {
            "m3u8" -> HLS
            "mpd" -> DASH
            else -> null
        }

    fun isManifest(url: String) = manifestOf(url) != null

    private const val MAX_REMEMBERED = 64
}
