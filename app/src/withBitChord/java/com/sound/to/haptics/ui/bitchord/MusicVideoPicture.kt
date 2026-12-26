package com.sound.to.haptics.ui.bitchord

import android.os.SystemClock
import android.view.TextureView
import androidx.annotation.OptIn
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import com.sound.to.haptics.bitchord.data.Http
import com.sound.to.haptics.bitchord.data.innertube.InnerTubeXResolver
import com.sound.to.haptics.bitchord.playback.ChunkedDataSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.abs

private const val MAX_HEIGHT = 720
private const val MIN_VIDEO_ASPECT = 1.2f
private const val CHUNK_BYTES = 1L * 1024 * 1024
private const val SYNC_EVERY_MS = 250L
private const val SEEK_DRIFT_MS = 450L
private const val IGNORE_DRIFT_MS = 25L
private const val SEEK_COOLDOWN_MS = 1_500L
private const val SEEK_LEAD_MS = 250L
private const val MAX_ATTEMPTS = 3

internal fun pictureSpeed(driftMs: Long): Float =
    if (abs(driftMs) > IGNORE_DRIFT_MS) 1f + (-driftMs / 1000f).coerceIn(-0.1f, 0.1f) else 1f

private suspend fun findPicture(videoId: String, refused: Set<String>): InnerTubeXResolver.VideoStream? = withContext(Dispatchers.IO) {
    for (ageRestricted in listOf(false, true)) {
        val found = try {
            InnerTubeXResolver.extractVideo(videoId, MAX_HEIGHT, refused, ageRestricted)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
        if (found != null) return@withContext found
    }
    null
}

@OptIn(UnstableApi::class)
@Composable
internal fun MusicVideoPicture(videoId: String, position: () -> Long, isPlaying: Boolean, onShown: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val audioPosition by rememberUpdatedState(position)
    val playing by rememberUpdatedState(isPlaying)
    val shown by rememberUpdatedState(onShown)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var refused by remember(videoId) { mutableStateOf(emptySet<String>()) }
    var profile by remember(videoId) { mutableStateOf<String?>(null) }
    var rendered by remember(videoId) { mutableStateOf(false) }
    val player = remember {
        ExoPlayer.Builder(context).build().apply {
            volume = 0f
            trackSelectionParameters = trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true).build()
        }
    }
    DisposableEffect(player, videoId) {
        val listener = object : Player.Listener {
            override fun onRenderedFirstFrame() {
                rendered = true
            }

            override fun onPlayerError(error: PlaybackException) {
                rendered = false
                profile?.let { refused = refused + it }
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    DisposableEffect(player) {
        onDispose {
            shown(false)
            player.release()
        }
    }
    LaunchedEffect(rendered) { shown(rendered) }
    LaunchedEffect(videoId, refused) {
        if (refused.size >= MAX_ATTEMPTS) return@LaunchedEffect
        val stream = findPicture(videoId, refused)?.takeIf { it.aspect >= MIN_VIDEO_ASPECT } ?: return@LaunchedEffect
        profile = stream.profileId
        val upstream = OkHttpDataSource.Factory(Http.client).setDefaultRequestProperties(stream.headers)
        player.setMediaSource(
            ProgressiveMediaSource.Factory(ChunkedDataSource.Factory(upstream, CHUNK_BYTES)).createMediaSource(MediaItem.fromUri(stream.url)),
            audioPosition() + SEEK_LEAD_MS,
        )
        player.prepare()
        var lastSeek = SystemClock.elapsedRealtime()
        while (true) {
            val run = playing && lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
            if (player.playWhenReady != run) player.playWhenReady = run
            if (player.playbackState == Player.STATE_READY) {
                val drift = player.currentPosition - audioPosition()
                val now = SystemClock.elapsedRealtime()
                if (abs(drift) > SEEK_DRIFT_MS) {
                    if (now - lastSeek > SEEK_COOLDOWN_MS) {
                        lastSeek = now
                        player.seekTo(audioPosition() + if (run) SEEK_LEAD_MS else 0L)
                    }
                } else {
                    val speed = pictureSpeed(drift)
                    if (player.playbackParameters.speed != speed) player.setPlaybackSpeed(speed)
                }
            }
            delay(SYNC_EVERY_MS)
        }
    }
    val alpha by animateFloatAsState(if (rendered) 1f else 0f, tween(400), label = "musicVideo")
    AndroidView(
        factory = { TextureView(it).also(player::setVideoTextureView) },
        modifier = modifier.graphicsLayer { this.alpha = alpha },
    )
}
