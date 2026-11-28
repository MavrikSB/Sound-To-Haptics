package com.sound.to.haptics.debug

import android.content.Context
import com.sound.to.haptics.haptics.stems.Stem
import com.sound.to.haptics.haptics.stems.StemModel
import com.sound.to.haptics.haptics.stems.StemSeparator
import com.sound.to.haptics.haptics.stems.TransientMix
import com.sound.to.haptics.haptics.stems.TransientTrack
import java.io.DataOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

object StemLab {
    class Result(
        val oggs: Map<Stem, File>,
        val peaks: Map<Stem, FloatArray>,
        val summary: String,
    )

    const val PEAK_MS = 10

    suspend fun split(context: Context, source: File, dir: File, strength: Float, onStatus: (String, Float) -> Unit): Result? {
        if (!StemModel.isReady(context)) { onStatus("Download the AI model in Settings > Haptics first.", 0f); return null }
        if (!StemModel.deviceCanRun(context)) { onStatus("This device doesn't have enough memory for the AI model.", 0f); return null }
        onStatus("Decoding...", 0f)
        val mix = File(dir, "mix.pcm")
        if (!TransientTrack.runFfmpeg("-y -i \"${source.absolutePath}\" -vn -ac 2 -ar 44100 -f s16le \"${mix.absolutePath}\"") || mix.length() == 0L) {
            onStatus("Couldn't decode that file.", 0f)
            return null
        }
        val pcm = listOf(Stem.DRUMS, Stem.BASS).associateWith { File(dir, "${it.name.lowercase()}.pcm") }
        StemSeparator(Stem.entries.associateWith { StemModel.file(context, it) }).use { separator ->
            separator.separate(mix, pcm) { onStatus("Separating stems... ${(it * 100).toInt()}%", 0.05f + 0.85f * it) }
        }
        mix.delete()
        val peaks = pcm.mapValues { (_, file) -> peaks(file) }
        val oggs = pcm.mapValues { (stem, file) ->
            val name = stem.name.lowercase()
            onStatus("Writing the $name haptic track...", 0.95f)
            val wav = File(dir, "$name.wav").also { writeWav(file, it); file.delete() }
            val ogg = File(dir, "$name.ogg")
            val drums = stem == Stem.DRUMS
            val asStems = if (drums) "c0=0.5*c0+0.5*c1|c1=0*c0" else "c0=0*c0|c1=0.5*c0+0.5*c1"
            val graph = "[0:a]asplit=2[m][s];[m]aformat=sample_fmts=fltp:sample_rates=44100:channel_layouts=stereo[a];" +
                "[s]pan=stereo|$asStems[st];" +
                TransientTrack.hapticGraph("[st]", TransientMix(drums = if (drums) 1f else 0f), strength, "[h]") + ";" +
                "[a][h]${com.sound.to.haptics.haptics.HapticLayout.JOIN}[out]"
            val ok = TransientTrack.runFfmpeg(
                "-y -i \"${wav.absolutePath}\" -filter_complex \"$graph\" -map \"[out]\" -ar 44100 -c:a libvorbis -q:a 8 " +
                    "${com.sound.to.haptics.haptics.HapticLayout.TAG_ARGS} \"${ogg.absolutePath}\"",
            )
            wav.delete()
            if (!ok) { onStatus("Couldn't write the $name haptic track.", 0f); return null }
            ogg
        }
        onStatus("Done", 1f)
        return Result(oggs, peaks, "Drums and bass split. Tap one to hear and feel it on its own.")
    }

    internal fun peaks(pcm: File): FloatArray {
        val frame = 44100 * PEAK_MS / 1000 * 4
        val n = (pcm.length() / frame).toInt()
        val out = FloatArray(n)
        val buf = ByteArray(frame)
        pcm.inputStream().buffered(1 shl 16).use { input ->
            for (f in 0 until n) {
                var read = 0
                while (read < frame) { val r = input.read(buf, read, frame - read); if (r < 0) break; read += r }
                val bb = ByteBuffer.wrap(buf, 0, read).order(ByteOrder.LITTLE_ENDIAN)
                var m = 0
                repeat(read / 2) { m = maxOf(m, kotlin.math.abs(bb.short.toInt())) }
                out[f] = m / 32768f
            }
        }
        val top = out.maxOrNull()?.takeIf { it > 0f } ?: return out
        for (i in out.indices) out[i] /= top
        return out
    }

    internal fun writeWav(pcm: File, wav: File) {
        val dataLen = pcm.length().toInt()
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray()); putInt(36 + dataLen); put("WAVE".toByteArray())
            put("fmt ".toByteArray()); putInt(16); putShort(1); putShort(2)
            putInt(44100); putInt(44100 * 4); putShort(4); putShort(16)
            put("data".toByteArray()); putInt(dataLen)
        }
        DataOutputStream(wav.outputStream().buffered()).use { out ->
            out.write(header.array())
            pcm.inputStream().use { it.copyTo(out, 1 shl 16) }
        }
    }
}
