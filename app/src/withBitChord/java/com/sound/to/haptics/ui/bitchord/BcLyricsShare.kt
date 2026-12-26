package com.sound.to.haptics.ui.bitchord

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.kyant.shapes.Capsule
import com.sound.to.haptics.R
import com.sound.to.haptics.bitchord.data.canvas.AppleMotion
import com.sound.to.haptics.bitchord.data.canvas.CommunityMotion
import com.sound.to.haptics.bitchord.data.canvas.MotionArtwork
import com.sound.to.haptics.bitchord.data.canvas.MotionArtworkRepository
import com.sound.to.haptics.bitchord.data.canvas.TidalMotion
import com.sound.to.haptics.bitchord.data.canvas.cleanTrackText
import com.sound.to.haptics.bitchord.data.lyrics.bc.LyricLine
import com.sound.to.haptics.ui.apple.AppleSpinner
import com.sound.to.haptics.ui.apple.MenuFrostDark
import com.sound.to.haptics.ui.liquid.LocalAppBackdrop
import com.sound.to.haptics.ui.liquid.backdrop.drawBackdrop
import com.sound.to.haptics.ui.liquid.backdrop.effects.blur
import com.sound.to.haptics.ui.liquid.backdrop.effects.colorControls
import com.sound.to.haptics.ui.liquid.isLiquidGlassSupported
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

data class LyricsShareLine(
    val text: String,
    val subText: String?,
    val isGap: Boolean = false,
    val startMs: Long? = null,
    val endMs: Long? = null,
    val timing: LyricLine? = null,
)

class LyricsShareRequest(
    val videoId: String,
    val title: String,
    val artist: String,
    val artworkUrl: String?,
    val lines: List<LyricsShareLine>,
    val audio: File? = null,
)

const val SHARE_CARD_CHAR_BUDGET = 250

fun fitsOnCard(taken: Int, text: String?): Boolean = taken + (text?.length ?: 0) <= SHARE_CARD_CHAR_BUDGET

fun lyricsPickFits(context: Context, texts: List<String>, picked: Set<Int>?, index: Int): Boolean {
    if (picked != null && index in picked) return true
    val taken = picked.orEmpty().sumOf { texts.getOrNull(it)?.length ?: 0 }
    if (fitsOnCard(taken, texts.getOrNull(index))) return true
    Toast.makeText(context, CARD_FULL, Toast.LENGTH_SHORT).show()
    return false
}

fun lyricsShareLines(source: List<LyricLine>, subLines: List<String>?, picks: Set<Int>): List<LyricsShareLine> {
    val chosen = picks.sorted()
    val synced = source.any { it.timeMs > 0L }
    return buildList {
        chosen.forEachIndexed { position, index ->
            val prevIndex = if (position > 0) chosen[position - 1] else -1
            val isSkipped = position > 0 && index > prevIndex + 1
            val prevWindow = if (position > 0 && synced) singWindow(source, prevIndex, index) else null
            val gapStart: Long? = prevWindow?.second
            val currStart: Long? = source.getOrNull(index)?.timeMs?.coerceAtLeast(0L)
            val hasInterlude = synced && gapStart != null && currStart != null && (currStart - gapStart) >= 1_500L
            if (isSkipped || hasInterlude) {
                var gStart: Long? = null
                var gEnd: Long? = null
                if (synced && gapStart != null && currStart != null && currStart > gapStart) {
                    gStart = if (currStart - gapStart <= MAX_GAP_SHARE_MS) gapStart else currStart - MAX_GAP_SHARE_MS
                    gEnd = currStart
                }
                add(LyricsShareLine(text = "", subText = null, isGap = true, startMs = gStart, endMs = gEnd))
            }
            val line = source.getOrNull(index) ?: return@forEachIndexed
            val sub = subLines?.getOrNull(index)
            val window = if (synced) singWindow(source, index, chosen.getOrNull(position + 1)) else null
            add(
                LyricsShareLine(
                    text = line.text,
                    subText = sub?.takeIf { it.isNotBlank() && it != line.text },
                    startMs = window?.first,
                    endMs = window?.second,
                    timing = line.takeIf { synced },
                ),
            )
        }
    }.filter { it.isGap || it.text.isNotBlank() }
}

