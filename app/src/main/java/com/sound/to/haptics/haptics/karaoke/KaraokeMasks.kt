package com.sound.to.haptics.haptics.karaoke

import android.util.Log
import com.sound.to.haptics.haptics.automix.AutomixModels
import com.sound.to.haptics.haptics.automix.VocalTracker
import com.sound.to.haptics.haptics.karaoke.TrackMasks.Result
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToLong

class KaraokeMasks {
    data class Item(val id: String, val pcm: File, val durationSeconds: Double)

    private val separator = StemSeparator(
        modelPath = { AutomixModels.path(AutomixModels.STEMS) },
        threads = { KaraokeDevice.stemThreads },
    )
    private val vocals = VocalTracker(
        modelPath = { AutomixModels.path(AutomixModels.VOCALS) },
        inferenceThreads = { 2 },
    )
    @OptIn(ExperimentalCoroutinesApi::class)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))
    private var order: Pair<String, TrackMasks>? = null
    private var reader: Pair<File, KaraokePcm.Reader>? = null
    private var job: Job? = null

    @Volatile var awaitingModel = false
        private set

    @Synchronized
    fun follow(current: Item, startSeconds: Double): TrackMasks {
        val masks = order?.takeIf { it.first == current.id }?.second ?: TrackMasks { index, urgent, held -> window(current, index, urgent, held) }
        masks.playheadAt(startSeconds)
        order = current.id to masks
        if (job?.isActive != true) job = scope.launch {
            while (isActive) {
                val track = synchronized(this@KaraokeMasks) { order?.second } ?: break
                if (!track.step()) delay(IDLE_MS)
            }
        }
        return masks
    }

    @Synchronized
    fun stop() {
        job?.cancel()
        job = null
        order = null
        scope.launch {
            separator.close()
            vocals.release()
            reader?.second?.close()
            reader = null
        }
    }

    private fun readerFor(pcm: File): KaraokePcm.Reader {
        reader?.takeIf { it.first == pcm }?.let { return it.second }
        reader?.second?.close()
        return KaraokePcm.Reader(pcm).also { reader = pcm to it }
    }

    private fun window(item: Item, index: Int, urgent: Boolean, held: Boolean): Result {
        val startSample = (index * TrackMasks.STEP_SECONDS * KaraokePcm.RATE).roundToLong()
        val pcm = runCatching { readerFor(item.pcm) }.getOrElse { return Result.Failed }
        if (startSample >= pcm.frames) return if (index > 0) Result.PastEnd else Result.Failed
        val stemsEngine = KaraokeDevice.engine.value == KaraokeDevice.Engine.Stems
        if (!stemsEngine) separator.close()
        val model = if (stemsEngine) AutomixModels.STEMS else AutomixModels.VOCALS
        val rough = stemsEngine && !held && AutomixModels.isPresent(AutomixModels.VOCALS) && (urgent || !AutomixModels.isPresent(model))
        if (!AutomixModels.isPresent(model)) {
            AutomixModels.downloadKaraoke()
            if (!rough) {
                awaitingModel = !held
                return Result.NotYet
            }
        }
        awaitingModel = false
        val began = System.currentTimeMillis()
        val left = FloatArray(StemSeparator.SEGMENT_SAMPLES)
        val right = FloatArray(StemSeparator.SEGMENT_SAMPLES)
        val samples = pcm.planar(startSample, StemSeparator.SEGMENT_SAMPLES, left, right)
        if (samples == 0) return if (index > 0) Result.PastEnd else Result.Failed
        val start = startSample / StemSeparator.RATE
        if (rough || !stemsEngine) {
            val mask = vocals.mask(left.copyOf(samples), right.copyOf(samples), StemSeparator.RATE)
            if (mask != null) {
                Log.i(TAG, "vocals window $index in ${System.currentTimeMillis() - began} ms")
                return Result.Ready(TrackMasks.Window(start, vocalStems(mask, (samples - 1) / StemSeparator.HOP + 1), rough))
            }
            if (!stemsEngine) {
                Log.w(TAG, "No vocal mask for ${item.id} window $index")
                return Result.Failed
            }
            if (!AutomixModels.isPresent(model)) return Result.NotYet
        }
        val prepared = System.currentTimeMillis() - began
        val result = separator.separate(left.copyOf(samples), right.copyOf(samples))
            ?: return Result.Failed.also { Log.w(TAG, "No stems for ${item.id} window $index") }
        Log.i(TAG, "stems window $index in ${prepared + result.millis} ms")
        if (samples >= StemSeparator.SEGMENT_SAMPLES * 0.9 &&
            KaraokeDevice.record(TrackMasks.STEP_SECONDS, prepared + result.millis, result.threads) ==
            KaraokeDevice.Verdict.TooSlow
        ) {
            separator.close()
            AutomixModels.deleteStems()
        }
        return Result.Ready(TrackMasks.Window(start, result.stems))
    }

    companion object {
        private const val TAG = "KaraokeMasks"
        private const val IDLE_MS = 250L
    }
}
