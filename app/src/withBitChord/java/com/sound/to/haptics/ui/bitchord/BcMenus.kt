package com.sound.to.haptics.ui.bitchord

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.sound.to.haptics.bitchord.BitChordPlaylistItem
import com.sound.to.haptics.bitchord.BitChordSongItem
import com.sound.to.haptics.bitchord.playback.PlayerPrefs
import com.sound.to.haptics.bitchord.playback.SleepTimer
import com.sound.to.haptics.ui.apple.InOverlay
import com.sound.to.haptics.ui.apple.glassCard
import com.sound.to.haptics.ui.theme.GlassAccentRed
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.roundToInt

private object MenuInk {
    val label = Color.White
    val secondary = Color.White.copy(alpha = 0.62f)
    val separator = Color.White.copy(alpha = 0.10f)
    val pressed = Color.White.copy(alpha = 0.10f)
}

private val MENU_WIDTH = 256.dp

@Composable
fun MenuSeparator() {
    Box(Modifier.fillMaxWidth().height(17.dp).padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(MenuInk.separator))
    }
}

@Composable
fun MenuQuickActions(content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(66.dp).padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        content = content,
    )
}

@Composable
fun RowScope.MenuQuickAction(icon: ImageVector, label: String, tint: Color? = null, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Column(
        Modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(RoundedCornerShape(16.dp))
            .background(if (pressed) MenuInk.pressed else Color.Transparent)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint ?: MenuInk.label, modifier = Modifier.size(23.dp))
        Spacer(Modifier.height(6.dp))
        Text(label, color = MenuInk.label, fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun MenuRow(
    label: String,
    icon: ImageVector?,
    onClick: (() -> Unit)?,
    description: String? = null,
    value: String? = null,
    iconTint: Color? = null,
    valueColor: Color? = null,
    enabled: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val alpha = if (enabled) 1f else 0.4f
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (pressed) MenuInk.pressed else Color.Transparent)
            .then(if (onClick != null) Modifier.clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick) else Modifier)
            .heightIn(min = 44.dp)
            .padding(start = 12.dp, end = 14.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(28.dp), contentAlignment = Alignment.Center) {
            if (icon != null) Icon(icon, contentDescription = null, tint = (iconTint ?: MenuInk.label).copy(alpha = alpha), modifier = Modifier.size(21.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                label,
                color = MenuInk.label.copy(alpha = alpha),
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, lineHeight = 21.sp, letterSpacing = (-0.3).sp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (description != null) {
                Text(description, color = MenuInk.secondary.copy(alpha = MenuInk.secondary.alpha * alpha), fontSize = 14.sp, lineHeight = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (value != null) {
            Spacer(Modifier.width(10.dp))
            Text(value, color = (valueColor ?: MenuInk.secondary).copy(alpha = alpha), fontSize = 15.sp, maxLines = 1)
        }
        trailing?.invoke()
    }
}

@Composable
fun MenuPopover(open: Boolean, anchor: Rect?, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    val progress = remember { Animatable(0f) }
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(open) {
        if (open) {
            shown = true
            progress.animateTo(1f, spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 600f))
        } else if (shown) {
            progress.animateTo(0f, tween(170, easing = FastOutSlowInEasing))
            shown = false
        }
    }
    if (!open && !shown) return
    InOverlay { com.sound.to.haptics.ui.apple.PlayerStyle {
        if (open) BackHandler(onBack = onDismiss)
        var backdropReady by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            androidx.compose.runtime.withFrameNanos { }
            androidx.compose.runtime.withFrameNanos { }
            backdropReady = true
        }
        var overlayOffset by remember { mutableStateOf(Offset.Zero) }
        val insets = WindowInsets.safeDrawing
        Layout(
            modifier = Modifier.fillMaxSize().onGloballyPositioned { overlayOffset = it.positionInWindow() },
            content = {
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = progress.value.coerceIn(0f, 1f) }
                        .background(Color.Black.copy(alpha = 0.30f))
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, enabled = open, onClick = onDismiss),
                )
                Box(Modifier.pointerInput(Unit) {}.glassCard(30), propagateMinConstraints = true) {
                    Column(Modifier.padding(vertical = 8.dp).verticalScroll(rememberScrollState())) { content() }
                }
            },
        ) { measurables, constraints ->
            val width = constraints.maxWidth
            val height = constraints.maxHeight
            val margin = 14.dp.roundToPx()
            val top = insets.getTop(this) + 8.dp.roundToPx()
            val bottom = height - insets.getBottom(this) - 12.dp.roundToPx()
            val scrim = measurables[0].measure(Constraints.fixed(width, height))
            val panelWidth = MENU_WIDTH.roundToPx().coerceAtMost(width - margin * 2)
            val panel = measurables[1].measure(Constraints(minWidth = panelWidth, maxWidth = panelWidth, maxHeight = (bottom - top).coerceAtLeast(0)))
            val bounds = anchor?.translate(-overlayOffset)
            val right = bounds?.right?.roundToInt() ?: (width - margin)
            val x = (right - panel.width).coerceIn(margin, (width - margin - panel.width).coerceAtLeast(margin))
            val lowest = (bottom - panel.height).coerceAtLeast(top)
            val hangsDown = bounds != null && bounds.center.y < height / 2f
            val y = if (hangsDown) bounds.top.roundToInt().coerceIn(top, lowest) else lowest
            layout(width, height) {
                scrim.place(0, 0)
                panel.placeWithLayer(x, y) {
                    val p = progress.value
                    alpha = if (backdropReady) (p * 2.5f).coerceIn(0f, 1f) else 0f
                    transformOrigin = TransformOrigin(1f, if (hangsDown) 0f else 1f)
                    val scale = lerp(0.3f, 1f, p)
                    scaleX = scale
                    scaleY = scale
                }
            }
        }
    } }
}

