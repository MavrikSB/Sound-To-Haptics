package com.sound.to.haptics.ui.bitchord

import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.isSupported
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.unit.dp
import com.sound.to.haptics.settings.AppSettings
import com.sound.to.haptics.settings.PlayerTheme

private const val CHROME_ALPHA_DROP = 0.15f
private const val VIBRANT_CHROME_FLOOR = 0.12f
private const val CIRCLE_DISC_DODGE_GAIN = 2.5f
const val CIRCLE_DISC_ALPHA = 0.18f
const val SLIDER_TRACK_ALPHA = 0.6f

val VibrantChromeInk = Color(0xFF999999).copy(alpha = 1f - CHROME_ALPHA_DROP)
val BrightChromeInk = Color(0xFFAAAAAA)
val SliderChromeInk = Color(0xFFB0B0B0)

val LocalPlainChrome = staticCompositionLocalOf { false }

@Composable
fun playerChrome(): Boolean = !LocalPlainChrome.current && AppSettings.state.collectAsState().value.playerTheme == PlayerTheme.ARTWORK

fun Modifier.additiveChrome(enabled: Boolean): Modifier =
    if (!enabled) {
        this
    } else {
        drawWithCache {
            val layer = obtainGraphicsLayer().apply { blendMode = BlendMode.Plus }
            onDrawWithContent {
                layer.record { this@onDrawWithContent.drawContent() }
                drawLayer(layer)
            }
        }
    }

fun Modifier.vibrantChrome(enabled: Boolean): Modifier =
    if (!enabled || !BlendMode.ColorDodge.isSupported()) {
        additiveChrome(enabled)
    } else {
        drawWithCache {
            val floor = obtainGraphicsLayer().apply {
                blendMode = BlendMode.Plus
                alpha = VIBRANT_CHROME_FLOOR
            }
            val dodge = obtainGraphicsLayer().apply { blendMode = BlendMode.ColorDodge }
            onDrawWithContent {
                floor.record { this@onDrawWithContent.drawContent() }
                dodge.record { this@onDrawWithContent.drawContent() }
                drawLayer(floor)
                drawLayer(dodge)
            }
        }
    }

fun discFill(chrome: Boolean, alpha: Float = CIRCLE_DISC_ALPHA): Color =
    if (chrome) VibrantChromeInk.copy(alpha = (alpha * CIRCLE_DISC_DODGE_GAIN).coerceAtMost(1f)) else Color.White.copy(alpha = alpha)

fun Modifier.discRim(shape: Shape): Modifier = border(
    width = 1.dp,
    brush = Brush.verticalGradient(0f to Color.White.copy(alpha = 0.42f), 1f to Color.White.copy(alpha = 0.14f)),
    shape = shape,
)
