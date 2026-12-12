package com.sound.to.haptics.ui.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.sound.to.haptics.bitchord.data.remote.MusicServers
import com.sound.to.haptics.bitchord.data.remote.WebDavServer
import com.sound.to.haptics.bitchord.data.smb.SmbClient
import com.sound.to.haptics.bitchord.data.smb.SmbConfig
import com.sound.to.haptics.bitchord.data.smb.SmbShare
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
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

internal const val ROUTE_SOURCES = "sources"
private const val ROUTE_ADDON_NEW = "sources_addon_new"
private const val ROUTE_ADDON = "sources_addon:"
private const val ROUTE_WEBDAV = "sources_webdav"
private const val ROUTE_SMB = "sources_smb"

private const val JIOSAAVN_WARNING = "May match the wrong version of a song. Enable at your own risk."

internal fun isSourcesRoute(route: String?): Boolean =
    route == ROUTE_SOURCES || route == ROUTE_ADDON_NEW || route == ROUTE_WEBDAV || route == ROUTE_SMB ||
        route?.startsWith(ROUTE_ADDON) == true

internal fun sourcesTitle(route: String): String = when {
    route == ROUTE_SOURCES -> "Sources"
    route == ROUTE_ADDON_NEW -> "Add an addon"
    route == ROUTE_WEBDAV -> "WebDAV"
    route == ROUTE_SMB -> "SMB"
    else -> SourceRegistry.config(route.removePrefix(ROUTE_ADDON))?.displayName ?: "Addon"
}

@Composable
internal fun SourcesRoutePage(route: String, settings: AppSettingsState, onRoute: (String) -> Unit, onDone: () -> Unit) {
    when {
        route == ROUTE_SOURCES -> SourcesPage(settings, onRoute)
        route == ROUTE_ADDON_NEW -> AddonPage(null, onDone)
        route == ROUTE_WEBDAV -> WebDavPage(onDone)
        route == ROUTE_SMB -> SmbPage(onDone)
        else -> AddonPage(route.removePrefix(ROUTE_ADDON), onDone)
    }
}

@Composable
internal fun sourcesSummary(): String {
    val configs by SourceRegistry.configs.collectAsState()
    val on = configs.count { it.enabled && it.isComplete && it.kind != SourceKind.YOUTUBE }
    return if (on == 0) "YouTube Music" else "${on + 1} on"
}

