package com.sound.to.haptics.ui

import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.sound.to.haptics.haptics.timeline.PlayerClock
import com.sound.to.haptics.haptics.timeline.TimelinePlayer
import com.sound.to.haptics.settings.AppSettings
import com.sound.to.haptics.ui.apple.ApplePillButton
import com.sound.to.haptics.ui.apple.AppleSheet
import com.sound.to.haptics.ui.apple.AppleSlider
import com.sound.to.haptics.ui.theme.GlassAccentRed
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.launch


private const val BEAT_MS = 500
private const val FIRST_BEAT_MS = 250
private const val LOOP_MS = 5000
private const val CLICK_RATE = 44100

private fun clickTrack(dir: File): File {
    val file = File(dir, "sync_clicks.wav")
    if (file.length() > 44) return file
    val samples = CLICK_RATE * LOOP_MS / 1000
    val pcm = ShortArray(samples)
    var beat = FIRST_BEAT_MS
    while (beat < LOOP_MS) {
        val start = beat * CLICK_RATE / 1000
        for (i in 0 until CLICK_RATE / 50) {
            val t = i.toDouble() / CLICK_RATE
            pcm[start + i] = (0.8 * exp(-t * 180) * sin(2 * Math.PI * 1800 * t) * Short.MAX_VALUE).toInt().toShort()
        }
        beat += BEAT_MS
    }
    val data = ByteBuffer.allocate(44 + samples * 2).order(ByteOrder.LITTLE_ENDIAN)
    data.put("RIFF".toByteArray()).putInt(36 + samples * 2).put("WAVE".toByteArray())
    data.put("fmt ".toByteArray()).putInt(16).putShort(1).putShort(1).putInt(CLICK_RATE).putInt(CLICK_RATE * 2).putShort(2).putShort(16)
    data.put("data".toByteArray()).putInt(samples * 2)
    pcm.forEach { data.putShort(it) }
    file.writeBytes(data.array())
    return file
}

private val syncBeats = (FIRST_BEAT_MS until LOOP_MS step BEAT_MS).toList()

@Composable
fun SyncCalibrationSheet(visible: Boolean, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val settings by AppSettings.state.collectAsState()
    var flash by remember { mutableFloatStateOf(0f) }
    AppleSheet(visible = visible, onDismiss = onDismiss) {
        if (visible) {
            var clock by remember { mutableStateOf<PlayerClock?>(null) }
            DisposableEffect(Unit) {
                val engine = TimelinePlayer(context)
                val player = runCatching {
                    MediaPlayer().apply {
                        setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                        setDataSource(clickTrack(context.cacheDir).absolutePath)
                        isLooping = true
                        prepare()
                        start()
                    }
                }.getOrNull()
                clock = player?.let(::PlayerClock)?.also { engine.start(syncBeats, it) }
                onDispose {
                    clock = null
                    engine.stop()
                    runCatching { player?.release() }
                }
            }
            LaunchedEffect(clock) {
                val c = clock ?: return@LaunchedEffect
                while (true) {
                    withFrameNanos { }
                    flash = c.positionMs()?.let { pos ->
                        val since = ((pos - FIRST_BEAT_MS) % BEAT_MS + BEAT_MS) % BEAT_MS
                        (1f - since / 160f).coerceIn(0f, 1f)
                    } ?: 0f
                }
            }
        }
        Column(Modifier.padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Sync Calibration", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
            Spacer(Modifier.height(6.dp))
            Text(
                "A 5-second loop of clicks plays with a pulse and a flash. Slide until the pulse lands with the click you hear. Pause your music first.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(18.dp))
            Box(
                Modifier
                    .size(72.dp)
                    .background(GlassAccentRed.copy(alpha = 0.15f + 0.85f * flash), CircleShape),
            )
            Spacer(Modifier.height(18.dp))
            val ms = settings.hapticOffsetMs
            Text(
                when {
                    ms == 0 -> "In sync"
                    ms > 0 -> "Haptics $ms ms later"
                    else -> "Haptics ${-ms} ms earlier"
                },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(8.dp))
            AppleSlider(
                value = ms.toFloat(),
                onValueChange = { AppSettings.setHapticOffsetMs((it / 5f).roundToInt() * 5) },
                valueRange = -AppSettings.MAX_HAPTIC_OFFSET_MS.toFloat()..AppSettings.MAX_HAPTIC_OFFSET_MS.toFloat(),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(Modifier.fillMaxWidth()) {
                Text("Earlier", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                Text("Later", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ApplePillButton("Reset", onClick = { AppSettings.setHapticOffsetMs(0) }, filled = false, modifier = Modifier.weight(1f))
                ApplePillButton("Done", onClick = onDismiss, modifier = Modifier.weight(1f))
            }
        }
    }
}

fun hapticOffsetLabel(ms: Int): String = when {
    ms == 0 -> "Default"
    ms > 0 -> "+$ms ms"
    else -> "$ms ms"
}

class MotorTuneRow(val value: String, val subtitle: String, val running: Boolean, val failed: Boolean, val start: () -> Unit)

@Composable
fun rememberMotorTune(): MotorTuneRow {
    val context = LocalContext.current.applicationContext
    val settings by AppSettings.state.collectAsState()
    val scope = rememberCoroutineScope()
    var running by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }
    var failed by remember { mutableStateOf(false) }
    return MotorTuneRow(
        value = when {
            running -> "Measuring"
            settings.motorHz > 0f -> "${settings.motorHz.roundToInt()} Hz"
            else -> "Not tuned"
        },
        subtitle = note ?: "Lay the phone on a bed or cushion. It hums for 10 seconds and learns its own motor, so kicks and snares feel less alike.",
        running = running,
        failed = failed,
    ) {
        if (running) return@MotorTuneRow
        if (com.sound.to.haptics.settings.PlaybackActivity.isPlaying.value) {
            note = "Pause your music first, then tap again."
            return@MotorTuneRow
        }
        running = true
        note = null
        scope.launch {
            val motor = try {
                com.sound.to.haptics.haptics.timeline.MotorTune.measure(context)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            running = false
            failed = motor == null
            if (motor == null) note = "That didn't work. Lay the phone on something soft, keep it still and try again."
            else {
                AppSettings.setMotor(motor.hz, motor.q)
                note = "Done. Songs pick this up the next time you play them."
            }
        }
    }
}
