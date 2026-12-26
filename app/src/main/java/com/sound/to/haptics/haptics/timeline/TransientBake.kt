package com.sound.to.haptics.haptics.timeline

import android.content.Context
import android.media.AudioManager
import android.util.Log
import com.sound.to.haptics.haptics.HapticLayout
import com.sound.to.haptics.haptics.HapticOggValidator
import com.sound.to.haptics.haptics.MotorTrack
import com.sound.to.haptics.haptics.stems.TransientTrack
import com.sound.to.haptics.settings.AppSettings
import com.sound.to.haptics.settings.AppSettingsState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

object TransientBake {
    const val RATE = 16000
    private const val TAG = "TransientBake"
    private const val VERSION = 4
    private const val TRIES = 2
    private const val SUFFIX = ".tbake.ogg"
    private const val DEFAULT_OUTPUT_RATE = 48000
    private const val NO_CLIPPING = "alimiter=limit=0.95:attack=2:release=60:level=0:latency=1"
    private val turn = Mutex()

    private fun vocalsFor(ogg: File) = sibling(ogg, ".vocals.pcm")
    fun fileFor(ogg: File) = sibling(ogg, SUFFIX)
    private fun tagFor(ogg: File) = sibling(ogg, ".tbake.tag")
    private fun sibling(ogg: File, suffix: String) = File(ogg.parentFile, ogg.nameWithoutExtension + suffix)

    private fun tag(ogg: File, s: AppSettingsState = AppSettings.state.value) =
        "$VERSION:${MotorTrack.settingsKey(transient = true, s).joinToString(":")}:${TimelineStore.fileFor(ogg).lastModified()}"

    fun current(ogg: File): File? =
        fileFor(ogg).takeIf { it.length() > 0 && runCatching { tagFor(ogg).readText() }.getOrNull() == tag(ogg) }

    fun delete(ogg: File) {
        listOf(vocalsFor(ogg), fileFor(ogg), tagFor(ogg), MotorTrack.fileFor(ogg)).forEach { it.delete() }
    }

    fun isBake(file: File): Boolean = file.name.endsWith(SUFFIX)

    fun outputRate(context: Context): Int =
        context.getSystemService(AudioManager::class.java)?.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)
            ?.toIntOrNull()?.takeIf { it == 44100 || it == DEFAULT_OUTPUT_RATE } ?: DEFAULT_OUTPUT_RATE

    suspend fun bake(context: Context, ogg: File): File? = turn.withLock {
        repeat(TRIES) { if (current(ogg) == null) make(context, ogg) }
        current(ogg)
    }

    private suspend fun make(context: Context, ogg: File) = withContext(Dispatchers.Default) {
        val s = AppSettings.state.value
        val wanted = tag(ogg, s)
        val pcm = File(context.cacheDir, "tbake_${System.nanoTime()}.pcm")
        val part = sibling(ogg, ".tbake.part.ogg")
        try {
            val wave = NativeTransient.render(
                TimelineStore.fileFor(ogg).readBytes(),
                s.hapticsMode.ordinal,
                s.hapticStrength,
                s.beatsLevel,
                s.vocalsLevel,
                s.transientMotorHz,
                s.motorQ,
                RATE,
            ) ?: return@withContext
            pcm.writeBytes(wave)
            if (!join(context, ogg, pcm, part)) return@withContext
            vocalsFor(ogg).delete()
            tagFor(ogg).delete()
            fileFor(ogg).delete()
            if (part.renameTo(fileFor(ogg))) tagFor(ogg).writeText(wanted)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Log.w(TAG, "bake failed", e)
        } finally {
            pcm.delete()
            part.delete()
        }
    }

    internal suspend fun join(context: Context, music: File, haptics: File, out: File): Boolean {
        val rate = outputRate(context)
        val even = "aresample=$rate:resampler=soxr:precision=28,aformat=sample_fmts=fltp:sample_rates=$rate"
        val graph = "[0:a]${HapticLayout.MUSIC_PAIR},$even:channel_layouts=stereo,$NO_CLIPPING[a];" +
            "[1:a]$even:channel_layouts=mono[h];" +
            "[a][h]${HapticLayout.JOIN}[out]"
        return TransientTrack.runFfmpeg(
            "-y -i \"${music.absolutePath}\" -f s16le -ar $RATE -ac 1 -i \"${haptics.absolutePath}\" -vn -filter_complex \"$graph\" " +
                "-map \"[out]\" -ar $rate -c:a libvorbis -q:a 10 ${HapticLayout.CONTINUOUS_TAG_ARGS} " +
                "-metadata title=\"Sound To Haptics\" -shortest \"${out.absolutePath}\"",
        ) && runCatching { HapticOggValidator.validate(out).valid }.getOrDefault(false)
    }
}
