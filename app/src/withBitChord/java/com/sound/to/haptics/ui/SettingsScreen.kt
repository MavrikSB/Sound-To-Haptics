package com.sound.to.haptics.ui

import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.SubtitlesOff
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.SpatialAudioOff
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.SwitchAccount
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material.icons.rounded.CloudUpload
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Adjust
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MotionPhotosOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.sound.to.haptics.BuildConfig
import com.sound.to.haptics.bitchord.data.lyrics.bc.LyricsSource
import com.sound.to.haptics.bitchord.data.lyrics.bc.TRANSLATION_LANGUAGES
import com.sound.to.haptics.bitchord.data.lyrics.bc.translationLanguageName
import com.sound.to.haptics.settings.AppSettings
import com.sound.to.haptics.settings.AppSettingsState
import com.sound.to.haptics.settings.AudioQuality
import com.sound.to.haptics.settings.HapticEngine
import com.sound.to.haptics.settings.PlayerTheme
import com.sound.to.haptics.settings.ThemeMode
import com.sound.to.haptics.settings.ThemeStyle
import com.sound.to.haptics.ui.apple.AppleAlert
import com.sound.to.haptics.ui.apple.AppleSegmented
import com.sound.to.haptics.ui.components.LocalBottomChromeInset
import com.sound.to.haptics.ui.liquid.isLiquidGlassSupported
import com.sound.to.haptics.ui.settings.lockScreenRows
import com.sound.to.haptics.ui.settings.ChoiceGroup
import com.sound.to.haptics.ui.settings.DestructiveRow
import com.sound.to.haptics.ui.settings.ICON_SIZE
import com.sound.to.haptics.ui.settings.ROW_INSET
import com.sound.to.haptics.ui.settings.RowDivider
import com.sound.to.haptics.ui.settings.SearchableSettingsGroup
import com.sound.to.haptics.ui.settings.SettingsBackup
import com.sound.to.haptics.ui.settings.SettingsGroup
import com.sound.to.haptics.ui.settings.SettingsPageTitle
import com.sound.to.haptics.ui.settings.SettingsRow
import com.sound.to.haptics.ui.settings.SettingsSearch
import com.sound.to.haptics.ui.settings.SettingsSubRow
import com.sound.to.haptics.ui.settings.SettingsSwitchRow
import com.sound.to.haptics.ui.settings.SliderRow
import com.sound.to.haptics.ui.settings.TEXT_INSET
import com.sound.to.haptics.ui.settings.clearImageCache
import com.sound.to.haptics.ui.settings.hasSystemEqualizer
import com.sound.to.haptics.ui.settings.openSystemEqualizer
import com.sound.to.haptics.ui.settings.supportedRefreshRates
import com.sound.to.haptics.ui.theme.GlassAccentRed
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

data class SettingsAccount(
    val signedIn: Boolean = false,
    val name: String? = null,
    val email: String? = null,
    val avatarUrl: String? = null,
)

private enum class SettingsCategory(val title: String, val icon: ImageVector) {
    HAPTICS("Haptics", Icons.Rounded.Vibration),
    DOWNLOADS("Downloads", com.sound.to.haptics.ui.icons.SfIcons.Download),
    PLAYBACK("Playback", com.sound.to.haptics.ui.icons.SfIcons.PlayCircle),
    CONTENT_PREFERENCES("Content Preferences", com.sound.to.haptics.ui.icons.SfIcons.Video),
    APPEARANCE("Appearance", com.sound.to.haptics.ui.icons.SfIcons.Appearance),
    LOCK_SCREEN("Lock Screen", com.sound.to.haptics.ui.icons.SfIcons.Lock),
    PERFORMANCE("Performance", com.sound.to.haptics.ui.icons.SfIcons.Performance),
    STORAGE("Storage", com.sound.to.haptics.ui.icons.SfIcons.Storage),
    NETWORK("Network", com.sound.to.haptics.ui.icons.SfIcons.Dns),
    YOUR_DATA("Backup and Restore", com.sound.to.haptics.ui.icons.SfIcons.YourData),
    MISCELLANEOUS("Miscellaneous", com.sound.to.haptics.ui.icons.SfIcons.Miscellaneous),
    LANGUAGE("Language", com.sound.to.haptics.ui.icons.SfIcons.Language),
}

private sealed interface SettingsDialog {
    data object ClearCache : SettingsDialog
    data object ClearLibrary : SettingsDialog
    data object Reset : SettingsDialog
    data object SignOut : SettingsDialog
    data object HighPerformance : SettingsDialog
    data object HighPerformanceWarning : SettingsDialog
    data object Import : SettingsDialog
}

