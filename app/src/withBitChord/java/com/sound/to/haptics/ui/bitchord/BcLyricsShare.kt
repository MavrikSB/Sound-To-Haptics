package com.sound.to.haptics.ui.bitchord

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.provider.MediaStore
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.PhoneIphone
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.kyant.shapes.Capsule
import com.sound.to.haptics.R
import com.sound.to.haptics.ui.liquid.LocalAppBackdrop
import com.sound.to.haptics.ui.liquid.isLiquidGlassSupported
import com.sound.to.haptics.ui.theme.LocalLiquidGlass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

class LyricsShareRequest(
    val title: String,
    val artist: String,
    val artworkUrl: String?,
    val lines: List<String>,
    val times: List<Long> = emptyList(),
    val endMs: Long = -1L,
    val audio: File? = null,
) {
    val canBeVideo: Boolean get() = audio?.isFile == true && times.size == lines.size && lines.isNotEmpty() && endMs > times.first()
}

enum class ShareBackground(val label: String) { GRADIENT("Gradient"), COVER("Cover") }

const val LYRICS_SHARE_MAX_LINES = 6

suspend fun renderLyricsShareCard(
    context: Context,
    card: LyricsShareRequest,
    story: Boolean = false,
    showLogo: Boolean = true,
    background: ShareBackground = ShareBackground.GRADIENT,
    highlight: Int? = null,
): Bitmap =
    withContext(Dispatchers.Default) {
        val type = CardFonts(context)
        val cover = card.artworkUrl?.let { loadCardBitmap(context, it, THUMB_ART_PX) }
        val backdropCover = if (background == ShareBackground.COVER) card.artworkUrl?.let { loadCardBitmap(context, it, COVER_ART_PX) } ?: cover else null

        val headTop = HEADER_BOTTOM + GAP_ABOVE_BODY
        val frameRoom = MAX_CARD_H - FOOTER_THUMB - FOOTER_PAD - GAP_BELOW_BODY - headTop
        val plan = fittestPlan(type, card.lines, frameRoom)
        val spare = if (story) (frameRoom - plan.content).coerceAtLeast(0f) else 0f
        val bodyTop = headTop + spare / 2
        val bodyBottom = bodyTop + plan.content
        val cardH = bodyBottom + spare / 2 + GAP_BELOW_BODY + FOOTER_THUMB + FOOTER_PAD

        val bitmap = Bitmap.createBitmap(CARD_W, cardH.roundToInt(), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        if (backdropCover != null) drawCoverBackdrop(canvas, backdropCover, cardH) else drawBackdrop(canvas, cover, cardH)

        if (showLogo) {
            val brand = type.heading(44f, 0xE6FFFFFF.toInt()).apply { textAlign = Paint.Align.RIGHT }
            canvas.drawText(BRAND, CARD_W - CARD_MARGIN, HEADER_BASELINE, brand)
            drawLogo(canvas, context, CARD_W - CARD_MARGIN - brand.measureText(BRAND) - LOGO_GAP, HEADER_BASELINE)
        }

        var y = bodyTop
        for (row in plan.rows) {
            val baseline = y + row.gapBefore - row.paint.ascent()
            val x = if (row.rtl) CARD_W - CARD_MARGIN else CARD_MARGIN
            row.paint.textAlign = if (row.rtl) Paint.Align.RIGHT else Paint.Align.LEFT
            row.paint.alpha = if (highlight == null || row.source == highlight) 255 else DIM_LINE_ALPHA
            canvas.drawText(row.text, x, baseline, row.paint)
            y += row.gapBefore + row.height
        }

        val thumbY = cardH - FOOTER_PAD - FOOTER_THUMB
        drawArtwork(canvas, cover, card.title, CARD_MARGIN, thumbY, FOOTER_THUMB)
        val textX = CARD_MARGIN + FOOTER_THUMB + 34f
        val room = CARD_W - CARD_MARGIN - textX
        val title = type.body(50f, android.graphics.Color.WHITE, bold = true)
        canvas.drawText(ellipsised(card.title, title, room), textX, thumbY + 74f, title)
        val artist = type.body(42f, 0x99FFFFFF.toInt())
        canvas.drawText(ellipsised(card.artist, artist, room), textX, thumbY + 132f, artist)
        bitmap
    }

private class Row(val text: String, val paint: Paint, val height: Float, val gapBefore: Float, val rtl: Boolean, val source: Int)

private class Plan(val rows: List<Row>, val ascent: Float) {
    val content: Float get() = ascent + rows.fold(0f) { total, row -> total + row.gapBefore + row.height }
}

private fun fittestPlan(type: CardFonts, lines: List<String>, room: Float): Plan {
    for (size in FIT_LADDER) {
        val plan = planAt(type, lines, size)
        if (plan.content <= room) return plan
    }
    return planAt(type, lines, FIT_LADDER.last())
}

private fun planAt(type: CardFonts, lines: List<String>, size: Float): Plan {
    val rows = mutableListOf<Row>()
    lines.forEachIndexed { index, line ->
        val rtl = readsRightToLeft(listOf(line))
        val paint = type.heading(size, android.graphics.Color.WHITE).apply { letterSpacing = TRACKING }
        wrap(line, paint, CARD_CONTENT_W).forEachIndexed { i, text ->
            val gap = if (rows.isNotEmpty() && i == 0 && index > 0) size * 0.55f else 0f
            rows += Row(text, paint, size * LEAD, gap, rtl, index)
        }
    }
    return Plan(rows, -type.heading(size, 0).ascent())
}

private fun wrap(text: String, paint: Paint, width: Float): List<String> {
    val out = mutableListOf<String>()
    var rest = text.trim()
    while (rest.isNotEmpty()) {
        val fit = paint.breakText(rest, true, width, null)
        if (fit <= 0) { out += rest; break }
        val space = rest.lastIndexOf(' ', fit - 1)
        val take = if (space > 0 && fit < rest.length) space else fit
        out += rest.substring(0, take).trimEnd()
        rest = rest.substring(take).trimStart()
    }
    return out.filter { it.isNotEmpty() }.ifEmpty { listOf("") }
}

private fun drawCoverBackdrop(canvas: Canvas, cover: Bitmap, height: Float) {
    val scale = maxOf(CARD_W / cover.width.toFloat(), height / cover.height.toFloat())
    val w = cover.width * scale
    val h = cover.height * scale
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    canvas.drawBitmap(cover, null, android.graphics.RectF((CARD_W - w) / 2f, (height - h) / 2f, (CARD_W + w) / 2f, (height + h) / 2f), paint)
    paint.shader = LinearGradient(0f, 0f, 0f, height, intArrayOf(0xA6000000.toInt(), 0x73000000, 0xD9000000.toInt()), floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP)
    canvas.drawRect(0f, 0f, CARD_W.toFloat(), height, paint)
}

suspend fun renderLyricsVideo(
    context: Context,
    card: LyricsShareRequest,
    story: Boolean,
    showLogo: Boolean,
    background: ShareBackground,
): File? = withContext(Dispatchers.Default) {
    val audio = card.audio ?: return@withContext null
    if (!card.canBeVideo) return@withContext null
    val dir = File(context.cacheDir, "share/video").apply { deleteRecursively(); mkdirs() }
    val list = StringBuilder()
    val durations = lyricVideoDurations(card.times, card.endMs)
    card.lines.indices.forEach { i ->
        val frame = File(dir, "frame_$i.png")
        val bitmap = renderLyricsShareCard(context, card, story, showLogo, background, highlight = i)
        frame.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
        list.append("file '").append(frame.name).append("'\nduration ").append("%.3f".format(java.util.Locale.US, durations[i] / 1000.0)).append('\n')
    }
    list.append("file 'frame_${card.lines.lastIndex}.png'\n")
    val listFile = File(dir, "frames.txt").apply { writeText(list.toString()) }
    val out = File(dir, "lyrics.mp4")
    val start = card.times.first() / 1000.0
    val total = durations.sum() / 1000.0
    val inputs = "-y -f concat -safe 0 -i \"${listFile.absolutePath}\" " +
        "-ss ${"%.3f".format(java.util.Locale.US, start)} -t ${"%.3f".format(java.util.Locale.US, total)} -i \"${audio.absolutePath}\" " +
        "-filter_complex \"[0:v]scale=trunc(iw/2)*2:trunc(ih/2)*2,fps=30,format=yuv420p[v];[1:a]${com.sound.to.haptics.haptics.HapticLayout.MUSIC_PAIR}[a]\" " +
        "-map \"[v]\" -map \"[a]\" "
    val tail = " -c:a aac -b:a 192k -movflags +faststart -shortest \"${out.absolutePath}\""
    for (codec in VIDEO_CODECS) {
        out.delete()
        if (com.sound.to.haptics.haptics.stems.TransientTrack.runFfmpeg(inputs + codec + tail) && out.length() > 0) return@withContext out
    }
    null
}

fun lyricVideoDurations(times: List<Long>, endMs: Long): List<Long> = times.mapIndexed { i, t ->
    val next = times.getOrNull(i + 1) ?: endMs
    (next - t).coerceAtLeast(MIN_LINE_MS)
}

private const val MIN_LINE_MS = 400L
private val VIDEO_CODECS = listOf("-c:v libopenh264 -b:v 8M -pix_fmt yuv420p", "-c:v mpeg4 -q:v 2")
private const val PREVIEW_W = 540

private suspend fun renderPreviewFrames(context: Context, card: LyricsShareRequest, story: Boolean, showLogo: Boolean, background: ShareBackground): List<Bitmap> =
    card.lines.indices.map { i ->
        val full = renderLyricsShareCard(context, card, story, showLogo, background, highlight = i)
        val small = Bitmap.createScaledBitmap(full, PREVIEW_W, (full.height * PREVIEW_W / full.width.toFloat()).roundToInt(), true)
        if (small !== full) full.recycle()
        small
    }
private const val DIM_LINE_ALPHA = 0x5C

private fun drawBackdrop(canvas: Canvas, cover: Bitmap?, height: Float) {
    val colors = quarterColors(cover)
    canvas.drawColor(dim(colors.first()))
    val anchors = listOf(0.20f to 0.16f, 0.84f to 0.22f, 0.76f to 0.66f, 0.18f to 0.78f)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    colors.forEachIndexed { i, color ->
        val (fx, fy) = anchors[i]
        val cx = CARD_W * fx
        val cy = height * fy
        val r = CARD_W * 0.95f
        paint.shader = RadialGradient(cx, cy, r, intArrayOf(withAlpha(color, 210), withAlpha(color, 0)), floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, r, paint)
    }
    paint.shader = LinearGradient(0f, 0f, 0f, height, intArrayOf(0x8C000000.toInt(), 0x59000000, 0xCC000000.toInt()), floatArrayOf(0f, 0.42f, 1f), Shader.TileMode.CLAMP)
    canvas.drawRect(0f, 0f, CARD_W.toFloat(), height, paint)
}

private fun quarterColors(bitmap: Bitmap?): List<Int> {
    val fallback = listOf(0xFF3A1C71.toInt(), 0xFFD76D77.toInt(), 0xFF2B5876.toInt(), 0xFFFFAF7B.toInt())
    val b = bitmap ?: return fallback
    val w = b.width
    val h = b.height
    if (w < 2 || h < 2) return fallback
    return listOf(0 to 0, 1 to 0, 1 to 1, 0 to 1).map { (qx, qy) ->
        var r = 0L; var g = 0L; var bl = 0L; var n = 0L
        val step = maxOf(1, w / 32)
        for (y in (qy * h / 2) until ((qy + 1) * h / 2) step step) for (x in (qx * w / 2) until ((qx + 1) * w / 2) step step) {
            val p = b.getPixel(x, y)
            r += (p shr 16) and 0xFF; g += (p shr 8) and 0xFF; bl += p and 0xFF; n++
        }
        val hsv = FloatArray(3)
        android.graphics.Color.RGBToHSV((r / n).toInt(), (g / n).toInt(), (bl / n).toInt(), hsv)
        hsv[1] = (hsv[1] * 1.2f).coerceIn(0.25f, 0.85f)
        hsv[2] = hsv[2].coerceIn(0.35f, 0.75f)
        android.graphics.Color.HSVToColor(hsv)
    }
}

private fun dim(color: Int): Int {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(color, hsv)
    hsv[2] *= 0.45f
    return android.graphics.Color.HSVToColor(hsv)
}

private fun withAlpha(color: Int, alpha: Int) = (color and 0x00FFFFFF) or (alpha shl 24)

private fun drawArtwork(canvas: Canvas, bitmap: Bitmap?, fallback: String, x: Float, y: Float, size: Float) {
    val bounds = RectF(x, y, x + size, y + size)
    val radius = size * 0.10f
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    if (bitmap != null) {
        val scale = size / minOf(bitmap.width, bitmap.height).toFloat()
        val m = Matrix().apply {
            setScale(scale, scale)
            postTranslate(x - (bitmap.width * scale - size) / 2f, y - (bitmap.height * scale - size) / 2f)
        }
        paint.shader = BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply { setLocalMatrix(m) }
    } else {
        val hue = (fallback.hashCode().toFloat() % 360f + 360f) % 360f
        paint.color = android.graphics.Color.HSVToColor(floatArrayOf(hue, 0.55f, 0.45f))
    }
    canvas.drawRoundRect(bounds, radius, radius, paint)
}

private fun drawLogo(canvas: Canvas, context: Context, right: Float, baseline: Float) {
    val logo = runCatching { ResourcesCompat.getDrawable(context.resources, R.drawable.bc_logo, null) }.getOrNull() ?: return
    val w = LOGO_H * logo.intrinsicWidth.coerceAtLeast(1) / logo.intrinsicHeight.coerceAtLeast(1)
    val left = right - w
    val top = baseline - LOGO_H
    logo.setTint(0xE6FFFFFF.toInt())
    logo.setBounds(left.toInt(), top.toInt(), (left + w).toInt(), (top + LOGO_H).toInt())
    logo.draw(canvas)
}

private fun ellipsised(text: String, paint: Paint, width: Float): String {
    if (paint.measureText(text) <= width) return text
    var end = text.length
    while (end > 1 && paint.measureText(text.take(end) + "…") > width) end--
    return text.take(end).trimEnd() + "…"
}

private class CardFonts(context: Context) {
    private val heavy = font(context, R.font.sf_pro_display_heavy) ?: Typeface.DEFAULT_BOLD
    private val semibold = font(context, R.font.sf_pro_display_semibold) ?: Typeface.DEFAULT_BOLD
    private val regular = font(context, R.font.sf_pro_display_regular) ?: Typeface.DEFAULT
    fun heading(size: Float, color: Int) = paint(heavy, size, color)
    fun body(size: Float, color: Int, bold: Boolean = false) = paint(if (bold) semibold else regular, size, color)
    private fun paint(face: Typeface, size: Float, color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = face; textSize = size; this.color = color }
    private fun font(context: Context, id: Int): Typeface? = runCatching { ResourcesCompat.getFont(context, id) }.getOrNull()
}

private suspend fun loadCardBitmap(context: Context, url: String, px: Int): Bitmap? = runCatching {
    val request = ImageRequest.Builder(context).data(artworkAt(url, px) ?: url).size(px).allowHardware(false).build()
    ((context.imageLoader.execute(request) as? SuccessResult)?.drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap
}.getOrNull()

private const val CARD_W = 1080
private const val THUMB_ART_PX = 544
private const val COVER_ART_PX = 1600
private const val MAX_CARD_H = 1920f
private const val CARD_MARGIN = 72f
private const val CARD_CONTENT_W = CARD_W - CARD_MARGIN * 2
private const val LOGO_GAP = 20f
private const val LOGO_H = 44f
private const val BRAND = "BitChord · Sound To Haptics"
private const val HEADER_BASELINE = 132f
private const val HEADER_BOTTOM = 170f
private const val GAP_ABOVE_BODY = 20f
private const val GAP_BELOW_BODY = 20f
private const val FOOTER_THUMB = 160f
private const val FOOTER_PAD = 96f
private val FIT_LADDER = floatArrayOf(96f, 88f, 80f, 72f, 64f, 56f, 50f, 44f, 38f, 32f)
private const val TRACKING = -0.7f / 34f
private const val LEAD = 41f / 34f

private suspend fun saveToGallery(context: Context, bitmap: Bitmap, title: String): Boolean = withContext(Dispatchers.IO) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return@withContext false
    runCatching {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "lyrics-${title.take(40).replace(Regex("[^\\p{L}\\p{N}]+"), "-")}-${System.currentTimeMillis()}.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Sound To Haptics")
        }
        val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@runCatching false
        context.contentResolver.openOutputStream(uri)?.use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) } ?: return@runCatching false
        true
    }.getOrDefault(false)
}

