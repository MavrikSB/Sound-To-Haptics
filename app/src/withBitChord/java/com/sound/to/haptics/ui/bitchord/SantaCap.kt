package com.sound.to.haptics.ui.bitchord

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import com.sound.to.haptics.ui.rasterize
import kotlinx.coroutines.launch

private const val LOGO_ASPECT = 730f / 484f
private const val CAP_BRIM_TO_LOGO = 0.66f
private const val CAP_ANCHOR_X = 0.52f
private const val CAP_ANCHOR_Y = 0.21f
private const val CAP_TILT = -18f

@Composable
internal fun FestiveWordmark(height: Dp, onTap: () -> Unit) {
    val capWidth = height * LOGO_ASPECT * (CAP_BRIM_TO_LOGO / CAP_BRIM_WIDTH)
    val capHeight = capWidth * (CAP_UNITS_H / CAP_UNITS_W)
    val capX = height * LOGO_ASPECT * CAP_ANCHOR_X - capWidth * CAP_BRIM_X
    val capY = height * CAP_ANCHOR_Y - capHeight * CAP_BRIM_Y
    val scope = rememberCoroutineScope()
    val tick = rememberTap()
    val wobble = remember { Animatable(0f) }
    val tap = {
        tick()
        onTap()
        scope.launch {
            wobble.snapTo(0f)
            wobble.animateTo(0f, spring(dampingRatio = 0.28f, stiffness = 260f), initialVelocity = 420f)
        }
        Unit
    }
    Box(
        Modifier
            .padding(top = (-capY - 8.dp).coerceAtLeast(0.dp))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = tap),
    ) {
        BcWordmark(height = height)
        SantaCap(
            Modifier
                .matchParentSize()
                .wrapContentSize(Alignment.TopStart, unbounded = true)
                .offset(capX, capY)
                .size(capWidth, capHeight)
                .graphicsLayer {
                    rotationZ = CAP_TILT + wobble.value
                    transformOrigin = TransformOrigin(CAP_BRIM_X, CAP_BRIM_Y)
                }
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClickLabel = "Play Christmas music", onClick = tap),
        )
    }
}

const val CAP_UNITS_W = 108f
const val CAP_UNITS_H = 108f

const val CAP_BRIM_X = 50f / CAP_UNITS_W
const val CAP_BRIM_Y = 95.5f / CAP_UNITS_H

const val CAP_BRIM_WIDTH = 84f / CAP_UNITS_W

@Composable
fun SantaCap(modifier: Modifier = Modifier) {
    Spacer(
        modifier.drawWithCache {
            val image = rasterize(size) { scale(size.width / CAP_UNITS_W, size.height / CAP_UNITS_H, Offset.Zero) { drawCap() } }
            onDrawBehind { image?.let { drawImage(it) } }
        },
    )
}

private fun radial(cx: Float, cy: Float, r: Float, vararg stops: Pair<Float, Color>): Brush =
    Brush.radialGradient(*stops, center = Offset(cx, cy), radius = r)

private fun linear(x0: Float, y0: Float, x1: Float, y1: Float, vararg stops: Pair<Float, Color>): Brush =
    Brush.linearGradient(*stops, start = Offset(x0, y0), end = Offset(x1, y1))

private fun quad(t: Float, a: Float, b: Float, c: Float): Float {
    val u = 1 - t
    return u * u * a + 2 * u * t * b + t * t * c
}

private const val BRIM_L = 8f
private const val BRIM_R = 92f

private const val BRIM_TOP_Y = 70f
private const val BRIM_TOP_CTRL = 84f
private const val BRIM_BOT_Y = 88f
private const val BRIM_BOT_CTRL = 103f
private const val POM_X = 93f
private const val POM_Y = 44f
private const val POM_R = 8.6f

private val FurLit = Color(0xFFFFFFFF)
private val FurMid = Color(0xFFEEEBE6)
private val FurShade = Color(0xFFC9C3BA)

