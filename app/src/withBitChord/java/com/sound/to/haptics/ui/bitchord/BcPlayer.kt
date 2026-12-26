package com.sound.to.haptics.ui.bitchord

import androidx.compose.ui.draw.drawBehind
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.expandVertically
import androidx.compose.foundation.gestures.detectTapGestures
import com.sound.to.haptics.ui.liquid.backdrop.backdrops.layerBackdrop
import android.content.Context
import android.media.AudioManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.runtime.SideEffect
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.draw.clipToBounds
import com.sound.to.haptics.ui.eggBlur
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.sound.to.haptics.ui.motion.playerSheetTarget
import com.sound.to.haptics.ui.holdToReveal
import com.sound.to.haptics.ui.motion.playerSheetSource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.sound.to.haptics.R
import com.sound.to.haptics.bitchord.BitChordSongItem
import com.sound.to.haptics.bitchord.ConvertStage
import com.sound.to.haptics.bitchord.ConvertState
import com.sound.to.haptics.bitchord.data.lyrics.LyricsRepository
import com.sound.to.haptics.bitchord.data.lyrics.LyricsResult
import com.sound.to.haptics.settings.AppSettings
import com.sound.to.haptics.settings.HapticEngine
import com.sound.to.haptics.ui.formatBitChordTime
import com.sound.to.haptics.ui.pressScale
import com.sound.to.haptics.ui.theme.GlassAccentRed
import com.sound.to.haptics.ui.theme.GlassPill
import com.sound.to.haptics.ui.theme.glassNoise
import com.sound.to.haptics.ui.theme.glassSurface
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import androidx.compose.ui.layout.layout
import kotlin.math.roundToInt

internal val PLAYER_GUTTER = 30.dp
private val LYRIC_SLOT_HEIGHT = 32.dp
private val VOLUME_ROW_HEIGHT = 32.dp
private val THUMB_SIZE = 54.dp
internal const val ARTWORK_PAUSE_SHRINK_SCALE = 0.88f
private val LYRIC_EASING = CubicBezierEasing(0.41f, 0f, 0.12f, 0.99f)
private val LINE_FALLOFF_ALPHA = floatArrayOf(1f, 0.74f, 0.6f, 0.48f, 0.4f, 0.34f)
private val LINE_FALLOFF_BLUR = arrayOf(0.dp, 1.dp, 1.dp, 1.7.dp, 2.4.dp, 2.4.dp)

private fun Long.time() = formatBitChordTime(this)

class BcPlayerActions(
    val onClose: () -> Unit,
    val audioFile: () -> java.io.File? = { null },
    val onPlayPause: () -> Unit,
    val onNext: () -> Unit,
    val onPrevious: () -> Unit,
    val onSeek: (Long) -> Unit,
    val onToggleLike: () -> Unit,
    val onJumpTo: (Int) -> Unit,
    val onMove: (Int, Int) -> Unit,
    val onRetry: () -> Unit,
    val onRebuildHaptics: () -> Unit,
    val onSensitivity: (Float) -> Unit,
    val onRefreshOutputs: () -> Unit,
    val onOutputToPhone: (Boolean) -> Unit,
    val onRemove: (Int) -> Unit = {},
    val onToggleShuffle: () -> Unit = {},
    val onCycleRepeat: () -> Unit = {},
    val onToggleAutoplay: () -> Unit = {},
    val onPlayAutoplay: (Int) -> Unit = {},
    val onRemoveAutoplay: (Int) -> Unit = {},
    val onMoveAutoplay: (Int, Int) -> Unit = { _, _ -> },
    val onPlayNext: (BitChordSongItem) -> Unit = {},
    val onAddToQueue: (BitChordSongItem) -> Unit = {},
    val isSaved: (String) -> Boolean = { false },
    val onDeleteSaved: (String) -> Unit = {},
    val links: suspend (String) -> com.sound.to.haptics.bitchord.data.model.Song? = { null },
    val onOpenBrowse: (id: String, title: String, thumbnailUrl: String?) -> Unit = { _, _, _ -> },
    val onLoadPlaylists: () -> Unit = {},
    val onAddToPlaylist: (com.sound.to.haptics.bitchord.BitChordPlaylistItem, BitChordSongItem) -> Unit = { _, _ -> },
    val playingFile: () -> java.io.File? = { null },
    val sourceFormat: () -> String? = { null },
    val signedIn: Boolean = false,
    val queueIndex: () -> Int = { -1 },
    val onToggleDislike: () -> Unit = {},
    val onStartRadio: (BitChordSongItem) -> Unit = {},
    val onDownload: (BitChordSongItem) -> Unit = {},
    val isDownloading: (String) -> Boolean = { false },
    val onCopyLog: (BitChordSongItem) -> Unit = {},
    val onClearQueue: () -> Unit = {},
    val onQueueToUser: (Int, Boolean) -> Boolean = { _, _ -> false },
    val onRemoveQueueItems: (List<Int>) -> Unit = {},
    val queueSongs: (List<Int>) -> List<BitChordSongItem> = { emptyList() },
    val onDownloadSongs: (List<BitChordSongItem>) -> Unit = {},
    val onCancelDownload: () -> Unit = {},
    val isVideo: Boolean = false,
    val videoPicture: Boolean = false,
    val versionMissing: Boolean = false,
    val onToggleVersion: (() -> Unit)? = null,
    val levels: () -> com.sound.to.haptics.bitchord.data.TrackLevels? = { null },
    val routed: () -> android.media.AudioDeviceInfo? = { null },
)

enum class PlayerPane { MAIN, LYRICS, QUEUE }

@Composable
internal fun rememberSmoothPosition(positionMs: Long, isPlaying: Boolean): () -> Long {
    var anchorPos by remember { mutableLongStateOf(positionMs) }
    var anchorAt by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(positionMs) {
        anchorPos = positionMs
        anchorAt = System.currentTimeMillis()
    }
    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            withFrameMillis { now = System.currentTimeMillis() }
        }
    }
    return { if (isPlaying) anchorPos + (now - anchorAt).coerceIn(0L, 1_000L) else anchorPos }
}

@Composable
fun ArtworkBackdrop(url: String?, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Box(modifier.background(Color(0xFF101012))) {
        if (!url.isNullOrBlank() && !AppSettings.state.collectAsState().value.reduceDynamicBlur) {
            val model = remember(url) {
                ImageRequest.Builder(context).data(artworkAt(url, 226)).crossfade(600).build()
            }
            val blurred = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
            AsyncImage(
                model = model,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.9f
                        scaleY = 1.9f
                        alpha = if (blurred) 1f else 0.55f
                    }
                    .blur(90.dp),
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.30f),
                        0.45f to Color.Black.copy(alpha = 0.22f),
                        1f to Color.Black.copy(alpha = 0.55f),
                    ),
                )
                .glassNoise(0.6f),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalSharedTransitionApi::class)
