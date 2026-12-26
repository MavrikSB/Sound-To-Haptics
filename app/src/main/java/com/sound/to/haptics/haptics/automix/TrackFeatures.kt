package com.sound.to.haptics.haptics.automix

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.ln1p
import kotlin.math.log10
import kotlin.math.log2
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

object TrackFeatures {
    const val sampleRate = 11_025.0

    fun resample(samples: FloatArray, inputRate: Double, outputRate: Double = sampleRate): FloatArray? {
        if (samples.isEmpty() || inputRate <= 0 || outputRate <= 0) return null
        return Resampler.resample(samples, inputRate, outputRate).takeIf { it.isNotEmpty() }
    }

    data class Features(
        val duration: Double,
        val bpm: Double,
        val beatInterval: Double,
        val firstBeat: Double,
        val beatConfidence: Double,
        val key: String,
        val keyConfidence: Double,
        val audibleStartTime: Double,
        val pickupTime: Double,
        val introEndTime: Double,
        val outroStartTime: Double,
        val contentEndTime: Double,
        val mixInTime: Double,
        val mixOutTime: Double,
        val vocalProbability: Double,
        val downbeats: List<Double>,
        val phraseBoundaries: List<Double>,
        val vocalActivityMask: List<Double>,
        val energyCurve: List<EnergySample>,
        val lowEnergyCurve: List<EnergySample>,
        val mixInCandidates: List<MixCandidate>,
        val mixOutCandidates: List<MixCandidate>,
    )

    fun analyze(samples: FloatArray, durationSeconds: Double): Features? {
        if (samples.isEmpty()) return null
        return runCatching { analyzeAudio(samples, sampleRate, durationSeconds) }.getOrNull()
    }

    private class Envelope {
        val windowSeconds = 0.25
        var noiseFloor = 0.0
        var reference = 0.0
        var threshold = 0.0
        var audibleStart = 0.0
        var pickupConfidence = 0.0
        var contentEnd = 0.0
        val levels = ArrayList<Double>()
    }

    private class Result {
        var duration = 0.0
        var bpm = 0.0
        var beatInterval = 0.0
        var firstBeat = 0.0
        var beatConfidence = 0.0
        var beats: List<Double> = emptyList()
        var downbeats: List<Double> = emptyList()
        val phraseBoundaries = ArrayList<Double>()
        var key = ""
        var keyConfidence = 0.0
        var chroma = DoubleArray(12)
        var audibleStartTime = 0.0
        var pickupTime = 0.0
        var pickupConfidence = 0.0
        var mixInTime = 0.0
        var mixInConfidence = 0.0
        var introEndTime = 0.0
        var outroStartTime = 0.0
        var contentEndTime = 0.0
        var mixOutTime = 0.0
        val energyCurve = ArrayList<EnergySample>()
        val lowEnergyCurve = ArrayList<EnergySample>()
        val vocalActivityMask = ArrayList<Double>()
        var mixInCandidates: List<MixCandidate> = emptyList()
        var mixOutCandidates: List<MixCandidate> = emptyList()
        var vocalProbability = 0.0
    }

    private fun clampValue(value: Double, minimum: Double, maximum: Double) = max(minimum, min(maximum, value))

    private fun toDb(value: Double) = if (value > 1e-9) 20.0 * log10(value) else -70.0

    private fun percentile(values: List<Double>, ratio: Double): Double {
        if (values.isEmpty()) return 0.0
        val index = (clampValue(ratio, 0.0, 1.0) * (values.size - 1)).toInt()
        return values.sorted()[index]
    }

    private fun average(values: List<Double>, startIndex: Int, endIndex: Int): Double {
        val start = min(startIndex, values.size)
        val end = min(max(start, endIndex), values.size)
        if (start == end) return 0.0
        var sum = 0.0
        for (index in start until end) sum += values[index]
        return sum / (end - start)
    }

    private fun hasMaterialRecovery(levels: List<Double>, start: Int, sustain: Int, reference: Double, quietLevel: Double): Boolean {
        if (reference <= 0 || quietLevel >= reference * 0.38) return false
        val threshold = max(reference * 0.72, quietLevel * 1.8)
        var index = start
        while (index + sustain <= levels.size) {
            if (average(levels, index, index + sustain) >= threshold) return true
            index++
        }
        return false
    }

    private fun hasQuietThenRecovery(levels: List<Double>, start: Int, sustain: Int, reference: Double): Boolean {
        if (reference <= 0) return false
        var foundQuiet = false
        var index = start
        while (index + sustain <= levels.size) {
            val value = average(levels, index, index + sustain)
            if (value < reference * 0.38) foundQuiet = true
            else if (foundQuiet && value >= reference * 0.72) return true
            index++
        }
        return false
    }