fun Modifier.anchorFor(onBounds: (Rect) -> Unit): Modifier = onGloballyPositioned { c ->
    val pos = c.positionInWindow()
    onBounds(Rect(pos, androidx.compose.ui.geometry.Size(c.size.width.toFloat(), c.size.height.toFloat())))
}

class SongMenuActions(
    val onToggleLike: () -> Unit,
    val onAddToPlaylist: () -> Unit,
    val onPlayNext: () -> Unit,
    val onAddToQueue: () -> Unit,
    val isSaved: () -> Boolean,
    val onDeleteSaved: () -> Unit,
    val links: suspend () -> com.sound.to.haptics.bitchord.data.model.Song?,
    val onOpenAlbum: (id: String, name: String) -> Unit,
    val onOpenArtist: (id: String, name: String) -> Unit,
    val onSongInfo: () -> Unit,
    val onLyricsOffset: () -> Unit,
    val signedIn: Boolean,
    val playerRows: Boolean = true,
)

@Composable
fun SongActionsMenu(song: BitChordSongItem, liked: Boolean, actions: SongMenuActions, onClose: () -> Unit) {
    var page by remember(song.videoId) { mutableStateOf(MenuPage.ROWS) }
    var saved by remember(song.videoId) { mutableStateOf(actions.isSaved()) }
    val links by produceState<LinksState>(LinksState.Loading, song.videoId) {
        value = actions.links()?.let { LinksState.Ready(it) } ?: LinksState.None
    }
    when (page) {
        MenuPage.SLEEP -> SleepTimerPicker(onBack = { page = MenuPage.ROWS }, onCustom = { page = MenuPage.SLEEP_CUSTOM })
        MenuPage.SLEEP_CUSTOM -> CustomSleepTimerPage(onBack = { page = MenuPage.SLEEP }, onStart = { SleepTimer.start(it); page = MenuPage.ROWS })
        MenuPage.ROWS -> {
            MenuQuickActions {
                MenuQuickAction(
                    icon = if (liked) com.sound.to.haptics.ui.icons.SfIcons.StarFill else com.sound.to.haptics.ui.icons.SfIcons.Star,
                    label = "Like",
                    onClick = actions.onToggleLike,
                )
            }
            if (actions.signedIn) {
                MenuSeparator()
                MenuRow("Add to playlist", com.sound.to.haptics.ui.icons.SfIcons.AddToPlaylist, onClick = { onClose(); actions.onAddToPlaylist() })
            }
            MenuSeparator()
            MenuRow("Play next", com.sound.to.haptics.ui.icons.SfIcons.PlayNext, onClick = { onClose(); actions.onPlayNext() })
            MenuRow("Add to queue", com.sound.to.haptics.ui.icons.SfIcons.PlayLast, onClick = { onClose(); actions.onAddToQueue() })
            if (saved) {
                MenuRow(
                    "Saved to Downloads",
                    com.sound.to.haptics.ui.icons.SfIcons.Downloaded,
                    value = "Delete",
                    onClick = { actions.onDeleteSaved(); saved = false },
                )
            }
            MenuSeparator()
            when (val l = links) {
                LinksState.Loading -> {
                    MenuRow("Open album", com.sound.to.haptics.ui.icons.SfIcons.Album, onClick = null, enabled = false) { MenuSpinner() }
                    MenuRow("Open artist", com.sound.to.haptics.ui.icons.SfIcons.Artist, onClick = null, enabled = false) { MenuSpinner() }
                }
                is LinksState.Ready -> {
                    l.song.albumId?.let { id ->
                        MenuRow("Open album", com.sound.to.haptics.ui.icons.SfIcons.Album, description = l.song.albumName, onClick = { onClose(); actions.onOpenAlbum(id, l.song.albumName ?: song.title) })
                    }
                    l.song.artistId?.let { id ->
                        MenuRow("Open artist", com.sound.to.haptics.ui.icons.SfIcons.Artist, description = song.artist.takeIf { it.isNotBlank() }, onClick = { onClose(); actions.onOpenArtist(id, song.artist) })
                    }
                }
                LinksState.None -> Unit
            }
            if (actions.playerRows) {
                MenuRow("Song Info", com.sound.to.haptics.ui.icons.SfIcons.Info, onClick = { onClose(); actions.onSongInfo() })
                MenuSeparator()
                MenuRow("Sleep timer", com.sound.to.haptics.ui.icons.SfIcons.SleepTimer, value = sleepTimerStatus(), onClick = { page = MenuPage.SLEEP })
                MenuRow("Lyrics offset", com.sound.to.haptics.ui.icons.SfIcons.Sliders, onClick = { onClose(); actions.onLyricsOffset() })
            }
        }
    }
}

