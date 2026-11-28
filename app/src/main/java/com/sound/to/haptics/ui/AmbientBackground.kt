package com.sound.to.haptics.ui

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import coil.imageLoader
import coil.request.ImageRequest
import com.sound.to.haptics.settings.AppSettings
import com.sound.to.haptics.ui.components.AppChrome
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

object AmbientColors {
    const val GRID = 4
    private val _colors = MutableStateFlow<List<Color>>(emptyList())
    val colors: StateFlow<List<Color>> = _colors.asStateFlow()
    private var prefs: SharedPreferences? = null
    private var source: String? = null
    internal var revealed = false

    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences("ambient_background_v2", Context.MODE_PRIVATE)
        prefs = p
        source = p.getString("source", null)
        _colors.value = p.getString("grid", null).orEmpty().split(',').mapNotNull { it.toIntOrNull()?.let(::Color) }
            .takeIf { it.size == GRID * GRID }.orEmpty()
    }

    suspend fun update(context: Context, url: String?) {
        init(context)
        if (url.isNullOrBlank() || url == source) return
        val bitmap = runCatching {
            val request = ImageRequest.Builder(context).data(url).size(64).allowHardware(false).build()
            (context.imageLoader.execute(request).drawable as? BitmapDrawable)?.bitmap
        }.getOrNull() ?: return
        val grid = withContext(Dispatchers.Default) {
            val w = bitmap.width
            val h = bitmap.height
            val pixels = IntArray(w * h).also { bitmap.getPixels(it, 0, w, 0, 0, w, h) }
            pickGrid(pixels, w, h)
        }
        if (grid.isEmpty()) return
        source = url
        _colors.value = grid.map(::Color)
        prefs?.edit()?.putString("source", url)?.putString("grid", grid.joinToString(","))?.apply()
    }

    fun pickGrid(pixels: IntArray, width: Int, height: Int, n: Int = GRID): List<Int> {
        if (width <= 0 || height <= 0 || pixels.size < width * height) return emptyList()
        val sums = Array(n * n) { LongArray(4) }
        for (y in 0 until height) {
            val row = (y * n / height).coerceAtMost(n - 1) * n
            for (x in 0 until width) {
                val p = pixels[y * width + x]
                val cell = sums[row + (x * n / width).coerceAtMost(n - 1)]
                cell[0] += (p shr 16 and 0xFF).toLong()
                cell[1] += (p shr 8 and 0xFF).toLong()
                cell[2] += (p and 0xFF).toLong()
                cell[3]++
            }
        }
        return sums.map { c ->
            val k = c[3].coerceAtLeast(1)
            (0xFF shl 24) or ((c[0] / k).toInt() shl 16) or ((c[1] / k).toInt() shl 8) or (c[2] / k).toInt()
        }
    }
}

private fun tone(c: Color, dark: Boolean): Int {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(android.graphics.Color.argb(255, (c.red * 255).roundToInt(), (c.green * 255).roundToInt(), (c.blue * 255).roundToInt()), hsv)
    hsv[1] = (hsv[1] * 1.25f).coerceAtMost(1f)
    hsv[2] = if (dark) hsv[2].coerceIn(0.32f, 0.9f) else hsv[2].coerceIn(0.75f, 1f)
    if (!dark) hsv[1] *= 0.7f
    return android.graphics.Color.HSVToColor(hsv)
}

private const val TEXTURE = 24

private fun smooth(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    return x * x * (3f - 2f * x)
}

