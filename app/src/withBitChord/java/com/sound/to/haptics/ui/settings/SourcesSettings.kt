package com.sound.to.haptics.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.sound.to.haptics.bitchord.data.remote.MusicServers
import com.sound.to.haptics.bitchord.data.remote.WebDavServer
import com.sound.to.haptics.bitchord.data.smb.SmbClient
import com.sound.to.haptics.bitchord.data.smb.SmbConfig
import com.sound.to.haptics.bitchord.data.smb.SmbShare
import com.sound.to.haptics.bitchord.data.sources.AddonSource
import com.sound.to.haptics.bitchord.data.sources.SourceConfig
import com.sound.to.haptics.bitchord.data.sources.SourceHealth
import com.sound.to.haptics.bitchord.data.sources.SourceKind
import com.sound.to.haptics.bitchord.data.sources.SourceRegistry
import com.sound.to.haptics.bitchord.data.webdav.WebDavClient
import com.sound.to.haptics.bitchord.data.webdav.WebDavConfig
import com.sound.to.haptics.settings.AppSettings
import com.sound.to.haptics.settings.AppSettingsState
import com.sound.to.haptics.settings.AudioQuality
import com.sound.to.haptics.ui.apple.AppleAlert
import com.sound.to.haptics.ui.apple.AppleSwitch
import com.sound.to.haptics.ui.icons.SfIcons
import com.sound.to.haptics.ui.theme.GlassAccentRed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

internal const val ROUTE_SOURCES = "sources"

private const val JIOSAAVN_WARNING = "May match the wrong version of a song. Enable at your own risk."

internal fun isSourcesRoute(route: String?): Boolean = route == ROUTE_SOURCES

internal fun sourcesTitle(route: String): String = "Sources"

@Composable
internal fun SourcesRoutePage(route: String, settings: AppSettingsState, onRoute: (String) -> Unit, onDone: () -> Unit) {
    SourcesPage(settings)
}

@Composable
internal fun sourcesSummary(): String {
    val configs by SourceRegistry.configs.collectAsState()
    val on = configs.count { it.enabled && it.isComplete && it.kind != SourceKind.YOUTUBE }
    return if (on == 0) "YouTube Music" else "${on + 1} on"
}

internal fun sourceCeiling(settings: AppSettingsState, metered: Boolean): AudioQuality =
    AudioQuality.entries.getOrNull(settings.downloadQuality)
        ?: if (metered) settings.audioQualityMobile else settings.audioQualityWifi