@Composable
private fun SourcesPage(settings: AppSettingsState, onRoute: (String) -> Unit) {
    val configs by SourceRegistry.configs.collectAsState()
    val ordered = remember(configs) { configs.sortedBy { it.kind.rank } }
    val health = remember { mutableStateMapOf<String, SourceHealth>() }
    var confirmJioSaavn by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(configs.map { Triple(it.id, it.baseUrl, it.enabled) }) {
        configs.filter { it.kind.needsServer && it.isComplete }.forEach { config ->
            launch {
                health[config.id] = runCatching { SourceRegistry.probeCandidate(config) }
                    .getOrElse { SourceHealth.Unreachable(it.message ?: it.javaClass.simpleName) }
            }
        }
    }
    val lossless = AudioQuality.entries.getOrNull(settings.downloadQuality)?.let { it == AudioQuality.MAX }
        ?: (settings.audioQualityWifi == AudioQuality.MAX || settings.audioQualityMobile == AudioQuality.MAX)
    SettingsGroup(
        header = "Sources, tried in this order",
        footer = buildString {
            append("If a source does not have a track or cannot be reached, the next one is tried. ")
            append("Sources above YouTube Music replace its recording only when they return the same version in better quality.")
            if (!lossless) append(" Sources are used when audio quality is set to Lossless; until then every song comes from YouTube Music.")
        },
    ) {
        ordered.forEachIndexed { index, config ->
            if (index > 0) RowDivider()
            SourceRow(
                position = index + 1,
                config = config,
                health = health[config.id],
                onToggle = { on ->
                    if (on && config.kind == SourceKind.JIOSAAVN) confirmJioSaavn = config.id else SourceRegistry.setEnabled(config.id, on)
                },
                onClick = if (config.kind.isUserAdded) ({ onRoute(ROUTE_ADDON + config.id) }) else null,
            )
        }
        RowDivider()
        SettingsRow(
            icon = SfIcons.Add,
            title = "Add an addon",
            subtitle = "Point the app at an addon server you host or were given a link to",
            titleColor = GlassAccentRed,
            onClick = { onRoute(ROUTE_ADDON_NEW) },
        )
    }

    val webDav by MusicServers.webDav.collectAsState()
    SettingsGroup(
        header = "WebDAV",
        footer = "Point the app at a WebDAV music folder — your Nextcloud Music directory or any server speaking WebDAV. Its songs show on Home under Your playlists.",
    ) {
        SettingsRow(
            icon = SfIcons.Cloud,
            title = if (webDav.configured) "Music on your server" else "Connect a server under Sources",
            subtitle = if (webDav.configured) listOf(webDav.url, webDav.username).filter { it.isNotBlank() }.joinToString(" · ") else null,
            onClick = { onRoute(ROUTE_WEBDAV) },
        )
        if (webDav.configured) {
            RowDivider()
            DestructiveRow("Disconnect", onClick = { MusicServers.setWebDav(WebDavServer()) })
        }
    }

    val smb by MusicServers.smb.collectAsState()
    SettingsGroup(
        header = "SMB",
        footer = "Point the app at a shared music folder — a NAS or Windows share speaking SMB. Its songs show on Home under Your playlists.",
    ) {
        SettingsRow(
            icon = SfIcons.Storage,
            title = if (smb.configured) "Music on a file share" else "Connect a share under Sources",
            subtitle = if (smb.configured) listOf(smb.host, smb.share, smb.username).filter { it.isNotBlank() }.joinToString(" · ") else null,
            onClick = { onRoute(ROUTE_SMB) },
        )
        if (smb.configured) {
            RowDivider()
            DestructiveRow("Disconnect", onClick = { MusicServers.setSmb(SmbShare()) })
        }
    }

    SettingsGroup(
        header = "Source matching",
        footer = "A larger tolerance accepts more source matches; a smaller tolerance is stricter. The default is 5 seconds.",
    ) {
        SliderRow(
            icon = SfIcons.Tune,
            title = "Track length tolerance",
            subtitle = "Maximum duration difference allowed for a replacement stream",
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
}

@Composable
private fun SourceRow(
    position: Int,
    config: SourceConfig,
    health: SourceHealth?,
    onToggle: (Boolean) -> Unit,
    onClick: (() -> Unit)?,
) {
    val icon = when (config.kind) {
        SourceKind.ADDON, SourceKind.CUSTOM_MODULE -> SfIcons.Extension
        SourceKind.JIOSAAVN -> SfIcons.GraphicEq
        SourceKind.YOUTUBE -> SfIcons.PlayCircle
    }
    SettingsRow(
        iconContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "$position",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(18.dp),
                )
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(ICON_SIZE))
            }
        },
        title = config.displayName,
        subtitle = statusLine(config, health),
        onClick = onClick,
        trailing = {
            if (config.kind == SourceKind.YOUTUBE) {
                Text("Always on", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                AppleSwitch(config.enabled, onToggle)
            }
        },
    )
}

private fun statusLine(config: SourceConfig, health: SourceHealth?): String {
    val status = when {
        !config.isComplete -> "Tap to finish setting up"
        config.kind == SourceKind.JIOSAAVN -> JIOSAAVN_WARNING
        health is SourceHealth.Ok -> (listOfNotNull(health.detail) + config.kind.labels).take(3).joinToString(" · ")
        health is SourceHealth.Rejected -> health.reason
        health is SourceHealth.Unreachable -> "Can't reach it right now · ${health.reason}"
        config.kind.needsServer -> "Checking…"
        else -> config.kind.labels.joinToString(" · ")
    }
    if (!config.kind.isUserAdded) return status
    val policy = listOfNotNull(config.activeQuality?.label, if (config.allowDownloads) "Downloads allowed" else "Streaming only")
    return status + "\n" + policy.joinToString(" · ")
}

