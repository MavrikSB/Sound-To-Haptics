package com.sound.to.haptics.ui.bitchord

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun ThinSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    onValueChangeFinished: (() -> Unit)? = null,
    enabled: Boolean = true,
    idleHeight: Dp = 7.dp,
    activeHeight: Dp = 12.dp,
    activeColor: Color = Color.White.copy(alpha = 0.92f),
    inactiveColor: Color = Color.White.copy(alpha = 0.26f),
    vibrant: Boolean = false,
    loading: Boolean = false,
    mixPulse: MixPulse? = null,
    transitionWindow: ClosedFloatingPointRange<Float>? = null,
    markerColor: Color = Color.White.copy(alpha = 0.5f),
) {
    var dragging by remember { mutableStateOf(false) }
    var shownLoading by remember { mutableStateOf(loading) }
    var sheenStart by remember { mutableStateOf(System.nanoTime()) }
    LaunchedEffect(loading) {
        if (loading) {
            sheenStart = System.nanoTime()
            shownLoading = true
        } else {
            val remaining = LOADING_MIN_MS - (System.nanoTime() - sheenStart) / 1_000_000L
            if (remaining > 0) kotlinx.coroutines.delay(remaining)
            shownLoading = false
        }
    }
    var shownWindow by remember { mutableStateOf(transitionWindow) }
    LaunchedEffect(transitionWindow) {
        if (transitionWindow != null) shownWindow = transitionWindow
    }
    val windowAlpha by animateFloatAsState(
        targetValue = if (transitionWindow != null) 1f else 0f,
        animationSpec = tween(durationMillis = WINDOW_FADE_MS, easing = FastOutSlowInEasing),
        label = "transitionWindowAlpha",
    )
    val fillFactor by animateFloatAsState(
        targetValue = if (shownLoading) 0f else 1f,
        animationSpec = tween(durationMillis = MORPH_MS, easing = FastOutSlowInEasing),
        label = "fillFactor",
    )
    val height by animateDpAsState(
        targetValue = if (dragging) activeHeight else idleHeight,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "sliderHeight",
    )
    val change by rememberUpdatedState(onValueChange)
    val finished by rememberUpdatedState(onValueChangeFinished)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(activeHeight + 22.dp)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    dragging = true
                    change((down.position.x / size.width).coerceIn(0f, 1f))
                    while (true) {
                        val event = awaitPointerEvent()
                        val pointer = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!pointer.pressed) {
                            pointer.consume()
                            break
                        }
                        if (pointer.positionChanged()) {
                            change((pointer.position.x / size.width).coerceIn(0f, 1f))
                            pointer.consume()
                        }
                    }
                    dragging = false
                    finished?.invoke()
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(height)
                .vibrantChrome(vibrant),
        ) {
            val radius = CornerRadius(size.height / 2f)
            drawRoundRect(color = inactiveColor, cornerRadius = radius)
            shownWindow?.takeIf { windowAlpha > 0f }?.let { window ->
                val from = size.width * window.start
                val to = size.width * window.endInclusive
                val span = to - from
                if (span > 0f) {
                    val feather = (span * WINDOW_FEATHER_SHARE)
                        .coerceIn(WINDOW_FEATHER_MIN.toPx(), WINDOW_FEATHER_MAX.toPx())
                        .coerceAtMost(span / 2f)
                    val f = feather / span
                    val full = markerColor.alpha * windowAlpha
                    val ramp = (0..WINDOW_FEATHER_STEPS).map { step ->
                        val t = step / WINDOW_FEATHER_STEPS.toFloat()
                        t to markerColor.copy(alpha = full * t * t * (3f - 2f * t))
                    }
                    val stops = ramp.map { (t, c) -> f * t to c } + ramp.reversed().map { (t, c) -> 1f - f * t to c }
                    drawRoundRect(
                        brush = androidx.compose.ui.graphics.Brush.horizontalGradient(colorStops = stops.toTypedArray(), startX = from, endX = to),
                        size = size,
                        cornerRadius = radius,
                    )
                }
            }
            val cover = if (dragging) 0f else mixPulse?.cover ?: 0f
            val base = value.coerceIn(0f, 1f)
            val filled = size.width * (base + (1f - base) * cover) * fillFactor
            if (filled > 0f) {
                val alpha = if (dragging) activeColor.alpha else mixPulse?.alpha(activeColor.alpha) ?: activeColor.alpha
                drawRoundRect(
                    color = activeColor.copy(alpha = alpha),
                    size = Size(filled.coerceAtLeast(size.height * fillFactor).coerceAtMost(size.width), size.height),
                    cornerRadius = radius,
                )
            }
        }
        androidx.compose.animation.AnimatedVisibility(
            visible = shownLoading,
            enter = androidx.compose.animation.fadeIn(tween(MORPH_MS, easing = FastOutSlowInEasing)) +
                androidx.compose.animation.scaleIn(
                    animationSpec = tween(MORPH_MS, easing = FastOutSlowInEasing),
                    initialScale = 0f,
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f),
                ),
            exit = androidx.compose.animation.fadeOut(tween(MORPH_MS, easing = FastOutSlowInEasing)),
        ) {
            LoadingSheen(height = height, color = if (vibrant) Color.White.copy(alpha = 0.92f) else activeColor)
        }
    }
}

