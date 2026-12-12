package com.sound.to.haptics.ui

import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Link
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
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Computer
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
    PERFORMANCE("Performance", com.sound.to.haptics.ui.icons.SfIcons.Performance),
    STORAGE("Storage", com.sound.to.haptics.ui.icons.SfIcons.Storage),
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
        highPerformance = { on -> if (on) dialog = SettingsDialog.HighPerformance else AppSettings.setHighPerformanceMode(false) },
        export = { exportPicker.launch(SettingsBackup.suggestedName()) },
        import = { dialog = SettingsDialog.Import },
        exportStatus = exportStatus,
        importStatus = importStatus,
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
                        ROUTE_CACHE_LIMIT -> "Song cache limit"
                        ROUTE_QUALITY_WIFI -> "On Wi-Fi"
                        ROUTE_QUALITY_MOBILE -> "On mobile data"
                        ROUTE_LYRICS_SOURCES -> "Lyrics sources"
                        ROUTE_TRANSLATION -> "Translation language"
                        ROUTE_APP_LANGUAGE -> "App language"
                        ROUTE_SIGNATURE_API -> "Signature API URL"
                        ROUTE_FONT -> "Font"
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
            message = "All cached songs and their haptic tracks will be deleted. They're downloaded and rebuilt the next time you play them.",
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
        SettingsDialog.HighPerformance -> AppleAlert(
            title = "Enable high performance mode?",
            message = "Higher refresh rates use more battery, CPU and GPU, and may warm your device. Android can still limit the refresh rate when the device is hot or low on power.",
            confirmLabel = "Enable",
            onConfirm = { AppSettings.setHighPerformanceMode(true); dialog = null },
            onDismiss = { dialog = null },
        )
        SettingsDialog.Import -> AppleAlert(
            title = "Import a backup?",
            message = "This replaces this device's settings with the contents of the file. Export the current data first if you want to keep it.",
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
        RowDivider()
        SettingsRow(
            icon = com.sound.to.haptics.ui.icons.SfIcons.Extension,
            title = "Sources",
            value = com.sound.to.haptics.ui.settings.sourcesSummary(),
            onClick = { onRoute(com.sound.to.haptics.ui.settings.ROUTE_SOURCES) },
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
    when (category) {
        SettingsCategory.HAPTICS -> HapticsContent(search, settings, firstTop, ::header, main)

        SettingsCategory.DOWNLOADS -> SearchableSettingsGroup(search, header = main, topSpacing = firstTop) {
            row("Download over Wi-Fi only", "wi-fi", "cellular", "mobile data") {
                val ctx = LocalContext.current
                val metered = remember {
                    (ctx.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager)?.isActiveNetworkMetered ?: false
                }
                SettingsSwitchRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.Wifi,
                    title = "Download over Wi-Fi only",
                    subtitle = if (settings.wifiOnlyDownloads && metered) "Blocking: you're on mobile data" else "New songs are only downloaded and turned into haptics on Wi-Fi",
                    checked = settings.wifiOnlyDownloads,
                    onCheckedChange = AppSettings::setWifiOnlyDownloads,
                )
            }
            row("Download quality", "quality", "bitrate", "kbps") {
                SettingsRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.Download,
                    title = "Download quality",
                    value = AudioQuality.entries.getOrNull(settings.downloadQuality)?.label ?: "Same as streaming",
                    onClick = { onRoute(ROUTE_DOWNLOAD_QUALITY) },
                )
            }
            row("Download liked songs", "liked", "offline", "automatic") {
                SettingsSwitchRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.Heart,
                    title = "Download liked songs",
                    subtitle = "Downloads your Liked Music and builds its haptics in the background, so they play instantly",
                    checked = settings.downloadLikedSongs,
                    onCheckedChange = AppSettings::setDownloadLikedSongs,
                )
            }
            row("Export compatible downloads", "music folder", "export") {
                SettingsSwitchRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.FileDownload,
                    title = "Export compatible downloads",
                    subtitle = if (settings.exportDownloads) "Music/Sound To Haptics" else "Saves each prepared song, haptics included, where other players can find it",
                    checked = settings.exportDownloads,
                    onCheckedChange = AppSettings::setExportDownloads,
                )
            }
        }

        SettingsCategory.PLAYBACK -> SearchableSettingsGroup(search, header = main, topSpacing = firstTop) {
            row("Equalizer", "eq", "bass", "treble") {
                val context = LocalContext.current
                val available = remember { hasSystemEqualizer(context) }
                SettingsRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.Tune,
                    title = "Equalizer",
                    subtitle = if (available) "Tone and bands, from your phone's sound settings" else "No system equalizer on this device",
                    enabled = available,
                    onClick = actions.equalizer,
                )
            }
            row("Loudness normalization", "volume", "level", "replaygain") {
                SettingsSwitchRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.GraphicEq,
                    title = "Loudness normalization",
                    subtitle = "Levels every track to the same loudness",
                    checked = settings.loudnessNormalization,
                    onCheckedChange = AppSettings::setLoudnessNormalization,
                )
            }
            row("Disable on Phone Speaker", "loudness", "speaker", "haptics") {
                SettingsSwitchRow(
                    title = "Disable on Phone Speaker",
                    subtitle = "Keeps the haptic motor's strength untouched while music plays on the phone",
                    checked = settings.loudnessOffOnSpeaker,
                    enabled = settings.loudnessNormalization,
                    onCheckedChange = AppSettings::setLoudnessOffOnSpeaker,
                )
            }
            row("Crossfade", "fade", "transition", "blend") {
                SliderRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.Tune,
                    title = "Crossfade",
                    subtitle = "Fades each song in and out",
                    value = if (settings.crossfadeSeconds == 0) "Off" else "${settings.crossfadeSeconds} s",
                    sliderValue = settings.crossfadeSeconds / 12f,
                    onSliderValue = { AppSettings.setCrossfadeSeconds((it * 12).roundToInt()) },
                )
            }
            row("Skip silence", "gaps", "silence", "trim") {
                SettingsSwitchRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.Tune,
                    title = "Skip silence",
                    subtitle = "Trim gaps longer than a second",
                    checked = settings.skipSilence,
                    onCheckedChange = AppSettings::setSkipSilence,
                )
            }
            row("Fade out before pausing", "sleep timer", "fade") {
                SettingsSwitchRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.SleepTimer,
                    title = "Fade out before pausing",
                    subtitle = "Gradually lowers volume over the last 30 seconds of a sleep timer",
                    checked = settings.sleepFadeOut,
                    onCheckedChange = AppSettings::setSleepFadeOut,
                )
            }
            row("Spatial audio", "virtualizer", "surround", "immersive") {
                SettingsSwitchRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.SurroundSound,
                    title = "Spatial audio",
                    subtitle = "Widens stereo tracks for a more immersive feel",
                    checked = settings.spatialAudio,
                    onCheckedChange = AppSettings::setSpatialAudio,
                )
            }
            row("Keep screen on while playing", "screen", "awake") {
                SettingsSwitchRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.Brightness,
                    title = "Keep screen on",
                    subtitle = "Stops the screen sleeping while a song plays",
                    checked = settings.keepScreenOnWhilePlaying,
                    onCheckedChange = AppSettings::setKeepScreenOnWhilePlaying,
                )
            }
        }

        SettingsCategory.CONTENT_PREFERENCES -> SearchableSettingsGroup(search, header = main, topSpacing = firstTop) {
            row("Hide Recents", "recents", "recent", "history", "feed", "home") {
                SettingsSwitchRow(title = "Hide Recents", checked = settings.hideRecents, onCheckedChange = AppSettings::setHideRecents)
            }
            row("Hide videos from Home", "video", "music video", "feed", "home") {
                SettingsSwitchRow(
                    title = "Hide videos from Home",
                    subtitle = "Shelves of only videos go too. Search, artists and playlists still show them",
                    checked = settings.hideHomeVideos,
                    onCheckedChange = AppSettings::setHideHomeVideos,
                )
            }
            row("Hide Top Picks for You", "top picks", "recommendations", "feed", "home") {
                SettingsSwitchRow(title = "Hide Top Picks for You", checked = settings.hideTopPicks, onCheckedChange = AppSettings::setHideTopPicks)
            }
            row("Hide Find Your Mood", "mood", "moods", "find your mood", "feed", "home") {
                SettingsSwitchRow(title = "Hide Find Your Mood", checked = settings.hideHomeMoods, onCheckedChange = AppSettings::setHideHomeMoods)
            }
        }

        SettingsCategory.APPEARANCE -> SearchableSettingsGroup(search, header = main, topSpacing = firstTop) {
            row("Theme", "dark mode", "light mode", "system") {
                SettingsRow(icon = com.sound.to.haptics.ui.icons.SfIcons.Gradient, title = "Theme")
            }
            row("Theme", "dark mode", "light mode", "system", divided = false) {
                AppleSegmented(
                    options = ThemeMode.entries.map { it.label },
                    selectedIndex = settings.themeMode.ordinal,
                    onSelect = { AppSettings.setThemeMode(ThemeMode.entries[it]) },
                    modifier = Modifier.padding(start = TEXT_INSET, end = ROW_INSET, bottom = 14.dp),
                )
            }
            row("Font", "typeface", "legacy") {
                SettingsRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.Font,
                    title = "Font",
                    value = if (settings.appFontLegacy) "Legacy" else "Default",
                    onClick = { onRoute(ROUTE_FONT) },
                )
            }
            row("Reduce animation", "motion") {
                SettingsSwitchRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.MotionPhotosOff,
                    title = "Reduce animation",
                    subtitle = "Shorter, calmer animations across the app",
                    checked = settings.reduceMotion,
                    onCheckedChange = AppSettings::setReduceMotion,
                )
            }
            row("Reduce dynamic blur", "blur", "performance") {
                SettingsSwitchRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.BlurOn,
                    title = "Reduce dynamic blur",
                    subtitle = "Swaps frosted glass for solid fills across the app",
                    checked = settings.reduceDynamicBlur,
                    onCheckedChange = AppSettings::setReduceDynamicBlur,
                )
            }
            row("Disable blend effects", "blend", "blending", "colour", "color", "tint", "player", "menu") {
                SettingsSwitchRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.Appearance,
                    title = "Disable blend effects",
                    subtitle = "Shows player icons and text in plain colours instead of letting the artwork show through them",
                    checked = settings.disableBlendEffects,
                    onCheckedChange = AppSettings::setDisableBlendEffects,
                )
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
            row("Liquid Glass", "glass", "blur", "standard") {
                val supported = isLiquidGlassSupported()
                SettingsSwitchRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.AutoAwesome,
                    title = "Liquid Glass",
                    subtitle = if (supported) "Real refracting glass on the floating nav bar, buttons and popups. Android 12+ only, uses a heck ton of resources." else "Requires Android 12 or newer",
                    checked = settings.themeStyle == ThemeStyle.LIQUID_GLASS,
                    onCheckedChange = { AppSettings.setThemeStyle(if (it) ThemeStyle.LIQUID_GLASS else ThemeStyle.STANDARD) },
                    enabled = supported,
                )
            }
            if (settings.themeStyle == ThemeStyle.LIQUID_GLASS) {
                row("Better Performance for Glass", "glass", "performance", "refraction", "frosted", "lag", divided = false) {
                    SettingsSubRow(
                        title = "Better Performance for Glass",
                        subtitle = "Frosts the glass instead of refracting it",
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
            row("Player theme", "background", "player", "gradient", "simple", "blur") {
                SettingsRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.Gradient,
                    title = "Player theme",
                    subtitle = when (settings.playerTheme) {
                        PlayerTheme.ARTWORK -> "The cover's own colours carry on below it"
                        PlayerTheme.SIMPLE -> "Plain black behind the whole player"
                    },
                )
            }
            row("Player theme", "background", "player", "gradient", "simple", "blur", divided = false) {
                AppleSegmented(
                    options = listOf("Default", "Simple"),
                    selectedIndex = settings.playerTheme.ordinal,
                    onSelect = { AppSettings.setPlayerTheme(PlayerTheme.entries[it]) },
                    modifier = Modifier.padding(start = TEXT_INSET, end = ROW_INSET, bottom = 14.dp),
                )
            }
            row("Show total duration", "time", "remaining", "length") {
                SettingsSwitchRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.Clock,
                    title = "Show total duration",
                    subtitle = "Shows the song's full length instead of the time remaining",
                    checked = settings.showTotalDuration,
                    onCheckedChange = AppSettings::setShowTotalDuration,
                )
            }
            row("Animated cover art", "canvas", "video", "motion") {
                SettingsSwitchRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.Video,
                    title = "Animated cover art",
                    subtitle = "Plays the looping video some releases ship instead of a still sleeve",
                    checked = settings.animatedCover,
                    onCheckedChange = AppSettings::setAnimatedCover,
                )
            }
            row("Play animated cover over cellular", "canvas", "mobile data") {
                SettingsSwitchRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.SignalCellularAlt,
                    title = "Play animated cover over cellular",
                    subtitle = "Off, animated covers only load on Wi-Fi",
                    checked = settings.animatedCoverCellular,
                    enabled = settings.animatedCover,
                    onCheckedChange = AppSettings::setAnimatedCoverCellular,
                )
            }
            row("Artist signatures", "signature", "artist", "logo") {
                SettingsSwitchRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.Draw,
                    title = "Artist signatures",
                    subtitle = "Shows the artist's handwritten signature on their page when there's no logo",
                    checked = settings.signatureApiEnabled,
                    onCheckedChange = AppSettings::setSignatureApiEnabled,
                )
            }
            if (settings.signatureApiEnabled) {
                row("Signature API URL", "signature", "api", "url") {
                    SettingsRow(
                        icon = com.sound.to.haptics.ui.icons.SfIcons.Dns,
                        title = "Signature API URL",
                        subtitle = settings.signatureApiUrl.ifBlank { "Not configured, tap to set the API URL" },
                        onClick = { onRoute(ROUTE_SIGNATURE_API) },
                    )
                }
            }
            row("Hide lyrics", "lyrics line", "player") {
                SettingsSwitchRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.VisibilityOff,
                    title = "Hide lyrics",
                    subtitle = "Hides the lyrics line on the main player screen",
                    checked = settings.hideLyricsStrip,
                    onCheckedChange = AppSettings::setHideLyricsStrip,
                )
            }
            row("Synced lyrics", "lyrics", "translation", "lrclib", "musixmatch") {
                SettingsSwitchRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.Notes,
                    title = "Synced lyrics",
                    subtitle = "Lights up the words on the player as they're sung",
                    checked = settings.syncedLyrics,
                    onCheckedChange = AppSettings::setSyncedLyrics,
                )
            }
            if (settings.syncedLyrics) {
                row("Blur unfocused lyrics", "lyrics", "blur", divided = false) {
                    SettingsSubRow(
                        title = "Blur unfocused lyrics",
                        subtitle = "Keeps the spotlight on the current line",
                        checked = settings.lyricsBlur && !settings.reduceDynamicBlur,
                        onCheckedChange = AppSettings::setLyricsBlur,
                        enabled = !settings.reduceDynamicBlur,
                    )
                }
                row("Lyrics sources", "lyrics", "lrclib", "musixmatch", "genius", "kugou") {
                    val on = LyricsSource.offered.filter { it.name !in settings.lyricsSourcesOff }
                    SettingsRow(
                        icon = com.sound.to.haptics.ui.icons.SfIcons.Language,
                        title = "Lyrics sources",
                        subtitle = when {
                            on.isEmpty() -> "None. Lyrics will not be fetched."
                            on.size == LyricsSource.offered.size -> "All ${on.size} sources"
                            else -> on.joinToString(", ") { it.label }
                        },
                        onClick = { onRoute(ROUTE_LYRICS_SOURCES) },
                    )
                }
            }
        }

        SettingsCategory.PERFORMANCE -> SearchableSettingsGroup(search, header = main, topSpacing = firstTop) {
            row("High performance mode", "frame rate", "refresh rate", "hz", "battery", "smooth") {
                SettingsSwitchRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.Performance,
                    title = "High performance mode",
                    subtitle = if (settings.highPerformanceMode) {
                        "${settings.performanceRefreshRate.roundToInt().takeIf { it > 0 } ?: "Highest"}${if (settings.performanceRefreshRate > 0f) " Hz" else " refresh rate"} requested. Android may lower it when needed."
                    } else {
                        "Uses full animations and blur, and requests a higher display refresh rate"
                    },
                    checked = settings.highPerformanceMode,
                    onCheckedChange = actions.highPerformance,
                )
            }
            if (settings.highPerformanceMode) {
                row("Refresh rate", "hz", "frame rate", divided = false) {
                    val display = LocalView.current.display
                    val rates = remember(display) { display?.supportedRefreshRates().orEmpty() }
                    if (rates.size > 1) {
                        val selected = rates.indexOf(settings.performanceRefreshRate.roundToInt()).takeIf { it >= 0 } ?: rates.lastIndex
                        AppleSegmented(
                            options = rates.map { "$it Hz" },
                            selectedIndex = selected,
                            onSelect = { AppSettings.setPerformanceRefreshRate(rates[it].toFloat()) },
                            modifier = Modifier.padding(start = TEXT_INSET, end = ROW_INSET, bottom = 14.dp),
                        )
                    } else {
                        Text(
                            "This display runs at one refresh rate.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = TEXT_INSET, end = ROW_INSET, bottom = 14.dp),
                        )
                    }
                }
            }
        }

        SettingsCategory.STORAGE -> {
            SearchableSettingsGroup(search, header = main, topSpacing = firstTop) {
                row("Song cache limit", "cache", "storage", "size") {
                    SettingsRow(
                        icon = com.sound.to.haptics.ui.icons.SfIcons.Cached,
                        title = "Song cache limit",
                        value = cacheLimitLabel(settings.songCacheLimitMb),
                        onClick = { onRoute(ROUTE_CACHE_LIMIT) },
                    )
                }
                row("Clear song cache", "cache", "free space", "haptic") {
                    SettingsRow(icon = com.sound.to.haptics.ui.icons.SfIcons.Storage, title = "Clear song cache", subtitle = "Frees space used by downloaded songs and their haptics", onClick = actions.clearCache)
                }
                row("Clear image cache", "cache", "artwork", "free space") {
                    SettingsRow(icon = com.sound.to.haptics.ui.icons.SfIcons.Fullscreen, title = "Clear image cache", subtitle = "Frees space used by album artwork", onClick = actions.clearImages)
                }
                row("Clear offline library", "library", "songs", "delete") {
                    SettingsRow(icon = com.sound.to.haptics.ui.icons.SfIcons.GraphicEq, title = "Clear offline library", subtitle = "Removes every song converted in the Offline tab", onClick = actions.clearLibrary)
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
            row("Don't repeat songs in current session", "radio", "suggestions", "autoplay") {
                SettingsSwitchRow(
                    title = "Don’t repeat songs in current session",
                    subtitle = "AutoPlay won’t suggest a song already played or suggested this session",
                    checked = settings.dontRepeatSuggestions,
                    onCheckedChange = AppSettings::setDontRepeatSuggestions,
                )
            }
            row("Hide volume bar", "volume", "player") {
                SettingsSwitchRow(
                    title = "Hide volume bar",
                    subtitle = "Removes the volume slider from the main player",
                    checked = settings.hideVolumeBar,
                    onCheckedChange = AppSettings::setHideVolumeBar,
                )
            }
            row("Hide status bar in player", "status bar", "immersive", "fullscreen", "player") {
                SettingsSwitchRow(
                    title = "Hide status bar in player",
                    subtitle = "Hides the clock, battery and notification icons while the main player is open",
                    checked = settings.hideStatusBarInPlayer,
                    onCheckedChange = AppSettings::setHideStatusBarInPlayer,
                )
            }
            row("Show queue history", "player", "queue", "history", "previously played") {
                SettingsSwitchRow(
                    title = "Show queue history",
                    subtitle = "Show up to 25 previously played songs above Now playing in the queue",
                    checked = settings.showQueueHistory,
                    onCheckedChange = AppSettings::setShowQueueHistory,
                )
            }
            row("Hide Song Status", "player", "playing from") {
                SettingsSwitchRow(
                    title = "Hide Song Status",
                    subtitle = "Hides the “Playing from” text in the main player",
                    checked = settings.hideSongStatus,
                    onCheckedChange = AppSettings::setHideSongStatus,
                )
            }
            row("Best Part button", "best part", "replay", "chorus") {
                SettingsSwitchRow(
                    title = "Best Part button",
                    subtitle = "A button on the artwork that skips to the part of the song people replay most",
                    checked = settings.showBestPart,
                    onCheckedChange = AppSettings::setShowBestPart,
                )
            }
            row("Show stats for nerds", "debug", "bitrate", "codec") {
                SettingsSwitchRow(
                    title = "Show stats for nerds",
                    subtitle = "Codec, sample rate and source bitrate on the player",
                    checked = settings.showNerdStats,
                    onCheckedChange = AppSettings::setShowNerdStats,
                )
            }
            row("App icon", "icon", "launcher", "logo") {
                AppIconPicker()
            }
        }

        SettingsCategory.LANGUAGE -> SearchableSettingsGroup(search, header = main, topSpacing = firstTop) {
            row("App language", "locale", "language", "region", "translate") {
                SettingsRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.Language,
                    title = "App language",
                    value = appLanguageName(settings.appLanguage),
                    subtitle = "Sets the language and region of YouTube Music content",
                    onClick = { onRoute(ROUTE_APP_LANGUAGE) },
                )
            }
            row("Translation language", "lyrics", "translate") {
                SettingsRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.Translate,
                    title = "Translation language",
                    value = settings.translationLanguage.takeIf { it.isNotBlank() }?.let { translationLanguageName(it, Locale.getDefault()) },
                    subtitle = "Follows the app language".takeIf { settings.translationLanguage.isBlank() },
                    onClick = { onRoute(ROUTE_TRANSLATION) },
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
    var pcSheet by remember { mutableStateOf(false) }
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
    if (settings.hapticEngine == HapticEngine.TRANSIENT) {
        val pc = settings.transientSource == com.sound.to.haptics.settings.TransientSource.PC
        SearchableSettingsGroup(
            search,
            header = header("Transient Detection"),
            footer = if (pc) "Songs are sent to your PC, split into stems by AI, and the haptic timeline comes back to this phone." else "Songs are analysed on this phone while they convert.",
        ) {
            com.sound.to.haptics.settings.TransientSource.entries.forEach { source ->
                row(source.label, "transient", "detection", "pc", "device") {
                    SettingsRow(
                        icon = if (source == com.sound.to.haptics.settings.TransientSource.PC) Icons.Rounded.Computer else Icons.Rounded.PhoneAndroid,
                        title = source.label,
                        subtitle = source.description,
                        onClick = { AppSettings.setTransientSource(source) },
                        trailing = {
                            if (settings.transientSource == source) {
                                Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = GlassAccentRed, modifier = Modifier.size(20.dp))
                            }
                        },
                    )
                }
            }
            if (pc) {
                row("PC", "computer", "pair", "connect") {
                    SettingsRow(
                        icon = Icons.Rounded.Link,
                        title = "PC",
                        value = settings.pcName.takeIf { settings.pcToken.isNotBlank() } ?: "Not connected",
                        onClick = { pcSheet = true },
                    )
                }
            }
        }
        SearchableSettingsGroup(search, header = header("Sync"), footer = "Line up the vibration with what you hear, especially on Bluetooth.") {
            row("Sync Calibration", "latency", "offset", "delay", "bluetooth") {
                SettingsRow(
                    icon = Icons.Rounded.Timer,
                    title = "Sync Calibration",
                    value = hapticOffsetLabel(settings.hapticOffsetMs),
                    onClick = { syncSheet = true },
                )
            }
        }
        SearchableSettingsGroup(
            search,
            header = header("Haptics"),
            footer = "Choose what you feel while a song plays. Also in the player's Haptics menu.",
        ) {
            com.sound.to.haptics.settings.HapticsMode.entries.forEach { mode ->
                row(mode.label, "transient", "mode", "vocals", "full") {
                    SettingsRow(
                        icon = if (mode == com.sound.to.haptics.settings.HapticsMode.VOCALS) Icons.Rounded.Mic else Icons.Rounded.GraphicEq,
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
    }
    SearchableSettingsGroup(
        search,
        header = header("Feel"),
        footer = "Strength applies to both engines. Bass Emphasis and Signal Density shape Continuous tracks when they're built.",
    ) {
        row("Strength", "intensity", "haptic") {
            SliderRow(Icons.Rounded.Vibration, "Strength", "${(settings.hapticStrength * 100).roundToInt()}%", settings.hapticStrength, AppSettings::setHapticStrength)
        }
        row("Bass Emphasis", "bass") {
            SliderRow(com.sound.to.haptics.ui.icons.SfIcons.GraphicEq, "Bass Emphasis", "${(settings.bassEmphasis * 100).roundToInt()}%", settings.bassEmphasis, AppSettings::setBassEmphasis)
        }
        row("Signal Density", "density") {
            SliderRow(com.sound.to.haptics.ui.icons.SfIcons.Tune, "Signal Density", "${(settings.hapticDensity * 100).roundToInt()}%", settings.hapticDensity, AppSettings::setHapticDensity)
        }
    }
    PcConnectSheet(pcSheet, onDismiss = { pcSheet = false }, onConnected = { pcSheet = false })
    SyncCalibrationSheet(syncSheet, onDismiss = { syncSheet = false })
}

private const val ROUTE_ACCOUNT = "account"
private const val ROUTE_CHANNELS = "channels"
private const val ROUTE_LISTENBRAINZ = "listenbrainz"
private const val ROUTE_DOWNLOAD_QUALITY = "download_quality"
private const val ROUTE_CACHE_LIMIT = "cache_limit"
private const val ROUTE_QUALITY_WIFI = "quality_wifi"
private const val ROUTE_QUALITY_MOBILE = "quality_mobile"
private const val ROUTE_LYRICS_SOURCES = "lyrics_sources"
private const val ROUTE_TRANSLATION = "translation_language"
private const val ROUTE_APP_LANGUAGE = "app_language"
private const val ROUTE_SIGNATURE_API = "signature_api"
private const val ROUTE_FONT = "font"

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

private val CACHE_LIMITS_MB = listOf(0, 500, 1_000, 2_000, 5_000, 10_000)

private fun cacheLimitLabel(mb: Int): String = when {
    mb <= 0 -> "No limit"
    mb < 1_000 -> "$mb MB"
    else -> "${mb / 1_000} GB"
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
            options = listOf(-1) + AudioQuality.entries.reversed().map { it.ordinal },
            selected = settings.downloadQuality,
            label = { if (it < 0) "Same as streaming" else AudioQuality.entries[it].label },
            detail = { if (it < 0) "Follows the Wi-Fi and mobile data quality" else AudioQuality.entries[it].detail },
            footer = "The quality every song downloads at, whatever the connection. Its haptic track is built from it.",
            topSpacing = 0.dp,
        ) { quality ->
            AppSettings.setDownloadQuality(quality)
            onDone()
        }
        ROUTE_CACHE_LIMIT -> ChoiceGroup(
            options = CACHE_LIMITS_MB,
            selected = settings.songCacheLimitMb,
            label = ::cacheLimitLabel,
            detail = { if (it <= 0) "Cached songs can keep growing until storage is full" else "The oldest songs are removed past this size" },
            footer = "Downloaded songs and their haptic tracks stay on disk for instant replays.",
            topSpacing = 0.dp,
        ) { mb ->
            AppSettings.setSongCacheLimitMb(mb)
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
