package com.sound.to.haptics.ui.motion

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private const val SHEET_STIFFNESS = 195f
private const val FADE_LEAD = 0.15f
private const val FADE_FLOOR = 1f / 255f
private const val FLICK_DP_PER_SEC = 400f
private const val SCRIM_ALPHA = 0.32f

@Stable
class PlayerSheetState internal constructor(private val scope: CoroutineScope) {
    var progress by mutableFloatStateOf(0f)
        private set
    var shown by mutableStateOf(false)
        private set
    var travel = 0f
        internal set
    internal var flickPx = 1_200f

    internal var request: (Boolean) -> Unit = {}
    internal var miniArt: LayoutCoordinates? = null
    internal var miniCorner: Dp = 8.dp
    internal var targetInSheet: Rect? by mutableStateOf(null)
    internal var targetCorner: Dp = 10.dp
    internal var sheetOrigin = Offset.Zero
    internal var sheetCoords: LayoutCoordinates? = null
    private var job: Job? = null
    private var closing = false
    private var pulling = false
    private var pullStartNanos = 0L
    private var pullStartProgress = 0f

    val flying: Boolean get() = shown && progress < 1f

    fun open() {
        if (shown && !closing && progress >= 1f) return
        job?.cancel()
        closing = false
        shown = true
        val from = progress
        job = scope.launch { slide(from, 1f) }
    }

    fun close() {
        if (!shown || closing) return
        closing = true
        job?.cancel()
        val from = progress
        job = scope.launch {
            slide(from, 0f)
            shown = false
            closing = false
        }
    }

    fun snap(open: Boolean) {
        job?.cancel()
        closing = false
        shown = open
        progress = if (open) 1f else 0f
    }

    fun drag(deltaY: Float) {
        if (travel <= 0f) return
        if (!shown) {
            if (deltaY >= 0f) return
            shown = true
            progress = 0f
        }
        job?.cancel()
        closing = false
        if (!pulling) {
            pulling = true
            pullStartNanos = System.nanoTime()
            pullStartProgress = progress
        }
        progress = (progress - deltaY / travel).coerceIn(0f, 1f)
    }

    fun release(velocityY: Float) {
        if (!shown) return
        val seconds = (System.nanoTime() - pullStartNanos) / 1e9f
        val average = if (pulling && seconds > 0f) -(progress - pullStartProgress) * travel / seconds else 0f
        pulling = false
        val speed = if (abs(average) > abs(velocityY)) average else velocityY
        val open = if (abs(speed) >= flickPx) speed < 0f else progress > 0.5f
        val from = progress
        val velocity = if (travel > 0f) -speed / travel else 0f
        job?.cancel()
        closing = !open
        request(open)
        job = scope.launch {
            slide(from, if (open) 1f else 0f, velocity)
            if (!open) {
                shown = false
                closing = false
            }
        }
    }

    private suspend fun slide(from: Float, to: Float, velocity: Float = 0f) {
        animate(
            initialValue = from,
            targetValue = to,
            initialVelocity = velocity,
            animationSpec = spring(Spring.DampingRatioNoBouncy, SHEET_STIFFNESS, 0.0005f),
        ) { value, _ -> progress = value.coerceIn(0f, 1f) }
        progress = to
    }

    internal fun miniRect(): Rect? {
        val c = miniArt?.takeIf { it.isAttached } ?: return null
        val at = c.positionInWindow()
        return Rect(at, androidx.compose.ui.geometry.Size(c.size.width.toFloat(), c.size.height.toFloat()))
    }

    internal fun flightRect(): Rect? {
        val mini = miniRect() ?: return null
        val target = targetInSheet?.translate(sheetOrigin) ?: return null
        val offset = (1f - progress) * travel
        val ride = if (travel > 0f) ((mini.top - target.top) / travel).coerceIn(0f, 1f) else 0f
        return lerp(mini, target.translate(0f, offset * ride), progress)
    }
}

val LocalPlayerSheet = staticCompositionLocalOf<PlayerSheetState?> { null }

@Composable
fun rememberPlayerSheetState(): PlayerSheetState {
    val scope = rememberCoroutineScope()
    return remember { PlayerSheetState(scope) }
}

fun Modifier.playerSheetSource(state: PlayerSheetState?, corner: Dp): Modifier =
    if (state == null) this else this
        .onGloballyPositioned { state.miniArt = it; state.miniCorner = corner }
        .graphicsLayer { alpha = if (state.flying && state.targetInSheet != null) 0f else 1f }

fun Modifier.playerSheetTarget(state: PlayerSheetState?, corner: Dp): Modifier =
    if (state == null) this else this
        .onGloballyPositioned { c ->
            val sheet = state.sheetCoords?.takeIf { it.isAttached } ?: return@onGloballyPositioned
            val at = sheet.localPositionOf(c, Offset.Zero)
            state.targetCorner = corner
            val rect = Rect(at, androidx.compose.ui.geometry.Size(c.size.width.toFloat(), c.size.height.toFloat()))
            if (state.targetInSheet != rect) state.targetInSheet = rect
        }
        .graphicsLayer { alpha = if (state.flying && state.miniArt?.isAttached == true) 0f else 1f }

@Composable
fun PlayerSheet(
    state: PlayerSheetState,
    open: Boolean,
    onOpenChange: (Boolean) -> Unit,
    art: @Composable BoxScope.() -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val requestOpen by rememberUpdatedState(onOpenChange)
    state.request = { requestOpen(it) }
    state.flickPx = with(androidx.compose.ui.platform.LocalDensity.current) { FLICK_DP_PER_SEC.dp.toPx() }
    LaunchedEffect(open) { if (open) state.open() else state.close() }
    if (!state.shown) {
        Box(modifier.fillMaxSize().onSizeChanged { state.travel = it.height.toFloat() })
        return
    }
    Box(
        modifier
            .fillMaxSize()
            .onSizeChanged { state.travel = it.height.toFloat() }
            .onGloballyPositioned { state.sheetOrigin = it.positionInWindow() }
            .drawBehind {
                val p = state.progress
                if (p > 0f && p < 1f) drawRect(androidx.compose.ui.graphics.Color.Black.copy(alpha = SCRIM_ALPHA * p))
            },
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = state.progress
                    translationY = (1f - p) * state.travel
                    alpha = if (p >= 1f) 1f else ((p - FADE_LEAD) / (1f - FADE_LEAD)).coerceIn(FADE_FLOOR, 1f)
                }
                .onGloballyPositioned { state.sheetCoords = it },
            content = content,
        )
        Box(
            Modifier
                .layout { measurable, constraints ->
                    val rect = if (state.flying) state.flightRect() else null
                    if (rect == null || rect.width <= 0f) {
                        val p = measurable.measure(Constraints.fixed(0, 0))
                        return@layout layout(0, 0) { p.place(0, 0) }
                    }
                    val w = rect.width.roundToInt().coerceAtLeast(1)
                    val h = rect.height.roundToInt().coerceAtLeast(1)
                    val p = measurable.measure(Constraints.fixed(w, h))
                    layout(w, h) {
                        p.place((rect.left - state.sheetOrigin.x).roundToInt(), (rect.top - state.sheetOrigin.y).roundToInt())
                    }
                }
                .graphicsLayer {
                    alpha = if (state.flying && state.flightRect() != null) 1f else 0f
                    shape = RoundedCornerShape(lerp(state.miniCorner, state.targetCorner, state.progress))
                    clip = true
                },
            content = art,
        )
    }
}
