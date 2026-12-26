package com.sound.to.haptics.haptics.automix

import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.ln1p
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sqrt

internal class Fft(val size: Int) {
    private val cosTable = DoubleArray(size / 2) { cos(-2.0 * PI * it / size) }
    private val sinTable = DoubleArray(size / 2) { sin(-2.0 * PI * it / size) }
    private val swaps = IntArray(size).also { table ->
        var swapped = 0
        for (index in 1 until size) {
            var bit = size shr 1
            while (swapped and bit != 0) {
                swapped = swapped xor bit
                bit = bit shr 1
            }
            swapped = swapped xor bit
            table[index] = swapped
        }
    }

    fun transform(re: DoubleArray, im: DoubleArray) {
        for (index in 1 until size) {
            val swapped = swaps[index]
            if (index < swapped) {
                val r = re[index]; re[index] = re[swapped]; re[swapped] = r
                val i = im[index]; im[index] = im[swapped]; im[swapped] = i
            }
        }
        var length = 2
        while (length <= size) {
            val half = length / 2
            val step = size / length
            var start = 0
            while (start < size) {
                for (offset in 0 until half) {
                    val wr = cosTable[offset * step]
                    val wi = sinTable[offset * step]
                    val a = start + offset
                    val b = a + half
                    val oddRe = re[b] * wr - im[b] * wi
                    val oddIm = re[b] * wi + im[b] * wr
                    re[b] = re[a] - oddRe
                    im[b] = im[a] - oddIm
                    re[a] += oddRe
                    im[a] += oddIm
                }
                start += length
            }
            length = length shl 1
        }
    }

    companion object {
        private val cache = ConcurrentHashMap<Int, Fft>()
        fun of(size: Int): Fft = cache.getOrPut(size) { Fft(size) }
    }
}

internal fun periodicHann(size: Int) = DoubleArray(size) { 0.5 - 0.5 * cos(2.0 * PI * it / size) }

internal fun symmetricHann(size: Int) = DoubleArray(size) { 0.5 - 0.5 * cos(2.0 * PI * it / (size - 1)) }

internal fun reflectPad(samples: FloatArray, pad: Int): FloatArray {
    val padded = FloatArray(samples.size + 2 * pad)
    for (index in 0 until pad) padded[index] = samples[pad - index]
    samples.copyInto(padded, pad)
    for (index in 1..pad) padded[pad + samples.size + index - 1] = samples[samples.size - 1 - index]
    return padded
}

object MelSpectrogram {
    const val mels = 128
    const val sampleRate = 22_050.0
    const val hop = 441
    const val fftSize = 1024
    val frameRate: Double get() = sampleRate / hop

    private const val MIN_HZ = 30.0
    private const val MAX_HZ = 11000.0
    private const val LOG_MULTIPLIER = 1000.0
    private const val AMPLITUDE_FLOOR = 1e-10

    data class Spectrogram(val values: FloatArray, val frames: Int, val mels: Int) {
        val durationSeconds: Double get() = frames / (sampleRate / hop)

        override fun equals(other: Any?): Boolean =
            this === other ||
                (other is Spectrogram && frames == other.frames && mels == other.mels &&
                    values.contentEquals(other.values))

        override fun hashCode(): Int = 31 * (31 * values.contentHashCode() + frames) + mels
    }

    private class Filter(val firstBin: Int, val weights: DoubleArray)

    fun hzToMel(hz: Double): Double {
        val fSp = 200.0 / 3.0
        val minLogMel = 1000.0 / fSp
        val logStep = ln(6.4) / 27.0
        return if (hz >= 1000.0) minLogMel + ln(hz / 1000.0) / logStep else hz / fSp
    }

    fun melToHz(mel: Double): Double {
        val fSp = 200.0 / 3.0
        val minLogMel = 1000.0 / fSp
        val logStep = ln(6.4) / 27.0
        return if (mel >= minLogMel) 1000.0 * exp(logStep * (mel - minLogMel)) else fSp * mel
    }

    private val filters: List<Filter> by lazy {
        val bins = fftSize / 2 + 1
        val melMin = hzToMel(MIN_HZ)
        val melMax = hzToMel(MAX_HZ)
        val edges = DoubleArray(mels + 2) { melToHz(melMin + (melMax - melMin) * it / (mels + 1)) }
        List(mels) { mel ->
            val left = edges[mel]
            val centre = edges[mel + 1]
            val right = edges[mel + 2]
            val first = max(0.0, floor(left * fftSize / sampleRate)).toInt()
            val last = min(bins - 1, ceil(right * fftSize / sampleRate).toInt())
            if (last < first) {
                Filter(0, DoubleArray(0))
            } else {
                Filter(first, DoubleArray(last - first + 1) { offset ->
                    val hz = (first + offset) * sampleRate / fftSize
                    val rising = if (centre > left) (hz - left) / (centre - left) else 0.0
                    val falling = if (right > centre) (right - hz) / (right - centre) else 0.0
                    max(0.0, min(rising, falling))
                })
            }
        }
    }