internal fun singWindow(lines: List<LyricLine>, index: Int, nextPicked: Int?): Pair<Long, Long>? {
    val line = lines.getOrNull(index) ?: return null
    val start = line.timeMs.coerceAtLeast(0L)
    val nextStamp = lines.getOrNull(index + 1)?.timeMs?.takeIf { it > start }
    val sungUntil = line.sungUntilMs?.takeIf { it > start }
    val hasInterlude = sungUntil != null && nextStamp != null && (nextStamp - sungUntil) >= 3_000L
    val end = if (nextPicked == index + 1 && nextStamp != null && !hasInterlude) {
        nextStamp
    } else {
        val tail = sungUntil?.plus(SHARE_TAIL_MS) ?: nextStamp ?: (start + SHARE_LINE_FALLBACK_MS)
        minOf(tail, nextStamp ?: Long.MAX_VALUE, start + SHARE_LINE_MAX_MS)
    }
    return start to end
}

@Composable
fun LyricsPickBar(shareEnabled: Boolean, onCancel: () -> Unit, onShare: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = modifier
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .fillMaxWidth()
            .barSurface(shape)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PickAction("Cancel", Icons.Rounded.Close, accent = false, enabled = true, modifier = Modifier.weight(1f), onClick = onCancel)
        PickAction("Share", Icons.Rounded.IosShare, accent = true, enabled = shareEnabled, modifier = Modifier.weight(1f), onClick = onShare)
    }
}

@Composable
private fun Modifier.barSurface(shape: Shape): Modifier {
    val frosted = if (isLiquidGlassSupported()) {
        drawBackdrop(
            backdrop = LocalAppBackdrop.current,
            shape = { shape },
            effects = {
                colorControls(saturation = 1.25f)
                blur(40.dp.toPx())
            },
            highlight = null,
            onDrawSurface = { drawRect(MenuFrostDark.copy(alpha = 0.45f)) },
        )
    } else {
        clip(shape).background(MenuFrostDark.copy(alpha = 0.70f))
    }
    return frosted.border(0.5.dp, Color.White.copy(alpha = 0.10f), shape)
}

@Composable
private fun RowScope.PickAction(label: String, icon: ImageVector, accent: Boolean, enabled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val background = if (accent) Color.White.copy(alpha = if (enabled) 1f else 0.3f) else Color.White.copy(alpha = if (enabled) 0.10f else 0.05f)
    val foreground = if (accent) Color(0xFF121212).copy(alpha = if (enabled) 1f else 0.4f) else Color.White.copy(alpha = if (enabled) 0.85f else 0.4f)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(background)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 15.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = foreground, modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(10.dp))
        Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.W700, color = foreground, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private enum class ShareBackground(val label: String) {
    GRADIENT("Gradient"),
    APPLE("Apple"),
    CLASSIC("Classic"),
}

private val shareClips = ConcurrentHashMap<String, Map<ShareBackground, MotionArtwork>>()

private fun MotionArtwork.background(): ShareBackground =
    if (url.contains("apple.com", ignoreCase = true)) ShareBackground.APPLE else ShareBackground.CLASSIC

private fun cachedShareClips(request: LyricsShareRequest): Map<ShareBackground, MotionArtwork> =
    shareClips[request.videoId]
        ?: MotionArtworkRepository.cached(request.videoId)?.let { mapOf(it.background() to it) }.orEmpty()

