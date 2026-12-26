package com.sound.to.haptics.ui

import com.sound.to.haptics.ui.bitchord.legibleOnArt
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import com.sound.to.haptics.ui.bitchord.anchorFor
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.draw.blur
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.sound.to.haptics.ui.theme.LocalLiquidGlass
import com.sound.to.haptics.ui.liquid.backdrop.backdrops.rememberLayerBackdrop
import com.sound.to.haptics.ui.liquid.backdrop.backdrops.layerBackdrop
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.foundation.layout.RowScope
import com.sound.to.haptics.ui.apple.formatTime
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.material.icons.rounded.Add
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sound.to.haptics.ConversionStage
import com.sound.to.haptics.MainViewModel
import com.sound.to.haptics.UiState
import com.sound.to.haptics.library.HapticSong
import com.sound.to.haptics.settings.PlaybackActivity
import com.sound.to.haptics.ui.apple.AmbientArtBackdrop
import com.sound.to.haptics.ui.components.LocalBottomChromeInset
import com.sound.to.haptics.ui.apple.AppleAlert
import com.sound.to.haptics.ui.apple.AppleDivider
import com.sound.to.haptics.ui.apple.AppleGroup
import com.sound.to.haptics.ui.apple.AppleLargeTitle
import com.sound.to.haptics.ui.apple.ApplePillButton
import com.sound.to.haptics.ui.apple.AppleRow
import com.sound.to.haptics.ui.apple.AppleScrubber
import com.sound.to.haptics.ui.apple.AppleSheet
import androidx.compose.material.icons.rounded.Close
import com.sound.to.haptics.ui.apple.PullDownToTuck
import com.sound.to.haptics.ui.apple.glassCard
import com.sound.to.haptics.ui.motion.playerSheetSource
import com.sound.to.haptics.ui.motion.playerSheetTarget
import com.sound.to.haptics.ui.apple.AppleFloatingBar
import com.sound.to.haptics.ui.apple.AppleSliderRow
import com.sound.to.haptics.ui.apple.AppleToggleRow
import com.sound.to.haptics.ui.apple.CircleGlyphButton
import com.sound.to.haptics.ui.apple.GeneratedArtwork
import com.sound.to.haptics.ui.apple.PlayerGrabber
import com.sound.to.haptics.ui.apple.TransportButton
import com.sound.to.haptics.ui.apple.VolumeRow
import com.sound.to.haptics.ui.components.AppChrome
import com.sound.to.haptics.ui.theme.GlassAccentRed
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun HapticStudioScreen(viewModel: MainViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val librarySongs by viewModel.librarySongs.collectAsState()

    val pickAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri -> uri?.let { viewModel.onFileSelected(it) } }

    DisposableEffect(uiState.playerState.isPlaying) {
        PlaybackActivity.setPlaying(uiState.playerState.isPlaying)
        onDispose { PlaybackActivity.setPlaying(false) }
    }
    val actual = uiState.conversionStage.screen()
    val tucked = offlineTucked && (actual == OfflineScreen.PLAYER || actual == OfflineScreen.CONVERTING)
    LaunchedEffect(actual) { if (actual == OfflineScreen.HOME || actual == OfflineScreen.ERROR) offlineTucked = false }
    val fullScreen = actual != OfflineScreen.HOME && !tucked
    DisposableEffect(fullScreen) {
        AppChrome.playerExpanded = fullScreen
        onDispose { AppChrome.playerExpanded = false }
    }

    val sheet = com.sound.to.haptics.ui.motion.rememberPlayerSheetState()
    var sheetScreen by remember { mutableStateOf(OfflineScreen.PLAYER) }
    if (actual != OfflineScreen.HOME) sheetScreen = actual
    val building = actual == OfflineScreen.CONVERTING
    val artKey = if (building || sheetScreen == OfflineScreen.CONVERTING) {
        uiState.selectedSourceName?.substringBeforeLast('.') ?: "Your audio"
    } else {
        uiState.playerState.fileName ?: "Track"
    }

    androidx.compose.runtime.CompositionLocalProvider(com.sound.to.haptics.ui.motion.LocalPlayerSheet provides sheet) {
    val offlineBackdrop = rememberLayerBackdrop()
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().layerBackdrop(offlineBackdrop)) {
        OfflineHome(
            songs = librarySongs,
            playingTitle = uiState.playerState.fileName.takeIf { uiState.playerState.isPlaying },
            btConnected = uiState.bluetoothDeviceConnected,
            onUpload = { offlineTucked = false; pickAudioLauncher.launch("audio/*") },
            onDemo = { offlineTucked = false; viewModel.playDemo() },
            onPlay = { offlineTucked = false; viewModel.playLibrarySong(it) },
            onDelete = viewModel::deleteLibrarySong,
        )
        }

        androidx.compose.runtime.CompositionLocalProvider(com.sound.to.haptics.ui.liquid.LocalAppBackdrop provides offlineBackdrop) {
        AnimatedVisibility(
            visible = actual == OfflineScreen.PLAYER || actual == OfflineScreen.CONVERTING,
            enter = slideInVertically(spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)) { it } + fadeIn(),
            exit = slideOutVertically(tween(220)) { it } + fadeOut(tween(180)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = com.sound.to.haptics.ui.components.GLASS_TAB_BAR_GUTTER, end = com.sound.to.haptics.ui.components.GLASS_TAB_BAR_GUTTER, bottom = LocalBottomChromeInset.current + 8.dp),
        ) {
            Box(Modifier.fillMaxWidth().glassCard(32, capsule = true)) {
            OfflineMiniBar(
                title = if (building) uiState.selectedSourceName?.substringBeforeLast('.') ?: "Your audio" else uiState.playerState.fileName ?: "Track",
                subtitle = if (building) {
                    "${stageSequence.firstOrNull { it.first == uiState.conversionStage }?.second ?: "Processing"} · ${(uiState.progress * 100).toInt()}%"
                } else {
                    uiState.playerState.artist
                },
                progress = if (building) uiState.progress else null,
                isPlaying = uiState.playerState.isPlaying,
                onOpen = { offlineTucked = false },
                onPlayPause = viewModel::togglePlayPause,
                onClose = { if (building) viewModel.cancelConversion() else viewModel.resetToIdle() },
            )
            }
        }
        }

        com.sound.to.haptics.ui.motion.PlayerSheet(
            state = sheet,
            open = fullScreen,
            onOpenChange = { offlineTucked = !it },
            art = { GeneratedArtwork(key = artKey, corner = 0.dp, modifier = Modifier.fillMaxSize()) },
        ) {
            AnimatedContent(
                targetState = sheetScreen,
                transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(180)) },
                label = "offlineSheet",
                modifier = Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { } },
            ) { screen ->
                when (screen) {
                    OfflineScreen.PLAYER -> OfflinePlayer(
                        uiState = uiState,
                        onClose = { offlineTucked = true },
                        onPlayPause = viewModel::togglePlayPause,
                        onBack10 = viewModel::skipBackward,
                        onForward10 = viewModel::skipForward,
                        songQueue = librarySongs.size > 1,
                        onPreviousSong = { viewModel.skipSong(-1) },
                        onNextSong = { viewModel.skipSong(1) },
                        onSeek = { viewModel.seekTo(it.toInt()) },
                        audioFile = viewModel::currentAudioFile,
                        livePosition = viewModel::livePositionMs,
                        songs = librarySongs,
                        onPlaySong = viewModel::playLibrarySong,
                        onDeleteSong = viewModel::deleteLibrarySong,
                    )
                    OfflineScreen.ERROR -> OfflineError(uiState.errorMessage, onRetry = viewModel::resetToIdle)
                    OfflineScreen.CONVERTING -> OfflineConverting(
                        stage = uiState.conversionStage,
                        progress = uiState.progress,
                        sourceName = uiState.selectedSourceName,
                        onCancel = viewModel::cancelConversion,
                        onMinimize = { offlineTucked = true },
                    )
                    OfflineScreen.HOME -> Unit
                }
            }
        }
    }
    }
}