    private val window by lazy { periodicHann(fftSize) }

    fun compute(samples: FloatArray, rate: Double = sampleRate): Spectrogram? {
        if (samples.isEmpty() || abs(rate - sampleRate) > 1.0) return null
        val pad = fftSize / 2
        if (samples.size <= pad + 1) return null
        val padded = reflectPad(samples, pad)
        if (padded.size < fftSize) return null
        val frames = (padded.size - fftSize) / hop + 1
        val bins = fftSize / 2 + 1
        val normalization = sqrt(fftSize.toDouble())
        val values = FloatArray(frames * mels)
        val re = DoubleArray(fftSize)
        val im = DoubleArray(fftSize)
        val magnitude = DoubleArray(bins)
        val fft = Fft.of(fftSize)
        val filters = filters
        for (frame in 0 until frames) {
            val start = frame * hop
            for (index in 0 until fftSize) {
                re[index] = padded[start + index] * window[index]
                im[index] = 0.0
            }
            fft.transform(re, im)
            for (bin in 0 until bins) magnitude[bin] = hypot(re[bin], im[bin]) / normalization
            val row = frame * mels
            for (mel in 0 until mels) {
                val filter = filters[mel]
                var energy = 0.0
                for (offset in filter.weights.indices) energy += magnitude[filter.firstBin + offset] * filter.weights[offset]
                values[row + mel] = ln1p(LOG_MULTIPLIER * max(energy, AMPLITUDE_FLOOR)).toFloat()
            }
        }
        return Spectrogram(values, frames, mels)
    }

    fun resample(samples: FloatArray, inputRate: Double, outputRate: Double = sampleRate): FloatArray? {
        if (samples.isEmpty() || inputRate <= 0 || outputRate <= 0) return null
        return Resampler.resample(samples, inputRate, outputRate).takeIf { it.isNotEmpty() }
    }
}

object VocalSpectrogram {
    const val CHANNELS = 2
    const val fftSize = 4096
    const val bins = fftSize / 2 + 1
    const val sampleRate = 44_100.0
    const val hop = 1024
    val frameRate: Double get() = sampleRate / hop

    data class Spectrogram(val values: FloatArray, val frames: Int, val bins: Int) {
        override fun equals(other: Any?): Boolean =
            this === other || (other is Spectrogram && frames == other.frames &&
                bins == other.bins && values.contentEquals(other.values))

        override fun hashCode(): Int = 31 * (31 * values.contentHashCode() + frames) + bins
    }

    private val window by lazy { periodicHann(fftSize) }

    fun compute(left: FloatArray, right: FloatArray, rate: Double = sampleRate): Spectrogram? {
        if (left.isEmpty() || left.size != right.size || abs(rate - sampleRate) > 1.0) return null
        val pad = fftSize / 2
        if (left.size <= pad + 1) return null
        val channels = arrayOf(reflectPad(left, pad), reflectPad(right, pad))
        val paddedLength = channels[0].size
        if (paddedLength < fftSize) return null
        val frames = (paddedLength - fftSize) / hop + 1
        val values = FloatArray(CHANNELS * frames * bins)
        val re = DoubleArray(fftSize)
        val im = DoubleArray(fftSize)
        val fft = Fft.of(fftSize)
        for (channel in 0 until CHANNELS) {
            val source = channels[channel]
            val base = channel * bins * frames
            for (frame in 0 until frames) {
                val start = frame * hop
                for (index in 0 until fftSize) {
                    re[index] = source[start + index] * window[index]
                    im[index] = 0.0
                }
                fft.transform(re, im)
                for (bin in 0 until bins) values[base + bin * frames + frame] = hypot(re[bin], im[bin]).toFloat()
            }
        }
        return Spectrogram(values, frames, bins)
    }
}

object Resampler {
    private const val ZERO_CROSSINGS = 32
    private const val KERNEL_RESOLUTION = 512.0
    private const val MAX_PHASES = 1024L

    private fun sinc(x: Double): Double {
        if (abs(x) < 1e-12) return 1.0
        val scaled = PI * x
        return sin(scaled) / scaled
    }

    private fun blackman(position: Double): Double =
        0.42 - 0.5 * cos(2.0 * PI * position) + 0.08 * cos(4.0 * PI * position)

    private fun kernelAt(offset: Double, cutoff: Double, halfWidth: Double): Double {
        val distance = abs(offset)
        if (distance >= halfWidth) return 0.0
        val window = blackman((distance + halfWidth) / (2.0 * halfWidth))
        return 2.0 * cutoff * sinc(2.0 * cutoff * distance) * window
    }

