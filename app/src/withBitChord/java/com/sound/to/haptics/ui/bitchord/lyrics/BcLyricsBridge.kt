package com.sound.to.haptics.ui.bitchord.lyrics

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.sound.to.haptics.bitchord.data.lyrics.bc.LyricLine
import com.sound.to.haptics.bitchord.data.lyrics.bc.withBackgroundVocals

internal fun bcLines(lines: List<com.sound.to.haptics.bitchord.data.lyrics.LyricLine>, synced: Boolean): List<LyricLine> =
    lines.map { it.timed ?: LyricLine(if (synced) it.timeMs else 0L, it.text) }
        .map { if (it.text.isMusicMark()) it.copy(text = "", words = emptyList()) else it }
        .let { if (synced) it.withBackgroundVocals() else it }

internal fun String.isMusicMark(): Boolean = isNotEmpty() && all { it in "♩♪♫♬" || it.isWhitespace() }

internal fun LyricLine.sungAlongside(text: String): LyricLine =
    if (!isWordSynced) LyricLine(timeMs, text) else LyricLine(timeMs, text, sungUntilMs = words.last().endMs, timingSource = this)

@Composable
internal fun BcLyricsPanel(
    lines: List<LyricLine>,
    subLines: List<String>?,
    trackKey: String,
    playback: PlaybackPosition,
    isPlaying: Boolean,
    onSeekToLine: (Long) -> Unit,
    controlsOpen: Boolean,
    onRevealControls: () -> Unit,
    onHideControls: () -> Unit,
    picked: Set<Int>?,
    onPick: (Int) -> Unit,
    onStartPick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val playhead = remember(playback) { LyricPlayhead(playback, mutableIntStateOf(0)) }
    val sub = remember(lines, subLines) {
        subLines?.let { texts -> lines.mapIndexed { i, line -> line.sungAlongside(texts.getOrElse(i) { "" }) } }
    }
    LyricsPanel(
        lines = lines,
        subLines = sub,
        trackKey = trackKey,
        playhead = playhead,
        looking = true,
        isPlaying = isPlaying,
        onSeekToLine = onSeekToLine,
        controlsOpen = controlsOpen,
        onRevealControls = onRevealControls,
        onHideControls = onHideControls,
        canPick = true,
        picking = picked != null,
        picked = picked.orEmpty(),
        onPickLine = onStartPick,
        onTogglePick = onPick,
        modifier = modifier,
    )
}

@Composable
internal fun BcLyricStrip(
    lines: List<LyricLine>,
    trackKey: String,
    playback: PlaybackPosition,
    isPlaying: Boolean,
    durationMs: Long,
    unavailable: Boolean,
    onClick: () -> Unit,
) {
    val playhead = remember(playback) { LyricPlayhead(playback, mutableIntStateOf(0)) }
    CurrentLyricStrip(lines, trackKey, playhead, isPlaying, durationMs, unavailable, "Loading lyrics…", onClick)
}
