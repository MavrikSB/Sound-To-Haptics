package com.sound.to.haptics.haptics.automix

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import java.io.File
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

object AutomixAnalysis {
    private const val TAG = "AutomixAnalysis"
    private const val TIMEOUT_US = 10_000L

    @Volatile var inferenceThreads: () -> Int = { 2 }

    private val results = ConcurrentHashMap<String, TrackAnalysis>()
    private val running = ConcurrentHashMap.newKeySet<String>()
    private val attempted = ConcurrentHashMap.newKeySet<String>()
    @Volatile private var power: PowerManager? = null

    private val tracker = BeatTracker(modelPath = { AutomixModels.path(AutomixModels.BEAT) }, inferenceThreads = { inferenceThreads() })
    private val vocals = VocalTracker(modelPath = { AutomixModels.path(AutomixModels.VOCALS) }, inferenceThreads = { inferenceThreads() })
    private val pipeline = AutomixPipeline(tracker, vocals)

    private val executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "automix-analysis").apply {
            isDaemon = true
            priority = Thread.NORM_PRIORITY
        }
    }

    init {
        AnalysisLog.install { message, error -> Log.w(TAG, message, error) }
    }

    private fun keyOf(file: File) = file.absolutePath

    fun analysisFor(file: File?): TrackAnalysis? = file?.let { results[keyOf(it)] }?.takeIf { it.isUsable }

    fun isAnalysing(file: File): Boolean = keyOf(file) in running

    fun modelsReady(): Boolean = AutomixModels.isPresent(AutomixModels.BEAT) && AutomixModels.isPresent(AutomixModels.VOCALS)

    fun pending(file: File): Boolean {
        val key = keyOf(file)
        if (results.containsKey(key)) return false
        if (key in running) return true
        return if (modelsReady()) key !in attempted && !overheated() else AutomixModels.state.value is AutomixModels.State.Downloading
    }

    private fun overheated(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        val status = power?.currentThermalStatus ?: return false
        return status >= PowerManager.THERMAL_STATUS_SEVERE
    }

    fun request(context: Context, file: File?, durationMs: Long = 0L) {
        if (file == null || !file.exists() || file.length() == 0L) return
        AutomixModels.install(context)
        if (power == null) power = context.applicationContext.getSystemService(PowerManager::class.java)
        val key = keyOf(file)
        if (results.containsKey(key) || key in running) return
        if (!modelsReady()) {
            AutomixModels.ensureAutomix()
            return
        }
        if (overheated()) return
        if (!attempted.add(key)) return
        if (!running.add(key)) return
        executor.execute {
            try {
                val stored = AnalysisStore.load(file)
                if (stored != null) {
                    results[key] = stored
                    return@execute
                }
                val began = SystemClock.elapsedRealtime()
                val duration = containerDurationSeconds(file) ?: durationMs.takeIf { it > 0 }?.div(1000.0) ?: 0.0
                val analysis = pipeline.analyze(file.name, duration, FilePcmSource(file))
                if (analysis != null) {
                    results[key] = analysis
                    if (analysis.isUsable) AnalysisStore.save(file, analysis)
                }
                Log.d(TAG, "Analysis of ${file.name} took ${SystemClock.elapsedRealtime() - began}ms: bpm=${analysis?.bpm} key=${analysis?.key}")
            } catch (error: Throwable) {
                Log.w(TAG, "Analysis of ${file.name} failed", error)
            } finally {
                running.remove(key)
                if (running.isEmpty()) {
                    tracker.release()
                    vocals.release()
                }
            }
        }
    }

    fun forget(file: File) {
        results.remove(keyOf(file))
        attempted.remove(keyOf(file))
        AnalysisStore.delete(file)
    }

    fun containerDurationSeconds(file: File): Double? {
        val extractor = MediaExtractor()
        return try {
            extractor.setDataSource(file.absolutePath)
            (0 until extractor.trackCount).mapNotNull { index ->
                val format = extractor.getTrackFormat(index)
                if (format.getString(MediaFormat.KEY_MIME)?.startsWith("audio/") != true || !format.containsKey(MediaFormat.KEY_DURATION)) {
                    null
                } else {
                    format.getLong(MediaFormat.KEY_DURATION).takeIf { it > 0 }?.div(1_000_000.0)
                }
            }.maxOrNull()
        } catch (_: Exception) {
            null
        } finally {
            runCatching { extractor.release() }
        }
    }

    class FilePcmSource(private val file: File) : PcmSource {
        override fun decode(startSeconds: Double, endSeconds: Double, mono: Boolean): Pair<StereoPcm, Double>? {
            if (endSeconds <= startSeconds) return null
            val extractor = MediaExtractor()
            var codec: MediaCodec? = null
            try {
                extractor.setDataSource(file.absolutePath)
                val track = (0 until extractor.trackCount).firstOrNull {
                    extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
                } ?: return null
                extractor.selectTrack(track)
                val format = extractor.getTrackFormat(track)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: return null
                val endUs = (endSeconds * 1_000_000).toLong()
                extractor.seekTo((startSeconds * 1_000_000).toLong(), MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                codec = MediaCodec.createDecoderByType(mime)
                codec.configure(format, null, null, 0)
                codec.start()
                val info = MediaCodec.BufferInfo()
                var channels = format.intOrNull(MediaFormat.KEY_CHANNEL_COUNT) ?: 1
                var rate = format.intOrNull(MediaFormat.KEY_SAMPLE_RATE) ?: 0
                var encoding = AudioFormat.ENCODING_PCM_16BIT
                val fileSeconds = format.takeIf { it.containsKey(MediaFormat.KEY_DURATION) }?.getLong(MediaFormat.KEY_DURATION)?.div(1_000_000.0) ?: endSeconds
                val expected = ((minOf(endSeconds, fileSeconds) - startSeconds).coerceAtLeast(1.0) + 1.0) * maxOf(rate, 8_000)
                val left = Growable(expected.toInt())
                val right = if (mono) left else Growable(expected.toInt())
                var actualStart = -1.0
                var inputDone = false
                var outputDone = false
                while (!outputDone) {
                    var progressed = false
                    while (!inputDone) {
                        val index = codec.dequeueInputBuffer(0L)
                        if (index < 0) break
                        val buffer = codec.getInputBuffer(index) ?: break
                        progressed = true
                        val size = extractor.readSampleData(buffer, 0)
                        val time = extractor.sampleTime
                        if (size < 0 || time > endUs) {
                            codec.queueInputBuffer(index, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            codec.queueInputBuffer(index, 0, size, time, 0)
                            extractor.advance()
                        }
                    }
                    var timeout = if (progressed) 0L else TIMEOUT_US
                    while (!outputDone) {
                        val index = codec.dequeueOutputBuffer(info, timeout)
                        if (index == MediaCodec.INFO_TRY_AGAIN_LATER) break
                        timeout = 0L
                        if (index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                            val changed = codec.outputFormat
                            rate = changed.intOrNull(MediaFormat.KEY_SAMPLE_RATE) ?: rate
                            channels = changed.intOrNull(MediaFormat.KEY_CHANNEL_COUNT) ?: channels
                            encoding = changed.intOrNull(MediaFormat.KEY_PCM_ENCODING) ?: encoding
                            continue
                        }
                        if (index < 0) continue
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) outputDone = true
                        if (info.size > 0) {
                            if (actualStart < 0) actualStart = info.presentationTimeUs / 1_000_000.0
                            codec.getOutputBuffer(index)?.let { output ->
                                val view = output.duplicate().order(ByteOrder.LITTLE_ENDIAN)
                                view.position(info.offset)
                                view.limit(info.offset + info.size)
                                split(view, channels, encoding, mono, left, right)
                            }
                            if (info.presentationTimeUs > endUs) outputDone = true
                        }
                        codec.releaseOutputBuffer(index, false)
                    }
                }
                if (actualStart < 0 || rate <= 0) return null
                val l = left.toArray()
                val r = if (mono) l else right.toArray()
                return StereoPcm(l, r, rate.toDouble()) to actualStart
            } catch (error: Exception) {
                Log.w(TAG, "Region decode of ${file.name} failed", error)
                return null
            } finally {
                runCatching { codec?.stop() }
                runCatching { codec?.release() }
                runCatching { extractor.release() }
            }
        }

        private class Growable(capacity: Int) {
            var data = FloatArray(maxOf(capacity, 1024))
            var size = 0

            fun add(value: Float) {
                if (size == data.size) data = data.copyOf(data.size + data.size / 2)
                data[size++] = value
            }

            fun toArray(): FloatArray = if (size == data.size) data else data.copyOf(size)
        }

        private fun split(view: java.nio.ByteBuffer, channels: Int, encoding: Int, mono: Boolean, left: Growable, right: Growable) {
            val safe = maxOf(1, channels)
            val float = encoding == AudioFormat.ENCODING_PCM_FLOAT
            val frames = view.remaining() / (safe * if (float) 4 else 2)
            val floats = if (float) view.asFloatBuffer() else null
            val shorts = if (float) null else view.asShortBuffer()
            for (frame in 0 until frames) {
                val base = frame * safe
                val l = floats?.get(base) ?: (shorts!!.get(base) / 32768f)
                val r = if (safe > 1) floats?.get(base + 1) ?: (shorts!!.get(base + 1) / 32768f) else l
                if (mono) {
                    left.add((l + r) * 0.5f)
                } else {
                    left.add(l)
                    right.add(r)
                }
            }
        }

        private fun MediaFormat.intOrNull(key: String): Int? = if (containsKey(key)) getInteger(key) else null
    }
}
