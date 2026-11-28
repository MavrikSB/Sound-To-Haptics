package com.sound.to.haptics.ui.bitchord

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.first
import kotlin.math.abs

private const val SWAP_DAMPING = 0.68f
private const val SWAP_STIFFNESS = 170f
private const val SWAP_THRESHOLD = 0.0001f
private const val MIN_SCALE = 0.35f
private const val MAX_SCALE = 1.08f
private const val BLUR_FRACTION = 0.16f
private const val PRESS_SCALE = 0.90f
private const val PRESS_MS = 100
private const val CIRCLE_HOLD_MS = 85
private const val CIRCLE_REMAINING = 0.20f
private const val CIRCLE_DIAMETER = 1.7f
private const val CIRCLE_ALPHA = 0.08f
private const val CIRCLE_FEATHER_START = 0.92f
private const val CIRCLE_IN_MS = 45
private const val CIRCLE_OUT_MS = 100
private val PRESS_CIRCLE_MAX = 60.dp

internal fun symbolScale(weight: Float): Float = weight.coerceIn(MIN_SCALE, MAX_SCALE)

internal fun symbolAlpha(weight: Float): Float {
    val w = weight.coerceIn(0f, 1f)
    return w * w * (3f - 2f * w)
}

internal fun symbolBlur(weight: Float): Float = BLUR_FRACTION * (1f - weight.coerceIn(0f, 1f))

@Composable
fun PlayPauseGlyph(
    isPlaying: Boolean,
    playIcon: Int,
    pauseIcon: Int,
    size: Dp,
    touchSize: Dp,
    enabled: Boolean,
    reduceMotion: Boolean,
    onClick: () -> Unit,
) {
    val tap = rememberTap()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val phase = remember { Animatable(if (isPlaying) 1f else 0f, visibilityThreshold = SWAP_THRESHOLD) }
    var taps by remember { mutableIntStateOf(0) }
    LaunchedEffect(isPlaying, reduceMotion) {
        val target = if (isPlaying) 1f else 0f
        if (reduceMotion) phase.snapTo(target) else phase.animateTo(target, spring(SWAP_DAMPING, SWAP_STIFFNESS, SWAP_THRESHOLD))
    }
    val pressScale by animateFloatAsState(
        if (pressed && !reduceMotion) PRESS_SCALE else 1f,
        tween(PRESS_MS, easing = LinearOutSlowInEasing),
        label = "playPausePress",
    )
    val alpha by animateFloatAsState(if (enabled) 1f else 0.3f, label = "playPauseAlpha")
    val tint = Color.White.copy(alpha = alpha)
    Box(
        Modifier
            .size(touchSize)
            .pressCircle(interaction, taps, !reduceMotion && enabled, tint, size, settled = { abs(phase.value - (if (isPlaying) 1f else 0f)) <= CIRCLE_REMAINING })
            .clickable(interactionSource = interaction, indication = null, enabled = enabled) {
                taps++
                tap()
                onClick()
            }
            .semantics { contentDescription = if (isPlaying) "Pause" else "Play" },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(size).graphicsLayer { scaleX = pressScale; scaleY = pressScale }) {
            for (pause in listOf(false, true)) {
                Icon(
                    painterResource(if (pause) pauseIcon else playIcon),
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer {
                            val weight = if (pause) phase.value else 1f - phase.value
                            this.alpha = symbolAlpha(weight)
                            val radius = this.size.width * symbolBlur(weight)
                            renderEffect = if (this.alpha > 0f && radius > 0f) BlurEffect(radius, radius, TileMode.Decal) else null
                        }
                        .graphicsLayer {
                            val weight = if (pause) phase.value else 1f - phase.value
                            val scale = symbolScale(weight)
                            scaleX = scale
                            scaleY = scale
                        },
                )
            }
        }
    }
}

@Composable
private fun Modifier.pressCircle(
    interaction: MutableInteractionSource,
    trigger: Int,
    enabled: Boolean,
    tint: Color,
    glyphSize: Dp,
    settled: () -> Boolean,
): Modifier {
    val pressed by interaction.collectIsPressedAsState()
    val opacity = remember { Animatable(0f) }
    val hold = remember { Animatable(0f) }
    var consumed by remember { mutableIntStateOf(trigger) }
    val isSettled by rememberUpdatedState(settled)
    LaunchedEffect(pressed, trigger, enabled) {
        val clicked = trigger != consumed
        consumed = trigger
        if (!enabled) {
            opacity.snapTo(0f)
        } else if (pressed || clicked) {
            opacity.animateTo(1f, tween(CIRCLE_IN_MS, easing = LinearOutSlowInEasing))
            if (!pressed) {
                hold.snapTo(0f)
                hold.animateTo(1f, tween(CIRCLE_HOLD_MS))
                snapshotFlow { isSettled() }.first { it }
                opacity.animateTo(0f, tween(CIRCLE_OUT_MS))
            }
        } else {
            opacity.animateTo(0f, tween(CIRCLE_OUT_MS))
        }
    }
    return drawWithCache {
        val radius = minOf(PRESS_CIRCLE_MAX.toPx(), glyphSize.toPx() * CIRCLE_DIAMETER) / 2f
        val fill = tint.copy(alpha = tint.alpha * CIRCLE_ALPHA)
        val brush = Brush.radialGradient(
            0f to fill,
            CIRCLE_FEATHER_START to fill,
            1f to tint.copy(alpha = 0f),
            center = Offset(size.width / 2f, size.height / 2f),
            radius = radius,
        )
        onDrawBehind { if (enabled) drawCircle(brush, radius = radius, alpha = opacity.value) }
    }
}