@Composable
fun SettingsScreen(
    onClearHapticCache: () -> Unit,
    onClearLibrary: () -> Unit = {},
    account: SettingsAccount = SettingsAccount(),
    channelName: String? = null,
    onLoadChannels: suspend () -> List<com.sound.to.haptics.bitchord.data.model.AccountChannel> = { emptyList() },
    onSwitchChannel: (com.sound.to.haptics.bitchord.data.model.AccountChannel) -> Unit = {},
    onSignIn: () -> Unit = {},
    onSignOut: () -> Unit = {},
    audioSessionId: () -> Int = { 0 },
    outputDevice: () -> android.media.AudioDeviceInfo? = { null },
) {
    val settings by AppSettings.state.collectAsState()
    val context = LocalContext.current
    var routes by rememberSaveable { mutableStateOf(listOf<String>()) }
    var forward by remember { mutableStateOf(true) }
    fun open(route: String) { forward = true; routes = routes + route }
    fun back() { forward = false; routes = routes.dropLast(1) }
    var dialog by remember { mutableStateOf<SettingsDialog?>(null) }
    var exportStatus by remember { mutableStateOf<String?>(null) }
    var importStatus by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    if (routes.isNotEmpty()) BackHandler { back() }
    val batterySettings = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        dialog = SettingsDialog.HighPerformance
    }

    val exportPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { target ->
        if (target == null) return@rememberLauncherForActivityResult
        scope.launch {
            exportStatus = SettingsBackup.exportTo(context, target).fold(
                onSuccess = { "Exported $it settings" },
                onFailure = { "Export failed: ${it.message ?: "unknown error"}" },
            )
        }
    }
    val importPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { source ->
        if (source == null) return@rememberLauncherForActivityResult
        scope.launch {
            importStatus = SettingsBackup.importFrom(context, source).fold(
                onSuccess = { "Imported $it settings" },
                onFailure = { "Import failed: ${it.message ?: "unknown error"}" },
            )
        }
    }

    val actions = SettingsActions(
        clearCache = { if (settings.confirmBeforeClearingCache) dialog = SettingsDialog.ClearCache else onClearHapticCache() },
        clearLibrary = { if (settings.confirmBeforeClearingLibrary) dialog = SettingsDialog.ClearLibrary else onClearLibrary() },
        clearImages = {
            scope.launch {
                clearImageCache(context)
                Toast.makeText(context, "Image cache cleared", Toast.LENGTH_SHORT).show()
            }
        },
        reset = { dialog = SettingsDialog.Reset },
        equalizer = {
            if (!openSystemEqualizer(context, audioSessionId())) {
                Toast.makeText(context, "No system equalizer on this device", Toast.LENGTH_SHORT).show()
            }
        },
        highPerformance = { on -> if (on) dialog = SettingsDialog.HighPerformanceWarning else AppSettings.setHighPerformanceMode(false) },
        export = { exportPicker.launch(SettingsBackup.suggestedName()) },
        import = { dialog = SettingsDialog.Import },
        exportStatus = exportStatus,
        importStatus = importStatus,
        outputDevice = outputDevice,
    )

    AdaptiveContentWidth(Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = routes.lastOrNull(),
            transitionSpec = {
                (slideInHorizontally(tween(320)) { if (forward) it else -it / 3 } + fadeIn(tween(200))) togetherWith
                    (slideOutHorizontally(tween(320)) { if (forward) -it / 3 else it } + fadeOut(tween(200)))
            },
            label = "settingsPage",
        ) { current ->
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(bottom = LocalBottomChromeInset.current + 28.dp),
            ) {
                val category = SettingsCategory.entries.firstOrNull { it.name == current }
                if (current != null) {
                    BackCircle(onClick = { back() }, modifier = Modifier.padding(start = 16.dp, top = 8.dp))
                } else {
                    Spacer(Modifier.height(20.dp))
                }
                SettingsPageTitle(
                    category?.title ?: if (com.sound.to.haptics.ui.settings.isSourcesRoute(current)) com.sound.to.haptics.ui.settings.sourcesTitle(current.orEmpty()) else when (current) {
                        ROUTE_ACCOUNT -> "Account & integrations"
                        ROUTE_CHANNELS -> "Listen as"
                        ROUTE_LISTENBRAINZ -> "ListenBrainz"
                        ROUTE_DOWNLOAD_QUALITY -> "Download quality"
                        ROUTE_QUALITY_WIFI -> "On Wi-Fi"
                        ROUTE_QUALITY_MOBILE -> "On mobile data"
                        ROUTE_LYRICS_SOURCES -> "Lyrics sources"
                        ROUTE_TRANSLATION -> "Translation language"
                        ROUTE_APP_LANGUAGE -> "App language"
                        ROUTE_SIGNATURE_API -> "Signature API URL"
                        ROUTE_FONT -> "Font"
                        ROUTE_AUTOMIX_PERFORMANCE -> "Automix performance"
                        ROUTE_CUSTOMIZE_HOME -> "Customize Home"
                        ROUTE_EQUALIZER -> "Equalizer"
                        else -> "Settings"
                    },
                )
                if (current == null) {
                    var query by rememberSaveable { mutableStateOf("") }
                    SearchField(query, { query = it }, Modifier.padding(start = 20.dp, end = 20.dp, bottom = 4.dp))
                    val search = SettingsSearch(query)
                    if (search.active) {
                        SettingsCategory.entries.forEach { CategoryContent(it, search, settings, actions, ::open) }
                        if (!search.anyMatch) {
                            Text(
                                "No settings match “${query.trim()}”",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(top = 40.dp),
                            )
                        }
                    } else {
                        MainPage(settings, account, onOpen = { open(it.name) }, onRoute = ::open, onAccount = { open(ROUTE_ACCOUNT) })
                    }
                } else if (current == ROUTE_ACCOUNT) {
                    AccountPage(account, settings, channelName, onSignIn = onSignIn, onSignOut = { dialog = SettingsDialog.SignOut }, onOpen = ::open)
                } else if (current == ROUTE_CHANNELS) {
                    ChannelsPage(channelName, onLoadChannels, onPick = { onSwitchChannel(it); back() })
                } else if (current == ROUTE_LISTENBRAINZ) {
                    ListenBrainzPage(settings, onDone = { back() })
                } else if (current == ROUTE_CUSTOMIZE_HOME) {
                    com.sound.to.haptics.ui.settings.CustomizeHomePage(settings)
                } else if (current == ROUTE_EQUALIZER) {
                    val context = LocalContext.current
                    com.sound.to.haptics.ui.settings.EqualizerPage(
                        settings,
                        audioSessionId(),
                        onSystemEqualizer = if (remember { hasSystemEqualizer(context) }) actions.equalizer else null,
                    )
                } else if (current == ROUTE_SIGNATURE_API) {
                    SignatureApiPage(settings, onDone = { back() })
                } else if (com.sound.to.haptics.ui.settings.isSourcesRoute(current)) {
                    com.sound.to.haptics.ui.settings.SourcesRoutePage(current, settings, onRoute = ::open, onDone = { back() })
                } else if (category != null) {
                    CategoryContent(category, SettingsSearch(""), settings, actions, ::open, firstTop = 0.dp)
                } else {
                    SubPage(current, settings, onDone = { back() })
                }
            }
        }
    }

    when (dialog) {
        SettingsDialog.ClearCache -> AppleAlert(
            title = "Clear song cache?",
            message = "All cached songs and their haptic tracks will be deleted. They will stream again the next time you play them.",
            confirmLabel = "Clear",
            destructive = true,
            onConfirm = { onClearHapticCache(); dialog = null },
            onDismiss = { dialog = null },
        )
        SettingsDialog.ClearLibrary -> AppleAlert(
            title = "Clear Offline Library?",
            message = "Every converted song and its haptic tracks will be removed from this device.",
            confirmLabel = "Delete",
            destructive = true,
            onConfirm = { onClearLibrary(); dialog = null },
            onDismiss = { dialog = null },
        )
        SettingsDialog.Reset -> AppleAlert(
            title = "Reset Settings?",
            message = "Appearance, haptics and playback go back to their defaults. Your songs are kept.",
            confirmLabel = "Reset",
            onConfirm = { AppSettings.resetToDefaults(); dialog = null },
            onDismiss = { dialog = null },
        )
        SettingsDialog.SignOut -> AppleAlert(
            title = "Sign out of ${account.name ?: "YouTube Music"}?",
            message = "Your YouTube Music session is forgotten on this device. Haptic tracks stay on this device.",
            confirmLabel = "Sign Out",
            destructive = true,
            onConfirm = { onSignOut(); dialog = null },
            onDismiss = { dialog = null },
        )
        SettingsDialog.HighPerformanceWarning -> AppleAlert(
            title = "Before enabling",
            message = "First set Sound To Haptics' battery usage to Unrestricted. Higher refresh rates use more battery, CPU and GPU, and may warm your device.",
            confirmLabel = "Open battery settings",
            onConfirm = {
                dialog = null
                val details = android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.fromParts("package", context.packageName, null))
                val intent = details.takeIf { it.resolveActivity(context.packageManager) != null } ?: android.content.Intent(android.provider.Settings.ACTION_SETTINGS)
                runCatching { batterySettings.launch(intent) }.onFailure { dialog = SettingsDialog.HighPerformance }
            },
            onDismiss = { dialog = null },
        )
        SettingsDialog.HighPerformance -> AppleAlert(
            title = "Enable high performance mode?",
            message = "Enable only if Sound To Haptics' battery use is set to Unrestricted. Android can still limit the refresh rate when the device is hot or low on power.",
            confirmLabel = "Enable",
            dismissLabel = "Not yet",
            onConfirm = { AppSettings.setHighPerformanceMode(true); dialog = null },
            onDismiss = { dialog = null },
        )
        SettingsDialog.Import -> AppleAlert(
            title = "Import a backup?",
            message = "This replaces this device’s settings with the contents of the file. Export the current data first if you want to keep it.",
            confirmLabel = "Choose file",
            onConfirm = { dialog = null; importPicker.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
            onDismiss = { dialog = null },
        )
        null -> Unit
    }
}

private class SettingsActions(
    val clearCache: () -> Unit,
    val clearLibrary: () -> Unit,
    val clearImages: () -> Unit,
    val reset: () -> Unit,
    val equalizer: () -> Unit,
    val highPerformance: (Boolean) -> Unit,
    val export: () -> Unit,
    val import: () -> Unit,
    val exportStatus: String?,
    val importStatus: String?,
    val outputDevice: () -> android.media.AudioDeviceInfo?,
)

@Composable
private fun MainPage(
    settings: AppSettingsState,
    account: SettingsAccount,
    onOpen: (SettingsCategory) -> Unit,
    onRoute: (String) -> Unit,
    onAccount: () -> Unit,
) {
    val context = LocalContext.current
    SettingsGroup {
        SettingsRow(
            icon = com.sound.to.haptics.ui.icons.SfIcons.Person,
            iconContent = account.avatarUrl?.takeIf { account.signedIn }?.let { url ->
                {
                    AsyncImage(
                        model = url,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(ICON_SIZE + 6.dp).clip(CircleShape),
                    )
                }
            },
            title = "Account & integrations",
            subtitle = when {
                !account.signedIn -> "Not signed in"
                !account.email.isNullOrBlank() -> account.email
                !account.name.isNullOrBlank() -> account.name
                else -> "Signed in"
            },
            onClick = onAccount,
        )
    }

    val metered = remember {
        (context.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager)?.isActiveNetworkMetered ?: false
    }
    SettingsGroup(header = "Audio quality") {
        SettingsRow(
            icon = com.sound.to.haptics.ui.icons.SfIcons.Extension,
            title = "Sources",
            subtitle = "Where audio comes from and the order used",
            onClick = { onRoute(com.sound.to.haptics.ui.settings.ROUTE_SOURCES) },
        )
        SettingsSubRow(
            title = "Direct Source Stream",
            checked = settings.directSourceStream,
            onCheckedChange = AppSettings::setDirectSourceStream,
        )
        RowDivider()
        SettingsRow(
            icon = com.sound.to.haptics.ui.icons.SfIcons.Wifi,
            title = "On Wi-Fi",
            badge = "In use".takeIf { !metered },
            value = settings.audioQualityWifi.label,
            onClick = { onRoute(ROUTE_QUALITY_WIFI) },
        )
        RowDivider()
        SettingsRow(
            icon = com.sound.to.haptics.ui.icons.SfIcons.SignalCellularAlt,
            title = "On mobile data",
            badge = "In use".takeIf { metered },
            value = settings.audioQualityMobile.label,
            onClick = { onRoute(ROUTE_QUALITY_MOBILE) },
        )
        RowDivider()
        val atmosSupported = com.sound.to.haptics.bitchord.data.DeviceCodecs.playsDolbyAtmos
        SettingsRow(
            iconContent = { Icon(androidx.compose.ui.res.painterResource(com.sound.to.haptics.R.drawable.ic_dolby_atmos), contentDescription = null, tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(ICON_SIZE)) },
            title = "Dolby Atmos",
            subtitle = if (atmosSupported) {
                "Play the more immersive, surround version of a song when there is one."
            } else {
                "This device can't play Atmos, so these songs play in their usual version"
            },
            enabled = atmosSupported,
            onClick = { AppSettings.setDolbyAtmos(!settings.dolbyAtmos) },
            trailing = {
                com.sound.to.haptics.ui.apple.AppleSwitch(settings.dolbyAtmos && atmosSupported, AppSettings::setDolbyAtmos, enabled = atmosSupported)
            },
        )
    }

    SettingsGroup(header = "Haptics") {
        SettingsRow(
            icon = Icons.Rounded.Vibration,
            title = "Engine",
            value = settings.hapticEngine.label.substringBefore(" ("),
            onClick = { onOpen(SettingsCategory.HAPTICS) },
        )
    }

    SettingsGroup {
        SettingsCategory.entries.filter { it != SettingsCategory.HAPTICS }.forEachIndexed { index, category ->
            if (index > 0) RowDivider()
            SettingsRow(icon = category.icon, title = category.title, onClick = { onOpen(category) })
        }
    }

    val updateScope = androidx.compose.runtime.rememberCoroutineScope()
    val updateContext = androidx.compose.ui.platform.LocalContext.current
    SettingsGroup(header = "Updates", footer = "Checks GitHub for a newer release every time the app opens.") {
        SettingsRow(
            title = "Automatic Updates",
            onClick = { AppSettings.setAutoUpdates(!settings.autoUpdates) },
            trailing = { com.sound.to.haptics.ui.apple.AppleSwitch(settings.autoUpdates, AppSettings::setAutoUpdates) },
        )
        RowDivider()
        SettingsRow(
            title = "Check for Updates",
            onClick = { updateScope.launch { com.sound.to.haptics.update.AppUpdater.checkNow(updateContext) } },
        )
    }

    Text(
        "Sound To Haptics ${BuildConfig.VERSION_NAME}",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(top = 26.dp),
    )
}

