package com.sound.to.haptics.haptics

import android.media.MediaPlayer
import android.util.Log
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.math.abs

object HapticLegSync {
    private const val TAG = "HapticLegSync"
    private const val TOLERANCE_MS = 60.0
    private const val LEAD_MS = 350L
    private const val FIRST_CHECK_MS = 2_000L
    private const val AFTER_FIX_MS = 4_000L
    private const val CHECK_MS = 1_000L
    private const val MAX_OFFSET_MS = 600.0

    private fun isPlaying(player: MediaPlayer) = runCatching { player.isPlaying }.getOrDefault(false)

    fun pauseIfPlaying(player: MediaPlayer?) {
        if (player != null && isPlaying(player)) runCatching { player.pause() }
    }

    private suspend fun seekAndWait(player: MediaPlayer, ms: Long) {
        withTimeoutOrNull(2_000L) {
            suspendCancellableCoroutine { cont ->
                player.setOnSeekCompleteListener {
                    it.setOnSeekCompleteListener(null)
                    if (cont.isActive) cont.resume(Unit)
                }
                runCatching { player.seekTo(ms.coerceAtLeast(0L), MediaPlayer.SEEK_CLOSEST) }.onFailure {
                    player.setOnSeekCompleteListener(null)
                    if (cont.isActive) cont.resume(Unit)
                }
            }
        }
    }

    suspend fun startAligned(main: MediaPlayer, leg: MediaPlayer, offsetMs: Long = 0L) {
        pauseIfPlaying(leg)
        if (!isPlaying(main)) {
            runCatching { main.currentPosition.toLong() }.getOrNull()?.let { seekAndWait(leg, it + offsetMs) }
            return
        }
        repeat(2) {
            val at = runCatching { main.currentPosition.toLong() }.getOrNull() ?: return
            val target = at + LEAD_MS + offsetMs.coerceAtLeast(0L)
            val startAt = target - offsetMs
            seekAndWait(leg, target)
            if (!isPlaying(main)) return
            var waited = 0L
            while (waited < LEAD_MS * 4) {
                val now = runCatching { main.currentPosition.toLong() }.getOrNull() ?: return
                if (now >= startAt - 6) break
                delay(4)
                waited += 4
            }
            val now = runCatching { main.currentPosition.toLong() }.getOrNull() ?: return
            if (now - startAt <= 40) {
                runCatching { leg.start() }
                return
            }
        }
        runCatching { leg.seekTo(main.currentPosition.toLong() + offsetMs, MediaPlayer.SEEK_CLOSEST) }
        if (isPlaying(main)) runCatching { leg.start() }
    }

    private fun audibleMs(player: MediaPlayer): Double? {
        val ts = runCatching { player.timestamp }.getOrNull() ?: return null
        if (ts.mediaClockRate <= 0f) return null
        return (ts.anchorMediaTimeUs + (System.nanoTime() - ts.anchorSystemNanoTime) / 1000.0 * ts.mediaClockRate) / 1000.0
    }

    fun correction(audioMs: Double, hapticMs: Double): Double? {
        val drift = hapticMs - audioMs
        return if (abs(drift) > TOLERANCE_MS) -drift else null
    }

    suspend fun follow(main: MediaPlayer, leg: MediaPlayer, stillAttached: () -> Boolean) {
        var offset = 0L
        delay(FIRST_CHECK_MS)
        while (stillAttached()) {
            val playing = isPlaying(main) && isPlaying(leg)
            val audio = if (playing) audibleMs(main) else null
            val haptic = if (playing) audibleMs(leg) else null
            if (audio != null && haptic != null) {
                Log.d(TAG, "drift ${"%.0f".format(haptic - audio)} ms")
                val fix = correction(audio, haptic)
                if (fix != null) {
                    offset = if (abs(fix) > MAX_OFFSET_MS) 0L else (offset + fix.toLong()).coerceIn(-MAX_OFFSET_MS.toLong(), MAX_OFFSET_MS.toLong())
                    startAligned(main, leg, offset)
                    delay(AFTER_FIX_MS)
                    continue
                }
            }
            delay(CHECK_MS)
        }
    }
}