private suspend fun saveVideoToGallery(context: Context, video: File, title: String): Boolean = withContext(Dispatchers.IO) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return@withContext false
    runCatching {
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, "lyrics-${title.take(40).replace(Regex("[^\\p{L}\\p{N}]+"), "-")}-${System.currentTimeMillis()}.mp4")
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/Sound To Haptics")
        }
        val uri = context.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return@runCatching false
        context.contentResolver.openOutputStream(uri)?.use { out -> video.inputStream().use { it.copyTo(out) } } ?: return@runCatching false
        true
    }.getOrDefault(false)
}

@Composable
private fun ShareSegments(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(Capsule()).background(Color.White.copy(alpha = 0.08f)).padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        labels.forEachIndexed { i, label ->
            val on = i == selected
            val fill by androidx.compose.animation.animateColorAsState(if (on) Color.White.copy(alpha = 0.22f) else Color.Transparent, label = "shareSegment")
            Box(
                Modifier.weight(1f).clip(Capsule()).background(fill).clickable { onSelect(i) }.padding(vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal, color = Color.White)
            }
        }
    }
}

private suspend fun cacheForSharing(context: Context, bitmap: Bitmap): android.net.Uri? = withContext(Dispatchers.IO) {
    runCatching {
        val file = File(context.cacheDir, "share/lyrics.png").apply { parentFile?.mkdirs() }
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }.getOrNull()
}