private enum class OfflineScreen { HOME, CONVERTING, PLAYER, ERROR }

private var offlineTucked by mutableStateOf(false)

@Composable
private fun OfflineMiniBar(
    title: String,
    subtitle: String,
    progress: Float?,
    isPlaying: Boolean,
    onOpen: () -> Unit,
    onPlayPause: () -> Unit,
    onClose: () -> Unit,
) {
    val onBg = MaterialTheme.colorScheme.onBackground
    Column(Modifier.clickable(onClick = onOpen)) {
        Row(Modifier.fillMaxWidth().height(54.dp).padding(start = 9.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            GeneratedArtwork(key = title, modifier = Modifier.size(38.dp).playerSheetSource(com.sound.to.haptics.ui.motion.LocalPlayerSheet.current, 19.dp), corner = 19.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = onBg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (progress == null) {
                Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onPlayPause), contentAlignment = Alignment.Center) {
                    Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = if (isPlaying) "Pause" else "Play", tint = onBg, modifier = Modifier.size(28.dp))
                }
            }
            Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onClose), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Close, contentDescription = if (progress == null) "Stop" else "Cancel", tint = onBg.copy(alpha = 0.7f), modifier = Modifier.size(22.dp))
            }
        }
        if (progress != null) {
            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 8.dp).height(3.dp).clip(CircleShape).background(onBg.copy(alpha = 0.18f))) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(progress.coerceIn(0f, 1f)).background(GlassAccentRed))
            }
        }
    }
}

