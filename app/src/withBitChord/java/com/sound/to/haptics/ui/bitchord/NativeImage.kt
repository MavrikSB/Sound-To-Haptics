package com.sound.to.haptics.ui.bitchord

object NativeImage {
    private val loaded: Boolean = runCatching { System.loadLibrary("sth_native") }.isSuccess

    @JvmStatic
    private external fun boxBlur(pixels: IntArray, width: Int, height: Int, radius: Int, passes: Int)

    fun blur(pixels: IntArray, width: Int, height: Int, radius: Int, passes: Int): Boolean {
        if (!loaded || pixels.size < width * height) return false
        return runCatching { boxBlur(pixels, width, height, radius, passes) }.isSuccess
    }
}