private enum class DownloadTier(val label: String, val detail: String, val perTrack: String, val quality: AudioQuality) {
    LOSSLESS("Lossless", "Best available; lossless sources first", "~30 MB", AudioQuality.MAX),
    HIGH("High", "Best audio on offer; source quality first", "~8 MB", AudioQuality.HIGH),
    STANDARD("Standard", "~128 kbps Opus · fits more on the device", "~4 MB", AudioQuality.NORMAL);

    companion object {
        fun of(ordinal: Int): DownloadTier? = entries.firstOrNull { it.quality.ordinal == ordinal }
    }
}

private const val CACHE_STOPS = 20
private const val CACHE_STEP_MB = 512

private fun cacheStopOf(mb: Int): Int = if (mb <= 0) CACHE_STOPS else ((mb + CACHE_STEP_MB / 2) / CACHE_STEP_MB - 1).coerceIn(0, CACHE_STOPS - 1)

private fun cacheMbOf(stop: Int): Int = if (stop >= CACHE_STOPS) 0 else (stop + 1) * CACHE_STEP_MB

private fun formatCacheSize(mb: Int): String {
    if (mb <= 0) return "Unlimited"
    if (mb < 1024) return "$mb MB"
    val gb = mb / 1024f
    return if (gb == gb.toInt().toFloat()) "${gb.toInt()} GB" else "%.1f GB".format(Locale.ROOT, gb)
}

