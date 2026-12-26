package com.sound.to.haptics.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.DrawResult
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.sound.to.haptics.settings.AppSettings
import com.sound.to.haptics.ui.components.AppChrome
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay

private const val DRIFTING_PER_SCREEN = 44
private const val DRIFTING_MAX = 110
private const val SCREEN_AREA_DP = 412f * 915f
private const val DRIFT_FRAME_MS = 33L
private val LightThemeSnow = Color(0xFF7F9BB8)

@Composable
fun SnowBackground(modifier: Modifier = Modifier) {
    val christmas by Holidays.christmas.collectAsState()
    val still = AppSettings.state.collectAsState().value.reduceMotion
    val strength by animateFloatAsState(if (christmas && !still) 1f else 0f, tween(1_600), label = "snowBackground")
    if (strength <= 0f) return
    val seconds = remember { mutableFloatStateOf(0f) }
    if (!AppChrome.playerExpanded) {
        LaunchedEffect(Unit) {
            val start = withFrameNanos { it } - (seconds.floatValue * 1e9).toLong()
            while (true) {
                seconds.floatValue = (withFrameNanos { it } - start) / 1e9f
                delay(DRIFT_FRAME_MS)
            }
        }
    }
    val tint = if (MaterialTheme.colorScheme.background.luminance() > 0.5f) ColorFilter.tint(LightThemeSnow) else null
    Spacer(modifier.fillMaxSize().drawWithCache { drift(tint, { seconds.floatValue }, { strength }) })
}

private class DriftingFlake(r: Random) {
    val depth = r.nextFloat().pow(1.25f)
    val crystal = depth > 0.45f && r.nextFloat() < 0.6f
    val x = r.nextFloat()
    val phase = r.nextFloat()
    val size = if (crystal) 8f + depth * 9f else 3.5f + depth * 7f
    val speed = 10f + depth * 20f + r.nextFloat() * 4f
    val sway = 5f + r.nextFloat() * 13f
    val swayRate = 0.25f + r.nextFloat() * 0.35f
    val spin = (r.nextFloat() - 0.5f) * 24f
    val alpha = 0.3f + depth * 0.28f
}

private fun CacheDrawScope.drift(tint: ColorFilter?, time: () -> Float, strength: () -> Float): DrawResult {
    val spriteSize = Size(SPRITE_PX.toFloat(), SPRITE_PX.toFloat())
    val soft = rasterize(spriteSize) { softFlake() }!!
    val star = rasterize(spriteSize) { crystalFlake() }!!
    val src = IntSize(SPRITE_PX, SPRITE_PX)
    val dp = density
    val area = size.width / dp * (size.height / dp)
    val random = Random(24)
    val flakes = List((area / SCREEN_AREA_DP * DRIFTING_PER_SCREEN).roundToInt().coerceIn(0, DRIFTING_MAX)) { DriftingFlake(random) }
    return onDrawBehind {
        val t = time()
        for (flake in flakes) {
            val side = flake.size * dp
            val run = size.height + side * 2
            val fallen = flake.phase + t * flake.speed * dp / run
            val lap = floor(fallen)
            val cy = (fallen - lap) * run - side
            val cx = (flake.x + lap * 0.618f) % 1f * size.width + sin(t * flake.swayRate + flake.phase * 6.28f) * flake.sway * dp
            val px = side.roundToInt().coerceAtLeast(1)
            rotate(flake.spin * t, pivot = Offset(cx, cy)) {
                drawImage(
                    if (flake.crystal) star else soft,
                    IntOffset.Zero,
                    src,
                    IntOffset((cx - side / 2f).roundToInt(), (cy - side / 2f).roundToInt()),
                    IntSize(px, px),
                    alpha = flake.alpha * strength(),
                    colorFilter = tint,
                )
            }
        }
    }
}

internal fun CacheDrawScope.rasterize(size: Size, block: DrawScope.() -> Unit): ImageBitmap? {
    val w = ceil(size.width).toInt()
    val h = ceil(size.height).toInt()
    if (w <= 0 || h <= 0) return null
    val image = ImageBitmap(w, h)
    CanvasDrawScope().draw(this, layoutDirection, Canvas(image), Size(w.toFloat(), h.toFloat()), block)
    return image
}

private const val SNOW_SECONDS = 9f
private const val SNOW_FADE = 1.4f
private const val FLAKES = 72

private const val SPRITE_PX = 64

@Composable
fun Snowfall(burst: Int, modifier: Modifier = Modifier) {
    val clock = remember { mutableFloatStateOf(-1f) }
    LaunchedEffect(burst) {
        if (burst == 0) return@LaunchedEffect
        val start = withFrameNanos { it }
        do {
            val t = (withFrameNanos { it } - start) / 1_000_000_000f
            clock.floatValue = t
        } while (t < SNOW_SECONDS)
        clock.floatValue = -1f
    }
    val snowing by remember { derivedStateOf { clock.floatValue >= 0f } }
    if (!snowing) return
    val flakes = remember(burst) { Flakes(Random(burst)) }
    Spacer(
        modifier
            .fillMaxSize()
            .drawWithCache { snow(flakes) { clock.floatValue } },
    )
}

