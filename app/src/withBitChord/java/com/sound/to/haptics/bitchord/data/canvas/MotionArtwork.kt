package com.sound.to.haptics.bitchord.data.canvas

import com.sound.to.haptics.bitchord.data.DebugLog as Log
import com.sound.to.haptics.bitchord.data.Http
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request
import java.util.Base64
import java.util.Locale

data class MotionArtwork(
    val url: String,
    val fallbackUrl: String? = null,
    val title: String? = null,
    val artist: String? = null,
) {
    fun matches(wantTitle: String, wantArtist: String): Boolean {
        val credited = artist?.normalizeForMatch().orEmpty()
        if (credited.isNotBlank()) {
            val wanted = splitArtists(wantArtist)
            if (wanted.none { credited.contains(it) || it.contains(credited) }) return false
        }
        val got = title?.normalizeForMatch().orEmpty()
        if (got.isNotBlank()) {
            val want = wantTitle.normalizeForMatch()
            if (!(got.contains(want) || want.contains(got))) return false
        }
        return true
    }
}

internal fun String.normalizeForMatch(): String = lowercase(Locale.ROOT)
    .replace(Regex("""\(.*?\)|\[.*?]"""), " ")
    .replace(Regex("""[^\p{L}\p{N}]+"""), " ")
    .trim()

internal fun splitArtists(credit: String): List<String> = credit
    .split(Regex("""\s*(?:,|&|/|\bfeat\.?|\bft\.?|\bx\b|\band\b)\s*""", RegexOption.IGNORE_CASE))
    .map { it.normalizeForMatch() }
    .filter { it.isNotBlank() }
    .distinct()

internal fun cleanTrackText(text: String): String = text.replace(TRACK_NOISE, " ")
    .substringBefore(" | ")
    .replace(Regex("\\s+"), " ")
    .trim()
    .ifBlank { text }

private val TRACK_NOISE = Regex(
    """\((?:from|official|lyrical|video|audio)[^)]*\)|\[[^]]*]|""" +
        """\b(?:official (?:video|audio|music video)|lyrical|full song|4k video)\b""",
    RegexOption.IGNORE_CASE,
)

private const val BROWSER_UA =
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Safari/537.36"

private val json = Json { ignoreUnknownKeys = true; isLenient = true }

private fun httpGet(url: String, headers: Map<String, String> = emptyMap()): Pair<Int, String?> {
    val request = Request.Builder().url(url).apply { headers.forEach { (k, v) -> header(k, v) } }.build()
    return runCatching {
        Http.client.newCall(request).execute().use { r -> r.code to if (r.isSuccessful) r.body.string() else null }
    }.getOrDefault(-1 to null)
}

object MotionArtworkRepository {
    private const val TAG = "MotionArtwork"
    private const val CACHE_SIZE = 64
    private val lock = Mutex()
    private val cache = object : LinkedHashMap<String, MotionArtwork?>(CACHE_SIZE, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, MotionArtwork?>) = size > CACHE_SIZE
    }

    fun cached(videoId: String): MotionArtwork? = synchronized(cache) { cache[videoId] }

    suspend fun forSong(videoId: String, title: String, artist: String): MotionArtwork? = lock.withLock {
        synchronized(cache) { if (cache.containsKey(videoId)) return@withLock cache[videoId] }
        val cleanTitle = cleanTrackText(title)
        val cleanArtist = cleanTrackText(artist)
        if (cleanTitle.isBlank() || cleanArtist.isBlank()) return@withLock null
        val found = withContext(Dispatchers.IO) {
            listOf<() -> MotionArtwork?>(
                { AppleMotion.search(cleanTitle, cleanArtist) },
                { TidalMotion.search(cleanTitle, cleanArtist) },
                { CommunityMotion.search(cleanTitle, cleanArtist) },
            ).firstNotNullOfOrNull { source ->
                runCatching { source() }.onFailure { Log.d(TAG, "source failed: ${it.message}") }.getOrNull()
                    ?.takeIf { it.matches(cleanTitle, cleanArtist) }
            }
        }
        synchronized(cache) { cache[videoId] = found }
        found
    }
}

