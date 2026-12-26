package com.sound.to.haptics.ui.bitchord

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLExt
import android.opengl.EGLSurface
import android.opengl.GLES20
import android.opengl.GLUtils
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.view.Surface
import androidx.core.content.FileProvider
import com.sound.to.haptics.bitchord.data.canvas.MotionArtwork
import com.sound.to.haptics.haptics.HapticLayout
import com.sound.to.haptics.haptics.stems.TransientTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.coroutines.coroutineContext

internal class ShareTimeline(
    val segments: List<Pair<Long, Long>>,
    val windows: List<LineWindow>,
    val durationMs: Long,
) {
    fun trackMsAt(outputUs: Long): Long {
        var left = (outputUs / 1000).coerceAtLeast(0L)
        for ((start, end) in segments) {
            val length = end - start
            if (left < length) return start + left
            left -= length
        }
        return segments.lastOrNull()?.second ?: 0L
    }
}

internal class LineWindow(val line: Int, val fromUs: Long, val toUs: Long)

internal fun shareTimeline(lines: List<LyricsShareLine>): ShareTimeline? {
    val segments = mutableListOf<Pair<Long, Long>>()
    val windows = mutableListOf<LineWindow>()
    var cursor = 0L
    lines.forEachIndexed { index, line ->
        val start: Long = line.startMs
            ?: (if (line.isGap) lines.take(index).lastOrNull { !it.isGap && (it.endMs != null || it.startMs != null) }?.let { it.endMs ?: it.startMs } else null)
            ?: return@forEachIndexed
        val rawEnd: Long = line.endMs
            ?: (if (line.isGap) lines.drop(index + 1).firstOrNull { !it.isGap && it.startMs != null }?.startMs else null)
            ?: return@forEachIndexed
        val room = MAX_SHARE_MS - cursor
        if (room <= MIN_LINE_MS) return@forEachIndexed
        val end = minOf(rawEnd, start + room)
        if (end - start < MIN_LINE_MS) return@forEachIndexed
        val last = segments.lastOrNull()
        if (last != null && last.second == start) {
            segments[segments.lastIndex] = last.first to end
        } else {
            segments += start to end
        }
        windows += LineWindow(index, cursor * 1000, (cursor + end - start) * 1000)
        cursor += end - start
    }
    return if (windows.isEmpty()) null else ShareTimeline(segments, windows, cursor)
}

internal suspend fun exportLyricsVideo(
    context: Context,
    request: LyricsShareRequest,
    clip: MotionArtwork?,
    painter: LyricsCardPainter,
    backdrop: Bitmap?,
    onProgress: ((Int) -> Unit)? = null,
): File? {
    val folder = File(context.cacheDir, SHARE_FOLDER).apply { mkdirs() }
    val out = File(folder, VIDEO_FILE_NAME)
    val timeline = shareTimeline(request.lines)
    val width = painter.width and 1.inv()
    val height = painter.height and 15.inv()
    val lengthMs = timeline?.durationMs ?: MIN_LENGTH_MS
    val frames = clip?.let { clipFrames(folder, it, width, height) }.orEmpty()
    val still = if (frames.isEmpty()) withContext(Dispatchers.Default) { renderLyricsShareBackdrop(backdrop, height) } else null
    val audio = timeline?.let { t -> request.audio?.takeIf { it.isFile }?.let { cutAudio(folder, it, t) } }
    val total = ((lengthMs * FRAME_RATE + 999) / 1000).toInt().coerceAtLeast(1)
    val main = Handler(Looper.getMainLooper())
    val job = coroutineContext[Job]
    val filter = Paint(Paint.FILTER_BITMAP_FLAG)
    val dest = Rect(0, 0, width, height)
    val draw: (Int, Canvas) -> Unit = { n, canvas ->
        if (still != null) {
            canvas.drawBitmap(still, 0f, 0f, null)
        } else {
            val frame = BitmapFactory.decodeFile(frames[n % frames.size].path)
            if (frame != null) {
                canvas.drawBitmap(frame, null, dest, filter)
                frame.recycle()
            }
            canvas.drawColor(CLIP_DIM)
        }
        painter.drawOn(canvas, timeline?.trackMsAt(n * 1_000_000L / FRAME_RATE))
    }
    var reported = -1
    val progress: (Int) -> Unit = { n ->
        val p = (n * 100 / total).coerceIn(0, 99)
        if (p != reported) {
            reported = p
            main.post { onProgress?.invoke(p) }
        }
    }
    val worker = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    return try {
        val done = withContext(worker) {
            runCatching { encode(out, width, height, total, lengthMs * 1000, audio, draw, progress) { job?.isActive != false } }.getOrDefault(false)
        }
        if (done && out.length() > 0) {
            main.post { onProgress?.invoke(100) }
            out
        } else {
            null
        }
    } finally {
        worker.close()
    }
}

