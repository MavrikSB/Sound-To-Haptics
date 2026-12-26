package com.sound.to.haptics.ui.bitchord.lyrics

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicExternalOn
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.sound.to.haptics.haptics.karaoke.Karaoke
import com.sound.to.haptics.haptics.karaoke.KaraokeDevice
import com.sound.to.haptics.haptics.karaoke.KaraokeStatus
import com.sound.to.haptics.haptics.karaoke.KaraokeStem
import com.sound.to.haptics.ui.apple.AppleSpinner
import com.sound.to.haptics.ui.bitchord.ThinSlider
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

internal object KaraokeTouches {
    var count by mutableIntStateOf(0)
}

@Composable
internal fun KaraokeControl(enabled: Boolean = true, onTouch: () -> Unit = {}) {
    val on by Karaoke.enabled.collectAsState()
    val status by Karaoke.status.collectAsState()
    val unsupported by Karaoke.unsupported.collectAsState()
    val chrome = LocalPlayerChrome.current
    val touch = {
        KaraokeTouches.count++
        onTouch()
    }
    var explaining by remember { mutableStateOf(false) }
    LaunchedEffect(explaining) {
        if (explaining) {
            delay(EXPLAIN_MS)
            explaining = false
        }
    }

    val preparing = on && status == KaraokeStatus.Preparing
    val discAlpha by animateFloatAsState(if (on) 0.34f else 0.18f, label = "karaokeDisc")
    val tint = when {
        !enabled || unsupported -> chromeWhite(0.42f)
        on && status != KaraokeStatus.Singing && !preparing -> chromeWhite(0.42f)
        on -> Color.White.copy(alpha = if (chrome) CHROME_FULL_ALPHA else 1f)
        else -> chromeWhite(0.78f)
    }
    val description = when {
        !on -> "Sing along: turn the vocals down"
        preparing -> "Getting the vocals ready"
        else -> "Stop singing along"
    }
    val note = when {
        unsupported -> "Karaoke needs a high-performance phone. This one isn\u2019t fast enough to run it smoothly.".takeIf { explaining }
        !on -> null
        status == KaraokeStatus.NotOnThisOutput -> "Karaoke can\u2019t change audio on this output"
        status == KaraokeStatus.Failed -> "Karaoke couldn\u2019t read this song"
        preparing -> "Getting the vocals ready"
        else -> null
    }
    Box(
        modifier = Modifier
            .size(DISC)
            .clip(CircleShape)
            .additiveChrome(chrome)
            .background(Color.White.copy(alpha = discAlpha))
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    touch()
                    if (unsupported) explaining = true else Karaoke.setEnabled(!on)
                },
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        if (preparing) {
            AppleSpinner(color = tint, modifier = Modifier.size(16.dp))
        } else {
            Icon(Icons.Rounded.MicExternalOn, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
        }
        val shown = remember { MutableTransitionState(false) }
        shown.targetState = enabled && (on || note != null)
        if (shown.currentState || shown.targetState) {
            Popup(
                popupPositionProvider = remember { AboveAnchor() },
                properties = PopupProperties(focusable = false, clippingEnabled = false),
            ) {
                AnimatedVisibility(visibleState = shown, enter = fadeIn(), exit = fadeOut()) {
                    StemColumn(stems = on && !unsupported, note = note, onTouch = touch)
                }
            }
        }
    }
}

@Composable
private fun StemColumn(stems: Boolean, note: String?, onTouch: () -> Unit) {
    val saved by Karaoke.mix.collectAsState()
    val vocalsOnly by KaraokeDevice.vocalsOnly.collectAsState()
    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (note != null) {
            Text(
                note,
                color = Color.White.copy(alpha = 0.78f),
                fontSize = 12.sp,
                lineHeight = 16.sp,
                textAlign = TextAlign.End,
                modifier = Modifier.widthIn(max = 240.dp),
            )
        }
        if (stems) {
            for (stem in if (vocalsOnly) listOf(KaraokeStem.Vocals) else KaraokeStem.entries) {
                StemRow(stem, saved[stem]) {
                    onTouch()
                    Karaoke.setLevel(stem, it)
                }
            }
        }
    }
}

