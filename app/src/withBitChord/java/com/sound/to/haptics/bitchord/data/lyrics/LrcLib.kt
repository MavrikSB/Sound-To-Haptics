package com.sound.to.haptics.bitchord.data.lyrics

import com.sound.to.haptics.bitchord.data.Http
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request
import kotlin.math.abs

object LrcLib {
    private const val BASE = "https://lrclib.net/api"
    private const val AGENT = "SoundToHaptics (BitChord port; https://github.com/kushagrasinghx/BitChord)"

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun lyrics(title: String, artist: String, durationMs: Long): Pair<List<LyricLine>, Boolean>? =
        withContext(Dispatchers.IO) {
            val cleanTitle = title.clean()
            val cleanArtist = artist.clean()
            val seconds = (durationMs / 1000).toInt()
            val hit = runCatching { exactMatch(cleanTitle, cleanArtist, seconds) }.getOrNull()
                ?: runCatching { bestSearchHit(cleanTitle, cleanArtist, seconds) }.getOrNull()
                ?: return@withContext null
            hit.str("syncedLyrics")?.let(LyricsRepository::parseLrc)?.takeIf { it.isNotEmpty() }
                ?.let { return@withContext it to true }
            hit.str("plainLyrics")?.lineSequence()?.map(String::trim)?.filter(String::isNotEmpty)
                ?.map { LyricLine(0L, it) }?.toList()?.takeIf { it.isNotEmpty() }
                ?.let { it to false }
        }

    private fun exactMatch(title: String, artist: String, seconds: Int): JsonObject? {
        val url = "$BASE/get".toHttpUrl().newBuilder()
            .addQueryParameter("track_name", title)
            .addQueryParameter("artist_name", artist)
            .apply { if (seconds > 0) addQueryParameter("duration", seconds.toString()) }
            .build()
        return get(url.toString())?.let { json.parseToJsonElement(it) as? JsonObject }
    }

    private fun bestSearchHit(title: String, artist: String, seconds: Int): JsonObject? {
        val url = "$BASE/search".toHttpUrl().newBuilder()
            .addQueryParameter("track_name", title)
            .addQueryParameter("artist_name", artist)
            .build()
        val hits = get(url.toString())?.let { json.parseToJsonElement(it) as? JsonArray } ?: return null
        val candidates = hits.mapNotNull { it as? JsonObject }
            .filter { !it.str("syncedLyrics").isNullOrBlank() || !it.str("plainLyrics").isNullOrBlank() }
        return candidates.minWithOrNull(
            compareBy<JsonObject> { if (it.str("syncedLyrics").isNullOrBlank()) 1 else 0 }
                .thenBy { abs((it["duration"]?.jsonPrimitive?.doubleOrNull ?: 0.0) - seconds) },
        )
    }

    private fun get(url: String): String? {
        val request = Request.Builder().url(url).header("User-Agent", AGENT).build()
        Http.client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            return response.body.string()
        }
    }

    private fun JsonObject.str(key: String): String? = this[key]?.jsonPrimitive?.contentOrNull

    private val NOISE = Regex(
        """\((?:from|feat\.?|official|lyrical|video|audio|remix)[^)]*\)|\[[^]]*]|""" +
            """\b(?:official (?:video|audio|music video)|lyrical|full song|4k video)\b""",
        RegexOption.IGNORE_CASE,
    )

    private fun String.clean(): String = this
        .replace(NOISE, " ")
        .substringBefore(" | ")
        .replace(Regex("\\s+"), " ")
        .trim()
        .ifBlank { this }
}
