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
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.IosShare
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
import androidx.compose.ui.draw.clipToBounds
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
import kotlin.math.roundToInt

private val PLAYER_GUTTER = 30.dp
private val LYRIC_SLOT_HEIGHT = 32.dp
private val VOLUME_ROW_HEIGHT = 32.dp
private val THUMB_SIZE = 54.dp
private const val ARTWORK_PAUSE_SHRINK_SCALE = 0.88f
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
    val onStartRadio: (BitChordSongItem) -> Unit = {},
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
)

enum class PlayerPane { MAIN, LYRICS, QUEUE }

@Composable
private fun rememberSmoothPosition(positionMs: Long, isPlaying: Boolean): () -> Long {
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
) {
    BackHandler(onBack = actions.onClose)
    var pane by remember { mutableStateOf(PlayerPane.MAIN) }
    var showHaptics by remember { mutableStateOf(false) }
    var showOutput by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var menuAnchor by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    var showPlaylists by remember { mutableStateOf(false) }
    var showInfo by remember { mutableStateOf(false) }
    var showOffset by remember { mutableStateOf(false) }
    var showPipeline by remember { mutableStateOf(false) }
    var showProviders by remember { mutableStateOf(false) }
    var controlsShown by remember { mutableStateOf(true) }
    val moreAnchor = Modifier.anchorFor { if (controlsShown) menuAnchor = it }
    var picked by remember(item?.videoId) { mutableStateOf<Set<Int>?>(null) }
    var shareRequest by remember { mutableStateOf<LyricsShareRequest?>(null) }
    val onPick: (Int) -> Unit = { index ->
        val now = picked
        picked = when {
            now == null -> setOf(index)
            index in now -> now - index
            now.size >= LYRICS_SHARE_MAX_LINES -> now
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
    var motionShown by remember(item?.videoId) { mutableStateOf(false) }
    var motionFrame by remember(item?.videoId) { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
    val motionActive = motionShown && pane == PlayerPane.MAIN && picked == null && !waveOn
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
    val lyricPosition: () -> Long = { smoothPosition() + lyricsOffset }
    val seekToLyric: (Long) -> Unit = { actions.onSeek((it - lyricsOffset).coerceAtLeast(0L)) }
    val providerStates = remember(item?.videoId) { androidx.compose.runtime.mutableStateMapOf<String, ProviderState>() }
    val tap = rememberTap()
    val density = LocalDensity.current
    val dismissOffset = remember { Animatable(0f) }
    val sheet = com.sound.to.haptics.ui.motion.LocalPlayerSheet.current
    fun pulled(): Float = if (sheet != null) (1f - sheet.progress) * sheet.travel else dismissOffset.value
    val scope = rememberCoroutineScope()
    val duration = (durationMs.takeIf { it > 0 } ?: item?.durationMs ?: 0L).coerceAtLeast(1L)

    var spread by remember { mutableStateOf(0.dp) }
    var heroBottom by remember { mutableStateOf(0.dp) }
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
        val motionContext = LocalContext.current
        val motion by androidx.compose.runtime.produceState<com.sound.to.haptics.bitchord.data.canvas.MotionArtwork?>(
            null, item?.videoId, meshPrefs.animatedCover, meshPrefs.animatedCoverCellular,
        ) {
            val metered = (motionContext.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager)?.isActiveNetworkMetered ?: false
            if (!meshPrefs.animatedCover || (metered && !meshPrefs.animatedCoverCellular)) {
                value = null
                return@produceState
            }
            value = item?.videoId?.let { com.sound.to.haptics.bitchord.data.canvas.MotionArtworkRepository.cached(it) }
            val song = item ?: return@produceState
            value = com.sound.to.haptics.bitchord.data.canvas.MotionArtworkRepository.forSong(song.videoId, song.title, song.artist)
        }
        if (artworkTheme) {
            val blurred = rememberFullArtworkBlurImage(item?.thumbnailUrl)
            val deep by androidx.compose.animation.core.animateFloatAsState(
                if (pane == PlayerPane.MAIN) 0f else 1f,
                tween(420, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                label = "lyricsBackdrop",
            )
            ArtworkMeshBackdrop(
                mesh = mesh,
                seam = { if (pane == PlayerPane.MAIN && meshPrefs.fullBleedArtwork) heroBottom * 0.6f else 0.dp },
                reduceAnimation = meshPrefs.reduceMotion,
            )
            if (deep > 0f) {
                FullArtworkBlurBackdrop(blurred, Modifier.graphicsLayer { alpha = deep })
            }
        } else {
            Box(Modifier.fillMaxSize().background(Color.Black))
        }
        val motionVisible by animateFloatAsState(if (pane == PlayerPane.MAIN && !waveOn) 1f else 0f, tween(420), label = "motionPane")
        motion?.let { clip ->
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
            visible = pane == PlayerPane.MAIN && prefs.fullBleedArtwork && !(motionShown && !waveOn),
            enter = fadeIn(tween(360)),
            exit = fadeOut(tween(200)),
        ) {
            FullBleedArtwork(item?.thumbnailUrl, fadeTo = if (artworkTheme) Color.Transparent else page, height = heroBottom, modifier = Modifier.playerSheetTarget(sheet, 0.dp).graphicsLayer { alpha = 1f - 0.85f * waveFade })
        }
        com.sound.to.haptics.ui.HideStatusBar(AppSettings.state.collectAsState().value.hideStatusBarInPlayer)
        Column(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = controlsAlpha
                    compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.ModulateAlpha
                }
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = PLAYER_GUTTER),
        ) {
            Box(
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

            SharedTransitionLayout(Modifier.fillMaxWidth().weight(1f)) {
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
                    val sharedArt = Modifier.sharedElement(
                        rememberSharedContentState("playerArt"),
                        animatedVisibilityScope = this@AnimatedContent,
                        boundsTransform = { _, _ -> spring(dampingRatio = 0.86f, stiffness = 380f) },
                    )
                    when (current) {
                        PlayerPane.MAIN -> androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
                            val roomy = maxHeight + spread
                            val art = minOf(maxWidth, roomy - ART_TITLE_GAP - TITLE_ROW_HEIGHT).coerceAtLeast(THUMB_SIZE)
                            val slack = (roomy - art - ART_TITLE_GAP - TITLE_ROW_HEIGHT).coerceAtLeast(0.dp)
                            val granted = slack.value.toInt().dp
                            if (pane == PlayerPane.MAIN && abs((granted - spread).value) >= 1f) SideEffect { spread = granted }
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
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    val sleeveShown = !prefs.fullBleedArtwork && !(motionShown && !waveOn)
                                    val sleeve by animateFloatAsState(if (isPlaying || !sleeveShown) 1f else ARTWORK_PAUSE_SHRINK_SCALE, spring(dampingRatio = 0.72f, stiffness = 260f), label = "sleeve")
                                    if (sleeveShown) {
                                        BcArtwork(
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
                                                .graphicsLayer { alpha = 1f - 0.85f * waveFade },
                                        )
                                    }
                                    if (waveOn) {
                                        val waveImage = rememberFullArtworkBlurImage(item?.thumbnailUrl)
                                        val waveArt = rememberArtworkBitmap(item?.thumbnailUrl)
                                        if (waveImage != null) {
                                            androidx.compose.foundation.Image(
                                                bitmap = waveImage,
                                                contentDescription = null,
                                                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                                modifier = Modifier.matchParentSize().clip(RoundedCornerShape(16.dp)).graphicsLayer { alpha = 0.85f * waveFade },
                                            )
                                        }
                                        com.sound.to.haptics.ui.WaveEasterEgg(
                                            file = actions.audioFile(),
                                            position = smoothPosition,
                                            tint = listOfNotNull(ambientGrid.getOrNull(5), ambientGrid.getOrNull(10), ambientGrid.getOrNull(6)),
                                            onExit = { waveOn = false },
                                            modifier = Modifier.size(art).clip(RoundedCornerShape(10.dp)),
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
                                                if (prefs.showNerdStats) SleeveNerdStats(item?.videoId)
                                                if (AppSettings.state.collectAsState().value.showBestPart) {
                                                    BestPartPill(bestPartAt, positionMs, actions.onSeek, frost = frost, sleeve = { sleeveCoords })
                                                }
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(ART_TITLE_GAP))
                                TitleRow(item, liked, actions.onToggleLike, onMore = { menuOpen = true }, moreModifier = moreAnchor, onArtist = {
                                    val song = item
                                    if (song != null) scope.launch {
                                        actions.links(song.videoId)?.artistId?.let { id -> actions.onOpenBrowse(id, song.artist, null) }
                                    }
                                })
                            }
                        }
                        PlayerPane.LYRICS -> Column(Modifier.fillMaxSize()) {
                            CollapsedHeader(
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
                                closing = picked != null,
                                share = (lyrics as? LyricsUi.Ready)?.lines?.isNotEmpty() == true,
                                moreModifier = moreAnchor,
                            )
                            LyricsPanel(
                                state = lyrics,
                                onRetry = { lyricsAttempt++ },
                                position = lyricPosition,
                                onSeek = seekToLyric,
                                picked = picked,
                                onPick = onPick,
                                trackKey = item?.videoId.orEmpty(),
                                modifier = Modifier.fillMaxWidth().weight(1f),
                            )
                        }
                        PlayerPane.QUEUE -> Column(Modifier.fillMaxSize()) {
                            CollapsedHeader(item, liked, actions.onToggleLike, onMore = { menuOpen = true }, onTap = { pane = PlayerPane.MAIN }, artModifier = sharedArt.playerSheetTarget(sheet, 6.dp), moreModifier = moreAnchor)
                            QueuePanel(
                                queue = queue,
                                currentVideoId = item?.videoId,
                                isPlaying = isPlaying,
                                playingFrom = playingFrom,
                                autoplayTracks = autoplayTracks,
                                autoplay = autoplay,
                                onJumpTo = actions.onJumpTo,
                                onMove = actions.onMove,
                                onRemove = actions.onRemove,
                                onPlayAutoplay = actions.onPlayAutoplay,
                                onRemoveAutoplay = actions.onRemoveAutoplay,
                                onMoveAutoplay = actions.onMoveAutoplay,
                                modifier = Modifier.fillMaxWidth().weight(1f),
                            )
                        }
                    }
                }
            }

            if (picked != null) {
                Spacer(Modifier.height(96.dp))
            } else {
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
                    CurrentLyricStrip(lyrics, lyricPosition, durationMs = duration, songKey = item?.videoId, onOpen = { pane = PlayerPane.LYRICS })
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
                centerLabel = { HapticsBadge(transientPlaying) },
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
            if (!AppSettings.state.collectAsState().value.hideVolumeBar) {
                Spacer(Modifier.height(8.dp + spread / 2))
                transport()
                Spacer(Modifier.height(12.dp + spread / 2))
                VolumeRow()
                Spacer(Modifier.height(6.dp))
            } else {
                val run = 8.dp + 12.dp + 6.dp + VOLUME_ROW_HEIGHT
                Spacer(Modifier.height(run / 2 - 4.5.dp + spread / 2))
                transport()
                Spacer(Modifier.height(run / 2 + 4.5.dp + spread / 2))
            }
            ActionRow(
                bluetoothConnected = bluetoothName != null && !phoneOutputForced,
                lyricsOpen = pane == PlayerPane.LYRICS,
                queueOpen = pane == PlayerPane.QUEUE,
                shuffle = shuffle,
                repeatMode = repeatMode,
                autoplay = autoplay,
                onToggleShuffle = actions.onToggleShuffle,
                onCycleRepeat = actions.onCycleRepeat,
                onToggleAutoplay = actions.onToggleAutoplay,
                onLyrics = { pane = if (pane == PlayerPane.LYRICS) PlayerPane.MAIN else PlayerPane.LYRICS },
                onOutput = { actions.onRefreshOutputs(); showOutput = true },
                onQueue = { pane = if (pane == PlayerPane.QUEUE) PlayerPane.MAIN else PlayerPane.QUEUE },
            )
            val outputName = bluetoothName?.takeIf { !phoneOutputForced } ?: phoneName
            Box(Modifier.fillMaxWidth().padding(top = 6.dp), contentAlignment = Alignment.Center) {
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
            Spacer(Modifier.height(18.dp))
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
            modifier = Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.navigationBars).padding(horizontal = 36.dp, vertical = 18.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                GlassAction("Cancel", Icons.Rounded.Close, accent = false, enabled = true, modifier = Modifier.weight(1f)) { picked = null }
                GlassAction("Share", Icons.Rounded.IosShare, accent = true, enabled = !picked.isNullOrEmpty(), modifier = Modifier.weight(1f)) {
                    val ready = lyrics as? LyricsUi.Ready
                    val shown = ready?.let { if (it.synced) it.lines.withIntroGap() else it.lines }
                    val chosen = picked.orEmpty().sorted().filter { shown?.getOrNull(it)?.text?.isNotEmpty() == true }
                    val lines = chosen.mapNotNull { shown?.getOrNull(it)?.text }
                    if (item != null && lines.isNotEmpty()) {
                        val timed = shown?.takeIf { ready.synced == true }
                        val times = timed?.let { all -> chosen.map { all[it].timeMs } }.orEmpty()
                        val endMs = timed?.let { all -> all.getOrNull(chosen.last() + 1)?.timeMs ?: (times.last() + 5_000L) } ?: -1L
                        shareRequest = LyricsShareRequest(item.title, item.artist, item.thumbnailUrl, lines, times, endMs, actions.playingFile())
                        picked = null
                    }
                }
            }
        }
        com.sound.to.haptics.ui.apple.AppleSheet(visible = shareRequest != null, onDismiss = { shareRequest = null }, playerStyle = true) {
            shareRequest?.let { LyricsShareSheet(it) }
        }
        com.sound.to.haptics.ui.apple.AppleSheet(visible = showHaptics, onDismiss = { showHaptics = false }, playerStyle = true) {
            HapticsMenu(
                sensitivity = sensitivity,
                onSensitivity = actions.onSensitivity,
                transientPlaying = transientPlaying,
                transientApplying = transientApplying,
                onRebuild = { showHaptics = false; actions.onRebuildHaptics() },
            )
        }
        com.sound.to.haptics.ui.apple.AppleSheet(visible = showOutput, onDismiss = { showOutput = false }, playerStyle = true) {
            AudioOutputSheet(
                phoneName = phoneName,
                bluetoothName = bluetoothName,
                phoneSelected = bluetoothName == null || phoneOutputForced,
                onSelect = { phone -> actions.onOutputToPhone(phone) },
                onOpenPipeline = { showOutput = false; showPipeline = true },
            )
        }
        if (showPipeline) {
            AudioPipelineCard(
                file = actions.playingFile(),
                isPlaying = isPlaying,
                transientPlaying = transientPlaying,
                intensity = sensitivity,
                outputName = bluetoothName?.takeIf { !phoneOutputForced } ?: phoneName,
                bluetoothMusic = bluetoothName != null && !phoneOutputForced,
                onDismiss = { showPipeline = false },
                sourceFormat = actions.sourceFormat(),
            )
        }
        MenuPopover(open = menuOpen && item != null, anchor = menuAnchor, onDismiss = { menuOpen = false }) {
            if (item != null) {
                SongActionsMenu(
                    song = item,
                    liked = liked,
                    actions = SongMenuActions(
                        onToggleLike = actions.onToggleLike,
                        onAddToPlaylist = { actions.onLoadPlaylists(); showPlaylists = true },
                        onStartRadio = { actions.onStartRadio(item) },
                        onPlayNext = { actions.onPlayNext(item) },
                        onAddToQueue = { actions.onAddToQueue(item) },
                        isSaved = { actions.isSaved(item.videoId) },
                        onDeleteSaved = { actions.onDeleteSaved(item.videoId) },
                        links = { actions.links(item.videoId) },
                        onOpenAlbum = { id, name -> actions.onOpenBrowse(id, name, item.thumbnailUrl) },
                        onOpenArtist = { id, name -> actions.onOpenBrowse(id, name, null) },
                        onSongInfo = { showInfo = true },
                        onLyricsOffset = { showOffset = true },
                        onHaptics = { showHaptics = true },
                        signedIn = actions.signedIn,
                    ),
                    onClose = { menuOpen = false },
                )
            }
        }
        com.sound.to.haptics.ui.apple.AppleSheet(visible = showPlaylists && item != null, onDismiss = { showPlaylists = false }, playerStyle = true) {
            item?.let { song -> AddToPlaylistSheet(song, playlists) { p -> showPlaylists = false; actions.onAddToPlaylist(p, song) } }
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
        if (showInfo && item != null) {
            val links by androidx.compose.runtime.produceState<com.sound.to.haptics.bitchord.data.model.Song?>(null, item.videoId) { value = actions.links(item.videoId) }
            SongInfoCard(
                rows = listOf(
                    "Album" to (links?.albumName ?: if (links == null) null else "—"),
                    "Artist" to item.artist.ifBlank { "—" },
                    "Duration" to duration.time(),
                    "Haptics" to if (transientPlaying) "Transient" else "Continuous",
                    "Lyrics" to ((lyrics as? LyricsUi.Ready)?.source ?: "—"),
                ),
                title = item.title,
                artist = item.artist,
                onDismiss = { showInfo = false },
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
            BcArtwork(u, px = 1080, shape = androidx.compose.ui.graphics.RectangleShape, border = false, modifier = Modifier.fillMaxSize())
        }
        Box(
            Modifier
                .matchParentSize()
                .background(Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.18f), 0.14f to Color.Transparent, 0.58f to Color.Transparent, 1f to fadeTo)),
        )
    }
}

@Composable
private fun TitleRow(item: BitChordSongItem?, liked: Boolean, onToggleLike: () -> Unit, onMore: () -> Unit, moreModifier: Modifier = Modifier, onArtist: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().height(60.dp), verticalAlignment = Alignment.CenterVertically) {
        Crossfade(
            targetState = (item?.title ?: "Not playing") to (item?.artist ?: ""),
            animationSpec = tween(300),
            label = "playerCredits",
            modifier = Modifier.weight(1f),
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
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.W500, fontSize = 20.sp).legibleOnArt(),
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
        if (item != null) {
            CircleGlyph(
                icon = if (liked) BitChordIcons.StarFilled else BitChordIcons.Star,
                contentDescription = if (liked) "Remove from liked" else "Like",
                active = liked,
                onClick = onToggleLike,
            )
            Spacer(Modifier.width(8.dp))
        }
        CircleGlyph(icon = Icons.Rounded.MoreHoriz, contentDescription = "More", onClick = onMore, modifier = moreModifier)
    }
}