@Composable
fun BcNowPlaying(
    item: BitChordSongItem?,
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    isBuffering: Boolean,
    liked: Boolean,
    error: String?,
    queue: List<BitChordSongItem>,
    playingFrom: String?,
    sensitivity: Float,
    lyricsRepository: LyricsRepository,
    actions: BcPlayerActions,
    transientPlaying: Boolean = false,
    transientApplying: Boolean = false,
    bluetoothName: String? = null,
    phoneOutputForced: Boolean = false,
    autoplayTracks: List<BitChordSongItem> = emptyList(),
    shuffle: Boolean = false,
    repeatMode: Int = 0,
    autoplay: Boolean = true,
    playlists: List<com.sound.to.haptics.bitchord.BitChordPlaylistItem> = emptyList(),
    accountName: String? = null,
    disliked: Boolean = false,
) {
    BackHandler(onBack = actions.onClose)
    var pane by remember { mutableStateOf(PlayerPane.MAIN) }
    val landscape = rememberLandscapeColumns()
    val sideways = landscape != null
    var showHaptics by remember { mutableStateOf(false) }
    var showOutput by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var menuAnchor by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    var showPlaylists by remember { mutableStateOf(false) }
    var playlistSongs by remember { mutableStateOf<List<BitChordSongItem>>(emptyList()) }
    var queueControlsOpen by remember { mutableStateOf(true) }
    LaunchedEffect(pane) { queueControlsOpen = true }
    var artistChoices by remember(item?.videoId) { mutableStateOf<List<com.sound.to.haptics.bitchord.data.model.ArtistRef>?>(null) }
    var showOffset by remember { mutableStateOf(false) }
    var showPipeline by remember { mutableStateOf(false) }
    var showProviders by remember { mutableStateOf(false) }
    var controlsShown by remember { mutableStateOf(true) }
    val moreAnchor = Modifier.anchorFor { if (controlsShown) menuAnchor = it }
    var picked by remember(item?.videoId) { mutableStateOf<Set<Int>?>(null) }
    var shareRequest by remember { mutableStateOf<LyricsShareRequest?>(null) }
    var shareSubLines by remember(item?.videoId) { mutableStateOf<List<String>?>(null) }
    val onPick: (Int) -> Unit = { index ->
        val now = picked
        picked = when {
            now == null -> setOf(index)
            index in now -> now - index
            else -> now + index
        }
        if (picked != null) pane = PlayerPane.LYRICS
    }
    var lyrics by remember(item?.videoId) { mutableStateOf<LyricsUi>(LyricsUi.Loading) }
    var lyricsAttempt by remember(item?.videoId) { mutableIntStateOf(0) }
    LaunchedEffect(item?.videoId, lyricsAttempt) {
        val track = item ?: run { lyrics = LyricsUi.Unavailable; return@LaunchedEffect }
        lyrics = LyricsUi.Loading
        lyrics = when (val r = lyricsRepository.load(track.videoId, track.title, track.artist, track.durationMs.takeIf { it > 0 } ?: durationMs)) {
            is LyricsResult.Found -> LyricsUi.Ready(r.lyrics.lines, r.lyrics.synced, r.lyrics.source)
            LyricsResult.Unavailable -> LyricsUi.Unavailable
        }
    }
    val smoothPosition = rememberSmoothPosition(positionMs, isPlaying)
    val bestPartContext = LocalContext.current
    var bestPartAt by remember(item?.videoId) { mutableStateOf<Long?>(null) }
    LaunchedEffect(item?.videoId, lyrics is LyricsUi.Ready) {
        val song = item ?: return@LaunchedEffect
        val ready = lyrics as? LyricsUi.Ready
        val lines = ready?.takeIf { it.synced }?.lines?.map { com.sound.to.haptics.bitchord.data.TimedText(it.timeMs, it.text) }.orEmpty()
        com.sound.to.haptics.bitchord.data.BestParts.startFor(bestPartContext, song.videoId, song.durationMs.takeIf { it > 0 } ?: durationMs, lines)
            ?.let { bestPartAt = it }
    }
    var waveOn by remember { mutableStateOf(false) }
    val waveLevel = remember { mutableFloatStateOf(0f) }
    val waveFade by remember { derivedStateOf { (waveLevel.floatValue / 0.12f).coerceIn(0f, 1f) } }
    val sheetForMotion = com.sound.to.haptics.ui.motion.LocalPlayerSheet.current
    val sheetCollapsed by remember(sheetForMotion) { derivedStateOf { sheetForMotion != null && sheetForMotion.progress < 0.05f } }
    var videoShown by remember(item?.videoId) { mutableStateOf(false) }
    var motionShown by remember(item?.videoId) { mutableStateOf(false) }
    var motionFrame by remember(item?.videoId) { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
    val motionActive = motionShown && pane == PlayerPane.MAIN && picked == null && !waveOn && !sideways
    var poke by remember { mutableIntStateOf(0) }
    LaunchedEffect(motionActive, controlsShown, poke, menuOpen, showHaptics, showOutput) {
        if (!motionActive) {
            controlsShown = true
            return@LaunchedEffect
        }
        if (controlsShown && !menuOpen && !showHaptics && !showOutput) {
            kotlinx.coroutines.delay(2_500)
            controlsShown = false
        }
    }
    val controlsAlpha by animateFloatAsState(if (!motionActive || controlsShown) 1f else 0f, tween(350), label = "playerControls")
    val ambientGrid by com.sound.to.haptics.ui.AmbientColors.colors.collectAsState()
    val lyricsOffset by com.sound.to.haptics.bitchord.playback.PlayerPrefs.lyricsOffsetMs.collectAsState()
    val lyricPlayback = remember { com.sound.to.haptics.ui.bitchord.lyrics.PlaybackPosition() }
    LaunchedEffect(positionMs, isPlaying, lyricsOffset) { lyricPlayback.report(positionMs + lyricsOffset, System.nanoTime(), isPlaying) }
    val seekToLyric: (Long) -> Unit = { lyricPlayback.seeks++; actions.onSeek((it - lyricsOffset).coerceAtLeast(0L)) }
    var lyricsControlsOpen by remember { mutableStateOf(true) }
    LaunchedEffect(pane) { if (pane == PlayerPane.LYRICS) lyricsControlsOpen = true }
    val karaokePreparing = com.sound.to.haptics.haptics.karaoke.Karaoke.enabled.collectAsState().value &&
        com.sound.to.haptics.haptics.karaoke.Karaoke.status.collectAsState().value == com.sound.to.haptics.haptics.karaoke.KaraokeStatus.Preparing
    LaunchedEffect(pane, lyricsControlsOpen, picked, com.sound.to.haptics.ui.bitchord.lyrics.KaraokeTouches.count, karaokePreparing) {
        if (pane == PlayerPane.LYRICS && lyricsControlsOpen && picked == null && !karaokePreparing) {
            kotlinx.coroutines.delay(LYRICS_CONTROLS_IDLE_MS)
            lyricsControlsOpen = false
        }
    }
    val playerChromeShown = (pane != PlayerPane.LYRICS || lyricsControlsOpen || picked != null) && (pane != PlayerPane.QUEUE || queueControlsOpen)
    val providerStates = remember(item?.videoId) { androidx.compose.runtime.mutableStateMapOf<String, ProviderState>() }
    val tap = rememberTap()
    val density = LocalDensity.current
    val dismissOffset = remember { Animatable(0f) }
    val sheet = com.sound.to.haptics.ui.motion.LocalPlayerSheet.current
    fun pulled(): Float = if (sheet != null) (1f - sheet.progress) * sheet.travel else dismissOffset.value
    val scope = rememberCoroutineScope()
    val duration = (durationMs.takeIf { it > 0 } ?: item?.durationMs ?: 0L).coerceAtLeast(1L)

    var spread by remember { mutableStateOf(0.dp) }
    val appliedSpread = remember { FloatArray(1) }
    var heroBottom by remember { mutableStateOf(0.dp) }
    var heroTop by remember { mutableStateOf(0.dp) }
    var playerCoords by remember { mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }
    val phoneName = phoneLabel(accountName)

    val dismissAt = with(density) { 140.dp.toPx() }
    val flickAt = with(density) { 1200.dp.toPx() }
    fun dragDismiss(dy: Float): Float {
        if (sheet != null) {
            val before = pulled()
            sheet.drag(dy)
            return pulled() - before
        }
        val next = (dismissOffset.value + dy).coerceAtLeast(0f)
        val used = next - dismissOffset.value
        scope.launch { dismissOffset.snapTo(next) }
        return used
    }
    fun settleDismiss(velocityY: Float) {
        if (sheet != null) {
            if (pulled() > 0f) sheet.release(velocityY)
            return
        }
        scope.launch {
            if (dismissOffset.value > dismissAt || (dismissOffset.value > 0f && velocityY > flickAt)) {
                actions.onClose()
            } else {
                dismissOffset.animateTo(0f, spring(dampingRatio = 0.8f))
            }
        }
    }
    val dismissScroll = remember {
        object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
            override fun onPreScroll(available: androidx.compose.ui.geometry.Offset, source: androidx.compose.ui.input.nestedscroll.NestedScrollSource) =
                if (available.y < 0f && pulled() > 0f) androidx.compose.ui.geometry.Offset(0f, dragDismiss(available.y)) else androidx.compose.ui.geometry.Offset.Zero

            override fun onPostScroll(consumed: androidx.compose.ui.geometry.Offset, available: androidx.compose.ui.geometry.Offset, source: androidx.compose.ui.input.nestedscroll.NestedScrollSource) =
                if (available.y > 0f && source == androidx.compose.ui.input.nestedscroll.NestedScrollSource.UserInput) androidx.compose.ui.geometry.Offset(0f, dragDismiss(available.y)) else androidx.compose.ui.geometry.Offset.Zero

            override suspend fun onPreFling(available: androidx.compose.ui.unit.Velocity): androidx.compose.ui.unit.Velocity {
                if (pulled() <= 0f) return androidx.compose.ui.unit.Velocity.Zero
                settleDismiss(available.y)
                return available
            }
        }
    }

    PlayerType { Box(
        Modifier
            .fillMaxSize()
            .nestedScroll(dismissScroll)
            .pointerInput(Unit) {
                val tracker = androidx.compose.ui.input.pointer.util.VelocityTracker()
                val slop = viewConfiguration.touchSlop
                fun screenY(change: androidx.compose.ui.input.pointer.PointerInputChange): Float =
                    change.position.y + (playerCoords?.takeIf { it.isAttached }?.positionInWindow()?.y ?: 0f)
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    tracker.resetTracking()
                    var last = screenY(down)
                    var travelY = 0f
                    var travelX = 0f
                    var dragging = false
                    while (true) {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        val y = screenY(change)
                        val dy = y - last
                        last = y
                        tracker.addPosition(change.uptimeMillis, androidx.compose.ui.geometry.Offset(0f, y))
                        if (!dragging) {
                            if (change.isConsumed) break
                            travelY += dy
                            travelX += kotlin.math.abs(change.positionChange().x)
                            if (kotlin.math.abs(travelY) < slop) continue
                            if (travelX > kotlin.math.abs(travelY)) break
                            if (travelY < 0f && pulled() <= 0f) break
                            dragging = true
                        }
                        change.consume()
                        dragDismiss(dy)
                    }
                    if (dragging) settleDismiss(tracker.calculateVelocity().y)
                }
            }
            .offset { IntOffset(0, if (sheet != null) 0 else dismissOffset.value.roundToInt()) }
            .clip(RoundedCornerShape(if (sheet == null && dismissOffset.value > 1f) 28.dp else 0.dp))
            .onGloballyPositioned { playerCoords = it }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                    poke++
                }
            },
    ) {
        val artworkTheme = AppSettings.state.collectAsState().value.playerTheme == com.sound.to.haptics.settings.PlayerTheme.ARTWORK
        val edge by androidx.compose.animation.animateColorAsState(rememberArtworkEdgeColor(item?.thumbnailUrl), tween(700), label = "pageColor")
        val page = if (artworkTheme) edge else Color.Black
        val mesh = rememberArtworkMesh(item?.thumbnailUrl)
        val meshPrefs = AppSettings.state.collectAsState().value
        val motion = rememberMotionArtwork(item)
        if (artworkTheme) {
            val blurred = rememberFullArtworkBlurImage(item?.thumbnailUrl)
            val deep by androidx.compose.animation.core.animateFloatAsState(
                if (pane == PlayerPane.MAIN) 0f else 1f,
                tween(420, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                label = "lyricsBackdrop",
            )
            ArtworkMeshBackdrop(
                mesh = mesh,
                seam = { if (pane == PlayerPane.MAIN && meshPrefs.fullBleedArtwork && !sideways) heroBottom * 0.6f else 0.dp },
                reduceAnimation = meshPrefs.reduceMotion,
            )
            if (deep > 0f) {
                FullArtworkBlurBackdrop(blurred, Modifier.graphicsLayer { alpha = deep })
            }
        } else {
            Box(Modifier.fillMaxSize().background(Color.Black))
        }
        val motionVisible by animateFloatAsState(if (pane == PlayerPane.MAIN && !waveOn) 1f else 0f, tween(420), label = "motionPane")
        motion?.takeUnless { actions.videoPicture || sideways }?.let { clip ->
            MotionArtworkVideo(
                video = clip,
                paused = sheetCollapsed || pane != PlayerPane.MAIN || waveOn,
                onRendered = { motionShown = it },
                onFrame = { motionFrame = it },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = motionVisible }
                    .pointerInput(Unit) { detectTapGestures { controlsShown = !controlsShown; poke++ } },
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = motionVisible * if (motionShown) 1f else 0f }
                    .background(Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.3f), 0.3f to Color.Transparent, 0.55f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.7f))),
            )
            if (motionShown) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = motionVisible * controlsAlpha
                            compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
                        }
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                Brush.verticalGradient(0f to Color.Transparent, 0.4f to Color.Transparent, 0.62f to Color.Black),
                                blendMode = androidx.compose.ui.graphics.BlendMode.DstIn,
                            )
                        },
                ) {
                    val frame = motionFrame
                    if (frame != null) {
                        androidx.compose.foundation.Image(
                            bitmap = frame,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().blur(48.dp),
                        )
                        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.28f)))
                    } else if (artworkTheme) {
                        ArtworkMeshBackdrop(mesh = mesh, reduceAnimation = meshPrefs.reduceMotion)
                    } else {
                        Box(Modifier.fillMaxSize().background(Color.Black))
                    }
                }
            }
        }
        val prefs = AppSettings.state.collectAsState().value
        androidx.compose.animation.AnimatedVisibility(
            visible = !sideways && pane == PlayerPane.MAIN && prefs.fullBleedArtwork && !(motionShown && !waveOn),
            enter = fadeIn(tween(360)),
            exit = fadeOut(tween(200)),
        ) {
            FullBleedArtwork(item?.thumbnailUrl, fadeTo = if (artworkTheme) Color.Transparent else page, height = heroBottom, modifier = Modifier.playerSheetTarget(sheet, 0.dp).eggBlur({ waveFade }))
        }
        if (waveOn && !sideways && pane == PlayerPane.MAIN && prefs.fullBleedArtwork) {
            com.sound.to.haptics.ui.WaveEasterEgg(
                file = actions.audioFile(),
                position = smoothPosition,
                tint = listOfNotNull(ambientGrid.getOrNull(5), ambientGrid.getOrNull(10), ambientGrid.getOrNull(6)),
                onExit = { waveOn = false },
                modifier = Modifier.fillMaxWidth().height(heroBottom).clipToBounds(),
                art = rememberArtworkBitmap(item?.thumbnailUrl),
                palette = ambientGrid,
                onProgress = { waveLevel.floatValue = it },
                stageTop = heroTop,
            )
        }
        val actionRow: @Composable () -> Unit = {
            ActionRow(
                bluetoothName = bluetoothName?.takeIf { !phoneOutputForced },
                lyricsOpen = pane == PlayerPane.LYRICS,
                queueOpen = pane == PlayerPane.QUEUE,
                shuffle = shuffle,
                repeatMode = repeatMode,
                autoplay = autoplay,
                onLyrics = { pane = if (pane == PlayerPane.LYRICS) PlayerPane.MAIN else PlayerPane.LYRICS },
                onOutput = { actions.onRefreshOutputs(); showOutput = true },
                onQueue = { pane = if (pane == PlayerPane.QUEUE) PlayerPane.MAIN else PlayerPane.QUEUE },
            )
            val outputName = bluetoothName?.takeIf { !phoneOutputForced } ?: phoneName
            Box(Modifier.fillMaxWidth().padding(top = 19.dp), contentAlignment = Alignment.Center) {
                Text(
                    outputName,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, textAlign = TextAlign.Center).legibleOnArt(),
                    color = ink(0.55f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth(0.65f)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { actions.onRefreshOutputs(); showOutput = true },
                )
            }
        }
        landscape?.let { columns ->
            LandscapeSleeve(
                columns = columns,
                fullBleed = prefs.fullBleedArtwork && !actions.videoPicture,
                url = item?.thumbnailUrl,
                clip = motion?.takeUnless { actions.videoPicture },
                isPlaying = isPlaying,
                paused = sheetCollapsed,
                motionShown = motionShown,
                onMotionShown = { motionShown = it },
                artModifier = Modifier.playerSheetTarget(sheet, if (prefs.fullBleedArtwork) 0.dp else 10.dp),
                onTapSleeve = { pane = PlayerPane.MAIN }.takeIf { pane != PlayerPane.MAIN && picked == null },
                picture = if (actions.videoPicture && item != null) {
                    { m -> MusicVideoPicture(videoId = item.videoId, position = smoothPosition, isPlaying = isPlaying, onShown = { videoShown = it }, modifier = m) }
                } else {
                    null
                },
                overlay = { coords ->
                    if (prefs.showNerdStats) SleeveNerdStats(item?.videoId, actions.sourceFormat())
                    if (prefs.showBestPart) BestPartPill(bestPartAt, positionMs, actions.onSeek, frost = rememberFullArtworkBlurImage(item?.thumbnailUrl), sleeve = coords)
                },
                actions = actionRow,
            )
        }
        com.sound.to.haptics.ui.HideStatusBar(AppSettings.state.collectAsState().value.hideStatusBarInPlayer)
        Column(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = controlsAlpha
                    compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.ModulateAlpha
                }
                .then(
                    landscape?.let { Modifier.padding(start = it.paneStart, end = it.paneEnd, top = it.top, bottom = it.bottom) }
                        ?: Modifier
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .wrapContentWidth()
                            .widthIn(max = PLAYER_MAX_WIDTH + PLAYER_GUTTER * 2)
                            .fillMaxWidth()
                            .padding(horizontal = PLAYER_GUTTER),
                ),
            verticalArrangement = if (sideways) Arrangement.Center else Arrangement.Top,
        ) {
            if (!sideways) Box(
                Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { actions.onClose() },
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(width = 36.dp, height = 5.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.42f)))
            }
            if (pane == PlayerPane.MAIN && !prefs.hideSongStatus) {
                Text(
                    "Playing from ${playingFrom?.takeIf { it.isNotBlank() } ?: "Queue"}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        shadow = androidx.compose.ui.graphics.Shadow(Color.Black.copy(alpha = 0.55f), androidx.compose.ui.geometry.Offset(0f, 1f), 4f),
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                )
            }

            SharedTransitionLayout(Modifier.fillMaxWidth().then(if (sideways && pane == PlayerPane.MAIN) Modifier.height(TITLE_ROW_HEIGHT) else Modifier.weight(1f))) {
                AnimatedContent(
                    targetState = pane,
                    transitionSpec = {
                        if (targetState == PlayerPane.MAIN) {
                            fadeIn(tween(320, delayMillis = 60)) togetherWith
                                (fadeOut(tween(160)) + slideOutVertically(tween(260, easing = LYRIC_EASING)) { it / 10 })
                        } else {
                            (fadeIn(tween(320, delayMillis = 90)) + slideInVertically(tween(480, easing = LYRIC_EASING)) { it / 8 }) togetherWith
                                fadeOut(tween(160))
                        }
                    },
                    label = "playerPane",
                ) { current ->
                    val travel = androidx.compose.animation.BoundsTransform { _, _ -> spring(dampingRatio = 0.85f, stiffness = 520f) }
                    val sharedArt = Modifier.sharedElement(
                        rememberSharedContentState("playerArt"),
                        animatedVisibilityScope = this@AnimatedContent,
                        boundsTransform = travel,
                    )
                    val sharedCredits = Modifier.sharedBounds(
                        rememberSharedContentState("playerCredits"),
                        animatedVisibilityScope = this@AnimatedContent,
                        enter = fadeIn(tween(160)),
                        exit = fadeOut(tween(160)),
                        boundsTransform = travel,
                        resizeMode = androidx.compose.animation.SharedTransitionScope.ResizeMode.scaleToBounds(ContentScale.Fit, Alignment.CenterStart),
                    )
                    val sharedButtons = Modifier.sharedBounds(
                        rememberSharedContentState("playerButtons"),
                        animatedVisibilityScope = this@AnimatedContent,
                        boundsTransform = travel,
                    )
                    val titleRow: @Composable () -> Unit = {
                        TitleRow(item, liked, actions.onToggleLike, onMore = { menuOpen = true }, moreModifier = moreAnchor, creditsModifier = sharedCredits, buttonsModifier = sharedButtons, onArtist = {
                            val song = item
                            if (song != null) scope.launch {
                                actions.links(song.videoId)?.artistId?.let { id -> actions.onOpenBrowse(id, song.artist, null) }
                            }
                        })
                    }
                    when (current) {
                        PlayerPane.MAIN -> if (sideways) titleRow() else androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
                            val roomy = maxHeight + appliedSpread[0].dp
                            val art = minOf(maxWidth - ART_TRIM, roomy - ART_TITLE_GAP - TITLE_ROW_HEIGHT - TITLE_DECK_GAP).coerceAtLeast(THUMB_SIZE)
                            val slack = (roomy - art - ART_TITLE_GAP - TITLE_ROW_HEIGHT - TITLE_DECK_GAP).coerceAtLeast(0.dp)
                            val granted = slack.value.toInt().dp
                            if (pane == PlayerPane.MAIN && abs((granted - spread).value) >= 3f) SideEffect { spread = granted }
                            Column(Modifier.fillMaxSize()) {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .height(art)
                                        .then(if (waveOn) Modifier else Modifier.holdToReveal { waveOn = true })
                                        .onGloballyPositioned { c ->
                                            val root = playerCoords ?: return@onGloballyPositioned
                                            if (!c.isAttached || !root.isAttached) return@onGloballyPositioned
                                            val bottom = root.localPositionOf(c, androidx.compose.ui.geometry.Offset(0f, c.size.height.toFloat())).y
                                            val dp = with(density) { bottom.toDp() } + ART_TITLE_GAP / 2
                                            if (abs((dp - heroBottom).value) >= 1f) heroBottom = dp
                                            val topDp = with(density) { root.localPositionOf(c, androidx.compose.ui.geometry.Offset.Zero).y.toDp() }
                                            if (abs((topDp - heroTop).value) >= 1f) heroTop = topDp
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    val sleeveShown = !prefs.fullBleedArtwork && !((motionShown || videoShown) && !waveOn)
                                    val sleeve by animateFloatAsState(if (isPlaying || !sleeveShown) 1f else ARTWORK_PAUSE_SHRINK_SCALE, spring(dampingRatio = 0.72f, stiffness = 260f), label = "sleeve")
                                    if (sleeveShown) {
                                        BcMixArtwork(
                                            item?.thumbnailUrl,
                                            px = 1080,
                                            shape = RoundedCornerShape(10.dp),
                                            border = false,
                                            modifier = Modifier
                                                .size(art)
                                                .playerSheetTarget(sheet, 10.dp)
                                                .graphicsLayer { scaleX = sleeve; scaleY = sleeve }
                                                .then(sharedArt)
                                                .shadow(24.dp, RoundedCornerShape(10.dp))
                                                .eggBlur({ waveFade }, RoundedCornerShape(10.dp)),
                                        )
                                    }
                                    if (actions.videoPicture && item != null && !waveOn) {
                                        MusicVideoPicture(
                                            videoId = item.videoId,
                                            position = smoothPosition,
                                            isPlaying = isPlaying,
                                            onShown = { videoShown = it },
                                            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(10.dp)),
                                        )
                                    }
                                    if (waveOn && !prefs.fullBleedArtwork) {
                                        val waveArt = rememberArtworkBitmap(item?.thumbnailUrl)
                                        com.sound.to.haptics.ui.WaveEasterEgg(
                                            file = actions.audioFile(),
                                            position = smoothPosition,
                                            tint = listOfNotNull(ambientGrid.getOrNull(5), ambientGrid.getOrNull(10), ambientGrid.getOrNull(6)),
                                            onExit = { waveOn = false },
                                            modifier = Modifier.size(art).graphicsLayer { scaleX = sleeve; scaleY = sleeve }.clip(RoundedCornerShape(10.dp)),
                                            art = waveArt,
                                            palette = ambientGrid,
                                            onProgress = { waveLevel.floatValue = it },
                                        )
                                    }
                                    if (!waveOn) {
                                        val frost = rememberFullArtworkBlurImage(item?.thumbnailUrl)
                                        var sleeveCoords by remember { mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }
                                        Box(
                                            Modifier
                                                .size(art)
                                                .graphicsLayer { scaleX = sleeve; scaleY = sleeve }
                                                .onGloballyPositioned { sleeveCoords = it },
                                        ) {
                                            androidx.compose.foundation.layout.Column(
                                                Modifier.align(Alignment.BottomCenter).padding(horizontal = 10.dp, vertical = 8.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                            ) {
                                                if (prefs.showNerdStats) SleeveNerdStats(item?.videoId, actions.sourceFormat())
                                                if (AppSettings.state.collectAsState().value.showBestPart) {
                                                    BestPartPill(bestPartAt, positionMs, actions.onSeek, frost = frost, sleeve = { sleeveCoords })
                                                }
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(ART_TITLE_GAP))
                                titleRow()
                                Spacer(Modifier.height(TITLE_DECK_GAP))
                            }
                        }
                        PlayerPane.LYRICS -> Column(Modifier.fillMaxSize()) {
                            if (!sideways) CollapsedHeader(
                                item, liked, actions.onToggleLike,
                                onMore = {
                                    when {
                                        picked != null -> picked = null
                                        (lyrics as? LyricsUi.Ready)?.lines?.isNotEmpty() == true -> picked = emptySet()
                                        else -> menuOpen = true
                                    }
                                },
                                onTap = { if (picked == null) pane = PlayerPane.MAIN },
                                artModifier = sharedArt.playerSheetTarget(sheet, 6.dp),
                                creditsModifier = sharedCredits,
                                buttonsModifier = sharedButtons,
                                closing = picked != null,
                                share = (lyrics as? LyricsUi.Ready)?.lines?.isNotEmpty() == true,
                                moreModifier = moreAnchor,
                            )
                            LyricsPanel(
                                state = lyrics,
                                onRetry = { lyricsAttempt++ },
                                playback = lyricPlayback,
                                isPlaying = isPlaying,
                                onSeek = seekToLyric,
                                picked = picked,
                                onPick = onPick,
                                onStartPick = onPick,
                                onSubLines = { shareSubLines = it },
                                controlsOpen = lyricsControlsOpen,
                                onRevealControls = { lyricsControlsOpen = true },
                                onHideControls = { lyricsControlsOpen = false },
                                trackKey = item?.videoId.orEmpty(),
                                modifier = Modifier.fillMaxWidth().weight(1f),
                            )
                        }
                        PlayerPane.QUEUE -> Column(Modifier.fillMaxSize()) {
                            if (!sideways) CollapsedHeader(item, liked, actions.onToggleLike, onMore = { menuOpen = true }, onTap = { pane = PlayerPane.MAIN }, artModifier = sharedArt.playerSheetTarget(sheet, 6.dp), creditsModifier = sharedCredits, buttonsModifier = sharedButtons, moreModifier = moreAnchor)
                            val entries = remember(queue, autoplayTracks) {
                                queue.map { QueueEntry(it.videoId, it.title, it.artist, it.thumbnailUrl, if (it.userQueued) QueueTier.USER else QueueTier.CONTEXT) } +
                                    autoplayTracks.map { QueueEntry(it.videoId, it.title, it.artist, it.thumbnailUrl, QueueTier.AUTOPLAY) }
                            }
                            val currentIndex = actions.queueIndex().takeIf { queue.getOrNull(it)?.videoId == item?.videoId }
                                ?: queue.indexOfFirst { it.videoId == item?.videoId }
                            val queuePrefs by AppSettings.state.collectAsState()
                            val selection = remember { QueueSelectionState() }
                            val toPlaylist: (List<Int>) -> Unit = { indices ->
                                playlistSongs = actions.queueSongs(indices)
                                if (playlistSongs.isNotEmpty()) { actions.onLoadPlaylists(); showPlaylists = true }
                            }
                            InlineQueue(
                                queue = entries,
                                currentIndex = currentIndex,
                                autoplayEnabled = autoplay,
                                contextSource = playingFrom,
                                artwork = { entry, m -> BcArtwork(entry.thumbnailUrl, px = 226, shape = RoundedCornerShape(6.dp), border = false, modifier = m) },
                                onJumpTo = { i -> if (i < queue.size) actions.onJumpTo(i) else actions.onPlayAutoplay(i - queue.size) },
                                onRemove = { i -> if (i < queue.size) actions.onRemove(i) else actions.onRemoveAutoplay(i - queue.size) },
                                onMove = { from, to ->
                                    if (from < queue.size && to < queue.size) actions.onMove(from, to)
                                    else if (from >= queue.size && to >= queue.size) actions.onMoveAutoplay(from - queue.size, to - queue.size)
                                },
                                onClear = actions.onClearQueue,
                                onSwipeToQueue = { i -> actions.onQueueToUser(i, queuePrefs.swipeToPlayNext) },
                                onBulkAction = { indices, action ->
                                    when (action) {
                                        QueueBulkAction.PLAYLIST -> toPlaylist(indices)
                                        QueueBulkAction.DOWNLOAD -> actions.onDownloadSongs(actions.queueSongs(indices))
                                    }
                                },
                                onRemoveSelected = actions.onRemoveQueueItems,
                                onAddAllToPlaylist = if (actions.signedIn) toPlaylist else null,
                                selection = selection,
                                repeatMode = repeatMode,
                                playbackControls = {
                                    QueuePlaybackControls(
                                        shuffleEnabled = shuffle,
                                        repeatMode = repeatMode,
                                        autoplayEnabled = autoplay,
                                        onToggleShuffle = actions.onToggleShuffle,
                                        onCycleRepeat = actions.onCycleRepeat,
                                        onToggleAutoplay = actions.onToggleAutoplay,
                                        autoMixEnabled = queuePrefs.automix,
                                        onToggleAutoMix = { AppSettings.setAutomix(!queuePrefs.automix) },
                                    )
                                },
                                onRevealPlayer = { queueControlsOpen = true },
                                onHidePlayer = { if (!selection.active) queueControlsOpen = false },
                                modifier = Modifier.fillMaxWidth().weight(1f),
                            )
                        }
                    }
                }
            }

            if (picked != null) {
                Spacer(Modifier.height(96.dp))
            } else {
            val deckReveal = remember { androidx.compose.animation.core.Animatable(1f) }
            SlidingPlayerDeck(visible = if (sideways) pane == PlayerPane.MAIN else (pane != PlayerPane.LYRICS || lyricsControlsOpen) && (pane != PlayerPane.QUEUE || queueControlsOpen), reveal = deckReveal, fadeIn = { pane == PlayerPane.MAIN }) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (error != null) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                        .clickable { tap(); actions.onRetry() }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = GlassAccentRed, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(error, style = MaterialTheme.typography.labelLarge, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    Text("Retry", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = Color.White)
                }
            }
            Box(Modifier.fillMaxWidth().height(LYRIC_SLOT_HEIGHT), contentAlignment = Alignment.CenterStart) {
                if (pane == PlayerPane.MAIN && AppSettings.state.collectAsState().value.let { it.syncedLyrics && !it.hideLyricsStrip }) {
                    val ready = lyrics as? LyricsUi.Ready
                    val stripLines = remember(ready) { ready?.let { com.sound.to.haptics.ui.bitchord.lyrics.bcLines(if (it.synced) it.lines.withIntroGap() else it.lines, it.synced) }.orEmpty() }
                    com.sound.to.haptics.ui.bitchord.lyrics.BcLyricStrip(stripLines, item?.videoId.orEmpty(), lyricPlayback, isPlaying, duration, unavailable = lyrics == LyricsUi.Unavailable, onClick = { pane = PlayerPane.LYRICS })
                } else if (pane == PlayerPane.LYRICS && lyrics is LyricsUi.Ready) {
                    LyricsSourceNote((lyrics as LyricsUi.Ready).source, (lyrics as LyricsUi.Ready).synced, onClick = { showProviders = true })
                }
            }
            Scrubber(
                positionMs = positionMs,
                durationMs = duration,
                enabled = item != null,
                loading = isBuffering,
                onSeek = actions.onSeek,
                centerLabel = {
                    val quality = sourceQuality(actions.sourceFormat(), com.sound.to.haptics.bitchord.data.NerdStats.pickedKbps(item?.videoId))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (quality != null) SourceQualityLabel(quality)
                        HapticsBadge(transientPlaying)
                    }
                },
            )
            val transport: @Composable () -> Unit = {
                TransportRow(
                    isPlaying = isPlaying,
                    isLoading = isBuffering,
                    enabled = item != null,
                    onPrevious = actions.onPrevious,
                    onPlayPause = actions.onPlayPause,
                    onNext = actions.onNext,
                )
            }
            val deckSpread = if (sideways) 0.dp else spread
            val recordSpread = Modifier.layout { m, c ->
                appliedSpread[0] = deckSpread.value
                val p = m.measure(c)
                layout(p.width, p.height) { p.place(0, 0) }
            }
            if (landscape?.compact == true) {
                transport()
            } else if (!AppSettings.state.collectAsState().value.hideVolumeBar) {
                Spacer(Modifier.height(8.dp + deckSpread / 2).then(recordSpread))
                transport()
                Spacer(Modifier.height(12.dp + deckSpread / 2))
                VolumeRow()
                Spacer(Modifier.height(6.dp))
            } else {
                val run = 8.dp + 12.dp + 6.dp + VOLUME_ROW_HEIGHT
                Spacer(Modifier.height(run / 2 - 4.5.dp + deckSpread / 2).then(recordSpread))
                transport()
                Spacer(Modifier.height(run / 2 + 4.5.dp + deckSpread / 2))
            }
            }
            }
            if (!sideways) androidx.compose.animation.AnimatedVisibility(playerChromeShown, enter = fadeIn(tween(300)) + androidx.compose.animation.expandVertically(tween(350)), exit = fadeOut(tween(250)) + androidx.compose.animation.shrinkVertically(tween(350))) {
            Column {
            actionRow()
            }
            }
            if (!sideways) Spacer(Modifier.height(18.dp))
            }
        }

        if (motionActive && !controlsShown) {
            Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { controlsShown = true; poke++ } })
        }
        androidx.compose.animation.AnimatedVisibility(
            visible = motionActive && !controlsShown,
            enter = fadeIn(tween(350)),
            exit = fadeOut(tween(200)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(start = PLAYER_GUTTER, end = PLAYER_GUTTER, bottom = 36.dp),
        ) {
            TitleRow(item, liked, actions.onToggleLike, onMore = { menuOpen = true }, moreModifier = Modifier.anchorFor { if (!controlsShown) menuAnchor = it })
        }
        androidx.compose.animation.AnimatedVisibility(
            visible = picked != null,
            enter = fadeIn(tween(220)) + slideInVertically(tween(360, easing = LYRIC_EASING)) { it },
            exit = fadeOut(tween(180)) + slideOutVertically(tween(260)) { it },
            modifier = Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.navigationBars),
        ) {
            LyricsPickBar(shareEnabled = !picked.isNullOrEmpty(), onCancel = { picked = null }, onShare = {
                val ready = lyrics as? LyricsUi.Ready
                val synced = ready?.synced == true && AppSettings.state.value.syncedLyrics
                val shown = ready?.let { if (synced) it.lines.withIntroGap() else it.lines }
                val lines = shown?.let { lyricsShareLines(com.sound.to.haptics.ui.bitchord.lyrics.bcLines(it, synced), shareSubLines, picked.orEmpty()) }.orEmpty()
                if (item != null && lines.isNotEmpty()) {
                    shareRequest = LyricsShareRequest(item.videoId, item.title, item.artist, item.thumbnailUrl, lines, actions.playingFile())
                }
                picked = null
            })
        }
        com.sound.to.haptics.ui.apple.AppleSheet(visible = shareRequest != null, onDismiss = { shareRequest = null }, playerStyle = true) {
            shareRequest?.let { LyricsShareSheet(it) }
        }
        com.sound.to.haptics.ui.apple.AppleSheet(visible = showHaptics, onDismiss = { showHaptics = false }, playerStyle = true) {
            HapticsSheet(
                sensitivity = sensitivity,
                onSensitivity = actions.onSensitivity,
                ready = transientPlaying,
                applying = transientApplying,
                onRebuild = { showHaptics = false; actions.onRebuildHaptics() },
            )
        }
        com.sound.to.haptics.ui.apple.AppleSheet(visible = showOutput, onDismiss = { showOutput = false }, playerStyle = true) {
            AudioOutputSheet(
                phoneName = phoneName,
                bluetoothName = bluetoothName,
                phoneSelected = bluetoothName == null || phoneOutputForced,
                onSelect = { phone -> actions.onOutputToPhone(phone) },
                onOpenPipeline = { showPipeline = true },
            )
        }
        if (showPipeline) {
            AudioPipelineCard(
                file = actions.playingFile(),
                isPlaying = isPlaying,
                outputName = bluetoothName?.takeIf { !phoneOutputForced } ?: phoneName,
                bluetoothMusic = bluetoothName != null && !phoneOutputForced,
                onDismiss = { showPipeline = false },
                sourceFormat = actions.sourceFormat(),
                levels = actions.levels(),
                routed = actions.routed(),
            )
        }
        MixViewOverlay()
        MenuPopover(open = menuOpen && item != null, anchor = menuAnchor, onDismiss = { menuOpen = false }) {
            if (item != null) {
                SongActionsMenu(
                    song = item,
                    liked = liked,
                    actions = SongMenuActions(
                        onToggleLike = actions.onToggleLike,
                        onAddToPlaylist = { playlistSongs = listOf(item); actions.onLoadPlaylists(); showPlaylists = true },
                        onPlayNext = { actions.onPlayNext(item) },
                        onAddToQueue = { actions.onAddToQueue(item) },
                        isSaved = { actions.isSaved(item.videoId) },
                        onDeleteSaved = { actions.onDeleteSaved(item.videoId) },
                        links = { actions.links(item.videoId) },
                        onOpenAlbum = { id, name -> actions.onOpenBrowse(id, name, item.thumbnailUrl) },
                        onOpenArtist = { id, name -> actions.onOpenBrowse(id, name, null) },
                        onCancelDownload = actions.onCancelDownload,
                        onPickArtist = { artistChoices = it },
                        onLyricsOffset = { showOffset = true },
                        signedIn = actions.signedIn,
                        disliked = disliked,
                        onToggleDislike = actions.onToggleDislike,
                        onStartRadio = { actions.onStartRadio(item) },
                        onDownload = { actions.onDownload(item) },
                        downloading = { actions.isDownloading(item.videoId) },
                        onCopyLog = { actions.onCopyLog(item) },
                        isVideo = actions.isVideo,
                        versionMissing = actions.versionMissing,
                        onToggleVersion = actions.onToggleVersion,
                    ),
                    onClose = { menuOpen = false },
                )
            }
        }
        com.sound.to.haptics.ui.apple.AppleSheet(visible = showPlaylists && playlistSongs.isNotEmpty(), onDismiss = { showPlaylists = false }, playerStyle = true) {
            val songs = playlistSongs
            songs.firstOrNull()?.let { first -> AddToPlaylistSheet(first, playlists, songs.size) { p -> showPlaylists = false; songs.forEach { actions.onAddToPlaylist(p, it) } } }
        }
        com.sound.to.haptics.ui.apple.AppleSheet(visible = showOffset, onDismiss = { showOffset = false }, playerStyle = true) {
            LyricsOffsetSheet()
        }
        com.sound.to.haptics.ui.apple.AppleSheet(visible = showProviders && item != null, onDismiss = { showProviders = false }, playerStyle = true) {
            val current = (lyrics as? LyricsUi.Ready)?.source
            LyricsProviderSheet(current = current, states = providerStates) { source ->
                val track = item ?: return@LyricsProviderSheet
                providerStates[source] = ProviderState.FETCHING
                scope.launch {
                    val found = lyricsRepository.loadFrom(source, track.videoId, track.title, track.artist, track.durationMs.takeIf { it > 0 } ?: durationMs)
                    providerStates[source] = if (found != null) ProviderState.FOUND else ProviderState.NOT_FOUND
                    if (found != null) {
                        lyrics = LyricsUi.Ready(found.lines, found.synced, found.source)
                        showProviders = false
                    }
                }
            }
        }
        artistChoices?.let { artists ->
            if (item != null) ArtistPickerDialog(
                song = com.sound.to.haptics.bitchord.data.model.Song(item.videoId, item.title, item.artist, item.thumbnailUrl),
                artists = artists,
                onPick = { artist -> artistChoices = null; artist.browseId?.let { actions.onOpenBrowse(it, artist.name, null) } },
                onDismiss = { artistChoices = null },
            )
        }
    } }
}

