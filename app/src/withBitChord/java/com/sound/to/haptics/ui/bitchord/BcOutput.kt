package com.sound.to.haptics.ui.bitchord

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
        val decoder = runCatching { MediaCodecList(MediaCodecList.REGULAR_CODECS).findDecoderForFormat(format) }.getOrNull()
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

private fun rateText(hz: Int): String = "${"%.1f".format(Locale.ROOT, hz / 1000f).removeSuffix(".0")} kHz"

@Composable
fun AudioPipelineCard(
    file: File?,
    isPlaying: Boolean,
    transientPlaying: Boolean,
    intensity: Float,
    outputName: String,
    bluetoothMusic: Boolean,
    onDismiss: () -> Unit,
    sourceFormat: String? = null,
) {
    val context = LocalContext.current
    val sourceCodec = sourceFormat?.substringBefore(" · ")?.takeIf { it.isNotBlank() }
    val sourceKbps = sourceFormat?.substringAfter(" · ", "")?.removeSuffix(" kbps")?.toIntOrNull()
    val facts by produceState<TrackFacts?>(null, file) { value = withContext(Dispatchers.IO) { readFacts(file) } }
    val outRate = remember { outputSampleRate(context) }

    val flowAlpha by animateFloatAsState(if (isPlaying) 1f else 0f, tween(if (isPlaying) 450 else 320), label = "pipelineFlow")
    var pulse by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying) {
        if (!isPlaying) { pulse = 0f; return@LaunchedEffect }
        val anim = Animatable(0f)
        while (isActive) {
            anim.snapTo(0f)
            anim.animateTo(1f, tween(2400, easing = LinearEasing)) { pulse = value }
        }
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
            Column(Modifier.widthIn(max = 420.dp).fillMaxWidth(0.88f).heightIn(max = 640.dp).pointerInput(Unit) {}.glassCard(28)) {
                Column(Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Audio Pipeline", style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, fontWeight = FontWeight.W600), color = Color.White)
                    Spacer(Modifier.height(4.dp))
                    Text("Live signal path, decoder to output", fontSize = 15.sp, color = Color.White.copy(alpha = 0.75f), textAlign = TextAlign.Center)
                }
                Box(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                    Spacer(Modifier.matchParentSize().drawBehind { drawSignalFlow(centers, flowAlpha, pulse) })
                    Column(Modifier.fillMaxWidth().onGloballyPositioned { column = it }) {
                        val f = facts
                        val inRate = f?.sampleRateHz
                        PipelineRule()
                        PipelineSection(0, Icons.AutoMirrored.Rounded.InsertDriveFile, "Track info", column, centers) {
                            PipelineRow("Source", if (sourceFormat != null) "YouTube Music" else "Haptic track on this phone")
                            PipelineRow("Format", sourceCodec ?: f?.codec ?: "—")
                            PipelineRow("Sample Rate", inRate?.let(::rateText) ?: "—")
                            PipelineRow("Bitrate", sourceKbps?.let { "$it kbps" } ?: if (sourceFormat == null) f?.bitrateKbps?.let { "$it kbps" } ?: "—" else "—")
                            if (sourceFormat != null) PipelineRow("Haptic File", listOfNotNull(f?.codec, inRate?.let(::rateText)).joinToString(" · ").ifBlank { "—" })
                            PipelineRow("Channels", when (f?.channels) { 3 -> "Stereo + haptic"; 2 -> "Stereo"; 1 -> "Mono"; null -> "—"; else -> "${f.channels}" })
                        }
                        PipelineRule()
                        PipelineSection(1, Icons.Rounded.Memory, "Decoder", column, centers) {
                            PipelineRow("Decoder Name", f?.decoder ?: "—")
                            PipelineRow("Format", "16-bit PCM")
                        }
                        PipelineRule()
                        PipelineSection(2, Icons.Rounded.Tune, "Resampler", column, centers) {
                            PipelineRow("I/O Rate", "${inRate?.let(::rateText) ?: "—"} → ${outRate?.let(::rateText) ?: "—"}")
                            val pass = inRate != null && inRate == outRate
                            PipelineRow("Type", if (pass) "None" else "Android resampler")
                            PipelineRow("Quality", if (pass) "Passthrough" else "System")
                        }
                        PipelineRule()
                        PipelineSection(3, Icons.Rounded.Vibration, "DSP", column, centers) {
                            PipelineRow("Haptics", if (transientPlaying) "Transient · drums and bass" else "Continuous")
                            PipelineRow("Haptic Channel", "Centre channel → vibration motor")
                            PipelineRow("Intensity", "${(intensity * 100).roundToInt()}%")
                        }
                        PipelineRule()
                        PipelineSection(4, if (bluetoothMusic) Icons.Rounded.Headphones else Icons.Rounded.Speaker, "Output", column, centers) {
                            PipelineRow("Device", outputName)
                            PipelineRow("Route", if (bluetoothMusic) "Music on Bluetooth, haptics on this phone" else "Music and haptics on this phone")
                            PipelineRow("Sample Rate", outRate?.let(::rateText) ?: "—")
                        }
                    }
                }
                Box(Modifier.fillMaxWidth().height(0.5.dp).background(Color.White.copy(alpha = 0.14f)))
                Box(Modifier.fillMaxWidth().height(56.dp).clickable(onClick = onDismiss), contentAlignment = Alignment.Center) {
                    Text("Done", fontSize = 17.sp, fontWeight = FontWeight.W600, color = Color.White)
                }
            }
        }
    } }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSignalFlow(centers: Map<Int, Offset>, flowAlpha: Float, pulse: Float) {
    val points = centers.toSortedMap().values.toList()
    if (points.size < 2) return
    val node = 11.5.dp.toPx()
    val first = points.first()
    val last = points.last()
    drawLine(Color.White.copy(alpha = 0.22f), first, last, strokeWidth = 2.dp.toPx())
    if (flowAlpha > 0f) {
        val y = first.y + (last.y - first.y) * pulse
        val tail = 38.dp.toPx()
        drawLine(
            Brush.verticalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.95f * flowAlpha)), startY = y - tail, endY = y),
            Offset(first.x, (y - tail).coerceAtLeast(first.y)),
            Offset(first.x, y),
            strokeWidth = 2.25.dp.toPx(),
        )
        drawCircle(Color.White.copy(alpha = 0.98f * flowAlpha), radius = 1.75.dp.toPx(), center = Offset(first.x, y))
    }
    points.forEachIndexed { i, c ->
        drawCircle(Color(0xFF131315), radius = node, center = c)
        val near = if (flowAlpha > 0f) (1f - kotlin.math.abs((first.y + (last.y - first.y) * pulse) - c.y) / (24.dp.toPx())).coerceIn(0f, 1f) * flowAlpha else 0f
        drawCircle(Color.White.copy(alpha = 0.35f + 0.4f * near), radius = node, center = c, style = Stroke(1.dp.toPx()))
    }
}

@Composable
private fun PipelineSection(
    index: Int,
    icon: ImageVector,
    title: String,
    column: LayoutCoordinates?,
    centers: MutableMap<Int, Offset>,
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
                },
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title.uppercase(Locale.ROOT),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp, fontWeight = FontWeight.W600, letterSpacing = 0.5.sp),
                color = Color.White.copy(alpha = 0.8f),
                modifier = Modifier.padding(top = 3.dp),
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
