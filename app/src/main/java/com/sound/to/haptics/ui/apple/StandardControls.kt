package com.sound.to.haptics.ui.apple

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import com.sound.to.haptics.ui.pressScale
import com.sound.to.haptics.ui.theme.GlassAccentRed

private val SwitchOff = Color(0xFF787880)

@Composable
internal fun StandardSwitch(checked: Boolean, onToggle: () -> Unit, enabled: Boolean, modifier: Modifier = Modifier) {
    val dark = androidx.compose.material3.MaterialTheme.colorScheme.background.luminance() < 0.5f
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val position by animateFloatAsState(if (checked) 1f else 0f, spring(dampingRatio = 0.78f, stiffness = 700f), label = "switchThumb")
    val stretch by animateFloatAsState(if (pressed) 1.18f else 1f, spring(dampingRatio = 0.7f, stiffness = 900f), label = "switchStretch")
    val track by animateColorAsState(
        when {
            checked && dark -> Color(0xFF30D158)
            checked -> Color(0xFF34C759)
            else -> Color(0xFF8E8E93).copy(alpha = if (dark) 0.36f else 0.22f)
        },
        label = "switchTrack",
    )
    Box(
        modifier
            .alpha(if (enabled) 1f else 0.45f)
            .size(width = 64.dp, height = 28.dp)
            .clip(CircleShape)
            .background(track)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onToggle),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .graphicsLayer {
                    translationX = (2.dp.toPx() + (64 - 40 - 4).dp.toPx() * position)
                    transformOrigin = TransformOrigin(if (checked) 1f else 0f, 0.5f)
                    scaleX = stretch
                }
                .size(width = 40.dp, height = 24.dp)
                .shadow(2.dp, CircleShape)
                .background(Color.White, CircleShape),
        )
    }
}

@Composable
internal fun StandardSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val onChange by rememberUpdatedState(onValueChange)
    var dragging by remember { mutableStateOf(false) }
    val thumbScale by animateFloatAsState(if (dragging) 1.15f else 1f, spring(dampingRatio = 0.7f, stiffness = 900f), label = "sliderThumb")
    val span = (valueRange.endInclusive - valueRange.start).takeIf { it > 0f } ?: 1f
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val thumb = 40.dp
    val thumbHeight = 24.dp
    BoxWithConstraints(modifier.padding(horizontal = 10.dp).fillMaxWidth().height(32.dp), contentAlignment = Alignment.CenterStart) {
        val widthPx = constraints.maxWidth.toFloat()
        val trackWidth = maxWidth
        fun valueAt(x: Float): Float {
            val f = (x / widthPx.coerceAtLeast(1f)).coerceIn(0f, 1f)
            return valueRange.start + f * span
        }
        val input = Modifier
            .pointerInput(widthPx) { detectTapGestures { onChange(valueAt(it.x)) } }
            .pointerInput(widthPx) {
                detectHorizontalDragGestures(
                    onDragStart = { dragging = true; onChange(valueAt(it.x)) },
                    onDragEnd = { dragging = false },
                    onDragCancel = { dragging = false },
                ) { change, _ -> change.consume(); onChange(valueAt(change.position.x)) }
            }
        Box(Modifier.fillMaxWidth().fillMaxHeight().then(input)) {
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(SwitchOff.copy(alpha = 0.3f)),
            ) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(fraction).background(accent))
            }
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = (trackWidth * fraction - thumb / 2).coerceIn(-thumb / 4, trackWidth - thumb * 3 / 4))
                    .size(width = thumb, height = thumbHeight)
                    .scale(thumbScale)
                    .shadow(4.dp, CircleShape)
                    .background(Color.White, CircleShape),
            )
        }
    }
}
