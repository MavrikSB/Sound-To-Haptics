package com.sound.to.haptics.ui.lockscreen

import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.text.format.DateFormat
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChangeIgnoreConsumed
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.composables.sfsymbols.SfSymbols
import com.composables.sfsymbols.monochrome.SFFlashlightOffFill
import com.composables.sfsymbols.monochrome.SFFlashlightOnFill
import com.sound.to.haptics.R
import com.sound.to.haptics.bitchord.BitChordSongItem
import com.sound.to.haptics.bitchord.BitChordViewModel
import com.sound.to.haptics.bitchord.data.lyrics.LyricsRepository
import com.sound.to.haptics.bitchord.data.lyrics.LyricsResult
import com.sound.to.haptics.bitchord.data.lyrics.bc.LyricLine
import com.sound.to.haptics.bitchord.data.model.LikeStatus
import com.sound.to.haptics.bitchord.playback.PlayerPrefs
import com.sound.to.haptics.settings.AppSettings
import com.sound.to.haptics.ui.apple.AppleSpinner
import com.sound.to.haptics.ui.bitchord.BitChordIcons
import com.sound.to.haptics.ui.bitchord.BottomGlyph
import com.sound.to.haptics.ui.bitchord.BrightChromeInk
import com.sound.to.haptics.ui.bitchord.FullArtworkBlurBackdrop
import com.sound.to.haptics.ui.bitchord.MotionArtworkVideo
import com.sound.to.haptics.ui.bitchord.PlayPauseGlyph
import com.sound.to.haptics.ui.bitchord.SliderChromeInk
import com.sound.to.haptics.ui.bitchord.ThinSlider
import com.sound.to.haptics.ui.bitchord.TransportGlyph
import com.sound.to.haptics.ui.bitchord.VibrantChromeInk
import com.sound.to.haptics.ui.bitchord.additiveChrome
import com.sound.to.haptics.ui.bitchord.artworkAt
import com.sound.to.haptics.ui.bitchord.basicMarqueeCompat
import com.sound.to.haptics.ui.bitchord.lyrics.LyricPlayhead
import com.sound.to.haptics.ui.bitchord.lyrics.LyricsPanel
import com.sound.to.haptics.ui.bitchord.lyrics.PlaybackPosition
import com.sound.to.haptics.ui.bitchord.lyrics.bcLines
import com.sound.to.haptics.ui.bitchord.rememberFullArtworkBlurImage
import com.sound.to.haptics.ui.bitchord.rememberMotionArtwork
import com.sound.to.haptics.ui.bitchord.rememberPlayerSkipMotion
import com.sound.to.haptics.ui.bitchord.rememberSmoothPosition
import com.sound.to.haptics.ui.bitchord.rememberTap
import com.sound.to.haptics.ui.bitchord.vibrantChrome
import com.sound.to.haptics.ui.bitchord.withIntroGap
import com.sound.to.haptics.ui.formatBitChordTime
import com.sound.to.haptics.ui.liquid.backdrop.Backdrop
import com.sound.to.haptics.ui.liquid.backdrop.backdrops.layerBackdrop
import com.sound.to.haptics.ui.liquid.backdrop.backdrops.rememberLayerBackdrop
import com.sound.to.haptics.ui.liquid.backdrop.drawBackdrop
import com.sound.to.haptics.ui.liquid.backdrop.effects.blur
import com.sound.to.haptics.ui.liquid.isLiquidGlassSupported
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val ART_FADE_FRACTION = 0.42f

private const val ART_TOP_FADE_FRACTION = 0.2f

private fun artTop(cardTop: Dp, screen: Dp, art: Dp): Dp {
    val centre = if (cardTop > 0.dp) cardTop / 2 else screen / 2
    return (centre - art / 2).coerceIn(0.dp, (screen - art).coerceAtLeast(0.dp))
}

private val LYRICS_SIDE_PADDING = 26.dp

private val LYRICS_FADE_TOP = 120.dp
private val LYRICS_FADE_BOTTOM = 80.dp

private val UNLOCK_DISTANCE = 110.dp

private const val UNLOCK_FLING_DP_S = 900f

private val CardShape = RoundedCornerShape(30.dp)