@Composable
private fun FullBleedArtwork(url: String?, fadeTo: Color, height: androidx.compose.ui.unit.Dp, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().then(if (height > 0.dp) Modifier.height(height) else Modifier.aspectRatio(1f))) {
        Crossfade(
            url,
            animationSpec = tween(500),
            label = "fullBleedArt",
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    if (fadeTo.alpha == 0f) {
                        drawRect(
                            Brush.verticalGradient(0f to Color.Black, 0.6f to Color.Black, 1f to Color.Transparent),
                            blendMode = androidx.compose.ui.graphics.BlendMode.DstIn,
                        )
                    }
                },
        ) { u ->
            BcMixArtwork(u, px = 1080, shape = androidx.compose.ui.graphics.RectangleShape, border = false, modifier = Modifier.fillMaxSize())
        }
        Box(
            Modifier
                .matchParentSize()
                .background(Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.18f), 0.14f to Color.Transparent, 0.58f to Color.Transparent, 1f to fadeTo)),
        )
    }
}

@Composable
private fun TitleRow(item: BitChordSongItem?, liked: Boolean, onToggleLike: () -> Unit, onMore: () -> Unit, moreModifier: Modifier = Modifier, creditsModifier: Modifier = Modifier, buttonsModifier: Modifier = Modifier, onArtist: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().height(60.dp), verticalAlignment = Alignment.CenterVertically) {
        Crossfade(
            targetState = (item?.title ?: "Not playing") to (item?.artist ?: ""),
            animationSpec = tween(300),
            label = "playerCredits",
            modifier = Modifier.weight(1f).then(creditsModifier),
        ) { (title, artist) ->
            Column {
                Text(
                    title,
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.basicMarqueeCompat(),
                )
                Text(
                    artist,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.W500, fontSize = 20.sp),
                    color = ink(0.55f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onArtist)
                        .basicMarqueeCompat(),
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Row(buttonsModifier, verticalAlignment = Alignment.CenterVertically) {
            if (item != null) {
                CircleGlyph(
                    icon = if (liked) BitChordIcons.StarFilled else BitChordIcons.Star,
                    contentDescription = if (liked) "Remove from liked" else "Like",
                    active = liked,
                    onClick = onToggleLike,
                    showDisc = false,
                    iconSize = 25.dp,
                )
                Spacer(Modifier.width(8.dp))
            }
            CircleGlyph(icon = Icons.Rounded.MoreHoriz, contentDescription = "More", onClick = onMore, modifier = moreModifier, showDisc = false, iconSize = 25.dp)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
internal fun Modifier.basicMarqueeCompat(): Modifier =
    this.basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 1_800)

@Composable
private fun CollapsedHeader(
    item: BitChordSongItem?,
    liked: Boolean,
    onToggleLike: () -> Unit,
    onMore: () -> Unit,
    onTap: () -> Unit,
    artModifier: Modifier = Modifier,
    creditsModifier: Modifier = Modifier,
    buttonsModifier: Modifier = Modifier,
    closing: Boolean = false,
    share: Boolean = false,
    moreModifier: Modifier = Modifier,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(60.dp)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onTap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BcMixArtwork(item?.thumbnailUrl, px = 226, shape = RoundedCornerShape(6.dp), border = false, modifier = Modifier.size(THUMB_SIZE).then(artModifier).shadow(8.dp, RoundedCornerShape(6.dp)))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f).then(creditsModifier)) {
            Text(item?.title.orEmpty(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(item?.artist.orEmpty(), style = MaterialTheme.typography.titleMedium, color = ink(0.55f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        Row(buttonsModifier, verticalAlignment = Alignment.CenterVertically) {
            if (item != null) {
                CircleGlyph(if (liked) BitChordIcons.StarFilled else BitChordIcons.Star, if (liked) "Remove from liked" else "Like", onToggleLike, active = liked, showDisc = false, iconSize = 25.dp)
                Spacer(Modifier.width(8.dp))
            }
            CircleGlyph(
                when {
                    closing -> Icons.Rounded.Close
                    share -> BitChordIcons.Share
                    else -> Icons.Rounded.MoreHoriz
                },
                when {
                    closing -> "Cancel"
                    share -> "Share"
                    else -> "More"
                },
                onMore,
                modifier = moreModifier,
                showDisc = false,
                iconSize = 25.dp,
            )
        }
    }
}

@Composable
private fun SleeveNerdStats(videoId: String?, sourceFormat: String?) {
    Text(
        nerdStatsLine(sourceFormat, com.sound.to.haptics.bitchord.data.NerdStats.pickedKbps(videoId)),
        style = MaterialTheme.typography.labelSmall.copy(
            shadow = androidx.compose.ui.graphics.Shadow(Color.Black.copy(alpha = 0.55f), androidx.compose.ui.geometry.Offset(0f, 1f), 4f),
        ),
        color = Color.White.copy(alpha = 0.65f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun BestPartPill(
    at: Long?,
    positionMs: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
    frost: androidx.compose.ui.graphics.ImageBitmap? = null,
    sleeve: () -> androidx.compose.ui.layout.LayoutCoordinates? = { null },
) {
    var heard by remember(at) { mutableStateOf(false) }
    val ahead = at != null && positionMs < at - BEST_PART_SLACK_MS
    val reaching = at != null && positionMs in (at - BEST_PART_SLACK_MS)..(at + BEST_PART_HEARD_MS)
    LaunchedEffect(reaching) { if (reaching) heard = true }
    val tap = rememberTap()
    val chrome = playerChrome()
    androidx.compose.animation.AnimatedVisibility(
        visible = at != null && ahead && !heard,
        enter = expandVertically(tween(BEST_PART_FADE_MS)) + fadeIn(tween(BEST_PART_FADE_MS, delayMillis = BEST_PART_FADE_MS / 2)),
        exit = fadeOut(tween(BEST_PART_FADE_MS)) + shrinkVertically(tween(BEST_PART_FADE_MS, delayMillis = BEST_PART_FADE_MS / 2)),
        modifier = modifier,
    ) {
        var self by remember { mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }
        Box(
            Modifier
                .padding(top = 8.dp)
                .onGloballyPositioned { self = it }
                .clip(CircleShape)
                .drawBehind {
                    val image = frost
                    val parent = sleeve()
                    val me = self
                    if (image != null && parent != null && me != null && parent.isAttached && me.isAttached) {
                        val at0 = parent.localPositionOf(me, androidx.compose.ui.geometry.Offset.Zero)
                        drawImage(
                            image,
                            dstOffset = IntOffset(-at0.x.roundToInt(), -at0.y.roundToInt()),
                            dstSize = androidx.compose.ui.unit.IntSize(parent.size.width, parent.size.height),
                        )
                        drawRect(PILL_FROST.copy(alpha = PILL_SLAB_ALPHA))
                    } else {
                        drawRect(PILL_FROST.copy(alpha = PILL_FLAT_ALPHA))
                    }
                }
                .clickable {
                    val target = at ?: return@clickable
                    tap()
                    heard = true
                    onSeek(target)
                },
        ) {
            Box(Modifier.matchParentSize().vibrantChrome(chrome).background(discFill(chrome)))
            Box(Modifier.matchParentSize().discRim(CircleShape))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 12.dp, end = 15.dp, top = 7.dp, bottom = 7.dp)) {
                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text("Best Part", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.W700, color = Color.White, maxLines = 1)
            }
        }
    }
}

private const val BEST_PART_SLACK_MS = 400L
private const val BEST_PART_HEARD_MS = 20_000L
private const val BEST_PART_FADE_MS = 280
private val AIRPLAY_GLYPH_SIZE = 22.dp
private const val PILL_SLAB_ALPHA = 0.38f
private const val PILL_FLAT_ALPHA = 0.72f
private val PILL_FROST = Color(0xFF1C1C1E)

@Composable
private fun HapticsBadge(transientPlaying: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Vibration, contentDescription = null, tint = ink(0.55f), modifier = Modifier.size(12.dp))
        Spacer(Modifier.width(4.dp))
        Text(
            if (transientPlaying) "Transient" else "Continuous",
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelSmall,
            color = ink(0.55f),
        )
    }
}

private val CAR_WORDS = Regex("""\b(car|auto|carplay|android auto|vehicle|sync|uconnect|mylink|mbux|idrive|carkit|car kit)\b""")

private val HEADPHONE_NAMES = listOf(
    "headphone", "headset", "airpods max", "wh-", "qc35", "qc45",
    "quietcomfort ultra headphones", "momentum 4", "studio pro", "solo", "major iv",
    "major v", "monitor ii",
)

@Composable
private fun ActionRow(
    bluetoothName: String?,
    lyricsOpen: Boolean,
    queueOpen: Boolean,
    shuffle: Boolean,
    repeatMode: Int,
    autoplay: Boolean,
    onLyrics: () -> Unit,
    onOutput: () -> Unit,
    onQueue: () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
    val edgeInset = ((maxWidth - 44.dp * 2 - (64.dp * 3 + 2.dp)) / 4).coerceAtLeast(0.dp)
    val compactInset = ((maxWidth - 44.dp * 2 - (64.dp * 2 + 1.dp)) / 4).coerceAtLeast(0.dp)
    val closeIn = compactInset - edgeInset
    Box(Modifier.fillMaxWidth().padding(horizontal = edgeInset), contentAlignment = Alignment.Center) {
        Box(Modifier.align(Alignment.CenterStart).offset { IntOffset(closeIn.roundToPx(), 0) }) {
            BottomGlyph(BitChordIcons.LyricsQuote, if (lyricsOpen) "Close lyrics" else "Lyrics", lyricsOpen, onLyrics)
        }
        if (bluetoothName != null) {
            val lower = bluetoothName.lowercase()
            when {
                CAR_WORDS.containsMatchIn(lower) -> BottomGlyph(com.sound.to.haptics.ui.icons.SfIcons.Car, "Audio output", false, onOutput)
                HEADPHONE_NAMES.any { it in lower } -> BottomGlyph(com.sound.to.haptics.ui.icons.SfIcons.Bluetooth, "Audio output", false, onOutput)
                else -> BottomGlyph(painterResource(R.drawable.bc_output_buds), "Audio output", false, onOutput)
            }
        } else {
            BottomGlyph(rememberVectorPainter(BitChordIcons.AirPlay), "Audio output", false, onOutput, iconSize = AIRPLAY_GLYPH_SIZE)
        }
        val badgeIcon = when {
            repeatMode == com.sound.to.haptics.bitchord.playback.RepeatModes.ONE -> BitChordIcons.QueueRepeatOne
            shuffle -> BitChordIcons.QueueShuffle
            repeatMode == com.sound.to.haptics.bitchord.playback.RepeatModes.ALL -> BitChordIcons.QueueRepeat
            else -> null
        }
        val reduce = AppSettings.state.collectAsState().value.reduceMotion
        val badgeSpec = if (reduce) androidx.compose.animation.core.snap<Float>() else tween(180, easing = androidx.compose.animation.core.FastOutSlowInEasing)
        val modeBadge = animateFloatAsState(if (!queueOpen && badgeIcon != null) 1f else 0f, badgeSpec, label = "queueRepeatBadge")
        val autoplayBadge = animateFloatAsState(if (!queueOpen && autoplay) 1f else 0f, badgeSpec, label = "queueAutoplayBadge")
        var lastBadge by remember { mutableStateOf(badgeIcon) }
        if (badgeIcon != null) lastBadge = badgeIcon
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .offset { IntOffset(-closeIn.roundToPx(), 0) }
                .queueBadgeDisc(modeBadge, bottom = false, cutout = false)
                .queueBadgeDisc(autoplayBadge, bottom = true, cutout = false)
                .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen },
        ) {
            BottomGlyph(BitChordIcons.Queue, "Up next", queueOpen, onQueue)
            lastBadge?.let { QueueBadge(it, modeBadge, bottom = false, modifier = Modifier.matchParentSize()) }
            QueueBadge(BitChordIcons.Infinity, autoplayBadge, bottom = true, modifier = Modifier.matchParentSize())
        }
    }
    }
}

private val QUEUE_BADGE_INSET = 4.dp
private val QUEUE_BADGE_SIZE = 17.dp
private fun queueBadgeScale(shown: Float) = 0.8f + 0.2f * shown

private fun Modifier.queueBadgeDisc(presence: androidx.compose.runtime.State<Float>, bottom: Boolean, cutout: Boolean): Modifier = drawBehind {
    val shown = presence.value
    if (shown <= 0f) return@drawBehind
    val radius = QUEUE_BADGE_SIZE.toPx() / 2f
    val inset = QUEUE_BADGE_INSET.toPx()
    val center = androidx.compose.ui.geometry.Offset(size.width - inset - radius, if (bottom) size.height - inset - radius else inset + radius)
    val scale = queueBadgeScale(shown)
    drawCircle(
        color = if (cutout) Color.Black else Color.White.copy(alpha = CIRCLE_DISC_ALPHA),
        radius = radius * scale,
        center = center,
        alpha = shown,
        blendMode = if (cutout) androidx.compose.ui.graphics.BlendMode.DstOut else androidx.compose.ui.graphics.BlendMode.SrcOver,
    )
}

@Composable
private fun QueueBadge(icon: ImageVector, presence: androidx.compose.runtime.State<Float>, bottom: Boolean, modifier: Modifier) {
    Box(
        modifier
            .queueBadgeDisc(presence, bottom = bottom, cutout = true)
            .padding(top = if (bottom) 0.dp else QUEUE_BADGE_INSET, bottom = if (bottom) QUEUE_BADGE_INSET else 0.dp, end = QUEUE_BADGE_INSET),
        contentAlignment = if (bottom) Alignment.BottomEnd else Alignment.TopEnd,
    ) {
        Box(
            Modifier.size(QUEUE_BADGE_SIZE).graphicsLayer {
                val shown = presence.value
                alpha = shown
                scaleX = queueBadgeScale(shown)
                scaleY = queueBadgeScale(shown)
            },
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = Color.White.copy(alpha = 0.95f), modifier = Modifier.size(13.dp))
        }
    }
}

