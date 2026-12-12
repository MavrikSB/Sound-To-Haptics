package com.sound.to.haptics.ui

import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sound.to.haptics.haptics.timeline.HapticTimeline
import com.sound.to.haptics.haptics.timeline.PcLink
import com.sound.to.haptics.haptics.timeline.PcPrompt
import com.sound.to.haptics.haptics.timeline.PlayerClock
import com.sound.to.haptics.haptics.timeline.TimelinePlayer
import com.sound.to.haptics.settings.AppSettings
import com.sound.to.haptics.ui.apple.AlertAction
import com.sound.to.haptics.ui.apple.AlertHeader
import com.sound.to.haptics.ui.apple.AlertRule
import com.sound.to.haptics.ui.apple.AlertShell
import com.sound.to.haptics.ui.apple.AppleDivider
import com.sound.to.haptics.ui.apple.ApplePillButton
import com.sound.to.haptics.ui.apple.AppleRow
import com.sound.to.haptics.ui.apple.AppleSheet
import com.sound.to.haptics.ui.apple.AppleSlider
import com.sound.to.haptics.ui.apple.AppleSpinner
import com.sound.to.haptics.ui.theme.GlassAccentRed
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.launch

@Composable
fun PcPromptHost() {
    val state by PcPrompt.state.collectAsState()
    PcConnectSheet(
        visible = state == PcPrompt.State.CONNECT,
        onDismiss = PcPrompt::dismiss,
        onConnected = PcPrompt::connected,
    )
    if (state == PcPrompt.State.MISSING) {
        AlertShell(onDismiss = PcPrompt::dismiss) { close ->
            AlertHeader(
                "No PC Connected",
                "PC Transient detection needs the Sound To Haptics PC app running on a computer on the same Wi-Fi.",
            )
            AlertRule()
            AlertAction("Connect to a PC", emphasised = true, onClick = { close(PcPrompt::connect) })
            AlertRule()
            AlertAction("Use On-device Detection", emphasised = false, onClick = { close(PcPrompt::useOnDevice) })
            AlertRule()
            AlertAction("Use Continuous", emphasised = false, onClick = { close(PcPrompt::useContinuous) })
            AlertRule()
            AlertAction("Cancel", emphasised = false, onClick = { close(PcPrompt::dismiss) })
        }
    }
}

