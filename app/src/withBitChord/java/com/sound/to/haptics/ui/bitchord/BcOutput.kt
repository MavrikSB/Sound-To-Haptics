package com.sound.to.haptics.ui.bitchord

import androidx.compose.foundation.interaction.collectIsPressedAsState
import com.sound.to.haptics.ui.apple.panelFrost
import android.content.Context
import android.media.AudioManager
import android.media.MediaCodecList
import android.media.MediaExtractor
import android.media.MediaFormat
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import com.sound.to.haptics.ui.apple.InOverlay
import com.sound.to.haptics.ui.apple.glassCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

private val ROW_SHAPE = RoundedCornerShape(16.dp)

@Composable
fun AudioOutputSheet(phoneName: String, bluetoothName: String?, phoneSelected: Boolean, onSelect: (phone: Boolean) -> Unit, onOpenPipeline: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Text(
            "Audio output",
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp, fontWeight = FontWeight.Bold),
            color = Color.White,
            modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 14.dp),
        )
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            OutputDeviceRow(Icons.Rounded.PhoneAndroid, phoneName, active = phoneSelected) { onSelect(true) }
            if (bluetoothName != null) {
                OutputDeviceRow(Icons.Rounded.Headphones, bluetoothName, active = !phoneSelected) { onSelect(false) }
            }
        }
        Spacer(Modifier.height(10.dp))
        OutputVolumeRow(routeKey = phoneSelected to bluetoothName)
        Spacer(Modifier.height(6.dp))
        AudioPipelineRow(onOpenPipeline)
    }
}

