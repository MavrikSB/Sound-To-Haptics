package com.sound.to.haptics.haptics.timeline

import android.content.Context
import android.util.Log
import com.sound.to.haptics.haptics.HapticLayout
import com.sound.to.haptics.haptics.HapticOggValidator
import com.sound.to.haptics.haptics.stems.TransientTrack
import com.sound.to.haptics.haptics.timeline.HapticTimeline.Kind
import com.sound.to.haptics.settings.AppSettings
import com.sound.to.haptics.settings.HapticsMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin

object TransientBake {
    const val VOCAL_RATE = 16000
    const val MAX_VOCAL_BYTES = 80_000_000L
    private const val TAG = "TransientBake"
    private const val VERSION = 1
    private const val VOCAL_PEAK = 0.7f
    private const val VOCAL_REF = 0.15f
    private const val TAP_FLOOR = 0.6f
    private const val KICK_MS = 90
    private const val KICK_START_HZ = 110f
    private const val KICK_END_HZ = 45f
    private const val KICK_DECAY_MS = 35f
    private const val SNARE_MS = 45
    private const val SNARE_HZ = 160f
    private const val SNARE_DECAY_MS = 14f
    private const val ATTACK_MS = 3f

    fun vocalsFor(ogg: File) = sibling(ogg, ".vocals.pcm")
    fun fileFor(ogg: File) = sibling(ogg, ".tbake.ogg")
    private fun tagFor(ogg: File) = sibling(ogg, ".tbake.tag")
    private fun sibling(ogg: File, suffix: String) = File(ogg.parentFile, ogg.nameWithoutExtension + suffix)

    private fun tag(ogg: File): String {
        val s = AppSettings.state.value
        return "$VERSION:${s.hapticStrength}:${s.hapticsMode}:${TimelineStore.fileFor(ogg).lastModified()}:${vocalsFor(ogg).lastModified()}"
    }

    fun current(ogg: File): File? =
        fileFor(ogg).takeIf { it.length() > 0 && runCatching { tagFor(ogg).readText() }.getOrNull() == tag(ogg) }

    fun canBake(ogg: File) = vocalsFor(ogg).length() > 0

    fun saveVocals(ogg: File, bytes: ByteArray) {
        val target = vocalsFor(ogg)
        val part = File(target.parentFile, target.name + ".part")
        if (runCatching { part.writeBytes(bytes) }.isSuccess && (target.delete() || !target.exists())) part.renameTo(target)
        part.delete()
    }

    fun delete(ogg: File) {
        listOf(vocalsFor(ogg), fileFor(ogg), tagFor(ogg)).forEach { it.delete() }
    }

    suspend fun bake(context: Context, ogg: File, timeline: HapticTimeline): File? = withContext(Dispatchers.Default) {
        current(ogg)?.let { return@withContext it }
        val vocals = vocalsFor(ogg)
        if (vocals.length() == 0L) return@withContext null
        val s = AppSettings.state.value
        val wanted = tag(ogg)
        val pcm = File(context.cacheDir, "tbake_${System.nanoTime()}.pcm")
        val part = sibling(ogg, ".tbake.part.ogg")
        try {
            val taps = if (s.hapticsMode == HapticsMode.VOCALS) emptyList() else timeline.events
            pcm.writeBytes(toS16(render(fromS16(vocals.readBytes()), taps, timeline.durationMs, s.hapticStrength.coerceIn(0f, 1f))))
            val graph = "[0:a]${HapticLayout.MUSIC_PAIR},aformat=sample_fmts=fltp:sample_rates=44100:channel_layouts=stereo[a];" +
                "[1:a]aresample=44100,aformat=sample_fmts=fltp:sample_rates=44100:channel_layouts=mono[h];" +
                "[a][h]${HapticLayout.JOIN}[out]"
            val ok = TransientTrack.runFfmpeg(
                "-y -i \"${ogg.absolutePath}\" -f s16le -ar $VOCAL_RATE -ac 1 -i \"${pcm.absolutePath}\" -vn -filter_complex \"$graph\" " +
                    "-map \"[out]\" -ar 44100 -c:a libvorbis -q:a 10 ${HapticLayout.CONTINUOUS_TAG_ARGS} " +
                    "-metadata title=\"Sound To Haptics\" -shortest \"${part.absolutePath}\"",
            ) && runCatching { HapticOggValidator.validate(part).valid }.getOrDefault(false)
            if (!ok) return@withContext null
            val out = fileFor(ogg)
            out.delete()
            if (part.renameTo(out) && runCatching { tagFor(ogg).writeText(wanted) }.isSuccess) out else null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Log.w(TAG, "bake failed", e)
            null
        } finally {
            pcm.delete()
            part.delete()
        }
    }

    internal fun render(voice: FloatArray, events: List<HapticTimeline.Event>, durationMs: Int, strength: Float): FloatArray {
        val n = maxOf(voice.size, (durationMs + 2000) * (VOCAL_RATE / 1000))
        val taps = FloatArray(n)
        val duck = FloatArray(n) { 1f }
        for (e in events) if (e.kind != Kind.VOCAL) addTap(taps, duck, e)
        val step = maxOf(1, voice.size / 200_000)
        val sample = FloatArray(voice.size / step) { abs(voice[it * step]) }.apply { sort() }
        val peak = sample.getOrElse((sample.size * 0.995f).toInt()) { 0f }
        val gain = VOCAL_PEAK / maxOf(peak, VOCAL_REF)
        return FloatArray(n) { i ->
            val v = if (i < voice.size) voice[i] * gain * duck[i] else 0f
            ((taps[i] + v) * strength).coerceIn(-1f, 1f)
        }
    }

    private fun addTap(taps: FloatArray, duck: FloatArray, e: HapticTimeline.Event) {
        val kick = e.kind == Kind.KICK
        val start = e.timeMs.toLong() * VOCAL_RATE / 1000
        val len = (if (kick) KICK_MS else SNARE_MS) * VOCAL_RATE / 1000
        val level = TAP_FLOOR + (1f - TAP_FLOOR) * e.strength.coerceIn(0f, 1f)
        var phase = 0f
        for (k in 0 until len) {
            val i = start + k
            if (i < 0 || i >= taps.size) continue
            val ms = k * 1000f / VOCAL_RATE
            val hz = if (kick) KICK_START_HZ + (KICK_END_HZ - KICK_START_HZ) * k / len else SNARE_HZ
            phase += 2f * PI.toFloat() * hz / VOCAL_RATE
            val env = (ms / ATTACK_MS).coerceAtMost(1f) * exp(-ms / if (kick) KICK_DECAY_MS else SNARE_DECAY_MS)
            taps[i.toInt()] += level * env * sin(phase)
            duck[i.toInt()] = minOf(duck[i.toInt()], 1f - env)
        }
    }

    private fun fromS16(bytes: ByteArray): FloatArray {
        val b = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
        return FloatArray(b.remaining()) { b.get(it) / 32768f }
    }

    private fun toS16(x: FloatArray): ByteArray {
        val out = ByteBuffer.allocate(x.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        x.forEach { out.putShort((it * 32767f).toInt().toShort()) }
        return out.array()
    }
}
