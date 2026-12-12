package com.sound.to.haptics.bitchord.data.smb

import com.sound.to.haptics.bitchord.data.model.Song
import com.sound.to.haptics.bitchord.data.remote.RemoteSong
import java.util.Locale

object SmbConfig {
    const val BROWSE_ID = "local:smb"
    const val DEFAULT_PORT = 445

    private val audioExtensions = setOf(
        "mp3", "m4a", "flac", "ogg", "opus", "aac", "wav", "wma", "aif", "aiff", "webm",
    )

    fun normalizeHost(raw: String): String = splitHostPort(raw).first

    fun splitHostPort(raw: String): Pair<String, Int> {
        val authority = raw.trim().removePrefix("smb://").removePrefix("\\\\")
            .substringBefore('/').substringBefore('\\')
        if (authority.startsWith("[")) {
            val host = authority.substringAfter('[').substringBefore(']').lowercase(Locale.ROOT)
            val port = authority.substringAfter("]:", "").toIntOrNull()
            return host to validPort(port)
        }
        val port = authority.substringAfterLast(':', "").takeIf { ':' in authority }?.toIntOrNull()
        val host = authority.substringBeforeLast(':').lowercase(Locale.ROOT).trim()
        return host to validPort(port)
    }

    private fun validPort(port: Int?): Int =
        if (port != null && port in 1..65535) port else DEFAULT_PORT

    fun isConfigured(host: String, share: String): Boolean =
        normalizeHost(host).isNotBlank() && share.trim().isNotBlank()

    fun isAudioFile(name: String): Boolean =
        name.substringAfterLast('.', "").lowercase(Locale.ROOT) in audioExtensions

    fun idFor(host: String, share: String, path: String): String =
        "smb:${normalizeHost(host)}/${share.trim().trim('/')}/${path.trim('/')}".trimEnd('/')

    fun isSmbId(videoId: String): Boolean = videoId.startsWith("smb:")

    fun relativePath(streamUrl: String, share: String): String? {
        val segments = streamUrl.removePrefix("smb://").split('/').filter { it.isNotBlank() }
        if (segments.size < 3) return null
        if (!segments[1].equals(share.trim().trim('/'), ignoreCase = true)) return null
        val path = segments.drop(2).joinToString("/").substringBefore('?').substringBefore('#')
        return path.takeIf { it.isNotBlank() }
    }

    fun pathOf(videoId: String, share: String): String? =
        if (isSmbId(videoId)) relativePath("smb://" + videoId.removePrefix("smb:"), share) else null

    fun songFor(host: String, share: String, path: String, albumName: String? = null): Song {
        val fileName = path.substringAfterLast('/').substringAfterLast('\\')
        return RemoteSong.build(
            videoId = idFor(host, share, path),
            streamUrl = "smb://${normalizeHost(host)}/${share.trim().trim('/')}/${path.trim('/')}",
            fileName = fileName,
            albumName = albumName,
            source = "SMB",
            browseId = BROWSE_ID,
        )
    }
}
