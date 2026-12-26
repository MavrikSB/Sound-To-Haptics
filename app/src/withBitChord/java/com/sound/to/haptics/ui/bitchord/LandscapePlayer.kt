package com.sound.to.haptics.ui.bitchord

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.sound.to.haptics.bitchord.data.canvas.MotionArtwork

internal val PLAYER_MAX_WIDTH = 560.dp
private val LANDSCAPE_MIN_WIDTH = 560.dp
private val LANDSCAPE_MAX_WIDTH = 1100.dp
private val LANDSCAPE_COMPACT_HEIGHT = 440.dp
private val LANDSCAPE_GUTTER_COMPACT = 20.dp
private val HANDLE_STRIP = 24.dp
private const val END_FADE_FRACTION = 0.42f
private const val FADE_STOPS = 16
private val SleeveShade = Brush.verticalGradient(
    0f to Color.Black.copy(alpha = 0.34f),
    0.2f to Color.Transparent,
    0.45f to Color.Transparent,
    0.8f to Color.Black.copy(alpha = 0.5f),
    1f to Color.Black.copy(alpha = 0.7f),
)

internal class LandscapeColumns(
    val columnStart: Dp,
    val columnWidth: Dp,
    val gutter: Dp,
    val top: Dp,
    val bottom: Dp,
    val paneEnd: Dp,
    val compact: Boolean,
) {
    val paneStart: Dp get() = columnStart + columnWidth + gutter
}

internal fun landscapeColumns(width: Dp, height: Dp, start: Dp, end: Dp, top: Dp, bottom: Dp): LandscapeColumns? {
    if (width <= height || width < LANDSCAPE_MIN_WIDTH) return null
    val available = (width - start - end).coerceAtLeast(0.dp)
    val row = min(available, LANDSCAPE_MAX_WIDTH)
    val margin = (available - row) / 2
    val compact = height - top - bottom < LANDSCAPE_COMPACT_HEIGHT
    val gutter = if (compact) LANDSCAPE_GUTTER_COMPACT else PLAYER_GUTTER
    return LandscapeColumns(
        columnStart = start + margin,
        columnWidth = row / 2,
        gutter = gutter,
        top = top + HANDLE_STRIP,
        bottom = bottom + if (compact) 8.dp else 20.dp,
        paneEnd = end + margin + gutter,
        compact = compact,
    )
}

@Composable
internal fun rememberLandscapeColumns(): LandscapeColumns? {
    val direction = LocalLayoutDirection.current
    val insets = WindowInsets.safeDrawing.asPaddingValues()
    val window = LocalWindowInfo.current.containerSize
    return with(LocalDensity.current) {
        landscapeColumns(
            window.width.toDp(),
            window.height.toDp(),
            insets.calculateStartPadding(direction),
            insets.calculateEndPadding(direction),
            insets.calculateTopPadding(),
            insets.calculateBottomPadding(),
        )
    }
}

private fun Modifier.endFade(): Modifier = graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
    drawContent()
    val rtl = layoutDirection == LayoutDirection.Rtl
    val start = size.width * (1f - END_FADE_FRACTION)
    drawRect(
        brush = Brush.horizontalGradient(
            colorStops = Array(FADE_STOPS + 1) { i ->
                val t = i / FADE_STOPS.toFloat()
                t to Color.Black.copy(alpha = 1f - t * t * t * (t * (t * 6f - 15f) + 10f))
            },
            startX = if (rtl) size.width - start else start,
            endX = if (rtl) 0f else size.width,
        ),
        blendMode = BlendMode.DstIn,
    )
}

@Composable
internal fun BoxScope.LandscapeSleeve(
    columns: LandscapeColumns,
    fullBleed: Boolean,
    url: String?,
    clip: MotionArtwork?,
    isPlaying: Boolean,
    paused: Boolean,
    motionShown: Boolean,
    onMotionShown: (Boolean) -> Unit,
    artModifier: Modifier,
    onTapSleeve: (() -> Unit)?,
    picture: (@Composable (Modifier) -> Unit)?,
    overlay: @Composable (() -> LayoutCoordinates?) -> Unit,
    actions: @Composable () -> Unit,
) {
    var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val cover: @Composable (Modifier) -> Unit = { modifier ->
        Box(modifier.clickable(enabled = onTapSleeve != null, interactionSource = remember { MutableInteractionSource() }, indication = null) { onTapSleeve?.invoke() }) {
            if (!motionShown) {
                Crossfade(url, animationSpec = tween(500), label = "landscapeArt", modifier = Modifier.fillMaxSize()) {
                    BcMixArtwork(it, px = 1080, shape = RectangleShape, border = false, modifier = Modifier.fillMaxSize())
                }
            }
            if (clip != null) MotionArtworkVideo(clip, paused = paused, onRendered = onMotionShown, modifier = Modifier.fillMaxSize())
            if (fullBleed) Box(Modifier.fillMaxSize().background(SleeveShade))
        }
    }
    if (fullBleed) {
        cover(
            Modifier
                .align(Alignment.TopStart)
                .width(columns.columnStart + columns.columnWidth + columns.gutter)
                .fillMaxHeight()
                .then(artModifier)
                .endFade(),
        )
    }
    Column(
        Modifier
            .align(Alignment.TopStart)
            .offset(x = columns.columnStart)
            .width(columns.columnWidth)
            .fillMaxHeight()
            .padding(start = columns.gutter, end = columns.gutter, top = columns.top, bottom = columns.bottom),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            val side = min(maxWidth, maxHeight)
            val scale by animateFloatAsState(if (isPlaying) 1f else ARTWORK_PAUSE_SHRINK_SCALE, tween(320, easing = FastOutSlowInEasing), label = "landscapeSleeve")
            val shape = RoundedCornerShape(10.dp)
            when {
                picture != null -> picture(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(shape))
                !fullBleed -> cover(
                    Modifier
                        .size(side)
                        .then(artModifier)
                        .graphicsLayer { scaleX = scale; scaleY = scale }
                        .shadow(14.dp, shape)
                        .clip(shape),
                )
            }
            Box(Modifier.size(side).onGloballyPositioned { coords = it }) {
                Column(
                    Modifier.align(Alignment.BottomCenter).padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) { overlay { coords } }
            }
        }
        Spacer(Modifier.height(if (columns.compact) 12.dp else 24.dp))
        CompositionLocalProvider(LocalPlainChrome provides fullBleed, content = actions)
    }
    Box(
        Modifier
            .align(Alignment.TopCenter)
            .padding(top = columns.top - HANDLE_STRIP + 8.dp)
            .size(width = 38.dp, height = 5.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.5f)),
    )
}
