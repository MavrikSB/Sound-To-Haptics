package com.sound.to.haptics.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sound.to.haptics.settings.PlaybackActivity
import com.sound.to.haptics.settings.AppSettings
import com.sound.to.haptics.ui.motion.CountUpSpring
import com.sound.to.haptics.ui.motion.EmphasizedDecelerate
import com.sound.to.haptics.ui.motion.MaterialSpringBouncy
import com.sound.to.haptics.ui.motion.PressSpring
import com.sound.to.haptics.ui.theme.Spacing
import com.sound.to.haptics.ui.LocalAmbientInteraction

@Composable
fun AnimatedIcon(
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
) {
    AnimatedContent(
        targetState = icon,
        transitionSpec = {
            (fadeIn(tween(110)) + scaleIn(initialScale = 0.5f, animationSpec = MaterialSpringBouncy))
                .togetherWith(fadeOut(tween(60)))
        },
        label = "AnimatedIcon",
    ) { current ->
        Icon(current, contentDescription, modifier = modifier, tint = tint)
    }
}

@Composable
fun SkeletonBox(
    modifier: Modifier,
    shape: Shape = MaterialTheme.shapes.small,
) {
    val cs = MaterialTheme.colorScheme
    val transition = rememberInfiniteTransition(label = "SkeletonShimmer")
    val x by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing)),
        label = "SkeletonX",
    )
    val base = cs.onSurface.copy(alpha = 0.06f)
    val highlight = cs.onSurface.copy(alpha = 0.14f)
    val brush = Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = androidx.compose.ui.geometry.Offset(-200f + x * 500f, 0f),
        end = androidx.compose.ui.geometry.Offset(100f + x * 500f, 0f),
    )
    Box(modifier = modifier.clip(shape).background(brush))
}

@Composable
fun SkeletonRow(modifier: Modifier = Modifier, trailing: Boolean = false) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.Md),
    ) {
        SkeletonBox(Modifier.size(44.dp), RoundedCornerShape(10.dp))
        androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
            SkeletonBox(Modifier.fillMaxWidth(0.6f).height(14.dp), RoundedCornerShape(4.dp))
            Spacer(Modifier.height(6.dp))
            SkeletonBox(Modifier.fillMaxWidth(0.4f).height(11.dp), RoundedCornerShape(4.dp))
        }
        if (trailing) SkeletonBox(Modifier.size(20.dp), CircleShape)
    }
}

@Composable
fun RollingNumber(
    value: Float,
    format: (Float) -> String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    color: Color = LocalContentColor.current,
    fontWeight: FontWeight? = null,
    fontFamily: androidx.compose.ui.text.font.FontFamily? = null,
) {
    val animated by animateFloatAsState(
        targetValue = value,
        animationSpec = CountUpSpring,
        label = "RollingNumber",
    )
    Text(
        text = format(animated),
        modifier = modifier,
        style = style,
        color = color,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
    )
}

@Composable
fun SectionHeader(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    val cs = MaterialTheme.colorScheme
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(36.dp).clip(CircleShape).background(com.sound.to.haptics.ui.theme.GlassAccentRed.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = com.sound.to.haptics.ui.theme.GlassAccentRed, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(Spacing.Md))
        androidx.compose.foundation.layout.Column {
            Text(
                title,
                color = cs.onSurface,
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.titleMedium,
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    color = cs.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
fun StaggeredEntrance(
    index: Int,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    content: @Composable () -> Unit,
) {
    val settings by AppSettings.state.collectAsState()
    val reduceMotion = settings.reduceMotion
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = if (reduceMotion) fadeIn(tween(1)) else fadeIn(tween(300, delayMillis = index * 60)) +
            slideInVertically(tween(320, delayMillis = index * 60)) { h -> h / 4 },
        exit = if (reduceMotion) fadeOut(tween(1)) else fadeOut(tween(120)) + scaleOut(targetScale = 0.96f, animationSpec = tween(120)),
    ) {
        content()
    }
}

@Composable
fun SuccessCheckmark(
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    color: Color = MaterialTheme.colorScheme.primary,
    strokeWidth: Dp = 3.dp,
) {
    val scale = remember { Animatable(0f) }
    val draw = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        scale.animateTo(1f, animationSpec = MaterialSpringBouncy)
        draw.animateTo(1f, animationSpec = tween(320, easing = EmphasizedDecelerate))
    }
    Canvas(modifier = modifier.size(size)) {
        val stroke = strokeWidth.toPx()
        val radius = size.toPx() / 2f - stroke / 2f
        val center = Offset(size.toPx() / 2f, size.toPx() / 2f)

        drawCircle(
            color = color.copy(alpha = 0.16f),
            radius = radius * scale.value,
            center = center,
        )

        val check = Path().apply {
            val s = radius * 0.52f
            moveTo(center.x - s, center.y * 1.02f)
            lineTo(center.x - s * 0.22f, center.y + s * 0.72f)
            lineTo(center.x + s * 1.05f, center.y - s * 0.55f)
        }
        val measure = PathMeasure().apply { setPath(check, false) }
        val visible = Path()
        measure.getSegment(0f, measure.length * draw.value, visible, true)
        drawPath(
            path = visible,
            color = color,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}