@Composable
internal fun LockScreenPlayer(
    model: BitChordViewModel,
    unlockCancels: Int,
    onUnlock: () -> Unit,
    torchAvailable: Boolean,
    torchOn: Boolean,
    onToggleTorch: () -> Unit,
    onOpenApp: () -> Unit,
) {
    val settings by AppSettings.state.collectAsStateWithLifecycle()
    val largeClock = settings.lockScreenLargeClock
    val ui by model.uiState.collectAsStateWithLifecycle()
    val converting by model.convertState.collectAsStateWithLifecycle()
    val connection = ui.connection
    val song = connection.currentItem
    val queue = ui.browse.queue
    val queueIndex = queue.indexOfFirst { it.videoId == song?.videoId }
    val hasNext = queueIndex in queue.indices && (queueIndex < queue.lastIndex || ui.browse.repeatMode != 0 || ui.browse.autoplay)
    val position = remember { PlaybackPosition() }
    val lyricsOffset by PlayerPrefs.lyricsOffsetMs.collectAsStateWithLifecycle()
    LaunchedEffect(connection.positionMs, connection.isPlaying, lyricsOffset) {
        position.report(connection.positionMs + lyricsOffset, System.nanoTime(), connection.isPlaying)
    }

    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val touchSlop = LocalViewConfiguration.current.touchSlop
    val lift = remember { Animatable(0f) }
    val unlockPx = with(density) { UNLOCK_DISTANCE.toPx() }
    var unlocking by remember { mutableStateOf(false) }

    var cardTop by remember { mutableStateOf(0.dp) }

    var lyricsOpen by remember { mutableStateOf(LockScreenController.lyricsOpen) }
    val toggleLyrics = {
        lyricsOpen = !lyricsOpen
        LockScreenController.lyricsOpen = lyricsOpen
    }

    LaunchedEffect(unlockCancels) {
        if (unlockCancels == 0) return@LaunchedEffect
        unlocking = false
        lift.animateTo(0f, spring(dampingRatio = 0.82f, stiffness = 380f))
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(unlockPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (unlocking) return@awaitEachGesture
                    val velocity = VelocityTracker()
                    velocity.addPosition(down.uptimeMillis, down.position)
                    var dx = 0f
                    var dy = 0f
                    var claimed = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        if (!claimed && change.isConsumed) return@awaitEachGesture
                        val delta = change.positionChangeIgnoreConsumed()
                        dx += delta.x
                        dy += delta.y
                        velocity.addPosition(change.uptimeMillis, change.position)
                        if (!claimed && -dy > touchSlop && abs(dy) > abs(dx) * 1.2f) claimed = true
                        if (claimed) {
                            change.consume()
                            scope.launch { lift.snapTo(dy.coerceAtMost(0f)) }
                        }
                    }
                    if (!claimed) return@awaitEachGesture
                    val flingUp = -velocity.calculateVelocity().y / density.density > UNLOCK_FLING_DP_S
                    if (-lift.value >= unlockPx || flingUp) {
                        unlocking = true
                        scope.launch { lift.animateTo(-size.height * 0.22f, tween(220, easing = FastOutSlowInEasing)) }
                        onUnlock()
                    } else {
                        scope.launch { lift.animateTo(0f, spring(dampingRatio = 0.82f, stiffness = 420f)) }
                    }
                }
            },
    ) {
        val width = maxWidth
        val height = maxHeight
        val heightPx = constraints.maxHeight.toFloat()
        val liftShare = { (-lift.value / (heightPx * 0.35f)).coerceIn(0f, 1f) }

        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = lift.value
                    alpha = 1f - liftShare() * 0.75f
                },
        ) {
            if (song != null) {
                val scopeForSwipe = rememberCoroutineScope()
                val swipe = remember(scopeForSwipe) { SongInfoTransition(scopeForSwipe) }
                SideEffect { swipe.observe(song) }
                DisposableEffect(swipe) { onDispose { swipe.clear() } }
                val liveSong = rememberUpdatedState(song)
                Box(
                    Modifier
                        .fillMaxSize()
                        .lockScreenTrackSwipe(
                            swipe = swipe,
                            song = song,
                            queue = queue,
                            queueIndex = queueIndex,
                            hasPrevious = queueIndex > 0,
                            hasNext = queueIndex in 0 until queue.lastIndex,
                            currentSong = { liveSong.value },
                            onPrevious = { model.seekToQueueItem(queueIndex - 1) },
                            onNext = model::skipNext,
                        ),
                ) {
                    LockScreenSleeve(
                        song = song,
                        isPlaying = connection.isPlaying,
                        width = width,
                        height = height,
                        largeClock = largeClock,
                        lyricsOpen = lyricsOpen,
                        cardTop = cardTop,
                    ) { backdrop ->
                        LockScreenChrome(
                            song = song,
                            model = model,
                            isPlaying = connection.isPlaying,
                            isLoading = connection.isBuffering || converting.active,
                            positionMs = connection.positionMs,
                            position = position,
                            durationMs = connection.durationMs,
                            lyricsOffsetMs = lyricsOffset.toLong(),
                            hasNext = hasNext,
                            lyricsOpen = lyricsOpen,
                            onToggleLyrics = toggleLyrics,
                            backdrop = backdrop,
                            largeClock = largeClock,
                            quickActions = settings.lockScreenQuickActions,
                            torchAvailable = torchAvailable,
                            torchOn = torchOn,
                            onToggleTorch = onToggleTorch,
                            onOpenApp = onOpenApp,
                            onCardTop = { cardTop = it },
                            swipe = swipe,
                        )
                    }
                }
            } else {
                LockScreenClock(largeClock, backdrop = null, Modifier.align(Alignment.TopCenter).padding(top = clockTop()))
            }
        }

        HomeIndicator(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp)
                .graphicsLayer { translationY = lift.value * 0.4f },
        )
    }
}

