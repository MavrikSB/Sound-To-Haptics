package com.sound.to.haptics.haptics.stems

object NativeDsp {
    @Volatile
    var available: Boolean = runCatching { System.loadLibrary("sth_native") }.isSuccess
        private set

    internal fun loadFrom(path: String): Boolean {
        available = available || runCatching { System.load(path) }.isSuccess
        return available
    }

    @JvmStatic
    external fun stft(
        x: FloatArray,
        frames: Int,
        n: Int,
        hop: Int,
        t: Int,
        f: Int,
        window: FloatArray,
        cos: FloatArray,
        sin: FloatArray,
        specRe: FloatArray,
        specIm: FloatArray,
        mag: FloatArray,
    ): Boolean

    @JvmStatic
    external fun istft(
        specRe: FloatArray,
        specIm: FloatArray,
        est: FloatArray,
        stems: Int,
        frames: Int,
        n: Int,
        hop: Int,
        t: Int,
        f: Int,
        window: FloatArray,
        cos: FloatArray,
        sin: FloatArray,
        acc: FloatArray,
    ): Boolean
}