@Composable
private fun SourcesPage(settings: AppSettingsState) {
    val context = LocalContext.current
    val configs by SourceRegistry.configs.collectAsState()
    val health = remember { mutableStateMapOf<String, SourceHealth>() }
    var confirmJioSaavn by remember { mutableStateOf<String?>(null) }
    var editingSource by remember { mutableStateOf<SourceConfig?>(null) }
    var choosingQuality by remember { mutableStateOf<SourceConfig?>(null) }
    var editingProxy by remember { mutableStateOf<SourceConfig?>(null) }
    var editingWebDav by remember { mutableStateOf(false) }
    var editingSmb by remember { mutableStateOf(false) }

    val probeKey = configs.filter { it.kind.needsServer }.joinToString {
        "${it.id}@${it.baseUrl}@${it.enabled}@${it.proxy.mode}@${it.proxy.protocol}@${it.proxy.host}@${it.proxy.port}@" +
            "${it.proxy.username}@${it.proxy.password.isNotEmpty()}"
    }
    LaunchedEffect(probeKey) {
        configs.filter { it.kind.needsServer && it.isComplete }.forEach { config ->
            val source = SourceRegistry.instance(config.id) ?: return@forEach
            health[config.id] = withContext(Dispatchers.IO) {
                runCatching { source.health() }.getOrElse { SourceHealth.Unreachable(it.message ?: "Failed") }
            }
            if (source is AddonSource) {
                val named = withContext(Dispatchers.IO) { runCatching { source.manifestName() }.getOrNull() }
                if (named != null && named != config.label) {
                    SourceRegistry.config(config.id)?.let { SourceRegistry.update(it.copy(label = named)) }
                }
            }
        }
    }

    val metered = remember {
        (context.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager)
            ?.isActiveNetworkMetered ?: false
    }
    val ceiling = sourceCeiling(settings, metered)
    val cappedByQuality = ceiling != AudioQuality.MAX
    val anyLosslessSource = configs.any { it.enabled && it.isComplete && it.kind.canServeLossless }

    SettingsGroup(
        header = "Sources, tried in this order",
        footer = buildString {
            append("If a source does not have a track or cannot be reached, the app tries the next one. ")
            append("Sources above YouTube can replace its recording when they return a better version.")
            if (cappedByQuality) {
                append("\n\n")
                append("Sources are used when audio quality is set to Lossless; until then every song comes from YouTube Music.")
            } else if (!anyLosslessSource) {
                append("\n\n")
                append("No enabled source can provide lossless audio. Add an addon to play lossless files without transcoding.")
            }
        },
    ) {
        val addons = configs.filter { it.kind.isUserAdded }
        val fixed = configs.filterNot { it.kind.isUserAdded }.sortedBy { it.kind.rank }
        val row: @Composable (Int, SourceConfig, (@Composable () -> Unit)?) -> Unit = { position, config, handle ->
            SourceRow(
                position = position,
                config = config,
                health = health[config.id],
                skippedByQuality = config.enabled && config.kind != SourceKind.YOUTUBE && cappedByQuality,
                onMetered = metered,
                ceiling = ceiling,
                onClick = if (config.kind.needsServer) ({ editingSource = config }) else null,
                onChooseQuality = { choosingQuality = config },
                onEditProxy = { editingProxy = config },
                onToggle = if (config.kind == SourceKind.YOUTUBE) {
                    null
                } else {
                    { enabled ->
                        if (config.kind == SourceKind.JIOSAAVN && enabled && !config.enabled) {
                            confirmJioSaavn = config.id
                        } else {
                            SourceRegistry.setEnabled(config.id, enabled)
                        }
                    }
                },
                handle = handle,
            )
        }
        ReorderableAddons(addons, onReorder = { SourceRegistry.reorderAddons(it.map(SourceConfig::id)) }, row = row)
        fixed.forEachIndexed { index, config ->
            if (index > 0) RowDivider()
            row(addons.size + index + 1, config, null)
        }
        RowDivider()
        AddSourceRow(onClick = { editingSource = SourceConfig(kind = SourceKind.ADDON) })
    }

    val webDav by MusicServers.webDav.collectAsState()
    RemoteLibrarySection(
        icon = SfIcons.Cloud,
        title = "WebDAV",
        description = "Point the app at a WebDAV music folder — your Nextcloud Music directory or any server speaking WebDAV.",
        subtitle = when {
            webDav.url.isBlank() -> "Connect a server under Sources"
            webDav.username.isNotBlank() -> "${webDav.url} · ${webDav.username}"
            else -> webDav.url
        },
        listSubtitle = "Music on your server",
        configured = webDav.configured,
        onEdit = { editingWebDav = true },
        onTest = { WebDavClient.testConnection(webDav.url, webDav.username, webDav.password).map { } },
        onDisconnect = { MusicServers.setWebDav(WebDavServer()) },
    )

    val smb by MusicServers.smb.collectAsState()
    RemoteLibrarySection(
        icon = SfIcons.Storage,
        title = "SMB",
        description = "Point the app at a shared music folder — a NAS or Windows share speaking SMB.",
        subtitle = when {
            smb.host.isBlank() || smb.share.isBlank() -> "Connect a share under Sources"
            smb.username.isNotBlank() -> "${smb.host} · ${smb.share} · ${smb.username}"
            else -> "${smb.host} · ${smb.share}"
        },
        listSubtitle = "Music on a file share",
        configured = smb.configured,
        onEdit = { editingSmb = true },
        onTest = { SmbClient.testConnection(smb) },
        onDisconnect = { MusicServers.setSmb(SmbShare()) },
    )

    SettingsGroup(
        header = "Source matching",
        footer = "Copies inside the tolerance are picked first. If there are none, the closest copy with the same title and artist is used. The default is 5 seconds.",
    ) {
        SliderRow(
            icon = SfIcons.Tune,
            title = "Track length tolerance",
            subtitle = "Length difference that still counts as the same recording",
            value = "${settings.trackLengthToleranceSec} s",
            sliderValue = settings.trackLengthToleranceSec / 10f,
            onSliderValue = { AppSettings.setTrackLengthToleranceSec((it * 10).roundToInt()) },
        )
    }

    confirmJioSaavn?.let { id ->
        AppleAlert(
            title = "Enable JioSaavn?",
            message = JIOSAAVN_WARNING,
            confirmLabel = "Enable anyway",
            onConfirm = { SourceRegistry.setEnabled(id, true); confirmJioSaavn = null },
            onDismiss = { confirmJioSaavn = null },
        )
    }
    editingSource?.let { config ->
        SourceEditorAlert(config, onDismiss = { editingSource = null })
    }
    choosingQuality?.let { config ->
        ChoiceAlert(
            title = "Audio quality",
            message = null,
            options = config.qualityOptions,
            selected = config.activeQuality,
            label = { it?.label.orEmpty() },
            onSelect = { option ->
                SourceRegistry.config(config.id)?.let { SourceRegistry.update(it.copy(pickedQuality = option?.value)) }
                choosingQuality = null
            },
            onDismiss = { choosingQuality = null },
        )
    }
    editingProxy?.let { config ->
        SourceProxyEditorAlert(config, onDismiss = { editingProxy = null })
    }
    if (editingWebDav) WebDavEditorAlert(onDismiss = { editingWebDav = false })
    if (editingSmb) SmbEditorAlert(onDismiss = { editingSmb = false })
}