private suspend fun clipFrames(folder: File, clip: MotionArtwork, width: Int, height: Int): List<File> {
    val dir = File(folder, CLIP_FOLDER)
    val w = (width / 4) and 1.inv()
    val h = (height / 4) and 1.inv()
    for (url in listOfNotNull(clip.url, clip.fallbackUrl).distinct()) {
        dir.deleteRecursively()
        dir.mkdirs()
        TransientTrack.runFfmpeg(
            "-y -t $CLIP_MAX_S -i \"$url\" -an " +
                "-vf \"fps=$FRAME_RATE,scale=$w:$h:force_original_aspect_ratio=increase,crop=$w:$h,gblur=sigma=$BLUR_SIGMA\" " +
                "-q:v 3 \"${dir.absolutePath}/f%05d.jpg\"",
        )
        val files = dir.listFiles { f -> f.name.endsWith(".jpg") }?.sortedBy { it.name }.orEmpty()
        if (files.isNotEmpty()) return files
    }
    return emptyList()
}

private suspend fun cutAudio(folder: File, source: File, timeline: ShareTimeline): File? {
    val out = File(folder, AUDIO_FILE_NAME)
    val count = timeline.segments.size
    val splits = (0 until count).joinToString("") { "[s$it]" }
    val trims = timeline.segments.mapIndexed { i, (start, end) ->
        "[s$i]atrim=start=${seconds(start)}:end=${seconds(end)},asetpts=PTS-STARTPTS[a$i]"
    }.joinToString(";")
    val joined = (0 until count).joinToString("") { "[a$it]" } + "concat=n=$count:v=0:a=1[a]"
    for (pair in listOf("${HapticLayout.MUSIC_PAIR},", "")) {
        out.delete()
        val graph = "[0:a]${pair}asplit=$count$splits;$trims;$joined"
        val ok = TransientTrack.runFfmpeg(
            "-y -i \"${source.absolutePath}\" -filter_complex \"$graph\" -map \"[a]\" -c:a aac -b:a 192k \"${out.absolutePath}\"",
        )
        if (ok && out.length() > 0) return out
    }
    return null
}

private fun seconds(ms: Long) = "%.3f".format(Locale.US, ms / 1000.0)

