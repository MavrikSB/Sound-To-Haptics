package com.sound.to.haptics.haptics.karaoke

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTimestamp
import android.media.AudioTrack
import android.media.MediaPlayer
import android.os.Build
import android.util.Log
import java.io.File
import java.util.concurrent.atomic.AtomicReference

class KaraokeOutput(
    val main: MediaPlayer,
    pcm: File,
    private val masks: TrackMasks,
    private val mix: () -> KaraokeMix,
    volume: Float,
) {
    private class Align(val mainSample: Long, val atNanos: Long)
    private class Segment(val written: Long, val sample: Long)

    var volume = volume
        set(value) {
            field = value
            applyVolumes()
        }

    @Volatile var locked = false
        private set

    var motorFollows = false
    val heard: Boolean get() = locked && cutting

    private val reader = KaraokePcm.Reader(pcm)
    private val track: AudioTrack = buildTrack()
    private val pendingAlign = AtomicReference<Align?>(null)
    @Volatile private var segments: List<Segment> = emptyList()
    @Volatile private var written = 0L
    @Volatile private var wantPlaying = false
    @Volatile private var closed = false
    private var quietUntil = 0L
    private val sync = KaraokeSync()
    private var cutting = false
    private val thread = Thread(::run, "karaoke-out")

    init {
        applyVolumes()
        thread.start()
    }

    fun align(positionMs: Long) = align(positionMs * KaraokePcm.RATE / 1000, System.nanoTime())

    private fun align(songSample: Long, now: Long) {
        sync.clear()
        runCatching { track.playbackRate = KaraokePcm.RATE }
        pendingAlign.set(Align(songSample, now))
        quietUntil = now + SETTLE_MS * 1_000_000
    }

    fun resync(positionMs: Long) {
        release()
        align(positionMs)
    }

    fun disturbed() {
        sync.disturbed()
        quietUntil = System.nanoTime() + SETTLE_MS * 1_000_000
    }

    fun positionMs(now: Long): Double? = runCatching { ownSampleAt(now) }.getOrNull()?.let { it * 1000.0 / KaraokePcm.RATE }

    private fun release() {
        sync.disturbed()
        if (!locked) return
        locked = false
        applyVolumes()
    }

    fun tick(ready: Boolean) {
        val playing = isPlaying(main)
        wantPlaying = playing
        val cut = mix().turnsSomethingDown(KaraokeDevice.vocalsOnly.value)
        if (cut != cutting) {
            cutting = cut
            applyVolumes()
        }
        if (!playing) {
            sync.disturbed()
            quietUntil = maxOf(quietUntil, System.nanoTime() + RESUME_SETTLE_MS * 1_000_000)
            return
        }
        val now = System.nanoTime()
        if (now < quietUntil || pendingAlign.get() != null) return
        val songSample = songSampleAt(now) ?: return
        val ownSample = ownSampleAt(now) ?: return
        quietUntil = now + (if (locked) CHECK_MS else FIRST_CHECK_MS) * 1_000_000
        val drift = sync.settled(ownSample - songSample) ?: return
        if (sync.mustJump(drift, alone = motorFollows)) {
            Log.d(TAG, "drift ${drift * 1000 / KaraokePcm.RATE} ms")
            align(songSample, now)
            return
        }
        runCatching { track.playbackRate = if (motorFollows) KaraokePcm.RATE else KaraokeSync.rateFor(drift) }
        if (!locked && ready) {
            Log.i(TAG, "in step, ${drift * 1000 / KaraokePcm.RATE} ms apart")
            locked = true
            applyVolumes()
        }
    }

    private fun isPlaying(player: MediaPlayer) = runCatching { player.isPlaying }.getOrDefault(false)

    fun close(restoreMain: Boolean) {
        closed = true
        runCatching { track.pause() }
        runCatching { track.flush() }
        runCatching { thread.join(300) }
        runCatching { track.release() }
        runCatching { reader.close() }
        if (restoreMain) runCatching { main.setVolume(volume, volume) }
    }

    private fun applyVolumes() {
        if (locked && cutting) {
            runCatching { main.setVolume(INAUDIBLE, INAUDIBLE) }
            runCatching { track.setVolume(volume) }
        } else {
            runCatching { main.setVolume(volume, volume) }
            runCatching { track.setVolume(0f) }
        }
    }

    private fun songSampleAt(now: Long): Long? {
        val ts = runCatching { main.timestamp }.getOrNull()
        if (ts == null || ts.mediaClockRate <= 0f) {
            return runCatching { main.currentPosition.toLong() * KaraokePcm.RATE / 1000 }.getOrNull()
        }
        val us = ts.anchorMediaTimeUs + (now - ts.anchorSystemNanoTime) / 1000.0 * ts.mediaClockRate
        return (us * KaraokePcm.RATE / 1_000_000).toLong()
    }

    private fun presentedAt(now: Long): Long? {
        if (track.playState != AudioTrack.PLAYSTATE_PLAYING) return null
        val timestamp = AudioTimestamp()
        if (!track.getTimestamp(timestamp)) return null
        return timestamp.framePosition + (now - timestamp.nanoTime) * KaraokePcm.RATE / 1_000_000_000
    }

    private fun ownSampleAt(now: Long): Long? {
        val frame = presentedAt(now) ?: return null
        val current = segments
        val segment = current.lastOrNull { it.written <= frame } ?: return null
        if (segment !== current.last()) return null
        return segment.sample + (frame - segment.written)
    }

    private fun buildTrack(): AudioTrack {
        val format = AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
            .setSampleRate(KaraokePcm.RATE)
            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
            .build()
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .apply { if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) setHapticChannelsMuted(true) }
            .build()
        val min = AudioTrack.getMinBufferSize(KaraokePcm.RATE, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_FLOAT)
        val builder = AudioTrack.Builder()
            .setAudioAttributes(attributes)
            .setAudioFormat(format)
            .setBufferSizeInBytes(maxOf(min, BUFFER_FRAMES * 8))
            .setTransferMode(AudioTrack.MODE_STREAM)
        runCatching { main.audioSessionId }.getOrNull()?.takeIf { it > 0 }?.let { builder.setSessionId(it) }
        return builder.build().also { built ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                runCatching { main.preferredDevice }.getOrNull()?.let { built.setPreferredDevice(it) }
            }
        }
    }

    private fun run() {
        android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_URGENT_AUDIO)
        val hop = StemCut.HOP
        val input = FloatArray(hop * 2)
        val output = FloatArray(hop * 2)
        val cut = StemCut()
        var inputSample = 0L
        var discard = 0
        var aligned = false
        var playing = false
        var shownMix: KaraokeMix? = null
        var shownVocalsOnly = false
        val shares: (Long, Int, FloatArray) -> Boolean = { centre, channel, into ->
            centre >= 0 && masks.sharesAt(centre, KaraokePcm.RATE, channel, into)
        }
        try {
            while (!closed) {
                val want = wantPlaying
                if (want != playing) {
                    if (want) track.play() else track.pause()
                    playing = want
                }
                pendingAlign.getAndSet(null)?.let { request ->
                    val now = System.nanoTime()
                    val queued = (written - (presentedAt(now) ?: track.playbackHeadPosition.toLong())).coerceAtLeast(0L)
                    val elapsed = if (want) now - request.atNanos else 0L
                    val target = (request.mainSample + elapsed * KaraokePcm.RATE / 1_000_000_000 + queued).coerceAtLeast(0L)
                    cut.reset(target - StemCut.LATENCY)
                    inputSample = target - StemCut.LATENCY
                    discard = 2 * StemCut.LATENCY
                    segments = (segments.takeLast(3) + Segment(written, target))
                    aligned = true
                }
                if (!playing || !aligned) {
                    Thread.sleep(IDLE_MS)
                    continue
                }
                val current = mix()
                val vocalsOnly = KaraokeDevice.vocalsOnly.value
                if (current != shownMix || vocalsOnly != shownVocalsOnly) {
                    current.stemLevels(vocalsOnly).copyInto(cut.levels)
                    shownMix = current
                    shownVocalsOnly = vocalsOnly
                }
                reader.interleaved(inputSample, hop, input)
                cut.process(input, hop, output, shares)
                inputSample += hop
                if (discard > 0) {
                    discard -= hop
                    continue
                }
                var sent = 0
                while (sent < hop * 2 && !closed) {
                    val n = track.write(output, sent, hop * 2 - sent, AudioTrack.WRITE_BLOCKING)
                    if (n < 0) return
                    if (n == 0) Thread.sleep(IDLE_MS)
                    sent += n
                    written += n / 2
                }
            }
        } catch (e: Exception) {
            if (!closed) Log.w(TAG, "karaoke output stopped", e)
        }
    }

    companion object {
        private const val TAG = "KaraokeOutput"
        private const val INAUDIBLE = 0.0001f
        private const val SETTLE_MS = 300L
        private const val RESUME_SETTLE_MS = 300L
        private const val CHECK_MS = 200L
        private const val FIRST_CHECK_MS = 40L
        private const val IDLE_MS = 5L
        private const val BUFFER_FRAMES = 4096
    }
}