@Composable
private fun clockTop(): Dp =
    WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 42.dp

@Composable
private fun LockScreenSleeve(
    song: BitChordSongItem,
    isPlaying: Boolean,
    width: Dp,
    height: Dp,
    largeClock: Boolean,
    lyricsOpen: Boolean,
    cardTop: Dp,
    chrome: @Composable (backdrop: Backdrop) -> Unit,
) {
    val context = LocalContext.current
    val backdrop = rememberLayerBackdrop()
    val artworkUrl = song.thumbnailUrl
    val blur = rememberFullArtworkBlurImage(artworkUrl)
    val settings by AppSettings.state.collectAsStateWithLifecycle()
    val clip = rememberMotionArtwork(song).takeIf { settings.lockScreenAnimatedArtwork }
    var clipAspect by remember(clip?.url) { mutableFloatStateOf(0f) }
    var clipRendered by remember(clip?.url) { mutableStateOf(false) }
    val clipShowing = clip != null && clipRendered
    val stillAlpha by animateFloatAsState(if (clipShowing) 0f else 1f, tween(450), label = "lockStill")

    val stillHeight = if (settings.lockScreenTallArtwork) width * 4f / 3f else width
    val clipPortrait = clipAspect > 0f && clipAspect < 1f
    val clipHeight = when {
        clipPortrait -> minOf(width / clipAspect, height * 0.8f)
        else -> width
    }
    val stillTop = artTop(cardTop, height, stillHeight)
    val clipTop = artTop(cardTop, height, clipHeight)

    var liveFrame by remember(clip?.url) { mutableStateOf<ImageBitmap?>(null) }
    val backdropFrame = liveFrame.takeIf { clipShowing }
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    val topBlurHeight = statusTop + if (largeClock) 168.dp else 96.dp

    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().layerBackdrop(backdrop)) {
            SleeveBackdrop(blur, backdropFrame, Modifier.fillMaxSize())
            if (stillAlpha > 0f && artworkUrl != null) {
                AsyncImage(
                    model = remember(artworkUrl) { ImageRequest.Builder(context).data(artworkAt(artworkUrl, LOCK_ART_PX)).crossfade(400).build() },
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .offset(y = stillTop)
                        .fillMaxWidth()
                        .height(stillHeight)
                        .graphicsLayer {
                            alpha = stillAlpha
                            compositingStrategy = CompositingStrategy.Offscreen
                        }
                        .edgeFade(top = ART_TOP_FADE_FRACTION, bottom = ART_FADE_FRACTION),
                )
            }
            if (clip != null) {
                MotionArtworkVideo(
                    video = clip,
                    paused = !isPlaying,
                    onRendered = { clipRendered = it },
                    onFrame = { liveFrame = it },
                    onAspect = { clipAspect = it },
                    modifier = Modifier
                        .offset(y = clipTop)
                        .fillMaxWidth()
                        .height(clipHeight)
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .edgeFade(top = ART_TOP_FADE_FRACTION, bottom = ART_FADE_FRACTION * (width / clipHeight).coerceAtMost(1f)),
                )
            }
        }

        Box(
            Modifier
                .fillMaxWidth()
                .height(topBlurHeight)
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    drawRect(
                        Brush.verticalGradient(0f to Color.Black, 0.55f to Color.Black.copy(alpha = 0.6f), 1f to Color.Transparent),
                        blendMode = BlendMode.DstIn,
                    )
                }
                .lockGlass(backdrop, RectangleShape, 36.dp, Color.Transparent, Color.Black.copy(alpha = 0.25f))
                .background(Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.32f), 1f to Color.Transparent)),
        )

        val lyricsBlur by animateFloatAsState(
            targetValue = if (lyricsOpen) 1f else 0f,
            animationSpec = tween(if (lyricsOpen) 380 else 280, easing = FastOutSlowInEasing),
            label = "lockLyricsBlur",
        )
        if (lyricsBlur > 0f) {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = lyricsBlur }
                    .lockGlass(backdrop, RectangleShape, 56.dp, Color.Transparent, Color.Black.copy(alpha = 0.55f))
                    .background(Color.Black.copy(alpha = 0.22f)),
            )
        }

        chrome(backdrop)
    }
}