private fun encode(
    out: File,
    width: Int,
    height: Int,
    frames: Int,
    lengthUs: Long,
    audio: File?,
    draw: (Int, Canvas) -> Unit,
    progress: (Int) -> Unit,
    active: () -> Boolean,
): Boolean {
    val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
        setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
        setInteger(MediaFormat.KEY_BIT_RATE, VIDEO_BITRATE)
        setInteger(MediaFormat.KEY_FRAME_RATE, FRAME_RATE)
        setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
    }
    val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
    var gl: GlFrame? = null
    var surface: Surface? = null
    var muxer: MediaMuxer? = null
    var muxing = false
    val extractor = audio?.let { file -> runCatching { MediaExtractor().apply { setDataSource(file.path) } }.getOrNull() }
    try {
        codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        val input = codec.createInputSurface().also { surface = it }
        codec.start()
        val glFrame = GlFrame(input, width, height).also { gl = it }
        val audioIndex = extractor?.let { ex ->
            (0 until ex.trackCount).firstOrNull { ex.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true }
        }
        audioIndex?.let { extractor.selectTrack(it) }
        val mux = MediaMuxer(out.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        muxer = mux
        val frame = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(frame)
        val info = MediaCodec.BufferInfo()
        var videoTrack = -1
        var audioTrack = -1

        fun drain(ending: Boolean): Boolean {
            var idle = 0
            while (true) {
                val index = codec.dequeueOutputBuffer(info, if (ending) DRAIN_WAIT_US else 0L)
                when {
                    index == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                        if (!ending) return true
                        if (++idle > DRAIN_IDLE_LIMIT) return false
                    }
                    index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        videoTrack = mux.addTrack(codec.outputFormat)
                        if (extractor != null && audioIndex != null) audioTrack = mux.addTrack(extractor.getTrackFormat(audioIndex))
                        mux.start()
                        muxing = true
                    }
                    index >= 0 -> {
                        val buffer = codec.getOutputBuffer(index)
                        if (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) info.size = 0
                        if (buffer != null && info.size > 0 && muxing) {
                            buffer.position(info.offset)
                            buffer.limit(info.offset + info.size)
                            mux.writeSampleData(videoTrack, buffer, info)
                        }
                        codec.releaseOutputBuffer(index, false)
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return true
                    }
                }
            }
        }

        for (n in 0 until frames) {
            if (!active()) return false
            draw(n, canvas)
            glFrame.draw(frame, n * 1_000_000_000L / FRAME_RATE)
            if (!drain(false)) return false
            progress(n)
        }
        codec.signalEndOfInputStream()
        if (!drain(true) || !muxing) return false

        if (extractor != null && audioTrack >= 0) {
            val buffer = ByteBuffer.allocate(AUDIO_BUFFER)
            val sample = MediaCodec.BufferInfo()
            while (active()) {
                val size = extractor.readSampleData(buffer, 0)
                if (size < 0) break
                val at = extractor.sampleTime
                if (at > lengthUs) break
                val key = if (extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC != 0) MediaCodec.BUFFER_FLAG_KEY_FRAME else 0
                sample.set(0, size, at, key)
                mux.writeSampleData(audioTrack, buffer, sample)
                extractor.advance()
            }
        }
        frame.recycle()
        mux.stop()
        muxing = false
        return active()
    } finally {
        runCatching { codec.stop() }
        runCatching { codec.release() }
        runCatching { gl?.release() }
        runCatching { surface?.release() }
        runCatching { if (muxing) muxer?.stop() }
        runCatching { muxer?.release() }
        runCatching { extractor?.release() }
    }
}

private class GlFrame(surface: Surface, private val width: Int, private val height: Int) {
    private val display: EGLDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
    private val context: EGLContext
    private val target: EGLSurface
    private val program: Int
    private val texture: Int
    private var uploaded = false
    private val quad: FloatBuffer = ByteBuffer.allocateDirect(QUAD.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
        put(QUAD)
        position(0)
    }

    init {
        val version = IntArray(2)
        check(EGL14.eglInitialize(display, version, 0, version, 1))
        val attributes = intArrayOf(
            EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_ALPHA_SIZE, 8,
            EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT, EGL_RECORDABLE_ANDROID, 1, EGL14.EGL_NONE,
        )
        val configs = arrayOfNulls<EGLConfig>(1)
        val count = IntArray(1)
        check(EGL14.eglChooseConfig(display, attributes, 0, configs, 0, 1, count, 0) && count[0] > 0)
        context = EGL14.eglCreateContext(display, configs[0], EGL14.EGL_NO_CONTEXT, intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE), 0)
        check(context != EGL14.EGL_NO_CONTEXT)
        target = EGL14.eglCreateWindowSurface(display, configs[0], surface, intArrayOf(EGL14.EGL_NONE), 0)
        check(target != EGL14.EGL_NO_SURFACE)
        check(EGL14.eglMakeCurrent(display, target, target, context))
        program = link()
        texture = IntArray(1).also { GLES20.glGenTextures(1, it, 0) }[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texture)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
    }

    fun draw(bitmap: Bitmap, timeNs: Long) {
        GLES20.glViewport(0, 0, width, height)
        GLES20.glUseProgram(program)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texture)
        if (uploaded) GLUtils.texSubImage2D(GLES20.GL_TEXTURE_2D, 0, 0, 0, bitmap) else GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)
        uploaded = true
        val position = GLES20.glGetAttribLocation(program, "aPos")
        val uv = GLES20.glGetAttribLocation(program, "aUv")
        quad.position(0)
        GLES20.glVertexAttribPointer(position, 2, GLES20.GL_FLOAT, false, 16, quad)
        GLES20.glEnableVertexAttribArray(position)
        quad.position(2)
        GLES20.glVertexAttribPointer(uv, 2, GLES20.GL_FLOAT, false, 16, quad)
        GLES20.glEnableVertexAttribArray(uv)
        GLES20.glUniform1i(GLES20.glGetUniformLocation(program, "uTex"), 0)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        EGLExt.eglPresentationTimeANDROID(display, target, timeNs)
        check(EGL14.eglSwapBuffers(display, target))
    }

    fun release() {
        GLES20.glDeleteTextures(1, intArrayOf(texture), 0)
        GLES20.glDeleteProgram(program)
        EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
        EGL14.eglDestroySurface(display, target)
        EGL14.eglDestroyContext(display, context)
        EGL14.eglReleaseThread()
    }

    private fun link(): Int {
        fun shader(type: Int, source: String): Int = GLES20.glCreateShader(type).also {
            GLES20.glShaderSource(it, source)
            GLES20.glCompileShader(it)
            val ok = IntArray(1)
            GLES20.glGetShaderiv(it, GLES20.GL_COMPILE_STATUS, ok, 0)
            check(ok[0] != 0)
        }
        val made = GLES20.glCreateProgram()
        GLES20.glAttachShader(made, shader(GLES20.GL_VERTEX_SHADER, VERTEX))
        GLES20.glAttachShader(made, shader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT))
        GLES20.glLinkProgram(made)
        val ok = IntArray(1)
        GLES20.glGetProgramiv(made, GLES20.GL_LINK_STATUS, ok, 0)
        check(ok[0] != 0)
        return made
    }
}

