package com.sound.to.haptics.ui.apple

import android.content.Context
import android.media.AudioManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sound.to.haptics.ui.pressScale
import com.sound.to.haptics.ui.theme.glassNoise
import com.sound.to.haptics.ui.theme.glassSurface
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

private val ART_GRADIENTS = listOf(
    Color(0xFFFF5E7A) to Color(0xFFB0102A),
    Color(0xFF7B5CFF) to Color(0xFF2B1A7A),
    Color(0xFF2FA8FF) to Color(0xFF0B3C8C),
    Color(0xFFFF9F43) to Color(0xFFC0392B),
    Color(0xFF2ED6A0) to Color(0xFF0E6B5C),
    Color(0xFFFF6FD8) to Color(0xFF6A1B9A),
)

fun artGradientFor(key: String): Pair<Color, Color> = ART_GRADIENTS[abs(key.hashCode()) % ART_GRADIENTS.size]

@Composable
fun GeneratedArtwork(
    key: String,
    modifier: Modifier = Modifier,
    corner: Dp = 10.dp,
    glyph: ImageVector = Icons.Rounded.GraphicEq,
    playing: Boolean = false,
) {
    val (a, b) = artGradientFor(key)
    val context = androidx.compose.ui.platform.LocalContext.current
    val cover = remember(key) { com.sound.to.haptics.library.coverFor(context, key) }
    Box(
        modifier
            .clip(RoundedCornerShape(corner))
            .background(Brush.linearGradient(listOf(a, b))),
        contentAlignment = Alignment.Center,
    ) {
        if (cover != null) {
            coil.compose.AsyncImage(
                model = cover,
                contentDescription = null,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
            if (playing) {
                Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.35f)))
                EqualizerBars(Color.White, Modifier.fillMaxSize(0.42f))
            }
        } else if (playing) {
            EqualizerBars(Color.White, Modifier.fillMaxSize(0.42f))
        } else {
            Icon(glyph, contentDescription = null, tint = Color.White.copy(alpha = 0.92f), modifier = Modifier.fillMaxSize(0.38f))
        }
    }
}

@Composable
fun EqualizerBars(color: Color, modifier: Modifier = Modifier, bars: Int = 4) {
    val transition = rememberInfiniteTransition(label = "eq")
    val heights = (0 until bars).map { i ->
        transition.animateFloat(
            initialValue = 0.25f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(420 + i * 90, delayMillis = i * 70, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "eq$i",
        ).value
    }
    Canvas(modifier) {
        val gap = size.width * 0.08f
        val w = (size.width - gap * (bars - 1)) / bars
        heights.forEachIndexed { i, h ->
            val bh = size.height * h
            drawRoundRect(
                color = color,
                topLeft = Offset(i * (w + gap), size.height - bh),
                size = Size(w, bh),
                cornerRadius = CornerRadius(w / 2f),
            )
        }
    }
}

@Composable
fun AmbientArtBackdrop(key: String, modifier: Modifier = Modifier) {
    val (a, b) = artGradientFor(key)
    val transition = rememberInfiniteTransition(label = "ambient")
    val drift by transition.animateFloat(0f, 1f, infiniteRepeatable(tween(14_000), RepeatMode.Reverse), label = "drift")
    Box(modifier.background(Color(0xFF0C0C0E))) {
        Box(
            Modifier
                .fillMaxSize()
                .then(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Modifier.blur(80.dp) else Modifier)
                .drawBehind {
                    drawCircle(
                        Brush.radialGradient(listOf(a.copy(alpha = 0.85f), Color.Transparent), center = Offset(size.width * (0.2f + 0.3f * drift), size.height * 0.25f), radius = size.width),
                        radius = size.width,
                        center = Offset(size.width * (0.2f + 0.3f * drift), size.height * 0.25f),
                    )
                    drawCircle(
                        Brush.radialGradient(listOf(b.copy(alpha = 0.9f), Color.Transparent), center = Offset(size.width * (0.9f - 0.3f * drift), size.height * 0.75f), radius = size.width * 1.1f),
                        radius = size.width * 1.1f,
                        center = Offset(size.width * (0.9f - 0.3f * drift), size.height * 0.75f),
                    )
                },
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.25f), Color.Black.copy(alpha = 0.15f), Color.Black.copy(alpha = 0.55f))))
                .glassNoise(0.6f),
        )
    }
}