@Composable
private fun SleeveBackdrop(blur: ImageBitmap?, frame: ImageBitmap?, modifier: Modifier = Modifier) {
    Box(modifier) {
        FullArtworkBlurBackdrop(blur, Modifier.fillMaxSize())
        val frameAlpha by animateFloatAsState(if (frame != null) 1f else 0f, tween(450), label = "lockLiveBackdrop")
        var shown by remember { mutableStateOf<ImageBitmap?>(null) }
        if (frame != null) shown = frame
        val bitmap = shown
        if (bitmap != null && frameAlpha > 0f) {
            Canvas(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = frameAlpha
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            val radius = LIVE_BACKDROP_BLUR.toPx()
                            renderEffect = BlurEffect(radius, radius, TileMode.Clamp)
                        }
                        clip = true
                    },
            ) {
                val scale = maxOf(size.width / bitmap.width, size.height / bitmap.height)
                val w = bitmap.width * scale
                val h = bitmap.height * scale
                drawImage(
                    image = bitmap,
                    dstOffset = IntOffset(((size.width - w) / 2).roundToInt(), ((size.height - h) / 2).roundToInt()),
                    dstSize = IntSize(w.roundToInt(), h.roundToInt()),
                    filterQuality = FilterQuality.Low,
                )
                drawRect(Color.Black.copy(alpha = 0.3f))
            }
        }
    }
}

private val LIVE_BACKDROP_BLUR = 48.dp

@Composable
private fun Modifier.lockGlass(backdrop: Backdrop, shape: Shape, radius: Dp, tint: Color, fallback: Color): Modifier =
    if (!isLiquidGlassSupported()) {
        clip(shape).background(fallback)
    } else {
        clip(shape).drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = { blur(radius.toPx()) },
            highlight = null,
            shadow = null,
            onDrawSurface = { drawRect(tint) },
        )
    }

private fun Modifier.edgeFade(top: Float, bottom: Float): Modifier = drawWithContent {
    drawContent()
    val stops = Array(FADE_CURVE_STOPS + 1) { i ->
        val t = i / FADE_CURVE_STOPS.toFloat()
        t to Color.Black.copy(alpha = 1f - smootherStep(t))
    }
    drawRect(
        brush = Brush.verticalGradient(colorStops = stops, startY = size.height * (1f - bottom), endY = size.height),
        blendMode = BlendMode.DstIn,
    )
    drawRect(
        brush = Brush.verticalGradient(colorStops = stops, startY = size.height * top, endY = 0f),
        blendMode = BlendMode.DstIn,
    )
}

