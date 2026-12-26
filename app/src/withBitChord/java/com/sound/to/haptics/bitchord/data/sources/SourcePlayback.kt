package com.sound.to.haptics.bitchord.data.sources

import com.sound.to.haptics.bitchord.data.TrackLog
import com.sound.to.haptics.settings.AppSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File

object SourcePlayback {
    private const val TAG = "BitChord"

    const val PLAY_BUDGET_MS = 20_000L
    const val DOWNLOAD_BUDGET_MS = 85_000L
    private const val BACKSTOP_MS = 15_000L

    class Fetched(val file: File, val format: StreamFormat, val source: String)

    suspend fun fetch(
        dir: File,
        stem: String,
        title: String,
        artist: String,
        album: String?,
        durationMs: Long,
        ceilingKbps: Int,
        forDownload: Boolean,
        budgetMs: Long,
        onFound: () -> Unit = {},
    ): Fetched? {
        val request = SourceResolver.requestFor(ceilingKbps)
        if (request !is StreamRequest.Lossless || durationMs <= 0L || title.isBlank()) return null
        val sources = SourceRegistry.active(forDownload)
        if (sources.isEmpty()) return null
        val target = TrackMatcher.Target(title, artist, (durationMs / 1000).toInt(), album)
        return try {
            val stream = withTimeoutOrNull(budgetMs + BACKSTOP_MS) {
                SourceResolver.forDownload(
                    target,
                    request,
                    sources,
                    driftSec = AppSettings.state.value.trackLengthToleranceSec,
                    keep = SourceFiles::keepable,
                    budgetMs = budgetMs,
                )
            } ?: return null
            onFound()
            val source = stream.sourceConfigId?.let(SourceRegistry::config)?.displayName ?: "Source"
            Fetched(SourceFiles.download(stream, dir, stem), stream.format, source)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            TrackLog.w(TAG, "source fetch for '$title' failed, falling back to YouTube: ${e.message}")
            null
        }
    }
}
