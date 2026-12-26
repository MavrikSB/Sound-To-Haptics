package com.sound.to.haptics.ui

import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sound.to.haptics.settings.AppSettings
import com.sound.to.haptics.haptics.stems.Fft
import com.sound.to.haptics.haptics.stems.TransientTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

class WaveSpectrum(private val pcm: ShortArray, private val rate: Int) {
    private val fft = Fft(FFT)
    private val window = FloatArray(FFT) { (0.5 - 0.5 * cos(2.0 * PI * it / (FFT - 1))).toFloat() }
    private val re = FloatArray(FFT)
    private val im = FloatArray(FFT)
    private val cache = HashMap<Long, FloatArray>()
    private var peak = 1e-3f
    private val edges = IntArray(POINTS + 1) { i ->
        val f = LOW_HZ * (HIGH_HZ / LOW_HZ).pow(i.toFloat() / POINTS)
        (f * FFT / rate).toInt().coerceIn(1, FFT / 2 - 1)
    }

    fun row(frame: Long): FloatArray {
        if (frame < 0) return EMPTY
        cache[frame]?.let { return it }
        val start = (frame * HOP_MS * rate / 1000L).toInt()
        if (start >= pcm.size) return EMPTY
        for (i in 0 until FFT) {
            val at = start + i
            re[i] = if (at < pcm.size) pcm[at] / 32768f * window[i] else 0f
            im[i] = 0f
        }
        fft.transform(re, im)
        val out = FloatArray(POINTS)
        for (p in 0 until POINTS) {
            var m = 0f
            for (b in edges[p]..max(edges[p], edges[p + 1] - 1)) m = max(m, sqrt(re[b] * re[b] + im[b] * im[b]))
            out[p] = m
            peak = max(peak * 0.9995f, m)
        }
        for (p in 0 until POINTS) out[p] = (out[p] / peak).coerceIn(0f, 1f).pow(0.7f)
        if (cache.size > 256) cache.keys.filter { it < frame - 128 || it > frame + 128 }.forEach(cache::remove)
        cache[frame] = out
        return out
    }

    companion object {
        const val FFT = 1024
        const val POINTS = 60
        const val ROWS = 32
        const val HOP_MS = 70L
        private const val LOW_HZ = 40f
        private const val HIGH_HZ = 5_000f
        private val EMPTY = FloatArray(POINTS)

        suspend fun load(context: Context, source: File): WaveSpectrum? = withContext(Dispatchers.IO) {
            if (!source.isFile) return@withContext null
            val out = File(context.cacheDir, "wave_${source.absolutePath.hashCode()}_${source.lastModified()}.pcm")
            if (out.length() == 0L) {
                context.cacheDir.listFiles { _, n -> n.startsWith("wave_") && n.endsWith(".pcm") }?.forEach { it.delete() }
                val ok = TransientTrack.runFfmpeg(
                    "-y -i \"${source.absolutePath}\" -vn -af \"pan=mono|c0=0.5*c0+0.5*c1\" -ar $RATE -f s16le \"${out.absolutePath}\"",
                )
                if (!ok || out.length() == 0L) return@withContext null
            }
            val bytes = out.readBytes()
            val shorts = ShortArray(bytes.size / 2)
            ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(shorts)
            WaveSpectrum(shorts, RATE)
        }

        private const val RATE = 11_025
    }
}

fun Modifier.holdToReveal(holdMs: Long = 2_000L, onReveal: () -> Unit): Modifier = pointerInput(holdMs) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        val released = withTimeoutOrNull(holdMs) { waitForUpOrCancellation() ?: Unit }
        if (released == null) onReveal()
    }
}

class RidgeCamera {
    private var cosYaw = 1f
    private var sinYaw = 0f
    private var cosPitch = 1f
    private var sinPitch = 0f
    private var scale = 1f
    private var cx = 0f
    private var cy = 0f
    var x = 0f
        private set
    var y = 0f
        private set
    var k = 1f
        private set

    fun aim(yawDeg: Float, pitchDeg: Float, scale: Float, cx: Float, cy: Float) {
        val yaw = yawDeg * DEG
        val pitch = pitchDeg * DEG
        cosYaw = cos(yaw)
        sinYaw = sin(yaw)
        cosPitch = cos(pitch)
        sinPitch = sin(pitch)
        this.scale = scale
        this.cx = cx
        this.cy = cy
    }