@Composable
private fun LockScreenChrome(
    song: BitChordSongItem,
    model: BitChordViewModel,
    isPlaying: Boolean,
    isLoading: Boolean,
    positionMs: Long,
    position: PlaybackPosition,
    durationMs: Long,
    lyricsOffsetMs: Long,
    hasNext: Boolean,
    lyricsOpen: Boolean,
    onToggleLyrics: () -> Unit,
    backdrop: Backdrop,
    largeClock: Boolean,
    quickActions: Boolean,
    torchAvailable: Boolean,
    torchOn: Boolean,
    onToggleTorch: () -> Unit,
    onOpenApp: () -> Unit,
    onCardTop: (Dp) -> Unit,
    swipe: SongInfoTransition,
) {
    val density = LocalDensity.current
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .padding(bottom = 27.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            Box(Modifier.weight(1f).fillMaxWidth()) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = !lyricsOpen,
                    enter = fadeIn(tween(320)),
                    exit = fadeOut(tween(200)),
                    modifier = Modifier.align(Alignment.TopCenter),
                ) {
                    LockScreenClock(largeClock, backdrop, Modifier.padding(top = clockTop()))
                }
                androidx.compose.animation.AnimatedVisibility(
                    visible = lyricsOpen,
                    enter = fadeIn(tween(320)),
                    exit = fadeOut(tween(200)),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    val lyrics = rememberLockScreenLyrics(song, durationMs)
                    LyricsPanel(
                        lines = lyrics.lines.orEmpty(),
                        trackKey = song.videoId,
                        playhead = remember(position) { LyricPlayhead(position, mutableIntStateOf(0)) },
                        looking = !lyrics.checked,
                        isPlaying = isPlaying,
                        onSeekToLine = {
                            position.seeks++
                            model.seekTo((it - lyricsOffsetMs).coerceAtLeast(0L))
                        },
                        controlsOpen = true,
                        onRevealControls = {},
                        onHideControls = {},
                        focusTop = LYRICS_FADE_TOP + 8.dp,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = statusTop)

                            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                            .drawWithContent {
                                drawContent()

                                val top = LYRICS_FADE_TOP.toPx().coerceAtMost(size.height / 2)
                                val bottom = LYRICS_FADE_BOTTOM.toPx().coerceAtMost(size.height / 2)
                                val stops = Array(FADE_CURVE_STOPS + 1) { i ->
                                    val t = i / FADE_CURVE_STOPS.toFloat()
                                    t to Color.Black.copy(alpha = smootherStep(t))
                                }
                                drawRect(
                                    Brush.verticalGradient(colorStops = stops, startY = 0f, endY = top),
                                    topLeft = Offset.Zero,
                                    size = Size(size.width, top),
                                    blendMode = BlendMode.DstIn,
                                )
                                drawRect(
                                    Brush.verticalGradient(colorStops = stops, startY = size.height, endY = size.height - bottom),
                                    topLeft = Offset(0f, size.height - bottom),
                                    size = Size(size.width, bottom),
                                    blendMode = BlendMode.DstIn,
                                )
                            }
                            .padding(horizontal = LYRICS_SIDE_PADDING),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            MediaCard(
                song = song,
                model = model,
                isPlaying = isPlaying,
                isLoading = isLoading,
                positionMs = positionMs,
                durationMs = durationMs,
                hasNext = hasNext,
                lyricsOpen = lyricsOpen,
                onToggleLyrics = onToggleLyrics,
                swipe = swipe,
                backdrop = backdrop,
                modifier = Modifier
                    .padding(horizontal = 13.dp)
                    .onGloballyPositioned { onCardTop(with(density) { it.positionInParent().y.toDp() }) },
            )
            Spacer(Modifier.height(19.dp))

            if (!quickActions) Spacer(Modifier.height(QUICK_ACTION_SIZE)) else Row(
                Modifier.fillMaxWidth().padding(horizontal = 49.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (torchAvailable) {
                    QuickAction(
                        iconSize = DpSize(22.dp, 22.dp),
                        icon = rememberVectorPainter(if (torchOn) SfSymbols.Monochrome.SFFlashlightOnFill else SfSymbols.Monochrome.SFFlashlightOffFill),
                        contentDescription = "Flashlight",
                        active = torchOn,
                        backdrop = backdrop,
                        onClick = onToggleTorch,
                    )
                } else {
                    Spacer(Modifier.size(QUICK_ACTION_SIZE))
                }
                QuickAction(
                    icon = painterResource(R.drawable.sth_logo),
                    iconSize = DpSize(28.dp, 20.dp),
                    contentDescription = "Open Sound To Haptics",
                    active = false,
                    backdrop = backdrop,
                    onClick = onOpenApp,
                )
            }
        }
    }
}

