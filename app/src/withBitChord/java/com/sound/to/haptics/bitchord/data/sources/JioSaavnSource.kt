package com.sound.to.haptics.bitchord.data.sources

import com.sound.to.haptics.bitchord.data.TrackLog
import com.sound.to.haptics.bitchord.data.jiosaavn.JioSaavnService
import com.sound.to.haptics.bitchord.data.jiosaavn.prioritizeExplicit
import com.sound.to.haptics.bitchord.data.model.Song
import java.util.Locale

class JioSaavnSource(
    override val config: SourceConfig,
) : MusicSource, SourceRegistry.ConfigBacked {
    override val configId: String get() = config.id
    override val kind: SourceKind get() = SourceKind.JIOSAAVN
    override val displayName: String get() = config.label.ifBlank { SourceKind.JIOSAAVN.label }

    override suspend fun health(): SourceHealth = SourceHealth.Ok()

    override suspend fun search(
        query: String,
        limit: Int,
        waitForAll: Boolean,
        request: StreamRequest?,
    ): List<Song> {
        val results = prioritizeExplicit(JioSaavnService.searchSongs(query))
        return results.take(limit).map { raw ->
            val primaryArtists = raw.moreInfo.artistMap.primaryArtists.joinToString(", ") { it.name }
            Song(
                videoId = SourceRegistry.trackKey(config.id, raw.id),
                title = raw.title,
                artist = primaryArtists.ifBlank { "Unknown Artist" },
                albumName = raw.moreInfo.album.ifBlank { null },
                thumbnailUrl = raw.image
                    .replace(Regex("150x150|50x50"), "500x500")
                    .replace(Regex("^http://"), "https://"),
                durationText = raw.moreInfo.duration.toIntOrNull()?.let { seconds ->
                    String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60)
                },
                sourceQuality = "HIGH",
                isExplicit = raw.isExplicit,
            )
        }
    }

    override suspend fun stream(trackId: String, request: StreamRequest): SourceStream? {
        val stream = JioSaavnService.getStreamUrl(trackId)
        if (stream == null || stream.url.isBlank()) {
            TrackLog.w(TAG, "JioSaavn had no stream URL for $trackId")
            return null
        }
        if (stream.kbps != null && stream.kbps <= MIN_USABLE_KBPS) {
            TrackLog.w(TAG, "JioSaavn only offered ${stream.kbps}kbps for $trackId; not worth playing")
            return null
        }
        return SourceStream(url = stream.url, format = StreamFormat(codec = "mp4", kbps = stream.kbps))
    }

    private companion object {
        const val TAG = "BitChord"
        const val MIN_USABLE_KBPS = 96
    }
}
