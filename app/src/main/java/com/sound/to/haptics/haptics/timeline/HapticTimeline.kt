package com.sound.to.haptics.haptics.timeline

import android.content.Context
import com.sound.to.haptics.haptics.HapticLayout
import com.sound.to.haptics.haptics.stems.NativeDsp
import com.sound.to.haptics.haptics.stems.TransientTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import java.nio.file.StandardOpenOption

class HapticTimeline(
    val durationMs: Int,
    val source: Int,
    val events: List<Event>,
    val textures: List<Texture>,
) {
    enum class Kind { KICK, SNARE, HAT, OTHER, VOCAL, BASS, INSTRUMENT, VOCAL_ONLY }
    enum class Layer { BASS, MELODY, VOCAL, VOICE }

    class Event(val timeMs: Int, val kind: Kind, val strength: Float, val sharpness: Float)

    class Texture(val layer: Layer, val timesMs: IntArray, val intensity: FloatArray, val sharpness: FloatArray)

    companion object {
        const val FORMAT_VERSION = 1
        const val ALGO_VERSION = 11
        const val SOURCE_DEVICE = 0
        const val MAX_BYTES = 16 shl 20
        private val MAGIC = "STHT".toByteArray()

        fun parse(bytes: ByteArray): HapticTimeline? = runCatching {
            if (bytes.size < 24 || !bytes.copyOf(4).contentEquals(MAGIC)) return null
            val b = ByteBuffer.wrap(bytes, 4, bytes.size - 4).order(ByteOrder.LITTLE_ENDIAN)
            if (b.short.toInt() != FORMAT_VERSION || b.short.toInt() != ALGO_VERSION) return null
            val source = b.get().toInt()
            b.get(); b.short
            val duration = b.int
            val eventCount = b.int
            if (eventCount < 0 || eventCount > b.remaining() / 8) return null
            val events = List(eventCount) {
                val t = b.int
                val kind = Kind.entries.getOrNull(b.get().toInt()) ?: return null
                val strength = u8(b.get())
                val sharpness = u8(b.get())
                b.get()
                Event(t, kind, strength, sharpness)
            }
            val textureCount = b.int
            if (textureCount < 0 || textureCount > b.remaining() / 8) return null
            val textures = List(textureCount) {
                val layer = Layer.entries.getOrNull(b.get().toInt()) ?: return null
                b.get()
                val n = b.short.toInt() and 0xFFFF
                var t = b.int
                val times = IntArray(n)
                val intensity = FloatArray(n)
                val sharpness = FloatArray(n)
                for (i in 0 until n) {
                    t += b.short.toInt() and 0xFFFF
                    times[i] = t
                    intensity[i] = u8(b.get())
                    sharpness[i] = u8(b.get())
                }
                Texture(layer, times, intensity, sharpness)
            }
            HapticTimeline(duration, source, events, textures)
        }.getOrNull()

        private fun u8(v: Byte) = (v.toInt() and 0xFF) / 255f
    }
}

object NativeTransient {
    val available: Boolean get() = NativeDsp.available

    @JvmStatic
    external fun features(samples: FloatArray): FloatArray?

    @JvmStatic
    external fun design(activations: FloatArray, samples: FloatArray, sungShare: ByteArray?): ByteArray?

    @JvmStatic
    external fun render(timeline: ByteArray, mode: Int, strength: Float, beats: Float, vocals: Float, motorHz: Float, motorQ: Float, rate: Int): ByteArray?

    @JvmStatic
    external fun pulses(timeline: ByteArray, mode: Int, strength: Float, beats: Float, vocals: Float, motorHz: Float, motorQ: Float, stepMs: Int): ByteArray?
}

object TimelineStore {
    private const val SAMPLE_RATE = 22050

    fun fileFor(continuousOgg: File) = File(continuousOgg.parentFile, continuousOgg.nameWithoutExtension + ".timeline")

    fun read(file: File): HapticTimeline? =
        file.takeIf { it.length() in 1..HapticTimeline.MAX_BYTES.toLong() }?.let { runCatching { HapticTimeline.parse(it.readBytes()) }.getOrNull() }

    fun current(continuousOgg: File): HapticTimeline? =
        read(fileFor(continuousOgg))?.takeIf { it.source == HapticTimeline.SOURCE_DEVICE }

    suspend fun build(context: Context, continuousOgg: File, onProgress: (Float) -> Unit): HapticTimeline? {
        onProgress(0f)
        return analyzeOnDevice(context, continuousOgg, onProgress)?.also { TransientBake.bake(context, continuousOgg) }
    }

    fun save(continuousOgg: File, bytes: ByteArray): HapticTimeline? {
        val timeline = HapticTimeline.parse(bytes) ?: return null
        val target = fileFor(continuousOgg)
        val part = File(target.parentFile, target.name + ".part")
        val ok = runCatching { part.writeBytes(bytes) }.isSuccess && (target.delete() || !target.exists()) && part.renameTo(target)
        part.delete()
        return timeline.takeIf { ok }
    }

    fun delete(continuousOgg: File) {
        fileFor(continuousOgg).delete()
        TransientBake.delete(continuousOgg)
    }

    suspend fun analyzeOnDevice(context: Context, continuousOgg: File, onProgress: (Float) -> Unit): HapticTimeline? =
        withContext(Dispatchers.Default) {
            if (!NativeTransient.available) return@withContext null
            val pcm = File(context.cacheDir, "timeline_${System.nanoTime()}.f32")
            try {
                val ok = TransientTrack.runFfmpeg(
                    "-y -i \"${continuousOgg.absolutePath}\" -vn -af \"${HapticLayout.MUSIC_PAIR},pan=mono|c0=0.5*c0+0.5*c1\" " +
                        "-ar $SAMPLE_RATE -f f32le \"${pcm.absolutePath}\"",
                )
                if (!ok || pcm.length() < 4) return@withContext null
                onProgress(0.4f)
                val samples = FloatArray((pcm.length() / 4).toInt())
                FileChannel.open(pcm.toPath(), StandardOpenOption.READ).use { ch ->
                    ch.map(FileChannel.MapMode.READ_ONLY, 0, samples.size * 4L).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer().get(samples)
                }
                pcm.delete()
                val heard = HapticNet.listen(context, samples) { onProgress(0.4f + 0.1f * it) } ?: return@withContext null
                val bytes = NativeTransient.design(heard, samples, SungShare.of(samples) { onProgress(0.5f + 0.45f * it) }) ?: return@withContext null
                onProgress(1f)
                save(continuousOgg, bytes)
            } finally {
                pcm.delete()
            }
        }
}