@Composable
private fun CategoryContent(
    category: SettingsCategory,
    search: SettingsSearch,
    settings: AppSettingsState,
    actions: SettingsActions,
    onRoute: (String) -> Unit,
    firstTop: Dp = 26.dp,
) {
    fun header(name: String) = if (search.active) "${category.title} · $name" else name
    val main = if (search.active) category.title else null
    val context = LocalContext.current
    val metered = remember {
        (context.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager)?.isActiveNetworkMetered ?: false
    }
    when (category) {
        SettingsCategory.HAPTICS -> HapticsContent(search, settings, firstTop, ::header, main)

        SettingsCategory.DOWNLOADS -> SearchableSettingsGroup(search, header = main, topSpacing = firstTop) {
            row("Download quality", "offline", "lossless") {
                val tier = DownloadTier.of(settings.downloadQuality)
                SettingsRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.Download,
                    title = "Download quality",
                    subtitle = "${(tier ?: DownloadTier.LOSSLESS).perTrack} per track, whatever the connection",
                    value = tier?.label ?: "Same as streaming",
                    onClick = { onRoute(ROUTE_DOWNLOAD_QUALITY) },
                )
            }
            row("Download over Wi-Fi only", "wi-fi", "cellular", divided = false) {
                SettingsSubRow(
                    title = "Download over Wi-Fi only",
                    checked = settings.wifiOnlyDownloads,
                    onCheckedChange = AppSettings::setWifiOnlyDownloads,
                    badge = "Blocking".takeIf { settings.wifiOnlyDownloads && metered },
                )
            }
            row("Export compatible downloads", "music folder") {
                SettingsSubRow(
                    title = "Export compatible downloads",
                    checked = settings.exportDownloads,
                    onCheckedChange = AppSettings::setExportDownloads,
                    subtitle = "Music/Sound To Haptics".takeIf { settings.exportDownloads },
                )
            }
            row("Keep playlists updated", "playlist", "new songs", "background", "automatic") {
                SettingsSubRow(
                    title = "Keep playlists updated",
                    checked = settings.syncDownloadedPlaylists,
                    onCheckedChange = AppSettings::setSyncDownloadedPlaylists,
                    subtitle = "Checks twice a day and downloads songs newly added to your downloaded playlists",
                )
            }
            row("Download liked songs", "liked", "favorites", "offline", "automatic") {
                SettingsSubRow(
                    title = "Download liked songs",
                    checked = settings.downloadLikedSongs,
                    onCheckedChange = AppSettings::setDownloadLikedSongs,
                    subtitle = "Downloads your Liked Music and every song you like from now on",
                )
            }
        }

        SettingsCategory.PLAYBACK -> SearchableSettingsGroup(search, header = main, topSpacing = firstTop) {
            row("Output precision", "pcm", "bit depth", "sample rate", "dac") {
                val description = remember(actions.outputDevice()) { com.sound.to.haptics.settings.OutputDevices.describe(context, actions.outputDevice()) }
                SettingsRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.GraphicEq,
                    title = "Output precision",
                    subtitle = description,
                )
            }
            row("Prefer USB DAC", "headphone", "output") {
                val usb = remember { com.sound.to.haptics.settings.OutputDevices.usbDac(context.getSystemService(android.content.Context.AUDIO_SERVICE) as android.media.AudioManager) != null }
                SettingsSubRow(
                    title = "Prefer USB DAC",
                    checked = settings.preferUsbDac,
                    onCheckedChange = AppSettings::setPreferUsbDac,
                    badge = "Connected".takeIf { usb },
                )
            }
            row("Loudness normalization", "loudness", "volume", "normalize", "replaygain", "lufs") {
                SettingsSwitchRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.VolumeUp,
                    title = "Loudness normalization",
                    subtitle = "Levels every track to the same loudness",
                    checked = settings.loudnessNormalization,
                    onCheckedChange = AppSettings::setLoudnessNormalization,
                )
            }
            row("Disable on Phone Speaker", "loudness", "speaker", "normalize") {
                SettingsSubRow(
                    title = "Disable on Phone Speaker",
                    checked = settings.loudnessOffOnSpeaker,
                    enabled = settings.loudnessNormalization,
                    onCheckedChange = AppSettings::setLoudnessOffOnSpeaker,
                )
            }
            if (!settings.automix) row("Crossfade", "fade", "gapless") {
                SliderRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.Waves,
                    title = "Crossfade",
                    subtitle = "Blends one track into the next",
                    value = if (settings.crossfadeSeconds == 0) "Off" else "${settings.crossfadeSeconds}s",
                    sliderValue = settings.crossfadeSeconds / 12f,
                    onSliderValue = { AppSettings.setCrossfadeSeconds((it * 12).roundToInt()) },
                )
            }
            row("Automix", "crossfade", "smart fade", "mix", "beta", "Mix album tracks".takeIf { settings.automix }, "Art transition".takeIf { settings.automix }, "Mini-player art transition".takeIf { settings.automix }) {
                Column {
                    SettingsRow(
                        icon = com.sound.to.haptics.ui.icons.SfIcons.AutoAwesome,
                        title = "Automix",
                        badge = "Beta",
                        subtitle = if (settings.automix) {
                            "Times and blends every transition from the tracks themselves. Turn it off if the phone gets hot or playback stutters."
                        } else {
                            "Times and blends transitions automatically, without a slider. Performance may vary on slower devices."
                        },
                        onClick = { AppSettings.setAutomix(!settings.automix) },
                        trailing = { com.sound.to.haptics.ui.apple.AppleSwitch(settings.automix, AppSettings::setAutomix) },
                    )
                    if (settings.automix) {
                        SettingsSubRow(
                            title = "Art transition",
                            subtitle = "Smoothly blends cover art between tracks during AutoMix.",
                            checked = settings.automixArtTransition,
                            onCheckedChange = AppSettings::setAutomixArtTransition,
                        )
                        SettingsSubRow(
                            title = "Mini-player art transition",
                            subtitle = "Shows artwork transitions in the mini-player during AutoMix.",
                            checked = settings.automixMiniArtTransition,
                            onCheckedChange = AppSettings::setAutomixMiniArtTransition,
                        )
                    }
                }
            }
            row("Karaoke", "karaoke", "sing", "stems", "vocals", "beta") {
                com.sound.to.haptics.ui.settings.KaraokeSettingRow()
            }
            row("Automix and Karaoke models", "automix", "karaoke", "models", "download") {
                com.sound.to.haptics.ui.settings.AutomixModelsRow()
            }
            row("Automix performance", "cpu", "battery") {
                SettingsRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.Tune,
                    title = "Automix performance",
                    subtitle = "Sets how much CPU background analysis may use",
                    value = settings.automixPerformance.label,
                    onClick = { onRoute(ROUTE_AUTOMIX_PERFORMANCE) },
                )
            }
            row("Skip silence", "silence") {
                SettingsSwitchRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.VolumeOff,
                    title = "Skip silence",
                    subtitle = "Trim gaps longer than a second",
                    checked = settings.skipSilence,
                    onCheckedChange = AppSettings::setSkipSilence,
                )
            }
            row("Haptic feedback", "haptic", "vibration", "feedback", "touch") {
                SettingsSwitchRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.SmartButton,
                    title = "Haptic feedback",
                    subtitle = "Vibrates on controls and when playback pauses. Held back while a song plays, so it never interrupts the song's haptics.",
                    checked = settings.hapticFeedback,
                    onCheckedChange = AppSettings::setHapticFeedback,
                )
            }
            row("Fade out before pausing", "sleep", "timer", "fade") {
                SettingsSwitchRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.SleepTimer,
                    title = "Fade out before pausing",
                    subtitle = "Gradually lowers volume over the last 30 seconds",
                    checked = settings.sleepFadeOut,
                    onCheckedChange = AppSettings::setSleepFadeOut,
                )
            }
            row("Auto-play on Bluetooth connection", "bluetooth", "auto", "play") {
                SettingsSwitchRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.Bluetooth,
                    title = "Auto-play on Bluetooth connection",
                    subtitle = "Resumes playback when Bluetooth headphones or a speaker connect, unless you paused it yourself",
                    checked = settings.autoPlayOnBluetooth,
                    onCheckedChange = AppSettings::setAutoPlayOnBluetooth,
                )
            }
            row("Spatial audio", "surround", "3d") {
                SettingsSwitchRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.SurroundSound,
                    title = "Spatial audio",
                    subtitle = "Widens stereo tracks for a more immersive feel",
                    checked = settings.spatialAudio,
                    onCheckedChange = { AppSettings.setSpatialAudio(it); com.sound.to.haptics.settings.SessionEffects.apply() },
                )
            }
            row("Equalizer", "eq", "bass", "treble") {
                SettingsRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.Tune,
                    title = "Equalizer",
                    subtitle = if (settings.eqEnabled) "On · presets and bands" else "Presets and bands",
                    onClick = { onRoute(ROUTE_EQUALIZER) },
                )
            }
        }

        SettingsCategory.CONTENT_PREFERENCES -> SearchableSettingsGroup(search, header = main, topSpacing = firstTop) {
            row("Customize Home", "home", "feed", "sections", "reorder", "layout") {
                SettingsRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.Apps,
                    title = "Customize Home",
                    subtitle = "Show, hide and reorder sections",
                    onClick = { onRoute(ROUTE_CUSTOMIZE_HOME) },
                )
            }
            row("Speed dial", "speed dial", "listen again", "most played", "grid", "home", "feed") {
                SettingsSwitchRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.Apps,
                    title = "Speed dial",
                    subtitle = "Show YouTube's Listen again as a grid at the top of Home",
                    checked = settings.homeSpeedDial,
                    onCheckedChange = AppSettings::setHomeSpeedDial,
                )
            }
            row("Replace music videos with tracks", "video", "audio", "music video", "convert", "song", "replace", "track") {
                SettingsSwitchRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.Video,
                    title = "Replace music videos with tracks",
                    subtitle = "Play the audio track instead of the video. Installed addons are tried first, then the YouTube Music audio version.",
                    checked = settings.preferMusicOnly,
                    onCheckedChange = AppSettings::setPreferMusicOnly,
                )
            }
            row("Hide Recents", "recents", "recent", "history", "feed", "home") {
                SettingsSwitchRow(icon = com.sound.to.haptics.ui.icons.SfIcons.VisibilityOff, title = "Hide Recents", checked = settings.hideRecents, onCheckedChange = AppSettings::setHideRecents)
            }
            row("Hide videos from Home", "video", "music video", "feed", "home") {
                SettingsSwitchRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.VisibilityOff,
                    title = "Hide videos from Home",
                    subtitle = "Shelves of only videos go too. Search, artists and playlists still show them",
                    checked = settings.hideHomeVideos,
                    onCheckedChange = AppSettings::setHideHomeVideos,
                )
            }
            row("Hide Top Picks for You", "top picks", "recommendations", "feed", "home") {
                SettingsSwitchRow(icon = com.sound.to.haptics.ui.icons.SfIcons.AutoAwesome, title = "Hide Top Picks for You", checked = settings.hideTopPicks, onCheckedChange = AppSettings::setHideTopPicks)
            }
            row("Hide Category Chips", "chips", "podcasts", "moods", "feed", "home") {
                SettingsSwitchRow(icon = com.sound.to.haptics.ui.icons.SfIcons.MusicNote, title = "Hide Category Chips", checked = settings.hideHomeChips, onCheckedChange = AppSettings::setHideHomeChips)
            }
            row("Hide Find Your Mood", "mood", "moods", "find your mood", "feed", "home") {
                SettingsSwitchRow(icon = com.sound.to.haptics.ui.icons.SfIcons.Star, title = "Hide Find Your Mood", checked = settings.hideHomeMoods, onCheckedChange = AppSettings::setHideHomeMoods)
            }
        }

        SettingsCategory.APPEARANCE -> SearchableSettingsGroup(search, header = main, topSpacing = firstTop) {
            row("Theme", "dark mode", "light mode") {
                Column {
                    SettingsRow(icon = com.sound.to.haptics.ui.icons.SfIcons.Brightness, title = "Theme")
                    AppleSegmented(
                        options = ThemeMode.entries.map { it.label },
                        selectedIndex = settings.themeMode.ordinal,
                        onSelect = { AppSettings.setThemeMode(ThemeMode.entries[it]) },
                        modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                    )
                }
            }
            row("Font", "typeface", "legacy") {
                SettingsRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.Font,
                    title = "Font",
                    subtitle = if (settings.appFontLegacy) "Inter · Original heavy weights" else "Inter · Apple Music weights",
                    value = if (settings.appFontLegacy) "Legacy" else "Default",
                    onClick = { onRoute(ROUTE_FONT) },
                )
            }
            row("Reduce animation", "motion") {
                SettingsSwitchRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.MotionPhotosOff,
                    title = "Reduce animation",
                    subtitle = "Freezes the main player's gradient instead of drifting, and calms animations across the app",
                    checked = settings.reduceMotion,
                    onCheckedChange = AppSettings::setReduceMotion,
                )
            }
            row("Reduce dynamic blur", "blur", "performance") {
                SettingsSwitchRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.BlurOff,
                    title = "Reduce dynamic blur",
                    subtitle = "Swaps frosted glass for solid fills across the app",
                    checked = settings.reduceDynamicBlur,
                    onCheckedChange = AppSettings::setReduceDynamicBlur,
                )
            }
            row("Disable blend effects", "blend", "blending", "colour", "color", "tint", "player", "menu") {
                SettingsSwitchRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.Gradient,
                    title = "Disable blend effects",
                    subtitle = "Shows player icons and text in plain colours instead of tinting them with the artwork",
                    checked = settings.disableBlendEffects,
                    onCheckedChange = AppSettings::setDisableBlendEffects,
                )
            }
            row("Liquid Glass", "glass", "blur", "standard") {
                val supported = isLiquidGlassSupported()
                SettingsSwitchRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.AutoAwesome,
                    title = "Liquid Glass",
                    subtitle = if (supported) "Real refracting glass on the floating nav bar, buttons and popups. Android 12+ only; uses more GPU." else "Requires Android 12 or newer",
                    checked = settings.themeStyle == ThemeStyle.LIQUID_GLASS,
                    onCheckedChange = { AppSettings.setThemeStyle(if (it) ThemeStyle.LIQUID_GLASS else ThemeStyle.STANDARD) },
                    enabled = supported,
                )
            }
            if (settings.themeStyle == ThemeStyle.LIQUID_GLASS) {
                row("Better Performance for Glass", "glass", "performance", "refraction", "frosted", "lag", divided = false) {
                    SettingsSubRow(
                        title = "Better Performance for Glass",
                        checked = settings.glassPerformance,
                        onCheckedChange = AppSettings::setGlassPerformance,
                    )
                }
                row("Glass Tint", "glass", "tint", "transparency", "opacity", divided = false) {
                    com.sound.to.haptics.ui.GlassTintSetting()
                }
                row("Progressive Blur", "blur", "status bar", "top", divided = false) {
                    SettingsSubRow(
                        title = "Progressive Blur",
                        checked = settings.progressiveBlur && !settings.reduceDynamicBlur,
                        onCheckedChange = AppSettings::setProgressiveBlur,
                        enabled = !settings.reduceDynamicBlur,
                    )
                }
            }
            row("Dynamic background", "background", "colour", "color", "gradient", "artwork", "ambient") {
                SettingsSwitchRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.Gradient,
                    title = "Dynamic background",
                    subtitle = "Colours from the last song you played drift slowly behind the Offline and BitChord home pages. Off keeps the background plain.",
                    checked = settings.dynamicBackground,
                    onCheckedChange = AppSettings::setDynamicBackground,
                )
            }
            row("Full-screen cover art", "artwork", "player") {
                SettingsSwitchRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.Fullscreen,
                    title = "Full-screen cover art",
                    subtitle = "Runs the cover to the edges of the player instead of a square sleeve",
                    checked = settings.fullBleedArtwork,
                    onCheckedChange = AppSettings::setFullBleedArtwork,
                )
            }
            row("Full-screen album/playlist cover", "artwork", "album", "playlist", "cover") {
                SettingsSwitchRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.Fullscreen,
                    title = "Full-screen album/playlist cover",
                    subtitle = "Runs album and playlist covers to the edges of the page instead of a framed sleeve",
                    checked = settings.fullBleedDetailArtwork,
                    onCheckedChange = AppSettings::setFullBleedDetailArtwork,
                )
            }
            row("Show total duration", "seek bar", "remaining time", "duration", "song length") {
                SettingsSwitchRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.Clock,
                    title = "Show total duration",
                    subtitle = "Shows the song's full length instead of the time remaining",
                    checked = settings.showTotalDuration,
                    onCheckedChange = AppSettings::setShowTotalDuration,
                )
            }
            row("Player theme", "background", "player", "mesh", "gradient", "simple", "blur") {
                Column {
                    SettingsRow(
                        icon = com.sound.to.haptics.ui.icons.SfIcons.Gradient,
                        title = "Player theme",
                        subtitle = when (settings.playerTheme) {
                            PlayerTheme.ARTWORK -> "The cover's own colours carry on below it"
                            PlayerTheme.SIMPLE -> "Plain black behind the whole player"
                        },
                    )
                    AppleSegmented(
                        options = listOf("Default", "Simple"),
                        selectedIndex = settings.playerTheme.ordinal,
                        onSelect = { AppSettings.setPlayerTheme(PlayerTheme.entries[it]) },
                        modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                    )
                }
            }
            row("Animated cover art", "canvas", "video") {
                SettingsSwitchRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.Animation,
                    title = "Animated cover art",
                    subtitle = "Plays the looping video some releases ship instead of a still sleeve",
                    checked = settings.animatedCover,
                    onCheckedChange = AppSettings::setAnimatedCover,
                )
            }
            if (settings.animatedCover) {
                row("Play animated cover over cellular", "canvas", "cellular", divided = false) {
                    SettingsSubRow(
                        title = "Play animated cover over cellular",
                        checked = settings.animatedCoverCellular,
                        onCheckedChange = AppSettings::setAnimatedCoverCellular,
                    )
                }
            }
            row("Artist signatures", "signature", "artist", "logo") {
                SettingsSwitchRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.Draw,
                    title = "Artist signatures",
                    subtitle = "Shows a handwritten signature when Apple Music has no title logo",
                    checked = settings.signatureApiEnabled,
                    onCheckedChange = AppSettings::setSignatureApiEnabled,
                )
            }
            if (settings.signatureApiEnabled) {
                row("Signature API URL", "signature", "api", "url", divided = false) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onRoute(ROUTE_SIGNATURE_API) }
                            .padding(start = ROW_INSET, end = ROW_INSET, top = 4.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            settings.signatureApiUrl.ifBlank { "Not configured — tap to set the API URL" },
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        com.sound.to.haptics.ui.settings.Chevron()
                    }
                }
            }
            row("Hide Lyrics Preview", "lyrics", "hide", "preview", "synced", "translation", "lrclib") {
                val hidden = settings.hideLyricsStrip || !settings.syncedLyrics
                SettingsSwitchRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.VisibilityOff,
                    title = "Hide Lyrics Preview",
                    subtitle = "Hides the lyrics line on the main player screen",
                    checked = hidden,
                    onCheckedChange = { hide ->
                        AppSettings.setHideLyricsStrip(hide)
                        if (!hide && !settings.syncedLyrics) AppSettings.setSyncedLyrics(true)
                    },
                )
            }
            if (settings.syncedLyrics) {
                row("Blur unfocused lyrics", "lyrics", "blur") {
                    SettingsSwitchRow(
                        icon = com.sound.to.haptics.ui.icons.SfIcons.BlurOn,
                        title = "Blur unfocused lyrics",
                        subtitle = "Keeps the spotlight on the current line",
                        checked = settings.lyricsBlur && !settings.reduceDynamicBlur,
                        onCheckedChange = AppSettings::setLyricsBlur,
                        enabled = !settings.reduceDynamicBlur,
                    )
                }
                row("Lyrics sources", "lyrics", "lrclib", "musixmatch", "genius", "kugou") {
                    val order = com.sound.to.haptics.bitchord.data.lyrics.LyricsRepository.priority(settings.lyricsSourceOrder)
                    SettingsRow(
                        icon = com.sound.to.haptics.ui.icons.SfIcons.Language,
                        title = "Lyrics sources",
                        subtitle = order.filter { it.name !in settings.lyricsSourcesOff }
                            .joinToString(", ") { it.label }
                            .ifEmpty { "None. Lyrics will not be fetched." },
                        onClick = { onRoute(ROUTE_LYRICS_SOURCES) },
                    )
                }
                row("Translation language", "lyrics", "translate") {
                    SettingsRow(
                        icon = com.sound.to.haptics.ui.icons.SfIcons.Translate,
                        title = "Translation language",
                        subtitle = if (settings.translationLanguage.isBlank()) "Follows the app language" else translationLanguageName(settings.translationLanguage, Locale.getDefault()),
                        onClick = { onRoute(ROUTE_TRANSLATION) },
                    )
                }
            }
        }

        SettingsCategory.PERFORMANCE -> SearchableSettingsGroup(search, header = main, topSpacing = firstTop) {
            val display = LocalView.current.display
            val rates = remember(display) { display?.supportedRefreshRates().orEmpty() }
            val selectedRate = rates.firstOrNull { it == settings.performanceRefreshRate.roundToInt() } ?: rates.maxOrNull()
            row("High performance mode", "frame rate", "refresh rate", "hz", "battery", "smooth") {
                SettingsSwitchRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.Performance,
                    title = "High performance mode",
                    subtitle = if (settings.highPerformanceMode && selectedRate != null) {
                        "$selectedRate Hz requested. Android may lower it when needed."
                    } else {
                        "Uses full animations and blur, and requests a higher display refresh rate"
                    },
                    checked = settings.highPerformanceMode,
                    onCheckedChange = actions.highPerformance,
                )
            }
            if (settings.highPerformanceMode && rates.isNotEmpty()) {
                row("Refresh rate", "hz", "frame rate") {
                    Column {
                        SettingsRow(icon = com.sound.to.haptics.ui.icons.SfIcons.FrameRate, title = "Refresh rate")
                        AppleSegmented(
                            options = rates.map { "$it Hz" },
                            selectedIndex = rates.indexOf(selectedRate).coerceAtLeast(0),
                            onSelect = { AppSettings.setPerformanceRefreshRate(rates[it].toFloat()) },
                            modifier = Modifier.padding(start = TEXT_INSET, end = ROW_INSET, bottom = 14.dp),
                        )
                    }
                }
            }
        }

        SettingsCategory.STORAGE -> {
            SearchableSettingsGroup(search, header = main, topSpacing = firstTop) {
                row("Song cache limit", "cache", "space", "unlimited") {
                    val stop = cacheStopOf(settings.songCacheLimitMb)
                    val mb = cacheMbOf(stop)
                    SliderRow(
                        icon = com.sound.to.haptics.ui.icons.SfIcons.Storage,
                        title = "Song cache limit",
                        subtitle = when {
                            mb == 0 -> "No limit. Cached audio can keep growing until your storage is full."
                            mb > 2048 -> "Keeps up to ${formatCacheSize(mb)} of downloaded audio on disk. This can take a noticeable share of your free space."
                            else -> "Keeps downloaded audio on disk for instant seeking and replays"
                        },
                        value = formatCacheSize(mb),
                        sliderValue = stop / CACHE_STOPS.toFloat(),
                        onSliderValue = { AppSettings.setSongCacheLimitMb(cacheMbOf((it * CACHE_STOPS).roundToInt())) },
                    )
                }
                row("Clear song cache", "cache", "free space", "haptic") {
                    SettingsRow(icon = com.sound.to.haptics.ui.icons.SfIcons.DeleteSweep, title = "Clear song cache", subtitle = "Frees space used by downloaded audio and its haptics", onClick = actions.clearCache)
                }
                row("Clear image cache", "cache", "artwork", "free space") {
                    SettingsRow(icon = com.sound.to.haptics.ui.icons.SfIcons.DeleteSweep, title = "Clear image cache", subtitle = "Frees space used by album artwork", onClick = actions.clearImages)
                }
                row("Clear offline library", "library", "songs", "delete") {
                    SettingsRow(icon = com.sound.to.haptics.ui.icons.SfIcons.LibraryMusic, title = "Clear offline library", subtitle = "Removes every song converted in the Offline tab", onClick = actions.clearLibrary)
                }
            }
            SearchableSettingsGroup(search, header = header("Confirmations")) {
                row("Ask before clearing cache", "confirm") {
                    SettingsSwitchRow(title = "Ask before clearing cache", checked = settings.confirmBeforeClearingCache, onCheckedChange = AppSettings::setConfirmBeforeClearingCache)
                }
                row("Ask before clearing library", "confirm") {
                    SettingsSwitchRow(title = "Ask before clearing library", checked = settings.confirmBeforeClearingLibrary, onCheckedChange = AppSettings::setConfirmBeforeClearingLibrary)
                }
            }
            SearchableSettingsGroup(search) {
                row("Reset settings", "defaults") { DestructiveRow("Reset Settings", onClick = actions.reset) }
            }
        }

        SettingsCategory.NETWORK -> SearchableSettingsGroup(search, header = main, topSpacing = firstTop) {
            row("Proxy", "proxy", "http", "https", "socks5", "network", "connection") {
                com.sound.to.haptics.ui.settings.ProxySettingsRow()
            }
        }
        SettingsCategory.YOUR_DATA -> SearchableSettingsGroup(search, header = main, topSpacing = firstTop) {
            row("Export data", "backup") {
                SettingsRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.FileUpload,
                    title = "Export data",
                    subtitle = actions.exportStatus ?: "Settings and player preferences, as one JSON file",
                    onClick = actions.export,
                )
            }
            row("Import data", "backup", "restore") {
                SettingsRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.FileDownload,
                    title = "Import data",
                    subtitle = actions.importStatus ?: "Replaces the settings on this device",
                    onClick = actions.import,
                )
            }
        }

        SettingsCategory.MISCELLANEOUS -> SearchableSettingsGroup(search, header = main, topSpacing = firstTop) {
            row("Show Welcome Screen", "welcome", "setup", "onboarding", "calibrate") {
                SettingsRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.AutoAwesome,
                    title = "Show Welcome Screen",
                    subtitle = "Go through the setup again",
                    onClick = { AppSettings.setOnboarded(false) },
                )
            }
            row("Don't repeat songs in current session", "radio", "suggestions") {
                SettingsSwitchRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.History,
                    title = "Don’t repeat songs in current session",
                    subtitle = "AutoPlay won’t suggest a song already played or suggested this session",
                    checked = settings.dontRepeatSuggestions,
                    onCheckedChange = AppSettings::setDontRepeatSuggestions,
                )
            }
            row("Hide volume bar", "volume", "player") {
                SettingsSwitchRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.VolumeOff,
                    title = "Hide volume bar",
                    subtitle = "Removes the volume slider from the main player",
                    checked = settings.hideVolumeBar,
                    onCheckedChange = AppSettings::setHideVolumeBar,
                )
            }
            row("Keep screen on", "screen", "awake", "display", "timeout", "player") {
                SettingsSwitchRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.Brightness,
                    title = "Keep screen on",
                    subtitle = "Keeps the screen awake while a song plays; your device timeout stays unchanged",
                    checked = settings.keepScreenOnWhilePlaying,
                    onCheckedChange = AppSettings::setKeepScreenOnWhilePlaying,
                )
            }
            row("Hide status bar in player", "status bar", "immersive", "fullscreen", "player") {
                SettingsSwitchRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.WebAssetOff,
                    title = "Hide status bar in player",
                    subtitle = "Hides the clock, battery and notification icons while the main player is open",
                    checked = settings.hideStatusBarInPlayer,
                    onCheckedChange = AppSettings::setHideStatusBarInPlayer,
                )
            }
            row("Show queue history", "player", "queue", "history", "previously played") {
                SettingsSwitchRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.History,
                    title = "Show queue history",
                    subtitle = "Show up to 25 previously played songs above Now playing in the queue",
                    checked = settings.showQueueHistory,
                    onCheckedChange = AppSettings::setShowQueueHistory,
                )
            }
            row("Hide Song Status", "player", "playing from", "played by") {
                SettingsSwitchRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.VisibilityOff,
                    title = "Hide Song Status",
                    subtitle = "Hides the “Playing from” text in the main player",
                    checked = settings.hideSongStatus,
                    onCheckedChange = AppSettings::setHideSongStatus,
                )
            }
            row("Best Part button", "best part", "chorus", "skip", "replayed", "highlight") {
                SettingsSwitchRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.MusicNote,
                    title = "Best Part button",
                    subtitle = "A button on the artwork that skips to the part of the song people replay most",
                    checked = settings.showBestPart,
                    onCheckedChange = AppSettings::setShowBestPart,
                )
            }
            row("Show stats for nerds", "debug", "bitrate", "codec") {
                SettingsSwitchRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.BarChart,
                    title = "Show stats for nerds",
                    subtitle = "Codec, bitrate and sample rate on the player",
                    checked = settings.showNerdStats,
                    onCheckedChange = AppSettings::setShowNerdStats,
                )
            }
            row("App icon", "icon", "launcher", "logo") {
                AppIconPicker()
            }
        }

        SettingsCategory.LOCK_SCREEN -> SearchableSettingsGroup(
            search,
            header = main,
            topSpacing = firstTop,
            footer = "The player stands over your phone\u2019s own lock screen rather than replacing it, so your PIN, pattern and fingerprint still guard the phone. Swipe up or press Back to reach it.",
        ) {
            lockScreenRows(settings)
        }
        SettingsCategory.LANGUAGE -> SearchableSettingsGroup(search, header = main, topSpacing = firstTop) {
            row("App language", "locale", "translate") {
                SettingsRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.Language,
                    title = "App language",
                    subtitle = appLanguageName(settings.appLanguage),
                    onClick = { onRoute(ROUTE_APP_LANGUAGE) },
                )
            }
        }
    }
}

