package com.sound.to.haptics.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ButtonColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import com.sound.to.haptics.ui.theme.GlassAccentRed
import androidx.compose.ui.draw.scale
import androidx.compose.ui.unit.dp
import com.sound.to.haptics.settings.AppSettings
import com.sound.to.haptics.ui.motion.PressSpring
import com.sound.to.haptics.ui.LocalAmbientInteraction

@Composable
fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.94f,
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val settings by AppSettings.state.collectAsState()
    val scale by animateFloatAsState(
        targetValue = if (settings.reduceMotion) 1f else if (pressed) pressedScale else 1f,
        animationSpec = if (settings.reduceMotion) tween(1) else PressSpring,
        label = "PressScale"
    )
    return this.scale(scale)
}

@Composable
fun Modifier.pressScale(pressedScale: Float = 0.94f): Modifier =
    pressScale(remember { MutableInteractionSource() }, pressedScale)

@Composable
fun PressableFilledTonalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    colors: ButtonColors? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val ambientInteraction = LocalAmbientInteraction.current
    val container = colors?.containerColor ?: MaterialTheme.colorScheme.surfaceVariant
    val tint = if (colors != null && container != MaterialTheme.colorScheme.surfaceVariant) colors.contentColor else GlassAccentRed
    Row(
        modifier
            .heightIn(min = 44.dp)
            .pressScale(interaction, pressedScale = 0.96f)
            .clip(CircleShape)
            .background(container)
            .clickable(interactionSource = interaction, indication = null) { ambientInteraction(); onClick() }
            .padding(horizontal = 18.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides tint,
            LocalTextStyle provides MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        ) { content() }
    }
}

@Composable
fun PressableOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val ambientInteraction = LocalAmbientInteraction.current
    Row(
        modifier
            .heightIn(min = 44.dp)
            .pressScale(interaction, pressedScale = 0.96f)
            .clip(CircleShape)
            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
            .clickable(interactionSource = interaction, indication = null) { ambientInteraction(); onClick() }
            .padding(horizontal = 18.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides MaterialTheme.colorScheme.onBackground,
            LocalTextStyle provides MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
        ) { content() }
    }
}
