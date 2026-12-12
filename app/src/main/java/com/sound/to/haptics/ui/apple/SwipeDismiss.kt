package com.sound.to.haptics.ui.apple

import androidx.compose.ui.layout.positionInWindow

import androidx.compose.ui.layout.onGloballyPositioned

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp

@Composable
fun Modifier.swipeDownToDismiss(
    offset: Animatable<Float, AnimationVector1D>,
    threshold: Float,
    enabled: Boolean = true,
    onDismiss: () -> Unit,
): Modifier {
    val scope = rememberCoroutineScope()
    val dismiss by rememberUpdatedState(onDismiss)
    val limit by rememberUpdatedState(threshold)
    val sheet = com.sound.to.haptics.ui.motion.LocalPlayerSheet.current
    val coords = androidx.compose.runtime.remember { arrayOfNulls<androidx.compose.ui.layout.LayoutCoordinates>(1) }
    fun windowY(change: androidx.compose.ui.input.pointer.PointerInputChange): Float =
        change.position.y + (coords[0]?.takeIf { it.isAttached }?.let { it.positionInWindow().y } ?: 0f)
    return this.then(androidx.compose.ui.Modifier.onGloballyPositioned { coords[0] = it }).pointerInput(enabled, sheet) {
        if (!enabled) return@pointerInput
        val slop = viewConfiguration.touchSlop
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (com.sound.to.haptics.ui.liquid.utils.GlassPointers.claimed(down.id)) return@awaitEachGesture
            var lastY = windowY(down)
            val velocity = VelocityTracker().apply { addPosition(down.uptimeMillis, Offset(down.position.x, lastY)) }
            var total = Offset.Zero
            var dragging = false
            while (true) {
                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) break
                val y = windowY(change)
                val delta = Offset(change.positionChange().x, y - lastY)
                lastY = y
                velocity.addPosition(change.uptimeMillis, Offset(change.position.x, y))
                if (!dragging) {
                    if (change.isConsumed) break
                    total += delta
                    val sideways = abs(total.x) > slop && abs(total.x) >= abs(total.y)
                    val upward = total.y < -slop && abs(total.y) > abs(total.x)
                    if (sideways || upward) break
                    if (total.y <= slop) continue
                    dragging = true
                }
                change.consume()
                if (sheet != null) sheet.drag(delta.y) else scope.launch { offset.snapTo((offset.value + delta.y).coerceAtLeast(0f)) }
            }
            if (dragging && sheet != null) {
                sheet.release(velocity.calculateVelocity().y)
            } else if (dragging) {
                val v = velocity.calculateVelocity().y
                scope.launch {
                    if (offset.value > limit || (v > 1200f && offset.value > 0f)) {
                        dismiss()
                    } else {
                        offset.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium), v)
                    }
                }
            }
        }
    }
}

@Composable
fun PullDownToTuck(onTuck: () -> Unit, content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit) {
    val pull = androidx.compose.runtime.remember { Animatable(0f) }
    val threshold = with(androidx.compose.ui.platform.LocalDensity.current) { 140.dp.toPx() }
    val sheeted = com.sound.to.haptics.ui.motion.LocalPlayerSheet.current != null
    androidx.compose.foundation.layout.Box(
        Modifier
            .fillMaxSize()
            .swipeDownToDismiss(pull, threshold, onDismiss = onTuck)
            .offset { IntOffset(0, pull.value.roundToInt()) }
            .clip(RoundedCornerShape(if (pull.value > 1f && !sheeted) 28.dp else 0.dp)),
        content = content,
    )
}