@Composable
private fun OutputDeviceRow(icon: ImageVector, name: String, active: Boolean, onSelect: () -> Unit) {
    val tap = rememberTap()
    Row(
        Modifier
            .fillMaxWidth()
            .clip(ROW_SHAPE)
            .background(Color.White.copy(alpha = if (active) 0.10f else 0.05f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, enabled = !active) { tap(); onSelect() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(Color.White.copy(alpha = if (active) 0.16f else 0.08f)), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = Color.White.copy(alpha = if (active) 1f else 0.7f), modifier = Modifier.size(21.dp))
        }
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            Text(
                name,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal),
                color = Color.White.copy(alpha = if (active) 1f else 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (active) {
                Spacer(Modifier.height(2.dp))
                Text("Playing here", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.55f))
            }
        }
        if (active) Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun OutputVolumeRow(routeKey: Any) {
    val context = LocalContext.current
    val audio = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val max = remember { audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var level by remember { mutableFloatStateOf(audio.getStreamVolume(AudioManager.STREAM_MUSIC) / max.toFloat()) }
    var dragging by remember { mutableStateOf(false) }
    LaunchedEffect(routeKey) {
        repeat(4) {
            if (!dragging) level = audio.getStreamVolume(AudioManager.STREAM_MUSIC) / max.toFloat()
            delay(250)
        }
    }
    Row(
        Modifier.fillMaxWidth().clip(ROW_SHAPE).background(Color.White.copy(alpha = 0.05f)).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(if (level > 0f) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff, contentDescription = null, tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        ThinSlider(
            value = level,
            onValueChange = { v ->
                dragging = true
                level = v
                runCatching { audio.setStreamVolume(AudioManager.STREAM_MUSIC, (v * max).roundToInt(), 0) }
            },
            onValueChangeFinished = { dragging = false },
            idleHeight = 6.dp,
            activeHeight = 10.dp,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun AudioPipelineRow(onClick: () -> Unit) {
    val tap = rememberTap()
    val context = LocalContext.current
    val outRate = remember { outputSampleRate(context) }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(ROW_SHAPE)
            .background(Color.White.copy(alpha = 0.05f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { tap(); onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.08f)), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            Text("Audio Pipeline", style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.85f), maxLines = 1)
            Spacer(Modifier.height(2.dp))
            Text("16-bit PCM" + (outRate?.let { " · " + rateText(it) } ?: ""), style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.55f), maxLines = 1)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = Color.White.copy(alpha = 0.35f), modifier = Modifier.size(20.dp))
    }
}

private class TrackFacts(
    val codec: String,
    val sampleRateHz: Int?,
    val channels: Int?,
    val bitrateKbps: Int?,
    val decoder: String?,
)

private fun readFacts(file: File?): TrackFacts? {
    if (file == null || !file.isFile) return null
    val extractor = MediaExtractor()
    return try {
        extractor.setDataSource(file.absolutePath)
        val format = (0 until extractor.trackCount).map { extractor.getTrackFormat(it) }
            .firstOrNull { it.getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true } ?: return null
        val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
        val rate = format.takeIf { it.containsKey(MediaFormat.KEY_SAMPLE_RATE) }?.getInteger(MediaFormat.KEY_SAMPLE_RATE)
        val channels = format.takeIf { it.containsKey(MediaFormat.KEY_CHANNEL_COUNT) }?.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
        val durationUs = format.takeIf { it.containsKey(MediaFormat.KEY_DURATION) }?.getLong(MediaFormat.KEY_DURATION)
        val kbps = durationUs?.takeIf { it > 0 }?.let { (file.length() * 8_000L / it).toInt() }
        val decoder = runCatching {
            val codecs = MediaCodecList(MediaCodecList.REGULAR_CODECS)
            codecs.findDecoderForFormat(format)
                ?: codecs.codecInfos.firstOrNull { info -> !info.isEncoder && info.supportedTypes.any { it.equals(mime, ignoreCase = true) } }?.name
        }.getOrNull()
        val codec = when {
            mime.endsWith("opus") -> "Opus"
            mime.endsWith("vorbis") -> "Vorbis"
            mime.endsWith("flac") -> "FLAC"
            mime.endsWith("mp4a-latm") -> "AAC"
            else -> mime.removePrefix("audio/").uppercase(Locale.ROOT)
        }
        TrackFacts(codec, rate, channels, kbps, decoder)
    } catch (_: Exception) {
        null
    } finally {
        extractor.release()
    }
}

private fun outputSampleRate(context: Context): Int? =
    (context.getSystemService(Context.AUDIO_SERVICE) as AudioManager)
        .getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)?.toIntOrNull()

internal fun sourcePcmKbps(bits: String?, rate: String?): Int? {
    val depth = bits?.removeSuffix("-bit")?.toIntOrNull() ?: return null
    val khz = rate?.removeSuffix(" kHz")?.toDoubleOrNull() ?: return null
    return (khz * depth * 2).toInt()
}

private fun rateText(hz: Int): String = "${"%.1f".format(Locale.ROOT, hz / 1000f).removeSuffix(".0")} kHz"

@Composable
fun AudioPipelineCard(
    file: File?,
    isPlaying: Boolean,
    outputName: String,
    bluetoothMusic: Boolean,
    onDismiss: () -> Unit,
    sourceFormat: String? = null,
    levels: com.sound.to.haptics.bitchord.data.TrackLevels? = null,
    routed: android.media.AudioDeviceInfo? = null,
) {
    val context = LocalContext.current
    val settings = com.sound.to.haptics.settings.AppSettings.state.collectAsState().value
    val parts = sourceFormat?.split(" · ").orEmpty()
    val sourceKbps = parts.firstNotNullOfOrNull { Regex("""^(\d+) kbps$""").find(it)?.groupValues?.get(1)?.toIntOrNull() }
    val sourceBits = parts.firstOrNull { it.endsWith("-bit") }
    val sourceRate = parts.firstOrNull { it.endsWith(" kHz") }
    val sourceName = parts.drop(1).lastOrNull { !it.endsWith(" kbps") && !it.endsWith("-bit") && !it.endsWith(" kHz") }
    val facts by produceState<TrackFacts?>(null, file) { value = withContext(Dispatchers.IO) { readFacts(file) } }
    val outRate = remember { outputSampleRate(context) }

    val flowAlpha by animateFloatAsState(if (isPlaying) 1f else 0f, tween(if (isPlaying) 450 else 320, easing = if (isPlaying) androidx.compose.animation.core.LinearOutSlowInEasing else androidx.compose.animation.core.FastOutLinearInEasing), label = "pipelineFlow")
    var pulse by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying) {
        if (!isPlaying) { pulse = 0f; return@LaunchedEffect }
        val anim = Animatable(0f)
        while (isActive) {
            anim.snapTo(0f)
            anim.animateTo(1f, tween(2400, easing = LinearEasing)) { pulse = value }
        }
    }
    val done = remember { MutableInteractionSource() }
    val donePressed by done.collectIsPressedAsState()
    val stageRadius = with(androidx.compose.ui.platform.LocalDensity.current) { 24.dp.toPx() }
    val eqPreset = remember(settings.eqPreset) {
        settings.eqPreset.takeIf { it >= 0 }?.let { com.sound.to.haptics.settings.SessionEffects.info(context, 0)?.presets?.getOrNull(it) }
    }
    var column by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val centers = remember { mutableStateMapOf<Int, Offset>() }

    InOverlay { com.sound.to.haptics.ui.apple.PlayerStyle {
        BackHandler(onBack = onDismiss)
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.4f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            Column(Modifier.width(320.dp).pointerInput(Unit) {}.panelFrost(RoundedCornerShape(14.dp), 0.80f)) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 19.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Audio Pipeline", style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, fontWeight = FontWeight.W600), color = Color.White, textAlign = TextAlign.Center)
                    Text(
                        "Live signal path, decoder to output",
                        modifier = Modifier.padding(top = 4.dp),
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 17.sp),
                        color = Color.White.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center,
                    )
                }
                Box(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                    Spacer(Modifier.matchParentSize().drawBehind { drawSignalFlow(centers, flowAlpha, pulse, stageRadius) })
                    Column(Modifier.fillMaxWidth().onGloballyPositioned { column = it }) {
                        val f = facts
                        val inRate = f?.sampleRateHz
                        val activation: (Int) -> Float = { stageActivation(it, pulse, flowAlpha, centers, stageRadius) }
                        PipelineRule()
                        PipelineSection(0, Icons.AutoMirrored.Rounded.InsertDriveFile, "Track Info", column, centers, activation) {
                            PipelineRow("Source", if (sourceFormat == null) "Local Storage" else sourceName ?: "YouTube Music")
                            PipelineRow("Format", parts.firstOrNull() ?: f?.codec ?: "—")
                            PipelineRow("Bit Depth", sourceBits ?: "—")
                            PipelineRow("Sample Rate", sourceRate ?: if (parts.firstOrNull() == "Opus") "48 kHz" else if (sourceFormat == null) inRate?.let(::rateText) ?: "—" else "—")
                            PipelineRow("Bitrate", (sourceKbps ?: f?.bitrateKbps?.takeIf { sourceFormat == null })?.let { "$it kbps" } ?: "—")
                            PipelineRow("PCM Data Rate", sourcePcmKbps(sourceBits, sourceRate)?.let { "$it kbps" } ?: "—")
                            PipelineRow("Channels", when (f?.channels) { 2, 3 -> "Stereo"; 1 -> "Mono"; null -> "—"; else -> "${f.channels}" })
                        }
                        PipelineRule()
                        PipelineSection(1, Icons.Rounded.Memory, "Decoder", column, centers, activation) {
                            PipelineRow("Decoder Name", f?.decoder ?: "—")
                            PipelineRow("Format", "16-bit PCM")
                        }
                        PipelineRule()
                        PipelineSection(2, Icons.Rounded.Tune, "Resampler", column, centers, activation) {
                            PipelineRow("I/O Rate", "${inRate?.let(::rateText) ?: "—"} → ${outRate?.let(::rateText) ?: "—"}")
                            val known = inRate != null && outRate != null
                            val pass = known && inRate == outRate
                            PipelineRow("Type", if (!known) "—" else if (pass) "None" else "Resampler")
                            PipelineRow("Cutoff", "—")
                            PipelineRow("Quality", if (!known) "—" else if (pass) "Passthrough" else "Resampled")
                        }
                        PipelineRule()
                        PipelineSection(3, Icons.Rounded.GraphicEq, "DSP", column, centers, activation) {
                            PipelineRow("PCM Format", "PCM16")
                            PipelineRow("Sample Rate", inRate?.let(::rateText) ?: "—")
                            PipelineRow("Gain", if (!settings.loudnessNormalization) "Off" else levels?.let { "%+.1f dB".format(Locale.ROOT, it.gainDb()) } ?: "—")
                            PipelineRow("Measured", levels?.lufs?.let { "%+.1f LUFS".format(Locale.ROOT, it) } ?: "—")
                            PipelineRow("EQ Preset", if (!settings.eqEnabled) "Flat" else eqPreset ?: "Custom")
                            PipelineRow("Stereo Expand", if (settings.spatialAudio) "On" else "100%")
                            PipelineRow("Buffers", "—")
                            PipelineRow("Output API", "MediaPlayer")
                            PipelineRow("Bit-exact", "No — re-encoded with the haptic channel")
                        }
                        PipelineRule()
                        PipelineSection(4, Icons.AutoMirrored.Rounded.VolumeUp, "Output Device", column, centers, activation) {
                            val external = com.sound.to.haptics.BluetoothRoute.external(routed)
                            val offRoute = bluetoothMusic && external == false
                            PipelineRow("Device Name", if (offRoute || !bluetoothMusic && external != true) android.os.Build.MODEL else outputName)
                            PipelineRow(
                                "Route",
                                when {
                                    routed == null -> if (bluetoothMusic) "BLUETOOTH" else "PHONE"
                                    com.sound.to.haptics.settings.OutputDevices.isBluetooth(routed) -> "BLUETOOTH"
                                    com.sound.to.haptics.settings.OutputDevices.isUsb(routed) -> "USB"
                                    routed.type == android.media.AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "PHONE"
                                    routed.type == android.media.AudioDeviceInfo.TYPE_WIRED_HEADPHONES || routed.type == android.media.AudioDeviceInfo.TYPE_WIRED_HEADSET -> "WIRED"
                                    else -> "OTHER"
                                },
                            )
                            PipelineRow("Transport", "AudioTrack")
                            PipelineRow("Direct", "Not Supported (Mixed Path)")
                            PipelineRow("AudioTrack", inRate?.let { "PCM16 / ${rateText(it)}" } ?: "PCM16")
                            outRate?.let { PipelineRow("System", "AudioFlinger Mixer ${rateText(it)}") }
                            if (routed != null && com.sound.to.haptics.settings.OutputDevices.isBluetooth(routed)) {
                                PipelineRow("Bluetooth", if (routed.type == android.media.AudioDeviceInfo.TYPE_BLUETOOTH_A2DP) "A2DP" else "LE Audio")
                                PipelineRow("Codec", "System Managed")
                            }
                            if (offRoute) PipelineRow("Fallback", "Android moved the music off $outputName")
                        }
                    }
                }
                Box(Modifier.fillMaxWidth().height(0.5.dp).background(Color.White.copy(alpha = 0.14f)))
                Box(Modifier.fillMaxWidth().height(44.dp).background(if (donePressed) Color.White.copy(alpha = 0.09f) else Color.Transparent).clickable(interactionSource = done, indication = null, onClick = onDismiss), contentAlignment = Alignment.Center) {
                    Text("Done", fontSize = 17.sp, fontWeight = FontWeight.W600, color = Color.White)
                }
            }
        }
    } }
}

