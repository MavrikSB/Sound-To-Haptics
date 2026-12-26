package com.sound.to.haptics.haptics.karaoke

import android.content.Context
import android.media.MediaPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class KaraokeSession(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onHeard: (((Long) -> Double?)?) -> Boolean,
) {
    private val masks = KaraokeMasks()
    private var output: KaraokeOutput? = null
    private var attached: MediaPlayer? = null
    private var job: Job? = null

    private var volume = 1f

    var songId: String? = null

    fun setVolume(player: MediaPlayer, level: Float): Boolean {
        if (attached !== player) return false
        volume = level
        output?.let { it.volume = level } ?: runCatching { player.setVolume(level, level) }
        return true
    }

    fun prepare(source: File) {
        scope.launch(Dispatchers.IO) { runCatching { KaraokePcm.decode(context, source) } }
    }

    fun attach(main: MediaPlayer, source: File, id: String, volume: Float) {
        detach(restoreMain = false)
        attached = main
        this.volume = volume
        songId = id
        Karaoke.status.value = KaraokeStatus.Preparing
        job = scope.launch {
            val pcm = withContext(Dispatchers.IO) { runCatching { KaraokePcm.decode(context, source) }.getOrNull() }
            if (pcm == null || attached !== main) {
                if (attached === main) Karaoke.status.value = KaraokeStatus.Failed
                return@launch
            }
            val duration = runCatching { main.duration.toLong() }.getOrDefault(0L).coerceAtLeast(0L)
            val position = runCatching { main.currentPosition / 1000.0 }.getOrDefault(0.0)
            val track = masks.follow(KaraokeMasks.Item(id, pcm, duration / 1000.0), position)
            val out = runCatching { KaraokeOutput(main, pcm, track, { Karaoke.mix.value }, this@KaraokeSession.volume) }.getOrNull()
            if (out == null) {
                Karaoke.status.value = KaraokeStatus.NotOnThisOutput
                return@launch
            }
            output = out
            out.align(runCatching { main.currentPosition.toLong() }.getOrDefault(0L))
            var waiting = 0
            var heard = false
            while (isActive) {
                out.tick(track.ready)
                if (out.heard != heard) {
                    heard = out.heard
                    out.motorFollows = onHeard(if (heard) out::positionMs else null)
                }
                waiting = if (track.ready && !out.locked && runCatching { main.isPlaying }.getOrDefault(false)) waiting + 1 else 0
                track.playheadAt(runCatching { main.currentPosition / 1000.0 }.getOrDefault(0.0))
                Karaoke.status.value = when {
                    track.failed -> KaraokeStatus.Failed
                    out.locked && track.ready -> KaraokeStatus.Singing
                    waiting > STUCK_TICKS -> KaraokeStatus.NotOnThisOutput
                    else -> KaraokeStatus.Preparing
                }
                if (KaraokeDevice.unsupported.value) Karaoke.enabled.value = false
                delay(TICK_MS)
            }
        }
    }

    fun resync(positionMs: Long) {
        output?.resync(positionMs)
    }

    fun disturbed() {
        output?.disturbed()
    }

    fun detach(restoreMain: Boolean = true) {
        job?.cancel()
        job = null
        if (output != null) onHeard(null)
        output?.close(restoreMain)
        output = null
        attached = null
        masks.stop()
        Karaoke.status.value = KaraokeStatus.Off
    }

    private companion object {
        const val TICK_MS = 20L
        const val STUCK_TICKS = 500
    }
}
