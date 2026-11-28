package com.sound.to.haptics.ui.bitchord

import androidx.compose.animation.core.EaseInOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sound.to.haptics.ui.liquid.backdrop.Backdrop
import com.sound.to.haptics.ui.liquid.backdrop.drawBackdrop
import com.sound.to.haptics.ui.liquid.backdrop.effects.blur

private val BAR_HEIGHT = 52.dp
private val FADE_RUN = 16.dp
private val BLUR_MAX = 24.dp
private val BLUR_SOFT = 8.dp
private const val FOOT_FADE_START = 0.6f
private const val STOPS = 8

private val FootFade = Brush.verticalGradient(
    colorStops = Array(STOPS + 1) { i ->
        val t = i / STOPS.toFloat()
        val at = FOOT_FADE_START + (1f - FOOT_FADE_START) * t
        at to Color.Black.copy(alpha = 1f - EaseInOut.transform(t))
    },
)

private val TopHeavy = Brush.verticalGradient(
    colorStops = Array(STOPS + 1) { i ->
        val t = i / STOPS.toFloat()
        t to Color.Black.copy(alpha = 1f - EaseInOut.transform(t))
    },
)

@Composable
fun rememberTopBlurEnabled(): Boolean {
    val prefs = com.sound.to.haptics.settings.AppSettings.state.collectAsState().value
    return prefs.progressiveBlur && !prefs.reduceDynamicBlur && com.sound.to.haptics.ui.liquid.isLiquidGlassSupported()
}

@Composable
fun BcTopFadeBlur(backdrop: Backdrop, alpha: () -> Float, modifier: Modifier = Modifier) {
    val status = with(LocalDensity.current) { WindowInsets.statusBars.getTop(this).toDp() }
    Box(
        modifier
            .fillMaxWidth()
            .height(status + BAR_HEIGHT + FADE_RUN)
            .graphicsLayer {
                this.alpha = alpha()
                compositingStrategy = CompositingStrategy.Offscreen
            },
    ) {
        BlurLayer(backdrop, BLUR_SOFT, FootFade)
        BlurLayer(backdrop, BLUR_MAX, TopHeavy)
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.BlurLayer(backdrop: Backdrop, radius: Dp, mask: Brush) {
    Box(
        Modifier
            .matchParentSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(mask, blendMode = BlendMode.DstIn)
            }
            .drawBackdrop(
                backdrop = backdrop,
                shape = { RectangleShape },
                effects = { blur(radius.toPx()) },
                highlight = null,
                shadow = null,
            ),
    )
}