    private fun rmsLevels(samples: FloatArray, windowSize: Int): ArrayList<Double> {
        val levels = ArrayList<Double>()
        var start = 0
        while (start < samples.size) {
            val end = min(samples.size, start + windowSize)
            var sum = 0.0
            for (index in start until end) sum += samples[index] * samples[index]
            levels += sqrt(sum / max(1, end - start))
            start += windowSize
        }
        return levels
    }

    private fun analyzeEnvelope(samples: FloatArray, rate: Double, duration: Double): Envelope {
        val result = Envelope()
        val windowSize = max(1, (rate * result.windowSeconds).toInt())
        result.levels += rmsLevels(samples, windowSize)
        if (result.levels.isEmpty()) return result
        result.noiseFloor = percentile(result.levels, 0.05)
        result.reference = percentile(result.levels, 0.85)
        result.threshold = maxOf(0.0025, min(result.noiseFloor * 2.6, result.reference * 0.28), result.reference * 0.1)
        val levels = result.levels
        val sustain = max(4, (1.5 / result.windowSeconds).roundToInt())
        var index = 0
        while (index + sustain <= levels.size) {
            var active = 0
            var peak = 0.0
            for (cursor in index until index + sustain) {
                if (levels[cursor] >= result.threshold) active++
                peak = max(peak, levels[cursor])
            }
            if (active < sustain * 2 / 3 || peak < result.threshold * 1.45) {
                index++
                continue
            }
            result.audibleStart = max(0.0, index * result.windowSeconds - 0.1)
            val local = average(levels, index, index + sustain)
            result.pickupConfidence = clampValue(
                (local - result.noiseFloor) / max(1e-6, result.reference - result.noiseFloor), 0.0, 1.0,
            )
            break
        }
        result.contentEnd = duration
        val silenceThreshold = max(0.0015, min(result.threshold * 0.25, result.reference * 0.04))
        var quietStart = levels.size
        while (quietStart > 0 && levels[quietStart - 1] < silenceThreshold) quietStart--
        val trailingSilence = duration - quietStart * result.windowSeconds
        if (trailingSilence >= 0.35) {
            result.contentEnd = max(0.0, quietStart * result.windowSeconds)
        } else {
            var end = levels.size
            while (end > sustain) {
                val start = end - sustain
                var active = 0
                for (cursor in start until end) if (levels[cursor] >= result.threshold) active++
                if (active >= sustain / 2 && average(levels, start, end) >= result.threshold * 0.85) {
                    result.contentEnd = min(duration, end * result.windowSeconds)
                    break
                }
                end--
            }
        }
        return result
    }

    private fun findMixOutTime(samples: FloatArray, rate: Double, duration: Double, envelope: Envelope): Double {
        val windowSeconds = 0.05
        val windowSize = max(1, (rate * windowSeconds).toInt())
        val levels = rmsLevels(samples, windowSize)
        if (levels.isEmpty()) return envelope.contentEnd
        val silenceThreshold = max(0.0015, min(envelope.threshold * 0.25, envelope.reference * 0.04))
        val searchStart = min(levels.size.toLong(), (duration * 0.55 / windowSeconds).toLong()).toInt()
        val contextWindows = (2.0 / windowSeconds).toInt()
        val recoveryWindows = max(1, (3.0 / windowSeconds).roundToInt())
        var bestIndex = 0
        var bestDuration = 0.0
        var index = searchStart
        while (index < levels.size) {
            if (levels[index] >= silenceThreshold) {
                index++
                continue
            }
            var end = index + 1
            while (end < levels.size && levels[end] < silenceThreshold) end++
            val silenceDuration = (end - index) * windowSeconds
            val silenceEnd = end * windowSeconds
            if (silenceDuration >= 0.3 && silenceEnd <= duration - 4.0) {
                val beforeStart = if (index > contextWindows) index - contextWindows else 0
                val afterEnd = min(levels.size, end + contextWindows)
                var beforePeak = 0.0
                for (cursor in beforeStart until index) beforePeak = max(beforePeak, levels[cursor])
                var afterPeak = 0.0
                for (cursor in end until afterEnd) afterPeak = max(afterPeak, levels[cursor])
                val quietLevel = average(levels, index, end)
                val earlyGap = index * windowSeconds < envelope.contentEnd * 0.8
                if (beforePeak >= silenceThreshold * 2 &&
                    afterPeak >= silenceThreshold * 2 &&
                    (!earlyGap || !hasMaterialRecovery(levels, end, recoveryWindows, envelope.reference, quietLevel)) &&
                    silenceDuration > bestDuration
                ) {
                    bestIndex = index
                    bestDuration = silenceDuration
                }
            }
            index = end
        }
        if (bestIndex == 0) return envelope.contentEnd
        val cliffThreshold = max(silenceThreshold * 2, envelope.reference * 0.65)
        val maximumBacktrack = (4.0 / windowSeconds).toInt()
        var cliffStart = bestIndex
        while (cliffStart > searchStart && bestIndex - cliffStart < maximumBacktrack && levels[cliffStart - 1] < cliffThreshold) {
            cliffStart--
        }
        return cliffStart * windowSeconds
    }