private enum class MenuPage { ROWS, SLEEP, SLEEP_CUSTOM }

private sealed interface LinksState {
    data object Loading : LinksState
    data object None : LinksState
    data class Ready(val song: com.sound.to.haptics.bitchord.data.model.Song) : LinksState
}

@Composable
private fun MenuSpinner() = com.sound.to.haptics.ui.apple.AppleSpinner(color = MenuInk.secondary, modifier = Modifier.size(16.dp))

@Composable
private fun SleepTimerPicker(onBack: () -> Unit, onCustom: () -> Unit) {
    val chosen by SleepTimer.minutes.collectAsState()
    val afterTrack by SleepTimer.afterTrack.collectAsState()
    val countdown = sleepTimerCountdown()
    val custom = chosen?.takeIf { it !in SleepTimer.PRESETS }
    Column(Modifier.fillMaxWidth()) {
        MenuPageHeader(
            title = "Sleep timer",
            subtitle = when {
                countdown != null -> "Pausing in $countdown"
                afterTrack -> "Pausing after this song"
                else -> "Pause playback after a while"
            },
            onBack = onBack,
        )
        Box(Modifier.fillMaxWidth().height(0.5.dp).background(MenuInk.separator))
        SleepOption("After this song", afterTrack) { SleepTimer.startAfterTrack(); onBack() }
        SleepTimer.PRESETS.forEach { minutes ->
            SleepOption(if (minutes == 60) "1 hour" else "$minutes minutes", minutes == chosen) { SleepTimer.start(minutes); onBack() }
        }
        SleepOption(custom?.let { "Custom · " + sleepDuration(it) } ?: "Custom", custom != null, onCustom)
        if (chosen != null || afterTrack) {
            MenuRow("Turn off timer", Icons.Rounded.Close, onClick = { SleepTimer.cancel(); onBack() })
        }
    }
}