@Composable
private fun BottomGlyph(icon: ImageVector, contentDescription: String, highlighted: Boolean, onClick: () -> Unit) =
    BottomGlyph(rememberVectorPainter(icon), contentDescription, highlighted, onClick)

@Composable
internal fun BottomGlyph(icon: androidx.compose.ui.graphics.painter.Painter, contentDescription: String, highlighted: Boolean, onClick: () -> Unit, iconSize: androidx.compose.ui.unit.Dp = 26.dp) {
    val tap = rememberTap()
    val tileAlpha by animateFloatAsState(if (highlighted) 0.62f else 0f, label = "bottomTile")
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { tap(); onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(35.dp).clip(RoundedCornerShape(7.dp)).background(Color.White.copy(alpha = tileAlpha)))
        val chrome = playerChrome()
        Icon(
            icon,
            contentDescription = contentDescription,
            tint = when {
                highlighted -> Color.Black.copy(alpha = 0.78f)
                chrome -> BrightChromeInk
                else -> Color.White.copy(alpha = 0.82f)
            },
            modifier = Modifier.size(iconSize).vibrantChrome(chrome && !highlighted),
        )
    }
}

private sealed interface LyricsUi {
    data object Loading : LyricsUi
    data object Unavailable : LyricsUi
    data class Ready(val lines: List<com.sound.to.haptics.bitchord.data.lyrics.LyricLine>, val synced: Boolean, val source: String) : LyricsUi
}

