package com.sound.to.haptics.ui.liquid

import android.os.Build
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.sound.to.haptics.ui.liquid.backdrop.Backdrop
import com.sound.to.haptics.ui.liquid.backdrop.backdrops.emptyBackdrop
import com.sound.to.haptics.ui.liquid.backdrop.drawBackdrop
import com.sound.to.haptics.ui.liquid.backdrop.effects.blur
import com.sound.to.haptics.ui.liquid.backdrop.effects.colorControls
import com.sound.to.haptics.ui.liquid.backdrop.effects.lens
import com.sound.to.haptics.ui.liquid.backdrop.effects.vibrancy
import com.sound.to.haptics.ui.liquid.backdrop.highlight.Highlight
import com.sound.to.haptics.ui.liquid.backdrop.shadow.Shadow
import com.sound.to.haptics.ui.theme.GlassRenderer
import com.sound.to.haptics.ui.theme.LightweightGlassRenderer

val LocalAppBackdrop = staticCompositionLocalOf<Backdrop> { emptyBackdrop() }

fun isLiquidGlassSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

@Stable
class LiquidGlassRenderer(val backdrop: Backdrop) : GlassRenderer {
    @Composable
    override fun render(modifier: Modifier, shape: Shape, tint: Color?): Modifier {
        if (!isLiquidGlassSupported()) return LightweightGlassRenderer.render(modifier, shape, tint)
        val light = MaterialTheme.colorScheme.background.luminance() > 0.5f
        val level = com.sound.to.haptics.settings.AppSettings.state.collectAsState().value.glassTint
        val surface = tint ?: com.sound.to.haptics.ui.glassTintColor(level, light)
        val refracts = shape is CornerBasedShape
        return modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                vibrancy()
                val frost = com.sound.to.haptics.ui.glassFrost(level)
                if (frost > 0f) colorControls(saturation = 1f - 0.55f * frost)
                blur((if (light) 8.dp.toPx() else 4.dp.toPx()) + 14.dp.toPx() * frost)
                if (refracts) lens(16.dp.toPx(), 32.dp.toPx(), depthEffect = true)
            },
            highlight = { Highlight.Default },
            shadow = { Shadow.Default },
            onDrawSurface = { drawRect(surface) },
        )
    }
}