@Composable
private fun CustomSleepTimerPage(onBack: () -> Unit, onStart: (Int) -> Unit) {
    var minutes by remember { mutableIntStateOf(SleepTimer.minutes.value?.takeIf { it !in SleepTimer.PRESETS } ?: 90) }
    Column(Modifier.fillMaxWidth()) {
        MenuPageHeader(title = "Custom", subtitle = "Pause playback after a while", onBack = onBack)
        Box(Modifier.fillMaxWidth().height(0.5.dp).background(MenuInk.separator))
        Text(
            sleepDuration(minutes),
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MenuInk.label,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 24.dp, bottom = 8.dp),
        )
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StepButton("−", enabled = minutes > SleepTimer.STEP_MINUTES) { minutes -= SleepTimer.STEP_MINUTES }
            ThinSlider(
                value = SleepTimer.fractionOf(minutes),
                onValueChange = { minutes = SleepTimer.minutesAt(it) },
                idleHeight = 6.dp,
                activeHeight = 10.dp,
                modifier = Modifier.weight(1f),
            )
            StepButton("+", enabled = minutes < SleepTimer.MAX_MINUTES) { minutes += SleepTimer.STEP_MINUTES }
        }
        Spacer(Modifier.height(16.dp))
        Box(Modifier.fillMaxWidth().height(0.5.dp).background(MenuInk.separator))
        MenuRow("Start sleep timer", com.sound.to.haptics.ui.icons.SfIcons.SleepTimer, onClick = { onStart(minutes) })
    }
}

@Composable
private fun MenuPageHeader(title: String, subtitle: String, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 22.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = MenuInk.label) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, lineHeight = 21.sp, letterSpacing = (-0.3).sp, fontWeight = FontWeight.SemiBold), color = MenuInk.label)
            Text(subtitle, fontSize = 14.sp, lineHeight = 17.sp, color = MenuInk.secondary)
        }
    }
}

@Composable
private fun StepButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = enabled) {
        Text(label, style = MaterialTheme.typography.titleLarge, color = if (enabled) MenuInk.label else Color.White.copy(alpha = 0.25f))
    }
}

@Composable
private fun SleepOption(label: String, selected: Boolean, onClick: () -> Unit) =
    MenuRow(label, if (selected) Icons.Rounded.Check else null, onClick = onClick, iconTint = GlassAccentRed)

private fun sleepDuration(minutes: Int): String = if (minutes >= 60) "${minutes / 60}h ${minutes % 60}m" else "$minutes min"

@Composable
private fun sleepTimerStatus(): String? {
    val afterTrack by SleepTimer.afterTrack.collectAsState()
    return sleepTimerCountdown() ?: "After this song".takeIf { afterTrack }
}

@Composable
private fun sleepTimerCountdown(): String? {
    val deadline by SleepTimer.deadline.collectAsState()
    val remaining by produceState<Long?>(SleepTimer.remainingMs(), deadline) {
        while (deadline != null) {
            value = SleepTimer.remainingMs()
            delay(1_000)
        }
        value = null
    }
    return remaining?.let { val s = it / 1000; "%d:%02d".format(Locale.ROOT, s / 60, s % 60) }
}

