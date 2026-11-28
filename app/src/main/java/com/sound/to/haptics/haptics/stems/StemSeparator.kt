package com.sound.to.haptics.haptics.stems

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import kotlinx.coroutines.ensureActive
import java.io.Closeable
import java.io.File
import java.io.OutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.coroutines.coroutineContext
import kotlin.math.PI
import kotlin.math.cos

enum class Stem { DRUMS, BASS, VOCALS, OTHER }

class StemSeparator(models: Map<Stem, File>) : Closeable {
    companion object {
        const val N_FFT = 4096
        const val HOP = 1024
        const val PAD = N_FFT - HOP
        const val BINS = N_FFT / 2 + 1
        const val F = 1024
        const val T = 512

        const val SPAN = (T - 1) * HOP + N_FFT

        val WINDOW = FloatArray(N_FFT) { (0.5 - 0.5 * cos(2.0 * PI * it / N_FFT)).toFloat() }

        fun frameCount(samples: Long): Long = (samples + PAD + HOP - 1) / HOP
    }

    private val stems = Stem.entries.filter { it in models }
    private val env = OrtEnvironment.getEnvironment()
    private val sessions: Map<Stem, OrtSession> = models.mapValues { (_, file) ->
        env.createSession(
            file.absolutePath,
            OrtSession.SessionOptions().apply {
                setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
                setIntraOpNumThreads(4)
                setCPUArenaAllocator(false)
                setMemoryPatternOptimization(false)
            },
        )
    }
    private val fft = Fft(N_FFT)

    suspend fun separate(input: File, outputs: Map<Stem, File>, onProgress: (Float) -> Unit) {
        val length = input.length() / 4
        require(length > 0) { "empty input" }
        val totalFrames = frameCount(length)
        val slices = ((totalFrames + T - 1) / T).toInt()
        val paddedEnd = PAD + length

        val x = FloatArray(2 * SPAN)
        val specRe = FloatArray(2 * T * BINS)
        val specIm = FloatArray(2 * T * BINS)
        val mag = FloatArray(2 * T * F)
        val est = FloatArray(stems.size * 2 * T * F)
        val acc = FloatArray(stems.size * 2 * SPAN)
        val wsum = FloatArray(SPAN)
        val re = FloatArray(N_FFT)
        val im = FloatArray(N_FFT)
        val readBuf = ByteArray(SPAN * 4)
        val writeBuf = ByteBuffer.allocate(T * HOP * 4 + PAD * 4).order(ByteOrder.LITTLE_ENDIAN)
        val streams: Map<Stem, OutputStream> = outputs.filterKeys { it in sessions }
            .mapValues { it.value.outputStream().buffered(1 shl 16) }

        var native = true
        var dspNanos = 0L
        try {
            RandomAccessFile(input, "r").use { raf ->
                for (k in 0 until slices) {
                    coroutineContext.ensureActive()
                    val f0 = k.toLong() * T
                    val frames = minOf(T.toLong(), totalFrames - f0).toInt()
                    val start = f0 * HOP
                    readSlice(raf, start - PAD, length, readBuf, x)

                    mag.fill(0f)
                    val dspStart = System.nanoTime()
                    native = StemDsp.stft(fft, x, frames, specRe, specIm, mag, re, im) && native
                    dspNanos += System.nanoTime() - dspStart
                    for ((si, stem) in stems.withIndex()) {
                        OnnxTensor.createTensor(env, FloatBuffer.wrap(mag), longArrayOf(2, 1, T.toLong(), F.toLong())).use { t ->
                            sessions.getValue(stem).run(mapOf("x" to t)).use { r ->
                                val out = (r[0] as OnnxTensor).floatBuffer
                                out.get(est, si * 2 * T * F, minOf(2 * T * F, out.remaining()))
                            }
                        }
                    }

                    for (i in 0 until frames) {
                        val o = i * HOP
                        for (n in 0 until N_FFT) wsum[o + n] += WINDOW[n] * WINDOW[n]
                    }
                    val inverseStart = System.nanoTime()
                    native = StemDsp.istft(fft, specRe, specIm, est, stems.size, frames, acc, re, im) && native
                    dspNanos += System.nanoTime() - inverseStart

                    val last = k == slices - 1
                    val finalCount = if (last) minOf(SPAN.toLong(), paddedEnd - start).toInt() else T * HOP
                    for ((si, stem) in stems.withIndex()) {
                        val stream = streams[stem] ?: continue
                        val l = si * 2 * SPAN
                        val r = l + SPAN
                        writeBuf.clear()
                        for (n in 0 until finalCount) {
                            val p = start + n
                            if (p < PAD) continue
                            val w = wsum[n]
                            val lv = if (w > 1e-8f) acc[l + n] / w else 0f
                            val rv = if (w > 1e-8f) acc[r + n] / w else 0f
                            writeBuf.putShort(toS16(lv))
                            writeBuf.putShort(toS16(rv))
                        }
                        stream.write(writeBuf.array(), 0, writeBuf.position())
                    }
                    if (!last) {
                        val carry = SPAN - T * HOP
                        for (channel in 0 until stems.size * 2) {
                            val base = channel * SPAN
                            System.arraycopy(acc, base + T * HOP, acc, base, carry)
                            acc.fill(0f, base + carry, base + SPAN)
                        }
                        System.arraycopy(wsum, T * HOP, wsum, 0, carry)
                        wsum.fill(0f, carry, SPAN)
                    }
                    onProgress((k + 1).toFloat() / slices)
                }
            }
            android.util.Log.d("StemSeparator", "spectral work ${dspNanos / 1_000_000} ms over $slices slices, native=$native")
        } finally {
            streams.values.forEach { runCatching { it.close() } }
        }
    }

    private fun readSlice(raf: RandomAccessFile, from: Long, length: Long, buf: ByteArray, x: FloatArray) {
        x.fill(0f)
        val first = maxOf(0L, from)
        val lastExclusive = minOf(length, from + SPAN)
        if (lastExclusive <= first) return
        val count = (lastExclusive - first).toInt()
        raf.seek(first * 4)
        raf.readFully(buf, 0, count * 4)
        val bb = ByteBuffer.wrap(buf, 0, count * 4).order(ByteOrder.LITTLE_ENDIAN)
        val offset = (first - from).toInt()
        for (i in 0 until count) {
            x[offset + i] = bb.short / 32768f
            x[SPAN + offset + i] = bb.short / 32768f
        }
    }

    private fun toS16(v: Float): Short = (v.coerceIn(-1f, 1f) * 32767f).toInt().toShort()

    override fun close() {
        sessions.values.forEach { runCatching { it.close() } }
    }
}