@Composable
private fun LockScreenClock(large: Boolean, backdrop: Backdrop?, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()

            delay((60 - now.second) * 1000L - now.nano / 1_000_000L + 50L)
        }
    }
    val locale = Locale.getDefault()
    val timeFormat = remember(locale) {
        DateTimeFormatter.ofPattern(if (DateFormat.is24HourFormat(context)) "H:mm" else "h:mm", locale)
    }
    val dateFormat = remember(locale, large) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "EEEMMMd"), locale)
    }
    val family = MaterialTheme.typography.titleLarge.fontFamily
    if (large) {
        Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = now.format(dateFormat),
                style = TextStyle(fontFamily = family, fontSize = 23.sp, fontWeight = FontWeight.W700, letterSpacing = 0.sp),
                color = Color.White.copy(alpha = 0.84f),
                modifier = Modifier.additiveChrome(true),
            )
            val timeStyle = TextStyle(
                fontFamily = family,
                fontSize = 104.sp,
                lineHeight = 104.sp,
                fontWeight = FontWeight.W800,
                letterSpacing = (-2).sp,
                fontFeatureSettings = CLOCK_FEATURES,
                lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
            )
            if (backdrop != null) {
                GlassText(now.format(timeFormat), timeStyle, backdrop, Modifier.padding(top = LARGE_CLOCK_GAP))
            } else {
                Text(now.format(timeFormat), style = timeStyle, color = Color.White)
            }
        }
        return
    }
    Row(modifier, verticalAlignment = Alignment.Bottom) {
        Text(
            text = now.format(timeFormat),
            style = TextStyle(
                fontFamily = family,
                fontSize = 25.sp,
                fontWeight = FontWeight.W800,
                letterSpacing = (-0.2).sp,
                fontFeatureSettings = CLOCK_FEATURES,
            ),
            color = Color.White.copy(alpha = 0.86f),
            modifier = Modifier.additiveChrome(true),
        )
        Spacer(Modifier.width(22.dp))
        Text(
            text = now.format(dateFormat),
            style = TextStyle(fontFamily = family, fontSize = 25.sp, fontWeight = FontWeight.W700, letterSpacing = (-0.2).sp),
            color = VibrantChromeInk,
            modifier = Modifier.vibrantChrome(true),
        )
    }
}

private val LARGE_CLOCK_GAP = 10.dp

private const val CLOCK_FEATURES = "case"

@Composable
private fun GlassText(text: String, style: TextStyle, backdrop: Backdrop, modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    val fonts = LocalFontFamilyResolver.current
    val typeface = remember(style.fontFamily, style.fontWeight, fonts) {
        fonts.resolve(style.fontFamily, style.fontWeight ?: FontWeight.Normal).value as? Typeface
    }

    val glyphs = remember(text, style, typeface, density) {
        val fontSizePx = with(density) { style.fontSize.toPx() }
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = fontSizePx
            if (style.letterSpacing.isSp && style.fontSize.isSp) letterSpacing = style.letterSpacing.value / style.fontSize.value
            fontFeatureSettings = style.fontFeatureSettings
        }
        val outline = android.graphics.Path()
        paint.getTextPath(text, 0, text.length, 0f, 0f, outline)
        val ink = RectF()
        outline.computeBounds(ink, true)
        outline.offset(-ink.left, -ink.top)
        GlassGlyphs(
            outline.asComposePath(),
            IntSize(ceil(ink.width()).toInt().coerceAtLeast(1), ceil(ink.height()).toInt().coerceAtLeast(1)),
        )
    }
    val shape = remember(glyphs) { GenericShape { _, _ -> addPath(glyphs.path) } }
    val size = with(density) { DpSize(glyphs.size.width.toDp(), glyphs.size.height.toDp()) }
    Box(modifier.size(size)) {
        Canvas(
            Modifier
                .matchParentSize()
                .graphicsLayer {
                    translationY = 2.dp.toPx()
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val radius = 10.dp.toPx()
                        renderEffect = BlurEffect(radius, radius, TileMode.Decal)
                    }
                },
        ) { drawPath(glyphs.path, Color.Black.copy(alpha = 0.18f)) }

        Box(
            Modifier
                .matchParentSize()
                .lockGlass(backdrop, shape, 14.dp, Color.White.copy(alpha = 0.38f), Color.White.copy(alpha = 0.6f)),
        )

        Box(
            Modifier
                .matchParentSize()
                .additiveChrome(true)
                .clip(shape),
        ) {
            Canvas(
                Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            val radius = 3.dp.toPx()
                            renderEffect = BlurEffect(radius, radius, TileMode.Decal)
                        }
                    },
            ) {
                drawPath(
                    glyphs.path,
                    brush = Brush.verticalGradient(
                        0f to Color.White.copy(alpha = 0.45f),
                        0.5f to Color.White.copy(alpha = 0.1f),
                        1f to Color.White.copy(alpha = 0.26f),
                    ),
                    style = Stroke(width = 3.dp.toPx()),
                )
            }
        }
    }
}

private class GlassGlyphs(val path: Path, val size: IntSize)