    fun project(wx: Float, wy: Float, wz: Float) {
        val x1 = wx * cosYaw + wz * sinYaw
        val z1 = -wx * sinYaw + wz * cosYaw
        val y2 = wy * cosPitch + z1 * sinPitch
        val z2 = -wy * sinPitch + z1 * cosPitch
        k = DISTANCE / max(0.3f, DISTANCE + z2)
        x = cx + x1 * scale * k
        y = cy - y2 * scale * k
    }

    val backToFront: Boolean get() = cosYaw * cosPitch >= 0f

    companion object {
        const val DISTANCE = 3.5f
        private const val DEG = (PI / 180.0).toFloat()
    }
}

class ParticleSwirl(private val points: Int, private val rows: Int) {
    private val angle = FloatArray(points * rows)
    private val reach = FloatArray(points * rows)
    private var cx = 0f
    private var cy = 0f
    private var ex = 1f
    private var ey = 1f
    var x = 0f
        private set
    var y = 0f
        private set

    fun layout(width: Float, height: Float, centerY: Float) {
        cx = width / 2f
        cy = centerY.coerceIn(0f, height)
        ex = cx.coerceAtLeast(1f)
        ey = min(cy, height - cy).coerceAtLeast(1f)
        for (idx in angle.indices) {
            val nx = (width * (idx % points) / (points - 1) - cx) / ex
            val ny = (height * (1f - (idx / points).toFloat() / (rows - 1)) - cy) / ey
            angle[idx] = atan2(ny, nx)
            reach[idx] = sqrt(nx * nx + ny * ny)
        }
    }

    fun place(idx: Int, turn: Float, pull: Float) {
        val inner = min(reach[idx], 1f)
        val a = angle[idx] + turn * (0.55f + 1.6f * (1f - inner))
        val r = inner * (0.92f - 0.3f * pull.coerceIn(0f, 1f)) * (1f + 0.05f * sin(idx * 2.399f + turn * 5f))
        x = cx + ex * r * cos(a)
        y = cy + ey * r * sin(a)
    }
}

fun centerCrop(width: Int, height: Int, aspect: Float): IntArray {
    val a = if (aspect > 0f) aspect else 1f
    val w = min(width.toFloat(), height * a).toInt().coerceIn(1, width.coerceAtLeast(1))
    val h = min(height.toFloat(), width / a).toInt().coerceIn(1, height.coerceAtLeast(1))
    return intArrayOf((width - w) / 2, (height - h) / 2, w, h)
}

fun Modifier.eggBlur(level: () -> Float, shape: Shape = RectangleShape): Modifier = graphicsLayer {
    val l = level().coerceIn(0f, 1f)
    if (android.os.Build.VERSION.SDK_INT >= 31) {
        val r = EGG_BLUR.toPx() * l
        renderEffect = if (r >= 0.5f) BlurEffect(r, r, TileMode.Clamp) else null
        alpha = 1f - 0.3f * l
        this.shape = shape
        clip = l > 0f
    } else {
        alpha = 1f - 0.85f * l
    }
}

private fun ease(t: Float): Float {
    val c = t.coerceIn(0f, 1f)
    return c * c * (3f - 2f * c)
}

internal class EggCurves(private val closing: Float) {
    private fun mix(open: Float, close: Float): Float = open + (close - open) * closing

    fun swirl(p: Float, t: Float): Float =
        ease((p - 0.05f) / 0.17f) * mix(1f - ease((p - 0.4f - 0.12f * t) / 0.26f), 1f - ease((p - 0.4f) / 0.26f))

    fun rise(p: Float, t: Float): Float = mix(ease((p - 0.24f) / 0.14f), ease((p - 0.52f - 0.22f * t) / 0.26f))

    fun riseAll(p: Float): Float = mix(ease((p - 0.24f) / 0.14f), ease((p - 0.52f) / 0.48f))

    fun settle(p: Float): Float = mix(ease((p - 0.64f) / 0.24f), ease((p - 0.5f) / 0.3f))

    fun turn(p: Float): Float = mix(ease((p - 0.05f) / 0.73f), ease((p - 0.05f) / 0.61f)) * SWIRL_TURN

