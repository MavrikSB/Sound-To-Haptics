package com.sound.to.haptics.ui.bitchord

import com.sound.to.haptics.bitchord.data.model.openableArtists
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
    val onLyricsOffset: () -> Unit,
    val signedIn: Boolean,
    val playerRows: Boolean = true,
    val disliked: Boolean = false,
    val onToggleDislike: (() -> Unit)? = null,
    val onStartRadio: (() -> Unit)? = null,
    val onDownload: (() -> Unit)? = null,
    val downloading: () -> Boolean = { false },
    val onCancelDownload: () -> Unit = {},
    val onPickArtist: (List<com.sound.to.haptics.bitchord.data.model.ArtistRef>) -> Unit = {},
    val onCopyLog: (() -> Unit)? = null,
    val fromQueue: Boolean = false,
    val isVideo: Boolean = false,
    val versionMissing: Boolean = false,
    val onToggleVersion: (() -> Unit)? = null,
)

@Composable
fun SongActionsMenu(song: BitChordSongItem, liked: Boolean, actions: SongMenuActions, onClose: () -> Unit) {
    var page by remember(song.videoId) { mutableStateOf(MenuPage.ROWS) }
    val downloading = actions.downloading()
    var saved by remember(song.videoId, downloading) { mutableStateOf(actions.isSaved()) }
    var showingInfo by remember(song.videoId) { mutableStateOf(false) }
    if (showingInfo) SongInfoDialog(com.sound.to.haptics.bitchord.data.model.Song(song.videoId, song.title, song.artist, song.thumbnailUrl)) { showingInfo = false }
    val links by produceState<LinksState>(LinksState.Loading, song.videoId) {
        value = actions.links()?.let { LinksState.Ready(it) } ?: LinksState.None
    }
    val context = androidx.compose.ui.platform.LocalContext.current
    when (page) {
        MenuPage.SLEEP -> SleepTimerPicker(onBack = { page = MenuPage.ROWS }, onCustom = { page = MenuPage.SLEEP_CUSTOM })
        MenuPage.SLEEP_CUSTOM -> CustomSleepTimerPage(onBack = { page = MenuPage.SLEEP }, onStart = { SleepTimer.start(it); page = MenuPage.ROWS })
        MenuPage.ROWS -> {
            MenuQuickActions {
                MenuQuickAction(
                    icon = if (liked) com.sound.to.haptics.ui.icons.SfIcons.StarFill else com.sound.to.haptics.ui.icons.SfIcons.Star,
                    label = "Like",
                    tint = if (liked) Color.White else null,
                    onClick = actions.onToggleLike,
                )
                if (actions.signedIn && actions.onToggleDislike != null) {
                    MenuQuickAction(
                        icon = if (actions.disliked) com.sound.to.haptics.ui.icons.BrokenHeart.Fill else com.sound.to.haptics.ui.icons.BrokenHeart.Outline,
                        label = "Dislike",
                        tint = if (actions.disliked) Color.White else null,
                        onClick = actions.onToggleDislike,
                    )
                }
                MenuQuickAction(com.sound.to.haptics.ui.icons.SfIcons.Share, "Share") {
                    onClose()
                    val send = android.content.Intent(android.content.Intent.ACTION_SEND)
                        .setType("text/plain")
                        .putExtra(android.content.Intent.EXTRA_TEXT, "https://music.youtube.com/watch?v=${song.videoId}")
                    context.startActivity(android.content.Intent.createChooser(send, null).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            }
            actions.onToggleVersion?.let { toggle ->
                MenuSeparator()
                MenuRow(
                    when {
                        actions.versionMissing && actions.isVideo -> "No audio version found for this video"
                        actions.versionMissing -> "No video version found for this song"
                        actions.isVideo -> "Convert to audio"
                        else -> "Convert to video"
                    },
                    if (actions.isVideo) com.sound.to.haptics.ui.icons.SfIcons.MusicNote else com.sound.to.haptics.ui.icons.SfIcons.Video,
                    enabled = !actions.versionMissing,
                    onClick = { onClose(); toggle() },
                )
            }
            if (actions.signedIn) {
                MenuSeparator()
                MenuRow("Add to playlist", com.sound.to.haptics.ui.icons.SfIcons.AddToPlaylist, onClick = { onClose(); actions.onAddToPlaylist() })
            }
            MenuSeparator()
            actions.onStartRadio?.let { radio ->
                MenuRow("Start radio", com.sound.to.haptics.ui.icons.SfIcons.Radio, onClick = { onClose(); radio() })
            }
            if (!actions.fromQueue) {
                MenuRow("Play next", com.sound.to.haptics.ui.icons.SfIcons.PlayNext, onClick = { onClose(); actions.onPlayNext() })
                MenuRow("Add to queue", com.sound.to.haptics.ui.icons.SfIcons.PlayLast, onClick = { onClose(); actions.onAddToQueue() })
            }
            when {
                saved -> MenuRow(
                    "Saved to Downloads",
                    com.sound.to.haptics.ui.icons.SfIcons.Downloaded,
                    value = "Delete",
                    iconTint = Color.White,
                    onClick = { actions.onDeleteSaved(); saved = false },
                )
                downloading -> MenuRow("Downloading", com.sound.to.haptics.ui.icons.SfIcons.Download, value = "Cancel", iconTint = Color.White, onClick = actions.onCancelDownload)
                actions.onDownload != null -> MenuRow("Download", com.sound.to.haptics.ui.icons.SfIcons.Download, onClick = { actions.onDownload.invoke() })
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
                    val credited = l.song.openableArtists()
                    credited.firstOrNull()?.let { lead ->
                        MenuRow("Open artist", com.sound.to.haptics.ui.icons.SfIcons.Artist, description = song.artist.takeIf { it.isNotBlank() }, onClick = {
                            onClose()
                            if (credited.size > 1) actions.onPickArtist(credited) else actions.onOpenArtist(lead.browseId.orEmpty(), lead.name)
                        })
                    }
                }
                LinksState.None -> Unit
            }
            MenuRow("Song Info", com.sound.to.haptics.ui.icons.SfIcons.Info, onClick = { showingInfo = true })
            if (actions.playerRows) {
                MenuSeparator()
                MenuRow("Sleep timer", com.sound.to.haptics.ui.icons.SfIcons.SleepTimer, value = sleepTimerStatus(), onClick = { page = MenuPage.SLEEP })
                AutomixMenuRow(onClose)
                MenuRow("Lyrics offset", com.sound.to.haptics.ui.icons.SfIcons.Sliders, onClick = { onClose(); actions.onLyricsOffset() })
                actions.onCopyLog?.let { copy ->
                    MenuRow("Copy log", com.sound.to.haptics.ui.icons.SfIcons.Bug, onClick = { onClose(); copy() })
                }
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
private fun SleepTimerPicker(onBack: () -> Unit, onCustom: () -> Unit) {
    val chosen by SleepTimer.minutes.collectAsState()
    val afterTrack by SleepTimer.afterTrack.collectAsState()
    val countdown = sleepTimerCountdown()
    val custom = chosen?.takeIf { it !in SleepTimer.PRESETS }
    Column(Modifier.fillMaxWidth()) {
        MenuPageHeader(
            title = "Sleep timer",
            subtitle = when {
                countdown != null -> "$countdown until playback pauses"
                afterTrack -> "Pausing when this song ends"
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
        Box(Modifier.fillMaxWidth().height(0.5.dp).background(MenuInk.separator))
        val fadeOut = com.sound.to.haptics.settings.AppSettings.state.collectAsState().value.sleepFadeOut
        MenuRow("Fade out before pausing", if (fadeOut) com.sound.to.haptics.ui.icons.SfIcons.Check else null, iconTint = Color.White, onClick = { com.sound.to.haptics.settings.AppSettings.setSleepFadeOut(!fadeOut) })
        if (chosen != null || afterTrack) {
            MenuRow("Turn off timer", com.sound.to.haptics.ui.icons.SfIcons.Close, onClick = { SleepTimer.cancel(); onBack() })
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
        MenuRow("Start timer", com.sound.to.haptics.ui.icons.SfIcons.SleepTimer, onClick = { onStart(minutes) })
    }
}

@Composable
private fun MenuPageHeader(title: String, subtitle: String, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 22.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) { Icon(com.sound.to.haptics.ui.icons.SfIcons.ArrowBack, contentDescription = "Back", tint = MenuInk.label) }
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
    MenuRow(label, if (selected) com.sound.to.haptics.ui.icons.SfIcons.Check else null, onClick = onClick, iconTint = Color.White)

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
fun AddToPlaylistSheet(song: BitChordSongItem, playlists: List<BitChordPlaylistItem>, count: Int = 1, onPick: (BitChordPlaylistItem) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            BcArtwork(song.thumbnailUrl, px = 226, shape = RoundedCornerShape(8.dp), modifier = Modifier.size(52.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(if (count > 1) "$count songs" else song.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(if (count > 1) "${song.title} and ${count - 1} more" else song.artist, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