private fun DrawScope.drawCap() {
    val all = Size(CAP_UNITS_W + 4, CAP_UNITS_H + 4)

    scale(1f, 0.22f, pivot = Offset(50f, 97f)) {
        drawCircle(
            radial(50f, 97f, 46f, 0f to Color.Black.copy(alpha = 0.28f), 1f to Color.Transparent),
            radius = 46f,
            center = Offset(50f, 97f),
        )
    }

    val body = Path().apply {
        moveTo(10f, 80f)
        cubicTo(12f, 52f, 28f, 22f, 56f, 11f)
        cubicTo(72f, 5f, 89f, 13f, 95f, 38f)
        cubicTo(93f, 40.5f, 90.5f, 41.5f, 88.5f, 41f)
        cubicTo(85f, 30f, 78f, 25f, 71f, 27f)
        cubicTo(79f, 44f, 85f, 62f, 90f, 80f)
        close()
    }
    drawPath(
        body,
        radial(
            34f, 32f, 78f,
            0f to Color(0xFFF2493F), 0.42f to Color(0xFFC9161E), 0.8f to Color(0xFF8E0F14), 1f to Color(0xFF5E080B),
        ),
    )
    clipPath(body) {
        drawRect(linear(96f, 30f, 58f, 46f, 0f to Color(0x8C280000), 1f to Color.Transparent), size = all)

        drawPath(
            Path().apply {
                moveTo(71.5f, 28f)
                cubicTo(76f, 36f, 79f, 42f, 80f, 48f)
            },
            Color(0x73320000),
            style = Stroke(width = 2.4f, cap = StrokeCap.Round),
        )

        drawRect(radial(30f, 44f, 26f, 0f to Color(0x52FF7869), 1f to Color.Transparent), size = all)
        drawRect(radial(50f, 18f, 14f, 0f to Color(0x38FF9687), 1f to Color.Transparent), size = all)

        drawRect(linear(0f, 58f, 0f, 74f, 0f to Color.Transparent, 1f to Color(0x801E0000)), size = all)
    }

    val brim = Path().apply {
        moveTo(BRIM_L, BRIM_TOP_Y)
        cubicTo(36f, 79.33f, 64f, 79.33f, BRIM_R, BRIM_TOP_Y)
        cubicTo(98.5f, 71.5f, 98.5f, 87f, BRIM_R, BRIM_BOT_Y)
        cubicTo(64f, 98f, 36f, 98f, BRIM_L, BRIM_BOT_Y)
        cubicTo(1.5f, 87f, 1.5f, 71.5f, BRIM_L, BRIM_TOP_Y)
        close()
    }
    drawPath(brim, linear(0f, 68f, 0f, 98f, 0f to FurLit, 0.55f to FurMid, 1f to FurShade))
    val r = Random(7)
    fun next() = r.nextFloat()
    fun brimX(t: Float) = quad(t, BRIM_L, 50f, BRIM_R)
    fun brimTop(t: Float) = quad(t, BRIM_TOP_Y, BRIM_TOP_CTRL, BRIM_TOP_Y)
    fun brimBottom(t: Float) = quad(t, BRIM_BOT_Y, BRIM_BOT_CTRL, BRIM_BOT_Y)
    clipPath(brim) {
        repeat(40) {
            val t = next()
            val y = brimTop(t) + (brimBottom(t) - brimTop(t)) * (0.25f + next() * 0.7f)
            dent(brimX(t), y, 1.6f + next() * 2.2f)
        }
    }
    for (i in 0..34) {
        val t = i / 34f
        tuft(brimX(t) + (next() - 0.5f) * 1.6f, brimTop(t) + (next() - 0.45f) * 2.2f, 2.2f + next() * 1.8f)
    }
    for (i in 0..30) {
        val t = i / 30f
        tuft(brimX(t) + (next() - 0.5f) * 1.6f, brimBottom(t) - 1.2f - next() * 1.4f, 2f + next() * 1.6f)
    }
    repeat(70) {
        val t = next()
        val y = brimTop(t) + (brimBottom(t) - brimTop(t)) * (0.15f + next() * 0.65f)
        tuft(brimX(t), y, 1.8f + next() * 2f)
    }
    clipPath(brim) {
        drawRect(
            linear(0f, 0f, 100f, 0f, 0f to Color.Transparent, 0.7f to Color.Transparent, 1f to Color(0x2E3C3228)),
            size = all,
        )
    }

    drawCircle(radial(96f, 49f, 10f, 0f to Color(0x40000000), 1f to Color.Transparent), radius = 10f, center = Offset(95f, 48f))
    drawCircle(
        radial(90.5f, 41.5f, 10.5f, 0f to FurLit, 0.55f to FurMid, 1f to Color(0xFFBDB6AC)),
        radius = POM_R,
        center = Offset(POM_X, POM_Y),
    )
    val p = Random(11)
    for (i in 0 until 24) {
        val a = i / 24f * 2 * PI.toFloat() + p.nextFloat() * 0.3f
        val d = 7.4f + p.nextFloat() * 1.4f
        tuft(POM_X + cos(a) * d, POM_Y + sin(a) * d, 1.8f + p.nextFloat() * 1.3f)
    }
    repeat(14) {
        val a = p.nextFloat() * 2 * PI.toFloat()
        val d = p.nextFloat() * 5.5f
        tuft(POM_X + cos(a) * d - 1, POM_Y + sin(a) * d - 1, 1.8f + p.nextFloat() * 1.6f)
    }
}

private fun DrawScope.tuft(x: Float, y: Float, r: Float) {
    drawCircle(
        radial(
            x - r * 0.2f, y - r * 0.25f, r,
            0f to Color.White.copy(alpha = 0.95f),
            0.5f to Color(0xFFF6F3EE).copy(alpha = 0.7f),
            1f to Color(0xFFE1DBD2).copy(alpha = 0f),
        ),
        radius = r,
        center = Offset(x, y),
    )
}

private fun DrawScope.dent(x: Float, y: Float, r: Float) {
    drawCircle(
        radial(x, y, r, 0f to Color(0x61968C80), 1f to Color(0x00968C80)),
        radius = r,
        center = Offset(x, y),
    )
}
