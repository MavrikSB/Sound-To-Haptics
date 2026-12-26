package com.sound.to.haptics.bitchord

import android.content.Context
import com.sound.to.haptics.bitchord.data.YtMusicRepository

internal class ChristmasMusic(context: Context) {
    private class Source(val browseId: String, val shuffle: Boolean)

    private val prefs = context.applicationContext.getSharedPreferences("christmas_progress", Context.MODE_PRIVATE)
    private var loaded: Pair<Source, List<BitChordSongItem>>? = null

    suspend fun queue(): List<BitChordSongItem>? {
        val (source, songs) = loaded ?: load()?.also { loaded = it } ?: return null
        return if (source.shuffle) songs.shuffled() else songs.resumedAfter(prefs.getString(source.browseId, null))
    }

    fun onSongStarted(videoId: String) {
        val (source, songs) = loaded ?: return
        if (!source.shuffle && songs.any { it.videoId == videoId }) prefs.edit().putString(source.browseId, videoId).apply()
    }

    private suspend fun load(): Pair<Source, List<BitChordSongItem>>? {
        for (source in SOURCES) {
            var page = YtMusicRepository.browseSongs(source.browseId).getOrNull() ?: continue
            val songs = page.songs.toMutableList()
            while (songs.size < MAX_TRACKS) {
                page = page.continuation?.let { YtMusicRepository.moreSongs(it).getOrNull() } ?: break
                songs += page.songs
            }
            val items = songs.filter { it.videoId.isNotBlank() }.distinctBy { it.videoId }.map { it.toItem() }
            if (items.isNotEmpty()) return source to items
        }
        return null
    }

    companion object {
        const val LABEL = "Christmas Hits"
        private const val MAX_TRACKS = 2_000
        private val SOURCES = listOf(
            Source("VLPLyORnIW1xT6zGkZuHOleCkyUdTIlSQkS9", shuffle = false),
            Source("VLRDCLAK5uy_kOeihDkxwRjMxrIyvzrY3K-iUiWeaxZhY", shuffle = true),
        )
    }
}

internal fun List<BitChordSongItem>.resumedAfter(lastPlayed: String?): List<BitChordSongItem> {
    val next = indexOfFirst { it.videoId == lastPlayed } + 1
    return if (next == 0 || next >= size) this else drop(next) + take(next)
}
