package com.sound.to.haptics.bitchord.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

object ListenBrainz {
    private const val API = "https://api.listenbrainz.org/1"
    fun shouldScrobble(positionMs: Long, durationMs: Long, minSeconds: Int = 30, delayPercent: Int = 50, maxDelaySeconds: Int = 240): Boolean =
        durationMs > minSeconds * 1_000L && positionMs >= minOf(durationMs * delayPercent / 100, maxDelaySeconds * 1_000L)

    fun primaryArtist(credit: String): String =
        credit.split(Regex("""\s*(?:,|&|\bfeat\.?|\bft\.?|\bx\b)\s*""", RegexOption.IGNORE_CASE)).first().trim().ifBlank { credit }

    fun listenPayload(artist: String, title: String, listenedAtSec: Long, durationMs: Long): String =
        JSONObject()
            .put("listen_type", "single")
            .put(
                "payload",
                JSONArray().put(
                    JSONObject()
                        .put("listened_at", listenedAtSec)
                        .put(
                            "track_metadata",
                            JSONObject()
                                .put("artist_name", artist)
                                .put("track_name", title)
                                .put("additional_info", JSONObject().put("duration_ms", durationMs).put("submission_client", "Sound To Haptics")),
                        ),
                ),
            )
            .toString()

    suspend fun userFor(token: String): String? = withContext(Dispatchers.IO) {
        if (token.isBlank()) return@withContext null
        runCatching {
            val request = Request.Builder().url("$API/validate-token").header("Authorization", "Token ${token.trim()}").build()
            Http.client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                JSONObject(response.body.string()).takeIf { it.optBoolean("valid") }?.optString("user_name")?.takeIf { it.isNotBlank() }
            }
        }.getOrNull()
    }

    suspend fun submit(token: String, artist: String, title: String, listenedAtSec: Long, durationMs: Long): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val body = listenPayload(artist, title, listenedAtSec, durationMs).toRequestBody("application/json".toMediaType())
            val request = Request.Builder().url("$API/submit-listens").header("Authorization", "Token ${token.trim()}").post(body).build()
            Http.client.newCall(request).execute().use { it.isSuccessful }
        }.getOrDefault(false)
    }
}