@Composable
private fun AddonPage(configId: String?, onDone: () -> Unit) {
    val configs by SourceRegistry.configs.collectAsState()
    val existing = configId?.let { id -> configs.firstOrNull { it.id == id } }
    var url by remember { mutableStateOf(existing?.baseUrl.orEmpty()) }
    var status by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun run(save: Boolean) {
        if (busy || url.isBlank()) return
        busy = true
        status = "Checking…"
        scope.launch {
            try {
                val candidate = SourceRegistry.identify(url, existing).getOrElse {
                    status = it.message ?: "Could not tell what that link is"
                    return@launch
                }
                SourceRegistry.duplicateOf(candidate.baseUrl, exceptId = existing?.id)?.let {
                    status = "Already added as ${it.displayName}"
                    return@launch
                }
                status = when (val health = SourceRegistry.probeCandidate(candidate)) {
                    is SourceHealth.Ok -> listOfNotNull("Connected", candidate.kind.label, health.detail).joinToString(" · ")
                    is SourceHealth.Rejected -> health.reason
                    is SourceHealth.Unreachable -> "Can't reach it right now · ${health.reason}"
                }
                if (save) {
                    if (existing == null) SourceRegistry.add(candidate) else SourceRegistry.update(candidate)
                    onDone()
                }
            } finally {
                busy = false
            }
        }
    }
    SettingsGroup(
        topSpacing = 0.dp,
        footer = "Paste the addon's URL — either its root or its manifest.json. The app reads what it can search and stream, then asks it for tracks over plain HTTP.",
    ) {
        FieldRow(url, { url = it.trim() }, "https://addon.example.com/manifest.json", KeyboardType.Uri)
        if (status != null) {
            RowDivider()
            SettingsRow(icon = SfIcons.Dns, title = status.orEmpty())
        }
    }
    SettingsGroup {
        SettingsRow(
            title = if (existing == null) "Add" else "Save",
            titleColor = GlassAccentRed,
            enabled = url.isNotBlank() && !busy,
            onClick = { run(save = true) },
        )
        RowDivider()
        SettingsRow(title = if (busy) "Testing…" else "Test", enabled = url.isNotBlank() && !busy, onClick = { run(save = false) })
    }
    if (existing == null) return
    val options = existing.qualityOptions
    val active = existing.activeQuality
    if (options.isNotEmpty() && active != null) {
        ChoiceGroup(
            options = options,
            selected = active,
            label = { it.label },
            header = "Quality",
            footer = null,
            onSelect = { SourceRegistry.update(existing.copy(pickedQuality = it.value)) },
        )
    }
    SettingsGroup(
        footer = "The addon decides whether its tracks may be saved. Streaming-only addons are skipped for downloads.",
    ) {
        SettingsRow(
            icon = if (existing.allowDownloads) SfIcons.Download else SfIcons.FileDownloadOff,
            title = if (existing.allowDownloads) "Downloads allowed" else "Streaming only",
        )
    }
    SettingsGroup {
        DestructiveRow("Remove", onClick = { SourceRegistry.remove(existing.id); onDone() })
    }
}