@Composable
private fun LyricsPanel(
    state: LyricsUi,
    onRetry: () -> Unit,
    playback: com.sound.to.haptics.ui.bitchord.lyrics.PlaybackPosition,
    isPlaying: Boolean,
    onSeek: (Long) -> Unit,
    picked: Set<Int>?,
    onPick: (Int) -> Unit,
    onStartPick: (Int) -> Unit,
    onSubLines: (List<String>?) -> Unit,
    controlsOpen: Boolean,
    onRevealControls: () -> Unit,
    onHideControls: () -> Unit,
    trackKey: String = "",
    modifier: Modifier = Modifier,
) {
    var mode by remember(trackKey) { mutableStateOf<com.sound.to.haptics.bitchord.data.lyrics.LyricsTranslation.Mode?>(null) }
    var subLines by remember(trackKey) { mutableStateOf<List<String>?>(null) }
    var loadingMode by remember(trackKey) { mutableStateOf<com.sound.to.haptics.bitchord.data.lyrics.LyricsTranslation.Mode?>(null) }
    val sameLanguage = remember(trackKey) { androidx.compose.runtime.mutableStateMapOf<com.sound.to.haptics.bitchord.data.lyrics.LyricsTranslation.Mode, Boolean>() }
    val ready = state as? LyricsUi.Ready
    val synced = ready != null && ready.synced && AppSettings.state.collectAsState().value.syncedLyrics
    LaunchedEffect(subLines) { onSubLines(subLines) }
    val pickContext = LocalContext.current
    LaunchedEffect(mode, ready) {
        val m = mode
        if (m == null || ready == null) { subLines = null; return@LaunchedEffect }
        val shown = if (synced) ready.lines.withIntroGap() else ready.lines
        loadingMode = m
        val target = com.sound.to.haptics.settings.AppSettings.state.value.let { it.translationLanguage.ifBlank { it.appLanguage } }.ifBlank { java.util.Locale.getDefault().language.ifBlank { "en" } }
        val result = com.sound.to.haptics.bitchord.data.lyrics.LyricsTranslation.run(trackKey, shown.map { it.text }, m, target)
        loadingMode = null
        when (result) {
            is com.sound.to.haptics.bitchord.data.lyrics.LyricsTranslation.Result.Ready -> subLines = result.lines
            com.sound.to.haptics.bitchord.data.lyrics.LyricsTranslation.Result.SameLanguage -> { sameLanguage[m] = true; subLines = null; mode = null }
            com.sound.to.haptics.bitchord.data.lyrics.LyricsTranslation.Result.Unavailable -> { subLines = null; mode = null }
        }
    }
    Box(modifier) {
        when (val s = state) {
            LyricsUi.Loading -> LyricsSkeleton(Modifier.fillMaxSize().padding(top = 16.dp))
            LyricsUi.Unavailable -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Row(
                    Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                        .clickable { onRetry() }
                        .padding(horizontal = 18.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(BitChordIcons.LyricsQuote, contentDescription = null, tint = ink(0.7f), modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Lyrics unavailable", style = MaterialTheme.typography.titleMedium, color = ink(0.85f))
                    Spacer(Modifier.width(10.dp))
                    Icon(Icons.Rounded.Refresh, contentDescription = "Try again", tint = ink(0.6f), modifier = Modifier.size(16.dp))
                }
            }
            is LyricsUi.Ready -> {
                val shownSynced = s.synced && AppSettings.state.collectAsState().value.syncedLyrics
                val bc = remember(s, shownSynced) { com.sound.to.haptics.ui.bitchord.lyrics.bcLines(if (shownSynced) s.lines.withIntroGap() else s.lines, shownSynced) }
                com.sound.to.haptics.ui.bitchord.lyrics.BcLyricsPanel(
                    lines = bc,
                    subLines = subLines,
                    trackKey = trackKey,
                    playback = playback,
                    isPlaying = isPlaying,
                    onSeekToLine = onSeek,
                    controlsOpen = controlsOpen,
                    onRevealControls = onRevealControls,
                    onHideControls = onHideControls,
                    picked = picked,
                    onPick = { if (lyricsPickFits(pickContext, bc.map { it.text }, picked, it)) onPick(it) },
                    onStartPick = { if (lyricsPickFits(pickContext, bc.map { it.text }, picked, it)) onStartPick(it) },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        val karaokeFeature = AppSettings.state.collectAsState().value.karaokeFeature
        val translateDisc: @Composable () -> Unit = {
            LyricsModeDisc(
                icon = Icons.Rounded.Translate,
                description = if (mode == com.sound.to.haptics.bitchord.data.lyrics.LyricsTranslation.Mode.TRANSLATE) "Show original lyrics" else "Translate lyrics",
                active = mode == com.sound.to.haptics.bitchord.data.lyrics.LyricsTranslation.Mode.TRANSLATE,
                loading = loadingMode == com.sound.to.haptics.bitchord.data.lyrics.LyricsTranslation.Mode.TRANSLATE,
                dimmed = sameLanguage[com.sound.to.haptics.bitchord.data.lyrics.LyricsTranslation.Mode.TRANSLATE] == true,
            ) {
                mode = if (mode == com.sound.to.haptics.bitchord.data.lyrics.LyricsTranslation.Mode.TRANSLATE) null else com.sound.to.haptics.bitchord.data.lyrics.LyricsTranslation.Mode.TRANSLATE
            }
        }
        if (ready != null && picked == null) {
            androidx.compose.animation.AnimatedVisibility(controlsOpen, enter = fadeIn(tween(300)), exit = fadeOut(tween(250)), modifier = Modifier.align(Alignment.BottomStart).padding(bottom = 10.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    LyricsModeDisc(
                        icon = Icons.Rounded.Language,
                        description = if (mode == com.sound.to.haptics.bitchord.data.lyrics.LyricsTranslation.Mode.ROMANIZE) "Show original lyrics" else "Romanize lyrics",
                        active = mode == com.sound.to.haptics.bitchord.data.lyrics.LyricsTranslation.Mode.ROMANIZE,
                        loading = loadingMode == com.sound.to.haptics.bitchord.data.lyrics.LyricsTranslation.Mode.ROMANIZE,
                        dimmed = sameLanguage[com.sound.to.haptics.bitchord.data.lyrics.LyricsTranslation.Mode.ROMANIZE] == true,
                    ) {
                        mode = if (mode == com.sound.to.haptics.bitchord.data.lyrics.LyricsTranslation.Mode.ROMANIZE) null else com.sound.to.haptics.bitchord.data.lyrics.LyricsTranslation.Mode.ROMANIZE
                    }
                    if (karaokeFeature) {
                        Spacer(Modifier.width(8.dp))
                        translateDisc()
                    }
                }
            }
            if (!karaokeFeature) androidx.compose.animation.AnimatedVisibility(controlsOpen, enter = fadeIn(tween(300)), exit = fadeOut(tween(250)), modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = 10.dp)) {
                translateDisc()
            }
        }
        if (karaokeFeature && picked == null) {
            androidx.compose.animation.AnimatedVisibility(controlsOpen, enter = fadeIn(tween(300)), exit = fadeOut(tween(250)), modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = 10.dp)) {
                com.sound.to.haptics.ui.bitchord.lyrics.KaraokeControl(onTouch = onRevealControls)
            }
        }
    }
}

@Composable
private fun LyricsModeDisc(icon: ImageVector, description: String, active: Boolean, loading: Boolean, dimmed: Boolean, onClick: () -> Unit) {
    val tap = rememberTap()
    val disc by animateFloatAsState(if (active || loading) 0.34f else 0.18f, label = "lyricsModeDisc")
    val tint = when {
        dimmed -> Color.White.copy(alpha = 0.42f)
        active || loading -> Color.White
        else -> Color.White.copy(alpha = 0.78f)
    }
    Box(
        Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = disc))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { tap(); onClick() },
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            com.sound.to.haptics.ui.apple.AppleSpinner(color = tint, modifier = Modifier.size(16.dp))
        } else {
            Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(19.dp))
        }
    }
}

