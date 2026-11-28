package com.sound.to.haptics.haptics.stems

import android.app.ActivityManager
import android.content.Context
import android.util.Log
import com.sound.to.haptics.haptics.HapticAudioShaping
import com.sound.to.haptics.haptics.HapticLayout
import com.sound.to.haptics.haptics.HapticOggValidator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.util.Locale

object TransientTrack {
    private const val TAG = "TransientTrack"

    fun oggFor(continuousOgg: File): File = sibling(continuousOgg, ".transient4.ogg")
    fun stemsFor(continuousOgg: File): File = sibling(continuousOgg, ".stems.ogg")
    private fun mixFor(continuousOgg: File): File = sibling(continuousOgg, ".transient4.mix")
    private fun sibling(continuousOgg: File, suffix: String) = File(continuousOgg.parentFile, continuousOgg.nameWithoutExtension + suffix)
    private fun legacy(continuousOgg: File) = listOf(
        ".transient.ogg", ".transient2.ogg", ".transient3.ogg", ".transient3.mix", ".stemhaptics",
    ).map { sibling(continuousOgg, it) }

    private fun tag(mix: TransientMix, strength: Float) = "${TransientShaping.current().tag}:drums=${mix.drums},$strength"

    fun isBuilt(continuousOgg: File): Boolean = oggFor(continuousOgg).length() > 0 && hasStems(continuousOgg) && HapticLayout.isCurrent(oggFor(continuousOgg))

    fun hasStems(continuousOgg: File): Boolean = stemsFor(continuousOgg).length() > 0

    fun isCurrent(continuousOgg: File, mix: TransientMix, strength: Float): Boolean =
        isBuilt(continuousOgg) && runCatching { mixFor(continuousOgg).readText() }.getOrNull() == tag(mix, strength)

    fun delete(continuousOgg: File) {
        (listOf(oggFor(continuousOgg), stemsFor(continuousOgg), mixFor(continuousOgg)) + legacy(continuousOgg)).forEach { it.delete() }
    }

    suspend fun build(
        context: Context,
        source: File,
        frontPairOnly: Boolean,
        continuousOgg: File,
        mix: TransientMix,
        strength: Float,
        limitSeconds: Int? = null,
        onProgress: (Float) -> Unit,
    ): Boolean = withContext(Dispatchers.Default) {
        if (!StemModel.isReady(context) || !StemModel.deviceCanRun(context)) return@withContext false
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val mem = ActivityManager.MemoryInfo().also { am?.getMemoryInfo(it) }
        if (mem.lowMemory || mem.availMem < 700_000_000L) {
            Log.w(TAG, "not enough free memory to separate (${mem.availMem / 1_000_000} MB)")
            return@withContext false
        }
        val work = File(context.cacheDir, "transient_${System.nanoTime()}").apply { mkdirs() }
        try {
            val pcm = File(work, "mix.pcm")
            val pan = if (frontPairOnly) "-af \"${HapticLayout.MUSIC_PAIR}\" " else "-ac 2 "
            val limit = limitSeconds?.let { "-t $it " }.orEmpty()
            if (!runFfmpeg("-y -i \"${source.absolutePath}\" -vn $limit$pan-ar 44100 -f s16le \"${pcm.absolutePath}\"")) return@withContext false
            onProgress(0.05f)

            val drums = File(work, "drums.pcm")
            StemSeparator(mapOf(Stem.DRUMS to StemModel.file(context, Stem.DRUMS))).use { separator ->
                separator.separate(pcm, mapOf(Stem.DRUMS to drums)) { onProgress(0.05f + 0.8f * it) }
            }
            pcm.delete()
            val stems = stemsFor(continuousOgg)
            val part = sibling(continuousOgg, ".stems.part.ogg")
            val saved = saveStems(drums, part) && part.length() > 0 && run { stems.delete(); part.renameTo(stems) }
            part.delete()
            if (!saved) return@withContext false
            onProgress(0.9f)
            val ok = render(context, continuousOgg, mix, strength)
            if (ok) legacy(continuousOgg).forEach { it.delete() }
            onProgress(1f)
            ok
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Log.w(TAG, "transient build failed", e)
            false
        } finally {
            work.deleteRecursively()
        }
    }

