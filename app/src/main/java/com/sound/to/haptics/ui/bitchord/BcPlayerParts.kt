package com.sound.to.haptics.ui.bitchord

import android.content.Context
import android.media.AudioManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import com.sound.to.haptics.settings.AppSettings
import com.sound.to.haptics.settings.HapticEngine
import com.sound.to.haptics.ui.LocalAmbientInteraction
import com.sound.to.haptics.ui.formatBitChordTime
import com.sound.to.haptics.ui.holdToReveal
import com.sound.to.haptics.ui.liquid.backdrop.backdrops.layerBackdrop
import com.sound.to.haptics.ui.motion.playerSheetSource
import com.sound.to.haptics.ui.motion.playerSheetTarget
import com.sound.to.haptics.ui.pressScale
import com.sound.to.haptics.ui.theme.GlassAccentRed
import com.sound.to.haptics.ui.theme.GlassPill
import com.sound.to.haptics.ui.theme.glassNoise
import com.sound.to.haptics.ui.theme.glassSurface
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun CircleGlyph(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    active: Boolean = false,
    modifier: Modifier = Modifier,
    showDisc: Boolean = true,
    iconSize: androidx.compose.ui.unit.Dp = 19.dp,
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
        if (showDisc) {
            Box(Modifier.matchParentSize().vibrantChrome(chrome).background(discFill(chrome, com.sound.to.haptics.ui.glassVeilAlpha(discAlpha))))
            Box(Modifier.matchParentSize().discRim(CircleShape))
        }
        Crossfade(icon, animationSpec = tween(180), label = "glyph") { glyph ->
            Icon(glyph, contentDescription = contentDescription, tint = Color.White, modifier = Modifier.size(iconSize))
        }
    }
}

@Composable
internal fun Scrubber(
    positionMs: Long,
    durationMs: Long,
    enabled: Boolean,
    onSeek: (Long) -> Unit,
    centerLabel: @Composable () -> Unit,
    loading: Boolean = false,
) {
    val blend by com.sound.to.haptics.haptics.AutoMix.state.collectAsState()
    val reduceMotion = AppSettings.state.collectAsState().value.reduceMotion
    val mixPulse = rememberMixPulse(blend?.beatMs, blend?.playing == true, enabled = !reduceMotion)
    val transitionWindow by com.sound.to.haptics.haptics.automix.MixOverview.window.collectAsState()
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
            mixPulse = mixPulse,
            transitionWindow = transitionWindow.takeIf { blend == null },
            markerColor = if (chrome) SliderChromeInk.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.5f),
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
                Text(com.sound.to.haptics.ui.formatBitChordTime(shownMs), style = timeStyle, color = ink(0.55f))
                Box(Modifier.weight(1f).padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
                    Box(Modifier.graphicsLayer { alpha = 1f - mixPulse.cover }) { centerLabel() }
                    if (blend != null || mixPulse.cover > 0f) {
                        Text(
                            "Mixing",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                            color = ink(0.85f),
                            maxLines = 1,
                            modifier = Modifier
                                .graphicsLayer { alpha = mixPulse.cover * mixPulse.alpha(1f, restShare = 0.5f) }
                                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, enabled = blend != null) {
                                    com.sound.to.haptics.haptics.automix.MixOverview.open.value = true
                                },
                        )
                    }
                }
                Text(if (AppSettings.state.collectAsState().value.showTotalDuration) com.sound.to.haptics.ui.formatBitChordTime(durationMs) else "-" + com.sound.to.haptics.ui.formatBitChordTime((durationMs - shownMs).coerceAtLeast(0)), style = timeStyle, color = ink(0.55f))
            }
        }
    }
}

@Composable
internal fun TransportRow(
    isPlaying: Boolean,
    isLoading: Boolean,
    enabled: Boolean,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    seekVectors: Pair<androidx.compose.ui.graphics.vector.ImageVector, androidx.compose.ui.graphics.vector.ImageVector>? = null,
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val reduceMotion = AppSettings.state.collectAsState().value.reduceMotion
        val previousMotion = rememberPlayerSkipMotion(reduceMotion)
        val nextMotion = rememberPlayerSkipMotion(reduceMotion)
        if (seekVectors != null) TransportGlyph(0, "Back 10 seconds", 44.dp, 53.dp, onPrevious, enabled, vector = seekVectors.first)
        else TransportGlyph(R.drawable.bc_player_previous, "Previous", 53.dp, 53.dp, onPrevious, enabled, heightScale = 0.85f, skip = previousMotion, previous = true)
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
        if (seekVectors != null) TransportGlyph(0, "Forward 10 seconds", 44.dp, 53.dp, onNext, enabled, vector = seekVectors.second)
        else TransportGlyph(R.drawable.bc_player_next, "Next", 53.dp, 53.dp, onNext, enabled, heightScale = 0.85f, skip = nextMotion)
    }
}

@Composable
internal fun TransportGlyph(
    icon: Int,
    contentDescription: String,
    size: Dp,
    touchSize: Dp,
    onClick: () -> Unit,
    enabled: Boolean,
    heightScale: Float = 1f,
    skip: PlayerSkipMotion? = null,
    previous: Boolean = false,
    vector: androidx.compose.ui.graphics.vector.ImageVector? = null,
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
        if (vector != null) {
            Icon(vector, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(size))
        } else if (skip != null) {
            PlayerSkipGlyph(icon, skip, contentDescription, tint, glyphModifier, previous = previous)
        } else {
            Icon(painterResource(icon), contentDescription = contentDescription, tint = tint, modifier = glyphModifier)
        }
    }
}

@Composable
internal fun VolumeRow() {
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
fun rememberTap(): () -> Unit {
    val haptic = LocalHapticFeedback.current
    val ambient = LocalAmbientInteraction.current
    return remember(haptic, ambient) {
        {
            ambient()
            if (!com.sound.to.haptics.settings.PlaybackActivity.isPlaying.value) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
    }
}

fun artworkAt(url: String?, px: Int): String? {
    if (url.isNullOrBlank()) return url
    val sized = Regex("""=w\d+-h\d+""").replaceFirst(url, "=w$px-h$px")
    if (sized != url) return sized
    val s = Regex("""=s\d+""").replaceFirst(url, "=s$px")
    if (s != url) return s
    return url
}