private fun DrawScope.drawSignalFlow(
    stageCenters: Map<Int, Offset>,
    flowAlpha: Float,
    pulseProgress: Float,
    interactionRadiusPx: Float,
) {
    if (stageCenters.size < 5) return

    val p0 = stageCenters[0] ?: return
    val p1 = stageCenters[1] ?: return
    val p2 = stageCenters[2] ?: return
    val p3 = stageCenters[3] ?: return
    val p4 = stageCenters[4] ?: return

    val xCenter = p0.x
    val y0 = p0.y
    val y4 = p4.y
    val totalHeight = y4 - y0
    if (totalHeight <= 0f) return

    val currentFlowAlpha = flowAlpha
    val currentProgress = pulseProgress
    val stagePoints = listOf(p0, p1, p2, p3, p4)
    val nodeRadius = 11.5.dp.toPx()
    val busAlpha = if (currentFlowAlpha > 0f) 0.22f + 0.06f * currentFlowAlpha else 0.18f
    val busStroke = 2.dp.toPx()

    for (i in 0 until stagePoints.size - 1) {
        val yStart = stagePoints[i].y + nodeRadius
        val yEnd = stagePoints[i + 1].y - nodeRadius
        if (yEnd > yStart) {
            drawLine(
                color = Color.White.copy(alpha = busAlpha),
                start = Offset(xCenter, yStart),
                end = Offset(xCenter, yEnd),
                strokeWidth = busStroke,
                cap = StrokeCap.Butt,
            )
            if (currentFlowAlpha > 0f) {
                drawLine(
                    color = Color.White.copy(alpha = 0.05f * currentFlowAlpha),
                    start = Offset(xCenter, yStart),
                    end = Offset(xCenter, yEnd),
                    strokeWidth = 4.5.dp.toPx(),
                    cap = StrokeCap.Butt,
                )
            }
        }
    }
    if (currentFlowAlpha > 0f && currentProgress <= 0.95f) {
        val pulseVisibility = if (currentProgress <= 0.85f) {
            1f
        } else {
            (1f - (currentProgress - 0.85f) / 0.10f).coerceIn(0f, 1f)
        } * currentFlowAlpha

        if (pulseVisibility > 0.01f) {
            val s = (currentProgress / 0.85f).coerceIn(0f, 1f)
            val yPulse = y0 + s * totalHeight

            val tailLength = 38.dp.toPx()
            val leadLength = 8.dp.toPx()

            for (i in 0 until stagePoints.size - 1) {
                val yStart = stagePoints[i].y + nodeRadius
                val yEnd = stagePoints[i + 1].y - nodeRadius
                if (yEnd <= yStart) continue

                val pStart = max(yStart, yPulse - tailLength)
                val pEnd = min(yEnd, yPulse + leadLength)

                if (pEnd > pStart) {
                    val haloBrush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.60f to Color.White.copy(alpha = 0.14f * pulseVisibility),
                            0.88f to Color.White.copy(alpha = 0.28f * pulseVisibility),
                            1.0f to Color.Transparent,
                        ),
                        startY = yPulse - tailLength,
                        endY = yPulse + leadLength,
                    )
                    drawLine(
                        brush = haloBrush,
                        start = Offset(xCenter, pStart),
                        end = Offset(xCenter, pEnd),
                        strokeWidth = 6.dp.toPx(),
                        cap = StrokeCap.Butt,
                    )
                    val coreBrush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.50f to Color.White.copy(alpha = 0.45f * pulseVisibility),
                            0.86f to Color.White.copy(alpha = 0.98f * pulseVisibility),
                            1.0f to Color.Transparent,
                        ),
                        startY = yPulse - tailLength,
                        endY = yPulse + leadLength,
                    )
                    drawLine(
                        brush = coreBrush,
                        start = Offset(xCenter, pStart),
                        end = Offset(xCenter, pEnd),
                        strokeWidth = 2.25.dp.toPx(),
                        cap = StrokeCap.Butt,
                    )
                    if (yPulse in yStart..yEnd) {
                        val headCenter = Offset(xCenter, yPulse)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.35f * pulseVisibility),
                                    Color.Transparent,
                                ),
                                center = headCenter,
                                radius = 7.dp.toPx(),
                            ),
                            radius = 7.dp.toPx(),
                            center = headCenter,
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.98f * pulseVisibility),
                            radius = 1.75.dp.toPx(),
                            center = headCenter,
                        )
                    }
                }
            }
        }
    }
    for (i in stagePoints.indices) {
        val stageCenter = Offset(xCenter, stagePoints[i].y)
        val act = stageActivation(i, currentProgress, currentFlowAlpha, stageCenters, interactionRadiusPx)
        drawCircle(
            color = Color(0xFF131315),
            radius = nodeRadius,
            center = stageCenter,
        )
        val haloAlpha = 0.10f + 0.24f * act * currentFlowAlpha
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to Color.White.copy(alpha = haloAlpha * 0.40f),
                    0.45f to Color.White.copy(alpha = haloAlpha),
                    1.0f to Color.Transparent,
                ),
                center = stageCenter,
                radius = nodeRadius + 5.dp.toPx(),
            ),
            radius = nodeRadius + 5.dp.toPx(),
            center = stageCenter,
        )
        if (currentFlowAlpha > 0f && act > 0.02f) {
            drawCircle(
                color = Color.White.copy(alpha = 0.20f * act * currentFlowAlpha),
                radius = nodeRadius + 1.2.dp.toPx(),
                center = stageCenter,
                style = Stroke(width = 2.dp.toPx()),
            )
        }
        val ringAlpha = (0.35f + 0.55f * act * currentFlowAlpha).coerceIn(0f, 1f)
        drawCircle(
            color = Color.White.copy(alpha = ringAlpha),
            radius = nodeRadius,
            center = stageCenter,
            style = Stroke(width = 1.dp.toPx()),
        )
        if (currentFlowAlpha > 0f && act > 0.05f) {
            drawCircle(
                color = Color.White.copy(alpha = 0.60f * act * currentFlowAlpha),
                radius = nodeRadius,
                center = stageCenter,
                style = Stroke(width = 1.5.dp.toPx()),
            )
        }
    }
}