    private suspend fun saveStems(drums: File, out: File): Boolean = runFfmpeg(
        "-y -f s16le -ar 44100 -ac 2 -i \"${drums.absolutePath}\" " +
            "-af \"pan=stereo|c0=0.5*c0+0.5*c1|c1=0*c0\" -c:a libvorbis -q:a 6 \"${out.absolutePath}\"",
    )

    suspend fun render(context: Context, continuousOgg: File, mix: TransientMix, strength: Float): Boolean =
        withContext(Dispatchers.Default) {
            val stems = stemsFor(continuousOgg)
            if (!hasStems(continuousOgg)) return@withContext false
            val part = sibling(continuousOgg, ".transient4.part.ogg")
            try {
                val graph = "[0:a]${HapticLayout.MUSIC_PAIR},aformat=sample_fmts=fltp:sample_rates=44100:channel_layouts=stereo[a];" +
                    "${hapticGraph("[1:a]", mix, strength, "[h]")};" +
                    "[a][h]${HapticLayout.JOIN}[out]"
                val ok = runFfmpeg(
                    "-y -i \"${continuousOgg.absolutePath}\" -i \"${stems.absolutePath}\" -vn -filter_complex \"$graph\" " +
                        "-map \"[out]\" -ar 44100 -c:a libvorbis -q:a 10 ${HapticLayout.TAG_ARGS} " +
                        "-metadata title=\"Sound To Haptics\" -shortest \"${part.absolutePath}\"",
                ) && runCatching { HapticOggValidator.validate(part).valid }.getOrDefault(false)
                if (!ok) return@withContext false
                val ogg = oggFor(continuousOgg)
                ogg.delete()
                part.renameTo(ogg) && runCatching { mixFor(continuousOgg).writeText(tag(mix, strength)) }.isSuccess
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Log.w(TAG, "transient render failed", e)
                false
            } finally {
                part.delete()
            }
        }

    internal fun hapticGraph(
        input: String,
        mix: TransientMix,
        strength: Float,
        output: String,
        shaping: TransientShaping = TransientShaping.current(),
    ): String {
        fun v(x: Float) = "%.3f".format(Locale.US, x.coerceIn(0f, 1f))
        fun steep(hz: Int) = List(4) { "lowpass=f=$hz" }.joinToString(",")
        if (shaping == TransientShaping.CONTINUOUS) {
            val s = com.sound.to.haptics.settings.AppSettings.state.value
            return "${input}pan=stereo|c0=${v(mix.drums)}*c0|c1=0*c1[ts_m];" +
                HapticAudioShaping.filterChain(strength, s.bassEmphasis, s.hapticDensity, "[ts_m]", output)
        }
        return "${input}pan=mono|c0=c0,highpass=f=28,${steep(150)}," +
            "acompressor=threshold=0.03:ratio=2:attack=1:release=70:knee=6:makeup=6," +
            "agate=threshold=0.003:ratio=2:range=0.3:attack=1:release=140," +
            "volume=${v(mix.drums)},volume=${HapticAudioShaping.hapticGain(strength)}," +
            "alimiter=limit=0.95:attack=3:release=60,${steep(180)}$output"
    }

    internal suspend fun runFfmpeg(cmd: String): Boolean {
        val done = CompletableDeferred<Boolean>()
        val session = com.arthenica.ffmpegkit.FFmpegKit.executeAsync(cmd) { result ->
            done.complete(com.arthenica.ffmpegkit.ReturnCode.isSuccess(result.returnCode))
        }
        return try {
            done.await()
        } catch (e: CancellationException) {
            runCatching { session.cancel() }
            withContext(NonCancellable) { withTimeoutOrNull(10_000L) { done.await() } }
            throw e
        }
    }
}
