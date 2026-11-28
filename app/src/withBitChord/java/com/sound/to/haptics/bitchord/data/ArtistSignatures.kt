package com.sound.to.haptics.bitchord.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale

data class ArtistSignature(val imageUrl: String, val aspect: Float, val format: String = "")

object ArtistSignatureRepository {
    private const val CACHE_SIZE = 64
    private const val MAX_BASE_URL_LENGTH = 500
    private const val DEFAULT_ASPECT = 2.5f

    private class Entry(val signature: ArtistSignature?)

    private val cache = object : LinkedHashMap<String, Entry>(CACHE_SIZE, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Entry>) = size > CACHE_SIZE
    }

    fun normalizeBaseUrl(raw: String): String = raw.trim().trimEnd('/').take(MAX_BASE_URL_LENGTH)

    fun isValidBaseUrl(baseUrl: String): Boolean {
        val base = normalizeBaseUrl(baseUrl)
        return base.startsWith("http://") || base.startsWith("https://")
    }

    fun effectiveBaseUrl(enabled: Boolean, baseUrl: String): String? =
        normalizeBaseUrl(baseUrl).takeIf { enabled && isValidBaseUrl(it) }

    fun cached(artistName: String, baseUrl: String?): ArtistSignature? {
        if (baseUrl.isNullOrEmpty()) return null
        val key = cacheKey(artistName, baseUrl) ?: return null
        return synchronized(cache) { cache[key] }?.signature
    }

    suspend fun signatureFor(artistName: String, baseUrl: String?): ArtistSignature? {
        if (baseUrl.isNullOrEmpty()) return null
        val key = cacheKey(artistName, baseUrl) ?: return null
        synchronized(cache) { cache[key] }?.let { return it.signature }
        val entry = withContext(Dispatchers.IO) { runCatching { lookup(artistName, baseUrl) }.getOrNull() } ?: return null
        synchronized(cache) { cache[key] = entry }
        return entry.signature
    }

    fun clear() = synchronized(cache) { cache.clear() }

    suspend fun checkHealth(baseUrl: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val base = normalizeBaseUrl(baseUrl)
            if (!isValidBaseUrl(base)) return@runCatching false
            Http.client.newCall(Request.Builder().url("$base/v1/health").get().build()).execute().use { it.isSuccessful }
        }.getOrDefault(false)
    }

    private fun cacheKey(artistName: String, baseUrl: String): String? {
        val name = artistName.normalized()
        return if (name.isEmpty()) null else "${normalizeBaseUrl(baseUrl)}\n$name"
    }

    private fun lookup(artistName: String, baseUrl: String): Entry? {
        val base = normalizeBaseUrl(baseUrl)
        if (!isValidBaseUrl(base)) return Entry(null)
        val url = "$base/v1/signatures?artist=${URLEncoder.encode(artistName, "UTF-8")}"
        Http.client.newCall(Request.Builder().url(url).get().build()).execute().use { response ->
            if (!response.isSuccessful) return null
            return Entry(parse(response.body.string()))
        }
    }

    internal fun parse(body: String): ArtistSignature? {
        val root = runCatching { JSONObject(body) }.getOrNull() ?: return null
        if (!root.has("signatures") && root.has("matches")) return null
        val signatures = root.optJSONArray("signatures") ?: return null
        var best: ArtistSignature? = null
        var bestScore = Int.MIN_VALUE
        var bestArea = -1L
        for (i in 0 until signatures.length()) {
            val sig = signatures.optJSONObject(i) ?: continue
            val url = extractUrl(sig) ?: continue
            val score = rank(sig, url)
            val area = extractArea(sig)
            if (best == null || score > bestScore || (score == bestScore && area > bestArea)) {
                bestScore = score
                bestArea = area
                best = ArtistSignature(url, extractAspect(sig), extractFormat(sig, url))
            }
        }
        return best
    }

    private fun extractFormat(sig: JSONObject, url: String): String {
        sig.optJSONObject("asset")?.optString("format")?.lowercase(Locale.ROOT)?.takeIf { it.isNotBlank() }?.let { return it }
        sig.optString("format").lowercase(Locale.ROOT).takeIf { it.isNotBlank() }?.let { return it }
        return url.substringBefore('?').substringAfterLast('.', "").lowercase(Locale.ROOT)
    }

    private fun rank(sig: JSONObject, url: String): Int {
        val license = when (sig.optJSONObject("license")?.optString("status").orEmpty().lowercase(Locale.ROOT)) {
            "known" -> 2
            "requires_review" -> 1
            else -> 0
        }
        val format = when (extractFormat(sig, url)) {
            "png" -> 2
            "webp", "jpg", "jpeg" -> 1
            else -> 0
        }
        val verification = when (sig.optString("verification").lowercase(Locale.ROOT)) {
            "artist_verified" -> 3
            "verified" -> 2
            "unverified" -> 1
            else -> 0
        }
        val panoramic = if (extractAspect(sig) >= 1.4f) 1 else 0
        return license * 1000 + format * 100 + verification * 10 + panoramic
    }

    private fun extractUrl(sig: JSONObject): String? {
        sig.optJSONObject("asset")?.optString("url")?.takeIf { it.startsWith("http") }?.let { return it }
        return listOf("asset", "url", "original_url", "originalUrl").map(sig::optString).firstOrNull { it.startsWith("http") }
    }

    private fun size(sig: JSONObject): Pair<Int, Int>? {
        val asset = sig.optJSONObject("asset")
        val w = sig.optInt("width").takeIf { it > 0 } ?: asset?.optInt("width")?.takeIf { it > 0 } ?: return null
        val h = sig.optInt("height").takeIf { it > 0 } ?: asset?.optInt("height")?.takeIf { it > 0 } ?: return null
        return w to h
    }

    private fun extractAspect(sig: JSONObject): Float = size(sig)?.let { (w, h) -> w.toFloat() / h } ?: DEFAULT_ASPECT

    private fun extractArea(sig: JSONObject): Long = size(sig)?.let { (w, h) -> w.toLong() * h } ?: 0L

    private fun String.normalized(): String =
        java.text.Normalizer.normalize(lowercase(Locale.ROOT), java.text.Normalizer.Form.NFD).filter { it.isLetterOrDigit() }
}