private fun blend(a: Int, b: Int, t: Float): Int {
    fun ch(shift: Int): Int {
        val x = a shr shift and 0xFF
        val y = b shr shift and 0xFF
        return (x + (y - x) * t).roundToInt().coerceIn(0, 255)
    }
    return (0xFF shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
}

private fun gradientTexture(grid: List<Color>, dark: Boolean): ImageBitmap? {
    val n = AmbientColors.GRID
    if (grid.size != n * n) return null
    val cells = grid.map { tone(it, dark) }
    val out = IntArray(TEXTURE * TEXTURE)
    for (ty in 0 until TEXTURE) {
        val fy = (ty + 0.5f) / TEXTURE * n - 0.5f
        val y0 = fy.toInt().coerceIn(0, n - 1)
        val y1 = (y0 + 1).coerceAtMost(n - 1)
        val wy = smooth(fy - y0)
        for (tx in 0 until TEXTURE) {
            val fx = (tx + 0.5f) / TEXTURE * n - 0.5f
            val x0 = fx.toInt().coerceIn(0, n - 1)
            val x1 = (x0 + 1).coerceAtMost(n - 1)
            val wx = smooth(fx - x0)
            val top = blend(cells[y0 * n + x0], cells[y0 * n + x1], wx)
            val bottom = blend(cells[y1 * n + x0], cells[y1 * n + x1], wx)
            out[ty * TEXTURE + tx] = blend(top, bottom, wy)
        }
    }
    return Bitmap.createBitmap(out, TEXTURE, TEXTURE, Bitmap.Config.ARGB_8888).asImageBitmap()
}

private const val LOOP_MS = 48_000L
private const val FRAME_MS = 66L

private fun DrawScope.drawDrift(image: ImageBitmap, t: Float, alpha: Float) {
    if (alpha <= 0.001f) return
    val side = max(size.width, size.height) * 1.7f
    withTransform({
        translate(size.width * 0.14f * sin(t), size.height * 0.10f * cos(t * 0.83f))
        rotate(12f * sin(t * 0.6f), Offset(size.width / 2f, size.height / 2f))
        scale(1f + 0.08f * sin(t * 0.9f), 1f + 0.08f * sin(t * 0.9f), Offset(size.width / 2f, size.height / 2f))
    }) {
        drawImage(
            image = image,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(image.width, image.height),
            dstOffset = IntOffset(((size.width - side) / 2f).roundToInt(), ((size.height - side) / 2f).roundToInt()),
            dstSize = IntSize(side.roundToInt(), side.roundToInt()),
            alpha = alpha,
            filterQuality = FilterQuality.Low,
        )
    }
}

@Composable
fun AmbientBackground(level: Float, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    remember(context) { AmbientColors.init(context) }
    val settings by AppSettings.state.collectAsState()
    val base = MaterialTheme.colorScheme.background
    val dark = base.luminance() < 0.5f
    val colors by AmbientColors.colors.collectAsState()
    val on = settings.dynamicBackground && colors.isNotEmpty()
    val target = if (on) level else 0f
    val strength = remember { Animatable(if (AmbientColors.revealed) target else 0f) }
    LaunchedEffect(target) {
        strength.animateTo(target, tween(if (AmbientColors.revealed) 900 else 1_600, easing = FastOutSlowInEasing))
        if (target > 0f) AmbientColors.revealed = true
    }
    var shown by remember { mutableStateOf<ImageBitmap?>(null) }
    var incoming by remember { mutableStateOf<ImageBitmap?>(null) }
    val swap = remember { Animatable(1f) }
    LaunchedEffect(colors, dark) {
        val next = gradientTexture(colors, dark) ?: return@LaunchedEffect
        if (shown == null) {
            shown = next
            return@LaunchedEffect
        }
        incoming = next
        swap.snapTo(0f)
        swap.animateTo(1f, tween(1_600, easing = FastOutSlowInEasing))
        shown = next
        incoming = null
    }
    val clock = remember { mutableLongStateOf(SystemClock.uptimeMillis()) }
    val moving = !settings.reduceMotion && target > 0f && !AppChrome.playerExpanded
    if (moving) {
        LaunchedEffect(Unit) {
            while (true) {
                withFrameMillis { }
                clock.longValue = SystemClock.uptimeMillis()
                delay(FRAME_MS)
            }
        }
    }
    Canvas(modifier.fillMaxSize()) {
        drawRect(base)
        val s = strength.value
        if (s <= 0.001f) return@Canvas
        val t = (clock.longValue % LOOP_MS).toFloat() / LOOP_MS * 2f * PI.toFloat()
        val alpha = (if (dark) 0.85f else 0.6f) * s
        shown?.let { drawDrift(it, t, alpha) }
        incoming?.let { drawDrift(it, t, alpha * swap.value) }
        if (dark) {
            drawRect(Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.18f * s), 0.5f to Color.Black.copy(alpha = 0.32f * s), 1f to base.copy(alpha = 0.78f * s)))
        } else {
            drawRect(Brush.verticalGradient(0f to Color.White.copy(alpha = 0.10f * s), 1f to base.copy(alpha = 0.72f * s)))
        }
    }
}