internal object AppleMotion {
    private const val AMP = "https://amp-api.music.apple.com/v1/catalog"
    private const val WEB_PLAYER = "https://music.apple.com/us/browse"
    private const val MIN_SCORE = 12
    private const val TOKEN_RETRY_MS = 30L * 60 * 1000
    private val storefront: String by lazy {
        Locale.getDefault().country.takeIf { it.length == 2 }?.lowercase(Locale.ROOT) ?: "us"
    }
    private var cachedToken: String? = null
    private var tokenExpiresAtMs = 0L
    private var retryTokenAfterMs = 0L
    private val rejected = mutableSetOf<String>()

    fun search(title: String, artist: String): MotionArtwork? {
        val bearer = token() ?: return null
        val term = if (title.contains(artist, ignoreCase = true)) title else "$artist $title"
        val url = "$AMP/$storefront/search".toHttpUrl().newBuilder()
            .addQueryParameter("term", term)
            .addQueryParameter("types", "songs")
            .addQueryParameter("limit", "10")
            .addQueryParameter("extend", "editorialVideo")
            .addQueryParameter("include", "albums")
            .build().toString()
        val body = get(url, bearer) ?: return null
        val hits = runCatching {
            json.parseToJsonElement(body).jsonObject["results"]?.jsonObject?.get("songs")?.jsonObject?.get("data")?.jsonArray
        }.getOrNull() ?: return null
        val ranked = hits.mapNotNull { hit ->
            val song = hit as? JsonObject ?: return@mapNotNull null
            score(song, title, artist)?.let { it to song }
        }.sortedByDescending { it.first }
        for ((score, song) in ranked) {
            if (score < MIN_SCORE) break
            val attributes = song["attributes"]?.jsonObject ?: continue
            val songName = attributes.text("name")
            val songArtist = attributes.text("artistName")
            attributes["editorialVideo"]?.jsonObject?.let { video ->
                motionUrls(video)?.let { (primary, alternate) -> return MotionArtwork(primary, alternate, songName, songArtist) }
            }
            val albumId = albumId(song) ?: continue
            fetchAlbum(albumId, bearer, songName, songArtist)?.let { return it }
        }
        return null
    }

    private fun JsonObject.text(key: String): String? = this[key]?.jsonPrimitive?.contentOrNull

    private fun score(song: JsonObject, title: String, artist: String): Int? {
        val attributes = song["attributes"]?.jsonObject ?: return null
        val hitName = attributes.text("name").orEmpty()
        val hitArtist = attributes.text("artistName").orEmpty()
        val hitAlbum = attributes.text("albumName").orEmpty()
        if (isCompilation(hitName) || isCompilation(hitAlbum)) return null
        val wanted = splitArtists(artist)
        val credited = splitArtists(hitArtist)
        if (wanted.isEmpty() || credited.isEmpty()) return null
        if (!wanted.all { want -> credited.any { it == want } }) return null
        val wantTitle = title.normalizeForMatch()
        val hitTitle = hitName.normalizeForMatch()
        var score = 10 + when {
            hitTitle == wantTitle -> 15
            hitTitle.contains(wantTitle) || wantTitle.contains(hitTitle) -> 7
            else -> -10
        }
        for (word in EDITION_WORDS) {
            val inWanted = title.contains(word, ignoreCase = true)
            val inHit = hitName.contains(word, ignoreCase = true)
            if (inWanted && inHit) score += 5 else if (inHit) score -= 3
        }
        return score
    }

    private val EDITION_WORDS = listOf("deluxe", "expanded", "remastered", "remix", "version", "edit", "mix", "bonus")
    private val COMPILATION_MARKERS = listOf("playlist", "set list", "essentials", "dj mix", "mixed", "apple music", "today's hits", "session")

    private fun isCompilation(name: String): Boolean = name.lowercase(Locale.ROOT).let { lower -> COMPILATION_MARKERS.any { lower.contains(it) } }

    private fun albumId(song: JsonObject): String? {
        val related = song["relationships"]?.jsonObject?.get("albums")?.jsonObject?.get("data")?.jsonArray?.firstOrNull()
            ?.jsonObject?.text("id")
        if (related != null) return related.takeUnless { it.startsWith("pl.") }
        val url = song["attributes"]?.jsonObject?.text("url") ?: return null
        return url.substringAfter("/album/", "").substringBefore("?").substringAfterLast("/")
            .takeIf { it.isNotBlank() && it.all(Char::isDigit) }
    }