internal fun readsRightToLeft(lines: List<String>): Boolean {
    var rtl = 0
    var ltr = 0
    for (line in lines) for (c in line) when (Character.getDirectionality(c)) {
        Character.DIRECTIONALITY_RIGHT_TO_LEFT, Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC -> rtl++
        Character.DIRECTIONALITY_LEFT_TO_RIGHT -> ltr++
    }
    return rtl > ltr
}

private fun androidx.compose.ui.text.TextStyle.forLyrics(rtl: Boolean) = if (rtl) {
    copy(textDirection = androidx.compose.ui.text.style.TextDirection.Rtl, textAlign = TextAlign.Right)
} else {
    copy(textDirection = androidx.compose.ui.text.style.TextDirection.Ltr, textAlign = TextAlign.Left)
}

internal fun List<com.sound.to.haptics.bitchord.data.lyrics.LyricLine>.withIntroGap(): List<com.sound.to.haptics.bitchord.data.lyrics.LyricLine> {
    val first = firstOrNull() ?: return this
    return if (first.text.isNotEmpty() && first.timeMs >= MIN_GAP_MS) listOf(com.sound.to.haptics.bitchord.data.lyrics.LyricLine(0L, "")) + this else this
}

private const val MIN_GAP_MS = 4_000L
private const val SCROLL_LEAD_MS = 400L
private const val LYRIC_SCROLL_MS = 700
private const val LYRIC_SETTLE_MS = 400
private const val STAGGER_STEPS = 3
private const val STAGGER_FRACTION = 0.06f
private val STAGGER_LIFT = 14.dp
private const val LYRICS_RESUME_MS = 2_500L

