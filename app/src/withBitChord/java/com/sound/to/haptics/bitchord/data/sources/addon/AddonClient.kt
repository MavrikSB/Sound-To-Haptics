package com.sound.to.haptics.bitchord.data.sources.addon

import com.sound.to.haptics.BuildConfig
import com.sound.to.haptics.bitchord.data.Http
import com.sound.to.haptics.bitchord.data.TrackLog
import com.sound.to.haptics.bitchord.data.sources.module.SharedCalls
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class AddonClient(rawBaseUrl: String, private val pickedQuality: String? = null) {
    val baseUrl: String = normalizeBase(rawBaseUrl)

    private val json = Json {
        isLenient = true
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
    }

    private val calls = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val manifests = SharedCalls<AddonManifest>(MANIFEST_TTL_MS, calls, ::logReuse)
    private val searches = SharedCalls<AddonSearchResponse>(SEARCH_TTL_MS, calls, ::logReuse)
    private val streams = SharedCalls<AddonStream>(STREAM_TTL_MS, calls, ::logReuse)

    private fun logReuse(line: String) = TrackLog.d(TAG, line)

    @Volatile
    private var quietUntilMs = 0L

    suspend fun manifest(): Result<AddonManifest> = manifests.get(
        key = baseUrl,
        describe = { "▶ addon manifest(${redact(baseUrl)})" },
    ) {
        fetch<AddonManifest>(manifestUrl(baseUrl)).mapCatching { manifest ->
            if (manifest.id.isBlank()) {
                throw AddonException("That URL answered, but not with an addon manifest")
            }
            if (!manifest.isPlayable) {
                val declared = manifest.resources.joinToString(", ")
                throw AddonException("This addon declares $declared — BitChord needs search")
            }
            manifest
        }.recoverCatching { failure ->
            if (failure is AddonNotFound) throw AddonException("No manifest at that URL")
            throw failure
        }
    }

    suspend fun probeSearch(): Result<Int> =
        fetch<AddonSearchResponse>(endpoint(listOf("search"), mapOf("q" to PROBE_QUERY)))
            .map { it.tracks.size }

    suspend fun search(query: String, tier: String): Result<List<AddonTrack>> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return Result.success(emptyList())
        val params = settingsFor(tier)
        return searches.get(
            key = keyOf(trimmed, params.toString()),
            describe = { "▶ addon search(${redact(baseUrl)}) q=\"$trimmed\" tier=$tier quality=${params[QUALITY_KEY]}" },
        ) {
            fetch<AddonSearchResponse>(endpoint(listOf("search"), params + ("q" to trimmed)))
        }.map { it.tracks }
    }

    suspend fun stream(trackId: String, tier: String): Result<AddonStream> {
        val params = settingsFor(tier)
        return streams.get(
            key = keyOf(trackId, params.toString()),
            describe = { "▶ addon stream(${redact(baseUrl)}) id=$trackId tier=$tier quality=${params[QUALITY_KEY]}" },
        ) {
            fetch<AddonStream>(endpoint(listOf("stream", trackId), params))
        }
    }

    private suspend fun settingsFor(tier: String): Map<String, String> {
        val manifest = manifest().getOrNull()
        val declared = manifest?.settings.orEmpty()
        val params = LinkedHashMap<String, String>()
        declared.forEach { setting ->
            val key = setting.key.takeIf { it.isNotBlank() } ?: return@forEach
            setting.defaultValue?.let { params[key] = it }
        }
        if (tier.isNotBlank()) {
            val options = declared.firstOrNull { it.key == QUALITY_KEY }
                ?.options.orEmpty()
                .mapNotNull { it.stringValue }
            val chosen = when {
                tier != TIER_LOSSLESS -> matchTier(tier, options)
                manifest == null -> pickedQuality
                else -> pickedQuality?.takeIf { it in options } ?: options.firstOrNull()
            }
            params[QUALITY_KEY] = chosen ?: tier
        }
        val atmosSetting = declared.firstOrNull { it.key == ATMOS_KEY }
        if (atmosSetting == null) {
            params.remove(ATMOS_KEY)
        } else {
            params[ATMOS_KEY] = atmosSetting.options
                .mapNotNull { it.stringValue }
                .firstOrNull { ATMOS_OFF.matches(it) }
                ?: ATMOS_NEVER
        }
        return params
    }

    private fun matchTier(tier: String, options: List<String>): String? {
        if (options.isEmpty()) return null
        options.firstOrNull { it.equals(tier, ignoreCase = true) }?.let { return it }
        val wanted = if (tier.equals(TIER_LOW, ignoreCase = true)) LOW_WORDS else HIGH_WORDS
        return options.firstOrNull { option -> wanted.any { it in option.lowercase() } }
            ?: options.first()
    }

    private fun endpoint(segments: List<String>, params: Map<String, String>): String {
        val base = baseUrl.toHttpUrlOrNull()
            ?: throw AddonException("That is not a usable address")
        val builder = base.newBuilder()
        segments.forEach(builder::addPathSegment)
        params.forEach { (key, value) -> builder.addQueryParameter(key, value) }
        return builder.build().toString()
    }

    private suspend inline fun <reified T> fetch(url: String): Result<T> =
        runCatching { json.decodeFromString<T>(body(url)) }
            .onFailure { failure ->
                if (failure is CancellationException) throw failure
                if (failure !is AddonNotFound) {
                    TrackLog.w(TAG, "  ✗ addon call failed ${redact(url)}: ${failure.message}")
                }
            }

    private suspend fun body(url: String): String = withContext(Dispatchers.IO) {
        var attempt = 0
        while (true) {
            while (true) {
                val waitMs = quietUntilMs - System.currentTimeMillis()
                if (waitMs <= 0) break
                if (waitMs > MAX_CALL_WAIT_MS) throw AddonUnavailable("This addon is rate limiting BitChord")
                delay(waitMs)
            }

            val request = Request.Builder().url(url)
                .header("Accept", "application/json")
                .header("User-Agent", USER_AGENT)
                .build()

            val wait = client.newCall(request).execute().use { response ->
                val verificationAsked = response.code == 401 &&
                    response.header("WWW-Authenticate")?.trimStart()?.startsWith("BitChord", ignoreCase = true) == true
                when {
                    response.isSuccessful ->
                        return@withContext response.body?.string()?.takeIf { it.isNotBlank() }
                            ?: throw AddonException("Empty response")
                    verificationAsked -> throw AddonException(OFFICIAL_APP_ONLY)
                    response.code == 404 -> throw AddonNotFound()
                    response.code >= 500 -> throw AddonUnavailable("HTTP ${response.code}")
                    response.code != 429 -> throw AddonException("HTTP ${response.code}")
                    attempt >= MAX_RETRIES -> {
                        val next = System.currentTimeMillis() + retryAfterMs(response.header("Retry-After"), attempt)
                        if (next > quietUntilMs) quietUntilMs = next
                        throw AddonUnavailable("This addon is rate limiting BitChord")
                    }
                    else -> retryAfterMs(response.header("Retry-After"), attempt)
                }
            }
            val next = System.currentTimeMillis() + wait
            if (next > quietUntilMs) quietUntilMs = next
            attempt++
        }
        @Suppress("UNREACHABLE_CODE")
        throw AddonException("unreachable")
    }

    private fun retryAfterMs(header: String?, attempt: Int): Long {
        val trimmed = header?.trim()
        val delta = trimmed?.toDoubleOrNull()?.times(1000)?.toLong()
        val httpDate = if (delta == null && !trimmed.isNullOrEmpty()) {
            runCatching {
                java.text.SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss zzz", java.util.Locale.US)
                    .apply { timeZone = java.util.TimeZone.getTimeZone("GMT") }
                    .parse(trimmed)?.time?.minus(System.currentTimeMillis())
            }.getOrNull()
        } else {
            null
        }
        val stated = delta ?: httpDate
        if (stated != null && stated >= 0) return stated.coerceAtMost(BACKOFF_CAP_MS)
        return (BACKOFF_BASE_MS shl attempt).coerceIn(BACKOFF_BASE_MS, BACKOFF_CAP_MS)
    }

    fun clear() {
        manifests.clear()
        searches.clear()
        streams.clear()
        quietUntilMs = 0L
    }

    private fun keyOf(vararg parts: String) = parts.joinToString("|") { "${it.length}:$it" }

    companion object {
        private const val TAG = "BitChord"

        const val TIER_LOSSLESS = "LOSSLESS"
        const val TIER_HIGH = "HIGH"
        const val TIER_LOW = "LOW"

        internal const val QUALITY_KEY = "quality"

        const val OFFICIAL_APP_ONLY = "This addon only accepts the official BitChord app"

        private const val ATMOS_KEY = "atmos"
        private const val ATMOS_NEVER = "0"
        private val ATMOS_OFF = Regex("0|false|off|no|none|never|stereo", RegexOption.IGNORE_CASE)

        private val HIGH_WORDS = listOf("high", "320", "normal", "standard")
        private val LOW_WORDS = listOf("low", "96", "128", "min")

        private const val MANIFEST_SUFFIX = "/manifest.json"

        fun normalizeBase(raw: String): String {
            val trimmed = raw.trim().trimEnd('/')
            val lastSegment = trimmed.substringAfterLast('/', "")
            return if (lastSegment.endsWith(".json", ignoreCase = true) && trimmed.contains("://")) {
                trimmed.dropLast(lastSegment.length).trimEnd('/')
            } else {
                trimmed
            }
        }

        fun manifestUrl(base: String): String = "$base$MANIFEST_SUFFIX"

        fun redact(url: String): String =
            url.toHttpUrlOrNull()?.let { "${it.scheme}://${it.host}/***" } ?: "***"

        const val MANIFEST_TTL_MS = 10 * 60 * 1000L

        const val SEARCH_TTL_MS = 10 * 60 * 1000L

        const val STREAM_TTL_MS = 5 * 60 * 1000L

        private const val MAX_RETRIES = 2

        private const val BACKOFF_BASE_MS = 500L
        private const val BACKOFF_CAP_MS = 60_000L
        private const val MAX_CALL_WAIT_MS = 8_000L

        internal val USER_AGENT = "SoundToHaptics/v${BuildConfig.VERSION_NAME}"

        private const val PROBE_QUERY = "music"

        private val client: OkHttpClient by lazy {
            Http.transportClient.newBuilder()
                .readTimeout(60, TimeUnit.SECONDS)
                .callTimeout(45, TimeUnit.SECONDS)
                .build()
        }
    }
}

class AddonException(message: String) : Exception(message)

class AddonUnavailable(message: String) : Exception(message)

class AddonNotFound : Exception("Not held by this addon")