    private fun fetchAlbum(albumId: String, bearer: String, songTitle: String?, songArtist: String?): MotionArtwork? {
        val url = "$AMP/$storefront/albums/$albumId".toHttpUrl().newBuilder()
            .addQueryParameter("extend", "editorialVideo").build().toString()
        val body = get(url, bearer) ?: return null
        val album = runCatching { json.parseToJsonElement(body).jsonObject["data"]?.jsonArray?.firstOrNull()?.jsonObject }.getOrNull() ?: return null
        val attributes = album["attributes"]?.jsonObject ?: return null
        if (isCompilation(attributes.text("name").orEmpty())) return null
        val video = attributes["editorialVideo"]?.jsonObject ?: return null
        val (primary, alternate) = motionUrls(video) ?: return null
        return MotionArtwork(primary, alternate, songTitle, songArtist ?: attributes.text("artistName"))
    }

    private fun link(video: JsonObject, key: String): String? = video[key]?.jsonObject?.let { asset ->
        asset.text("video") ?: asset.text("videoUrl") ?: asset.text("hlsUrl") ?: asset.text("url")
    }?.takeIf { it.isNotBlank() }

    private fun motionUrls(video: JsonObject): Pair<String, String?>? {
        val tall = link(video, "motionDetailTall") ?: link(video, "motionTallVideo3x4")
        val square = link(video, "motionDetailSquare") ?: link(video, "motionSquareVideo1x1")
        val raw = link(video, "motionDetailRaw")
        val primary = tall ?: square ?: raw ?: return null
        return primary to listOfNotNull(square, raw, tall).firstOrNull { it != primary }
    }

    @Synchronized
    private fun token(): String? {
        val now = System.currentTimeMillis()
        cachedToken?.let { if (now < tokenExpiresAtMs - 60_000) return it }
        if (now < retryTokenAfterMs) return null
        val headers = mapOf("User-Agent" to BROWSER_UA)
        val html = httpGet(WEB_PLAYER, headers).second
        val scripts = html?.let {
            Regex("""/assets/index(?:-legacy)?[~-][A-Za-z0-9_-]+\.js""").findAll(it).map(MatchResult::value).distinct().toList()
        }.orEmpty()
        for (path in scripts) {
            val script = httpGet("https://music.apple.com$path", headers).second ?: continue
            val candidates = Regex("""ey[A-Za-z0-9_-]+\.ey[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+""").findAll(script)
                .map(MatchResult::value).distinct().filter { it !in rejected }
                .mapNotNull { jwt -> expiry(jwt)?.let { jwt to it } }
                .filter { it.second > now }.toList()
            if (candidates.isEmpty()) continue
            val (jwt, expiresAt) = candidates.firstOrNull { isWebPlayerToken(it.first) } ?: candidates.first()
            cachedToken = jwt
            tokenExpiresAtMs = expiresAt
            return jwt
        }
        retryTokenAfterMs = now + TOKEN_RETRY_MS
        return null
    }

    private fun get(url: String, bearer: String): String? {
        val (code, body) = httpGet(
            url,
            mapOf("Authorization" to "Bearer $bearer", "Origin" to "https://music.apple.com", "Referer" to "https://music.apple.com/", "User-Agent" to BROWSER_UA),
        )
        if (code == 401) synchronized(this) {
            rejected += bearer
            if (cachedToken == bearer) {
                cachedToken = null
                tokenExpiresAtMs = 0L
            }
        }
        return body
    }

    private fun decodePart(jwt: String, index: Int): String = String(Base64.getUrlDecoder().decode(jwt.split(".")[index]), Charsets.UTF_8)

    private fun isWebPlayerToken(jwt: String): Boolean = runCatching {
        decodePart(jwt, 0).contains("WebPlayKid") || decodePart(jwt, 1).contains("AMPWebPlay")
    }.getOrDefault(false)