@Composable
private fun HapticsContent(
    search: SettingsSearch,
    settings: AppSettingsState,
    firstTop: Dp,
    header: (String) -> String,
    main: String?,
) {
    var syncSheet by remember { mutableStateOf(false) }
    SearchableSettingsGroup(search, header = main, footer = settings.hapticEngine.description, topSpacing = firstTop) {
        HapticEngine.entries.forEach { engine ->
            row(engine.label, "engine", "haptic", if (engine == HapticEngine.TRANSIENT) "transient drums" else "smooth") {
                SettingsRow(
                    icon = if (engine == HapticEngine.TRANSIENT) com.sound.to.haptics.ui.icons.SfIcons.AutoAwesome else com.sound.to.haptics.ui.icons.SfIcons.Waves,
                    title = engine.label,
                    subtitle = engine.description,
                    onClick = { AppSettings.setHapticEngine(engine) },
                    trailing = {
                        if (settings.hapticEngine == engine) {
                            Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = GlassAccentRed, modifier = Modifier.size(20.dp))
                        }
                    },
                )
            }
        }
    }
    SearchableSettingsGroup(search, header = header("Sync"), footer = "Lines up the vibration with what you hear on Bluetooth. Each device keeps its own setting. On the phone itself they always play together.") {
        row("Sync Calibration", "latency", "offset", "delay", "bluetooth") {
            SettingsRow(
                icon = Icons.Rounded.Timer,
                title = "Sync Calibration",
                value = hapticOffsetLabel(settings.hapticOffsetMs),
                onClick = { syncSheet = true },
            )
        }
    }
    if (settings.hapticEngine == HapticEngine.TRANSIENT) {
        val tune = rememberMotorTune()
        SearchableSettingsGroup(search, header = header("Motor"), footer = tune.subtitle) {
            row("Tune to This Phone", "motor", "vibration", "calibrate", "haptics") {
                SettingsRow(icon = Icons.Rounded.Vibration, title = "Tune to This Phone", value = tune.value, onClick = tune.start)
            }
        }
        SearchableSettingsGroup(
            search,
            header = header("Haptics"),
            footer = "Choose what you feel while a song plays. Also in the player's Haptics menu.",
        ) {
            com.sound.to.haptics.settings.HapticsMode.entries.forEach { mode ->
                row(mode.label, "transient", "mode", "vocals", "beats", "full") {
                    SettingsRow(
                        icon = when (mode) {
                            com.sound.to.haptics.settings.HapticsMode.FULL -> Icons.Rounded.GraphicEq
                            com.sound.to.haptics.settings.HapticsMode.VOCALS -> Icons.Rounded.Mic
                            com.sound.to.haptics.settings.HapticsMode.BEATS -> com.sound.to.haptics.ui.icons.SfIcons.MusicNote
                        },
                        title = mode.label,
                        subtitle = mode.description,
                        onClick = { AppSettings.setHapticsMode(mode) },
                        trailing = {
                            if (settings.hapticsMode == mode) {
                                Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = GlassAccentRed, modifier = Modifier.size(20.dp))
                            }
                        },
                    )
                }
            }
        }
        SearchableSettingsGroup(
            search,
            header = header("Strength"),
            footer = "50% is the standard feel. Go left for lighter, right for harder. Very hard beats can make some phones pop.",
        ) {
            if (settings.hapticsMode != com.sound.to.haptics.settings.HapticsMode.VOCALS) row("Beats", "transient", "drums", "strength", "intensity", "hard", "light") {
                SliderRow(com.sound.to.haptics.ui.icons.SfIcons.MusicNote, "Beats", "${(settings.beatsLevel * 100).roundToInt()}%", settings.beatsLevel, AppSettings::setBeatsLevel)
            }
            if (settings.hapticsMode != com.sound.to.haptics.settings.HapticsMode.BEATS) row("Vocals", "transient", "voice", "singing", "strength", "intensity", "hard", "light") {
                SliderRow(Icons.Rounded.Mic, "Vocals", "${(settings.vocalsLevel * 100).roundToInt()}%", settings.vocalsLevel, AppSettings::setVocalsLevel)
            }
        }
    }
    SyncCalibrationSheet(syncSheet, onDismiss = { syncSheet = false })
}

