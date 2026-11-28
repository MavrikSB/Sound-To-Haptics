package com.sound.to.haptics.ui.liquid.components

import androidx.compose.ui.graphics.luminance
import com.sound.to.haptics.ui.liquid.backdrop.effects.colorControls
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.kyant.shapes.Capsule
import com.sound.to.haptics.ui.liquid.backdrop.Backdrop
import com.sound.to.haptics.ui.liquid.backdrop.drawBackdrop
import com.sound.to.haptics.ui.liquid.backdrop.effects.blur
import com.sound.to.haptics.ui.liquid.backdrop.effects.lens
import com.sound.to.haptics.ui.liquid.backdrop.effects.vibrancy
import com.sound.to.haptics.ui.liquid.utils.InteractiveHighlight
import kotlin.math.tanh

@Composable
fun LiquidCircleButton(
    onClick: () -> Unit,
    backdrop: Backdrop,
    size: Dp,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    surfaceColor: Color = Color.Unspecified,
    content: @Composable BoxScope.() -> Unit,
) {
    val animationScope = rememberCoroutineScope()
    val tintLevel = com.sound.to.haptics.ui.glassTintLevel()
    val frost = com.sound.to.haptics.ui.glassFrost(tintLevel)
    val frostColor = com.sound.to.haptics.ui.glassFrostOver(Color.Transparent, tintLevel, androidx.compose.material3.MaterialTheme.colorScheme.background.luminance() > 0.5f)
    val interactiveHighlight = remember(animationScope) { InteractiveHighlight(animationScope = animationScope) }
    Box(
        modifier
            .size(size)
            .drawBackdrop(
                backdrop = backdrop,
                shape = { Capsule() },
                effects = {
                    vibrancy()
                    if (frost > 0f) colorControls(saturation = 1f - 0.55f * frost)
                    blur(2f.dp.toPx() + 14f.dp.toPx() * frost)
                    lens(size.toPx() * 0.25f, size.toPx() * 0.5f)
                },
                layerBlock = {
                    val progress = interactiveHighlight.pressProgress
                    val scale = lerp(1f, 1f + 6f.dp.toPx() / this.size.height, progress)
                    val maxOffset = this.size.minDimension
                    val offset = interactiveHighlight.offset
                    translationX = maxOffset * tanh(0.05f * offset.x / maxOffset)
                    translationY = maxOffset * tanh(0.05f * offset.y / maxOffset)
                    scaleX = scale
                    scaleY = scale
                },
                onDrawSurface = {
                    if (frost > 0f) drawRect(frostColor)
                    if (surfaceColor.isSpecified) drawRect(surfaceColor)
                },
            )
            .clickable(interactionSource = null, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .then(interactiveHighlight.modifier)
            .then(interactiveHighlight.gestureModifier),
        contentAlignment = Alignment.Center,
        content = content,
    )
}