    fun splash(p: Float): Float = closing * ease((p - 0.5f) / 0.06f) * (1f - ease((p - 0.72f) / 0.16f))
}

private fun liquid(distance: Float, ring: Float): Float {
    val d = distance - ring
    val envelope = exp(-(d / 0.2f) * (d / 0.2f))
    return sin(d * 19f) * envelope
}

private fun easeInOutCubic(t: Float): Float {
    val c = t.coerceIn(0f, 1f)
    return if (c < 0.5f) 4f * c * c * c else 1f - (-2f * c + 2f).pow(3) / 2f
}

private fun mixArgb(a: Int, b: Int, t: Float): Int {
    if (t <= 0f) return a
    if (t >= 1f) return b
    fun ch(s: Int): Int {
        val from = (a shr s) and 0xFF
        val to = (b shr s) and 0xFF
        return (from + (to - from) * t).toInt() shl s
    }
    return (0xFF shl 24) or ch(16) or ch(8) or ch(0)
}

private fun artworkPixels(art: ImageBitmap?, palette: List<Color>, aspect: Float): IntArray {
    val rows = WaveSpectrum.ROWS
    val points = WaveSpectrum.POINTS
    if (art != null) {
        val source = art.asAndroidBitmap().let { if (it.config == android.graphics.Bitmap.Config.HARDWARE) it.copy(android.graphics.Bitmap.Config.ARGB_8888, false) else it }
        val crop = centerCrop(source.width, source.height, aspect)
        val framed = android.graphics.Bitmap.createBitmap(source, crop[0], crop[1], crop[2], crop[3])
        val small = android.graphics.Bitmap.createScaledBitmap(framed, points, rows, true)
        return IntArray(rows * points) { small.getPixel(it % points, rows - 1 - it / points) or (0xFF shl 24) }
    }
    val grid = palette.map { it.toArgb() }
    if (grid.size < 16) return IntArray(rows * points) { grid.getOrElse(it % grid.size.coerceAtLeast(1)) { 0xFF3A6BD8.toInt() } }
    return IntArray(rows * points) {
        val gx = (it % points).toFloat() / (points - 1) * 3f
        val gy = (rows - 1 - it / points).toFloat() / (rows - 1) * 3f
        val x0 = gx.toInt().coerceAtMost(2)
        val y0 = gy.toInt().coerceAtMost(2)
        val top = mixArgb(grid[y0 * 4 + x0], grid[y0 * 4 + x0 + 1], gx - x0)
        val bottom = mixArgb(grid[(y0 + 1) * 4 + x0], grid[(y0 + 1) * 4 + x0 + 1], gx - x0)
        mixArgb(top, bottom, gy - y0)
    }
}

private class Spin {
    var yaw = 0f
    var pitch = 0f
    var yawVelocity = 0f
    var pitchVelocity = 0f
    var dragging = false
}

