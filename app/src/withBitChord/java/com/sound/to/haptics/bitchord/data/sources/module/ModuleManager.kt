package com.sound.to.haptics.bitchord.data.sources.module

import com.sound.to.haptics.bitchord.data.Http
import com.sound.to.haptics.bitchord.data.TrackLog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.Request
import java.util.concurrent.ConcurrentHashMap

internal fun redactModuleUrl(url: String): String =
    runCatching {
        val uri = java.net.URI(url)
        "${uri.scheme}://***${uri.rawPath.orEmpty()}"
    }.getOrDefault("***")

class ModuleManager {
    private val json = Json {
        isLenient = true
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    private val loadedModules = ConcurrentHashMap<String, LoadedModule>()

    data class LoadedModule(
        val module: SpineModule,
        val jsCode: String,
        val baseUrl: String,
    )

    private val calls = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private fun keyOf(vararg parts: String) = parts.joinToString("|") { "${it.length}:$it" }

    private val loads = SharedCalls<LoadedModule>(ttlMs = 0, scope = calls, log = ::logReuse)
    private val searches = SharedCalls<ModuleSearchResponse>(SEARCH_TTL_MS, calls, ::logReuse)
    private val streams = SharedCalls<ModuleStreamResponse>(STREAM_TTL_MS, calls, ::logReuse)

    private fun logReuse(line: String) = TrackLog.d(TAG, line)

    private class CachedIndex(val modules: List<SpineModule>, val fetchedAtMs: Long)

    private val indexCache = mutableMapOf<String, CachedIndex>()
    private val indexLock = Mutex()

    suspend fun fetchIndex(sourceUrl: String): Result<List<SpineModule>> =
        withContext(Dispatchers.IO) {
            indexLock.withLock {
                val cached = indexCache[sourceUrl]
                if (cached != null && System.currentTimeMillis() - cached.fetchedAtMs < INDEX_TTL_MS) {
                    return@withContext Result.success(cached.modules)
                }
                TrackLog.d(TAG, "▶ fetchIndex(${redactModuleUrl(sourceUrl)})")
                runCatching {
                    val request = Request.Builder().url(sourceUrl).build()
                    Http.transportClient.newCall(request).execute().use { resp ->
                        if (!resp.isSuccessful) {
                            throw Exception("HTTP ${resp.code} from ${redactModuleUrl(sourceUrl)}")
                        }
                        val body = resp.body?.string()
                            ?: throw Exception("Empty body from ${redactModuleUrl(sourceUrl)}")
                        ModuleIndex.parseModules(json, body)
                    }
                }.onSuccess {
                    indexCache[sourceUrl] = CachedIndex(it, System.currentTimeMillis())
                }.onFailure {
                    TrackLog.e(TAG, "  ✗ fetchIndex FAILED for ${redactModuleUrl(sourceUrl)}: ${it.message}", it)
                }
            }
        }

    suspend fun loadModule(
        module: SpineModule,
        resolveBaseUrl: suspend (String) -> String = { it },
    ): Result<LoadedModule> = loads.get(
        key = module.id,
        describe = { "▶ loadModule(${module.id})" },
    ) {
        loadModuleNow(module, resolveBaseUrl)
    }

    private suspend fun loadModuleNow(
        module: SpineModule,
        resolveBaseUrl: suspend (String) -> String,
    ): Result<LoadedModule> = withContext(Dispatchers.IO) {
        val cached = loadedModules[module.id]
        if (cached != null) {
            if (QuickJsExecutor.isLoaded(module.id)) return@withContext Result.success(cached)
            val revived = QuickJsExecutor.loadModule(module.id, cached.jsCode, cached.baseUrl).map { cached }
            if (revived.isSuccess) return@withContext revived
            loadedModules.remove(module.id)
        }

        runCatching {
            val downloadUrl = if (module.download.startsWith("http")) {
                module.download
            } else {
                "${resolveBaseUrl(module.download)}/${module.download}"
            }
            val request = Request.Builder().url(downloadUrl).build()
            val jsCode = Http.transportClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) throw Exception("HTTP ${resp.code} downloading module ${module.id}")
                resp.body?.string() ?: throw Exception("Empty body for module ${module.id}")
            }
            val baseUrl = downloadUrl.substringBeforeLast("/")
            QuickJsExecutor.loadModule(module.id, jsCode, baseUrl).getOrThrow()
            LoadedModule(module = module, jsCode = jsCode, baseUrl = baseUrl).also {
                loadedModules[module.id] = it
                TrackLog.d(TAG, "  ✓ Loaded module ${module.id}: ${jsCode.length} chars")
            }
        }.onFailure {
            TrackLog.e(TAG, "  ✗ loadModule FAILED for ${module.id}: ${it.message}", it)
        }
    }

    suspend fun searchTracks(
        loaded: LoadedModule,
        query: String,
        limit: Int = 50,
        settings: Map<String, String> = emptyMap(),
    ): Result<ModuleSearchResponse> = searches.get(
        key = keyOf(loaded.module.id, query, limit.toString(), contextArg(settings)),
        describe = { "▶ searchTracks() module=${loaded.module.id} query=\"$query\" limit=$limit" },
    ) {
        withContext(Dispatchers.IO) {
            runCatching {
                val result = QuickJsExecutor.callExport(
                    moduleId = loaded.module.id,
                    functionName = "searchTracks",
                    args = listOf(jsString(query), limit.toString(), contextArg(settings)),
                ).getOrThrow()
                json.decodeFromString<ModuleSearchResponse>(result)
            }.onCancellation().onFailure {
                TrackLog.e(TAG, "  ✗ searchTracks FAILED for ${loaded.module.id} query='$query': ${it.message}", it)
            }
        }
    }

    suspend fun getStreamUrl(
        loaded: LoadedModule,
        trackId: String,
        quality: String = "",
        settings: Map<String, String> = emptyMap(),
    ): Result<ModuleStreamResponse> = streams.get(
        key = keyOf(loaded.module.id, trackId, quality, contextArg(settings)),
        describe = { "▶ getStreamUrl() module=${loaded.module.id} trackId=$trackId quality=$quality" },
    ) {
        withContext(Dispatchers.IO) {
            runCatching {
                val result = QuickJsExecutor.callExport(
                    moduleId = loaded.module.id,
                    functionName = "getTrackStreamUrl",
                    args = listOf(jsString(trackId), jsString(quality), contextArg(settings)),
                ).getOrThrow()
                json.decodeFromString<ModuleStreamResponse>(result)
            }.onCancellation().onFailure {
                TrackLog.e(TAG, "  ✗ getStreamUrl FAILED for ${loaded.module.id} trackId=$trackId: ${it.message}", it)
            }
        }
    }

    private fun <T> Result<T>.onCancellation(): Result<T> = also {
        (exceptionOrNull() as? CancellationException)?.let { throw it }
    }

    fun unloadAll() {
        loadedModules.keys.forEach(QuickJsExecutor::unload)
        loadedModules.clear()
        loads.clear()
        searches.clear()
        streams.clear()
    }

    internal companion object {
        const val TAG = "BitChord"

        const val INDEX_TTL_MS = 10 * 60 * 1000L

        const val SEARCH_TTL_MS = 10 * 60 * 1000L

        const val STREAM_TTL_MS = 5 * 60 * 1000L

        fun jsString(value: String): String = JsonPrimitive(value).toString()

        fun contextArg(settings: Map<String, String>): String =
            JsonObject(
                mapOf(
                    "settings" to JsonObject(
                        settings.mapValues { (_, value) -> JsonObject(mapOf("value" to JsonPrimitive(value))) },
                    ),
                ),
            ).toString()
    }
}