@OptIn(ExperimentalFoundationApi::class)
private fun Modifier.basicMarqueeCompat(): Modifier =
    this.basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 1_800)

@Composable
private fun CollapsedHeader(
    item: BitChordSongItem?,
    liked: Boolean,
    onToggleLike: () -> Unit,
    onMore: () -> Unit,
    onTap: () -> Unit,
    artModifier: Modifier = Modifier,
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
        BcArtwork(item?.thumbnailUrl, px = 226, shape = RoundedCornerShape(6.dp), border = false, modifier = Modifier.size(THUMB_SIZE).then(artModifier).shadow(8.dp, RoundedCornerShape(6.dp)))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(item?.title.orEmpty(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(item?.artist.orEmpty(), style = MaterialTheme.typography.titleMedium.legibleOnArt(), color = ink(0.55f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        if (item != null) {
            CircleGlyph(if (liked) BitChordIcons.StarFilled else BitChordIcons.Star, if (liked) "Remove from liked" else "Like", onToggleLike, active = liked)
            Spacer(Modifier.width(8.dp))
        }
        CircleGlyph(
            when {
                closing -> Icons.Rounded.Close
                share -> Icons.Rounded.IosShare
                else -> Icons.Rounded.MoreHoriz
            },
            when {
                closing -> "Cancel"
                share -> "Share"
                else -> "More"
            },
            onMore,
            modifier = moreModifier,
        )
    }
}

@Composable
private fun SleeveNerdStats(videoId: String?) {
    Text(
        listOfNotNull("Vorbis", "44.1 kHz", com.sound.to.haptics.bitchord.data.NerdStats.pickedKbps(videoId)?.let { "$it kbps" }).joinToString(" · "),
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
fun CircleGlyph(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    active: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val tap = rememberTap()
    val discAlpha by animateFloatAsState(if (active) 0.34f else CIRCLE_DISC_ALPHA, label = "glyphDisc")
    val chrome = playerChrome()
    Box(
        modifier
            .size(34.dp)
            .clip(CircleShape)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { tap(); onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.matchParentSize().vibrantChrome(chrome).background(discFill(chrome, com.sound.to.haptics.ui.glassVeilAlpha(discAlpha))))
        Box(Modifier.matchParentSize().discRim(CircleShape))
        Crossfade(icon, animationSpec = tween(180), label = "glyph") { glyph ->
            Icon(glyph, contentDescription = contentDescription, tint = Color.White, modifier = Modifier.size(19.dp))
        }
    }
}

@Composable
private fun Scrubber(
    positionMs: Long,
    durationMs: Long,
    enabled: Boolean,
    onSeek: (Long) -> Unit,
    centerLabel: @Composable () -> Unit,
    loading: Boolean = false,
) {
    val chrome = playerChrome()
    var scrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }
    val playedFraction = (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
    val shown = if (scrubbing) scrubFraction else playedFraction
    Column(Modifier.fillMaxWidth()) {
        ThinSlider(
            value = shown,
            enabled = enabled,
            vibrant = chrome,
            loading = loading,
            activeColor = if (chrome) SliderChromeInk else Color.White.copy(alpha = 0.92f),
            inactiveColor = if (chrome) SliderChromeInk.copy(alpha = SLIDER_TRACK_ALPHA) else Color.White.copy(alpha = 0.26f),
            onValueChange = { scrubbing = true; scrubFraction = it },
            onValueChangeFinished = {
                onSeek((scrubFraction * durationMs).toLong())
                scrubbing = false
            },
        )
        Box(Modifier.fillMaxWidth().offset(y = (-9).dp)) {
            val timeStyle = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum")
            val shownMs = (shown * durationMs).toLong()
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(shownMs.time(), style = timeStyle, color = ink(0.55f))
                Box(Modifier.weight(1f).padding(horizontal = 8.dp), contentAlignment = Alignment.Center) { centerLabel() }
                Text(if (AppSettings.state.collectAsState().value.showTotalDuration) durationMs.time() else "-" + (durationMs - shownMs).coerceAtLeast(0).time(), style = timeStyle, color = ink(0.55f))
            }
        }
    }
}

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

@Composable
private fun TransportRow(
    isPlaying: Boolean,
    isLoading: Boolean,
    enabled: Boolean,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val reduceMotion = AppSettings.state.collectAsState().value.reduceMotion
        val previousMotion = rememberPlayerSkipMotion(reduceMotion)
        val nextMotion = rememberPlayerSkipMotion(reduceMotion)
        TransportGlyph(R.drawable.bc_player_previous, "Previous", 53.dp, 53.dp, onPrevious, enabled, heightScale = 0.85f, skip = previousMotion, previous = true)
        if (isLoading) {
            Box(Modifier.size(92.dp), contentAlignment = Alignment.Center) {
                com.sound.to.haptics.ui.apple.AppleSpinner(color = Color.White, modifier = Modifier.size(38.dp))
            }
        } else {
            PlayPauseGlyph(
                isPlaying = isPlaying,
                playIcon = R.drawable.bc_player_play,
                pauseIcon = R.drawable.bc_player_pause,
                size = 74.dp,
                touchSize = 92.dp,
                enabled = enabled,
                reduceMotion = AppSettings.state.collectAsState().value.reduceMotion,
                onClick = onPlayPause,
            )
        }
        TransportGlyph(R.drawable.bc_player_next, "Next", 53.dp, 53.dp, onNext, enabled, heightScale = 0.85f, skip = nextMotion)
    }
}

@Composable
private fun TransportGlyph(
    icon: Int,
    contentDescription: String,
    size: Dp,
    touchSize: Dp,
    onClick: () -> Unit,
    enabled: Boolean,
    heightScale: Float = 1f,
    skip: PlayerSkipMotion? = null,
    previous: Boolean = false,
) {
    val tap = rememberTap()
    val interaction = remember { MutableInteractionSource() }
    val alpha by animateFloatAsState(if (enabled) 1f else 0.3f, label = "transportAlpha")
    val tint = Color.White.copy(alpha = alpha)
    Box(
        Modifier
            .size(touchSize)
            .then(if (skip != null) Modifier.playerSkipPressCircle(skip, interaction, enabled, Color.White, size, touchSize) else Modifier.pressScale(interaction, 0.86f))
            .clickable(interactionSource = interaction, indication = null, enabled = enabled) { tap(); skip?.onTap(); onClick() },
        contentAlignment = Alignment.Center,
    ) {
        val glyphModifier = Modifier.size(size).graphicsLayer { scaleY = heightScale }
        if (skip != null) {
            PlayerSkipGlyph(icon, skip, contentDescription, tint, glyphModifier, previous = previous)
        } else {
            Icon(painterResource(icon), contentDescription = contentDescription, tint = tint, modifier = glyphModifier)
        }
    }
}

@Composable
private fun VolumeRow() {
    val context = LocalContext.current
    val audio = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val max = remember { audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var level by remember { mutableFloatStateOf(audio.getStreamVolume(AudioManager.STREAM_MUSIC) / max.toFloat()) }
    var dragging by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(700)
            if (!dragging) level = audio.getStreamVolume(AudioManager.STREAM_MUSIC) / max.toFloat()
        }
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.AutoMirrored.Rounded.VolumeDown, contentDescription = null, tint = ink(0.5f), modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        ThinSlider(
            value = level,
            onValueChange = { v ->
                dragging = true
                level = v
                runCatching { audio.setStreamVolume(AudioManager.STREAM_MUSIC, (v * max).roundToInt(), 0) }
            },
            onValueChangeFinished = { dragging = false },
            idleHeight = 6.dp,
            activeHeight = 10.dp,
            vibrant = playerChrome(),
            activeColor = if (playerChrome()) SliderChromeInk else Color.White.copy(alpha = 0.92f),
            inactiveColor = if (playerChrome()) SliderChromeInk.copy(alpha = SLIDER_TRACK_ALPHA) else Color.White.copy(alpha = 0.26f),
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(10.dp))
        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = ink(0.5f), modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun ActionRow(
    bluetoothConnected: Boolean,
    lyricsOpen: Boolean,
    queueOpen: Boolean,
    shuffle: Boolean,
    repeatMode: Int,
    autoplay: Boolean,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleAutoplay: () -> Unit,
    onLyrics: () -> Unit,
    onOutput: () -> Unit,
    onQueue: () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
    val edgeInset = ((maxWidth - 44.dp * 2 - (64.dp * 3 + 2.dp)) / 4).coerceAtLeast(0.dp)
    val compactInset = ((maxWidth - 44.dp * 2 - (64.dp * 2 + 1.dp)) / 4).coerceAtLeast(0.dp)
    val closeIn = compactInset - edgeInset
    val compactness = animateFloatAsState(if (queueOpen) 0f else 1f, tween(220), label = "actionRowCompact")
    Box(Modifier.fillMaxWidth().padding(horizontal = edgeInset), contentAlignment = Alignment.Center) {
        Box(Modifier.align(Alignment.CenterStart).offset { IntOffset((closeIn.toPx() * compactness.value).roundToInt(), 0) }) {
            BottomGlyph(BitChordIcons.LyricsQuote, if (lyricsOpen) "Close lyrics" else "Lyrics", lyricsOpen, onLyrics)
        }
        AnimatedContent(
            targetState = queueOpen,
            transitionSpec = {
                (fadeIn(tween(180, delayMillis = 140)) togetherWith fadeOut(tween(140)))
                    .using(androidx.compose.animation.SizeTransform(clip = false) { _, _ -> tween(220) })
            },
            label = "playerBottomPill",
        ) { modes ->
            if (modes) {
                QueueModesPill(shuffle, repeatMode, autoplay, onToggleShuffle, onCycleRepeat, onToggleAutoplay)
            } else {
                if (bluetoothConnected) {
                    BottomGlyph(rememberVectorPainter(Icons.Rounded.Headphones), "Audio output", false, onOutput)
                } else {
                    BottomGlyph(rememberVectorPainter(BitChordIcons.AirPlay), "Audio output", false, onOutput, iconSize = AIRPLAY_GLYPH_SIZE)
                }
            }
        }
        Box(Modifier.align(Alignment.CenterEnd).offset { IntOffset(-(closeIn.toPx() * compactness.value).roundToInt(), 0) }) {
            BottomGlyph(BitChordIcons.Queue, "Up next", queueOpen, onQueue)
        }
    }
    }
}

@Composable
private fun BottomGlyph(icon: ImageVector, contentDescription: String, highlighted: Boolean, onClick: () -> Unit) =
    BottomGlyph(rememberVectorPainter(icon), contentDescription, highlighted, onClick)

@Composable
private fun BottomGlyph(icon: androidx.compose.ui.graphics.painter.Painter, contentDescription: String, highlighted: Boolean, onClick: () -> Unit, iconSize: androidx.compose.ui.unit.Dp = 26.dp) {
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
    position: () -> Long,
    onSeek: (Long) -> Unit,
    picked: Set<Int>?,
    onPick: (Int) -> Unit,
    trackKey: String = "",
    modifier: Modifier = Modifier,
) {
    var mode by remember(trackKey) { mutableStateOf<com.sound.to.haptics.bitchord.data.lyrics.LyricsTranslation.Mode?>(null) }
    var subLines by remember(trackKey) { mutableStateOf<List<String>?>(null) }
    var loadingMode by remember(trackKey) { mutableStateOf<com.sound.to.haptics.bitchord.data.lyrics.LyricsTranslation.Mode?>(null) }
    val sameLanguage = remember(trackKey) { androidx.compose.runtime.mutableStateMapOf<com.sound.to.haptics.bitchord.data.lyrics.LyricsTranslation.Mode, Boolean>() }
    val ready = state as? LyricsUi.Ready
    val synced = ready != null && ready.synced && AppSettings.state.collectAsState().value.syncedLyrics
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
            is LyricsUi.Ready -> LyricLines(if (AppSettings.state.collectAsState().value.syncedLyrics) s else s.copy(synced = false), position, onSeek, picked, onPick, subLines)
        }
        if (ready != null && picked == null) {
            Box(Modifier.align(Alignment.BottomStart).padding(bottom = 10.dp)) {
                LyricsModeDisc(
                    icon = Icons.Rounded.Language,
                    description = if (mode == com.sound.to.haptics.bitchord.data.lyrics.LyricsTranslation.Mode.ROMANIZE) "Show original lyrics" else "Romanize lyrics",
                    active = mode == com.sound.to.haptics.bitchord.data.lyrics.LyricsTranslation.Mode.ROMANIZE,
                    loading = loadingMode == com.sound.to.haptics.bitchord.data.lyrics.LyricsTranslation.Mode.ROMANIZE,
                    dimmed = sameLanguage[com.sound.to.haptics.bitchord.data.lyrics.LyricsTranslation.Mode.ROMANIZE] == true,
                ) {
                    mode = if (mode == com.sound.to.haptics.bitchord.data.lyrics.LyricsTranslation.Mode.ROMANIZE) null else com.sound.to.haptics.bitchord.data.lyrics.LyricsTranslation.Mode.ROMANIZE
                }
            }
            Box(Modifier.align(Alignment.BottomEnd).padding(bottom = 10.dp)) {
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

private fun List<com.sound.to.haptics.bitchord.data.lyrics.LyricLine>.withIntroGap(): List<com.sound.to.haptics.bitchord.data.lyrics.LyricLine> {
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
private fun CurrentLyricStrip(state: LyricsUi, position: () -> Long, durationMs: Long, songKey: String?, onOpen: () -> Unit) {
    val stripStyle = MaterialTheme.typography.titleMedium.copy(
        lineHeight = STRIP_LINE_HEIGHT,
        lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(
            alignment = androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center,
            trim = androidx.compose.ui.text.style.LineHeightStyle.Trim.None,
        ),
    )
    val introLine = remember(songKey) { LYRICS_INTRO_LINES.random() }
    val loadingLine = remember(songKey) { LYRICS_LOADING_LINES.random() }
    Box(Modifier.fillMaxWidth().offset(y = 6.dp)) {
        when (state) {
            LyricsUi.Loading -> Text(
                loadingLine,
                style = MaterialTheme.typography.titleMedium,
                color = ink(0.55f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(vertical = 4.dp),
            )
            LyricsUi.Unavailable -> LyricsUnavailableLine(songKey)
            is LyricsUi.Ready -> if (!state.synced) {
                StripRow(rtl = false, instrumental = true, onOpen = onOpen) {
                    Text("Open lyrics", style = stripStyle, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            } else {
                val lines = remember(state.lines) { state.lines.withIntroGap() }
                val index by remember(lines) { derivedStateOf { LyricsRepository.activeIndex(lines, position()) } }
                val current = lines.getOrNull(index)
                val instrumental = current == null || current.text.isEmpty()
                val firstSung = remember(lines) { lines.indexOfFirst { it.text.isNotEmpty() } }
                val intro = instrumental && firstSung >= 0 && index < firstSung
                val text = when {
                    intro -> introLine
                    instrumental -> "Instrumental"
                    else -> current.text
                }
                val rtl = readsRightToLeft(listOf(text))
                StripRow(rtl = rtl, instrumental = instrumental, onOpen = onOpen) {
                    AnimatedContent(
                        targetState = Triple(index, current, text),
                        transitionSpec = {
                            val ease = androidx.compose.animation.core.FastOutSlowInEasing
                            slideInVertically(tween(340, easing = ease)) { (it * 0.35f).toInt() } togetherWith
                                (fadeOut(tween(340, easing = ease)) + slideOutVertically(tween(340, easing = ease)) { -(it * 0.35f).toInt() })
                        },
                        label = "currentLyric",
                    ) { (itemIndex, item, itemText) ->
                        val itemInstrumental = item == null || item.text.isEmpty()
                        var boxWidth by remember { mutableStateOf(0) }
                        var textWidth by remember { mutableStateOf(0) }
                        val start = lines.getOrNull(itemIndex)?.timeMs ?: 0L
                        val end = lines.getOrNull(itemIndex + 1)?.timeMs ?: durationMs.takeIf { it > start } ?: (start + 4_000L)
                        Box(
                            Modifier
                                .clipToBounds()
                                .onSizeChanged { boxWidth = it.width },
                        ) {
                            val stripModifier = Modifier
                                    .wrapContentWidth(Alignment.Start, unbounded = true)
                                    .onSizeChanged { textWidth = it.width }
                                    .graphicsLayer {
                                        if (itemInstrumental) return@graphicsLayer
                                        val span = (end - start).toFloat()
                                        val fade = (span * LYRIC_FADE_FRACTION).coerceIn(LYRIC_FADE_MIN_MS, LYRIC_FADE_MAX_MS)
                                        alpha = 0.78f * ((end - position()).toFloat() / fade).coerceIn(0f, 1f)
                                        val overflow = (textWidth - boxWidth).coerceAtLeast(0)
                                        if (overflow > 0) {
                                            val hold = span * 0.15f
                                            val t = ((position() - start - hold) / (span - fade - hold * 2f).coerceAtLeast(1f)).coerceIn(0f, 1f)
                                            val eased = t * t * (3f - 2f * t)
                                            translationX = (if (rtl) 1f else -1f) * overflow * eased
                                        }
                                    }
                            val stripTimed = item?.timed
                            if (stripTimed != null && !itemInstrumental) {
                                SweptLyricText(
                                    itemText,
                                    stripTimed,
                                    position,
                                    stripStyle.forLyrics(rtl).forScript(itemText),
                                    dimAlpha = UNSUNG_ALPHA_STRIP,
                                    maxLines = 1,
                                    softWrap = false,
                                    feather = false,
                                    modifier = stripModifier,
                                )
                            } else {
                                Text(
                                    itemText,
                                    style = stripStyle.forLyrics(rtl && !itemInstrumental).forScript(itemText),
                                    color = if (itemInstrumental) Color.White.copy(alpha = 0.5f) else Color.White,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = stripModifier,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StripRow(rtl: Boolean, instrumental: Boolean, onOpen: () -> Unit, content: @Composable () -> Unit) {
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.ui.platform.LocalLayoutDirection provides if (rtl) androidx.compose.ui.unit.LayoutDirection.Rtl else androidx.compose.ui.unit.LayoutDirection.Ltr,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onOpen)
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (instrumental) {
                Icon(BitChordIcons.Instrumental, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
            }
            Box(Modifier.weight(1f, fill = false)) { content() }
            Spacer(Modifier.width(6.dp))
            Icon(
                BitChordIcons.ChevronRight,
                contentDescription = null,
                tint = ink(0.5f),
                modifier = Modifier.size(14.dp).graphicsLayer { if (rtl) scaleX = -1f },
            )
        }
    }
}

@Composable
private fun LyricsUnavailableLine(songKey: String?) {
    var visible by remember(songKey) { mutableStateOf(true) }
    LaunchedEffect(songKey) { delay(5_000L); visible = false }
    val alpha by animateFloatAsState(if (visible) 0.55f else 0f, tween(900), label = "lyricsUnavailable")
    Text(
        "Lyrics not available",
        style = MaterialTheme.typography.titleMedium,
        color = Color.White,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(vertical = 4.dp).graphicsLayer { this.alpha = alpha },
    )
}

@Composable
private fun LyricLines(state: LyricsUi.Ready, position: () -> Long, onSeek: (Long) -> Unit, picked: Set<Int>?, onPick: (Int) -> Unit, subLines: List<String>? = null) {
    val listState = rememberLazyListState()
    val lines = remember(state.lines, state.synced) { if (state.synced) state.lines.withIntroGap() else state.lines }
    val blurUnfocused = AppSettings.state.collectAsState().value.let { it.lyricsBlur && !it.reduceDynamicBlur }
    val active by remember(state) {
        derivedStateOf { if (state.synced) LyricsRepository.activeIndex(lines, position()) else -1 }
    }
    val scrollTarget by remember(state) {
        derivedStateOf { if (state.synced) LyricsRepository.activeIndex(lines, position() + SCROLL_LEAD_MS) else -1 }
    }
    var userScrolledAt by remember { mutableLongStateOf(0L) }
    var autoScrolling by remember { mutableStateOf(false) }
    var userScrolling by remember { mutableStateOf(false) }
    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) {
            if (!autoScrolling) {
                userScrolling = true
                userScrolledAt = System.currentTimeMillis()
            }
        } else if (userScrolling) {
            userScrolling = false
            userScrolledAt = System.currentTimeMillis()
        }
    }
    val density = LocalDensity.current
    val anchorPx = with(density) { 96.dp.roundToPx() }
    var placed by remember(state) { mutableStateOf(false) }
    LaunchedEffect(scrollTarget, userScrolledAt, picked == null) {
        val target = scrollTarget
        if (!state.synced || target < 0 || picked != null) return@LaunchedEffect
        if (!placed) { listState.scrollToItem(target, -anchorPx); placed = true; return@LaunchedEffect }
        val wait = LYRICS_RESUME_MS - (System.currentTimeMillis() - userScrolledAt)
        if (wait > 0) delay(wait)
        if (userScrolling) return@LaunchedEffect
        autoScrolling = true
        try {
            val visible = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == target }
            if (visible != null) {
                listState.animateScrollBy((visible.offset - anchorPx).toFloat(), tween(if (wait > 0) 900 else LYRIC_SCROLL_MS, easing = LYRIC_EASING))
            } else {
                listState.animateScrollToItem(target, -anchorPx)
            }
        } finally {
            autoScrolling = false
        }
    }
    val intro = remember(state) { Animatable(0f) }
    LaunchedEffect(state) { intro.animateTo(1f, tween(900, easing = LinearEasing)) }
    val introFrom = remember(state) { (active - 1).coerceAtLeast(0) }
    val rtl = remember(lines) { readsRightToLeft(lines.map { it.text }) }
    val style = if (state.synced) {
        MaterialTheme.typography.headlineLarge.copy(fontSize = 34.sp, lineHeight = 41.sp, fontWeight = FontWeight.W800)
    } else {
        MaterialTheme.typography.headlineMedium.copy(fontSize = 30.sp, lineHeight = 38.sp, fontWeight = FontWeight.W800)
    }.forLyrics(rtl)
    Column(Modifier.fillMaxSize()) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxWidth().weight(1f).fadingEdges(),
        contentPadding = PaddingValues(top = 30.dp, bottom = 420.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        itemsIndexed(lines, key = { i, _ -> i }) { index, line ->
            if (line.text.isEmpty()) {
                GapDotsRow(
                    start = line.timeMs,
                    until = lines.getOrNull(index + 1)?.timeMs ?: (line.timeMs + MIN_GAP_MS),
                    active = state.synced && index == active,
                    position = position,
                    rtl = rtl,
                )
                return@itemsIndexed
            }
            val distance = if (active < 0) 0 else abs(index - active)
            val targetAlpha = when {
                !state.synced -> 0.95f
                index == active -> 1f
                else -> LINE_FALLOFF_ALPHA[distance.coerceAtMost(LINE_FALLOFF_ALPHA.lastIndex)]
            }
            val alpha by animateFloatAsState(targetAlpha, tween(400, easing = LYRIC_EASING), label = "lyricAlpha")
            val scale by animateFloatAsState(
                if (!state.synced || index == active) 1f else 0.98f,
                tween(400, easing = LYRIC_EASING),
                label = "lyricScale",
            )
            val rise = (index - introFrom).coerceIn(0, 8)
            val lag = remember { Animatable(0f) }
            LaunchedEffect(scrollTarget) {
                val step = index - scrollTarget
                if (!state.synced || scrollTarget < 0 || step !in 1..STAGGER_STEPS) return@LaunchedEffect
                lag.snapTo(1f)
                delay((step * STAGGER_FRACTION * LYRIC_SCROLL_MS).toLong())
                lag.animateTo(0f, tween(LYRIC_SETTLE_MS, easing = LYRIC_EASING))
            }
            val picking = picked != null
            val isPicked = picked?.contains(index) == true
            val blur = if (!picking && blurUnfocused && state.synced && index != active) LINE_FALLOFF_BLUR[distance.coerceAtMost(LINE_FALLOFF_BLUR.lastIndex)] else 0.dp
            val card by animateFloatAsState(if (!picking) 0f else if (isPicked) 0.2f else 0.07f, tween(260), label = "pickCard")
            val pickAlpha by animateFloatAsState(if (!picking || isPicked) 1f else 0.42f, tween(260), label = "pickAlpha")
            val sub = subLines?.getOrNull(index)?.takeIf { it.isNotBlank() }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        val t = ((intro.value * 900f - rise * 60f) / 420f).coerceIn(0f, 1f)
                        val eased = LYRIC_EASING.transform(t)
                        this.alpha = (if (picking) 1f else alpha) * eased * pickAlpha
                        translationY = (1f - eased) * 28.dp.toPx() + lag.value * STAGGER_LIFT.toPx()
                        scaleX = scale
                        scaleY = scale
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(if (rtl) 1f else 0f, 0.5f)
                    }
                    .then(if (blur > 0.dp) Modifier.blur(blur) else Modifier)
                    .clip(RoundedCornerShape(if (picking) 18.dp else 10.dp))
                    .background(Color.White.copy(alpha = card))
                    .combinedClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { if (picking) onPick(index) else if (state.synced) onSeek(line.timeMs) },
                        onLongClick = { if (!picking) onPick(index) },
                    )
                    .padding(horizontal = if (picking) 14.dp else 0.dp, vertical = 10.dp),
            ) {
                val timed = line.timed
                if (timed != null && state.synced && index == active && !picking) {
                    SweptLyricText(line.text, timed, position, style.forScript(line.text), dimAlpha = UNSUNG_ALPHA, fill = true, glow = true, modifier = Modifier.fillMaxWidth())
                } else {
                    Text(line.text, style = style.forScript(line.text), color = Color.White, modifier = Modifier.fillMaxWidth())
                }
                androidx.compose.animation.AnimatedVisibility(
                    visible = sub != null,
                    enter = fadeIn(tween(460)) + androidx.compose.animation.expandVertically(tween(460, easing = LYRIC_EASING)),
                    exit = fadeOut(tween(260)) + androidx.compose.animation.shrinkVertically(tween(260)),
                ) {
                    Text(
                        sub.orEmpty(),
                        style = style.copy(fontSize = 20.sp, lineHeight = 25.sp, fontWeight = FontWeight.W600, textDirection = androidx.compose.ui.text.style.TextDirection.Content),
                        color = ink(0.85f),
                        modifier = Modifier.fillMaxWidth().offset(y = (-2).dp),
                    )
                }
            }
        }
        item(key = "source") {
            Text(
                "Lyrics from ${state.source}" + if (state.synced) " · synced" else "",
                style = MaterialTheme.typography.labelMedium.copy(textAlign = if (rtl) TextAlign.Right else TextAlign.Left),
                color = ink(0.45f),
                modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
            )
        }
    }
    }
}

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

@Composable
private fun QueuePanel(
    queue: List<BitChordSongItem>,
    currentVideoId: String?,
    isPlaying: Boolean,
    playingFrom: String?,
    autoplayTracks: List<BitChordSongItem>,
    autoplay: Boolean,
    onJumpTo: (Int) -> Unit,
    onMove: (Int, Int) -> Unit,
    onRemove: (Int) -> Unit,
    onPlayAutoplay: (Int) -> Unit,
    onRemoveAutoplay: (Int) -> Unit,
    onMoveAutoplay: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentIndex = queue.indexOfFirst { it.videoId == currentVideoId }
    val history = if (AppSettings.state.collectAsState().value.showQueueHistory && currentIndex > 0) {
        (maxOf(0, currentIndex - 25) until currentIndex).toList()
    } else {
        emptyList()
    }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = if (history.isEmpty()) 0 else history.size + 1)
    val rowKeys = remember(queue) {
        val seen = HashMap<String, Int>()
        queue.map { s -> val n = seen.merge(s.videoId, 1, Int::plus) ?: 1; "q_${s.videoId}#$n" }
    }
    val autoKeys = remember(autoplayTracks) { autoplayTracks.mapIndexed { i, s -> "a_${s.videoId}#$i" } }
    val upcoming = if (currentIndex >= 0) (currentIndex + 1 until queue.size).toList() else queue.indices.toList()
    val queueDrag = rememberRowDrag(onMove)
    val autoDrag = rememberRowDrag(onMoveAutoplay)

    Column(modifier) {
        Text("Queue", style = MaterialTheme.typography.titleLarge, color = Color.White, modifier = Modifier.padding(top = 4.dp))
        Spacer(Modifier.height(4.dp))
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize().fadingEdges(), contentPadding = PaddingValues(bottom = 24.dp)) {
            if (history.isNotEmpty()) {
                item(key = "h_history") { QueueHeading("Previously played", Modifier.padding(top = 12.dp, bottom = 6.dp)) }
                items(history, key = { "hist_" + rowKeys[it] }) { index ->
                    QueueRow(queue[index], isCurrent = false, playing = false, onClick = { onJumpTo(index) }, onRemove = { onRemove(index) }, modifier = Modifier.alpha(0.6f))
                }
            }
            if (currentIndex >= 0) {
                item(key = "h_now") { QueueHeading("Now playing", Modifier.padding(top = 12.dp, bottom = 6.dp)) }
                item(key = rowKeys[currentIndex]) {
                    QueueRow(queue[currentIndex], isCurrent = true, playing = isPlaying, onClick = { onJumpTo(currentIndex) }, onRemove = { onRemove(currentIndex) })
                }
            }
            if (upcoming.isNotEmpty()) {
                item(key = "h_next") {
                    QueueHeading(playingFrom?.takeIf { it.isNotBlank() }?.let { "Next from $it" } ?: "Up next", Modifier.padding(top = 16.dp, bottom = 6.dp))
                }
                items(upcoming, key = { rowKeys[it] }) { index ->
                    QueueRow(
                        queue[index],
                        isCurrent = false,
                        playing = false,
                        onClick = { onJumpTo(index) },
                        onRemove = { onRemove(index) },
                        drag = queueDrag,
                        dragIndex = index,
                        bounds = currentIndex + 1..queue.lastIndex,
                        modifier = if (queueDrag.held == index) Modifier else Modifier.animateItem(),
                    )
                }
            }
            if (autoplay || autoplayTracks.isNotEmpty()) {
                item(key = "h_autoplay") { AutoplayHeading(hasTracks = autoplayTracks.isNotEmpty()) }
                items(autoplayTracks.indices.toList(), key = { autoKeys[it] }) { index ->
                    QueueRow(
                        autoplayTracks[index],
                        isCurrent = false,
                        playing = false,
                        onClick = { onPlayAutoplay(index) },
                        onRemove = { onRemoveAutoplay(index) },
                        drag = autoDrag,
                        dragIndex = index,
                        bounds = 0..autoplayTracks.lastIndex,
                        modifier = if (autoDrag.held == index) Modifier else Modifier.animateItem(),
                    )
                }
            }
        }
    }
}

private class RowDrag(val onMove: (Int, Int) -> Unit) {
    var held by mutableStateOf<Int?>(null)
    var offset by mutableFloatStateOf(0f)
    var rowHeight = 1f
}

@Composable
private fun rememberRowDrag(onMove: (Int, Int) -> Unit): RowDrag {
    val latest by rememberUpdatedState(onMove)
    return remember { RowDrag { a, b -> latest(a, b) } }
}

@Composable
private fun QueueHeading(title: String, modifier: Modifier = Modifier) {
    Text(title, style = MaterialTheme.typography.titleMedium, color = ink(0.75f), modifier = modifier.fillMaxWidth())
}

@Composable
private fun AutoplayHeading(hasTracks: Boolean) {
    Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(BitChordIcons.Infinity, contentDescription = null, tint = ink(0.75f), modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Column {
            Text("AutoPlay", style = MaterialTheme.typography.titleMedium, color = Color.White)
            Text(
                if (hasTracks) "Similar music, selected to play next" else "Similar music will play when the queue ends",
                style = MaterialTheme.typography.bodyMedium,
                color = ink(0.55f),
            )
        }
    }
}

@Composable
private fun QueueRow(
    song: BitChordSongItem,
    isCurrent: Boolean,
    playing: Boolean,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    drag: RowDrag? = null,
    dragIndex: Int = -1,
    bounds: IntRange = IntRange.EMPTY,
) {
    val tap = rememberTap()
    val lifted = drag != null && drag.held == dragIndex
    Row(
        modifier
            .fillMaxWidth()
            .onSizeChanged { if (drag != null) drag.rowHeight = it.height.toFloat().coerceAtLeast(1f) }
            .graphicsLayer {
                if (lifted) translationY = drag.offset
                shadowElevation = if (lifted) 12.dp.toPx() else 0f
                shape = RoundedCornerShape(8.dp)
                clip = lifted
            }
            .clip(RoundedCornerShape(8.dp))
            .background(if (lifted) Color.White.copy(alpha = 0.10f) else Color.Transparent)
            .clickable { tap(); onClick() }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (drag != null) {
            Icon(
                Icons.Rounded.DragHandle,
                contentDescription = "Drag to reorder",
                tint = ink(0.4f),
                modifier = Modifier
                    .size(20.dp)
                    .offset(x = (-4).dp)
                    .pointerInput(dragIndex, bounds) {
                        detectDragGestures(
                            onDragStart = { tap(); drag.held = dragIndex; drag.offset = 0f },
                            onDragEnd = { drag.held = null; drag.offset = 0f },
                            onDragCancel = { drag.held = null; drag.offset = 0f },
                            onDrag = { change, amount ->
                                change.consume()
                                val from = drag.held ?: return@detectDragGestures
                                drag.offset += amount.y
                                if (drag.offset > drag.rowHeight / 2 && from + 1 in bounds) {
                                    drag.onMove(from, from + 1); drag.held = from + 1; drag.offset -= drag.rowHeight
                                } else if (drag.offset < -drag.rowHeight / 2 && from - 1 in bounds) {
                                    drag.onMove(from, from - 1); drag.held = from - 1; drag.offset += drag.rowHeight
                                }
                            },
                        )
                    },
            )
            Spacer(Modifier.width(4.dp))
        }
        BcArtwork(song.thumbnailUrl, px = 226, shape = RoundedCornerShape(6.dp), border = false, modifier = Modifier.size(44.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(song.title, style = MaterialTheme.typography.titleMedium, color = if (isCurrent) Color.White else Color.White.copy(alpha = 0.92f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(song.artist, style = MaterialTheme.typography.bodyMedium, color = ink(0.55f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (isCurrent) {
            if (playing) PlayingBars(Color.White, Modifier.size(18.dp)) else Icon(Icons.Rounded.GraphicEq, contentDescription = "Now playing", tint = Color.White, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
        }
        Box(Modifier.size(32.dp).clip(CircleShape).clickable { tap(); onRemove() }, contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Close, contentDescription = "Remove from queue", tint = ink(0.55f), modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun QueueModesPill(
    shuffle: Boolean,
    repeatMode: Int,
    autoplay: Boolean,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleAutoplay: () -> Unit,
) {
    Row(
        Modifier.height(44.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PillSegment(BitChordIcons.Shuffle, null, if (shuffle) "Shuffle on" else "Shuffle off", shuffle, onToggleShuffle)
        PillDivider()
        val one = repeatMode == com.sound.to.haptics.bitchord.playback.RepeatModes.ONE
        PillSegment(
            if (one) null else BitChordIcons.Repeat,
            if (one) "1" else null,
            when (repeatMode) { com.sound.to.haptics.bitchord.playback.RepeatModes.ONE -> "Repeat one"; com.sound.to.haptics.bitchord.playback.RepeatModes.ALL -> "Repeat all"; else -> "Repeat off" },
            repeatMode != com.sound.to.haptics.bitchord.playback.RepeatModes.OFF,
            onCycleRepeat,
        )
        PillDivider()
        PillSegment(BitChordIcons.Infinity, null, if (autoplay) "AutoPlay on" else "AutoPlay off", autoplay, onToggleAutoplay)
    }
}

@Composable
private fun PillDivider() = Box(Modifier.width(1.dp).fillMaxHeight().background(Color.White.copy(alpha = 0.20f)))

@Composable
private fun PillSegment(icon: ImageVector?, label: String?, description: String, highlighted: Boolean, onClick: () -> Unit) {
    val tap = rememberTap()
    Box(
        Modifier
            .width(64.dp)
            .fillMaxHeight()
            .background(if (highlighted) Color.White.copy(alpha = 0.14f) else Color.Transparent)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { tap(); onClick() }
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        val tint = if (highlighted) Color.White else Color.White.copy(alpha = 0.75f)
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
        } else {
            Text(label.orEmpty(), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = tint)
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

@Composable
private fun HapticsMenu(
    sensitivity: Float,
    onSensitivity: (Float) -> Unit,
    transientPlaying: Boolean,
    transientApplying: Boolean,
    onRebuild: () -> Unit,
) {
    val transient = AppSettings.state.collectAsState().value.hapticEngine == HapticEngine.TRANSIENT
    Column(Modifier.fillMaxWidth()) {
        Text(
            "Haptics",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
        )
        Text(
            if (transient) "Transient engine · sharp taps on every hit" else "Continuous engine · smooth texture",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 6.dp),
        )
        com.sound.to.haptics.ui.apple.AppleSliderRow(
            title = "Intensity",
            subtitle = "Haptic channel strength",
            icon = Icons.Rounded.Vibration,
            valueText = "${(sensitivity * 100).roundToInt()}%",
            value = sensitivity,
            onValueChange = onSensitivity,
        )
        if (transient) {
            com.sound.to.haptics.ui.apple.AppleDivider()
            com.sound.to.haptics.ui.TransientMixerSection(ready = transientPlaying, applying = transientApplying)
        }
        Spacer(Modifier.height(10.dp))
        com.sound.to.haptics.ui.apple.ApplePillButton(
            "Rebuild Haptic Track",
            onClick = onRebuild,
            icon = Icons.Rounded.Refresh,
            filled = false,
            height = 46.dp,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        )
    }
}

private fun convertStages(stems: Boolean) = if (stems) {
    listOf(
        ConvertStage.DOWNLOADING to "Preparing audio",
        ConvertStage.BUILDING to "Encoding song",
        ConvertStage.SEPARATING to "Isolating drums and bass",
    )
} else {
    listOf(
        ConvertStage.DOWNLOADING to "Preparing audio",
        ConvertStage.BUILDING to "Generating haptic track",
        ConvertStage.SEPARATING to "Separating instruments",
    )
}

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
            val context = androidx.compose.ui.platform.LocalContext.current
            val stems = remember {
                AppSettings.state.value.hapticEngine == HapticEngine.TRANSIENT &&
                    com.sound.to.haptics.haptics.stems.StemModel.isReady(context)
            }
            val stages = convertStages(stems || state.stage == ConvertStage.SEPARATING)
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
                stages.filter { it.first != ConvertStage.SEPARATING || stems || state.stage == ConvertStage.SEPARATING }.forEach { (stage, label) ->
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
) {
    val tap = rememberTap()
    val shape = RoundedCornerShape(percent = 50)
    val sheet = com.sound.to.haptics.ui.motion.LocalPlayerSheet.current
    Box(
        modifier
            .fillMaxWidth()
            .height(62.dp)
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
        Row(
            Modifier.fillMaxSize().padding(start = 12.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BcArtwork(item.thumbnailUrl, px = 226, shape = RoundedCornerShape(8.dp), modifier = Modifier.size(40.dp).playerSheetSource(sheet, 8.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(item.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (converting) "Building haptics…" else item.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (converting) GlassAccentRed else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                if (isBuffering || converting) {
                    if (converting) com.sound.to.haptics.ui.apple.AppleProgressRing(progress, MaterialTheme.colorScheme.onBackground, Modifier.size(22.dp))
                    else com.sound.to.haptics.ui.apple.AppleSpinner(MaterialTheme.colorScheme.onBackground, Modifier.size(22.dp))
                } else {
                    val interaction = remember { MutableInteractionSource() }
                    Icon(
                        painterResource(if (isPlaying) R.drawable.bc_player_pause else R.drawable.bc_player_play),
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier
                            .size(32.dp)
                            .pressScale(interaction, 0.85f)
                            .clickable(interactionSource = interaction, indication = null) { tap(); onPlayPause() },
                    )
                }
            }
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

@Composable
private fun GapDotsRow(start: Long, until: Long, active: Boolean, position: () -> Long, rtl: Boolean) {
    val swell by animateFloatAsState(
        if (active) 1f else 0f,
        tween(if (active) 400 else 350, easing = LYRIC_EASING),
        label = "gapSwell",
    )
    Box(
        Modifier.fillMaxWidth().height((GAP_ROW_HEIGHT + GAP_ROW_SPACING) * swell).clipToBounds(),
        contentAlignment = if (rtl) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        androidx.compose.foundation.Canvas(
            Modifier
                .padding(vertical = 10.dp)
                .size(width = GAP_DOT_SIZE * GAP_DOTS + GAP_DOT_GAP * (GAP_DOTS - 1), height = GAP_DOT_SIZE)
                .graphicsLayer {
                    val grow = GAP_REST_SCALE + (1f - GAP_REST_SCALE) * swell
                    scaleX = grow
                    scaleY = grow
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(if (rtl) 1f else 0f, 0.5f)
                    alpha = swell
                },
        ) {
            val through = ((position() - start).toFloat() / (until - start).coerceAtLeast(1L)).coerceIn(0f, 1f)
            val radius = GAP_DOT_SIZE.toPx() / 2f
            val stride = (GAP_DOT_SIZE + GAP_DOT_GAP).toPx()
            drawIntoCanvas { canvas ->
                repeat(GAP_DOTS) { dot ->
                    val lit = (through * GAP_DOTS - dot).coerceIn(0f, 1f)
                    val slot = if (rtl) GAP_DOTS - 1 - dot else dot
                    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                        color = android.graphics.Color.argb(((GAP_DOT_REST + (1f - GAP_DOT_REST) * lit) * 255).toInt(), 255, 255, 255)
                        val soft = radius * 0.45f * (1f - lit)
                        if (soft > 0.5f) maskFilter = android.graphics.BlurMaskFilter(soft, android.graphics.BlurMaskFilter.Blur.NORMAL)
                    }
                    canvas.nativeCanvas.drawCircle(radius + slot * stride, size.height / 2f, radius, paint)
                }
            }
        }
    }
}

private val TITLE_ROW_HEIGHT = 60.dp
private val ART_TITLE_GAP = 20.dp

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