@Composable
fun SongInfoCard(rows: List<Pair<String, String?>>, title: String, artist: String, onDismiss: () -> Unit) {
    InOverlay { com.sound.to.haptics.ui.apple.PlayerStyle {
        BackHandler(onBack = onDismiss)
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.4f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            Column(Modifier.widthIn(max = 300.dp).fillMaxWidth(0.82f).pointerInput(Unit) {}.glassCard(26)) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 19.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Song Info", style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, fontWeight = FontWeight.W600), color = Color.White, textAlign = TextAlign.Center)
                    Text(title, modifier = Modifier.padding(top = 4.dp), fontSize = 13.sp, lineHeight = 17.sp, color = Color.White, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (artist.isNotBlank()) Text(artist, fontSize = 13.sp, lineHeight = 17.sp, color = Color.White.copy(alpha = 0.6f), textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Box(Modifier.fillMaxWidth().height(0.5.dp).background(Color.White.copy(alpha = 0.14f)))
                rows.forEachIndexed { i, (label, value) ->
                    if (i > 0) Box(Modifier.padding(start = 16.dp).fillMaxWidth().height(0.5.dp).background(Color.White.copy(alpha = 0.14f)))
                    Row(Modifier.fillMaxWidth().heightIn(min = 44.dp).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(label, fontSize = 15.sp, color = Color.White.copy(alpha = 0.6f))
                        Spacer(Modifier.width(12.dp))
                        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                            if (value == null) MenuSpinner() else Text(value, fontSize = 15.sp, color = Color.White, textAlign = TextAlign.End)
                        }
                    }
                }
                Box(Modifier.fillMaxWidth().height(0.5.dp).background(Color.White.copy(alpha = 0.14f)))
                Box(
                    Modifier.fillMaxWidth().height(50.dp).clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) { Text("Done", fontSize = 17.sp, fontWeight = FontWeight.W600, color = Color.White) }
            }
        }
    } }
}

