package com.sound.to.haptics.ui.bitchord

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateTo
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathNode
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.graphics.vector.toPath
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.Dp

private const val SKIP_DURATION_MS = 600
private const val FRONT_GONE = 0.35f
private const val SETTLED = 0.90f
private const val NEW_ONSET = 0.28f
private const val CIRCLE_DIAMETER = 1.7f
private const val CIRCLE_ALPHA = 0.08f
private const val CIRCLE_FEATHER_START = 0.92f
private const val CIRCLE_IN_MS = 45
private const val CIRCLE_OUT_MS = 100
private const val CIRCLE_HOLD_MS = 125
private const val MAX_START_SLOPE = 2f
private const val MS_PER_SECOND = 1000f

class PlayerSkipMotion internal constructor(internal val reduceMotion: () -> Boolean) {
    internal var cycles by mutableStateOf(AnimationState(0f))
    internal var requestedCycles by mutableIntStateOf(0)
    internal var targetCycles by mutableFloatStateOf(0f)

    fun onTap() {
        targetCycles = playerSkipTarget(cycles.value, targetCycles)
        requestedCycles++
    }
}

internal fun playerSkipTarget(cycles: Float, target: Float): Float {
    val boundary = cycles - cycles % 1f + 1f
    return if (cycles < target) boundary + 1f else boundary
}

@Composable
fun rememberPlayerSkipMotion(reduceMotion: Boolean): PlayerSkipMotion {
    val reduce = rememberUpdatedState(reduceMotion)
    val motion = remember { PlayerSkipMotion { reduce.value } }
    LaunchedEffect(motion.requestedCycles, reduceMotion) {
        val cycles = motion.cycles
        val target = motion.targetCycles
        val distance = target - cycles.value
        if (reduceMotion) {
            motion.cycles = AnimationState(target)
        } else if (distance > 0f) {
            val continuing = cycles.isRunning
            val velocity = if (continuing && cycles.velocity > 0f) cycles.velocity else distance * MS_PER_SECOND / SKIP_DURATION_MS
            val duration = minOf(SKIP_DURATION_MS, (MAX_START_SLOPE * distance * MS_PER_SECOND / velocity).toInt()).coerceAtLeast(1)
            val slope = (velocity * duration / (distance * MS_PER_SECOND)).coerceIn(0f, MAX_START_SLOPE)
            cycles.animateTo(
                targetValue = target,
                animationSpec = tween(
                    durationMillis = duration,
                    easing = Easing { t -> (slope - 1f) * t * t * t + 2f * (1f - slope) * t * t + slope * t },
                ),
                sequentialAnimation = continuing,
            )
        }
    }
    return motion
}

internal data class SkipPose(val frontScale: Float, val frontAlpha: Float, val survivorTravel: Float, val newScale: Float, val newAlpha: Float)

internal fun playerSkipPose(progress: Float): SkipPose {
    val p = progress.coerceIn(0f, 1f)
    val contraction = (p / FRONT_GONE).coerceIn(0f, 1f)
    val growth = smoothStep((p - NEW_ONSET) / (SETTLED - NEW_ONSET))
    return SkipPose(1f - smoothStep(contraction), 1f - smoothStep(contraction * contraction), travel(p / SETTLED), growth, growth)
}

