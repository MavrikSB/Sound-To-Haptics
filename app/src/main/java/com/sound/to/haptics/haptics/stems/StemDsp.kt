package com.sound.to.haptics.haptics.stems

import com.sound.to.haptics.haptics.stems.StemSeparator.Companion.BINS
import com.sound.to.haptics.haptics.stems.StemSeparator.Companion.F
import com.sound.to.haptics.haptics.stems.StemSeparator.Companion.HOP
import com.sound.to.haptics.haptics.stems.StemSeparator.Companion.N_FFT
import com.sound.to.haptics.haptics.stems.StemSeparator.Companion.T
import com.sound.to.haptics.haptics.stems.StemSeparator.Companion.WINDOW
import kotlin.math.sqrt

internal object StemDsp {
    fun stft(fft: Fft, x: FloatArray, frames: Int, specRe: FloatArray, specIm: FloatArray, mag: FloatArray, re: FloatArray, im: FloatArray): Boolean {
        if (NativeDsp.available && stftNative(fft, x, frames, specRe, specIm, mag)) return true
        stftKotlin(fft, x, frames, specRe, specIm, mag, re, im)
        return false
    }

    fun istft(fft: Fft, specRe: FloatArray, specIm: FloatArray, est: FloatArray, stems: Int, frames: Int, acc: FloatArray, re: FloatArray, im: FloatArray): Boolean {
        if (NativeDsp.available && istftNative(fft, specRe, specIm, est, stems, frames, acc)) return true
        istftKotlin(fft, specRe, specIm, est, stems, frames, acc, re, im)
        return false
    }

    fun stftNative(fft: Fft, x: FloatArray, frames: Int, specRe: FloatArray, specIm: FloatArray, mag: FloatArray): Boolean =
        runCatching { NativeDsp.stft(x, frames, N_FFT, HOP, T, F, WINDOW, fft.cosT, fft.sinT, specRe, specIm, mag) }.getOrDefault(false)

    fun istftNative(fft: Fft, specRe: FloatArray, specIm: FloatArray, est: FloatArray, stems: Int, frames: Int, acc: FloatArray): Boolean =
        runCatching { NativeDsp.istft(specRe, specIm, est, stems, frames, N_FFT, HOP, T, F, WINDOW, fft.cosT, fft.sinT, acc) }.getOrDefault(false)

    fun stftKotlin(fft: Fft, x: FloatArray, frames: Int, specRe: FloatArray, specIm: FloatArray, mag: FloatArray, re: FloatArray, im: FloatArray) {
        val span = x.size / 2
        for (c in 0..1) for (i in 0 until frames) {
            val o = c * span + i * HOP
            for (n in 0 until N_FFT) { re[n] = x[o + n] * WINDOW[n]; im[n] = 0f }
            fft.transform(re, im)
            val row = c * T * BINS + i * BINS
            System.arraycopy(re, 0, specRe, row, BINS)
            System.arraycopy(im, 0, specIm, row, BINS)
            val m = c * T * F + i * F
            for (b in 0 until F) mag[m + b] = sqrt(re[b] * re[b] + im[b] * im[b])
        }
    }

    fun istftKotlin(fft: Fft, specRe: FloatArray, specIm: FloatArray, est: FloatArray, stems: Int, frames: Int, acc: FloatArray, re: FloatArray, im: FloatArray) {
        val span = acc.size / (stems * 2)
        val stride = 2 * T * F
        val masks = Array(stems) { FloatArray(F) }
        for (c in 0..1) for (i in 0 until frames) {
            val m = c * T * F + i * F
            val means = FloatArray(stems)
            for (b in 0 until F) {
                var denom = 1e-10f
                for (s in 0 until stems) { val e = est[s * stride + m + b]; denom += e * e }
                for (s in 0 until stems) {
                    val e = est[s * stride + m + b]
                    val v = (e * e + 1e-10f / stems) / denom
                    masks[s][b] = v
                    means[s] += v
                }
            }
            for (s in 0 until stems) means[s] /= F
            val row = c * T * BINS + i * BINS
            for (s in 0 until stems) {
                for (b in 0 until BINS) {
                    val g = if (b < F) masks[s][b] else means[s]
                    re[b] = specRe[row + b] * g
                    im[b] = specIm[row + b] * g
                }
                for (b in BINS until N_FFT) { re[b] = re[N_FFT - b]; im[b] = -im[N_FFT - b] }
                fft.transform(re, im, inverse = true)
                val o = s * 2 * span + c * span + i * HOP
                for (n in 0 until N_FFT) acc[o + n] += re[n] * WINDOW[n]
            }
        }
    }
}
