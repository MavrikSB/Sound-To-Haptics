package com.sound.to.haptics.bitchord.data.sources

import android.content.Context
import android.content.SharedPreferences
import com.sound.to.haptics.bitchord.auth.EncryptedPrefs
import com.sound.to.haptics.bitchord.data.Http
import com.sound.to.haptics.bitchord.data.proxy.ProxyConfig
import com.sound.to.haptics.bitchord.data.proxy.ProxyRouter
import com.sound.to.haptics.bitchord.data.proxy.ProxySettings
import com.sound.to.haptics.bitchord.data.proxy.SourceProxy
import com.sound.to.haptics.bitchord.data.proxy.SourceRoute
import com.sound.to.haptics.bitchord.data.TrackLog
import com.sound.to.haptics.bitchord.data.sources.addon.AddonClient
import com.sound.to.haptics.bitchord.data.sources.addon.AddonException
import com.sound.to.haptics.bitchord.data.sources.addon.AddonQualityOption
import com.sound.to.haptics.bitchord.data.sources.addon.DetectedFormat
import com.sound.to.haptics.bitchord.data.sources.addon.SourceFormats
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.util.UUID

@Serializable
data class SourceConfig(
    val id: String = UUID.randomUUID().toString(),
    val kind: SourceKind,
    val label: String = "",
    val baseUrl: String = "",
    val enabled: Boolean = kind != SourceKind.JIOSAAVN,
    val allowDownloads: Boolean = true,
    val checkValidLossless: Boolean = false,
    val qualityOptions: List<AddonQualityOption> = emptyList(),
    val pickedQuality: String? = null,
    val bitchordAuth: Boolean? = null,
    val proxy: SourceProxy = SourceProxy(),
) {
    val activeQuality: AddonQualityOption?
        get() = qualityOptions.firstOrNull { it.value == pickedQuality } ?: qualityOptions.firstOrNull()

    val usable: Boolean
        get() = !checkValidLossless && bitchordAuth != true

    internal fun withPolicyOf(other: SourceConfig) =
        copy(
            allowDownloads = other.allowDownloads,
            checkValidLossless = other.checkValidLossless,
            qualityOptions = other.qualityOptions,
            bitchordAuth = other.bitchordAuth,
        )

    val displayName: String
        get() = label.ifBlank { baseUrl.toHttpUrlOrNull()?.host ?: kind.label }

    val isComplete: Boolean
        get() = !kind.needsServer || baseUrl.isNotBlank()
}

object SourceRegistry {
    private const val TAG = "BitChord"

    private var prefs: SharedPreferences? = null

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    val configs = MutableStateFlow<List<SourceConfig>>(emptyList())

    private var instances: Map<String, MusicSource> = emptyMap()

    @Synchronized
    fun init(context: Context) {
        if (prefs != null) return
        runCatching { ProxySettings.init(context) }
            .onFailure { TrackLog.w(TAG, "proxy settings unreadable: ${it.message}") }
        val opened = EncryptedPrefs.open(context, "bitchord_sources", "bitchord_sources_plain")
        prefs = opened
        val stored = opened.getString(KEY_SOURCES, null)?.let(::decodeStored) ?: emptyList()
        val after = sourcesForInit(stored)
        publish(after, persist = after != stored)
    }

    internal fun sourcesForInit(stored: List<SourceConfig>): List<SourceConfig> {
        val seeded = stored + BUILT_IN_KINDS
            .filter { kind -> stored.none { it.kind == kind } }
            .map { SourceConfig(kind = it) }
        return seeded.map { if (it.kind == SourceKind.YOUTUBE && !it.enabled) it.copy(enabled = true) else it }
    }

    private fun decodeStored(raw: String): List<SourceConfig> {
        val elements = runCatching { json.parseToJsonElement(raw).jsonArray }
            .getOrElse { return emptyList() }
        return elements.mapNotNull { element ->
            runCatching { json.decodeFromJsonElement(SourceConfig.serializer(), element) }
                .onFailure { TrackLog.w(TAG, "dropping unreadable stored source: ${it.message}") }
                .getOrNull()
        }
    }

    fun active(forDownload: Boolean = false): List<MusicSource> =
        enabledConfigs(configs.value)
            .filter { it.usable && (!forDownload || it.allowDownloads) }
            .sortedBy { it.kind.rank }
            .mapNotNull { instances[it.id] }

    internal fun enabledConfigs(configs: List<SourceConfig>): List<SourceConfig> =
        configs.filter { it.enabled && it.isComplete }

    fun updatePolicy(
        configId: String,
        allowDownloads: Boolean,
        checkValidLossless: Boolean,
        qualityOptions: List<AddonQualityOption>,
        bitchordAuth: Boolean,
    ) {
        val current = config(configId) ?: return
        val next = current.copy(
            allowDownloads = allowDownloads,
            checkValidLossless = checkValidLossless,
            qualityOptions = qualityOptions,
            bitchordAuth = bitchordAuth,
        )
        if (next == current) return
        TrackLog.d(
            TAG,
            "${current.displayName}: manifest now says allowDownloads=$allowDownloads " +
                "checkValidLossless=$checkValidLossless qualityOptions=${qualityOptions.map { it.value }} " +
                "bitchordAuth=$bitchordAuth",
        )
        publish(configs.value.map { if (it.id == configId) next else it })
    }

    fun instance(configId: String): MusicSource? = instances[configId]

    fun config(configId: String): SourceConfig? = configs.value.firstOrNull { it.id == configId }

    fun add(config: SourceConfig) = publish(configs.value + config.tidied())

    fun update(config: SourceConfig) =
        config.tidied().let { tidied ->
            publish(configs.value.map { if (it.id == tidied.id) tidied else it })
        }