@Composable
fun LyricsShareSheet(request: LyricsShareRequest) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var image by remember(request) { mutableStateOf<Bitmap?>(null) }
    var failed by remember(request) { mutableStateOf(false) }
    var saved by remember(request) { mutableStateOf(false) }
    var story by remember(request) { mutableStateOf(false) }
    var showLogo by remember(request) { mutableStateOf(true) }
    var background by remember(request) { mutableStateOf(ShareBackground.GRADIENT) }
    var asVideo by remember(request) { mutableStateOf(false) }
    var exporting by remember(request) { mutableStateOf(false) }
    LaunchedEffect(request, story, showLogo, background) {
        image = null; failed = false; saved = false
        image = runCatching { renderLyricsShareCard(context, request, story, showLogo, background) }.onFailure { failed = true }.getOrNull()
    }
    var frames by remember(request) { mutableStateOf<List<Bitmap>>(emptyList()) }
    var frameIndex by remember(request) { mutableStateOf(0) }
    LaunchedEffect(request, story, showLogo, background, asVideo) {
        frames = emptyList()
        if (!asVideo || !request.canBeVideo) return@LaunchedEffect
        frames = runCatching { renderPreviewFrames(context, request, story, showLogo, background) }.getOrDefault(emptyList())
        val durations = lyricVideoDurations(request.times, request.endMs)
        while (frames.isNotEmpty()) {
            for (i in frames.indices) {
                frameIndex = i
                kotlinx.coroutines.delay(durations.getOrElse(i) { 1_000L }.coerceIn(MIN_LINE_MS, 4_000L))
            }
        }
    }
    suspend fun video(): File? {
        exporting = true
        return try {
            renderLyricsVideo(context, request, story, showLogo, background).also { if (it == null) failed = true }
        } finally {
            exporting = false
        }
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Share lyrics", style = MaterialTheme.typography.titleLarge.copy(fontSize = 26.sp, fontWeight = FontWeight.Bold), color = Color.White, modifier = Modifier.fillMaxWidth())
        Text("The lines you picked, laid out on a card with the cover.", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.7f), modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 12.dp))
        val bitmap = image
        val ratio = bitmap?.let { it.width.toFloat() / it.height } ?: (9f / 16f)
        val preview = Modifier.fillMaxWidth((0.72f * ratio).coerceIn(0.36f, 0.92f)).aspectRatio(ratio).clip(RoundedCornerShape(18.dp))
        if (bitmap == null) {
            Box(preview.background(Color.White.copy(alpha = 0.06f)), contentAlignment = Alignment.Center) {
                com.sound.to.haptics.ui.apple.AppleSpinner(color = Color.White.copy(alpha = 0.75f), modifier = Modifier.size(24.dp))
            }
        } else {
            val shown = frames.getOrNull(frameIndex)?.takeIf { asVideo } ?: bitmap
            Image(shown.asImageBitmap(), contentDescription = "Your lyrics card", modifier = preview)
        }
        if (failed) Text("Couldn't draw the picture.", style = MaterialTheme.typography.bodyMedium, color = Color(0xFFFF453A), modifier = Modifier.padding(top = 8.dp))
        Spacer(Modifier.height(14.dp))
        if (request.canBeVideo) {
            ShareSegments(listOf("Image", "Video"), if (asVideo) 1 else 0) { asVideo = it == 1 }
            Spacer(Modifier.height(10.dp))
        }
        ShareSegments(ShareBackground.entries.map { it.label }, background.ordinal) { background = ShareBackground.entries[it] }
        Spacer(Modifier.height(10.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.08f)).padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Show logo", style = MaterialTheme.typography.bodyLarge, color = Color.White, modifier = Modifier.weight(1f))
            com.sound.to.haptics.ui.apple.AppleSwitch(checked = showLogo, onCheckedChange = { showLogo = it })
        }
        Spacer(Modifier.height(10.dp))
        GlassAction(
            label = if (story) "Back to the card" else "Make it a story",
            icon = if (story) Icons.AutoMirrored.Rounded.Undo else Icons.Rounded.PhoneIphone,
            accent = false, enabled = image != null, modifier = Modifier.fillMaxWidth(),
        ) { story = !story }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                GlassAction(
                    label = when { exporting -> "Saving…"; saved -> "Saved!"; else -> "Save" },
                    icon = if (saved) Icons.Rounded.Check else Icons.Rounded.Download,
                    accent = false, enabled = image != null && !exporting, modifier = Modifier.weight(1f),
                ) {
                    val drawn = image ?: return@GlassAction
                    scope.launch {
                        saved = if (asVideo) video()?.let { saveVideoToGallery(context, it, request.title) } == true else saveToGallery(context, drawn, request.title)
                    }
                }
            }
            GlassAction(label = if (exporting) "Rendering…" else "Share", icon = Icons.Rounded.IosShare, accent = true, enabled = image != null && !exporting, modifier = Modifier.weight(1f)) {
                val drawn = image ?: return@GlassAction
                scope.launch {
                    val uri = if (asVideo) {
                        video()?.let { FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", it) }
                    } else {
                        cacheForSharing(context, drawn)
                    }
                    if (uri == null) { failed = true; return@launch }
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = if (asVideo) "video/mp4" else "image/png"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(send, "Share your lyrics"))
                }
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
fun GlassAction(label: String, icon: ImageVector, accent: Boolean, enabled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val ink = if (accent) Color.Black else Color.White
    val content: @Composable () -> Unit = {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = ink.copy(alpha = if (enabled) 1f else 0.4f), modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
            Text(label, style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, fontWeight = FontWeight.SemiBold), color = ink.copy(alpha = if (enabled) 1f else 0.4f), maxLines = 1)
        }
    }
    if (LocalLiquidGlass.current && isLiquidGlassSupported()) {
        com.sound.to.haptics.ui.liquid.components.LiquidButton(
            onClick = { if (enabled) onClick() },
            backdrop = LocalAppBackdrop.current,
            tint = if (accent) Color.White else Color.Unspecified,
            surfaceColor = if (accent) Color.White else SOLID_GLASS,
            modifier = modifier.height(56.dp),
        ) { content() }
    } else {
        Box(
            modifier
                .height(56.dp)
                .clip(Capsule())
                .background(if (accent) Color.White else SOLID_GLASS)
                .clickable(enabled = enabled, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) { content() }
    }
}

private val SOLID_GLASS = Color(0xFF2C2C2E)