    private fun nearestDownbeat(downbeats: List<Double>, target: Double, fallback: Double): Double {
        if (downbeats.isEmpty()) return fallback
        val found = lowerBound(downbeats, target)
        if (found == 0) return downbeats[0]
        if (found == downbeats.size) return downbeats.last()
        return if (target - downbeats[found - 1] <= downbeats[found] - target) downbeats[found - 1] else downbeats[found]
    }

    private fun downbeatAtOrBefore(downbeats: List<Double>, target: Double, fallback: Double): Double {
        if (downbeats.isEmpty()) return fallback
        val found = upperBound(downbeats, target)
        return if (found == 0) downbeats[0] else downbeats[found - 1]
    }

    private fun lowerBound(values: List<Double>, target: Double): Int {
        var low = 0
        var high = values.size
        while (low < high) {
            val mid = (low + high) ushr 1
            if (values[mid] < target) low = mid + 1 else high = mid
        }
        return low
    }

    private fun upperBound(values: List<Double>, target: Double): Int {
        var low = 0
        var high = values.size
        while (low < high) {
            val mid = (low + high) ushr 1
            if (values[mid] <= target) low = mid + 1 else high = mid
        }
        return low
    }

    private fun vocalProbabilityFrom(low: Double, vocal: Double, high: Double, flatness: Double): Double {
        val total = low + vocal + high
        val midRatio = vocal / max(1e-12, total)
        val lowRatio = low / max(1e-12, total)
        val score = -2.4 + 5.2 * midRatio - 0.8 * lowRatio + 0.6 * flatness
        return clampValue(1.0 / (1.0 + exp(-score)), 0.0, 1.0)
    }

    private val MAJOR = doubleArrayOf(6.35, 2.23, 3.48, 2.33, 4.38, 4.09, 2.52, 5.19, 2.39, 3.66, 2.29, 2.88)
    private val MINOR = doubleArrayOf(6.33, 2.68, 3.52, 5.38, 2.60, 3.53, 2.54, 4.75, 3.98, 2.69, 3.34, 3.17)
    private val NAMES = arrayOf("C", "C♯", "D", "E♭", "E", "F", "F♯", "G", "A♭", "A", "B♭", "B")