private fun stageActivation(
    stageIndex: Int,
    progress: Float,
    flowAlpha: Float,
    stageCenters: Map<Int, Offset>,
    interactionRadiusPx: Float,
): Float {
    if (flowAlpha <= 0.001f || stageCenters.size < 5) return 0f
    val p0 = stageCenters[0] ?: return 0f
    val p4 = stageCenters[4] ?: return 0f
    val totalHeight = p4.y - p0.y
    if (totalHeight <= 0f) return 0f

    val targetY = stageCenters[stageIndex]?.y ?: return 0f

    val yPulse = if (progress <= 0.85f) {
        val s = (progress / 0.85f).coerceIn(0f, 1f)
        p0.y + s * totalHeight
    } else {
        p4.y
    }

    val dy = abs(yPulse - targetY)
    if (dy > interactionRadiusPx) return 0f

    val p = 1f - (dy / interactionRadiusPx)
    val raw = (0.5f - 0.5f * kotlin.math.cos(p * Math.PI.toFloat())).coerceIn(0f, 1f)

    val absorption = if (stageIndex == 4 && progress > 0.85f) {
        if (progress >= 0.95f) 0f else 1f - ((progress - 0.85f) / 0.10f)
    } else 1f

    return (raw * absorption * flowAlpha).coerceIn(0f, 1f)
}