private fun ConversionStage.screen() = when (this) {
    ConversionStage.IDLE -> OfflineScreen.HOME
    ConversionStage.SUCCESS -> OfflineScreen.PLAYER
    ConversionStage.ERROR -> OfflineScreen.ERROR
    else -> OfflineScreen.CONVERTING
}

@Composable
private fun OfflineHome(
    songs: List<HapticSong>,
    playingTitle: String?,
    btConnected: Boolean,
    onUpload: () -> Unit,
    onDemo: () -> Unit,
    onPlay: (HapticSong) -> Unit,
    onDelete: (HapticSong) -> Unit,
) {
    var pendingDelete by remember { mutableStateOf<HapticSong?>(null) }
    val glow = rememberLayerBackdrop()
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.matchParentSize().layerBackdrop(glow)) {
            AmbientBackground(level = 1f)
            SnowBackground()
        }
        AdaptiveContentWidth(Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 24.dp)
                    .padding(top = 28.dp, bottom = LocalBottomChromeInset.current + 24.dp),
            ) {
                Text(
                    "Sound To Haptics",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    "Turn any audio into haptic feedback",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(Modifier.height(44.dp))
                val headline = MaterialTheme.typography.displayLarge.copy(fontSize = 54.sp, lineHeight = 58.sp, fontWeight = FontWeight.Black)
                Text("Convert", style = headline, color = MaterialTheme.colorScheme.onBackground)
                Text("your audio", style = headline, color = GlassAccentRed)
                Spacer(Modifier.height(10.dp))
                Text(
                    "Pick a file below, or try the built-in demo track.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(Modifier.height(28.dp))
                HomeButton(
                    backdrop = glow,
                    primary = true,
                    onClick = onUpload,
                    modifier = Modifier.fillMaxWidth().height(92.dp),
                ) {
                    Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = Color.White, modifier = Modifier.size(30.dp))
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Select Audio", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = Color.White)
                        Text("MP3 · WAV · OGG · FLAC", style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 0.6.sp), color = Color.White.copy(alpha = 0.8f))
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = Color.White.copy(alpha = 0.85f))
                }
                Spacer(Modifier.height(12.dp))
                HomeButton(
                    backdrop = glow,
                    primary = false,
                    onClick = onDemo,
                    modifier = Modifier.fillMaxWidth().height(64.dp),
                ) {
                    Box(Modifier.size(30.dp).clip(CircleShape).background(GlassAccentRed), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Text(
                        "Try the demo track instead",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                AnimatedVisibility(btConnected, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                    Row(Modifier.padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Bluetooth, contentDescription = null, tint = GlassAccentRed, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Music on your headphones, haptics on this phone.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(Modifier.height(36.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Saved haptic songs",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            when (songs.size) {
                                0 -> "Nothing saved yet"
                                1 -> "1 song ready to feel"
                                else -> "${songs.size} songs ready to feel"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        "Persistent",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = GlassAccentRed,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(GlassAccentRed.copy(alpha = 0.15f))
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                    )
                }
                Spacer(Modifier.height(10.dp))
                if (songs.isEmpty()) {
                    EmptyLibrary()
                } else {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                    ) {
                        songs.forEachIndexed { i, song ->
                            if (i > 0) Box(Modifier.padding(start = 82.dp).fillMaxWidth().height(0.5.dp).background(MaterialTheme.colorScheme.outline))
                            SongRow(
                                song = song,
                                isPlaying = playingTitle == song.title,
                                onPlay = { onPlay(song) },
                                onLongPress = { pendingDelete = song },
                            )
                        }
                    }
                    Text(
                        "Touch and hold a song to remove it.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    )
                }
            }
        }
    }
    pendingDelete?.let { song ->
        AppleAlert(
            title = "Remove “${song.title}”?",
            message = "The song and its haptic track will be deleted from this device.",
            confirmLabel = "Remove",
            destructive = true,
            onConfirm = { onDelete(song); pendingDelete = null },
            onDismiss = { pendingDelete = null },
        )
    }
}

@Composable
private fun HomeButton(
    backdrop: com.sound.to.haptics.ui.liquid.backdrop.backdrops.LayerBackdrop,
    primary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    if (LocalLiquidGlass.current) {
        com.sound.to.haptics.ui.liquid.components.LiquidButton(
            onClick = onClick,
            backdrop = backdrop,
            tint = if (primary) GlassAccentRed else Color.Unspecified,
            surfaceColor = if (primary) Color.Unspecified else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            modifier = modifier,
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, content = content)
        }
    } else {
        val interaction = remember { MutableInteractionSource() }
        Row(
            modifier
                .pressScale(interaction, 0.97f)
                .clip(CircleShape)
                .background(if (primary) GlassAccentRed else MaterialTheme.colorScheme.surfaceVariant)
                .clickable(interactionSource = interaction, indication = null, onClick = onClick)
                .padding(horizontal = 26.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun SongRow(song: HapticSong, isPlaying: Boolean, onPlay: () -> Unit, onLongPress: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onPlay, onLongClick = onLongPress)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GeneratedArtwork(key = song.title, corner = 6.dp, playing = isPlaying, modifier = Modifier.size(50.dp))
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(
                song.title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (isPlaying) GlassAccentRed else MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                song.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (song.durationMs > 0) {
            Spacer(Modifier.width(10.dp))
            Text(formatTime(song.durationMs), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun OfflinePlayer(
    uiState: UiState,
    onClose: () -> Unit,
    onPlayPause: () -> Unit,
    onBack10: () -> Unit,
    onForward10: () -> Unit,
    songQueue: Boolean,
    onPreviousSong: () -> Unit,
    onNextSong: () -> Unit,
    onSeek: (Long) -> Unit,
    audioFile: () -> java.io.File? = { null },
    livePosition: () -> Long = { 0L },
    songs: List<com.sound.to.haptics.library.HapticSong> = emptyList(),
    onPlaySong: (com.sound.to.haptics.library.HapticSong) -> Unit = {},
    onDeleteSong: (com.sound.to.haptics.library.HapticSong) -> Unit = {},
) {
    var queueOpen by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var menuAnchor by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    var showInfo by remember { mutableStateOf(false) }
    BackHandler(onBack = { if (queueOpen) queueOpen = false else onClose() })
    var waveOn by remember { mutableStateOf(false) }
    val waveLevel = remember { mutableFloatStateOf(0f) }
    val waveFade by remember { derivedStateOf { (waveLevel.floatValue / 0.12f).coerceIn(0f, 1f) } }
    val ambientGrid by AmbientColors.colors.collectAsState()
    val player = uiState.playerState
    val title = player.fileName ?: "Track"
    val currentSong = songs.firstOrNull { it.title == player.fileName }
    val playerBackdrop = com.sound.to.haptics.ui.liquid.backdrop.backdrops.rememberLayerBackdrop()
    val coverContext = androidx.compose.ui.platform.LocalContext.current
    val coverPath = remember(title) { com.sound.to.haptics.library.coverFor(coverContext, title)?.absolutePath }
    val mesh = com.sound.to.haptics.ui.bitchord.rememberArtworkMesh(coverPath)
    val settings by com.sound.to.haptics.settings.AppSettings.state.collectAsState()
    com.sound.to.haptics.ui.apple.PlayerTypography { PullDownToTuck(onTuck = onClose) {
        Box(Modifier.fillMaxSize().layerBackdrop(playerBackdrop)) {
            when {
                coverPath != null && settings.playerTheme == com.sound.to.haptics.settings.PlayerTheme.ARTWORK ->
                    com.sound.to.haptics.ui.bitchord.ArtworkMeshBackdrop(mesh = mesh, modifier = Modifier.fillMaxSize(), reduceAnimation = settings.reduceMotion)
                settings.playerTheme == com.sound.to.haptics.settings.PlayerTheme.ARTWORK -> AmbientArtBackdrop(title, Modifier.fillMaxSize())
                else -> Box(Modifier.fillMaxSize().background(Color.Black))
            }
        }
        HideStatusBar(settings.hideStatusBarInPlayer)
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 30.dp),
        ) {
            PlayerGrabber(onClick = onClose)
            Text(
                "Playing from Offline",
                style = MaterialTheme.typography.labelSmall.legibleOnArt(),
                color = Color.White,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
            )
            if (queueOpen) {
                val entries = remember(songs) { songs.map { com.sound.to.haptics.ui.bitchord.QueueEntry(it.id, it.title, it.artist) } }
                com.sound.to.haptics.ui.bitchord.InlineQueue(
                    queue = entries,
                    currentIndex = songs.indexOf(currentSong),
                    autoplayEnabled = false,
                    contextSource = "Offline",
                    artwork = { entry, m -> GeneratedArtwork(key = entry.title, corner = 6.dp, modifier = m) },
                    onJumpTo = { i -> songs.getOrNull(i)?.let(onPlaySong) },
                    playbackControls = {
                        com.sound.to.haptics.ui.bitchord.QueuePlaybackControls(
                            shuffleEnabled = null,
                            repeatMode = null,
                            autoplayEnabled = null,
                            onToggleShuffle = {},
                            onCycleRepeat = {},
                            onToggleAutoplay = {},
                            autoMixEnabled = settings.automix,
                            onToggleAutoMix = { com.sound.to.haptics.settings.AppSettings.setAutomix(!settings.automix) },
                            autoMixAvailable = songs.size > 1,
                        )
                    },
                    modifier = Modifier.fillMaxWidth().weight(1f),
                )
            } else
            Box(
                Modifier.fillMaxWidth().weight(1f).then(if (waveOn) Modifier else Modifier.holdToReveal { waveOn = true }),
                contentAlignment = Alignment.Center,
            ) {
                val scale by animateFloatAsState(
                    if (player.isPlaying) 1f else 0.88f,
                    spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow),
                    label = "artScale",
                )
                val elevation by animateDpAsState(if (player.isPlaying) 28.dp else 12.dp, tween(500), label = "artShadow")
                GeneratedArtwork(
                    key = title,
                    playing = player.isPlaying,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 420.dp)
                        .aspectRatio(1f)
                        .playerSheetTarget(com.sound.to.haptics.ui.motion.LocalPlayerSheet.current, 10.dp)
                        .graphicsLayer { scaleX = scale; scaleY = scale }
                        .shadow(elevation, RoundedCornerShape(10.dp), ambientColor = Color.Black, spotColor = Color.Black)
                        .eggBlur({ waveFade }, RoundedCornerShape(10.dp)),
                )
                val blend by com.sound.to.haptics.haptics.AutoMix.state.collectAsState()
                val mixArt = blend?.takeIf { settings.automixArtTransition }
                if (mixArt != null) {
                    GeneratedArtwork(
                        key = mixArt.title,
                        playing = player.isPlaying,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 420.dp)
                            .aspectRatio(1f)
                            .graphicsLayer { scaleX = scale; scaleY = scale; alpha = mixArt.progress * (1f - 0.75f * waveFade) },
                    )
                }
                if (waveOn) {
                    val coverArt = remember(title) {
                        coverPath?.let { android.graphics.BitmapFactory.decodeFile(it) }?.asImageBitmap()
                    }
                    WaveEasterEgg(
                        file = audioFile(),
                        position = livePosition,
                        tint = listOfNotNull(ambientGrid.getOrNull(5), ambientGrid.getOrNull(10), ambientGrid.getOrNull(6)),
                        onExit = { waveOn = false },
                        modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp).aspectRatio(1f).graphicsLayer { scaleX = scale; scaleY = scale }.clip(RoundedCornerShape(10.dp)),
                        art = coverArt,
                        palette = remember(title) {
                            val (from, to) = com.sound.to.haptics.ui.apple.artGradientFor(title)
                            List(16) { androidx.compose.ui.graphics.lerp(from, to, ((it % 4) + (it / 4)) / 6f) }
                        },
                        onProgress = { waveLevel.floatValue = it },
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth().height(60.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        player.artist.ifBlank { "Offline" },
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.W500, fontSize = 20.sp).legibleOnArt(),
                        color = com.sound.to.haptics.ui.bitchord.ink(0.55f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(10.dp))
                com.sound.to.haptics.ui.bitchord.CircleGlyph(
                    icon = Icons.Rounded.MoreHoriz,
                    contentDescription = "More",
                    onClick = { menuOpen = true },
                    modifier = Modifier.anchorFor { menuAnchor = it },
                    showDisc = false,
                    iconSize = 25.dp,
                )
            }
            Box(Modifier.fillMaxWidth().height(32.dp), contentAlignment = Alignment.CenterStart) {
                androidx.compose.animation.AnimatedVisibility(uiState.bluetoothDeviceConnected, enter = fadeIn(), exit = fadeOut()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Bluetooth, contentDescription = null, tint = com.sound.to.haptics.ui.bitchord.ink(0.55f), modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Music on Bluetooth · haptics on phone", style = MaterialTheme.typography.titleMedium.legibleOnArt(), color = com.sound.to.haptics.ui.bitchord.ink(0.55f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            com.sound.to.haptics.ui.bitchord.Scrubber(
                positionMs = player.currentPosition.toLong(),
                durationMs = player.duration.toLong().coerceAtLeast(1L),
                enabled = true,
                onSeek = onSeek,
                centerLabel = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Vibration, contentDescription = null, tint = com.sound.to.haptics.ui.bitchord.ink(0.55f), modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (!uiState.hapticPreviewEnabled) "Haptics off" else if (uiState.transientPlaying) "Transient" else "Continuous", style = MaterialTheme.typography.labelSmall, color = com.sound.to.haptics.ui.bitchord.ink(0.55f))
                    }
                },
            )
            val transport: @Composable () -> Unit = {
                com.sound.to.haptics.ui.bitchord.TransportRow(
                    isPlaying = player.isPlaying,
                    isLoading = false,
                    enabled = true,
                    onPrevious = if (songQueue) onPreviousSong else onBack10,
                    onPlayPause = onPlayPause,
                    onNext = if (songQueue) onNextSong else onForward10,
                    seekVectors = if (songQueue) null else Icons.Rounded.Replay10 to Icons.Rounded.Forward10,
                )
            }
            if (settings.hideVolumeBar) {
                val run = 8.dp + 12.dp + 6.dp + 32.dp
                Spacer(Modifier.height(run / 2 - 4.5.dp))
                transport()
                Spacer(Modifier.height(run / 2 + 4.5.dp))
            } else {
                Spacer(Modifier.height(8.dp))
                transport()
                Spacer(Modifier.height(12.dp))
                com.sound.to.haptics.ui.bitchord.VolumeRow()
                Spacer(Modifier.height(6.dp))
            }
            Box(Modifier.fillMaxWidth().height(40.dp), contentAlignment = Alignment.CenterEnd) {
                OfflineQueueGlyph(queueOpen) { queueOpen = !queueOpen }
            }
        }
        com.sound.to.haptics.ui.bitchord.MixViewOverlay()
        com.sound.to.haptics.ui.bitchord.MenuPopover(open = menuOpen, anchor = menuAnchor, onDismiss = { menuOpen = false }) {
            com.sound.to.haptics.ui.bitchord.MenuRow("Song Info", com.sound.to.haptics.ui.icons.SfIcons.Info, onClick = { menuOpen = false; showInfo = true })
            if (songs.size > 1) com.sound.to.haptics.ui.bitchord.AutomixMenuRow { menuOpen = false }
            if (currentSong != null) {
                com.sound.to.haptics.ui.bitchord.MenuSeparator()
                com.sound.to.haptics.ui.bitchord.MenuRow("Delete from Library", com.sound.to.haptics.ui.icons.SfIcons.Trash, onClick = { menuOpen = false; onDeleteSong(currentSong) })
            }
        }
        if (showInfo) {
            com.sound.to.haptics.ui.bitchord.SongInfoCard(
                rows = listOf(
                    "Artist" to player.artist.ifBlank { "—" },
                    "Duration" to formatBitChordTime(player.duration.toLong()),
                    "Haptics" to if (!uiState.hapticPreviewEnabled) "Off" else if (uiState.transientPlaying) "Transient" else "Continuous",
                    "Source" to (currentSong?.originalName ?: "Offline"),
                ),
                title = title,
                artist = player.artist,
                onDismiss = { showInfo = false },
            )
        }
    } }
}

@Composable
private fun OfflineQueueGlyph(open: Boolean, onClick: () -> Unit) {
    val tap = com.sound.to.haptics.ui.bitchord.rememberTap()
    val tileAlpha by animateFloatAsState(if (open) 0.62f else 0f, label = "offlineQueueTile")
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) { tap(); onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(35.dp).clip(RoundedCornerShape(7.dp)).background(Color.White.copy(alpha = tileAlpha)))
        Icon(
            com.sound.to.haptics.ui.bitchord.BitChordIcons.Queue,
            contentDescription = "Up next",
            tint = if (open) Color.Black.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.82f),
            modifier = Modifier.size(26.dp),
        )
    }
}