    private fun analyzeKeyAndTimbre(
        samples: FloatArray,
        rate: Double,
        startTime: Double,
        endTime: Double,
        result: Result,
        lowFrames: MutableList<EnergySample>,
        vocalFrames: MutableList<EnergySample>,
    ) {
        val frameSize = 4096
        val hopSize = max(frameSize, (rate * 0.65).toInt())
        val firstSample = min(samples.size.toLong(), (startTime * rate).toLong()).toInt()
        val finalSample = min(samples.size.toLong(), (endTime * rate).toLong()).toInt()
        val chroma = DoubleArray(12)
        val re = DoubleArray(frameSize)
        val im = DoubleArray(frameSize)
        val window = symmetricHann(frameSize)
        val fft = Fft.of(frameSize)
        var chromaWeight = 0.0
        var lowEnergy = 0.0
        var vocalEnergy = 0.0
        var highEnergy = 0.0
        var flatnessTotal = 0.0
        var acceptedFrames = 0
        val topHz = min(5000.0, rate * 0.48)
        var start = firstSample
        while (start + frameSize <= finalSample) {
            var squareSum = 0.0
            for (index in 0 until frameSize) {
                val value = samples[start + index].toDouble()
                squareSum += value * value
                re[index] = value * window[index]
                im[index] = 0.0
            }
            val rms = sqrt(squareSum / frameSize)
            if (rms < 0.0025) {
                start += hopSize
                continue
            }
            fft.transform(re, im)
            var frameChroma = 0.0
            var logSum = 0.0
            var arithmeticSum = 0.0
            var flatnessBins = 0
            var frameLow = 0.0
            var frameVocal = 0.0
            var frameHigh = 0.0
            for (bin in 1 until frameSize / 2) {
                val frequency = bin * rate / frameSize
                if (frequency < 45 || frequency > topHz) continue
                val power = re[bin] * re[bin] + im[bin] * im[bin]
                val perceptual = ln1p(power)
                if (frequency < 250) {
                    frameLow += perceptual
                } else if (frequency <= 4000) {
                    frameVocal += perceptual
                    logSum += ln(max(1e-12, power))
                    arithmeticSum += power
                    flatnessBins++
                } else {
                    frameHigh += perceptual
                }
                if (frequency > 5000) continue
                val midi = Math.round(69.0 + 12.0 * log2(frequency / 440.0)).toInt()
                val pitchClass = (midi % 12 + 12) % 12
                val weight = ln1p(power)
                chroma[pitchClass] += weight * rms
                frameChroma += weight
            }
            val frameFlatness = if (flatnessBins > 0 && arithmeticSum > 0) {
                exp(logSum / flatnessBins) / (arithmeticSum / flatnessBins)
            } else {
                0.0
            }
            flatnessTotal += frameFlatness
            lowEnergy += frameLow
            vocalEnergy += frameVocal
            highEnergy += frameHigh
            val time = (start + frameSize / 2.0) / rate
            lowFrames += EnergySample(time, frameLow)
            vocalFrames += EnergySample(time, vocalProbabilityFrom(frameLow, frameVocal, frameHigh, frameFlatness))
            chromaWeight += max(1e-9, frameChroma * rms)
            acceptedFrames++
            start += hopSize
        }
        val chromaSum = chroma.sum()
        if (chromaSum > 0) for (index in chroma.indices) chroma[index] /= chromaSum
        result.chroma = chroma
        val candidates = ArrayList<Pair<Double, String>>()
        for (root in 0 until 12) {
            var majorScore = 0.0
            var minorScore = 0.0
            for (pitch in 0 until 12) {
                majorScore += chroma[pitch] * MAJOR[(pitch + 12 - root) % 12]
                minorScore += chroma[pitch] * MINOR[(pitch + 12 - root) % 12]
            }
            candidates += majorScore to "${NAMES[root]} major"
            candidates += minorScore to "${NAMES[root]} minor"
        }
        candidates.sortWith(compareByDescending<Pair<Double, String>> { it.first }.thenByDescending { it.second })
        if (chromaWeight > 0 && candidates.isNotEmpty()) {
            result.key = candidates[0].second
            result.keyConfidence = clampValue(
                (candidates[0].first - candidates[1].first) / max(0.01, candidates[0].first) * 4.0, 0.0, 1.0,
            )
        }
        result.vocalProbability = vocalProbabilityFrom(lowEnergy, vocalEnergy, highEnergy, flatnessTotal / max(1, acceptedFrames))
    }

