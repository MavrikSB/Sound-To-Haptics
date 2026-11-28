package com.sound.to.haptics.ui.bitchord

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sound.to.haptics.bitchord.data.lyrics.bc.LyricLine as TimedLine

private val WIPE_FEATHER = 30.dp

const val UNSUNG_ALPHA = 0.45f
const val UNSUNG_ALPHA_STRIP = 0.55f
private const val GLOW_ALPHA = 0.62f
private val GLOW_RADIUS = 6.dp

@Composable
internal fun SweptLyricText(
    text: String,
    line: TimedLine,
    position: () -> Long,
    style: TextStyle,
    dimAlpha: Float,
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    feather: Boolean = true,
    softWrap: Boolean = true,
    fill: Boolean = false,
    glow: Boolean = false,
) {
    val textModifier = if (fill) Modifier.fillMaxWidth() else Modifier
    val glowPx = with(androidx.compose.ui.platform.LocalDensity.current) { GLOW_RADIUS.toPx() }
    val sungStyle = if (glow) style.copy(shadow = androidx.compose.ui.graphics.Shadow(color.copy(alpha = GLOW_ALPHA), androidx.compose.ui.geometry.Offset.Zero, glowPx)) else style
    var layout by remember(line) { mutableStateOf<TextLayoutResult?>(null) }
    Box(modifier) {
        Text(
            text = text,
            style = style,
            color = color.copy(alpha = dimAlpha),
            maxLines = maxLines,
            overflow = overflow,
            softWrap = softWrap,
            onTextLayout = { layout = it },
            modifier = textModifier,
        )
        Text(
            text = text,
            style = sungStyle,
            color = color,
            maxLines = maxLines,
            overflow = overflow,
            softWrap = softWrap,
            modifier = textModifier
                .graphicsLayer { compositingStrategy = if (feather) CompositingStrategy.Offscreen else CompositingStrategy.Auto }
                .drawWithContent {
                    val at = position()
                    when {
                        at >= line.endMs -> drawContent()
                        at <= line.timeMs -> Unit
                        else -> layout?.let { sweepTo(it, line.revealedChars(at), line.sweepSpans, feather) }
                    }
                },
        )
    }
}

private fun ContentDrawScope.sweepTo(layout: TextLayoutResult, revealedChars: Float, spans: List<IntRange>, feather: Boolean) {
    if (revealedChars <= 0f) return
    val textLen = layout.layoutInput.text.length
    if (revealedChars >= textLen) {
        drawContent()
        return
    }
    val offset = layout.getLineStart(0).coerceIn(0, (textLen - 1).coerceAtLeast(0))
    val rtl = layout.getParagraphDirection(offset) == ResolvedTextDirection.Rtl
    for (visualLine in 0 until layout.lineCount) {
        val lineStart = layout.getLineStart(visualLine)
        val lineEndAll = layout.getLineEnd(visualLine, visibleEnd = false)
        if (revealedChars <= lineStart) return
        val cut = revealedChars < lineEndAll
        val charPos = if (cut) {
            horizontalAt(layout, revealedChars, visualLine, spans)
        } else {
            if (rtl) layout.getLineLeft(visualLine) else layout.getLineRight(visualLine)
        }
        val lineLeft = layout.getLineLeft(visualLine)
        val lineRight = layout.getLineRight(visualLine)
        val safeCharPos = charPos.coerceIn(lineLeft, lineRight)
        val featherPx = if (feather && cut) {
            minOf(WIPE_FEATHER.toPx(), if (rtl) lineRight - safeCharPos else safeCharPos - lineLeft)
        } else {
            0f
        }
        val lead = if (rtl) (safeCharPos - featherPx).coerceAtLeast(lineLeft) else (safeCharPos + featherPx).coerceAtMost(lineRight)
        val (clipLeft, clipRight) = if (rtl) lead to lineRight else lineLeft to lead
        if (clipLeft >= clipRight) continue
        val top = layout.getLineTop(visualLine)
        val bottom = layout.getLineBottom(visualLine)
        clipRect(left = clipLeft, top = top, right = clipRight, bottom = bottom) {
            this@sweepTo.drawContent()
        }
        if (featherPx < 0.5f) continue
        clipRect(top = top, bottom = bottom) {
            drawRect(
                brush = Brush.horizontalGradient(
                    0f to Color.White,
                    1f to Color.Transparent,
                    startX = safeCharPos,
                    endX = if (rtl) safeCharPos - featherPx else safeCharPos + featherPx,
                ),
                blendMode = BlendMode.DstIn,
            )
        }
    }
}

private fun horizontalAt(layout: TextLayoutResult, chars: Float, visualLine: Int, spans: List<IntRange>): Float {
    val lineStart = layout.getLineStart(visualLine)
    val lineEndVisible = layout.getLineEnd(visualLine, visibleEnd = true)
    val lineEndAll = layout.getLineEnd(visualLine, visibleEnd = false)
    val word = spans.firstOrNull { chars >= it.first && chars < it.last + 1 }
    if (word != null && word.first >= lineStart && word.last + 1 <= lineEndVisible) {
        val from = layout.xOn(word.first, visualLine)
        val to = layout.xOn(word.last + 1, visualLine)
        return from + (to - from) * (chars - word.first) / (word.last + 1 - word.first)
    }
    val index = chars.toInt().coerceIn(lineStart, lineEndAll)
    val here = layout.xOn(index, visualLine)
    val rawNext = index + 1
    val textLen = layout.layoutInput.text.length
    val spills = layout.getLineForOffset(rawNext.coerceIn(0, textLen)) != visualLine
    val next = if (spills) {
        if (rawNext > lineEndVisible) {
            val rtl = layout.getParagraphDirection(visualLine.coerceAtMost(lineEndAll).coerceIn(0, (textLen - 1).coerceAtLeast(0))) == ResolvedTextDirection.Rtl
            if (rtl) layout.getLineLeft(visualLine) else layout.getLineRight(visualLine)
        } else {
            layout.xOn(rawNext.coerceAtMost(lineEndVisible), visualLine)
        }
    } else {
        layout.xOn(rawNext, visualLine)
    }
    return here + (next - here) * (chars - index)
}

private fun TextLayoutResult.xOn(offset: Int, visualLine: Int): Float {
    val lineStart = getLineStart(visualLine)
    val lineEndVisible = getLineEnd(visualLine, visibleEnd = true)
    val lineLeft = getLineLeft(visualLine)
    val lineRight = getLineRight(visualLine)
    val rtl = getParagraphDirection(lineStart.coerceIn(0, (layoutInput.text.length - 1).coerceAtLeast(0))) == ResolvedTextDirection.Rtl
    return when {
        offset <= lineStart -> if (rtl) lineRight else lineLeft
        offset >= lineEndVisible -> if (rtl) lineLeft else lineRight
        else -> getHorizontalPosition(offset, usePrimaryDirection = true).coerceIn(lineLeft, lineRight)
    }
}