private fun smoothStep(progress: Float): Float {
    val t = progress.coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

private fun travel(progress: Float): Float {
    val t = progress.coerceIn(0f, 1f)
    return t + t * t * (1f - t)
}

@Composable
fun PlayerSkipGlyph(
    icon: Int,
    motion: PlayerSkipMotion,
    contentDescription: String,
    tint: Color,
    modifier: Modifier = Modifier,
    previous: Boolean = false,
) {
    val vector = ImageVector.vectorResource(icon)
    val arrows = remember(vector) {
        firstPath(vector.root)?.let { SkipArrows(it.pathData, previous) }
    }
    Icon(
        painter = rememberVectorPainter(vector),
        contentDescription = contentDescription,
        tint = tint,
        modifier = modifier.drawWithContent {
            val p = motion.cycles.value % 1f
            if (arrows == null || motion.reduceMotion() || p == 0f || p >= SETTLED) {
                drawContent()
            } else {
                val pose = playerSkipPose(p)
                scale(size.width / vector.viewportWidth, size.height / vector.viewportHeight, pivot = Offset.Zero) {
                    if (pose.frontAlpha > 0f && pose.frontScale > 0f) {
                        scale(pose.frontScale, pivot = arrows.frontCenter) { drawPath(arrows.front, tint, alpha = pose.frontAlpha) }
                    }
                    translate(arrows.shiftX * pose.survivorTravel, arrows.shiftY * pose.survivorTravel) { drawPath(arrows.back, tint) }
                    if (pose.newAlpha > 0f && pose.newScale > 0f) {
                        scale(pose.newScale, pivot = arrows.backCenter) { drawPath(arrows.back, tint, alpha = pose.newAlpha) }
                    }
                }
            }
        },
    )
}

private fun firstPath(group: VectorGroup): VectorPath? {
    if (group.size == 0) return null
    return when (val node = group[0]) {
        is VectorPath -> node
        is VectorGroup -> firstPath(node)
    }
}

private class SkipArrows(nodes: List<PathNode>, previous: Boolean) {
    val back: Path
    val front: Path
    val backCenter: Offset
    val frontCenter: Offset
    val shiftX: Float
    val shiftY: Float

    init {
        val split = nodes.indexOfLast { it is PathNode.MoveTo }
        val first = nodes.subList(0, split).toPath()
        val second = nodes.subList(split, nodes.size).toPath()
        val firstLeads = (first.getBounds().center.x > second.getBounds().center.x) != previous
        back = if (firstLeads) second else first
        front = if (firstLeads) first else second
        backCenter = back.getBounds().center
        frontCenter = front.getBounds().center
        shiftX = frontCenter.x - backCenter.x
        shiftY = frontCenter.y - backCenter.y
    }
}

@Composable
internal fun Modifier.playerSkipPressCircle(
    motion: PlayerSkipMotion,
    interactionSource: MutableInteractionSource,
    enabled: Boolean,
    tint: Color,
    glyphSize: Dp,
    diameter: Dp,
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val opacity = remember { Animatable(0f) }
    val hold = remember { Animatable(0f) }
    var consumed by remember { mutableIntStateOf(motion.requestedCycles) }
    val reduce = motion.reduceMotion()
    LaunchedEffect(pressed, motion.requestedCycles, enabled, reduce) {
        val clicked = motion.requestedCycles != consumed
        consumed = motion.requestedCycles
        val target = motion.targetCycles
        if (!enabled || reduce) {
            opacity.snapTo(0f)
        } else if (pressed || clicked || motion.cycles.value < target) {
            opacity.animateTo(1f, tween(CIRCLE_IN_MS, easing = LinearOutSlowInEasing))
            if (!pressed) {
                hold.snapTo(0f)
                hold.animateTo(1f, tween(CIRCLE_HOLD_MS))
                opacity.animateTo(0f, tween(CIRCLE_OUT_MS))
            }
        } else {
            opacity.animateTo(0f, tween(CIRCLE_OUT_MS))
        }
    }
    return drawWithCache {
        val radius = minOf(diameter.toPx(), glyphSize.toPx() * CIRCLE_DIAMETER) / 2f
        val fill = tint.copy(alpha = tint.alpha * CIRCLE_ALPHA)
        val brush = Brush.radialGradient(
            0f to fill,
            CIRCLE_FEATHER_START to fill,
            1f to tint.copy(alpha = 0f),
            center = Offset(size.width / 2f, size.height / 2f),
            radius = radius,
        )
        onDrawBehind { if (enabled && !reduce) drawCircle(brush, radius = radius, alpha = opacity.value) }
    }
}