private val STRIP_LINE_HEIGHT = 20.sp

private const val LYRIC_FADE_FRACTION = 0.28f
private const val LYRIC_FADE_MIN_MS = 160f
private const val LYRIC_FADE_MAX_MS = 700f

@Composable
private fun LyricsSkeleton(modifier: Modifier = Modifier) {
    val widths = listOf(0.82f, 0.64f, 0.9f, 0.5f, 0.74f, 0.58f)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(15.dp)) {
        widths.forEach { w ->
            Box(
                Modifier
                    .fillMaxWidth(w)
                    .height(26.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.12f)),
            )
        }
    }
}

enum class ProviderState { NOT_FETCHED, FETCHING, FOUND, NOT_FOUND }

@Composable
private fun LyricsProviderSheet(current: String?, states: Map<String, ProviderState>, onSelect: (String) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Text(
            "Choose lyrics provider",
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp, fontWeight = FontWeight.Bold),
            color = Color.White,
            modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 14.dp),
        )
        Column(
            Modifier.fillMaxWidth().heightIn(max = 480.dp).verticalScroll(androidx.compose.foundation.rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            LyricsRepository.SOURCES.forEach { source ->
                val isCurrent = source == current
                val state = states[source] ?: ProviderState.NOT_FETCHED
                val enabled = !isCurrent && state != ProviderState.NOT_FOUND && state != ProviderState.FETCHING
                val tap = rememberTap()
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = if (isCurrent) 0.10f else 0.05f))
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, enabled = enabled) { tap(); onSelect(source) }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(40.dp).clip(CircleShape).background(Color.White.copy(alpha = if (isCurrent) 0.16f else 0.08f)), contentAlignment = Alignment.Center) {
                        when {
                            state == ProviderState.FETCHING -> com.sound.to.haptics.ui.apple.AppleSpinner(color = ink(0.8f), modifier = Modifier.size(20.dp))
                            isCurrent || state == ProviderState.FOUND -> Icon(BitChordIcons.Check, contentDescription = null, tint = Color.White.copy(alpha = if (isCurrent) 1f else 0.75f), modifier = Modifier.size(21.dp))
                            state == ProviderState.NOT_FOUND -> Icon(Icons.Rounded.Close, contentDescription = null, tint = ink(0.4f), modifier = Modifier.size(20.dp))
                            else -> Icon(BitChordIcons.Search, contentDescription = null, tint = ink(0.7f), modifier = Modifier.size(20.dp))
                        }
                    }
                    Spacer(Modifier.width(13.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            source,
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal),
                            color = Color.White.copy(alpha = if (isCurrent) 1f else 0.85f),
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            when {
                                isCurrent -> "Showing now"
                                state == ProviderState.FOUND -> "Found"
                                state == ProviderState.NOT_FOUND -> "No lyrics found"
                                state == ProviderState.FETCHING -> "Searching…"
                                else -> "Tap to search"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = ink(0.55f),
                        )
                    }
                }
            }
        }
    }
}

private val convertStages = listOf(
    ConvertStage.DOWNLOADING to "Preparing audio",
    ConvertStage.BUILDING to "Generating haptic track",
    ConvertStage.DETECTING to "Detecting transients",
)