    private fun expiry(jwt: String): Long? = runCatching {
        Regex("\"exp\"\\s*:\\s*(\\d+)").find(decodePart(jwt, 1))?.groupValues?.get(1)?.toLong()?.times(1000)
    }.getOrNull()
}

internal object TidalMotion {
    private const val SEARCH = "https://api.tidal.com/v1/search"
    private const val EMBED_TOKEN = "vNVdglQOjFJJGG2U"
    private val countryCode: String by lazy {
        Locale.getDefault().country.takeIf { it.length == 2 }?.uppercase(Locale.ROOT) ?: "US"
    }

    fun search(title: String, artist: String): MotionArtwork? {
        val url = SEARCH.toHttpUrl().newBuilder()
            .addQueryParameter("query", "$artist $title")
            .addQueryParameter("limit", "10")
            .addQueryParameter("types", "TRACKS")
            .addQueryParameter("countryCode", countryCode)
            .build().toString()
        val body = httpGet(url, mapOf("X-Tidal-Token" to EMBED_TOKEN, "User-Agent" to BROWSER_UA)).second ?: return null
        val items = runCatching { json.parseToJsonElement(body).jsonObject["tracks"]?.jsonObject?.get("items")?.jsonArray }.getOrNull() ?: return null
        for (item in items) {
            val track = item as? JsonObject ?: continue
            val trackTitle = track["title"]?.jsonPrimitive?.contentOrNull ?: continue
            val artists = track["artists"]?.jsonArray?.mapNotNull { it.jsonObject["name"]?.jsonPrimitive?.contentOrNull }.orEmpty()
            if (trackTitle.normalizeForMatch() != title.normalizeForMatch()) continue
            val wanted = splitArtists(artist)
            val credited = artists.map { it.normalizeForMatch() }.filter { it.isNotBlank() }
            if (wanted.isEmpty() || credited.isEmpty() || !wanted.all { want -> credited.any { it == want } }) continue
            val cover = track["album"]?.jsonObject?.get("videoCover")?.jsonPrimitive?.contentOrNull
            val videoUrl = cover?.let(::coverUrl) ?: continue
            return MotionArtwork(videoUrl, title = trackTitle, artist = artists.joinToString(", ").ifBlank { null })
        }
        return null
    }

    fun coverUrl(id: String): String? {
        val parts = id.split("-")
        if (parts.size != 5) return null
        return "https://resources.tidal.com/videos/${parts.joinToString("/")}/1280x1280.mp4"
    }
}

internal object CommunityMotion {
    private const val MANIFEST = "https://vivimusicanvas.mkmdevilmi.workers.dev/canvas.json"
    private const val TTL_MS = 30L * 60 * 1000

    private data class Entry(val song: String, val artist: String, val url: String)

    @Volatile private var entries: List<Entry> = emptyList()
    @Volatile private var fetchedAtMs = 0L

    fun search(title: String, artist: String): MotionArtwork? {
        val wantTitle = title.normalizeForMatch()
        val wantArtist = artist.normalizeForMatch()
        val hit = manifest().firstOrNull { entry ->
            val song = entry.song.normalizeForMatch()
            val credited = entry.artist.normalizeForMatch()
            song.isNotBlank() && (wantTitle.contains(song) || song.contains(wantTitle)) &&
                credited.isNotBlank() && (wantArtist.contains(credited) || credited.contains(wantArtist))
        } ?: return null
        return MotionArtwork(hit.url, title = hit.song, artist = hit.artist)
    }

    @Synchronized
    private fun manifest(): List<Entry> {
        val now = System.currentTimeMillis()
        if (now - fetchedAtMs < TTL_MS) return entries
        fetchedAtMs = now
        val body = httpGet(MANIFEST, mapOf("User-Agent" to BROWSER_UA)).second ?: return entries
        val parsed = runCatching {
            json.parseToJsonElement(body).jsonObject["items"]?.jsonArray?.mapNotNull { item ->
                val obj = item.jsonObject
                Entry(
                    song = obj["song"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null,
                    artist = obj["artist"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null,
                    url = obj["url"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null,
                )
            }
        }.getOrNull().orEmpty()
        if (parsed.isNotEmpty()) entries = parsed
        return entries
    }
}