@Composable
private fun RemoteLibrarySection(
    icon: ImageVector,
    title: String,
    description: String,
    subtitle: String,
    listSubtitle: String,
    configured: Boolean,
    onEdit: () -> Unit,
    onTest: suspend () -> Result<Unit>,
    onDisconnect: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var testing by remember { mutableStateOf(false) }
    var testResult by remember { mutableStateOf<String?>(null) }
    SettingsGroup(header = title, footer = description) {
        SettingsRow(icon = icon, title = title, subtitle = subtitle, onClick = onEdit)
        if (configured) {
            RowDivider()
            SettingsRow(
                icon = SfIcons.Dns,
                title = if (testing) "Testing…" else testResult ?: "Test",
                subtitle = listSubtitle,
                onClick = {
                    if (testing) return@SettingsRow
                    testing = true
                    testResult = null
                    scope.launch {
                        testResult = onTest().fold(
                            onSuccess = { "Connected" },
                            onFailure = { "Couldn’t reach it: ${it.message ?: "Failed"}" },
                        )
                        testing = false
                    }
                },
            )
            RowDivider()
            SettingsRow(icon = SfIcons.DeleteSweep, title = "Disconnect", onClick = { onDisconnect(); testResult = null })
        }
    }
}

@Composable
private fun ReorderableAddons(
    addons: List<SourceConfig>,
    onReorder: (List<SourceConfig>) -> Unit,
    row: @Composable (Int, SourceConfig, (@Composable () -> Unit)?) -> Unit,
) {
    if (addons.isEmpty()) return
    if (addons.size == 1) {
        row(1, addons.first(), null)
        RowDivider()
        return
    }
    var liveOrder by remember(addons) { mutableStateOf(addons) }
    var dragged by remember { mutableStateOf<String?>(null) }
    var totalDrag by remember { mutableFloatStateOf(0f) }
    var startIndex by remember { mutableIntStateOf(0) }
    val heights = remember { mutableStateMapOf<String, Float>() }
    var lockedHeights by remember { mutableStateOf<Map<String, Float>>(emptyMap()) }
    var slotShift by remember { mutableFloatStateOf(0f) }
    liveOrder.forEachIndexed { index, config ->
        key(config.id) {
            val isDragging = config.id == dragged
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .zIndex(if (isDragging) 1f else 0f)
                    .onSizeChanged { heights[config.id] = it.height.toFloat() }
                    .graphicsLayer { translationY = if (isDragging) totalDrag - slotShift else 0f },
            ) {
                row(index + 1, config) {
                    Icon(
                        imageVector = SfIcons.DragHandle,
                        contentDescription = "Drag to reorder",
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
                        modifier = Modifier
                            .size(20.dp)
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart = {
                                        dragged = config.id
                                        totalDrag = 0f
                                        slotShift = 0f
                                        startIndex = liveOrder.indexOfFirst { it.id == config.id }
                                        lockedHeights = heights.toMap()
                                    },
                                    onDrag = { change, delta ->
                                        change.consume()
                                        val height = { id: String -> lockedHeights[id] ?: 0f }
                                        var at = liveOrder.indexOfFirst { it.id == config.id }
                                        if (at < 0 || lockedHeights.isEmpty()) return@detectDragGestures
                                        val others = liveOrder.filterNot { it.id == config.id }
                                        totalDrag = (totalDrag + delta.y).coerceIn(
                                            -others.take(startIndex).sumOf { height(it.id).toDouble() }.toFloat(),
                                            others.drop(startIndex).sumOf { height(it.id).toDouble() }.toFloat(),
                                        )
                                        while (true) {
                                            val offset = totalDrag - slotShift
                                            val below = liveOrder.getOrNull(at + 1)?.let { height(it.id) }
                                            val above = liveOrder.getOrNull(at - 1)?.let { height(it.id) }
                                            if (below != null && below > 0f && offset > below * SWAP_THRESHOLD) {
                                                liveOrder = liveOrder.toMutableList().apply { add(at + 1, removeAt(at)) }
                                                slotShift += below
                                                at++
                                            } else if (above != null && above > 0f && offset < -above * SWAP_THRESHOLD) {
                                                liveOrder = liveOrder.toMutableList().apply { add(at - 1, removeAt(at)) }
                                                slotShift -= above
                                                at--
                                            } else {
                                                break
                                            }
                                        }
                                    },
                                    onDragEnd = {
                                        dragged = null
                                        totalDrag = 0f
                                        slotShift = 0f
                                        onReorder(liveOrder)
                                    },
                                    onDragCancel = {
                                        dragged = null
                                        totalDrag = 0f
                                        slotShift = 0f
                                        liveOrder = addons
                                    },
                                )
                            },
                    )
                }
                RowDivider()
            }
        }
    }
}