    private fun SourceConfig.tidied(): SourceConfig =
        if (kind == SourceKind.ADDON) {
            copy(baseUrl = AddonClient.normalizeBase(baseUrl), proxy = proxy.normalized())
        } else {
            copy(proxy = proxy.normalized())
        }

    fun remove(configId: String) {
        val target = config(configId) ?: return
        if (target.kind in BUILT_IN_KINDS) return
        publish(configs.value.filterNot { it.id == configId })
    }

    fun setEnabled(configId: String, enabled: Boolean) {
        if (!enabled && config(configId)?.kind == SourceKind.YOUTUBE) return
        publish(configs.value.map { if (it.id == configId) it.copy(enabled = enabled) else it })
    }

    fun reorderAddons(orderedIds: List<String>) {
        val addons = configs.value.filter { it.kind.isUserAdded }
        if (addons.size < 2) return
        val byId = addons.associateBy { it.id }
        val moved = orderedIds.mapNotNull(byId::get)
        val missed = addons.filterNot { config -> moved.any { it.id == config.id } }
        val reordered = moved + missed
        if (reordered.map { it.id } == addons.map { it.id }) return
        publish(reordered + configs.value.filterNot { it.kind.isUserAdded })
    }

    @Synchronized
    private fun publish(next: List<SourceConfig>, persist: Boolean = true) {
        configs.value = next
        val proxyRoutes = next
            .filter { it.kind.isUserAdded && it.baseUrl.isNotBlank() }
            .mapNotNull { config ->
                ProxyRouter.hostOf(config.baseUrl)?.let { host ->
                    SourceRoute(
                        sourceId = config.id,
                        host = host,
                        mode = config.proxy.mode,
                        config = config.proxy.customConfig() ?: ProxyConfig(),
                    )
                }
            }
        if (ProxyRouter.setSourceRoutes(proxyRoutes)) Http.evictConnections()
        val previous = instances
        instances = next.mapNotNull { config ->
            val existing = previous[config.id]?.takeIf { it.configuredBy(config) }
            (existing ?: build(config))?.let { config.id to it }
        }.toMap()
        previous.values.filterNot { it in instances.values }.forEach { (it as? AddonSource)?.release() }
        if (persist) {
            prefs?.edit()
                ?.putString(KEY_SOURCES, json.encodeToString(ListSerializer(SourceConfig.serializer()), next))
                ?.apply()
        }
    }

    suspend fun identify(url: String, existing: SourceConfig? = null): Result<SourceConfig> {
        val detected = SourceFormats.identify(url).getOrElse { return Result.failure(it) }
        return when (detected) {
            is DetectedFormat.Addon -> Result.success(
                (existing ?: SourceConfig(kind = SourceKind.ADDON)).copy(
                    kind = SourceKind.ADDON,
                    baseUrl = detected.baseUrl,
                    label = detected.manifest.displayName,
                    allowDownloads = detected.manifest.downloadsAllowed,
                    checkValidLossless = detected.manifest.requiresLosslessOutput,
                    qualityOptions = detected.manifest.qualityOptions,
                    bitchordAuth = detected.manifest.requiresBitChordAuth,
                    pickedQuality = existing?.pickedQuality?.takeIf { picked ->
                        detected.manifest.qualityOptions.any { it.value == picked }
                    },
                ),
            )
            is DetectedFormat.ModuleIndex -> Result.success(
                (existing ?: SourceConfig(kind = SourceKind.CUSTOM_MODULE)).copy(
                    kind = SourceKind.CUSTOM_MODULE,
                    baseUrl = detected.url,
                    label = existing?.label.orEmpty(),
                    qualityOptions = emptyList(),
                    pickedQuality = null,
                ),
            )
            is DetectedFormat.Unsupported -> Result.failure(AddonException(detected.reason))
        }
    }

    fun duplicateOf(url: String, exceptId: String? = null): SourceConfig? {
        val wanted = canonicalUrl(url)
        if (wanted.isEmpty()) return null
        return configs.value.firstOrNull { it.id != exceptId && canonicalUrl(it.baseUrl) == wanted }
    }

    private fun canonicalUrl(raw: String): String {
        val trimmed = raw.trim().trimEnd('/')
        val parsed = trimmed.toHttpUrlOrNull() ?: return trimmed
        val path = parsed.encodedPath.trimEnd('/')
        val query = parsed.encodedQuery?.let { "?$it" }.orEmpty()
        val port = if (parsed.port != defaultPort(parsed.scheme)) ":${parsed.port}" else ""
        return "${parsed.scheme}://${parsed.host}$port$path$query"
    }

    private fun defaultPort(scheme: String) = if (scheme == "https") 443 else 80

    suspend fun probeCandidate(config: SourceConfig): SourceHealth = build(config)?.health() ?: SourceHealth.Ok()

    private fun build(config: SourceConfig): MusicSource? = when (config.kind) {
        SourceKind.ADDON -> AddonSource(config)
        SourceKind.CUSTOM_MODULE -> ModuleSource(config)
        SourceKind.JIOSAAVN -> JioSaavnSource(config)
        SourceKind.YOUTUBE -> null
    }

    private fun MusicSource.configuredBy(config: SourceConfig): Boolean =
        this is ConfigBacked && this.config.withPolicyOf(config) == config

    internal interface ConfigBacked {
        val config: SourceConfig
    }

    fun trackKey(configId: String, trackId: String) =
        "${SourceTrackKeys.PREFIX}$configId${SourceTrackKeys.SEPARATOR}$trackId"

    fun parseTrackKey(key: String): Pair<String, String>? = SourceTrackKeys.parse(key)

    private val BUILT_IN_KINDS = listOf(SourceKind.JIOSAAVN, SourceKind.YOUTUBE)

    private const val KEY_SOURCES = "sources"
}
