package com.sound.to.haptics.haptics.karaoke

import android.content.Context
import com.sound.to.haptics.haptics.HapticLayout
import com.sound.to.haptics.haptics.stems.TransientTrack
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.Closeable
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

object KaraokePcm {
    const val RATE = 44_100
    private const val FRAME_BYTES = 4

    fun fileFor(context: Context, source: File): File =
        File(File(context.cacheDir, "karaoke"), Integer.toHexString(source.absolutePath.hashCode()) + "_" + source.lastModified() + ".pcm")

    private val decoding = Mutex()

    suspend fun decode(context: Context, source: File): File? = decoding.withLock {
        val out = fileFor(context, source)
        if (out.length() > 0) return@withLock out
        val dir = out.parentFile ?: return@withLock null
        dir.mkdirs()
        dir.listFiles()?.filter { it != out }?.forEach { it.delete() }
        val part = File(dir, out.name + ".part")
        try {
            val ok = TransientTrack.runFfmpeg(
                "-y -i \"${source.absolutePath}\" -vn -af \"${HapticLayout.MUSIC_PAIR}\" -ar $RATE -f s16le -c:a pcm_s16le \"${part.absolutePath}\"",
            ) && part.length() > 0
            if (ok && part.renameTo(out)) out else null
        } finally {
            part.delete()
        }
    }

    class Reader(file: File) : Closeable {
        private val raf = RandomAccessFile(file, "r")
        val frames: Long = raf.length() / FRAME_BYTES
        private var bytes = ByteArray(0)

        fun interleaved(start: Long, count: Int, into: FloatArray) {
            into.fill(0f, 0, count * 2)
            fill(start, count) { i, l, r ->
                into[i * 2] = l
                into[i * 2 + 1] = r
            }
        }

        fun planar(start: Long, count: Int, left: FloatArray, right: FloatArray): Int =
            fill(start, count) { i, l, r ->
                left[i] = l
                right[i] = r
            }

        private inline fun fill(start: Long, count: Int, put: (Int, Float, Float) -> Unit): Int {
            val from = maxOf(start, 0L)
            val until = minOf(start + count, frames)
            if (until <= from) return 0
            val n = (until - from).toInt()
            if (bytes.size < n * FRAME_BYTES) bytes = ByteArray(n * FRAME_BYTES)
            raf.seek(from * FRAME_BYTES)
            raf.readFully(bytes, 0, n * FRAME_BYTES)
            val shorts = ByteBuffer.wrap(bytes, 0, n * FRAME_BYTES).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
            val offset = (from - start).toInt()
            for (i in 0 until n) put(offset + i, shorts.get(i * 2) / 32768f, shorts.get(i * 2 + 1) / 32768f)
            return offset + n
        }

        override fun close() = raf.close()
    }
}