private class Flakes(r: Random) {
    val x = FloatArray(FLAKES)
    val delay = FloatArray(FLAKES)
    val size = FloatArray(FLAKES)
    val speed = FloatArray(FLAKES)
    val sway = FloatArray(FLAKES)
    val swayRate = FloatArray(FLAKES)
    val phase = FloatArray(FLAKES)
    val spin = FloatArray(FLAKES)
    val alpha = FloatArray(FLAKES)
    val crystal = BooleanArray(FLAKES)

    init {
        for (i in 0 until FLAKES) {
            val depth = r.nextFloat().pow(1.4f)
            x[i] = r.nextFloat()
            delay[i] = r.nextFloat() * 2.6f
            crystal[i] = depth > 0.4f && r.nextFloat() < 0.75f
            size[i] = if (crystal[i]) 7f + depth * 11f else 3f + depth * 6f
            speed[i] = 70f + depth * 150f + r.nextFloat() * 30f
            sway[i] = 6f + r.nextFloat() * 18f
            swayRate[i] = (0.25f + r.nextFloat() * 0.45f) * 2 * PI.toFloat()
            phase[i] = r.nextFloat() * 2 * PI.toFloat()
            spin[i] = (r.nextFloat() - 0.5f) * 90f
            alpha[i] = 0.55f + depth * 0.45f
        }
    }
}

private fun CacheDrawScope.snow(flakes: Flakes, time: () -> Float): DrawResult {
    val spriteSize = Size(SPRITE_PX.toFloat(), SPRITE_PX.toFloat())
    val soft = rasterize(spriteSize) { softFlake() }!!
    val star = rasterize(spriteSize) { crystalFlake() }!!
    val src = IntSize(SPRITE_PX, SPRITE_PX)
    val dp = density
    return onDrawBehind {
        val t = time()
        if (t < 0f) return@onDrawBehind
        val fade = ((SNOW_SECONDS - t) / SNOW_FADE).coerceIn(0f, 1f)
        val height = size.height
        for (i in 0 until FLAKES) {
            val local = t - flakes.delay[i]
            if (local < 0f) continue
            val side = flakes.size[i] * dp
            val cy = -side + local * flakes.speed[i] * dp
            if (cy - side > height) continue
            val cx = flakes.x[i] * size.width + sin(local * flakes.swayRate[i] + flakes.phase[i]) * flakes.sway[i] * dp
            val px = side.roundToInt().coerceAtLeast(1)
            val dst = IntOffset((cx - px / 2f).roundToInt(), (cy - px / 2f).roundToInt())
            val a = flakes.alpha[i] * fade
            if (flakes.crystal[i]) {
                rotate(flakes.spin[i] * local, pivot = Offset(cx, cy)) {
                    drawImage(star, IntOffset.Zero, src, dst, IntSize(px, px), alpha = a)
                }
            } else {
                drawImage(soft, IntOffset.Zero, src, dst, IntSize(px, px), alpha = a)
            }
        }
    }
}

private fun DrawScope.softFlake() {
    val c = center
    drawCircle(
        Brush.radialGradient(
            0f to Color.White,
            0.35f to Color.White.copy(alpha = 0.85f),
            1f to Color.White.copy(alpha = 0f),
            center = c,
            radius = size.minDimension / 2,
        ),
        radius = size.minDimension / 2,
        center = c,
    )
}

private fun DrawScope.crystalFlake() {
    val c = center
    val r = size.minDimension / 2
    drawCircle(
        Brush.radialGradient(
            0f to Color.White.copy(alpha = 0.35f),
            1f to Color.White.copy(alpha = 0f),
            center = c,
            radius = r,
        ),
        radius = r,
        center = c,
    )
    val arm = r * 0.86f
    val width = r * 0.11f
    fun line(a: Float, from: Float, to: Float, ox: Float = c.x, oy: Float = c.y) {
        drawLine(
            Color.White,
            Offset(ox + cos(a) * from, oy + sin(a) * from),
            Offset(ox + cos(a) * to, oy + sin(a) * to),
            strokeWidth = width,
            cap = StrokeCap.Round,
        )
    }
    for (k in 0 until 6) {
        val a = k * PI.toFloat() / 3
        line(a, 0f, arm)
        for ((at, len) in listOf(0.48f to 0.26f, 0.72f to 0.18f)) {
            val bx = c.x + cos(a) * arm * at
            val by = c.y + sin(a) * arm * at
            line(a + PI.toFloat() / 4, 0f, r * len, bx, by)
            line(a - PI.toFloat() / 4, 0f, r * len, bx, by)
        }
    }
}