private suspend fun shareClipsFor(request: LyricsShareRequest): Map<ShareBackground, MotionArtwork> {
    shareClips[request.videoId]?.let { return it }
    val title = cleanTrackText(request.title)
    val artist = cleanTrackText(request.artist)
    if (title.isBlank() || artist.isBlank()) return emptyMap()
    val found = withContext(Dispatchers.IO) {
        fun pick(search: () -> MotionArtwork?) = runCatching(search).getOrNull()?.takeIf { it.matches(title, artist) }
        buildMap {
            pick { AppleMotion.search(title, artist) }?.let { put(ShareBackground.APPLE, it) }
            (pick { TidalMotion.search(title, artist) } ?: pick { CommunityMotion.search(title, artist) })?.let { put(ShareBackground.CLASSIC, it) }
        }
    }
    shareClips[request.videoId] = found
    return found
}

@Composable
fun LyricsShareSheet(request: LyricsShareRequest) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val screenH = LocalConfiguration.current.screenHeightDp
    var image by remember(request) { mutableStateOf<Bitmap?>(null) }
    var failed by remember(request) { mutableStateOf(false) }
    var saved by remember(request) { mutableStateOf(false) }
    var story by remember(request) { mutableStateOf(true) }
    var showLogo by remember { mutableStateOf(cardLogo(context)) }
    var clips by remember(request) { mutableStateOf(cachedShareClips(request)) }
    LaunchedEffect(request) { clips = clips + runCatching { shareClipsFor(request) }.getOrDefault(emptyMap()) }
    var background by remember(request) { mutableStateOf(ShareBackground.GRADIENT) }
    var asVideo by remember(request) { mutableStateOf(true) }
    val clip = background.takeIf { asVideo && it != ShareBackground.GRADIENT }?.let(clips::get)
    val timeline = remember(request) { shareTimeline(request.lines) }
    val videoPossible = timeline != null || clips.isNotEmpty()
    val isVideo = asVideo && (clip != null || timeline != null)
    var saving by remember(request) { mutableStateOf(false) }
    val backdrop = rememberFullArtworkBlurImage(request.artworkUrl)?.asAndroidBitmap()

    var painter by remember(request) { mutableStateOf<LyricsCardPainter?>(null) }
    LaunchedEffect(request, story, showLogo, clip, backdrop) {
        image = null
        painter = null
        failed = false
        saved = false
        runCatching {
            val paint = lyricsCardPainter(context, request, story, showLogo, transparent = clip != null, backdrop = backdrop)
            image = withContext(Dispatchers.Default) { paint.render(null) }
            painter = paint
        }.onFailure { failed = true }
    }

    var exporting by remember(request) { mutableStateOf(false) }
    var exportProgress by remember(request) { mutableStateOf<Int?>(null) }
    var exported by remember(request) { mutableStateOf<Pair<Any, File>?>(null) }
    suspend fun videoFile(): File? {
        val look = listOf(clip, story, showLogo)
        exported?.takeIf { it.first == look && it.second.exists() }?.let { return it.second }
        exporting = true
        exportProgress = 0
        return try {
            val overlay = lyricsCardPainter(context, request, story, showLogo, transparent = true)
            exportLyricsVideo(context, request, clip, overlay, backdrop) { exportProgress = it }?.also { exported = look to it }
        } finally {
            exporting = false
            exportProgress = null
        }
    }

    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(max = (screenH * DRAWER_SCREEN_SHARE).dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            "Share lyrics",
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp, fontWeight = FontWeight.Bold),
            color = Color.White,
            modifier = Modifier.fillMaxWidth().padding(start = 4.dp, top = 4.dp),
        )
        Spacer(Modifier.height(2.dp))
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "The lines you picked, laid out on a card with the cover.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.7f),
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth().padding(start = 4.dp),
            )
            SharePills(
                options = listOf("Video", "Image"),
                selectedIndex = if (asVideo && videoPossible) 0 else 1,
                onSelect = { asVideo = it == 0 },
                disabled = if (videoPossible) emptySet() else setOf(0),
            )
            if (asVideo && videoPossible) {
                val choices = ShareBackground.entries
                SharePills(
                    options = choices.map { it.label },
                    selectedIndex = choices.indexOf(background).coerceAtLeast(0),
                    onSelect = { background = choices[it] },
                    disabled = choices.withIndex().filter { (_, choice) -> choice != ShareBackground.GRADIENT && choice !in clips }.mapTo(HashSet()) { it.index },
                )
            }

            val bitmap = image
            val ratio = bitmap?.let { it.width.toFloat() / it.height } ?: (9f / 16f)
            val preview = Modifier
                .fillMaxWidth(0.92f)
                .wrapContentWidth()
                .height((screenH * PREVIEW_SCREEN_SHARE).dp)
                .aspectRatio(ratio, matchHeightConstraintsFirst = true)
                .clip(RoundedCornerShape(18.dp))
            if (bitmap == null) {
                Box(preview.background(Color.White.copy(alpha = 0.06f)), contentAlignment = Alignment.Center) {
                    AppleSpinner(color = Color.White.copy(alpha = 0.75f), modifier = Modifier.size(26.dp))
                }
            } else if (clip != null) {
                Box(preview, contentAlignment = Alignment.Center) {
                    MotionArtworkVideo(video = clip, paused = false, onRendered = {}, modifier = Modifier.matchParentSize().blur(PREVIEW_BLUR))
                    Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = CLIP_SCRIM)))
                    CardPreview(painter, bitmap, timeline.takeIf { isVideo }, Modifier.matchParentSize())
                    if (exporting) ExportSpinner(exportProgress)
                }
            } else {
                Box(preview, contentAlignment = Alignment.Center) {
                    CardPreview(painter, bitmap, timeline.takeIf { isVideo }, Modifier.matchParentSize())
                    if (exporting) ExportSpinner(exportProgress)
                }
            }

            ShareAction(
                label = if (story) "Convert to card" else "Convert to story",
                icon = if (story) Icons.Rounded.Image else ImageVector.vectorResource(R.drawable.ic_instagram),
                accent = false,
                enabled = image != null,
                modifier = Modifier.fillMaxWidth(),
                onClick = { story = !story },
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(PlainFill)
                    .toggleable(value = showLogo, role = Role.Switch, onValueChange = { showLogo = it; setCardLogo(context, it) })
                    .padding(start = 18.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Show Sound To Haptics logo", style = MaterialTheme.typography.bodyLarge, color = Color.White, modifier = Modifier.weight(1f))
                ShareSwitch(showLogo)
            }

            if (failed) {
                Text("Could not create the picture", style = MaterialTheme.typography.bodyMedium, color = Color(0xFFFF453A), textAlign = TextAlign.Center)
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val progressing = exportProgress?.let { it > 0 } == true
                ShareAction(
                    label = "Save",
                    icon = Icons.Rounded.Download,
                    accent = false,
                    enabled = image != null && !exporting && !saving,
                    modifier = Modifier.weight(1f),
                    saved = saved,
                    savedLabel = "Saved!",
                    busy = saving,
                    busyLabel = if (progressing) "Save" else "Saving…",
                    progress = if (saving) exportProgress else null,
                    onClick = {
                        val drawn = image
                        if (drawn != null) {
                            saved = false
                            saving = true
                            scope.launch {
                                val done = try {
                                    if (isVideo) {
                                        val video = videoFile()
                                        video != null && saveVideoToGallery(context, video, request.title)
                                    } else {
                                        saveToGallery(context, drawn, request.title)
                                    }
                                } finally {
                                    saving = false
                                }
                                if (!done) failed = true
                                saved = done
                            }
                        }
                    },
                )
                ShareAction(
                    label = "Share",
                    icon = Icons.Rounded.IosShare,
                    accent = true,
                    enabled = image != null && !exporting && !saving,
                    modifier = Modifier.weight(1f),
                    busy = exporting && !saving,
                    busyLabel = if (progressing) "Share" else "Saving…",
                    progress = if (exporting && !saving) exportProgress else null,
                    onClick = {
                        val drawn = image
                        if (drawn != null) {
                            scope.launch {
                                val send = if (isVideo) {
                                    videoFile()?.let { shareVideoIntent(context, it) }
                                } else {
                                    cacheForSharing(context, drawn)?.let(::sendIntent)
                                }
                                if (send == null) {
                                    failed = true
                                    saved = false
                                } else {
                                    context.startActivity(Intent.createChooser(send, "Send your lyrics card"))
                                }
                            }
                        }
                    },
                )
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun SharePills(options: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit, disabled: Set<Int> = emptySet()) {
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .clip(Capsule())
            .background(TRACK_FILL)
            .padding(4.dp),
    ) {
        val segment = maxWidth / options.size.coerceAtLeast(1)
        val x by animateDpAsState(segment * selectedIndex.coerceIn(0, options.lastIndex), spring(0.8f, Spring.StiffnessMediumLow), label = "shareSegment")
        Row(
            Modifier.fillMaxWidth().drawBehind {
                drawRoundRect(PILL_FILL, topLeft = Offset(x.toPx(), 0f), size = Size(segment.toPx(), size.height), cornerRadius = CornerRadius(size.height / 2f))
            },
        ) {
            options.forEachIndexed { index, label ->
                Box(
                    Modifier
                        .width(segment)
                        .clickable(enabled = index !in disabled, interactionSource = remember { MutableInteractionSource() }, indication = null) {
                            if (index != selectedIndex) onSelect(index)
                        }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = if (index in disabled) 0.3f else 1f),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun ShareAction(
    label: String,
    icon: ImageVector,
    accent: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    saved: Boolean = false,
    savedLabel: String? = null,
    busy: Boolean = false,
    busyLabel: String? = null,
    progress: Int? = null,
    onClick: () -> Unit,
) {
    val foreground = if (accent) Color.Black else Color.White
    val state = when {
        busy -> ActionState.BUSY
        saved -> ActionState.SAVED
        else -> ActionState.IDLE
    }
    val fill = if (accent) Color.White else PlainFill
    Row(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(fill.copy(alpha = fill.alpha * if (enabled) 1f else 0.4f))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 15.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Crossfade(targetState = state, label = "shareAction") { now ->
            Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                if (now == ActionState.BUSY) {
                    if (progress != null && progress > 0) {
                        CircularProgressIndicator(progress = { progress / 100f }, modifier = Modifier.size(17.dp), strokeWidth = 2.dp, color = foreground)
                    } else {
                        AppleSpinner(color = foreground, modifier = Modifier.size(17.dp))
                    }
                } else {
                    Icon(if (now == ActionState.SAVED) Icons.Rounded.Check else icon, contentDescription = null, tint = foreground, modifier = Modifier.size(19.dp))
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = when (now) {
                        ActionState.BUSY -> busyLabel ?: label
                        ActionState.SAVED -> savedLabel ?: label
                        ActionState.IDLE -> label
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.W700,
                    color = foreground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (now == ActionState.BUSY && progress != null && progress > 0) {
                    Spacer(Modifier.width(6.dp))
                    Text("$progress%", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = foreground)
                }
            }
        }
    }
}

@Composable
private fun ShareSwitch(checked: Boolean) {
    val position by animateFloatAsState(if (checked) 1f else 0f, spring(dampingRatio = 0.78f, stiffness = 700f), label = "shareSwitchThumb")
    val track by animateColorAsState(if (checked) Color(0xFF30D158) else Color(0xFF8E8E93).copy(alpha = 0.36f), label = "shareSwitchTrack")
    Box(Modifier.size(64.dp, 28.dp).clip(CircleShape).background(track), contentAlignment = Alignment.CenterStart) {
        Box(
            Modifier
                .graphicsLayer { translationX = (2.dp + 20.dp * position).toPx() }
                .size(40.dp, 24.dp)
                .shadow(2.dp, CircleShape)
                .background(Color.White, CircleShape),
        )
    }
}

private enum class ActionState { IDLE, BUSY, SAVED }

@Composable
private fun ExportSpinner(progress: Int? = null) {
    Box(
        modifier = Modifier.size(56.dp).clip(RoundedCornerShape(28.dp)).background(Color.Black.copy(alpha = 0.55f)),
        contentAlignment = Alignment.Center,
    ) {
        if (progress != null && progress > 0) {
            CircularProgressIndicator(progress = { progress / 100f }, modifier = Modifier.size(36.dp), strokeWidth = 3.dp, color = Color.White)
            Text("$progress%", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color.White)
        } else {
            AppleSpinner(color = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(26.dp))
        }
    }
}

@Composable
private fun CardPreview(painter: LyricsCardPainter?, card: Bitmap, timeline: ShareTimeline?, modifier: Modifier) {
    val description = "Your lyrics card"
    if (painter == null || timeline == null) {
        Image(bitmap = card.asImageBitmap(), contentDescription = description, modifier = modifier)
        return
    }
    var elapsedNanos by remember(painter, timeline) { mutableLongStateOf(0L) }
    LaunchedEffect(painter, timeline) {
        val start = withFrameNanos { it }
        val lengthNanos = ((timeline.durationMs + PREVIEW_REST_MS).coerceAtLeast(1L)) * 1_000_000L
        while (true) withFrameNanos { elapsedNanos = (it - start) % lengthNanos }
    }
    val previewBitmap = remember(painter) { Bitmap.createBitmap(painter.width, painter.height, Bitmap.Config.ARGB_8888) }
    Canvas(modifier.semantics { contentDescription = description }) {
        painter.render(timeline.trackMsAt(elapsedNanos / 1000L), previewBitmap)
        drawImage(
            image = previewBitmap.asImageBitmap(),
            dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
            filterQuality = FilterQuality.Low,
        )
    }
}

private fun sendIntent(uri: Uri) = Intent(Intent.ACTION_SEND)
    .setType(IMAGE_MIME)
    .putExtra(Intent.EXTRA_STREAM, uri)
    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)

private suspend fun cacheForSharing(context: Context, bitmap: Bitmap): Uri? = withContext(Dispatchers.IO) {
    runCatching {
        val file = File(File(context.cacheDir, SHARE_FOLDER).apply { mkdirs() }, LYRICS_FILE_NAME)
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }.getOrNull()
}

private suspend fun saveToGallery(context: Context, bitmap: Bitmap, label: String): Boolean = withContext(Dispatchers.IO) {
    val name = "$LYRICS_FILE_PREFIX-${label.replace(' ', '-').lowercase(Locale.ROOT)}.png"
    runCatching {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, IMAGE_MIME)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Sound To Haptics")
        }
        val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: error("no row")
        context.contentResolver.openOutputStream(uri)?.use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) } ?: error("no stream")
        true
    }.getOrDefault(false)
}

private fun cardLogo(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_LOGO, true)

private fun setCardLogo(context: Context, on: Boolean) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_LOGO, on).apply()

private const val CARD_FULL = "Card is full"
private const val SHARE_TAIL_MS = 600L
private const val SHARE_LINE_FALLBACK_MS = 5_000L
private const val SHARE_LINE_MAX_MS = 9_000L
private const val MAX_GAP_SHARE_MS = 20_000L
private const val DRAWER_SCREEN_SHARE = 0.92f
private const val PREVIEW_SCREEN_SHARE = 0.3f
private const val PREVIEW_REST_MS = 1_200L
private const val CLIP_SCRIM = 0.4f
private val PREVIEW_BLUR = 10.dp
private val PlainFill = Color.White.copy(alpha = 0.10f)
private val TRACK_FILL = Color(0xFF767680).copy(alpha = 0.24f)
private val PILL_FILL = Color(0xFF636366)
private const val SHARE_FOLDER = "shared"
private const val LYRICS_FILE_NAME = "lyrics.png"
private const val LYRICS_FILE_PREFIX = "sound-to-haptics-lyrics"
private const val IMAGE_MIME = "image/png"
private const val PREFS = "lyrics_share"
private const val KEY_LOGO = "card_logo"