private const val SWAP_THRESHOLD = 0.6f

@Composable
private fun AddSourceRow(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 60.dp)
            .padding(horizontal = ROW_INSET, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(Modifier.width(24.dp))
        Icon(SfIcons.Add, contentDescription = null, tint = GlassAccentRed, modifier = Modifier.size(ICON_SIZE))
        Spacer(Modifier.width(ICON_GAP))
        Column(Modifier.weight(1f)) {
            Text("Add an addon", style = MaterialTheme.typography.bodyLarge, color = GlassAccentRed)
            Text(
                "Point the app at an addon server you host or were given a link to",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun SourceRow(
    position: Int,
    config: SourceConfig,
    health: SourceHealth?,
    onClick: (() -> Unit)?,
    onChooseQuality: () -> Unit,
    onEditProxy: () -> Unit,
    onToggle: ((Boolean) -> Unit)?,
    skippedByQuality: Boolean,
    onMetered: Boolean,
    ceiling: AudioQuality,
    handle: (@Composable () -> Unit)?,
) {
    val dimmed = !config.enabled || skippedByQuality
    val fade = if (dimmed) 0.4f else 1f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = onClick != null) { onClick?.invoke() }
            .heightIn(min = 60.dp)
            .padding(horizontal = ROW_INSET, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "$position",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(18.dp).alpha(fade),
        )
        Spacer(Modifier.width(6.dp))
        Icon(
            imageVector = when (config.kind) {
                SourceKind.ADDON, SourceKind.CUSTOM_MODULE -> SfIcons.Extension
                SourceKind.JIOSAAVN -> SfIcons.GraphicEq
                SourceKind.YOUTUBE -> SfIcons.PlayCircle
            },
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.size(ICON_SIZE).alpha(fade),
        )
        Spacer(Modifier.width(ICON_GAP))
        Column(Modifier.weight(1f).alpha(fade)) {
            Text(
                config.displayName,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val quality = config.activeQuality
            if (config.kind == SourceKind.ADDON && config.isComplete && quality != null) {
                DetailLink(SfIcons.Tune, quality.label, GlassAccentRed, "Audio quality", onChooseQuality)
            }
            Text(
                text = if (skippedByQuality) {
                    "Not used on ${if (onMetered) "Mobile data" else "Wi-Fi"} · quality is set to ${ceiling.label}"
                } else {
                    statusLine(config, health)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = if (!skippedByQuality && health is SourceHealth.Rejected) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
            if (config.kind == SourceKind.ADDON && config.isComplete) {
                Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (config.allowDownloads) SfIcons.Download else SfIcons.FileDownloadOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        if (config.allowDownloads) "Downloads allowed" else "Streaming only",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
            if (config.kind.isUserAdded && config.isComplete) {
                DetailLink(SfIcons.Dns, proxySummary(config.proxy), MaterialTheme.colorScheme.onSurfaceVariant, "Proxy settings", onEditProxy)
            }
        }
        Spacer(Modifier.width(8.dp))
        if (onToggle == null) {
            Text("Always on", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            AppleSwitch(config.enabled, onToggle)
        }
        if (handle != null) {
            Spacer(Modifier.width(4.dp))
            handle()
        }
    }
}

@Composable
private fun DetailLink(icon: ImageVector, text: String, tint: Color, clickLabel: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.clickable(onClickLabel = clickLabel, onClick = onClick).padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(
            text,
            style = MaterialTheme.typography.bodySmall,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        Spacer(Modifier.width(2.dp))
        Icon(SfIcons.ChevronRight, contentDescription = null, tint = tint, modifier = Modifier.size(10.dp))
    }
}

private fun statusLine(config: SourceConfig, health: SourceHealth?): String = when {
    !config.isComplete -> "Tap to finish setting up"
    config.kind == SourceKind.JIOSAAVN -> JIOSAAVN_WARNING
    health is SourceHealth.Ok -> listOfNotNull(health.detail, config.kind.labels.take(3).joinToString(" · ")).joinToString(" · ")
    health is SourceHealth.Rejected -> health.reason
    health is SourceHealth.Unreachable -> "Can’t reach it right now · ${health.reason}"
    config.kind.needsServer -> "Checking…"
    else -> config.kind.labels.take(3).joinToString(" · ")
}

@Composable
private fun SourceEditorAlert(config: SourceConfig, onDismiss: () -> Unit) {
    val isNew = SourceRegistry.config(config.id) == null
    var baseUrl by remember { mutableStateOf(config.baseUrl) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    var statusIsGood by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun run(thenSave: Boolean) {
        busy = true
        status = null
        scope.launch {
            val identified = withContext(Dispatchers.IO) {
                runCatching { SourceRegistry.identify(baseUrl.trim(), config.takeUnless { isNew }) }.getOrElse { Result.failure(it) }
            }
            val found = identified.getOrNull()
            if (found == null) {
                statusIsGood = false
                status = identified.exceptionOrNull()?.message ?: "The app could not tell what that link is"
                busy = false
                return@launch
            }
            SourceRegistry.duplicateOf(found.baseUrl, exceptId = config.id.takeUnless { isNew })?.let { existing ->
                statusIsGood = false
                status = "Already added as ${existing.displayName}"
                busy = false
                return@launch
            }
            val health = withContext(Dispatchers.IO) {
                runCatching { SourceRegistry.probeCandidate(found) }.getOrElse { SourceHealth.Unreachable(it.message ?: "Failed") }
            }
            statusIsGood = health.isOk
            status = when (health) {
                is SourceHealth.Ok -> listOfNotNull("Connected", found.kind.label, health.detail).joinToString(" · ")
                is SourceHealth.Rejected -> health.reason
                is SourceHealth.Unreachable -> health.reason
            }
            busy = false
            if (thenSave) {
                if (isNew) SourceRegistry.add(found) else SourceRegistry.update(found)
                onDismiss()
            }
        }
    }
    ServerEditorAlert(
        title = if (isNew) "Add an addon" else config.displayName,
        description = "Paste the addon’s URL — either its root or its manifest.json. The app reads what it can search and stream, then asks it for tracks over plain HTTP.",
        fields = listOf(
            EditorField(
                value = baseUrl,
                onChange = { baseUrl = it; status = null },
                placeholder = "https://my-addon.example.com",
                keyboardType = KeyboardType.Uri,
            ),
        ),
        status = status,
        statusIsGood = statusIsGood,
        testing = busy,
        canSubmit = baseUrl.isNotBlank(),
        onTest = { run(thenSave = false) },
        onSave = { run(thenSave = true) },
        removeLabel = "Remove this source",
        onRemove = if (isNew) null else ({ SourceRegistry.remove(config.id); onDismiss() }),
        onDismiss = onDismiss,
    )
}

@Composable
private fun WebDavEditorAlert(onDismiss: () -> Unit) {
    val saved = MusicServers.webDav.value
    var url by remember { mutableStateOf(saved.url) }
    var username by remember { mutableStateOf(saved.username) }
    var password by remember { mutableStateOf(saved.password) }
    RemoteEditor(
        title = "WebDAV",
        description = "Point the app at a WebDAV music folder — your Nextcloud Music directory or any server speaking WebDAV.",
        fields = { clear ->
            listOf(
                EditorField(url, { url = it; clear() }, "https://cloud.example.com/remote.php/dav/files/user/Music", KeyboardType.Uri),
                EditorField(username, { username = it; clear() }, "Username"),
                EditorField(password, { password = it; clear() }, "Password", KeyboardType.Password, isPassword = true),
            )
        },
        canSubmit = WebDavConfig.isConfigured(url.trim()),
        onTest = { WebDavClient.testConnection(url.trim(), username.trim(), password).map { } },
        onSave = { MusicServers.setWebDav(WebDavServer(url.trim(), username.trim(), password)); onDismiss() },
        onDismiss = onDismiss,
    )
}

@Composable
private fun SmbEditorAlert(onDismiss: () -> Unit) {
    val saved = MusicServers.smb.value
    var host by remember { mutableStateOf(saved.host) }
    var share by remember { mutableStateOf(saved.share) }
    var folder by remember { mutableStateOf(saved.basePath) }
    var username by remember { mutableStateOf(saved.username) }
    var password by remember { mutableStateOf(saved.password) }
    val draft = SmbShare(host.trim(), share.trim(), folder.trim(), username.trim(), password)
    RemoteEditor(
        title = "SMB",
        description = "Point the app at a shared music folder — a NAS or Windows share speaking SMB.",
        fields = { clear ->
            listOf(
                EditorField(host, { host = it; clear() }, "nas.local or 192.168.1.10:4445", KeyboardType.Uri),
                EditorField(share, { share = it; clear() }, "Share name, e.g. Music"),
                EditorField(folder, { folder = it; clear() }, "Folder inside the share, e.g. media/music (optional)"),
                EditorField(username, { username = it; clear() }, "Username"),
                EditorField(password, { password = it; clear() }, "Password", KeyboardType.Password, isPassword = true),
            )
        },
        canSubmit = SmbConfig.isConfigured(draft.host, draft.share),
        onTest = { SmbClient.testConnection(draft) },
        onSave = { MusicServers.setSmb(draft); onDismiss() },
        onDismiss = onDismiss,
    )
}

@Composable
private fun RemoteEditor(
    title: String,
    description: String,
    fields: (clear: () -> Unit) -> List<EditorField>,
    canSubmit: Boolean,
    onTest: suspend () -> Result<Unit>,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf<String?>(null) }
    var statusIsGood by remember { mutableStateOf(false) }
    var testing by remember { mutableStateOf(false) }
    ServerEditorAlert(
        title = title,
        description = description,
        fields = fields { status = null },
        status = status,
        statusIsGood = statusIsGood,
        testing = testing,
        canSubmit = canSubmit,
        onTest = {
            testing = true
            status = null
            scope.launch {
                onTest().fold(
                    onSuccess = { status = "Connected"; statusIsGood = true },
                    onFailure = { status = "Couldn’t reach it: ${it.message ?: "Failed"}"; statusIsGood = false },
                )
                testing = false
            }
        },
        onSave = onSave,
        onDismiss = onDismiss,
    )
}
