package com.sound.to.haptics.haptics.automix

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.sqrt

class StereoPcm(val left: FloatArray, val right: FloatArray, val sampleRate: Double)

fun interface PcmSource {
    fun decode(startSeconds: Double, endSeconds: Double, mono: Boolean): Pair<StereoPcm, Double>?
}

class AutomixPipeline(
    private val tracker: BeatTracker,
    private val vocals: VocalTracker,
    private val stopped: () -> Boolean = { false },
) {
    private class Region(
        val grid: BeatTracker.Grid?,
        val vocalMask: DoubleArray?,
        val seconds: Double,
        val start: Double = 0.0,
        val vocalWindow: CurveWindow? = null,
        val levelWindow: CurveWindow? = null,
    )

    private class Beats(val beats: List<Double>, val downbeats: List<Double>, val confidence: Double)

    fun analyze(trackId: String, durationSeconds: Double, source: PcmSource): TrackAnalysis? {
        if (durationSeconds <= 0) return empty(trackId, 0.0)
        val features = structure(durationSeconds, source) ?: return null
        if (stopped()) return null
        val span = modelWindowSeconds()
        val headEnd = minOf(durationSeconds, HEAD_MODEL_WINDOWS * span - (HEAD_MODEL_WINDOWS - 1) * WINDOW_OVERLAP_SECONDS)
        val tailStart = max(0.0, durationSeconds - (TAIL_MODEL_WINDOWS * span - (TAIL_MODEL_WINDOWS - 1) * WINDOW_OVERLAP_SECONDS))
        val regions = ArrayList<Region>()
        for ((from, to) in modelWindows(headEnd, tailStart, durationSeconds, span)) {
            if (stopped()) return null
            region(source, from, to, features)?.let(regions::add)
        }
        if (stopped()) return null
        val beats = seamBeats(regions)
        val headSide = beatSide(beats, 0.0, headEnd)
        val tailSide = beatSide(beats, tailStart, durationSeconds)
        val headGrid = headSide?.toGrid()
        val tailGrid = tailSide?.toGrid()
        val leading = tailGrid ?: headGrid
        AnalysisLog.warn(
            "Analysed $trackId: bpm=${leading?.bpm ?: features.bpm} conf=${leading?.beatConfidence ?: features.beatConfidence} " +
                "key=${features.key} grid=${if (leading != null) "model" else "dsp"} windows=${regions.size}",
        )
        return TrackAnalysis(
            status = TrackAnalysis.STATUS_READY,
            trackId = trackId,
            duration = durationSeconds,
            contentEndTime = features.contentEndTime.takeIf { it > 0 } ?: durationSeconds,
            bpm = leading?.bpm ?: features.bpm,
            beatInterval = leading?.beatInterval ?: features.beatInterval,
            beatConfidence = leading?.beatConfidence ?: features.beatConfidence,
            downbeats = (headGrid?.downbeats.orEmpty() + tailGrid?.downbeats.orEmpty()).ifEmpty { features.downbeats }.sorted(),
            firstBeat = headGrid?.firstBeat ?: features.firstBeat,
            phraseBoundaries = features.phraseBoundaries,
            key = features.key,
            keyConfidence = features.keyConfidence,
            audibleStartTime = features.audibleStartTime,
            pickupTime = features.pickupTime,
            introEndTime = features.introEndTime,
            outroStartTime = features.outroStartTime,
            mixInTime = features.mixInTime,
            mixOutTime = features.mixOutTime,
            mixInCandidates = features.mixInCandidates,
            mixOutCandidates = features.mixOutCandidates,
            energyCurve = features.energyCurve,
            lowEnergyCurve = features.lowEnergyCurve,
            vocalActivityMask = mergeMasks(features.energyCurve.size, regions.mapNotNull { it.vocalMask })
                ?: features.vocalActivityMask.map(::heuristicVocalOnModelScale),
            vocalProbability = features.vocalProbability,
            headBeats = headSide,
            tailBeats = tailSide,
            vocalWindows = regions.mapNotNull { it.vocalWindow },
            levelWindows = regions.mapNotNull { it.levelWindow },
        )
    }

    private fun structure(duration: Double, source: PcmSource): TrackFeatures.Features? {
        val (pcm, _) = source.decode(0.0, duration, mono = true) ?: return null
        val decodedSeconds = if (pcm.sampleRate > 0) pcm.left.size / pcm.sampleRate else 0.0
        if (decodedSeconds < duration * MIN_DECODED_FRACTION) {
            AnalysisLog.warn("Analysis refused: decoded ${decodedSeconds}s of a ${duration}s file")
            return null
        }
        val samples = if (abs(pcm.sampleRate - TrackFeatures.sampleRate) > 1.0) {
            TrackFeatures.resample(pcm.left, pcm.sampleRate, TrackFeatures.sampleRate) ?: return null
        } else {
            pcm.left
        }
        return TrackFeatures.analyze(samples, duration)
    }

    private fun modelWindowSeconds(): Double =
        (VocalTracker.FIXED_FRAMES - 2) * VocalSpectrogram.hop / VocalSpectrogram.sampleRate

    private fun region(source: PcmSource, startSeconds: Double, endSeconds: Double, features: TrackFeatures.Features): Region? {
        val (stereo, actualStart) = source.decode(startSeconds, endSeconds, mono = false) ?: return null
        if (stereo.left.size < stereo.sampleRate) return null
        val seconds = stereo.left.size / stereo.sampleRate
        val mono = FloatArray(stereo.left.size) { index -> (stereo.left[index] + stereo.right[index]) * 0.5f }
        val forModel = if (abs(stereo.sampleRate - MelSpectrogram.sampleRate) > 1.0) {
            MelSpectrogram.resample(mono, stereo.sampleRate, MelSpectrogram.sampleRate)
        } else {
            mono
        }
        val vocalValues = vocalValues(stereo)
        return Region(
            grid = forModel?.let { tracker.track(it, offsetSeconds = actualStart) },
            vocalMask = vocalValues?.let { vocalMask(it, features, actualStart) },
            seconds = seconds,
            start = actualStart,
            vocalWindow = vocalValues?.let { CurveWindow(actualStart, VocalSpectrogram.frameRate, it) },
            levelWindow = levelCurve(stereo, actualStart),
        )
    }

    private fun vocalValues(stereo: StereoPcm): FloatArray? {
        val maxSeconds = (VocalTracker.FIXED_FRAMES - 2) * VocalSpectrogram.hop / VocalSpectrogram.sampleRate
        val maxSamples = (maxSeconds * stereo.sampleRate).toInt().coerceAtMost(stereo.left.size)
        if (maxSamples <= 0) return null
        val left = if (maxSamples < stereo.left.size) stereo.left.copyOf(maxSamples) else stereo.left
        val right = if (maxSamples < stereo.right.size) stereo.right.copyOf(maxSamples) else stereo.right
        return vocals.track(left, right, stereo.sampleRate)
    }

    companion object {
        const val NEUTRAL_VOCAL = 0.2
        const val HEAD_MODEL_WINDOWS = 2
        const val TAIL_MODEL_WINDOWS = 3
        const val WINDOW_OVERLAP_SECONDS = 1.0
        const val MIN_DECODED_FRACTION = 0.95

        fun empty(trackId: String, durationSeconds: Double) = TrackAnalysis(
            status = TrackAnalysis.STATUS_READY,
            trackId = trackId,
            duration = durationSeconds,
        )

        fun modelWindows(headEnd: Double, tailStart: Double, duration: Double, span: Double): List<Pair<Double, Double>> {
            val spans = if (tailStart <= headEnd) listOf(0.0 to duration) else listOf(0.0 to headEnd, tailStart to duration)
            val windows = ArrayList<Pair<Double, Double>>()
            for ((from, to) in spans) {
                val length = to - from
                if (length < 1.0) continue
                if (length <= span) {
                    windows += from to to
                    continue
                }
                val count = ceil((length - WINDOW_OVERLAP_SECONDS) / (span - WINDOW_OVERLAP_SECONDS) - 1e-6).toInt()
                val stride = (length - span) / (count - 1)
                for (index in 0 until count) {
                    val start = from + index * stride
                    windows += start to minOf(to, start + span)
                }
            }
            return windows
        }

        private fun seamBeats(regions: List<Region>): Beats {
            val graded = regions.filter { it.grid != null }.sortedBy { it.start }
            if (graded.isEmpty()) return Beats(emptyList(), emptyList(), 0.0)
            val beats = ArrayList<Double>()
            val downbeats = ArrayList<Double>()
            var weighted = 0.0
            var count = 0
            for ((index, region) in graded.withIndex()) {
                val grid = region.grid!!
                val previous = graded.getOrNull(index - 1)
                val next = graded.getOrNull(index + 1)
                val from = previous?.let { (it.start + it.seconds + region.start) / 2 }
                    ?.takeIf { it > region.start } ?: Double.NEGATIVE_INFINITY
                val until = next?.let { (region.start + region.seconds + it.start) / 2 }
                    ?.takeIf { it < region.start + region.seconds } ?: Double.POSITIVE_INFINITY
                val kept = grid.beats.filter { it >= from && it < until }
                beats += kept
                downbeats += grid.downbeats.filter { it >= from && it < until }
                weighted += grid.beatConfidence * kept.size
                count += kept.size
            }
            return Beats(beats.sorted(), downbeats.sorted(), if (count > 0) weighted / count else 0.0)
        }

        private fun beatSide(all: Beats, from: Double, to: Double): BeatSide? {
            val beats = all.beats.filter { it >= from && it <= to }
            val bpm = BeatTracker.tempoFromBeats(beats)
            if (bpm <= 0) return null
            return BeatSide(beats, all.downbeats.filter { it >= from && it <= to }, bpm, all.confidence)
        }

        private fun BeatSide.toGrid() = BeatTracker.Grid(
            beats = beats,
            downbeats = downbeats,
            bpm = bpm,
            beatInterval = 60 / bpm,
            firstBeat = beats.first(),
            beatConfidence = confidence,
        )

        private fun levelCurve(stereo: StereoPcm, actualStart: Double): CurveWindow? {
            val frame = (stereo.sampleRate / LEVEL_FRAME_RATE).toInt()
            if (frame <= 0) return null
            val count = stereo.left.size / frame
            if (count <= 0) return null
            val values = FloatArray(count)
            for (index in 0 until count) {
                var sum = 0.0
                var n = 0
                var sample = index * frame
                val end = sample + frame
                while (sample < end) {
                    val mixed = (stereo.left[sample] + stereo.right[sample]) * 0.5f
                    sum += mixed * mixed
                    n++
                    sample += 4
                }
                values[index] = levelFromRms(sqrt(sum / n)).toFloat()
            }
            return CurveWindow(actualStart, LEVEL_FRAME_RATE, values)
        }

        private fun vocalMask(values: FloatArray, features: TrackFeatures.Features, actualStart: Double): DoubleArray? {
            val curve = features.energyCurve
            if (curve.isEmpty()) return null
            val mask = DoubleArray(curve.size) { NEUTRAL_VOCAL }
            for (index in curve.indices) {
                val frame = ((curve[index].time - actualStart) * VocalSpectrogram.frameRate).toInt()
                if (frame in values.indices) mask[index] = values[frame].toDouble()
            }
            return mask
        }

        private fun mergeMasks(size: Int, masks: List<DoubleArray>): List<Double>? {
            if (size <= 0 || masks.isEmpty()) return null
            val merged = DoubleArray(size) { NEUTRAL_VOCAL }
            for (source in masks) {
                for (index in merged.indices) {
                    if (index < source.size && source[index] != NEUTRAL_VOCAL) merged[index] = source[index]
                }
            }
            return merged.toList()
        }
    }
}