@Composable
fun BcConverting(state: ConvertState, thumbnailUrl: String?, onCancel: () -> Unit, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val progress by animateFloatAsState(state.progress, tween(450), label = "convertProgress")
    val convertBackdrop = com.sound.to.haptics.ui.liquid.backdrop.backdrops.rememberLayerBackdrop()
    com.sound.to.haptics.ui.apple.PullDownToTuck(onTuck = onClose) {
        Box(Modifier.fillMaxSize().layerBackdrop(convertBackdrop)) {
            if (com.sound.to.haptics.settings.AppSettings.state.value.playerTheme == com.sound.to.haptics.settings.PlayerTheme.ARTWORK) {
                ArtworkBackdrop(thumbnailUrl, Modifier.fillMaxSize())
            } else {
                Box(Modifier.fillMaxSize().background(Color.Black))
            }
        }
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = PLAYER_GUTTER),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier.fillMaxWidth().height(28.dp).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClose),
                contentAlignment = Alignment.Center,
            ) { Box(Modifier.size(width = 36.dp, height = 5.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.42f))) }
            Spacer(Modifier.weight(0.6f))
            val shape = RoundedCornerShape(10.dp)
            BcArtwork(
                thumbnailUrl,
                px = 1080,
                shape = shape,
                border = false,
                modifier = Modifier.fillMaxWidth(0.62f).aspectRatio(1f).playerSheetTarget(com.sound.to.haptics.ui.motion.LocalPlayerSheet.current, 10.dp).graphicsLayer { scaleX = 0.96f; scaleY = 0.96f }.shadow(18.dp, shape),
            )
            Spacer(Modifier.height(28.dp))
            val settings by AppSettings.state.collectAsState()
            val transient = settings.hapticEngine == HapticEngine.TRANSIENT
            val stages = convertStages.filter { (stage, _) ->
                state.stage == stage || stage != ConvertStage.DETECTING || transient
            }
            AnimatedContent(state.stage, transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) }, label = "convertStage") { stage ->
                Text(
                    stages.firstOrNull { it.first == stage }?.second ?: "Processing",
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
            }
            Text(
                listOfNotNull(state.title, state.artist).filter { it.isNotBlank() }.joinToString(" · "),
                style = MaterialTheme.typography.titleMedium,
                color = ink(0.55f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(22.dp))
            ThinSlider(value = progress, onValueChange = {}, enabled = false)
            Row(Modifier.fillMaxWidth().offset(y = (-9).dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${(progress * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace), color = ink(0.55f))
                Text("Building haptics", style = MaterialTheme.typography.labelMedium, color = ink(0.55f))
            }
            Spacer(Modifier.height(14.dp))
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                stages.forEach { (stage, label) ->
                    val done = state.stage.ordinal > stage.ordinal
                    val active = state.stage == stage
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(22.dp), contentAlignment = Alignment.Center) {
                            when {
                                done -> Icon(BitChordIcons.Check, contentDescription = null, tint = GlassAccentRed, modifier = Modifier.size(18.dp))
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
            val tap = rememberTap()
            com.sound.to.haptics.ui.liquid.components.ConvertCancelButton(
                onClick = { tap(); onCancel() },
                backdrop = convertBackdrop,
                modifier = Modifier.fillMaxWidth(0.6f),
            )
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
fun BcMiniPlayer(
    item: BitChordSongItem,
    isPlaying: Boolean,
    isBuffering: Boolean,
    converting: Boolean,
    progress: Float,
    onOpen: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
    inline: Boolean = false,
) {
    val tap = rememberTap()
    val shape = RoundedCornerShape(percent = 50)
    val sheet = com.sound.to.haptics.ui.motion.LocalPlayerSheet.current
    val reduceMotion = AppSettings.state.collectAsState().value.reduceMotion
    Box(
        modifier
            .fillMaxWidth()
            .glassSurface(shape)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { tap(); onOpen() }
            .pointerInput(sheet) {
                if (sheet == null) {
                    detectVerticalDragGestures { change, drag -> if (drag < -12f) { change.consume(); onOpen() } }
                } else {
                    val tracker = androidx.compose.ui.input.pointer.util.VelocityTracker()
                    detectVerticalDragGestures(
                        onDragStart = { tracker.resetTracking() },
                        onDragEnd = { sheet.release(tracker.calculateVelocity().y) },
                        onDragCancel = { sheet.release(0f) },
                    ) { change, drag ->
                        tracker.addPosition(change.uptimeMillis, change.position)
                        change.consume()
                        sheet.drag(drag)
                    }
                }
            },
    ) {
        AnimatedContent(
            targetState = inline,
            transitionSpec = {
                if (reduceMotion) androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None
                else fadeIn() togetherWith fadeOut()
            },
            contentAlignment = Alignment.Center,
            label = "miniInline",
            modifier = Modifier.fillMaxSize(),
        ) { compact ->
            val artSize = if (compact) 30.4.dp else 36.dp
            val artCorner = if (compact) 5.7.dp else 8.dp
            Row(
                Modifier.fillMaxSize().padding(start = if (compact) 9.dp else 12.dp, end = if (compact) 8.dp else 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BcMixArtwork(
                    item.thumbnailUrl,
                    px = 226,
                    shape = RoundedCornerShape(artCorner),
                    mini = true,
                    modifier = Modifier.size(artSize).then(if (transition.targetState == androidx.compose.animation.EnterExitState.Visible) Modifier.playerSheetSource(sheet, artCorner) else Modifier),
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        item.title,
                        style = if (compact) MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.W700, letterSpacing = 0.15.sp) else MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        if (converting) "Building haptics…" else item.artist,
                        style = if (compact) MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 15.sp, letterSpacing = 0.35.sp) else MaterialTheme.typography.bodySmall,
                        color = if (converting) GlassAccentRed else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(Modifier.size(if (compact) 32.dp else 40.dp), contentAlignment = Alignment.Center) {
                    if (isBuffering || converting) {
                        val ring = if (compact) 18.dp else 22.dp
                        if (converting) com.sound.to.haptics.ui.apple.AppleProgressRing(progress, MaterialTheme.colorScheme.onBackground, Modifier.size(ring))
                        else com.sound.to.haptics.ui.apple.AppleSpinner(MaterialTheme.colorScheme.onBackground, Modifier.size(ring))
                    } else {
                        val interaction = remember { MutableInteractionSource() }
                        Icon(
                            painterResource(if (isPlaying) R.drawable.bc_player_pause else R.drawable.bc_player_play),
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier
                                .size(if (compact) 24.dp else 32.dp)
                                .pressScale(interaction, 0.85f)
                                .clickable(interactionSource = interaction, indication = null) { tap(); onPlayPause() },
                        )
                    }
                }
                if (!compact) {
                    Spacer(Modifier.width(8.dp))
                    val nextInteraction = remember { MutableInteractionSource() }
                    Icon(
                        painterResource(R.drawable.bc_player_next),
                        contentDescription = "Next",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier
                            .size(25.dp)
                            .pressScale(nextInteraction, 0.85f)
                            .clickable(interactionSource = nextInteraction, indication = null, enabled = !converting) { tap(); onNext() },
                    )
                }
            }
        }
    }
}

@Composable
private fun LyricsSourceNote(source: String, synced: Boolean, onClick: () -> Unit = {}) {
    Box(Modifier.fillMaxWidth().height(40.dp), contentAlignment = Alignment.CenterStart) {
        Text(
            modifier = Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
            text =
            if (source == "Cached") "Lyrics saved with this download" else "Lyrics from $source",
            style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp, textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline),
            color = ink(0.6f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun Modifier.fadingEdges(): Modifier = this
    .graphicsLayer(compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()
        val fade = 28.dp.toPx()
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black), startY = 0f, endY = fade), blendMode = androidx.compose.ui.graphics.BlendMode.DstIn)
        drawRect(Brush.verticalGradient(listOf(Color.Black, Color.Transparent), startY = size.height - fade, endY = size.height), blendMode = androidx.compose.ui.graphics.BlendMode.DstIn)
    }

private const val GAP_DOTS = 3
private val GAP_DOT_SIZE = 13.dp
private val GAP_DOT_GAP = 5.dp
private const val GAP_DOT_REST = 0.25f
private const val GAP_REST_SCALE = 0.76f
private val GAP_ROW_HEIGHT = 40.dp
private val GAP_ROW_SPACING = 16.dp

private val TITLE_ROW_HEIGHT = 60.dp
private val ART_TITLE_GAP = 20.dp
private val TITLE_DECK_GAP = 20.dp
private val ART_TRIM = 40.dp

private val VazirmatnFamily = androidx.compose.ui.text.font.FontFamily(androidx.compose.ui.text.font.Font(R.font.vazirmatn_regular))

private fun usesArabicScript(text: String): Boolean = text.any { ch ->
    val code = ch.code
    code in 0x0600..0x06FF || code in 0x0750..0x077F || code in 0x08A0..0x08FF || code in 0xFB50..0xFDFF || code in 0xFE70..0xFEFF
}

private fun androidx.compose.ui.text.TextStyle.forScript(text: String) =
    if (usesArabicScript(text)) copy(fontFamily = VazirmatnFamily) else this

@Composable
internal fun phoneLabel(accountName: String?): String {
    val first = accountName?.trim()?.split(Regex("\\s+"))?.firstOrNull()?.takeIf { it.isNotBlank() }
    return if (first != null) "$first\u2019s Phone" else "This phone"
}

internal fun nerdStatsLine(sourceFormat: String?, pickedKbps: Int?): String {
    val codec = sourceFormat?.substringBefore(" · ")?.takeIf { it.isNotBlank() } ?: "Vorbis"
    val kbps = sourceFormat?.substringAfter(" · ", "")?.removeSuffix(" kbps")?.toIntOrNull() ?: pickedKbps
    val surround = codec.contains("Atmos", true) || codec.contains("E-AC-3", true)
    val rate = when {
        surround || codec.equals("Opus", true) -> "48 kHz"
        else -> "44.1 kHz"
    }
    val channels = if (surround) "5.1 Surround" else "Stereo"
    return listOfNotNull(codec, rate, channels, kbps?.let { "$it kbps" }).joinToString(" · ")
}

enum class SourceQuality { DOLBY_ATMOS, HI_RES_LOSSLESS, LOSSLESS, HIGH_QUALITY }

private val LOSSLESS_CODECS = setOf("flac", "alac", "wav", "aiff", "ape", "wv", "dsf", "dff")

internal fun sourceQuality(sourceFormat: String?, pickedKbps: Int?): SourceQuality? {
    val text = sourceFormat?.lowercase(java.util.Locale.ROOT).orEmpty()
    if ("dolby atmos" in text || "atmos" in text) return SourceQuality.DOLBY_ATMOS
    if (text.substringBefore(" · ").trim() in LOSSLESS_CODECS) {
        val bits = Regex("""(\d+)-bit""").find(text)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        val khz = Regex("""([\d.]+) khz""").find(text)?.groupValues?.get(1)?.toFloatOrNull() ?: 0f
        return if (bits > 16 || khz > 48f) SourceQuality.HI_RES_LOSSLESS else SourceQuality.LOSSLESS
    }
    val kbps = Regex("""(\d+) kbps""").find(text)?.groupValues?.get(1)?.toIntOrNull() ?: pickedKbps ?: 0
    return if (kbps >= com.sound.to.haptics.bitchord.data.NerdStats.HI_QUALITY_KBPS) SourceQuality.HIGH_QUALITY else null
}

@Composable
private fun SourceQualityLabel(quality: SourceQuality) {
    val shimmer = quality != SourceQuality.HIGH_QUALITY
    val text = when (quality) {
        SourceQuality.DOLBY_ATMOS -> "Dolby Atmos"
        SourceQuality.HI_RES_LOSSLESS -> "Hi-Res Lossless"
        SourceQuality.LOSSLESS -> "Lossless"
        SourceQuality.HIGH_QUALITY -> "High quality"
    }
    val style = MaterialTheme.typography.labelMedium.copy(
        fontWeight = FontWeight.Medium,
        fontSize = (MaterialTheme.typography.labelMedium.fontSize.value + 0.5f).sp,
    )
    val chrome = playerChrome()
    Row(Modifier.additiveChrome(chrome), verticalAlignment = Alignment.CenterVertically) {
        when (quality) {
            SourceQuality.HIGH_QUALITY -> Icon(Icons.Rounded.Headphones, contentDescription = null, tint = ink(0.45f), modifier = Modifier.size(13.dp))
            SourceQuality.DOLBY_ATMOS -> Icon(painterResource(R.drawable.ic_dolby_atmos), contentDescription = null, tint = ink(0.7f))
            else -> Icon(painterResource(R.drawable.ic_lossless), contentDescription = null, tint = ink(0.7f))
        }
        Spacer(Modifier.width(4.dp))
        if (!shimmer || AppSettings.state.collectAsState().value.reduceMotion) {
            Text(text, style = style, color = ink(if (shimmer) 0.55f else 0.45f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        } else {
            val progress = androidx.compose.animation.core.rememberInfiniteTransition(label = "lossless-shimmer").animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = androidx.compose.animation.core.infiniteRepeatable(tween(3_000, easing = androidx.compose.animation.core.LinearEasing)),
                label = "lossless-shimmer-progress",
            )
            val base = ink(0.55f)
            Text(
                text,
                style = style,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        val band = size.width * 0.6f
                        val center = -band + progress.value * (size.width + 2 * band)
                        drawRect(
                            Brush.linearGradient(
                                colorStops = arrayOf(0f to base, 0.5f to Color.White, 1f to base),
                                start = androidx.compose.ui.geometry.Offset(center - band, 0f),
                                end = androidx.compose.ui.geometry.Offset(center + band, 0f),
                            ),
                            blendMode = androidx.compose.ui.graphics.BlendMode.SrcIn,
                        )
                    },
            )
        }
    }
}

@Composable
private fun SlidingPlayerDeck(
    visible: Boolean,
    reveal: androidx.compose.animation.core.Animatable<Float, androidx.compose.animation.core.AnimationVector1D>,
    fadeIn: () -> Boolean = { false },
    content: @Composable () -> Unit,
) {
    var mounted by remember { mutableStateOf(visible) }
    val alpha = remember { androidx.compose.animation.core.Animatable(1f) }
    LaunchedEffect(visible) {
        if (visible) {
            if (fadeIn() && reveal.value < 1f) {
                alpha.snapTo(0f)
                reveal.snapTo(1f)
                mounted = true
                alpha.animateTo(1f, tween(PLAYER_DECK_FADE_IN_MS, easing = androidx.compose.animation.core.LinearEasing))
            } else {
                alpha.snapTo(1f)
                mounted = true
                reveal.animateTo(1f, tween(PLAYER_DECK_SLIDE_MS, easing = androidx.compose.animation.core.FastOutSlowInEasing))
            }
        } else {
            reveal.animateTo(0f, tween(PLAYER_DECK_SLIDE_MS, easing = androidx.compose.animation.core.FastOutSlowInEasing))
            mounted = false
        }
    }
    if (mounted) {
        Box(
            Modifier
                .graphicsLayer {
                    this.alpha = alpha.value
                    compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.ModulateAlpha
                }
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints.copy(minHeight = 0))
                    val height = (placeable.height * reveal.value).roundToInt().coerceIn(constraints.minHeight, constraints.maxHeight)
                    layout(placeable.width, height) { placeable.placeRelative(0, 0) }
                },
        ) { content() }
    }
}

private const val PLAYER_DECK_SLIDE_MS = 420
private const val PLAYER_DECK_FADE_IN_MS = 700
private const val LYRICS_CONTROLS_IDLE_MS = 5_000L
