package com.sound.to.haptics.haptics

import java.io.File
import java.io.RandomAccessFile

object HapticLayout {
    const val JOIN = "join=inputs=2:channel_layout=3.0:map=0.0-FL|0.1-FC|1.0-FR"
    const val MUSIC_PAIR = "pan=stereo|c0=FL|c1=FC"
    const val HAPTIC_ONLY = "pan=3.0|c0=0*c0|c1=c1|c2=0*c2"
    const val TAG_ARGS = "-metadata ANDROID_HAPTIC=1 -metadata HAPTIC_LAYOUT=LRH"
    const val CONTINUOUS_TAG_ARGS = "-metadata ANDROID_HAPTIC=1 -metadata HAPTIC_LAYOUT=LRM"
    private val MARK = "HAPTIC_LAYOUT=LRH".toByteArray()
    private val CONTINUOUS_MARK = "HAPTIC_LAYOUT=LRM".toByteArray()

    const val CONTINUOUS_GRAPH =
        "[0:a]aformat=sample_fmts=fltp:sample_rates=44100:channel_layouts=stereo," +
            "aresample=44100:resampler=soxr:precision=28,asetpts=N/SR/TB," +
            "aformat=sample_fmts=fltp:channel_layouts=stereo,asplit=2[cm][cd];" +
            "[cd]pan=mono|c0=c1[ch];[cm][ch]$JOIN[out]"
    private const val SCAN_BYTES = 64 * 1024

    fun isCurrent(file: File): Boolean = hasMark(file, MARK)

    fun isContinuousCurrent(file: File): Boolean = hasMark(file, CONTINUOUS_MARK)

    private fun hasMark(file: File, mark: ByteArray): Boolean = runCatching {
        RandomAccessFile(file, "r").use { raf ->
            val buf = ByteArray(minOf(SCAN_BYTES.toLong(), raf.length()).toInt())
            raf.readFully(buf)
            indexOf(buf, mark) >= 0
        }
    }.getOrDefault(false)

    suspend fun upgradeContinuous(file: File): Boolean {
        if (!file.exists() || isContinuousCurrent(file)) return file.exists()
        val pan = if (isCurrent(file)) "pan=3.0|c0=c0|c1=c2|c2=c2" else "pan=3.0|c0=c0|c1=c1|c2=c1"
        val part = File(file.parentFile, file.nameWithoutExtension + ".lrm.part.ogg")
        return try {
            val ok = com.sound.to.haptics.haptics.stems.TransientTrack.runFfmpeg(
                "-y -i \"${file.absolutePath}\" -vn -af \"$pan\" -map_metadata 0 -ar 44100 " +
                    "-c:a libvorbis -q:a 10 $CONTINUOUS_TAG_ARGS \"${part.absolutePath}\"",
            ) && part.length() > 0 && HapticOggValidator.validate(part).valid
            ok && file.delete() && part.renameTo(file)
        } finally {
            part.delete()
        }
    }

    fun readyHapticOnly(context: android.content.Context, file: File): File? =
        hapticOnlyFile(context, file).takeIf { it.length() > 0 && it.lastModified() >= file.lastModified() }

    suspend fun makeHapticOnly(context: android.content.Context, file: File): File? {
        readyHapticOnly(context, file)?.let { return it }
        val out = hapticOnlyFile(context, file)
        out.parentFile?.mkdirs()
        val part = File(out.parentFile, out.name + ".part.ogg")
        return try {
            val ok = com.sound.to.haptics.haptics.stems.TransientTrack.runFfmpeg(
                "-y -i \"${file.absolutePath}\" -vn -af \"$HAPTIC_ONLY\" -ar 44100 -c:a libvorbis -q:a 6 $TAG_ARGS \"${part.absolutePath}\"",
            ) && part.length() > 0
            if (ok && (out.delete() || !out.exists()) && part.renameTo(out)) out else null
        } finally {
            part.delete()
        }
    }

    private fun hapticOnlyFile(context: android.content.Context, file: File) =
        File(File(context.cacheDir, "haptic_only"), Integer.toHexString(file.absolutePath.hashCode()) + ".ogg")

    internal fun indexOf(haystack: ByteArray, needle: ByteArray): Int {
        outer@ for (i in 0..haystack.size - needle.size) {
            for (j in needle.indices) if (haystack[i + j] != needle[j]) continue@outer
            return i
        }
        return -1
    }
}