private val stageSequence = listOf(
    ConversionStage.COPYING to "Preparing audio",
    ConversionStage.ANALYZING to "Analyzing audio",
    ConversionStage.EXTRACTING to "Merging audio tracks",
    ConversionStage.BUILDING to "Generating haptic track",
    ConversionStage.OPTIMIZING to "Finishing",
    ConversionStage.DETECTING to "Detecting transients",
)

@Composable
private fun OfflineConverting(
    stage: ConversionStage,
    progress: Float,
    sourceName: String?,
    onCancel: () -> Unit,
    onMinimize: () -> Unit,
) {
    BackHandler(onBack = onMinimize)
    val p by animateFloatAsState(progress, tween(450), label = "convertProgress")
    val name = sourceName?.substringBeforeLast('.', sourceName)?.takeIf { it.isNotBlank() } ?: "Your audio"
    val convertBackdrop = com.sound.to.haptics.ui.liquid.backdrop.backdrops.rememberLayerBackdrop()
    PullDownToTuck(onTuck = onMinimize) {
        Box(Modifier.fillMaxSize().layerBackdrop(convertBackdrop)) {
            if (com.sound.to.haptics.settings.AppSettings.state.value.playerTheme == com.sound.to.haptics.settings.PlayerTheme.ARTWORK) {
                AmbientArtBackdrop(name, Modifier.fillMaxSize())
            } else {
                Box(Modifier.fillMaxSize().background(Color.Black))
            }
        }
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PlayerGrabber(onClick = onMinimize)
            Spacer(Modifier.weight(0.6f))
            GeneratedArtwork(
                key = name,
                modifier = Modifier
                    .fillMaxWidth(0.62f)
                    .widthIn(max = 300.dp)
                    .aspectRatio(1f)
                    .playerSheetTarget(com.sound.to.haptics.ui.motion.LocalPlayerSheet.current, 10.dp)
                    .shadow(18.dp, RoundedCornerShape(10.dp)),
            )
            Spacer(Modifier.height(28.dp))
            AnimatedContent(stage, transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) }, label = "stage") { s ->
                Text(
                    stageSequence.firstOrNull { it.first == s }?.second ?: "Processing",
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
            }
            Text(name, style = MaterialTheme.typography.titleMedium, color = Color.White.copy(alpha = 0.55f), maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            Spacer(Modifier.height(22.dp))
            Box(Modifier.fillMaxWidth().height(7.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f))) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(p.coerceIn(0f, 1f)).clip(CircleShape).background(Color.White.copy(alpha = 0.92f)))
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${(p * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace), color = Color.White.copy(alpha = 0.55f))
                Text("Building haptics", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.55f))
            }
            Spacer(Modifier.height(14.dp))
            val settings by com.sound.to.haptics.settings.AppSettings.state.collectAsState()
            val transient = settings.hapticEngine == com.sound.to.haptics.settings.HapticEngine.TRANSIENT
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                stageSequence.filter { (s, _) ->
                    stage == s || s != ConversionStage.DETECTING || transient
                }.forEach { (s, label) ->
                    val done = stage.ordinal > s.ordinal
                    val active = stage == s
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(22.dp), contentAlignment = Alignment.Center) {
                            when {
                                done -> Icon(Icons.Rounded.Check, contentDescription = null, tint = GlassAccentRed, modifier = Modifier.size(18.dp))
                                active -> com.sound.to.haptics.ui.apple.AppleSpinner(color = Color.White, modifier = Modifier.size(16.dp))
                                else -> Box(Modifier.size(8.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.3f)))
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            label,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            color = Color.White.copy(alpha = if (active || done) 0.95f else 0.45f),
                        )
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            com.sound.to.haptics.ui.liquid.components.ConvertCancelButton(
                onClick = onCancel,
                backdrop = convertBackdrop,
                modifier = Modifier.fillMaxWidth(0.6f),
            )
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun OfflineError(message: String?, onRetry: () -> Unit) {
    BackHandler(onBack = onRetry)
    Column(
        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars).padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = GlassAccentRed, modifier = Modifier.size(56.dp))
        Spacer(Modifier.height(16.dp))
        Text("Couldn't convert this file", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(
            message?.takeIf { it.isNotBlank() } ?: "Try a different file or format.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        ApplePillButton("Try Again", onClick = onRetry, modifier = Modifier.fillMaxWidth(0.7f))
    }
}

