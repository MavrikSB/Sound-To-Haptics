package com.sound.to.haptics.ui.bitchord

import android.view.TextureView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import com.sound.to.haptics.bitchord.data.canvas.MotionArtwork

private const val FRAME_WIDTH_PX = 48
private const val FRAME_EVERY_MS = 120L

@Composable
internal fun rememberMotionArtwork(item: com.sound.to.haptics.bitchord.BitChordSongItem?): MotionArtwork? {
    val context = LocalContext.current
    val prefs = com.sound.to.haptics.settings.AppSettings.state.collectAsState().value
    return produceState<MotionArtwork?>(null, item?.videoId, prefs.animatedCover, prefs.animatedCoverCellular) {
        val metered = (context.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager)?.isActiveNetworkMetered ?: false
        if (item == null || !prefs.animatedCover || (metered && !prefs.animatedCoverCellular)) {
            value = null
            return@produceState
        }
        value = com.sound.to.haptics.bitchord.data.canvas.MotionArtworkRepository.cached(item.videoId)
        value = com.sound.to.haptics.bitchord.data.canvas.MotionArtworkRepository.forSong(item.videoId, item.title, item.artist)
    }.value
}

@Composable
fun MotionArtworkVideo(
    video: MotionArtwork,
    paused: Boolean,
    onRendered: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    onFrame: (androidx.compose.ui.graphics.ImageBitmap) -> Unit = {},
    onAspect: (Float) -> Unit = {},
) {
    var texture by remember { mutableStateOf<TextureView?>(null) }
    val frameOut by rememberUpdatedState(onFrame)
    val context = LocalContext.current
    var url by remember(video) { mutableStateOf(video.url) }
    var aspect by remember(video) { mutableFloatStateOf(0f) }
    var rendered by remember(video) { mutableStateOf(false) }
    var foreground by remember { mutableStateOf(true) }
    val report by rememberUpdatedState(onRendered)
    val player = remember {
        ExoPlayer.Builder(context).build().apply {
            volume = 0f
            repeatMode = Player.REPEAT_MODE_ONE
            trackSelectionParameters = trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true).build()
        }
    }
    DisposableEffect(player, video) {
        val listener = object : Player.Listener {
            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) aspect = videoSize.width * videoSize.pixelWidthHeightRatio / videoSize.height
            }

            override fun onRenderedFirstFrame() {
                rendered = true
            }

            override fun onPlayerError(error: PlaybackException) {
                val alternate = video.fallbackUrl
                if (alternate != null && alternate != url) url = alternate else rendered = false
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    DisposableEffect(player) {
        onDispose {
            report(false)
            player.release()
        }
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) foreground = true
            if (event == Lifecycle.Event.ON_STOP) foreground = false
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(url) {
        rendered = false
        player.setMediaItem(MediaItem.fromUri(url))
        player.prepare()
    }
    LaunchedEffect(foreground, paused) { player.playWhenReady = foreground && !paused }
    LaunchedEffect(rendered) { report(rendered) }
    LaunchedEffect(aspect) { onAspect(aspect) }
    LaunchedEffect(rendered, paused, foreground) {
        if (!rendered || paused || !foreground) return@LaunchedEffect
        while (true) {
            val view = texture
            if (view != null && view.isAvailable && view.width > 0 && view.height > 0) {
                val w = FRAME_WIDTH_PX
                val h = (w * view.height / view.width).coerceAtLeast(1)
                view.getBitmap(w, h)?.let { frameOut(it.asImageBitmap()) }
            }
            kotlinx.coroutines.delay(FRAME_EVERY_MS)
        }
    }
    val alpha by animateFloatAsState(if (rendered) 1f else 0f, tween(600), label = "motionArtwork")
    BoxWithConstraints(modifier.clipToBounds().graphicsLayer { this.alpha = alpha }, contentAlignment = Alignment.Center) {
        val clip = if (aspect > 0f) aspect else 1f
        val box = if (maxHeight.value > 0f) maxWidth / maxHeight else 1f
        val width = if (clip > box) maxHeight * clip else maxWidth
        val height = if (clip > box) maxHeight else maxWidth / clip
        AndroidView(
            factory = { TextureView(it).also { view -> player.setVideoTextureView(view); texture = view } },
            modifier = Modifier.requiredSize(width, height),
        )
    }
}