private const val MORPH_MS = 450
private const val WINDOW_FEATHER_SHARE = 0.4f
private val WINDOW_FEATHER_MIN = 6.dp
private val WINDOW_FEATHER_MAX = 40.dp
private const val WINDOW_FEATHER_STEPS = 6
private const val WINDOW_FADE_MS = 500
private const val LOADING_MIN_MS = 600L
private const val SHEEN_BAND_FRACTION = 0.34f

@Composable
private fun LoadingSheen(height: Dp, color: Color) {
    val transition = androidx.compose.animation.core.rememberInfiniteTransition(label = "loadingSheen")
    val phase by transition.animateFloat(
        initialValue = -SHEEN_BAND_FRACTION,
        targetValue = 1f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = androidx.compose.animation.core.LinearEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse,
        ),
        label = "loadingSheenPhase",
    )
    Canvas(Modifier.fillMaxWidth().height(height)) {
        val band = size.width * SHEEN_BAND_FRACTION
        val x = phase * size.width
        drawRoundRect(
            brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                colorStops = arrayOf(0f to Color.Transparent, 0.5f to color, 1f to Color.Transparent),
                startX = x,
                endX = x + band,
            ),
            size = Size(size.width, size.height),
            cornerRadius = CornerRadius(size.height / 2f),
        )
    }
}

class MixPulse internal constructor() {
    internal val coverAnim = androidx.compose.animation.core.Animatable(0f)
    internal val depthAnim = androidx.compose.animation.core.Animatable(0f)
    internal var level by androidx.compose.runtime.mutableFloatStateOf(0f)
    internal var phase = 0.0

    val cover: Float get() = coverAnim.value

    fun alpha(fullAlpha: Float, restShare: Float = PULSE_REST): Float {
        val rest = fullAlpha * restShare
        val pulsed = rest + (fullAlpha - rest) * level
        return fullAlpha + (pulsed - fullAlpha) * depthAnim.value
    }
}

@Composable
fun rememberMixPulse(beatMs: Float?, playing: Boolean, enabled: Boolean): MixPulse {
    val pulse = remember { MixPulse() }
    val active = beatMs != null
    val beat by rememberUpdatedState(beatMs)
    LaunchedEffect(active, playing, enabled) {
        kotlinx.coroutines.coroutineScope {
            launch { pulse.coverAnim.animateTo(if (active) 1f else 0f, tween(COVER_MS, easing = FastOutSlowInEasing)) }
            launch { pulse.depthAnim.animateTo(if (active && playing && enabled) 1f else 0f, tween(PULSE_FADE_MS, easing = FastOutSlowInEasing)) }
            if (!enabled) return@coroutineScope
            var last = System.nanoTime()
            while ((active && playing) || pulse.depthAnim.value > 0f) {
                androidx.compose.runtime.withFrameNanos {
                    val now = System.nanoTime()
                    val dt = (now - last).coerceIn(0L, MAX_FRAME_NANOS)
                    last = now
                    val beatNanos = beat?.takeIf { it > 0f }?.let { it * 1_000_000.0 } ?: BREATH_NANOS
                    var phase = pulse.phase + dt / beatNanos
                    phase -= kotlin.math.floor(phase)
                    pulse.phase = phase
                    pulse.level = beatShape(phase.toFloat())
                }
            }
        }
    }
    return pulse
}

private fun beatShape(phase: Float): Float {
    val c = 0.5f + 0.5f * kotlin.math.cos(2f * kotlin.math.PI.toFloat() * phase)
    return c * c
}

private const val COVER_MS = 700
private const val PULSE_FADE_MS = 900
private const val PULSE_REST = 0.1f
private const val BREATH_NANOS = 1_800_000_000.0
private const val MAX_FRAME_NANOS = 100_000_000L