@Composable
private fun WebDavPage(onDone: () -> Unit) {
    val saved by MusicServers.webDav.collectAsState()
    var url by remember { mutableStateOf(saved.url) }
    var username by remember { mutableStateOf(saved.username) }
    var password by remember { mutableStateOf(saved.password) }
    var status by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    SettingsGroup(
        topSpacing = 0.dp,
        footer = "Point the app at a WebDAV music folder — your Nextcloud Music directory or any server speaking WebDAV.",
    ) {
        FieldRow(url, { url = it.trim() }, "https://cloud.example.com/remote.php/dav/files/user/Music", KeyboardType.Uri)
        RowDivider()
        FieldRow(username, { username = it }, "Username")
        RowDivider()
        FieldRow(password, { password = it }, "Password", secret = true)
    }
    ConnectionActions(
        canSubmit = WebDavConfig.isConfigured(url) && !busy,
        busy = busy,
        status = status,
        configured = saved.configured,
        onTest = {
            busy = true
            status = null
            scope.launch {
                status = WebDavClient.testConnection(url, username, password)
                    .fold({ "Connected" }, { "Couldn't reach it: ${it.message ?: it.javaClass.simpleName}" })
                busy = false
            }
        },
        onSave = { MusicServers.setWebDav(WebDavServer(url, username, password)); onDone() },
        onDisconnect = { MusicServers.setWebDav(WebDavServer()); onDone() },
    )
}

@Composable
private fun SmbPage(onDone: () -> Unit) {
    val saved by MusicServers.smb.collectAsState()
    var host by remember { mutableStateOf(saved.host) }
    var share by remember { mutableStateOf(saved.share) }
    var folder by remember { mutableStateOf(saved.basePath) }
    var username by remember { mutableStateOf(saved.username) }
    var password by remember { mutableStateOf(saved.password) }
    var status by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val draft = SmbShare(host, share, folder, username, password)
    SettingsGroup(
        topSpacing = 0.dp,
        footer = "Point the app at a shared music folder — a NAS or Windows share speaking SMB. Leave the username and password empty for guest access.",
    ) {
        FieldRow(host, { host = it.trim() }, "nas.local or 192.168.1.10:4445", KeyboardType.Uri)
        RowDivider()
        FieldRow(share, { share = it.trim() }, "Share name, e.g. Music")
        RowDivider()
        FieldRow(folder, { folder = it }, "Folder inside the share, e.g. media/music (optional)")
        RowDivider()
        FieldRow(username, { username = it }, "Username")
        RowDivider()
        FieldRow(password, { password = it }, "Password", secret = true)
    }
    ConnectionActions(
        canSubmit = SmbConfig.isConfigured(host, share) && !busy,
        busy = busy,
        status = status,
        configured = saved.configured,
        onTest = {
            busy = true
            status = null
            scope.launch {
                status = SmbClient.testConnection(draft)
                    .fold({ "Connected" }, { "Couldn't reach it: ${it.message ?: it.javaClass.simpleName}" })
                busy = false
            }
        },
        onSave = { MusicServers.setSmb(draft); onDone() },
        onDisconnect = { MusicServers.setSmb(SmbShare()); onDone() },
    )
}

@Composable
private fun ConnectionActions(
    canSubmit: Boolean,
    busy: Boolean,
    status: String?,
    configured: Boolean,
    onTest: () -> Unit,
    onSave: () -> Unit,
    onDisconnect: () -> Unit,
) {
    SettingsGroup {
        SettingsRow(
            icon = SfIcons.Dns,
            title = when {
                busy -> "Testing…"
                status != null -> status
                else -> "Test"
            },
            enabled = canSubmit,
            onClick = onTest,
        )
        RowDivider()
        SettingsRow(title = "Save", titleColor = GlassAccentRed, enabled = canSubmit, onClick = onSave)
        if (configured) {
            RowDivider()
            DestructiveRow("Disconnect", onClick = onDisconnect)
        }
    }
}

@Composable
private fun FieldRow(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    secret: Boolean = false,
) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 15.dp)) {
        if (value.isEmpty()) {
            Text(placeholder, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onBackground),
            cursorBrush = SolidColor(GlassAccentRed),
            visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = KeyboardOptions(keyboardType = if (secret) KeyboardType.Password else keyboardType),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