@Composable
private fun StemRow(stem: KaraokeStem, saved: Float, onChange: (Float) -> Unit) {
    var level by remember { mutableFloatStateOf(saved) }
    LaunchedEffect(saved) { level = saved }
    var beforeMute by remember { mutableFloatStateOf(1f) }
    val label = stem.label
    val set = { value: Float ->
        level = value.coerceIn(0f, 1f)
        onChange(level)
    }
    val muted = level <= 0.001f
    Row(verticalAlignment = Alignment.CenterVertically) {
        ThinSlider(
            value = level,
            onValueChange = set,
            idleHeight = 6.dp,
            activeHeight = 10.dp,
            modifier = Modifier
                .width(SLIDER)
                .padding(end = 10.dp)
                .semantics {
                    contentDescription = label
                    stateDescription = "${(level * 100).roundToInt()}%"
                    progressBarRangeInfo = ProgressBarRangeInfo(level, 0f..1f)
                    setProgress { set(it); true }
                },
        )
        Box(
            modifier = Modifier
                .size(DISC)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = if (muted) 0.12f else 0.26f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        if (muted) {
                            set(beforeMute.takeIf { it > 0.001f } ?: 1f)
                        } else {
                            beforeMute = level
                            set(0f)
                        }
                    },
                )
                .semantics { contentDescription = label },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                stem.icon,
                contentDescription = null,
                tint = Color.White.copy(alpha = if (muted) 0.45f else 1f),
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

private val KaraokeStem.label: String
    get() = when (this) {
        KaraokeStem.Vocals -> "Vocals"
        KaraokeStem.Drums -> "Drums"
        KaraokeStem.Bass -> "Bass"
        KaraokeStem.Other -> "Instruments"
    }

private val KaraokeStem.icon: ImageVector
    get() = when (this) {
        KaraokeStem.Vocals -> Icons.Rounded.Mic
        KaraokeStem.Drums -> DrumIcon
        KaraokeStem.Bass -> BassIcon
        KaraokeStem.Other -> Icons.Rounded.Piano
    }

private val DrumIcon: ImageVector by lazy {
    lineIcon("KaraokeDrum") {
        moveTo(6f, 3f); lineTo(10.5f, 8.2f)
        moveTo(18f, 3f); lineTo(13.5f, 8.2f)
        moveTo(4f, 11f)
        arcTo(8f, 2.8f, 0f, isMoreThanHalf = true, isPositiveArc = true, 20f, 11f)
        arcTo(8f, 2.8f, 0f, isMoreThanHalf = true, isPositiveArc = true, 4f, 11f)
        moveTo(4f, 11f); lineTo(4f, 17f)
        arcTo(8f, 2.8f, 0f, isMoreThanHalf = false, isPositiveArc = false, 20f, 17f)
        lineTo(20f, 11f)
    }
}

private val BassIcon: ImageVector by lazy {
    ImageVector.Builder("KaraokeBass", 24.dp, 24.dp, 24f, 24f)
        .path(fill = SolidColor(Color.White), pathFillType = PathFillType.EvenOdd) {
            moveTo(11.29f, 16.69f)
            arcTo(4.1f, 4.1f, 0f, isMoreThanHalf = true, isPositiveArc = true, 7.51f, 12.91f)
            arcTo(2.8f, 2.8f, 0f, isMoreThanHalf = true, isPositiveArc = true, 11.29f, 16.69f)
            close()
            moveTo(6.48f, 14.89f); lineTo(9.31f, 17.72f); lineTo(9.90f, 17.13f); lineTo(7.07f, 14.30f); close()
            moveTo(4.85f, 16.24f); lineTo(7.96f, 19.35f); lineTo(8.56f, 18.75f); lineTo(5.45f, 15.64f); close()
        }
        .path(stroke = SolidColor(Color.White), strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round) {
            moveTo(10f, 14.2f); lineTo(19f, 5.2f)
        }
        .path(stroke = SolidColor(Color.White), strokeLineWidth = 2.4f, strokeLineCap = StrokeCap.Round) {
            moveTo(18.9f, 5.3f); lineTo(21.3f, 2.9f)
        }
        .path(fill = SolidColor(Color.White)) {
            circle(20.24f, 6.44f, 0.5f)
            circle(20.86f, 5.82f, 0.5f)
            circle(21.48f, 5.2f, 0.5f)
            circle(22.1f, 4.58f, 0.5f)
        }
        .build()
}

private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
    moveTo(cx - r, cy)
    arcTo(r, r, 0f, isMoreThanHalf = true, isPositiveArc = true, cx + r, cy)
    arcTo(r, r, 0f, isMoreThanHalf = true, isPositiveArc = true, cx - r, cy)
    close()
}

private fun lineIcon(name: String, draw: PathBuilder.() -> Unit): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).path(
        stroke = SolidColor(Color.White),
        strokeLineWidth = 2f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
        pathBuilder = draw,
    ).build()

private class AboveAnchor : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val gap = (anchorBounds.height * 0.3f).roundToInt()
        val x = (anchorBounds.right - popupContentSize.width)
            .coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0))
        val above = anchorBounds.top - gap - popupContentSize.height
        return IntOffset(x, if (above >= 0) above else anchorBounds.bottom + gap)
    }
}

private val DISC = 34.dp
private val SLIDER = 132.dp
private const val EXPLAIN_MS = 4_000L