@Composable
fun PcConnectSheet(visible: Boolean, onDismiss: () -> Unit, onConnected: () -> Unit) {
    if (!visible) return
    val scope = rememberCoroutineScope()
    var found by remember { mutableStateOf<List<PcLink.Pc>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var host by remember { mutableStateOf(AppSettings.state.value.pcHost) }
    var code by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    suspend fun search() {
        searching = true
        found = runCatching { PcLink.discover() }.getOrDefault(emptyList())
        if (host.isBlank()) found.firstOrNull()?.let { host = it.host }
        searching = false
    }
    LaunchedEffect(Unit) { search() }
    AlertShell(onDismiss = onDismiss) { close ->
        val ink = MaterialTheme.colorScheme.onSurface
        AlertHeader("Connect to Your PC", "Open Sound To Haptics PC on a computer on the same Wi-Fi, then enter the 6-digit code it shows.")
        Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (searching) "Looking for PCs…" else if (found.isEmpty()) "No PCs found yet" else "Found on this network",
                    fontSize = 13.sp,
                    color = ink.copy(alpha = 0.6f),
                    modifier = Modifier.weight(1f),
                )
                if (searching) {
                    AppleSpinner(ink.copy(alpha = 0.6f), Modifier.size(14.dp))
                } else {
                    Text("Search Again", fontSize = 13.sp, color = GlassAccentRed, modifier = Modifier.clickable { scope.launch { search() } }.padding(4.dp))
                }
            }
            found.forEach { pc ->
                Row(Modifier.fillMaxWidth().clickable { host = pc.host }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(pc.name, fontSize = 15.sp, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(pc.host, fontSize = 13.sp, color = ink.copy(alpha = 0.6f))
                    }
                    if (host == pc.host) Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = GlassAccentRed, modifier = Modifier.size(18.dp))
                }
            }
            UnderlineField("PC address", host, { host = it.trim() }, "192.168.1.20", KeyboardType.Uri, ImeAction.Next)
            UnderlineField("Pairing code", code, { v -> code = v.filter(Char::isDigit).take(6) }, "6-digit code", KeyboardType.NumberPassword, ImeAction.Done)
            status?.let { Text(it, fontSize = 13.sp, lineHeight = 17.sp, color = Color(0xFFFF3B30), modifier = Modifier.padding(top = 10.dp)) }
        }
        AlertRule()
        Row(Modifier.height(44.dp)) {
            Box(Modifier.weight(1f)) { AlertAction("Cancel", emphasised = false, onClick = { close(onDismiss) }) }
            Box(Modifier.width(0.5.dp).fillMaxHeight().background(ink.copy(alpha = 0.14f)))
            Box(Modifier.weight(1f)) {
                AlertAction(
                    if (busy) "Connecting…" else "Connect",
                    emphasised = true,
                    enabled = !busy && host.isNotBlank() && code.length == 6,
                    onClick = {
                        busy = true
                        status = null
                        scope.launch {
                            val port = found.firstOrNull { it.host == host }?.port ?: PcLink.PORT
                            val result = runCatching { PcLink.pair(host, port, code) }
                            busy = false
                            result.onSuccess { close(onConnected) }.onFailure { e ->
                                status = when (e) {
                                    is PcLink.Unavailable -> "Couldn't reach a PC at $host. Check it's on the same Wi-Fi and the PC app is open."
                                    else -> e.message ?: "Pairing failed."
                                }
                            }
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun UnderlineField(label: String, value: String, onValueChange: (String) -> Unit, placeholder: String, keyboard: KeyboardType, ime: ImeAction) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val ink = MaterialTheme.colorScheme.onSurface
    Column(Modifier.fillMaxWidth().padding(top = 14.dp)) {
        Text(label, fontSize = 13.sp, color = ink.copy(alpha = 0.6f))
        Box(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 6.dp)) {
            if (value.isEmpty()) Text(placeholder, fontSize = 17.sp, color = ink.copy(alpha = 0.3f))
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(fontSize = 17.sp, color = ink),
                cursorBrush = SolidColor(GlassAccentRed),
                keyboardOptions = KeyboardOptions(keyboardType = keyboard, imeAction = ime),
                interactionSource = interaction,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Box(Modifier.fillMaxWidth().height(if (focused) 1.dp else 0.5.dp).background(if (focused) GlassAccentRed else ink.copy(alpha = 0.3f)))
    }
}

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

private val syncBeats = HapticTimeline(
    durationMs = LOOP_MS,
    source = HapticTimeline.SOURCE_DEVICE,
    events = (FIRST_BEAT_MS until LOOP_MS step BEAT_MS).map { HapticTimeline.Event(it, HapticTimeline.Kind.KICK, 1f, 1f) },
    textures = emptyList(),
)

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
                clock = player?.let(::PlayerClock)?.also {
                    TimelinePlayer.exclusive(engine)
                    engine.start(syncBeats, it)
                }
                onDispose {
                    clock = null
                    engine.stop()
                    TimelinePlayer.exclusive(null)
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
                valueRange = -100f..100f,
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

@Composable
fun TransientSettingsGroups(settings: com.sound.to.haptics.settings.AppSettingsState) {
    var pcSheet by remember { mutableStateOf(false) }
    var syncSheet by remember { mutableStateOf(false) }
    val pc = settings.transientSource == com.sound.to.haptics.settings.TransientSource.PC
    com.sound.to.haptics.ui.apple.AppleGroup(
        header = "Transient Detection",
        footer = if (pc) "Songs are sent to your PC, split into stems by AI, and the haptic timeline comes back to this phone." else "Songs are analysed on this phone while they convert.",
    ) {
        com.sound.to.haptics.settings.TransientSource.entries.forEachIndexed { i, source ->
            if (i > 0) AppleDivider(inset = 16.dp)
            com.sound.to.haptics.ui.apple.AppleCheckRow(
                source.label,
                settings.transientSource == source,
                onClick = { AppSettings.setTransientSource(source) },
                subtitle = source.description,
            )
        }
        if (pc) {
            AppleDivider(inset = 16.dp)
            AppleRow(
                "PC",
                icon = Icons.Rounded.Computer,
                value = settings.pcName.takeIf { settings.pcToken.isNotBlank() } ?: "Not connected",
                onClick = { pcSheet = true },
            )
        }
    }
    com.sound.to.haptics.ui.apple.AppleGroup(header = "Sync", footer = "Line up the vibration with what you hear, especially on Bluetooth.") {
        AppleRow(
            "Sync Calibration",
            icon = Icons.Rounded.Timer,
            value = hapticOffsetLabel(settings.hapticOffsetMs),
            onClick = { syncSheet = true },
        )
    }
    HapticsModeGroup()
    PcConnectSheet(pcSheet, onDismiss = { pcSheet = false }, onConnected = { pcSheet = false })
    SyncCalibrationSheet(syncSheet, onDismiss = { syncSheet = false })
}

@Composable
fun HapticsModeGroup() {
    val settings by AppSettings.state.collectAsState()
    com.sound.to.haptics.ui.apple.AppleGroup(header = "Haptics", footer = "Choose what you feel while a song plays.") {
        com.sound.to.haptics.settings.HapticsMode.entries.forEachIndexed { i, mode ->
            if (i > 0) AppleDivider(inset = 16.dp)
            com.sound.to.haptics.ui.apple.AppleCheckRow(
                mode.label,
                settings.hapticsMode == mode,
                onClick = { AppSettings.setHapticsMode(mode) },
                subtitle = mode.description,
            )
        }
    }
}