@Composable
private fun PipelineSection(
    index: Int,
    icon: ImageVector,
    title: String,
    column: LayoutCoordinates?,
    centers: MutableMap<Int, Offset>,
    activation: (Int) -> Float,
    content: @Composable () -> Unit,
) {
    Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 16.dp, top = 12.dp, bottom = 12.dp)) {
        Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
            Icon(
                icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(15.dp).onGloballyPositioned { c ->
                    val parent = column ?: return@onGloballyPositioned
                    if (!c.isAttached || !parent.isAttached) return@onGloballyPositioned
                    val center = parent.localPositionOf(c, Offset(c.size.width / 2f, c.size.height / 2f))
                    if (centers[index] != center) centers[index] = center
                }.graphicsLayer { alpha = 0.8f + 0.2f * activation(index) },
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title.uppercase(Locale.ROOT),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp, fontWeight = FontWeight.W600, letterSpacing = 0.5.sp),
                color = Color.White,
                modifier = Modifier.padding(top = 3.dp).graphicsLayer { alpha = 0.65f + 0.32f * activation(index) },
            )
            Spacer(Modifier.height(7.dp))
            content()
        }
    }
}

@Composable
private fun PipelineRow(label: String, value: String) {
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = Color.White)) { append("$label: ") }
            withStyle(SpanStyle(fontWeight = FontWeight.Normal, color = Color.White.copy(alpha = 0.82f))) { append(value) }
        },
        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp, lineHeight = 17.sp),
        modifier = Modifier.padding(vertical = 1.dp),
    )
}

@Composable
private fun PipelineRule() {
    Box(Modifier.padding(start = 52.dp, end = 16.dp).fillMaxWidth().height(0.5.dp).background(Color.White.copy(alpha = 0.14f)))
}