@Composable
fun WaveEasterEgg(
    file: File?,
    position: () -> Long,
    tint: List<Color>,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    art: ImageBitmap? = null,
    palette: List<Color> = emptyList(),
    onProgress: (Float) -> Unit = {},
    stageTop: Dp = 0.dp,
) {
    val context = LocalContext.current
    val reduce = AppSettings.state.collectAsState().value.reduceMotion
    var spectrum by remember(file) { mutableStateOf<WaveSpectrum?>(null) }
    LaunchedEffect(file) {
        if (file == null) return@LaunchedEffect
        repeat(20) {
            if (file.isFile) {
                spectrum = WaveSpectrum.load(context, file)
                return@LaunchedEffect
            }
            kotlinx.coroutines.delay(250)
        }
    }
    val progress = remember { Animatable(0f) }
    var closing by remember { mutableStateOf(false) }
    val closeBlend = remember { Animatable(0f) }
    val loaded = remember(file) { Animatable(0f) }
    LaunchedEffect(spectrum) { if (spectrum != null) loaded.animateTo(1f, tween(SPECTRUM_FADE_MS)) }
    val scope = rememberCoroutineScope()
    val exit by rememberUpdatedState(onExit)
    val report by rememberUpdatedState(onProgress)
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(if (reduce) REDUCED_MS else OPEN_MS, easing = LinearEasing))
    }
    val spin = remember { Spin() }
    val clock = remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) withFrameNanos { nanos ->
            val now = nanos / 1_000_000L
            val dt = if (last == 0L) 0f else ((now - last) / 1000f).coerceAtMost(0.05f)
            last = now
            if (!spin.dragging) {
                spin.yaw += spin.yawVelocity * dt
                spin.pitch = (spin.pitch + spin.pitchVelocity * dt).coerceIn(PITCH_MIN - BASE_PITCH, PITCH_MAX - BASE_PITCH)
                val decay = exp(-FRICTION * dt)
                spin.yawVelocity *= decay
                spin.pitchVelocity *= decay
            }
            report(progress.value)
            clock.longValue = now
        }
    }
    var aspect by remember { mutableFloatStateOf(1f) }
    val pixels = remember(art, palette, tint, aspect) { artworkPixels(art, palette.ifEmpty { tint }, aspect) }
    val swirl = remember { ParticleSwirl(WaveSpectrum.POINTS, WaveSpectrum.ROWS) }
    val pos by rememberUpdatedState(position)
    val radial = remember {
        FloatArray(WaveSpectrum.ROWS * WaveSpectrum.POINTS) {
            val u = (it % WaveSpectrum.POINTS).toFloat() / (WaveSpectrum.POINTS - 1) - 0.5f
            val v = (it / WaveSpectrum.POINTS).toFloat() / (WaveSpectrum.ROWS - 1) - 0.5f
            (sqrt(u * u + v * v) / 0.7072f).coerceIn(0f, 1f)
        }
    }
    val bump = remember {
        FloatArray(WaveSpectrum.POINTS) {
            val u = it.toFloat() / (WaveSpectrum.POINTS - 1)
            val d = (u - 0.5f) / 0.27f
            exp(-(d * d))
        }
    }
    val camera = remember { RidgeCamera() }
    val shape = remember { android.graphics.Path() }
    val baseX = remember { FloatArray(WaveSpectrum.POINTS) }
    val baseY = remember { FloatArray(WaveSpectrum.POINTS) }
    val ridge = remember { android.graphics.Path() }
    val topX = remember { FloatArray(WaveSpectrum.POINTS) }
    val topY = remember { FloatArray(WaveSpectrum.POINTS) }
    val topK = remember { FloatArray(WaveSpectrum.POINTS) }
    val lifts = remember { FloatArray(WaveSpectrum.POINTS) }
    val glints = remember { FloatArray(WaveSpectrum.POINTS) }
    val rowInk = remember(pixels) {
        IntArray(WaveSpectrum.ROWS) { r ->
            var red = 0
            var green = 0
            var blue = 0
            for (i in 0 until WaveSpectrum.POINTS) {
                val c = pixels[r * WaveSpectrum.POINTS + i]
                red += (c shr 16) and 0xFF
                green += (c shr 8) and 0xFF
                blue += c and 0xFF
            }
            val n = WaveSpectrum.POINTS
            mixArgb((0xFF shl 24) or ((red / n) shl 16) or ((green / n) shl 8) or (blue / n), 0xFFFFFFFF.toInt(), 0.55f)
        }
    }
    val strokePaint = remember { android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { style = android.graphics.Paint.Style.STROKE; strokeJoin = android.graphics.Paint.Join.ROUND } }
    val fillPaint = remember { android.graphics.Paint().apply { style = android.graphics.Paint.Style.FILL; color = 0xFF05070C.toInt() } }
    val dotPaint = remember { android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { style = android.graphics.Paint.Style.FILL } }
    Spacer(
        modifier
            .fillMaxSize()
            .onSizeChanged { if (it.width > 0 && it.height > 0) aspect = (it.width * 20 / it.height) / 20f }
            .graphicsLayer()
            .pointerInput(Unit) {
                detectTapGestures {
                    if (closing) return@detectTapGestures
                    closing = true
                    scope.launch { closeBlend.animateTo(1f, tween(CLOSE_BLEND_MS, easing = LinearEasing)) }
                    scope.launch {
                        progress.animateTo(0f, tween(if (reduce) REDUCED_MS else CLOSE_MS, easing = LinearEasing))
                        report(0f)
                        exit()
                    }
                }
            }
            .pointerInput(Unit) {
                val tracker = VelocityTracker()
                detectDragGestures(
                    onDragStart = {
                        spin.dragging = true
                        spin.yawVelocity = 0f
                        spin.pitchVelocity = 0f
                        tracker.resetTracking()
                    },
                    onDragEnd = {
                        val v = tracker.calculateVelocity()
                        spin.yawVelocity = (-v.x * DEG_PER_PX * FLING).coerceIn(-MAX_SPIN, MAX_SPIN)
                        spin.pitchVelocity = (-v.y * DEG_PER_PX * FLING).coerceIn(-MAX_SPIN, MAX_SPIN)
                        spin.dragging = false
                    },
                    onDragCancel = { spin.dragging = false },
                ) { change, drag ->
                    change.consume()
                    tracker.addPosition(change.uptimeMillis, change.position)
                    spin.yaw -= drag.x * DEG_PER_PX
                    spin.pitch = (spin.pitch - drag.y * DEG_PER_PX).coerceIn(PITCH_MIN - BASE_PITCH, PITCH_MAX - BASE_PITCH)
                }
            }
            .drawWithCache {
                val dot = 0.95.dp.toPx()
                strokePaint.strokeWidth = 1.3.dp.toPx()
                val stagePx = stageTop.toPx().coerceIn(0f, size.height * 0.5f)
                swirl.layout(size.width, size.height, (stagePx + size.height) / 2f)
                onDrawBehind {
                    clock.longValue
                    val raw = progress.value
                    if (raw <= 0f) return@onDrawBehind
                    val p = if (reduce) 1f else raw
                    val fade = if (reduce) raw else 1f
                    val s = spectrum
                    val now = pos()
                    val frameNow = now / WaveSpectrum.HOP_MS
                    val w = size.width
                    val h = size.height
                    val rows = WaveSpectrum.ROWS
                    val points = WaveSpectrum.POINTS
                    val appear = ease(p / 0.08f)
                    val tilt = easeInOutCubic((p - 0.14f) / 0.44f)
                    val curves = EggCurves(closeBlend.value)
                    val waves = loaded.value
                    val settle = curves.settle(p)
                    val hold = ease((p - 0.8f) / 0.2f)
                    val riseAll = curves.riseAll(p)
                    val ringA = (p - 0.02f) / 0.4f * 1.5f
                    val ringB = ringA - 0.38f
                    val rippleGain = ease(p / 0.05f) * (1f - ease((p - 0.36f) / 0.22f))
                    val splashRing = (p - 0.5f) / 0.32f * 1.4f
                    val splashGain = curves.splash(p)
                    val shrink = ease((p - 0.06f) / 0.5f)
                    val turn = curves.turn(p)
                    val basePitch = 90f + (BASE_PITCH - 90f) * tilt
                    val depth = (h / w) + (0.95f - h / w) * tilt
                    camera.aim(0f, basePitch, 1f, 0f, 0f)
                    var minX = Float.MAX_VALUE
                    var maxX = -Float.MAX_VALUE
                    var minY = Float.MAX_VALUE
                    var maxY = -Float.MAX_VALUE
                    for (corner in 0 until 8) {
                        camera.project(
                            if (corner and 1 == 0) -1f else 1f,
                            if (corner and 2 == 0) 0f else AMP * riseAll,
                            if (corner and 4 == 0) -depth else depth,
                        )
                        minX = minOf(minX, camera.x)
                        maxX = maxOf(maxX, camera.x)
                        minY = minOf(minY, camera.y)
                        maxY = maxOf(maxY, camera.y)
                    }
                    val margin = 1f - (1f - FIT_MARGIN) * tilt
                    val top = stagePx * tilt
                    val stageH = h - top
                    val fit = minOf(w * margin / (maxX - minX).coerceAtLeast(1e-3f), stageH * margin / (maxY - minY).coerceAtLeast(1e-3f))
                    camera.aim(spin.yaw * hold, basePitch + spin.pitch * hold, fit, w / 2f - fit * (minX + maxX) / 2f, top + stageH / 2f - fit * (minY + maxY) / 2f)
                    val dotFlat = w / points * 0.5f
                    val canvas = drawContext.canvas.nativeCanvas
                    val back = camera.backToFront
                    val phase = now / 900f
                    for (step in 0 until rows) {
                        val r = if (back) rows - 1 - step else step
                        val t = r.toFloat() / (rows - 1)
                        val wz = -depth + 2f * depth * t
                        val values = s?.row(frameNow - r)
                        val alphaFront = 1f + (0.4f + 0.6f * (1f - t) - 1f) * tilt
                        val splash = liquid(t, splashRing) * splashGain * SPLASH_HEIGHT
                        val rise = curves.rise(p, t)
                        val swirlGain = curves.swirl(p, t)
                        for (i in 0 until points) {
                            val idx = r * points + i
                            val wx = -1f + 2f * i / (points - 1)
                            val rad = radial[idx]
                            val swell = (liquid(rad, ringA) + 0.55f * liquid(rad, ringB)) * rippleGain
                            val v = (values?.get(i) ?: 0f) * waves
                            val lift = rise * (v + 0.03f * sin(i * 0.25f + phase + r)) * bump[i]
                            lifts[i] = lift
                            glints[i] = (swell.coerceAtLeast(0f) * 0.7f).coerceAtMost(0.6f)
                            camera.project(wx, lift * AMP * (1f - 0.4f * t) + swell * RIPPLE_HEIGHT + splash, wz)
                            topX[i] = camera.x
                            topY[i] = camera.y
                            topK[i] = camera.k
                        }
                        if (settle > 0f) {
                            shape.rewind()
                            ridge.rewind()
                            for (i in 0 until points) {
                                if (i == 0) ridge.moveTo(topX[i], topY[i]) else ridge.lineTo(topX[i], topY[i])
                                camera.project(-1f + 2f * i / (points - 1), -0.02f, wz)
                                baseX[i] = camera.x
                                baseY[i] = camera.y
                            }
                            shape.addPath(ridge)
                            for (i in points - 1 downTo 0) shape.lineTo(baseX[i], baseY[i])
                            shape.close()
                            fillPaint.alpha = (fade * settle * 0.94f * 255).toInt().coerceIn(0, 255)
                            canvas.drawPath(shape, fillPaint)
                            strokePaint.color = rowInk[r]
                            strokePaint.alpha = (fade * settle * alphaFront * 255).toInt().coerceIn(0, 255)
                            canvas.drawPath(ridge, strokePaint)
                        }
                        val dotAlpha = fade * appear * alphaFront * (1f - 0.25f * settle)
                        for (i in 0 until points) {
                            val idx = r * points + i
                            val lift = lifts[i]
                            val glint = glints[i]
                            val radius = (dotFlat + (dot * (1f + 0.8f * lift) - dotFlat) * shrink) * topK[i] * (1f + 0.35f * glint)
                            dotPaint.color = mixArgb(pixels[idx], 0xFFFFFFFF.toInt(), glint + settle * (0.12f + 0.6f * lift))
                            dotPaint.alpha = (dotAlpha * 255).toInt().coerceIn(0, 255)
                            if (swirlGain > 0f) {
                                swirl.place(idx, turn, swirlGain)
                                canvas.drawCircle(topX[i] + (swirl.x - topX[i]) * swirlGain, topY[i] + (swirl.y - topY[i]) * swirlGain, radius, dotPaint)
                            } else {
                                canvas.drawCircle(topX[i], topY[i], radius, dotPaint)
                            }
                        }
                    }
                }
            },
    )
}

private const val OPEN_MS = 4_400
private const val CLOSE_MS = 3_400
private const val REDUCED_MS = 600
private const val CLOSE_BLEND_MS = 250
private const val SPECTRUM_FADE_MS = 600
private const val SWIRL_TURN = 7f
private val EGG_BLUR = 28.dp
private const val AMP = 0.55f
private const val BASE_PITCH = 26f
private const val PITCH_MIN = -15f
private const val PITCH_MAX = 89f
private const val DEG_PER_PX = 0.12f
private const val FLING = 0.5f
private const val MAX_SPIN = 160f
private const val FRICTION = 4f
private const val FIT_MARGIN = 0.86f
private const val RIPPLE_HEIGHT = 0.22f
private const val SPLASH_HEIGHT = 0.1f