@Composable
fun AppleScrubber(
    positionMs: Long,
    durationMs: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    centerLabel: @Composable BoxScope.() -> Unit = {},
) {
    val duration = durationMs.coerceAtLeast(1L)
    var scrubbing by remember { mutableStateOf(false) }
    var scrub by remember { mutableFloatStateOf(0f) }
    val shown = if (scrubbing) scrub else (positionMs.toFloat() / duration).coerceIn(0f, 1f)
    val height by animateDpAsState(if (scrubbing) 12.dp else 7.dp, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow), label = "scrubH")
    val seek by rememberUpdatedState(onSeek)
    Column(modifier.fillMaxWidth()) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(34.dp)
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        scrubbing = true
                        scrub = (down.position.x / size.width).coerceIn(0f, 1f)
                        while (true) {
                            val event = awaitPointerEvent()
                            val p = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!p.pressed) { p.consume(); break }
                            if (p.positionChanged()) { scrub = (p.position.x / size.width).coerceIn(0f, 1f); p.consume() }
                        }
                        seek((scrub * duration).toLong())
                        scrubbing = false
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxWidth().height(height)) {
                val r = CornerRadius(size.height / 2f)
                drawRoundRect(Color.White.copy(alpha = 0.26f), cornerRadius = r)
                val filled = size.width * shown
                if (filled > 0f) drawRoundRect(Color.White.copy(alpha = 0.92f), size = Size(filled.coerceAtLeast(size.height).coerceAtMost(size.width), size.height), cornerRadius = r)
            }
        }
        Box(Modifier.fillMaxWidth().offset(y = (-6).dp)) {
            val style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, fontFeatureSettings = "tnum")
            val shownMs = (shown * duration).toLong()
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatTime(shownMs), style = style, color = Color.White.copy(alpha = 0.55f))
                Text("-" + formatTime((duration - shownMs).coerceAtLeast(0)), style = style, color = Color.White.copy(alpha = 0.55f))
            }
            Box(Modifier.matchParentSize(), contentAlignment = Alignment.Center, content = centerLabel)
        }
    }
}

fun formatTime(ms: Long): String {
    val s = (ms.coerceAtLeast(0) / 1000).toInt()
    return "%d:%02d".format(java.util.Locale.ROOT, s / 60, s % 60)
}

@Composable
fun TransportButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    size: Dp,
    touch: Dp = size + 18.dp,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val alpha by animateFloatAsState(if (enabled) 1f else 0.3f, label = "transportAlpha")
    Box(
        Modifier
            .size(touch)
            .pressScale(interaction, 0.86f)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = Color.White.copy(alpha = alpha), modifier = Modifier.size(size))
    }
}

@Composable
fun CircleGlyphButton(icon: ImageVector, contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = com.sound.to.haptics.ui.glassVeilAlpha(0.18f)))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = Color.White, modifier = Modifier.size(19.dp))
    }
}

@Composable
fun VolumeRow(modifier: Modifier = Modifier) {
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
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.AutoMirrored.Rounded.VolumeDown, contentDescription = null, tint = Color.White.copy(alpha = 0.5f), modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier
                .weight(1f)
                .height(32.dp)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        dragging = true
                        fun set(x: Float) {
                            level = (x / size.width).coerceIn(0f, 1f)
                            runCatching { audio.setStreamVolume(AudioManager.STREAM_MUSIC, (level * max).roundToInt(), 0) }
                        }
                        set(down.position.x)
                        while (true) {
                            val e = awaitPointerEvent()
                            val p = e.changes.firstOrNull { it.id == down.id } ?: break
                            if (!p.pressed) { p.consume(); break }
                            if (p.positionChanged()) { set(p.position.x); p.consume() }
                        }
                        dragging = false
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            val h by animateDpAsState(if (dragging) 10.dp else 6.dp, label = "volH")
            Canvas(Modifier.fillMaxWidth().height(h)) {
                val r = CornerRadius(size.height / 2f)
                drawRoundRect(Color.White.copy(alpha = 0.26f), cornerRadius = r)
                drawRoundRect(Color.White.copy(alpha = 0.92f), size = Size((size.width * level).coerceAtLeast(size.height), size.height), cornerRadius = r)
            }
        }
        Spacer(Modifier.width(10.dp))
        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = Color.White.copy(alpha = 0.5f), modifier = Modifier.size(20.dp))
    }
}

@Composable
fun PlayerGrabber(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(28.dp)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(width = 36.dp, height = 5.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.42f)))
    }
}