@Composable
private fun MediaCard(
    song: BitChordSongItem,
    model: BitChordViewModel,
    isPlaying: Boolean,
    isLoading: Boolean,
    positionMs: Long,
    durationMs: Long,
    hasNext: Boolean,
    lyricsOpen: Boolean,
    onToggleLyrics: () -> Unit,
    swipe: SongInfoTransition,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
) {
    val likes by model.likedOverrides.collectAsStateWithLifecycle()
    Column(
        modifier
            .fillMaxWidth()
            .lockGlass(backdrop, CardShape, 30.dp, Color.White.copy(alpha = 0.10f), Color(0xFF3A3A3C).copy(alpha = 0.72f))
            .border(0.8.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.12f))), CardShape)
            .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 6.dp),
    ) {
        SlidingSongInfo(song, swipe, Modifier.fillMaxWidth().additiveChrome(true)) { LockCredits(it) }
        Spacer(Modifier.height(10.dp))
        LockScrubber(positionMs = positionMs, isPlaying = isPlaying, durationMs = durationMs, onSeek = model::seekTo)
        Spacer(Modifier.height(4.dp))
        LockTransport(
            isPlaying = isPlaying,
            isLoading = isLoading,
            liked = likes[song.videoId] == LikeStatus.LIKE,
            hasNext = hasNext,
            onToggleLike = { model.toggleLike(song.videoId) },
            onPrevious = model::skipPrevious,
            onPlayPause = model::togglePlayPause,
            onNext = model::skipNext,
            lyricsOpen = lyricsOpen,
            onToggleLyrics = onToggleLyrics,
        )
    }
}

@Composable
private fun LockCredits(song: BitChordSongItem) {
    val style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp, textAlign = TextAlign.Center)
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(song.title, style = style, color = Color.White, maxLines = 1, modifier = Modifier.basicMarqueeCompat())
        Text(song.artist, style = style.copy(fontWeight = FontWeight.W500), color = Color.White.copy(alpha = 0.55f), maxLines = 1, modifier = Modifier.basicMarqueeCompat())
    }
}

@Composable
private fun LockScrubber(positionMs: Long, isPlaying: Boolean, durationMs: Long, onSeek: (Long) -> Unit) {
    var scrub by remember { mutableStateOf<Float?>(null) }
    val smooth = rememberSmoothPosition(positionMs, isPlaying)
    val duration = durationMs.coerceAtLeast(0L)
    val played = scrub?.let { (it * duration).toLong() } ?: smooth().coerceIn(0L, duration)
    val fraction = scrub ?: if (duration > 0) played.toFloat() / duration else 0f
    val timeStyle = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp, fontFeatureSettings = "tnum")
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = formatBitChordTime(played),
            style = timeStyle,
            color = BrightChromeInk,
            modifier = Modifier.widthIn(min = 36.dp).vibrantChrome(true),
        )
        ThinSlider(
            value = fraction.coerceIn(0f, 1f),
            onValueChange = { scrub = it },
            onValueChangeFinished = {
                scrub?.takeIf { duration > 0 }?.let { onSeek((it * duration).toLong()) }
                scrub = null
            },
            idleHeight = 6.dp,
            activeHeight = 11.dp,
            vibrant = true,
            activeColor = SliderChromeInk,
            inactiveColor = SliderChromeInk.copy(alpha = 0.6f),
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
        )
        Text(
            text = "-" + formatBitChordTime((duration - played).coerceAtLeast(0L)),
            style = timeStyle.copy(textAlign = TextAlign.End),
            color = BrightChromeInk,
            modifier = Modifier.widthIn(min = 40.dp).vibrantChrome(true),
        )
    }
}

@Composable
private fun LockTransport(
    isPlaying: Boolean,
    isLoading: Boolean,
    liked: Boolean,
    hasNext: Boolean,
    onToggleLike: () -> Unit,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    lyricsOpen: Boolean,
    onToggleLyrics: () -> Unit,
) {
    val reduceMotion = AppSettings.state.collectAsStateWithLifecycle().value.reduceMotion
    val previousMotion = rememberPlayerSkipMotion(reduceMotion)
    val nextMotion = rememberPlayerSkipMotion(reduceMotion)
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BottomGlyph(
            icon = rememberVectorPainter(if (liked) BitChordIcons.StarFilled else BitChordIcons.Star),
            contentDescription = if (liked) "Remove from liked" else "Like",
            highlighted = false,
            onClick = onToggleLike,
            iconSize = 25.dp,
        )
        TransportGlyph(R.drawable.bc_player_previous, "Previous", 37.dp, 56.dp, onPrevious, enabled = true, heightScale = 0.85f, skip = previousMotion, previous = true)
        if (isLoading && !isPlaying) {
            Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                AppleSpinner(color = Color.White, modifier = Modifier.size(26.dp))
            }
        } else {
            PlayPauseGlyph(
                isPlaying = isPlaying,
                playIcon = R.drawable.bc_player_play,
                pauseIcon = R.drawable.bc_player_pause,
                size = 52.dp,
                touchSize = 56.dp,
                enabled = true,
                reduceMotion = reduceMotion,
                onClick = onPlayPause,
            )
        }
        TransportGlyph(R.drawable.bc_player_next, "Next", 37.dp, 56.dp, onNext, enabled = hasNext, heightScale = 0.85f, skip = nextMotion)
        BottomGlyph(
            icon = rememberVectorPainter(BitChordIcons.LyricsQuote),
            contentDescription = if (lyricsOpen) "Close lyrics" else "Open lyrics",
            highlighted = lyricsOpen,
            onClick = onToggleLyrics,
        )
    }
}