    private fun buildStructure(envelope: Envelope, result: Result) {
        val levels = envelope.levels
        val windowSeconds = envelope.windowSeconds
        val phraseSeconds = if (result.beatInterval > 0) result.beatInterval * 32.0 else 16.0
        val phraseStart = if (result.downbeats.isNotEmpty()) result.downbeats[0] else envelope.audibleStart
        val firstWindow = (envelope.audibleStart / windowSeconds).toInt()
        val fourSeconds = max(1, (4.0 / windowSeconds).toInt())
        val quietWindows = max(1, (3.0 / windowSeconds).roundToInt())
        val recoveryWindows = max(1, (3.0 / windowSeconds).roundToInt())
        var strongWindow = firstWindow
        run {
            var index = firstWindow
            while (index + fourSeconds <= levels.size) {
                if (average(levels, index, index + fourSeconds) >= envelope.reference * 0.62) {
                    strongWindow = index
                    break
                }
                index++
            }
        }
        val rawIntro = max(phraseStart + phraseSeconds, strongWindow * windowSeconds)
        result.introEndTime = clampValue(
            nearestDownbeat(result.downbeats, rawIntro, rawIntro),
            envelope.audibleStart,
            min(envelope.contentEnd, 48.0),
        )
        var rawOutro = max(result.introEndTime, envelope.contentEnd - phraseSeconds)
        val searchStart = (max(result.introEndTime, envelope.contentEnd * 0.6) / windowSeconds).toInt()
        run {
            var index = searchStart
            while (index + fourSeconds < levels.size) {
                val sectionAverage = average(levels, index, index + fourSeconds)
                val tailAverage = average(levels, index, levels.size)
                if (sectionAverage >= envelope.reference * 0.68 || tailAverage >= envelope.reference * 0.72) {
                    index++
                    continue
                }
                if (!hasQuietThenRecovery(levels, index, max(quietWindows, recoveryWindows), envelope.reference)) {
                    rawOutro = index * windowSeconds
                    break
                }
                index++
            }
        }
        result.outroStartTime = clampValue(
            nearestDownbeat(result.downbeats, rawOutro, rawOutro),
            result.introEndTime,
            envelope.contentEnd,
        )
        val boundaries = result.phraseBoundaries
        boundaries += phraseStart
        var time = phraseStart + phraseSeconds
        while (time < envelope.contentEnd) {
            boundaries += time
            time += phraseSeconds
        }
        boundaries += result.introEndTime
        boundaries += result.outroStartTime
        if (boundaries.isEmpty() || boundaries.last() < envelope.contentEnd - 0.05) boundaries += envelope.contentEnd
        boundaries.sort()
        val unique = ArrayList<Double>()
        for (value in boundaries) if (unique.isEmpty() || abs(unique.last() - value) >= 0.05) unique += value
        boundaries.clear()
        boundaries += unique
        val eightBarTarget = if (result.beatInterval > 0) phraseStart + result.beatInterval * 32.0 else result.introEndTime
        val latestCue = max(envelope.audibleStart, min(36.0, envelope.contentEnd * 0.28))
        val boundedTarget = min(latestCue, eightBarTarget)
        result.mixInTime = clampValue(
            downbeatAtOrBefore(result.downbeats, boundedTarget, boundedTarget),
            envelope.audibleStart,
            latestCue,
        )
        val cueWindow = (result.mixInTime / windowSeconds).toInt()
        val cueEnergy = average(levels, cueWindow, cueWindow + fourSeconds)
        result.mixInConfidence = clampValue(
            result.beatConfidence * 0.65 + clampValue(cueEnergy / max(1e-6, envelope.reference), 0.0, 1.0) * 0.35,
            0.0,
            1.0,
        )
        val mixIns = ArrayList<MixCandidate>()
        mixIns += MixCandidate(result.audibleStartTime, 0.8, "pickup")
        if (result.mixInTime > result.audibleStartTime + 0.1) mixIns += MixCandidate(result.mixInTime, 0.9, "intro_drop")
        val dropCue = if (result.beatInterval > 0) phraseStart + result.beatInterval * 32.0 else result.introEndTime
        if (dropCue > result.mixInTime + 0.5 && dropCue < envelope.contentEnd * 0.4) {
            mixIns += MixCandidate(downbeatAtOrBefore(result.downbeats, dropCue, dropCue), 0.95, "main_drop")
        }
        result.mixInCandidates = mixIns
        val mixOuts = ArrayList<MixCandidate>()
        if (result.mixOutTime > 0 && result.mixOutTime < envelope.contentEnd - 1.0) {
            mixOuts += MixCandidate(result.mixOutTime, 0.95, "energy_cliff")
        }
        mixOuts += MixCandidate(result.outroStartTime, 0.9, "outro_start")
        mixOuts += MixCandidate(envelope.contentEnd, 0.75, "content_end")
        result.mixOutCandidates = mixOuts
    }

    private fun analyzeAudio(samples: FloatArray, rate: Double, suppliedDuration: Double): Features? {
        val result = Result()
        result.duration = if (suppliedDuration > 0) suppliedDuration else samples.size / rate
        if (samples.isEmpty() || rate < 1000 || result.duration <= 0) return null
        val envelope = analyzeEnvelope(samples, rate, result.duration)
        result.audibleStartTime = envelope.audibleStart
        result.pickupTime = envelope.audibleStart
        result.pickupConfidence = envelope.pickupConfidence
        result.contentEndTime = envelope.contentEnd
        result.mixOutTime = findMixOutTime(samples, rate, result.duration, envelope)
        val tempo = Tempo.analyze(samples, rate, result.duration, envelope.audibleStart)
        result.bpm = tempo.bpm
        result.beatInterval = tempo.beatInterval
        result.firstBeat = tempo.firstBeat
        result.beatConfidence = tempo.confidence
        result.beats = tempo.beats
        result.downbeats = tempo.downbeats
        val levels = envelope.levels
        val strideCurve = max(1, (levels.size + 239) / 240)
        var index = 0
        while (index < levels.size) {
            val time = index * envelope.windowSeconds
            val norm = clampValue(levels[index] / max(1e-6, envelope.reference), 0.0, 1.5)
            result.energyCurve += EnergySample(time, norm)
            index += strideCurve
        }
        val lowFrames = ArrayList<EnergySample>()
        val vocalFrames = ArrayList<EnergySample>()
        analyzeKeyAndTimbre(samples, rate, envelope.audibleStart, envelope.contentEnd, result, lowFrames, vocalFrames)
        val lowReference = percentile(lowFrames.map { it.energy }, 0.85)
        var lowCursor = 0
        for (point in result.energyCurve) {
            while (lowCursor + 1 < lowFrames.size &&
                abs(lowFrames[lowCursor + 1].time - point.time) < abs(lowFrames[lowCursor].time - point.time)
            ) lowCursor++
            val energy = if (lowFrames.isEmpty() || point.energy <= 0.1 || lowReference <= 1e-9) {
                0.0
            } else {
                clampValue(lowFrames[lowCursor].energy / lowReference, 0.0, 1.5)
            }
            result.lowEnergyCurve += EnergySample(point.time, energy)
        }
        var frameCursor = 0
        for (point in result.energyCurve) {
            while (frameCursor + 1 < vocalFrames.size &&
                abs(vocalFrames[frameCursor + 1].time - point.time) < abs(vocalFrames[frameCursor].time - point.time)
            ) frameCursor++
            val probability = if (vocalFrames.isEmpty()) result.vocalProbability else vocalFrames[frameCursor].energy
            result.vocalActivityMask += clampValue(probability * (if (point.energy > 0.25) 1.0 else 0.3), 0.0, 1.0)
        }
        buildStructure(envelope, result)
        return Features(
            duration = result.duration.orZero(),
            bpm = result.bpm.orZero(),
            beatInterval = result.beatInterval.orZero(),
            firstBeat = result.firstBeat.orZero(),
            beatConfidence = result.beatConfidence.orZero(),
            key = result.key,
            keyConfidence = result.keyConfidence.orZero(),
            audibleStartTime = result.audibleStartTime.orZero(),
            pickupTime = result.pickupTime.orZero(),
            introEndTime = result.introEndTime.orZero(),
            outroStartTime = result.outroStartTime.orZero(),
            contentEndTime = result.contentEndTime.orZero(),
            mixInTime = result.mixInTime.orZero(),
            mixOutTime = result.mixOutTime.orZero(),
            vocalProbability = result.vocalProbability.orZero(),
            downbeats = result.downbeats.filter(Double::isFinite),
            phraseBoundaries = result.phraseBoundaries.filter(Double::isFinite),
            vocalActivityMask = result.vocalActivityMask.filter(Double::isFinite),
            energyCurve = result.energyCurve.filter { it.time.isFinite() && it.energy.isFinite() },
            lowEnergyCurve = result.lowEnergyCurve.filter { it.time.isFinite() && it.energy.isFinite() },
            mixInCandidates = result.mixInCandidates.filter { it.time.isFinite() }.map { it.copy(score = it.score.orZero()) },
            mixOutCandidates = result.mixOutCandidates.filter { it.time.isFinite() }.map { it.copy(score = it.score.orZero()) },
        )
    }