private const val ROUTE_ACCOUNT = "account"
private const val ROUTE_CHANNELS = "channels"
private const val ROUTE_LISTENBRAINZ = "listenbrainz"
private const val ROUTE_DOWNLOAD_QUALITY = "download_quality"
private const val ROUTE_QUALITY_WIFI = "quality_wifi"
private const val ROUTE_QUALITY_MOBILE = "quality_mobile"
private const val ROUTE_LYRICS_SOURCES = "lyrics_sources"
private const val ROUTE_TRANSLATION = "translation_language"
private const val ROUTE_APP_LANGUAGE = "app_language"
private const val ROUTE_SIGNATURE_API = "signature_api"
private const val ROUTE_FONT = "font"
private const val ROUTE_AUTOMIX_PERFORMANCE = "automix_performance"
private const val ROUTE_CUSTOMIZE_HOME = "customize_home"
private const val ROUTE_EQUALIZER = "equalizer"

@Composable
private fun AccountPage(
    account: SettingsAccount,
    settings: AppSettingsState,
    channelName: String?,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onOpen: (String) -> Unit,
) {
    SettingsGroup(
        topSpacing = 0.dp,
        footer = if (account.signedIn) "A Google account can have Personal and Brand profiles. Each has its own library, likes and history." else null,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable { if (account.signedIn) onOpen(ROUTE_CHANNELS) else onSignIn() }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(58.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
                Icon(com.sound.to.haptics.ui.icons.SfIcons.Person, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(36.dp))
                if (account.signedIn && account.avatarUrl != null) {
                    AsyncImage(model = account.avatarUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize().clip(CircleShape))
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (account.signedIn) account.name ?: "YouTube Music" else "Sign in",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    if (account.signedIn) (account.email ?: account.name)?.let { if (it.startsWith("@") || it.contains('@')) it else "@$it" }.orEmpty()
                    else "Load your library, likes and playlists",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (account.signedIn) {
            RowDivider()
            SettingsRow(
                icon = com.sound.to.haptics.ui.icons.SfIcons.SwitchAccount,
                title = "Listen as",
                subtitle = channelName ?: account.name ?: "Your default YouTube profile",
                onClick = { onOpen(ROUTE_CHANNELS) },
            )
            RowDivider()
            DestructiveRow("Sign out", onClick = onSignOut)
        }
    }
    val connected = settings.listenBrainzEnabled && settings.listenBrainzToken.isNotBlank()
    SettingsGroup(header = "Scrobbling", footer = "Scrobble your listens to ListenBrainz.") {
        SettingsRow(
            icon = com.sound.to.haptics.ui.icons.SfIcons.Cloud,
            title = "ListenBrainz",
            subtitle = if (connected) "Connected" else "Enter a token to enable",
            onClick = { onOpen(ROUTE_LISTENBRAINZ) },
            trailing = {
                com.sound.to.haptics.ui.apple.AppleSwitch(
                    checked = connected,
                    onCheckedChange = { on ->
                        if (on && settings.listenBrainzToken.isBlank()) onOpen(ROUTE_LISTENBRAINZ) else AppSettings.setListenBrainzEnabled(on)
                    },
                )
            },
        )
        if (connected) {
            RowDivider()
            SettingsSwitchRow(
                title = "Scrobble primary artist only",
                subtitle = "Sends just the main artist, without featured artists",
                checked = settings.scrobblePrimaryArtist,
                onCheckedChange = AppSettings::setScrobblePrimaryArtist,
            )
        }
    }
    if (connected) {
        SettingsGroup(header = "Scrobble timing") {
            SliderRow(
                icon = com.sound.to.haptics.ui.icons.SfIcons.Clock,
                title = "Minimum song duration",
                subtitle = "Shorter songs are never scrobbled",
                value = "${settings.scrobbleMinSeconds} s",
                sliderValue = (settings.scrobbleMinSeconds - 10) / 110f,
                onSliderValue = { AppSettings.setScrobbleMinSeconds((10 + it * 110).roundToInt()) },
            )
            RowDivider()
            SliderRow(
                icon = com.sound.to.haptics.ui.icons.SfIcons.Tune,
                title = "Scrobble delay",
                subtitle = "How much of a song to hear before it counts",
                value = "${settings.scrobbleDelayPercent}%",
                sliderValue = (settings.scrobbleDelayPercent - 10) / 90f,
                onSliderValue = { AppSettings.setScrobbleDelayPercent((10 + it * 90).roundToInt()) },
            )
            RowDivider()
            SliderRow(
                icon = com.sound.to.haptics.ui.icons.SfIcons.Clock,
                title = "Maximum delay",
                subtitle = "A long song counts after this, whatever the percentage",
                value = "${settings.scrobbleMaxDelaySeconds / 60}:${"%02d".format(java.util.Locale.ROOT, settings.scrobbleMaxDelaySeconds % 60)}",
                sliderValue = (settings.scrobbleMaxDelaySeconds - 30) / 570f,
                onSliderValue = { AppSettings.setScrobbleMaxDelaySeconds(((30 + it * 570) / 10f).roundToInt() * 10) },
            )
        }
    }
}

@Composable
private fun ChannelsPage(channelName: String?, onLoadChannels: suspend () -> List<com.sound.to.haptics.bitchord.data.model.AccountChannel>, onPick: (com.sound.to.haptics.bitchord.data.model.AccountChannel) -> Unit) {
    var channels by remember { mutableStateOf<List<com.sound.to.haptics.bitchord.data.model.AccountChannel>?>(null) }
    LaunchedEffect(Unit) { channels = onLoadChannels() }
    val list = channels
    SettingsGroup(topSpacing = 0.dp, footer = "Your library, likes and history follow the profile you listen as.") {
        when {
            list == null -> Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                com.sound.to.haptics.ui.apple.AppleSpinner(color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
            }
            list.isEmpty() -> Text(
                "Couldn't load your profiles. Check your connection and try again.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
            )
            else -> list.forEachIndexed { i, channel ->
                if (i > 0) RowDivider()
                SettingsRow(
                    title = channel.name,
                    subtitle = channel.subtitle.takeIf { it.isNotBlank() },
                    iconContent = {
                        Box(Modifier.size(ICON_SIZE + 10.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)) {
                            AsyncImage(model = channel.thumbnailUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
                        }
                    },
                    onClick = { onPick(channel) },
                    trailing = if (channel.name == channelName) {
                        { Icon(Icons.Rounded.Check, contentDescription = "Current", tint = GlassAccentRed, modifier = Modifier.size(20.dp)) }
                    } else {
                        null
                    },
                )
            }
        }
    }
}

@Composable
private fun ListenBrainzPage(settings: AppSettingsState, onDone: () -> Unit) {
    var token by remember { mutableStateOf(settings.listenBrainzToken) }
    var user by remember { mutableStateOf<String?>(null) }
    var checking by remember { mutableStateOf(false) }
    LaunchedEffect(token) {
        user = null
        if (token.isBlank()) return@LaunchedEffect
        kotlinx.coroutines.delay(500)
        checking = true
        user = com.sound.to.haptics.bitchord.data.ListenBrainz.userFor(token)
        checking = false
    }
    SettingsGroup(topSpacing = 0.dp, footer = "Paste the user token from listenbrainz.org/settings. It's checked before it's saved.") {
        Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 15.dp)) {
            if (token.isEmpty()) Text("User token", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            androidx.compose.foundation.text.BasicTextField(
                value = token,
                onValueChange = { token = it.trim() },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onBackground),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(GlassAccentRed),
                visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        RowDivider()
        SettingsRow(
            icon = com.sound.to.haptics.ui.icons.SfIcons.Cloud,
            title = when {
                checking -> "Checking…"
                user != null -> "Signed in as $user"
                token.isBlank() -> "No token yet"
                else -> "That token wasn't accepted"
            },
        )
    }
    SettingsGroup {
        SettingsRow(
            title = "Save and turn on",
            titleColor = GlassAccentRed,
            enabled = user != null,
            onClick = {
                AppSettings.setListenBrainzToken(token)
                AppSettings.setListenBrainzEnabled(true)
                onDone()
            },
        )
        if (settings.listenBrainzToken.isNotBlank()) {
            RowDivider()
            DestructiveRow("Disconnect", onClick = {
                AppSettings.setListenBrainzEnabled(false)
                AppSettings.setListenBrainzToken("")
                onDone()
            })
        }
    }
}


@Composable
private fun SubPage(route: String, settings: AppSettingsState, onDone: () -> Unit) {
    when (route) {
        ROUTE_QUALITY_WIFI, ROUTE_QUALITY_MOBILE -> {
            val wifi = route == ROUTE_QUALITY_WIFI
            ChoiceGroup(
                options = AudioQuality.entries.reversed(),
                selected = if (wifi) settings.audioQualityWifi else settings.audioQualityMobile,
                label = { it.label },
                detail = { it.detail },
                footer = "The most a song downloads at on ${if (wifi) "Wi-Fi" else "mobile data"}. Its haptic track is built from it, so lower quality is quicker to prepare.",
                topSpacing = 0.dp,
            ) { quality ->
                if (wifi) AppSettings.setAudioQualityWifi(quality) else AppSettings.setAudioQualityMobile(quality)
                onDone()
            }
        }
        ROUTE_DOWNLOAD_QUALITY -> ChoiceGroup(
            options = DownloadTier.entries,
            selected = DownloadTier.of(settings.downloadQuality),
            label = { it?.label.orEmpty() },
            detail = { "${it?.detail} · ${it?.perTrack} per track" },
            footer = "For files kept on this device",
            topSpacing = 0.dp,
        ) { tier ->
            if (tier != null) AppSettings.setDownloadQuality(tier.quality.ordinal)
            onDone()
        }
        ROUTE_AUTOMIX_PERFORMANCE -> ChoiceGroup(
            options = com.sound.to.haptics.settings.AutomixPerformance.entries,
            selected = settings.automixPerformance,
            label = { it.label },
            detail = { it.detail },
            footer = "Higher performance analyses tracks faster, but can use more battery and make the phone warmer.",
            topSpacing = 0.dp,
        ) { mode ->
            AppSettings.setAutomixPerformance(mode)
            onDone()
        }
        ROUTE_FONT -> ChoiceGroup(
            options = listOf(false, true),
            selected = settings.appFontLegacy,
            label = { if (it) "Legacy" else "Default" },
            detail = { if (it) "Inter · Original heavy weights" else "Inter · Apple Music weights" },
            footer = "Legacy brings back the heavier, tighter type the app used before it was matched to Apple Music.",
            topSpacing = 0.dp,
        ) { legacy ->
            AppSettings.setAppFontLegacy(legacy)
            onDone()
        }
        ROUTE_LYRICS_SOURCES -> SettingsGroup(
            footer = "Lyrics are looked up in this order. The first source with timed lyrics wins; if it has none, the next one is tried until one is found. Use the arrows to change the priority.",
            topSpacing = 0.dp,
        ) {
            val order = com.sound.to.haptics.bitchord.data.lyrics.LyricsRepository.priority(settings.lyricsSourceOrder)
            fun move(from: Int, to: Int) {
                val next = order.toMutableList().apply { add(to, removeAt(from)) }
                AppSettings.setLyricsSourceOrder(next.map { it.name })
            }
            order.forEachIndexed { index, source ->
                if (index > 0) RowDivider()
                val on = source.name !in settings.lyricsSourcesOff
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        SettingsSwitchRow(
                            title = "${index + 1}. ${source.label}",
                            subtitle = source.detail,
                            checked = on,
                            onCheckedChange = { enable ->
                                AppSettings.setLyricsSourcesOff(if (enable) settings.lyricsSourcesOff - source.name else settings.lyricsSourcesOff + source.name)
                            },
                        )
                    }
                    Column(Modifier.padding(end = 8.dp)) {
                        androidx.compose.material3.IconButton(onClick = { move(index, index - 1) }, enabled = index > 0, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Move ${source.label} up")
                        }
                        androidx.compose.material3.IconButton(onClick = { move(index, index + 1) }, enabled = index < order.lastIndex, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Move ${source.label} down")
                        }
                    }
                }
            }
        }
        ROUTE_APP_LANGUAGE -> {
            val locale = Locale.getDefault()
            val options = remember(locale) {
                listOf("") + TRANSLATION_LANGUAGES.map { it.code }.sortedBy { translationLanguageName(it, locale) }
            }
            ChoiceGroup(
                options = options,
                selected = settings.appLanguage,
                label = { appLanguageName(it) },
                footer = "YouTube Music results, charts and titles use this language and region.",
                topSpacing = 0.dp,
            ) { code ->
                AppSettings.setAppLanguage(code)
                onDone()
            }
        }
        ROUTE_TRANSLATION -> {
            val locale = Locale.getDefault()
            val options = remember(locale) {
                listOf("") + TRANSLATION_LANGUAGES.map { it.code }.sortedBy { translationLanguageName(it, locale) }
            }
            ChoiceGroup(
                options = options,
                selected = settings.translationLanguage,
                label = { if (it.isBlank()) "Follow app language" else translationLanguageName(it, locale) },
                footer = "The language the translate button turns lyrics into.",
                topSpacing = 0.dp,
            ) { code ->
                AppSettings.setTranslationLanguage(code)
                onDone()
            }
        }
    }
}

@Composable
private fun BackCircle(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(0.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Box(Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text("Search settings", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onBackground),
                cursorBrush = SolidColor(GlassAccentRed),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (query.isNotEmpty()) {
            Icon(
                Icons.Rounded.Cancel,
                contentDescription = "Clear search",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp).clip(CircleShape).clickable { onQueryChange("") },
            )
        }
    }
}

private fun appLanguageName(code: String): String =
    if (code.isBlank()) "System default" else translationLanguageName(code, Locale.getDefault())

@Composable
private fun AppIconPicker() {
    val context = LocalContext.current
    var selected by remember { mutableStateOf(AppIcon.current(context)) }
    Column {
        SettingsRow(icon = com.sound.to.haptics.ui.icons.SfIcons.Apps, title = "App icon")
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AppIcon.entries.forEach { option ->
                val chosen = option == selected
                Column(
                    Modifier
                        .width(76.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            selected = option
                            AppIcon.apply(context, option)
                        }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    androidx.compose.ui.viewinterop.AndroidView(
                        factory = { ctx -> android.widget.ImageView(ctx).apply { setImageResource(option.iconRes) } },
                        modifier = Modifier
                            .size(60.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .then(if (chosen) Modifier.border(2.dp, GlassAccentRed, RoundedCornerShape(16.dp)) else Modifier),
                    )
                    Text(
                        option.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (chosen) GlassAccentRed else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (chosen) FontWeight.SemiBold else FontWeight.Normal,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SignatureApiPage(settings: AppSettingsState, onDone: () -> Unit) {
    var url by remember { mutableStateOf(settings.signatureApiUrl) }
    var healthy by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(url) {
        healthy = null
        if (!com.sound.to.haptics.bitchord.data.ArtistSignatureRepository.isValidBaseUrl(url)) return@LaunchedEffect
        kotlinx.coroutines.delay(500)
        healthy = com.sound.to.haptics.bitchord.data.ArtistSignatureRepository.checkHealth(url)
    }
    SettingsGroup(topSpacing = 0.dp, footer = "The base URL of an artist-signature server. It's checked with /v1/health before it's saved.") {
        Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 15.dp)) {
            if (url.isEmpty()) Text("https://", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            androidx.compose.foundation.text.BasicTextField(
                value = url,
                onValueChange = { url = it.trim() },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onBackground),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(GlassAccentRed),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Uri),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        RowDivider()
        SettingsRow(
            icon = com.sound.to.haptics.ui.icons.SfIcons.Cloud,
            title = when {
                url.isBlank() -> "No URL yet"
                !com.sound.to.haptics.bitchord.data.ArtistSignatureRepository.isValidBaseUrl(url) -> "The URL must start with http:// or https://"
                healthy == null -> "Checking…"
                healthy == true -> "Server is reachable"
                else -> "The server didn't answer"
            },
        )
    }
    SettingsGroup {
        SettingsRow(
            title = "Save",
            titleColor = GlassAccentRed,
            enabled = healthy == true,
            onClick = {
                AppSettings.setSignatureApiUrl(com.sound.to.haptics.bitchord.data.ArtistSignatureRepository.normalizeBaseUrl(url))
                com.sound.to.haptics.bitchord.data.ArtistSignatureRepository.clear()
                onDone()
            },
        )
        if (settings.signatureApiUrl.isNotBlank()) {
            RowDivider()
            DestructiveRow("Remove", onClick = {
                AppSettings.setSignatureApiUrl("")
                com.sound.to.haptics.bitchord.data.ArtistSignatureRepository.clear()
                onDone()
            })
        }
    }
}
