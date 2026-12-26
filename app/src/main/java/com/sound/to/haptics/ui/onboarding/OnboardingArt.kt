package com.sound.to.haptics.ui.onboarding

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import com.sound.to.haptics.ui.theme.GlassAccentRed

@Composable
internal fun RestingPhone(resting: Boolean, modifier: Modifier) {
    val loop = if (resting) remember { mutableFloatStateOf(0.3f) }
    else rememberInfiniteTransition(label = "rest").animateFloat(0f, 1f, infiniteRepeatable(tween(8_000, easing = LinearEasing)), label = "rest")
    val ink = MaterialTheme.colorScheme.onBackground
    val background = MaterialTheme.colorScheme.background
    fun shade(alpha: Float) = ink.copy(alpha = alpha).compositeOver(background)
    val (dark, middle, light) = Triple(shade(0.18f), shade(0.28f), shade(0.42f))
    Canvas(modifier) {
        scale(size.width / 300f, size.width / 300f, Offset.Zero) {
            val couch = smooth((loop.value - 0.44f) / 0.06f) - smooth((loop.value - 0.94f) / 0.06f)
            val scene = (loop.value * 2f) % 1f
            bed(1f - couch, dark, middle, light)
            couch(couch, dark, middle, light)
            val shown = smooth((scene - 0.06f) / 0.12f) * (1f - smooth((scene - 0.88f) / 0.1f))
            val y = 119f - 50f * (1f - smooth((scene - 0.12f) / 0.3f))
            block(ink, 146f, y, 74f, 10f, 4f, shown)
            block(GlassAccentRed, 149f, y + 2f, 68f, 4f, 2f, shown)
        }
    }
}

private fun smooth(x: Float): Float = x.coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }

private fun DrawScope.block(color: Color, x: Float, y: Float, w: Float, h: Float, r: Float, alpha: Float) =
    drawRoundRect(color, Offset(x, y), Size(w, h), CornerRadius(r), alpha = alpha)

private fun DrawScope.bed(alpha: Float, dark: Color, middle: Color, light: Color) {
    block(dark, 24f, 66f, 12f, 122f, 6f, alpha)
    block(dark, 264f, 122f, 12f, 66f, 6f, alpha)
    block(dark, 30f, 158f, 240f, 12f, 4f, alpha)
    block(middle, 36f, 129f, 228f, 32f, 10f, alpha)
    block(light, 42f, 109f, 58f, 24f, 11f, alpha)
}

private fun DrawScope.couch(alpha: Float, dark: Color, middle: Color, light: Color) {
    block(dark, 56f, 178f, 8f, 14f, 3f, alpha)
    block(dark, 236f, 178f, 8f, 14f, 3f, alpha)
    block(dark, 42f, 70f, 216f, 110f, 20f, alpha)
    block(middle, 52f, 129f, 196f, 34f, 10f, alpha)
    block(light, 26f, 106f, 34f, 78f, 15f, alpha)
    block(light, 240f, 106f, 34f, 78f, 15f, alpha)
}