    class TempoResult(
        val bpm: Double = 0.0,
        val beatInterval: Double = 0.0,
        val firstBeat: Double = 0.0,
        val confidence: Double = 0.0,
        val beats: List<Double> = emptyList(),
        val downbeats: List<Double> = emptyList(),
    )

    object Tempo {
        private const val MAX_ENVELOPE_SECONDS = 1200.0
        private const val MAX_TEMPO_SEARCH_SECONDS = 180.0
        private const val LOW_BAND_HZ = 150.0
        private const val PHASE_SEARCH_SECONDS = 30.0

        private class Envelopes(val full: DoubleArray, val low: DoubleArray)

        private fun normalize(envelope: DoubleArray, framesPerSecond: Double) {
            if (envelope.isEmpty()) return
            val radius = max(2, (framesPerSecond * 0.35).toInt())
            val prefix = DoubleArray(envelope.size + 1)
            for (index in envelope.indices) prefix[index + 1] = prefix[index] + envelope[index]
            for (index in envelope.indices) {
                val left = if (index > radius) index - radius else 0
                val right = min(envelope.size, index + radius + 1)
                val localMean = (prefix[right] - prefix[left]) / max(1, right - left)
                envelope[index] = max(0.0, envelope[index] - localMean * 1.08)
            }
            val peak = envelope.max()
            if (peak > 0) for (index in envelope.indices) envelope[index] = sqrt(envelope[index] / peak)
        }

        private fun onsetEnvelope(samples: FloatArray, rate: Double, frameSize: Int, hopSize: Int): Envelopes {
            val maximumSamples = min(samples.size.toLong(), (rate * MAX_ENVELOPE_SECONDS).toLong()).toInt()
            if (maximumSamples < frameSize) return Envelopes(DoubleArray(0), DoubleArray(0))
            val frameCount = 1 + (maximumSamples - frameSize) / hopSize
            val lowBandBins = min(frameSize / 2, max(2, (LOW_BAND_HZ * frameSize / rate).toInt()))
            val full = DoubleArray(frameCount)
            val low = DoubleArray(frameCount)
            val previous = DoubleArray(frameSize / 2)
            val re = DoubleArray(frameSize)
            val im = DoubleArray(frameSize)
            val window = symmetricHann(frameSize)
            val fft = Fft.of(frameSize)
            for (frame in 0 until frameCount) {
                val start = frame * hopSize
                for (index in 0 until frameSize) {
                    re[index] = samples[start + index] * window[index]
                    im[index] = 0.0
                }
                fft.transform(re, im)
                var flux = 0.0
                var lowFlux = 0.0
                for (bin in 1 until frameSize / 2) {
                    val magnitude = ln1p(hypot(re[bin], im[bin]))
                    val rise = max(0.0, magnitude - previous[bin])
                    flux += rise
                    if (bin < lowBandBins) lowFlux += rise
                    previous[bin] = magnitude
                }
                full[frame] = flux
                low[frame] = lowFlux
            }
            val framesPerSecond = rate / hopSize
            normalize(full, framesPerSecond)
            normalize(low, framesPerSecond)
            return Envelopes(full, low)
        }