@Composable
fun AddToPlaylistSheet(song: BitChordSongItem, playlists: List<BitChordPlaylistItem>, onPick: (BitChordPlaylistItem) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            BcArtwork(song.thumbnailUrl, px = 226, shape = RoundedCornerShape(8.dp), modifier = Modifier.size(52.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(song.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(song.artist, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Text("Add to playlist", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 22.dp, end = 22.dp, top = 16.dp, bottom = 4.dp))
        if (playlists.isEmpty()) {
            Text("No playlists yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 22.dp, vertical = 14.dp))
        }
        Column(Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState())) {
            playlists.filter { !it.id.removePrefix("VL").startsWith("LM") }.forEach { p ->
                Row(
                    Modifier.fillMaxWidth().clickable { onPick(p) }.padding(horizontal = 22.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BcArtwork(p.thumbnailUrl, px = 226, shape = RoundedCornerShape(6.dp), modifier = Modifier.size(44.dp))
                    Spacer(Modifier.width(14.dp))
                    Text(p.name, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun LyricsOffsetSheet() {
    val offsetMs by PlayerPrefs.lyricsOffsetMs.collectAsState()
    val tap = rememberTap()
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Lyrics offset", style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp, fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.fillMaxWidth().padding(start = 4.dp))
        Text(
            "Move the lyrics earlier or later if they're out of time with the song.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth().padding(start = 4.dp, top = 3.dp, bottom = 14.dp),
        )
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.05f)).padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(String.format(Locale.getDefault(), "%+.1f s", offsetMs / 1_000f), style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onBackground)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StepButton("−", enabled = offsetMs > PlayerPrefs.MIN_LYRICS_OFFSET_MS) { tap(); PlayerPrefs.setLyricsOffsetMs(offsetMs - 100) }
                ThinSlider(
                    value = (offsetMs - PlayerPrefs.MIN_LYRICS_OFFSET_MS).toFloat() / (PlayerPrefs.MAX_LYRICS_OFFSET_MS - PlayerPrefs.MIN_LYRICS_OFFSET_MS),
                    onValueChange = { f ->
                        val raw = PlayerPrefs.MIN_LYRICS_OFFSET_MS + f.coerceIn(0f, 1f) * (PlayerPrefs.MAX_LYRICS_OFFSET_MS - PlayerPrefs.MIN_LYRICS_OFFSET_MS)
                        PlayerPrefs.setLyricsOffsetMs((raw / 100).roundToInt() * 100)
                    },
                    idleHeight = 6.dp,
                    activeHeight = 10.dp,
                    modifier = Modifier.weight(1f),
                )
                StepButton("+", enabled = offsetMs < PlayerPrefs.MAX_LYRICS_OFFSET_MS) { tap(); PlayerPrefs.setLyricsOffsetMs(offsetMs + 100) }
            }
        }
        Text(
            "Reset",
            style = MaterialTheme.typography.labelLarge,
            color = Color.White.copy(alpha = if (offsetMs == 0) 0.35f else 0.8f),
            modifier = Modifier.padding(top = 12.dp).clip(CircleShape).clickable(enabled = offsetMs != 0) { tap(); PlayerPrefs.setLyricsOffsetMs(0) }.padding(horizontal = 18.dp, vertical = 9.dp),
        )
    }
}

@Composable
fun HapticsSheet(sensitivity: Float, onSensitivity: (Float) -> Unit, ready: Boolean, applying: Boolean, onRebuild: () -> Unit) {
    val settings by com.sound.to.haptics.settings.AppSettings.state.collectAsState()
    val transient = settings.hapticEngine == com.sound.to.haptics.settings.HapticEngine.TRANSIENT
    val tap = rememberTap()
    val nudge = { v: Float -> tap(); onSensitivity(((v * 20).roundToInt() / 20f).coerceIn(0f, 1f)) }
    val card = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.05f))
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Text("Haptics", style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp, fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.padding(start = 4.dp))
        Text(
            when {
                !transient -> "Smooth vibration that follows the whole song."
                applying -> "Applying…"
                !ready -> "This song's haptic track is still being prepared."
                else -> "Taps, textures and vibrations played with the music."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
            modifier = Modifier.padding(start = 4.dp, top = 3.dp, bottom = 14.dp),
        )
        Column(card.padding(horizontal = 12.dp, vertical = 14.dp)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Intensity", style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, lineHeight = 21.sp, letterSpacing = (-0.3).sp), color = MenuInk.label, modifier = Modifier.weight(1f))
                Text("${(sensitivity * 100).roundToInt()}%", fontSize = 15.sp, color = MenuInk.secondary)
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StepButton("−", enabled = sensitivity > 0f) { nudge(sensitivity - 0.05f) }
                ThinSlider(value = sensitivity, onValueChange = { onSensitivity(it.coerceIn(0f, 1f)) }, idleHeight = 6.dp, activeHeight = 10.dp, modifier = Modifier.weight(1f))
                StepButton("+", enabled = sensitivity < 1f) { nudge(sensitivity + 0.05f) }
            }
        }
        if (transient) {
            Spacer(Modifier.height(12.dp))
            Column(card.padding(vertical = 4.dp)) {
                com.sound.to.haptics.settings.HapticsMode.entries.forEachIndexed { i, mode ->
                    if (i > 0) MenuSeparator()
                    MenuRow(
                        mode.label,
                        if (settings.hapticsMode == mode) Icons.Rounded.Check else null,
                        onClick = { tap(); com.sound.to.haptics.settings.AppSettings.setHapticsMode(mode) },
                        description = mode.description,
                        iconTint = GlassAccentRed,
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Column(card.padding(vertical = 4.dp)) {
            MenuRow("Rebuild Haptic Track", Icons.Rounded.Refresh, onClick = { tap(); onRebuild() })
        }
    }
}