@Composable
private fun Modifier.lockScreenTrackSwipe(
    swipe: SongInfoTransition,
    song: BitChordSongItem,
    queue: List<BitChordSongItem>,
    queueIndex: Int,
    hasPrevious: Boolean,
    hasNext: Boolean,
    currentSong: () -> BitChordSongItem?,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
): Modifier {
    val tap = rememberTap()
    val threshold = with(LocalDensity.current) { 72.dp.toPx() }
    val begin by rememberUpdatedState {
        swipe.beginDrag(
            song = song,
            next = songInfoNeighbour(queue, queueIndex, next = true, available = hasNext),
            previous = songInfoNeighbour(queue, queueIndex, next = false, available = hasPrevious),
        )
    }
    val release by rememberUpdatedState { total: Float ->
        when {
            total <= -threshold && hasNext -> {
                tap()
                swipe.finishDrag(next = true, currentSong = currentSong, canSlide = { true }, action = onNext)
            }
            total >= threshold && hasPrevious -> {
                tap()
                swipe.finishDrag(next = false, currentSong = currentSong, canSlide = { true }, action = onPrevious)
            }
            else -> swipe.cancelDrag()
        }
    }
    return pointerInput(swipe) {
        var total = 0f
        var accepted = false
        detectHorizontalDragGestures(
            onDragStart = {
                total = 0f
                accepted = begin()
            },
            onDragCancel = { if (accepted) swipe.cancelDrag() },
            onDragEnd = { if (accepted) release(total) },
            onHorizontalDrag = { change, delta ->
                if (!accepted) return@detectHorizontalDragGestures
                change.consume()
                total += delta
                swipe.dragBy(total)
            },
        )
    }
}

private val QUICK_ACTION_SIZE = 52.dp

@Composable
private fun QuickAction(
    icon: Painter,
    iconSize: DpSize,
    contentDescription: String,
    active: Boolean,
    backdrop: Backdrop,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .size(QUICK_ACTION_SIZE)
            .clip(CircleShape)
            .then(
                if (active) Modifier.background(Color.White)
                else Modifier.lockGlass(backdrop, CircleShape, 24.dp, Color.Black.copy(alpha = 0.16f), Color.Black.copy(alpha = 0.38f)),
            )
            .border(0.8.dp, Color.White.copy(alpha = if (active) 0f else 0.18f), CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = if (active) Color.Black else Color.White),
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = icon,
            contentDescription = contentDescription,
            tint = if (active) Color.Black else VibrantChromeInk,
            modifier = Modifier.size(iconSize).vibrantChrome(!active),
        )
    }
}

@Composable
private fun HomeIndicator(modifier: Modifier = Modifier) {
    Box(
        modifier
            .width(140.dp)
            .height(5.dp)
            .clip(CircleShape)
            .background(Color.White),
    )
}

private class LockLyrics(val lines: List<LyricLine>?, val checked: Boolean)

@Composable
private fun rememberLockScreenLyrics(song: BitChordSongItem, durationMs: Long): LockLyrics {
    val context = LocalContext.current
    val repository = remember { LyricsRepository(context) }
    var result by remember(song.videoId) { mutableStateOf(LockLyrics(null, false)) }
    LaunchedEffect(song.videoId, durationMs > 0L) {
        val duration = song.durationMs.takeIf { it > 0 } ?: durationMs
        if (duration <= 0L) return@LaunchedEffect
        result = when (val found = repository.load(song.videoId, song.title, song.artist, duration)) {
            is LyricsResult.Found -> {
                val synced = found.lyrics.synced && AppSettings.state.value.syncedLyrics
                LockLyrics(bcLines(if (synced) found.lyrics.lines.withIntroGap() else found.lyrics.lines, synced), true)
            }
            LyricsResult.Unavailable -> LockLyrics(null, true)
        }
    }
    return result
}

private const val LOCK_ART_PX = 1200
private const val FADE_CURVE_STOPS = 16

private fun smootherStep(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    return x * x * x * (x * (x * 6f - 15f) + 10f)
}