    private fun wholeRate(rate: Double): Long? {
        val rounded = round(rate)
        if (rounded < 1.0 || abs(rate - rounded) > 1e-9) return null
        return rounded.toLong()
    }

    private tailrec fun gcd(a: Long, b: Long): Long = if (b == 0L) a else gcd(b, a % b)

    fun resample(input: FloatArray, inputRate: Double, outputRate: Double): FloatArray {
        if (input.isEmpty() || inputRate <= 0.0 || outputRate <= 0.0) return FloatArray(0)
        if (abs(inputRate - outputRate) < 1e-6) return input
        val wholeInput = wholeRate(inputRate)
        val wholeOutput = wholeRate(outputRate)
        if (wholeInput != null && wholeOutput != null) {
            polyphase(input, wholeInput, wholeOutput)?.let { return it }
        }
        return general(input, inputRate, outputRate)
    }

    private fun polyphase(input: FloatArray, inputRate: Long, outputRate: Long): FloatArray? {
        val divisor = gcd(inputRate, outputRate)
        val up = outputRate / divisor
        val down = inputRate / divisor
        if (up > MAX_PHASES) return null
        val ratio = up.toDouble() / down.toDouble()
        val cutoff = 0.5 * min(1.0, ratio)
        val halfWidth = ZERO_CROSSINGS / (2.0 * cutoff)
        val outputCount = floor(input.size * ratio).toLong().toInt()
        if (outputCount == 0) return FloatArray(0)
        val reach = ceil(halfWidth).toInt() + 1
        val taps = 2 * reach + 1
        val phases = up.toInt()
        val weights = FloatArray(phases * taps)
        val row = DoubleArray(taps)
        for (phase in 0 until phases) {
            val fraction = phase.toDouble() / up.toDouble()
            var sum = 0.0
            for (k in 0 until taps) {
                row[k] = kernelAt(fraction - (k - reach).toDouble(), cutoff, halfWidth)
                sum += row[k]
            }
            for (k in 0 until taps) weights[phase * taps + k] = (if (sum != 0.0) row[k] / sum else 0.0).toFloat()
        }
        val out = FloatArray(outputCount)
        val size = input.size
        for (index in 0 until outputCount) {
            val position = index.toLong() * down
            val whole = (position / up).toInt()
            val phase = (position % up).toInt()
            val rowStart = phase * taps
            val first = whole - reach
            if (first >= 0 && first + taps <= size) {
                var sum = 0f
                for (k in 0 until taps) sum += weights[rowStart + k] * input[first + k]
                out[index] = sum
            } else {
                var sum = 0.0
                var weightSum = 0.0
                for (k in 0 until taps) {
                    val tap = min(max(first + k, 0), size - 1)
                    sum += weights[rowStart + k].toDouble() * input[tap].toDouble()
                    weightSum += weights[rowStart + k]
                }
                out[index] = (if (weightSum != 0.0) sum / weightSum else 0.0).toFloat()
            }
        }
        return out
    }

    private fun general(input: FloatArray, inputRate: Double, outputRate: Double): FloatArray {
        val ratio = outputRate / inputRate
        val cutoff = 0.5 * min(1.0, ratio)
        val halfWidth = ZERO_CROSSINGS / (2.0 * cutoff)
        val outputCount = floor(input.size * ratio).toLong().toInt()
        if (outputCount == 0) return FloatArray(0)
        val tableSize = ceil(halfWidth * KERNEL_RESOLUTION).toInt() + 2
        val kernel = DoubleArray(tableSize) { index ->
            val offset = index / KERNEL_RESOLUTION
            val window = blackman((offset + halfWidth) / (2.0 * halfWidth))
            2.0 * cutoff * sinc(2.0 * cutoff * offset) * window
        }
        val output = FloatArray(outputCount)
        val last = input.size - 1
        for (index in 0 until outputCount) {
            val centre = index / ratio
            val firstTap = ceil(centre - halfWidth).toLong()
            val lastTap = floor(centre + halfWidth).toLong()
            var sum = 0.0
            var weightSum = 0.0
            var tap = firstTap
            while (tap <= lastTap) {
                val scaled = abs(centre - tap) * KERNEL_RESOLUTION
                val slot = scaled.toInt()
                if (slot + 1 < tableSize) {
                    val fraction = scaled - slot
                    val weight = kernel[slot] + fraction * (kernel[slot + 1] - kernel[slot])
                    val clamped = min(max(tap, 0L), last.toLong()).toInt()
                    sum += weight * input[clamped]
                    weightSum += weight
                }
                tap++
            }
            output[index] = (if (weightSum != 0.0) sum / weightSum else 0.0).toFloat()
        }
        return output
    }
}
