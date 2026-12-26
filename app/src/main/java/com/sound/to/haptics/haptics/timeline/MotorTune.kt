package com.sound.to.haptics.haptics.timeline

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

object MotorTune {
    class Motor(val hz: Float, val q: Float)

    class Reading(val seconds: Double, val x: Float, val y: Float, val z: Float)

    internal val TONES = (100..252 step 8).toList()
    internal const val FIRST_S = 0.6
    internal const val EVERY_S = 0.44
    private const val TONE_S = 0.32
    private const val EDGE_S = 0.02
    private const val LISTEN_FROM_S = 0.09
    private const val LISTEN_TO_S = 0.30
    private const val LEVEL = 0.5
    private const val CLEAR = 4.0
    private const val WORST_FIT = 0.35
    private val LENGTH_S = FIRST_S + TONES.size * EVERY_S + 0.4

    internal fun wave(rate: Int): ShortArray {
        val out = ShortArray((LENGTH_S * rate).toInt())
        TONES.forEachIndexed { k, hz ->
            val start = ((FIRST_S + k * EVERY_S) * rate).toInt()
            for (i in 0 until (TONE_S * rate).toInt()) {
                val t = i.toDouble() / rate
                val edge = minOf(t / EDGE_S, (TONE_S - t) / EDGE_S, 1.0)
                out[start + i] = (LEVEL * edge * sin(2 * PI * hz * t) * Short.MAX_VALUE).toInt().toShort()
            }
        }
        return out
    }

    suspend fun measure(context: Context): Motor? = withContext(Dispatchers.Default) {
        val sensors = context.getSystemService(SensorManager::class.java) ?: return@withContext null
        val sensor = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return@withContext null
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return@withContext null
        val pcm = File(context.cacheDir, "motor_tune.pcm")
        val silence = File(context.cacheDir, "motor_tune.wav")
        val ogg = File(context.cacheDir, "motor_tune.ogg")
        val thread = HandlerThread("motor-tune").apply { start() }
        val heard = ArrayList<Pair<Long, FloatArray>>(8192)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                heard += event.timestamp to event.values.copyOf(3)
            }

            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
        }
        var player: MediaPlayer? = null
        try {
            val wave = wave(TransientBake.RATE)
            pcm.writeBytes(ByteBuffer.allocate(wave.size * 2).order(ByteOrder.LITTLE_ENDIAN).also { b -> wave.forEach(b::putShort) }.array())
            silence.writeBytes(silentWav(wave.size, TransientBake.RATE))
            if (!TransientBake.join(context, silence, pcm, ogg)) return@withContext null
            val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).setHapticChannelsMuted(false).build()
            player = MediaPlayer().apply {
                setAudioAttributes(attributes)
                setDataSource(ogg.absolutePath)
                prepare()
            }
            if (!sensors.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_FASTEST, Handler(thread.looper))) return@withContext null
            player.start()
            delay((LENGTH_S * 500).toLong())
            val clock = player.timestamp ?: return@withContext null
            val zero = clock.anchorSystemNanoTime - clock.anchorMediaTimeUs * 1000 + SystemClock.elapsedRealtimeNanos() - System.nanoTime()
            delay((LENGTH_S * 500).toLong() + 300)
            sensors.unregisterListener(listener)
            thread.quitSafely()
            thread.join(500)
            fit(heard.map { (at, v) -> Reading((at - zero) / 1e9, v[0], v[1], v[2]) })
        } finally {
            sensors.unregisterListener(listener)
            thread.quitSafely()
            runCatching { player?.release() }
            listOf(pcm, silence, ogg).forEach { it.delete() }
        }
    }

    private fun silentWav(samples: Int, rate: Int): ByteArray = ByteBuffer.allocate(44 + samples * 4).order(ByteOrder.LITTLE_ENDIAN).apply {
        put("RIFF".toByteArray()).putInt(36 + samples * 4).put("WAVE".toByteArray())
        put("fmt ".toByteArray()).putInt(16).putShort(1).putShort(2).putInt(rate).putInt(rate * 4).putShort(4).putShort(16)
        put("data".toByteArray()).putInt(samples * 4)
    }.array()

    private fun swing(readings: List<Reading>, hz: Double): Double {
        if (readings.size < 12) return 0.0
        var power = 0.0
        for (axis in listOf<(Reading) -> Float>({ it.x }, { it.y }, { it.z })) {
            val mean = readings.sumOf { axis(it).toDouble() } / readings.size
            var re = 0.0
            var im = 0.0
            for (r in readings) {
                val phase = 2 * PI * hz * r.seconds
                re += (axis(r) - mean) * cos(phase)
                im += (axis(r) - mean) * sin(phase)
            }
            power += (re * re + im * im) / readings.size / readings.size
        }
        return 2 * sqrt(power)
    }

    private fun response(hz: Double, f0: Double, q: Double): Double {
        val r = hz / f0
        return r * r / sqrt((1 - r * r).pow(2) + (r / q).pow(2))
    }

    internal fun fit(readings: List<Reading>): Motor? {
        if (readings.size < 500) return null
        val rate = (readings.size - 1) / (readings.last().seconds - readings.first().seconds)
        val quiet = readings.filter { it.seconds in 0.1..(FIRST_S - 0.1) }
        val points = TONES.mapIndexedNotNull { k, hz ->
            if (abs(hz - rate / 2) < 8 || abs(hz - rate) < 8) return@mapIndexedNotNull null
            val start = FIRST_S + k * EVERY_S
            hz.toDouble() to swing(readings.filter { it.seconds - start in LISTEN_FROM_S..LISTEN_TO_S }, hz.toDouble())
        }
        val top = points.maxOf { it.second }
        val noise = TONES.map { swing(quiet, it.toDouble()) }.average()
        if (top < CLEAR * noise || top <= 0) return null
        var best: Motor? = null
        var bestError = Double.MAX_VALUE
        var f0 = 110.0
        while (f0 <= 250.0) {
            var q = 2.0
            while (q <= 32.0) {
                val model = points.map { response(it.first, f0, q) }
                val gain = points.indices.sumOf { model[it] * points[it].second } / model.sumOf { it * it }
                val error = sqrt(points.indices.sumOf { (points[it].second - gain * model[it]).pow(2) } / points.sumOf { it.second * it.second })
                if (error < bestError) {
                    bestError = error
                    best = Motor(f0.toFloat(), q.toFloat())
                }
                q *= 1.12
            }
            f0 += 1.0
        }
        return best?.takeIf { bestError < WORST_FIT }
    }
}