internal fun shareVideoIntent(context: Context, video: File): Intent? = runCatching {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", video)
    Intent(Intent.ACTION_SEND)
        .setType(VIDEO_MIME)
        .putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
}.getOrNull()

internal suspend fun saveVideoToGallery(context: Context, video: File, label: String): Boolean = withContext(Dispatchers.IO) {
    val name = "bitchord-lyrics-${label.replace(' ', '-').lowercase(Locale.ROOT)}.mp4"
    runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, name)
                put(MediaStore.Video.Media.MIME_TYPE, VIDEO_MIME)
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/Sound To Haptics")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val uri: Uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: error("no row")
            try {
                val written = resolver.openOutputStream(uri)?.use { sink -> video.inputStream().use { it.copyTo(sink) } } ?: error("no stream")
                check(written == video.length()) { "short write" }
                val published = resolver.update(uri, ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) }, null, null)
                check(published == 1) { "not published" }
            } catch (e: Throwable) {
                runCatching { resolver.delete(uri, null, null) }
                throw e
            }
        } else {
            @Suppress("DEPRECATION")
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), "Sound To Haptics")
            dir.mkdirs()
            video.copyTo(File(dir, name), overwrite = true)
        }
        true
    }.getOrDefault(false)
}

private const val SHARE_FOLDER = "shared"
private const val VIDEO_FILE_NAME = "lyrics.mp4"
private const val AUDIO_FILE_NAME = "lyrics-audio.m4a"
private const val CLIP_FOLDER = "lyrics-clip"
private const val VIDEO_MIME = "video/mp4"
private const val MIN_LENGTH_MS = 10_000L
private const val MAX_SHARE_MS = 180_000L
private const val MIN_LINE_MS = 300L
private const val FRAME_RATE = 30
private const val CLIP_MAX_S = 30
private const val BLUR_SIGMA = 12
private const val CLIP_DIM = 0x66000000
private const val VIDEO_BITRATE = 10_000_000
private const val AUDIO_BUFFER = 1 shl 20
private const val DRAIN_WAIT_US = 10_000L
private const val DRAIN_IDLE_LIMIT = 500
private const val EGL_RECORDABLE_ANDROID = 0x3142
private val QUAD = floatArrayOf(-1f, -1f, 0f, 1f, 1f, -1f, 1f, 1f, -1f, 1f, 0f, 0f, 1f, 1f, 1f, 0f)
private const val VERTEX = "attribute vec4 aPos; attribute vec2 aUv; varying vec2 vUv; void main() { gl_Position = aPos; vUv = aUv; }"
private const val FRAGMENT = "precision mediump float; varying vec2 vUv; uniform sampler2D uTex; void main() { gl_FragColor = texture2D(uTex, vUv); }"