        private fun correlation(values: DoubleArray, lag: Int, limit: Int): Double {
            val length = min(limit, values.size)
            if (lag <= 0 || lag >= length) return 0.0
            var cross = 0.0
            var leftEnergy = 0.0
            var rightEnergy = 0.0
            for (index in lag until length) {
                val left = values[index]
                val right = values[index - lag]
                cross += left * right
                leftEnergy += left * left
                rightEnergy += right * right
            }
            return cross / sqrt(max(1e-12, leftEnergy * rightEnergy))
        }

        private fun sampleEnvelope(values: DoubleArray, position: Double): Double {
            if (position < 0 || position >= values.size - 1) return 0.0
            val left = position.toInt()
            val fraction = position - left
            return values[left] * (1.0 - fraction) + values[left + 1] * fraction
        }

        private fun metricalPrior(bpm: Double): Double {
            if (!(bpm > 0)) return 0.0
            val octaves = log2(bpm / 120.0) / 0.7
            return exp(-0.5 * octaves * octaves)
        }

        fun analyze(samples: FloatArray, rate: Double, duration: Double, audibleStart: Double): TempoResult {
            val frameSize = 512
            val hopSize = 128
            val envelopes = onsetEnvelope(samples, rate, frameSize, hopSize)
            val envelope = envelopes.full
            if (envelope.size < 64) return TempoResult()
            val framesPerSecond = rate / hopSize
            val searchLimit = min(envelope.size.toLong(), (framesPerSecond * MAX_TEMPO_SEARCH_SECONDS).toLong()).toInt()
            val minimumLag = max(2, floor(framesPerSecond * 60.0 / 200.0).toInt())
            val maximumLag = ceil(framesPerSecond * 60.0 / 70.0).toInt()
            val scores = DoubleArray(maximumLag + 1)
            var bestLag = minimumLag
            for (lag in minimumLag..maximumLag) {
                val bpm = framesPerSecond * 60.0 / lag
                val tempoPrior = exp(-((bpm - 118.0) / 75.0).pow(2.0))
                scores[lag] = correlation(envelope, lag, searchLimit) +
                    0.42 * correlation(envelope, lag * 2, searchLimit) +
                    0.08 * tempoPrior
                if (scores[lag] > scores[bestLag]) bestLag = lag
            }
            run {
                var bestMetrical = -1.0
                var metricalLag = bestLag
                for (ratio in doubleArrayOf(0.5, 1.0, 2.0)) {
                    val candidate = Math.round(bestLag * ratio).toInt()
                    if (candidate < minimumLag || candidate > maximumLag) continue
                    val bpm = framesPerSecond * 60.0 / candidate
                    val score = correlation(envelope, candidate, searchLimit) * metricalPrior(bpm)
                    if (score > bestMetrical) {
                        bestMetrical = score
                        metricalLag = candidate
                    }
                }
                bestLag = metricalLag
            }
            var refinedLag = bestLag.toDouble()
            if (bestLag > minimumLag && bestLag < maximumLag) {
                val left = correlation(envelope, bestLag - 1, searchLimit)
                val center = correlation(envelope, bestLag, searchLimit)
                val right = correlation(envelope, bestLag + 1, searchLimit)
                val denominator = left - 2.0 * center + right
                if (abs(denominator) > 1e-9) refinedLag += clampValue(0.5 * (left - right) / denominator, -0.5, 0.5)
            }

            fun estimatePhase(lag: Double, limit: Int): Pair<Int, Double> {
                val phaseCount = max(1, Math.round(lag).toInt())
                val end = min(limit, envelope.size).toDouble()
                var bestScore = -1.0
                var best = 0
                for (phase in 0 until phaseCount) {
                    var score = 0.0
                    var count = 0
                    var position = phase.toDouble()
                    while (position < end) {
                        score += sampleEnvelope(envelope, position)
                        count++
                        position += lag
                    }
                    score /= max(1, count)
                    if (score > bestScore) {
                        bestScore = score
                        best = phase
                    }
                }
                return best to bestScore
            }

            var (bestPhase, bestPhaseScore) = estimatePhase(refinedLag, (framesPerSecond * PHASE_SEARCH_SECONDS).toLong().toInt())
            var firstBeat = 0.0
            fun anchorFirstBeat(phase: Int, lag: Double) {
                val intervalSeconds = lag / framesPerSecond
                var first = phase / framesPerSecond
                while (first + intervalSeconds < audibleStart - 0.15) first += intervalSeconds
                while (first > audibleStart + intervalSeconds) first -= intervalSeconds
                firstBeat = max(0.0, first)
            }
            anchorFirstBeat(bestPhase, refinedLag)
            val envelopeEnd = envelope.size.toDouble() - 1
            val lastFrame = duration * framesPerSecond

            fun track(startLag: Double): Pair<List<Double>, List<Double>> {
                val beats = ArrayList<Double>()
                val intervals = ArrayList<Double>()
                val searchRadius = startLag * 0.25
                val phaseGain = 0.20
                val intervalGain = 0.01
                val maxIntervalDrift = startLag * 0.03
                var position = firstBeat * framesPerSecond
                var interval = startLag
                while (position <= lastFrame + 1e-6) {
                    beats += max(0.0, position)
                    val predicted = position + interval
                    if (predicted > lastFrame + 1e-6) break
                    if (predicted + searchRadius < envelopeEnd) {
                        var bestValue = -1.0
                        var bestOffset = 0.0
                        val low = floor(predicted - searchRadius).toInt()
                        val high = ceil(predicted + searchRadius).toInt()
                        var frame = max(0, low)
                        while (frame <= high && frame < envelope.size) {
                            if (envelope[frame] > bestValue) {
                                bestValue = envelope[frame]
                                bestOffset = frame.toDouble()
                            }
                            frame++
                        }
                        if (bestValue > 0.15) {
                            val index = bestOffset.toInt()
                            if (index > 0 && index + 1 < envelope.size) {
                                val left = envelope[index - 1]
                                val center = envelope[index]
                                val right = envelope[index + 1]
                                val denominator = left - 2.0 * center + right
                                if (abs(denominator) > 1e-9) bestOffset += clampValue(0.5 * (left - right) / denominator, -0.5, 0.5)
                            }
                            val error = bestOffset - predicted
                            position = predicted + phaseGain * error
                            interval = clampValue(interval + intervalGain * error, startLag - maxIntervalDrift, startLag + maxIntervalDrift)
                            intervals += interval
                            continue
                        }
                    }
                    position = predicted
                }
                return beats to intervals
            }

            val learning = track(refinedLag)
            var grid = learning
            if (learning.second.size >= 8) {
                val sorted = learning.second.sorted()
                val locked = sorted[sorted.size / 2]
                if (locked > 0) refinedLag = locked
                val relocked = estimatePhase(refinedLag, envelope.size)
                bestPhase = relocked.first
                bestPhaseScore = relocked.second
                anchorFirstBeat(bestPhase, refinedLag)
                grid = track(refinedLag)
            }
            val beatTimes = grid.first.map { it / framesPerSecond }
            val bpm = framesPerSecond * 60.0 / refinedLag
            var downbeatOffset = 0
            var downbeatScore = -1.0
            for (offset in 0 until 4) {
                var lowScore = 0.0
                var fullScore = 0.0
                var count = 0
                var beat = offset
                while (beat < beatTimes.size && beat < 256) {
                    val positionFrames = beatTimes[beat] * framesPerSecond
                    lowScore += sampleEnvelope(envelopes.low, positionFrames)
                    fullScore += sampleEnvelope(envelope, positionFrames)
                    count++
                    beat += 4
                }
                val score = (lowScore + 0.4 * fullScore) / max(1, count)
                if (score > downbeatScore) {
                    downbeatScore = score
                    downbeatOffset = offset
                }
            }
            val centre = frameSize / (2.0 * rate)
            val downbeats = ArrayList<Double>()
            var beat = downbeatOffset
            while (beat < beatTimes.size) {
                downbeats += beatTimes[beat] + centre
                beat += 4
            }
            var runnerUp = 0.0
            for (lag in minimumLag..maximumLag) if (abs(lag - bestLag) > 2) runnerUp = max(runnerUp, scores[lag])
            val separation = (scores[bestLag] - runnerUp) / max(0.05, scores[bestLag])
            val confidence = clampValue(0.35 * scores[bestLag] + 0.35 * bestPhaseScore + 0.3 * max(0.0, separation), 0.0, 1.0)
            if (!bpm.isFinite() || bpm < 60 || bpm > 220) return TempoResult()
            return TempoResult(
                bpm = bpm,
                beatInterval = 60.0 / bpm,
                firstBeat = firstBeat + centre,
                confidence = confidence,
                beats = beatTimes.map { it + centre },
                downbeats = downbeats,
            )
        }
    }
}
