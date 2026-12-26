package com.sound.to.haptics.ui.bitchord

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.ripple
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sound.to.haptics.settings.AppSettings
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

enum class QueueTier { USER, CONTEXT, AUTOPLAY }

data class QueueEntry(
    val id: String,
    val title: String,
    val artist: String,
    val thumbnailUrl: String? = null,
    val tier: QueueTier = QueueTier.CONTEXT,
)

enum class QueueBulkAction { PLAYLIST, DOWNLOAD }

private const val QUEUE_REPEAT_ALL = 1
private const val QUEUE_REPEAT_ONE = 2

data class QueueTrack(val timelineIndex: Int, val song: QueueEntry, val key: String)

enum class QueueSection { USER, CONTEXT, AUTOPLAY }

class QueueTracks(
    val nowPlaying: QueueTrack?,
    val user: List<QueueTrack>,
    val context: List<QueueTrack>,
    val autoplay: List<QueueTrack>,
    val history: List<QueueTrack> = emptyList(),
) {
    operator fun get(section: QueueSection): List<QueueTrack> = when (section) {
        QueueSection.USER -> user
        QueueSection.CONTEXT -> context
        QueueSection.AUTOPLAY -> autoplay
    }

    val rows: List<QueueTrack> get() = history + user + context + autoplay

    companion object {
        val EMPTY = QueueTracks(null, emptyList(), emptyList(), emptyList())
    }
}

fun splitQueue(queue: List<QueueEntry>, currentIndex: Int, showHistory: Boolean = false): QueueTracks {
    if (currentIndex !in queue.indices) return QueueTracks.EMPTY
    val seen = HashMap<String, Int>()
    val occurrence = IntArray(queue.size) { i ->
        val id = queue[i].id
        seen.getOrDefault(id, 0).also { seen[id] = it + 1 }
    }
    val usedKeys = HashSet<String>()
    fun track(index: Int, prefix: String): QueueTrack {
        val song = queue[index]
        val base = prefix + "_" + "${song.id}#${occurrence[index]}"
        var key = base
        var repeat = 1
        while (!usedKeys.add(key)) key = base + "~" + repeat++
        return QueueTrack(index, song, key)
    }
    val user = ArrayList<QueueTrack>()
    val context = ArrayList<QueueTrack>()
    val autoplay = ArrayList<QueueTrack>()
    for (index in currentIndex + 1 until queue.size) {
        when (queue[index].tier) {
            QueueTier.USER -> user += track(index, "user")
            QueueTier.CONTEXT -> context += track(index, "context")
            QueueTier.AUTOPLAY -> autoplay += track(index, "autoplay")
        }
    }
    val history = if (showHistory) (0 until currentIndex).map { track(it, "history") } else emptyList()
    return QueueTracks(track(currentIndex, "np"), user, context, autoplay, history)
}

fun edgeScrollSpeed(
    top: Float,
    bottom: Float,
    viewportStart: Int,
    viewportEnd: Int,
    zone: Float,
    speed: Float,
): Float {
    if (zone <= 0f) return 0f
    val intoStart = (viewportStart + zone) - top
    val intoEnd = bottom - (viewportEnd - zone)
    val reach = when {
        intoStart > 0f && intoEnd <= 0f -> -intoStart
        intoEnd > 0f && intoStart <= 0f -> intoEnd
        else -> return 0f
    }
    val ramp = speed * (0.2f + 0.8f * (abs(reach) / zone).coerceAtMost(1f))
    return if (reach < 0f) -ramp else ramp
}

private const val QUEUE_HANDOFF_OUT_MS = 80
private const val QUEUE_HANDOFF_IN_MS = 120
private const val QUEUE_HANDOFF_MS = QUEUE_HANDOFF_OUT_MS + QUEUE_HANDOFF_IN_MS
private val queueGeometryEasing = CubicBezierEasing(0.35f, 0f, 0.65f, 1f)

private fun <T> queueHeadingTween() = tween<T>(durationMillis = QUEUE_HANDOFF_MS, easing = FastOutSlowInEasing)

private fun <T> queueGeometryTween() = tween<T>(durationMillis = QUEUE_HANDOFF_MS, easing = queueGeometryEasing)

private val queueHeadingEnter = fadeIn(queueGeometryTween()) +
    expandVertically(queueGeometryTween(), expandFrom = Alignment.Top)
private val queueHeadingExit = fadeOut(queueGeometryTween()) +
    shrinkVertically(queueGeometryTween(), shrinkTowards = Alignment.Top)

private fun queueHeadingRowsTween(entering: Boolean) = tween<Float>(
    durationMillis = if (entering) QUEUE_HANDOFF_MS - QUEUE_HANDOFF_OUT_MS / 2 else QUEUE_HANDOFF_MS,
    delayMillis = if (entering) QUEUE_HANDOFF_OUT_MS / 2 else 0,
    easing = queueGeometryEasing,
)

private data class QueueHeadingWidths(val target: Int, val available: Int)

@Composable
private fun QueueHeadingLayout(
    modifier: Modifier,
    reduceAnimation: Boolean,
    textEndGap: Dp = 0.dp,
    anchorTextToTop: Boolean = false,
    actions: @Composable (animate: Boolean) -> Unit,
    text: @Composable (width: QueueHeadingWidths) -> Unit,
) {
    val minimumTouch = LocalMinimumInteractiveComponentSize.current
    val actionLine = if (minimumTouch.value > 40f) minimumTouch else 40.dp
    SubcomposeLayout(modifier) { constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val actionStrip = subcompose("actions") { Box { actions(!reduceAnimation) } }.single().measure(loose)
        val targetWidth = if (reduceAnimation) actionStrip.width else {
            subcompose("action target") { Box(Modifier.clearAndSetSemantics {}) { actions(false) } }
                .single().measure(loose).width
        }
        val endGap = textEndGap.roundToPx()
        val textWidth = (constraints.maxWidth - targetWidth - endGap).coerceAtLeast(0)
        val visibleWidth = (constraints.maxWidth - actionStrip.width - endGap).coerceAtLeast(0)
        val widths = QueueHeadingWidths(target = textWidth, available = visibleWidth)
        val copy = subcompose("text") { Box { text(widths) } }.single().measure(loose)
        if (anchorTextToTop) {
            val center = maxOf(copy.height, actionLine.roundToPx()) / 2
            val textY = (center - copy.height / 2).coerceAtLeast(0)
            val actionY = (center - actionStrip.height / 2).coerceAtLeast(0)
            val height = maxOf(textY + copy.height, actionY + actionStrip.height)
                .coerceIn(constraints.minHeight, constraints.maxHeight)
            return@SubcomposeLayout layout(constraints.maxWidth, height) {
                copy.placeRelative(0, textY)
                actionStrip.placeRelative(constraints.maxWidth - actionStrip.width, actionY)
            }
        }
        val height = maxOf(copy.height, actionStrip.height).coerceIn(constraints.minHeight, constraints.maxHeight)
        layout(constraints.maxWidth, height) {
            copy.placeRelative(0, (height - copy.height) / 2)
            actionStrip.placeRelative(constraints.maxWidth - actionStrip.width, (height - actionStrip.height) / 2)
        }
    }
}

private data class QueueTextKey(val text: String, val lineEnds: List<Int>)

private data class QueueTextFrame(val key: QueueTextKey, val layout: TextLayoutResult)

@Composable
private fun QueueHeadingText(
    text: String,
    width: QueueHeadingWidths,
    style: TextStyle,
    color: Color,
    reduceAnimation: Boolean,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    modifier: Modifier = Modifier,
) {
    if (reduceAnimation) {
        Text(text, modifier.widthIn(max = with(LocalDensity.current) { width.target.toDp() }), color, style = style, maxLines = maxLines, overflow = overflow)
        return
    }
    val measurer = rememberTextMeasurer()
    val measured = measurer.measure(text, style = style, maxLines = maxLines, overflow = overflow, constraints = Constraints(maxWidth = width.target))
    val target = remember(text, measured) {
        QueueTextFrame(QueueTextKey(text, List(measured.lineCount) { measured.getLineEnd(it, visibleEnd = true) }), measured)
    }
    var shown by remember { mutableStateOf(target) }
    val opacity = remember { Animatable(1f) }
    val height = remember { Animatable(measured.size.height.toFloat()) }
    val available by rememberUpdatedState(width.available)
    val frame = if (shown.key == target.key) target else shown
    SideEffect { if (shown.key == target.key) shown = target }

    LaunchedEffect(target.key, width.target, measured.size.height) {
        val targetHeight = target.layout.size.height.toFloat()
        if (shown.key != target.key) {
            coroutineScope {
                launch { height.animateTo(maxOf(height.value, targetHeight), tween(QUEUE_HANDOFF_OUT_MS, easing = queueGeometryEasing)) }
                opacity.animateTo(0f, tween(QUEUE_HANDOFF_OUT_MS, easing = queueGeometryEasing))
            }
            shown = target
        }
        coroutineScope {
            if (height.value != targetHeight) launch { height.animateTo(targetHeight, tween(QUEUE_HANDOFF_IN_MS, easing = queueGeometryEasing)) }
            if (opacity.value < 1f) {
                snapshotFlow { available >= target.layout.size.width }.first { it }
                opacity.animateTo(1f, tween(QUEUE_HANDOFF_IN_MS, easing = queueGeometryEasing))
            }
        }
    }

    val label = androidx.compose.ui.text.AnnotatedString(text)
    Layout(modifier.semantics { this.text = label }.drawBehind {
        val alpha = opacity.value
        val glyphSize = frame.layout.size
        if (alpha > 0f && glyphSize.width <= available && glyphSize.width <= size.width && glyphSize.height <= size.height) {
            drawText(frame.layout, color = color, alpha = alpha)
        }
    }) { _, constraints ->
        val frameSize = frame.layout.size
        val layoutWidth = frameSize.width.coerceIn(constraints.minWidth, constraints.maxWidth)
        val layoutHeight = maxOf(frameSize.height, height.value.roundToInt()).coerceIn(constraints.minHeight, constraints.maxHeight)
        layout(layoutWidth, layoutHeight) {}
    }
}

@Composable
private fun QueueHeadingAction(
    visible: Boolean,
    animate: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable (interactive: Boolean) -> Unit,
) {
    if (!animate) {
        if (visible) Box(modifier) { content(true) }
        return
    }
    val occupancy = animateFloatAsState(
        if (visible) 1f else 0f,
        tween(
            durationMillis = if (visible) QUEUE_HANDOFF_IN_MS else QUEUE_HANDOFF_OUT_MS,
            delayMillis = if (visible) QUEUE_HANDOFF_OUT_MS else 0,
            easing = queueGeometryEasing,
        ),
        label = "queue action footprint",
    )
    val occupied by remember(occupancy) { derivedStateOf { occupancy.value > 0f } }
    if (!visible && !occupied) return
    Box(modifier.layout { measurable, constraints ->
        val button = measurable.measure(constraints)
        val fraction = occupancy.value
        val w = (button.width * fraction).roundToInt().coerceIn(constraints.minWidth, constraints.maxWidth)
        val h = (button.height * fraction).roundToInt().coerceIn(constraints.minHeight, constraints.maxHeight)
        val origin = TransformOrigin(if (layoutDirection == LayoutDirection.Ltr) 1f else 0f, 0.5f)
        layout(w, h) {
            if (fraction == 1f) button.placeRelative(0, 0)
            else if (w > 0 && h > 0 && button.width > 0 && button.height > 0) {
                button.placeRelativeWithLayer(w - button.width, (h - button.height) / 2) {
                    alpha = fraction
                    scaleX = w.toFloat() / button.width
                    scaleY = h.toFloat() / button.height
                    transformOrigin = origin
                }
            }
        }
    }) {
        Box(if (visible) Modifier else Modifier.clearAndSetSemantics {}) { content(visible && occupied) }
    }
}

private fun Modifier.queueSectionPresence(presence: State<Float>): Modifier =
    clipToBounds().layout { measurable, constraints ->
        val row = measurable.measure(constraints)
        val height = (row.height * presence.value).roundToInt().coerceIn(constraints.minHeight, constraints.maxHeight)
        layout(row.width, height) { row.placeRelative(0, 0) }
    }.graphicsLayer { alpha = presence.value }

class QueueSelectionState {
    var active by mutableStateOf(false)
        private set
    var generation by mutableIntStateOf(0)
        private set
    private var keys by mutableStateOf(emptySet<String>())

    fun start() {
        generation++
        active = true
        keys = emptySet()
    }

    fun isSelected(track: QueueTrack): Boolean = track.key in keys

    fun selected(rows: List<QueueTrack>): List<QueueTrack> = rows.filter(::isSelected)

    fun toggle(track: QueueTrack) {
        keys = if (track.key in keys) keys - track.key else keys + track.key
    }

    fun selectAll(rows: List<QueueTrack>) {
        keys = rows.mapTo(HashSet()) { it.key }
    }

    fun retain(rows: List<QueueTrack>) {
        keys = keys.intersect(rows.mapTo(HashSet()) { it.key })
    }

    fun clear() {
        generation++
        active = false
        keys = emptySet()
    }
}

@Composable
private fun QueueSelectionBar(
    selection: QueueSelectionState,
    rows: List<QueueTrack>,
    reduceAnimation: Boolean,
    onAction: ((List<Int>, QueueBulkAction) -> Unit)?,
    onRemoveSelected: ((List<Int>) -> Unit)?,
) {
    AnimatedVisibility(
        visible = selection.active,
        enter = if (reduceAnimation) EnterTransition.None else slideInVertically { it } + expandVertically() + fadeIn(),
        exit = if (reduceAnimation) ExitTransition.None else slideOutVertically { it } + shrinkVertically() + fadeOut(),
        label = "queue-selection-bar",
    ) {
        val selected = selection.selected(rows)
        val indices = selected.map { it.timelineIndex }
        val enabled = selected.isNotEmpty()
        val shape = RoundedCornerShape(16.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(com.sound.to.haptics.ui.apple.MenuFrostDark.copy(alpha = 0.92f))
                .border(0.5.dp, Color.White.copy(alpha = 0.10f), shape)
                .clickable(onClick = {})
                .padding(horizontal = 4.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(Modifier.widthIn(max = 520.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (onAction != null) {
                    BulkActionButton(BitChordIcons.Plus, "Playlist", enabled) {
                        onAction(indices, QueueBulkAction.PLAYLIST)
                        selection.clear()
                    }
                }
                if (onRemoveSelected != null) {
                    BulkActionButton(Icons.Rounded.Delete, "Remove", enabled) {
                        onRemoveSelected(indices)
                        selection.clear()
                    }
                }
                if (onAction != null) {
                    BulkActionButton(BitChordIcons.Download, "Download", enabled) {
                        onAction(indices, QueueBulkAction.DOWNLOAD)
                        selection.clear()
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.BulkActionButton(icon: ImageVector, label: String, enabled: Boolean, onClick: () -> Unit) {
    val labelStyle = MaterialTheme.typography.labelMedium
    Column(
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .alpha(if (enabled) 1f else 0.38f)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
        BasicText(
            text = label,
            style = labelStyle.copy(color = Color.White, textAlign = TextAlign.Center),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = labelStyle.fontSize),
        )
    }
}

private enum class QueueSwipeAction { REMOVE, QUEUE }

@Composable
private fun QueueSwipeRow(
    track: QueueTrack,
    enabled: Boolean,
    reduceAnimation: Boolean,
    swipeToPlayNext: Boolean,
    canCommit: (QueueTrack, QueueSwipeAction) -> Boolean,
    onCommit: suspend (QueueTrack, QueueSwipeAction) -> Boolean,
    modifier: Modifier = Modifier,
    content: @Composable (interactive: Boolean) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val tap = rememberTap()
    val motion = remember(track.key) { Animatable(0f) }
    val height = remember(track.key) { Animatable(1f) }
    val arrival = remember(track.key) { Animatable(1f) }
    var offset by remember(track.key) { mutableFloatStateOf(0f) }
    var width by remember(track.key) { mutableFloatStateOf(0f) }
    var dragging by remember(track.key) { mutableStateOf(false) }
    var committing by remember(track.key) { mutableStateOf(false) }
    var settling by remember(track.key) { mutableStateOf(false) }
    var releaseId by remember(track.key) { mutableIntStateOf(0) }
    var armed by remember(track.key) { mutableStateOf(false) }
    var gestureTrack by remember(track.key) { mutableStateOf(track) }
    var releaseJob by remember(track.key) { mutableStateOf<Job?>(null) }
    val currentTrack by rememberUpdatedState(track)
    val currentEnabled by rememberUpdatedState(enabled)
    val currentReducedMotion by rememberUpdatedState(reduceAnimation)
    val currentCanCommit by rememberUpdatedState(canCommit)
    val currentCommit by rememberUpdatedState(onCommit)
    val ltr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val removeLabel = "Remove from queue"
    val queueLabel = if (swipeToPlayNext) "Play next" else "Add to queue"
    fun accessibilityAction(label: String, action: QueueSwipeAction) = androidx.compose.ui.semantics.CustomAccessibilityAction(label) {
        val target = currentTrack
        if (!currentEnabled || !currentCanCommit(target, action)) return@CustomAccessibilityAction false
        scope.launch { currentCommit(target, action) }
        true
    }

    fun actionAt(displacement: Float): QueueSwipeAction =
        if ((displacement < 0f) == ltr) QueueSwipeAction.REMOVE else QueueSwipeAction.QUEUE

    fun release(cancelled: Boolean) {
        if (!dragging) return
        dragging = false
        armed = false
        val releasedTrack = gestureTrack
        val action = actionAt(offset)
        val commit = !cancelled && currentEnabled && width > 0f && abs(offset) >= width * 0.45f && currentCanCommit(releasedTrack, action)
        val destination = if (offset < 0f) -width else width
        committing = commit
        settling = true
        val id = ++releaseId
        releaseJob?.cancel()
        releaseJob = scope.launch {
            try {
                motion.snapTo(offset)
                if (commit) {
                    height.snapTo(1f)
                    arrival.snapTo(1f)
                    motion.animateTo(destination, tween(if (currentReducedMotion) 0 else 180, easing = FastOutSlowInEasing)) { offset = value }
                    height.animateTo(0f, tween(if (currentReducedMotion) 0 else 180, easing = FastOutSlowInEasing))
                    arrival.snapTo(0f)
                    val accepted = if (currentEnabled && currentCanCommit(releasedTrack, action)) {
                        runCatching { currentCommit(releasedTrack, action) }.getOrDefault(false)
                    } else false
                    if (accepted && action == QueueSwipeAction.QUEUE) {
                        withFrameNanos { }
                        height.snapTo(1f)
                        motion.snapTo(0f)
                        offset = 0f
                        arrival.animateTo(1f, tween(if (currentReducedMotion) 0 else 160))
                        return@launch
                    }
                    if (accepted) delay(2_000)
                    arrival.snapTo(1f)
                    height.animateTo(1f, tween(if (currentReducedMotion) 0 else 180))
                }
                motion.animateTo(0f, tween(if (currentReducedMotion) 0 else 220, easing = FastOutSlowInEasing)) { offset = value }
            } finally {
                if (releaseId == id) {
                    offset = 0f
                    committing = false
                    settling = false
                }
            }
        }
    }

    DisposableEffect(track.key) { onDispose { releaseJob?.cancel() } }
    LaunchedEffect(enabled) {
        if (!enabled) {
            ++releaseId
            releaseJob?.cancel()
            dragging = false
            committing = false
            settling = false
            armed = false
            offset = 0f
            motion.snapTo(0f)
            height.snapTo(1f)
            arrival.snapTo(1f)
        }
    }

    val action = actionAt(offset)
    val tint = if (action == QueueSwipeAction.REMOVE) Color(0xFFE35B67) else com.sound.to.haptics.ui.theme.GlassAccentRed
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                val visibleFraction = if (committing) height.value else 1f
                val collapsedHeight = (placeable.height * visibleFraction).roundToInt()
                layout(placeable.width, collapsedHeight.coerceAtLeast(if (committing) 1 else 0)) { placeable.place(0, 0) }
            }
            .onSizeChanged { width = it.width.toFloat() }
            .semantics {
                customActions = buildList {
                    if (enabled) add(accessibilityAction(removeLabel, QueueSwipeAction.REMOVE))
                    if (enabled) add(accessibilityAction(queueLabel, QueueSwipeAction.QUEUE))
                }
            }
            .pointerInput(track.key, enabled, committing, ltr) {
                if (!enabled || committing) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = {
                        ++releaseId
                        releaseJob?.cancel()
                        gestureTrack = currentTrack
                        dragging = true
                        settling = false
                        armed = false
                    },
                    onDragEnd = { release(cancelled = false) },
                    onDragCancel = { release(cancelled = true) },
                    onHorizontalDrag = { _, amount ->
                        offset = (offset + amount).coerceIn(-width, width)
                        val eligible = currentCanCommit(gestureTrack, actionAt(offset))
                        val pastThreshold = width > 0f && abs(offset) >= width * 0.45f && eligible
                        if (pastThreshold && !armed) {
                            tap()
                            armed = true
                        } else if (!eligible || abs(offset) < width * 0.36f) {
                            armed = false
                        }
                    },
                )
            },
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawWithContent {
                    if (offset > 0f) {
                        clipRect(right = offset) { this@drawWithContent.drawContent() }
                    } else if (offset < 0f) {
                        clipRect(left = size.width + offset) { this@drawWithContent.drawContent() }
                    }
                }
                .background(tint.copy(alpha = 0.22f))
                .padding(horizontal = 20.dp),
            contentAlignment = if (action == QueueSwipeAction.REMOVE) Alignment.CenterEnd else Alignment.CenterStart,
        ) {
            Icon(
                imageVector = if (action == QueueSwipeAction.REMOVE) Icons.Rounded.Delete else Icons.AutoMirrored.Rounded.PlaylistAdd,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(24.dp),
            )
        }
        Box(Modifier.graphicsLayer {
            translationX = offset
            alpha = if (committing) arrival.value else 1f
        }) {
            content(!dragging && !committing && !settling)
        }
    }
}

private fun keepScrollInList(listState: LazyListState) = object : NestedScrollConnection {
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset = available

    override suspend fun onPreFling(available: Velocity): Velocity =
        if (available.y > 0f && !listState.canScrollBackward) available else Velocity.Zero

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity = available
}

private val CONTROLS_SCROLL_SLOP = 20.dp

@Composable
private fun rememberQueueControlsOnScroll(enabled: Boolean, onReveal: () -> Unit, onHide: () -> Unit): NestedScrollConnection {
    val slop = with(LocalDensity.current) { CONTROLS_SCROLL_SLOP.toPx() }
    val reveal by rememberUpdatedState(onReveal)
    val hide by rememberUpdatedState(onHide)
    return remember(enabled, slop) {
        object : NestedScrollConnection {
            private var travel = 0f

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (enabled && source == NestedScrollSource.UserInput && available.y != 0f) {
                    if (travel != 0f && (travel > 0f) != (available.y > 0f)) travel = 0f
                    travel += available.y
                    if (travel <= -slop) {
                        travel = 0f
                        hide()
                    } else if (travel >= slop) {
                        travel = 0f
                        reveal()
                    }
                }
                return Offset.Zero
            }
        }
    }
}

private val QUEUE_ROW_MOTION = queueHeadingTween<IntOffset>()
private val PLAYER_LIST_EDGE_FADE = 28.dp
private val QUEUE_PRIMARY_HEADING_TOP_PADDING = 2.dp

private fun Modifier.queueFadingEdges(bottomInset: Dp = 0.dp, topFadePx: DrawScope.() -> Float = { PLAYER_LIST_EDGE_FADE.toPx() }): Modifier = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        val bottom = (size.height - bottomInset.toPx()).coerceAtLeast(0f)
        clipRect(bottom = bottom) {
            this@drawWithContent.drawContent()
            val fade = PLAYER_LIST_EDGE_FADE.toPx()
            drawRect(brush = Brush.verticalGradient(listOf(Color.Transparent, Color.Black), startY = 0f, endY = topFadePx()), blendMode = BlendMode.DstIn)
            drawRect(brush = Brush.verticalGradient(listOf(Color.Black, Color.Transparent), startY = bottom - fade, endY = bottom), blendMode = BlendMode.DstIn)
        }
    }

private fun LazyItemScope.queueMotion(reduceAnimation: Boolean, animatePlacement: Boolean): Modifier =
    if (reduceAnimation) Modifier else Modifier.animateItem(
        fadeInSpec = queueHeadingTween(),
        fadeOutSpec = null,
        placementSpec = if (animatePlacement) QUEUE_ROW_MOTION else null,
    )

private fun LazyListScope.queueHeadingItem(
    key: String,
    visible: Boolean,
    reduceAnimation: Boolean,
    hasPreviousSection: Boolean,
    visibility: MutableTransitionState<Boolean>? = null,
    content: @Composable () -> Unit,
) {
    if (!hasPreviousSection && visibility == null) {
        if (visible) item(key = key) { content() }
        return
    }
    if (!hasPreviousSection && !visible && visibility?.isIdle != false) return
    item(key = key) {
        if (visibility != null) {
            AnimatedVisibility(visibility, Modifier, queueHeadingEnter, queueHeadingExit, label = key) { content() }
        } else {
            AnimatedVisibility(
                visible = visible,
                enter = if (reduceAnimation) EnterTransition.None else queueHeadingEnter,
                exit = if (reduceAnimation) ExitTransition.None else queueHeadingExit,
                label = key,
            ) { content() }
        }
    }
}

private fun upcomingStartIndex(tracks: QueueTracks, useSourceHeaders: Boolean): Int {
    if (tracks.history.isEmpty()) return 0
    val userHeading = 1 + tracks.history.size
    if (useSourceHeaders) return userHeading
    if (tracks.user.isNotEmpty()) return userHeading
    val contextHeading = userHeading + 1
    if (tracks.context.isNotEmpty()) return contextHeading
    return contextHeading + 1
}

private class QueueTap(val track: QueueTrack, val viewportOffset: Int, val fromHistory: Boolean) {
    fun matches(playing: QueueTrack): Boolean = track.song.id == playing.song.id
}

@Composable
fun InlineQueue(
    queue: List<QueueEntry>,
    currentIndex: Int,
    autoplayEnabled: Boolean,
    contextSource: String?,
    artwork: @Composable (QueueEntry, Modifier) -> Unit,
    onJumpTo: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onRemove: ((Int) -> Unit)? = null,
    onMove: ((Int, Int) -> Unit)? = null,
    onClear: (() -> Unit)? = null,
    onSongMenu: ((Int) -> Unit)? = null,
    onSwipeToQueue: ((Int) -> Boolean)? = null,
    onBulkAction: ((List<Int>, QueueBulkAction) -> Unit)? = null,
    onRemoveSelected: ((List<Int>) -> Unit)? = null,
    onAddAllToPlaylist: ((List<Int>) -> Unit)? = null,
    selection: QueueSelectionState? = null,
    repeatMode: Int = 0,
    playbackControls: (@Composable () -> Unit)? = null,
    onRevealPlayer: () -> Unit = {},
    onHidePlayer: () -> Unit = {},
    queueVisit: Int? = null,
) {
    val prefs by AppSettings.state.collectAsState()
    val showHistory = prefs.showQueueHistory
    val reduceAnimation = prefs.reduceMotion
    val swipeToPlayNext = prefs.swipeToPlayNext
    val tracks = remember(queue, currentIndex, showHistory) { splitQueue(queue, currentIndex, showHistory) }
    val useSourceHeaders = playbackControls != null
    val listState = if (queueVisit == null) rememberLazyListState() else remember(queueVisit) {
        LazyListState(firstVisibleItemIndex = upcomingStartIndex(tracks, useSourceHeaders))
    }
    val density = LocalDensity.current
    var footerHeight by remember { mutableStateOf(0.dp) }
    val keepScroll = remember(listState) { keepScrollInList(listState) }
    val controlsOnScroll = rememberQueueControlsOnScroll(enabled = true, onReveal = onRevealPlayer, onHide = onHidePlayer)
    val selectionState = selection ?: remember { QueueSelectionState() }
    val canAddAll = onAddAllToPlaylist != null
    val showEmptyHeader = useSourceHeaders && tracks.user.isEmpty() && tracks.context.isEmpty() && tracks.autoplay.isEmpty()
    val showAutoplaySection = !showEmptyHeader && (autoplayEnabled || tracks.autoplay.isNotEmpty())
    val primarySection = when {
        tracks.user.isNotEmpty() -> QueueSection.USER
        tracks.context.isNotEmpty() -> QueueSection.CONTEXT
        showAutoplaySection -> QueueSection.AUTOPLAY
        else -> null
    }
    val allTracks = remember(tracks) { tracks.rows }
    val latestTracks by rememberUpdatedState(tracks)
    val drag = rememberQueueDrag(listState, tracks) { from, to -> onMove?.invoke(from, to) }
    LaunchedEffect(tracks, selectionState.active) {
        selectionState.retain(allTracks)
        if (selectionState.active) drag.held?.let { drag.end(it.key) }
    }
    val swipesEnabled = !selectionState.active && drag.held == null && onRemove != null
    fun addAll(rows: List<QueueTrack>) {
        if (!selectionState.active && rows.isNotEmpty()) onAddAllToPlaylist?.invoke(rows.map { it.timelineIndex })
    }
    fun resolveSwipeTrack(original: QueueTrack): QueueTrack? =
        (tracks.history + tracks.user + tracks.context + tracks.autoplay).firstOrNull { it.key == original.key }
    val canCommitSwipe: (QueueTrack, QueueSwipeAction) -> Boolean = { original, action ->
        val live = resolveSwipeTrack(original)
        val destination = if (swipeToPlayNext) tracks.user.firstOrNull() else tracks.user.lastOrNull()
        swipesEnabled && live != null && (action == QueueSwipeAction.REMOVE || (onSwipeToQueue != null && live.key != destination?.key))
    }
    val commitSwipe: suspend (QueueTrack, QueueSwipeAction) -> Boolean = { original, action ->
        val live = resolveSwipeTrack(original)
        if (live != null && canCommitSwipe(original, action)) {
            when (action) {
                QueueSwipeAction.REMOVE -> { onRemove?.invoke(live.timelineIndex); true }
                QueueSwipeAction.QUEUE -> onSwipeToQueue?.invoke(live.timelineIndex) == true
            }
        } else false
    }
    val nowPlaying = tracks.nowPlaying

    var hasScrolledOnce by remember(listState) { mutableStateOf(false) }
    val pendingTap = remember(listState) { arrayOfNulls<QueueTap>(1) }
    val anchoredTapKey = remember(listState) { arrayOfNulls<String>(1) }
    val jumpTo: (Int) -> Unit = { index ->
        val row = latestTracks.rows.firstOrNull { it.timelineIndex == index }
        val offset = row?.let { r -> listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == r.key }?.offset }
        pendingTap[0] = if (row != null && offset != null) QueueTap(row, offset, fromHistory = latestTracks.history.any { it.key == row.key }) else null
        onJumpTo(index)
    }
    SideEffect {
        val tap = pendingTap[0] ?: return@SideEffect
        val playing = nowPlaying ?: return@SideEffect
        if (!tap.matches(playing)) return@SideEffect
        pendingTap[0] = null
        if (selectionState.active || drag.held != null) return@SideEffect
        anchoredTapKey[0] = playing.key
        if (tap.fromHistory) return@SideEffect
        listState.requestScrollToItem(upcomingStartIndex(tracks, useSourceHeaders), -tap.viewportOffset)
    }
    LaunchedEffect(listState, currentIndex, nowPlaying?.key, showHistory) {
        val target = upcomingStartIndex(latestTracks, useSourceHeaders)
        val scrolledAway = listState.firstVisibleItemIndex != target || listState.firstVisibleItemScrollOffset != 0
        val anchoredByTap = nowPlaying != null && anchoredTapKey[0] == nowPlaying.key
        anchoredTapKey[0] = null
        pendingTap[0]?.let { tap -> if (nowPlaying == null || !tap.matches(nowPlaying)) pendingTap[0] = null }
        if (!selectionState.active && drag.held == null && nowPlaying != null) {
            if (scrolledAway && !anchoredByTap) {
                if (hasScrolledOnce) listState.animateScrollToItem(target) else listState.scrollToItem(target)
            }
            hasScrolledOnce = true
        }
    }

    val selectInHeader = useSourceHeaders && selection != null && !selectionState.active
    val headingGeometry = listOf(
        tracks.history.isNotEmpty(), tracks.user.isNotEmpty(), tracks.context.isNotEmpty(), tracks.autoplay.isNotEmpty(),
        contextSource, showAutoplaySection, repeatMode, autoplayEnabled, selectionState.active, canAddAll,
    )
    val lastLayout = remember(listState) { arrayOf(tracks to headingGeometry) }
    val animateRowPlacement = remember(listState, tracks, headingGeometry) {
        val (previousTracks, previousGeometry) = lastLayout[0]
        previousTracks !== tracks && previousGeometry == headingGeometry
    } || drag.held != null
    SideEffect { lastLayout[0] = tracks to headingGeometry }
    val sectionRows = key(listState, nowPlaying?.key) {
        mapOf(
            QueueSection.USER to rememberQueueSectionRows(tracks.user, reduceAnimation),
            QueueSection.CONTEXT to rememberQueueSectionRows(tracks.context, reduceAnimation),
            QueueSection.AUTOPLAY to rememberQueueSectionRows(tracks.autoplay, reduceAnimation, animateExit = repeatMode == QUEUE_REPEAT_ALL || !autoplayEnabled),
        )
    }
    val visibleHeadings = QueueSection.entries.associateWith { section ->
        (if (section == QueueSection.AUTOPLAY) showAutoplaySection else tracks[section].isNotEmpty()) &&
            (!useSourceHeaders || section != primarySection)
    }
    val standaloneVisibility = if (!useSourceHeaders && !reduceAnimation) {
        remember(listState) { visibleHeadings.mapValues { MutableTransitionState(it.value) } }
            .also { states -> states.forEach { (section, state) -> state.targetState = visibleHeadings.getValue(section) } }
    } else emptyMap()
    val sectionHeading: @Composable (QueueSection?, Boolean, Boolean) -> Unit = { section, primary, visible ->
        val rows = section?.let { tracks[it] }.orEmpty()
        val actionable = visible && !selectionState.active
        val userSection = section == QueueSection.USER
        val actions: @Composable (Boolean) -> Unit = { animate ->
            QueueSectionHeadingActions(
                select = actionable && primary && selectInHeader && rows.isNotEmpty(),
                clear = actionable && userSection && rows.isNotEmpty() && onClear != null,
                add = actionable && canAddAll && rows.isNotEmpty(),
                reserveAddSpace = userSection && canAddAll,
                animate = animate,
                onSelect = selectionState::start,
                onClear = { onClear?.invoke() },
                onAdd = { addAll(rows) },
            )
        }
        if (useSourceHeaders) {
            val source = when (section) {
                QueueSection.USER -> "From Queue"
                QueueSection.CONTEXT -> contextSource?.takeIf { it.isNotBlank() }?.let { "From $it" } ?: "From Queue"
                QueueSection.AUTOPLAY -> when (if (primary) repeatMode else 0) {
                    QUEUE_REPEAT_ALL -> "From AutoPlay (Queue is repeating, AutoPlay paused)"
                    QUEUE_REPEAT_ONE -> "From AutoPlay (Track is repeating, skip for similar music)"
                    else -> "From AutoPlay"
                }
                null -> if (nowPlaying != null && autoplayEnabled && repeatMode == QUEUE_REPEAT_ALL) "From AutoPlay (Queue is repeating, AutoPlay paused)" else "Queue Is Empty"
            }
            QueueSourceHeading(
                source = retainVisibleHeading(source, visible),
                primary = primary,
                reduceAnimation = reduceAnimation,
                trailing = actions,
                clearAtEnd = userSection && !canAddAll,
                subtitleMaxLines = if (section == null || section == QueueSection.AUTOPLAY) Int.MAX_VALUE else 2,
            )
        } else if (section == QueueSection.AUTOPLAY) {
            StandaloneAutoplayHeading(retainVisibleHeading(rows.isNotEmpty(), visible), reduceAnimation, trailing = actions)
        } else {
            val title = if (userSection) "Next in queue" else contextSource?.takeIf { it.isNotBlank() }?.let { "Next from: $it" } ?: "Queue"
            QueueHeading(
                title = retainVisibleHeading(title, visible),
                reduceAnimation = reduceAnimation,
                modifier = Modifier.padding(top = 16.dp, bottom = 6.dp),
                clearAtEnd = userSection && !canAddAll,
                trailing = actions,
            )
        }
    }
    Column(modifier.fillMaxWidth()) {
        playbackControls?.invoke()
        QueueSelectionHeading(!useSourceHeaders, selection, selectionState, allTracks, reduceAnimation)
        Box(Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                state = listState,
                overscrollEffect = null,
                modifier = Modifier
                    .fillMaxSize()
                    .queueFadingEdges(
                        topFadePx = {
                            val fullFade = PLAYER_LIST_EDGE_FADE.toPx()
                            val heading = if (useSourceHeaders) {
                                val headingIndex = upcomingStartIndex(tracks, useSourceHeaders)
                                listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == headingIndex }
                            } else null
                            if (heading == null) fullFade else (QUEUE_PRIMARY_HEADING_TOP_PADDING.toPx() + abs(heading.offset.toFloat())).coerceAtMost(fullFade)
                        },
                    )
                    .nestedScroll(keepScroll)
                    .nestedScroll(controlsOnScroll),
                contentPadding = PaddingValues(bottom = footerHeight + 24.dp),
            ) {
                queueHeadingItem("header-history", tracks.history.isNotEmpty(), reduceAnimation, hasPreviousSection = false) {
                    QueueHeading(
                        title = "Previously played",
                        reduceAnimation = reduceAnimation,
                        modifier = Modifier.padding(top = 12.dp, bottom = 6.dp),
                    ) { animate ->
                        QueueHeadingAction(!selectionState.active && canAddAll, animate) { interactive ->
                            QueueAddAllButton(interactive) { addAll(tracks.history) }
                        }
                    }
                }
                if (tracks.history.isNotEmpty()) {
                    items(tracks.history, key = { it.key }) { track ->
                        SwipeableQueueRow(
                            track = track,
                            artwork = artwork,
                            onClick = { jumpTo(track.timelineIndex) },
                            onLongPress = onSongMenu?.let { { it(track.timelineIndex) } },
                            selection = selectionState,
                            swipesEnabled = swipesEnabled,
                            reduceAnimation = reduceAnimation,
                            swipeToPlayNext = swipeToPlayNext,
                            canCommitSwipe = canCommitSwipe,
                            commitSwipe = commitSwipe,
                            modifier = queueMotion(reduceAnimation, animateRowPlacement),
                        )
                    }
                }
                if (useSourceHeaders) {
                    queueHeadingItem("header-primary", true, reduceAnimation, hasPreviousSection = false) {
                        sectionHeading(primarySection, true, true)
                    }
                }
                var hasPreviousSection = useSourceHeaders || tracks.history.isNotEmpty()
                for (section in QueueSection.entries) {
                    val visible = visibleHeadings.getValue(section)
                    queueHeadingItem("header-${section.name}", visible, reduceAnimation, hasPreviousSection, visibility = standaloneVisibility[section]) {
                        sectionHeading(section, false, visible)
                    }
                    queueSection(
                        rows = sectionRows.getValue(section),
                        section = section,
                        drag = drag,
                        draggable = onMove != null,
                        artwork = artwork,
                        onJumpTo = jumpTo,
                        onSongMenu = onSongMenu,
                        swipesEnabled = swipesEnabled,
                        reduceAnimation = reduceAnimation,
                        swipeToPlayNext = swipeToPlayNext,
                        animateRowPlacement = animateRowPlacement,
                        canCommitSwipe = canCommitSwipe,
                        commitSwipe = commitSwipe,
                        selection = selectionState,
                    )
                    hasPreviousSection = hasPreviousSection || visible
                }
            }
            drag.held?.let { held ->
                Box(Modifier.matchParentSize().clipToBounds()) {
                    InlineQueueRow(
                        song = held.song,
                        artwork = artwork,
                        onClick = {},
                        draggable = true,
                        lifted = true,
                        modifier = Modifier.offset { IntOffset(0, drag.heldTop.roundToInt()) },
                    )
                }
            }
            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .onSizeChanged { footerHeight = with(density) { it.height.toDp() } },
            ) {
                QueueSelectionBar(selectionState, tracks.rows, reduceAnimation, onBulkAction, onRemoveSelected)
            }
        }
    }
}

private fun LazyListScope.queueSection(
    rows: QueueSectionRows,
    section: QueueSection,
    drag: QueueDrag,
    draggable: Boolean,
    artwork: @Composable (QueueEntry, Modifier) -> Unit,
    onJumpTo: (Int) -> Unit,
    onSongMenu: ((Int) -> Unit)?,
    swipesEnabled: Boolean,
    reduceAnimation: Boolean,
    swipeToPlayNext: Boolean,
    animateRowPlacement: Boolean,
    canCommitSwipe: (QueueTrack, QueueSwipeAction) -> Boolean,
    commitSwipe: suspend (QueueTrack, QueueSwipeAction) -> Boolean,
    selection: QueueSelectionState,
) {
    items(rows.rendered, key = { it.key }) { track ->
        val presence = if (rows.changing) Modifier.queueSectionPresence(rows.presence) else Modifier
        if (rows.retiring) {
            InlineQueueRow(
                song = track.song,
                artwork = artwork,
                onClick = {},
                draggable = draggable && !selection.active,
                selectionChecked = if (selection.active) selection.isSelected(track) else null,
                interactive = false,
                modifier = presence.clearAndSetSemantics {},
            )
            return@items
        }
        val held = drag.held?.key == track.key
        if (held) {
            DisposableEffect(Unit) { onDispose { drag.end(track.key) } }
        }
        SwipeableQueueRow(
            track = track,
            artwork = artwork,
            onClick = { onJumpTo(track.timelineIndex) },
            onLongPress = onSongMenu?.let { { it(track.timelineIndex) } },
            selection = selection,
            draggable = draggable,
            onDragStart = { drag.start(track.key, section) },
            onDrag = drag::drag,
            onDragEnd = { drag.end(track.key) },
            swipesEnabled = swipesEnabled && !held,
            reduceAnimation = reduceAnimation,
            swipeToPlayNext = swipeToPlayNext,
            canCommitSwipe = canCommitSwipe,
            commitSwipe = commitSwipe,
            modifier = when {
                held -> Modifier.alpha(0f)
                rows.changing -> presence
                else -> queueMotion(reduceAnimation, animateRowPlacement)
            },
        )
    }
}

private data class QueueSectionRows(
    val rendered: List<QueueTrack>,
    val presence: State<Float>,
    val changing: Boolean,
    val retiring: Boolean,
)

@Composable
private fun rememberQueueSectionRows(rows: List<QueueTrack>, reduceAnimation: Boolean, animateExit: Boolean = false): QueueSectionRows {
    if (reduceAnimation) return QueueSectionRows(rows, remember { mutableStateOf(1f) }, false, false)
    val live = rows.isNotEmpty()
    val presence = animateFloatAsState(if (live) 1f else 0f, queueHeadingRowsTween(entering = live), label = "queue section rows")
    val hasHeight by remember(presence) { derivedStateOf { presence.value > 0f } }
    val fullyVisible by remember(presence) { derivedStateOf { presence.value >= 1f } }
    val lastRows = remember { arrayOf(emptyList<QueueTrack>()) }
    val retiring = !live && animateExit && hasHeight
    SideEffect { if (!retiring) lastRows[0] = rows }
    return QueueSectionRows(if (retiring) lastRows[0] else rows, presence, !live || !fullyVisible, retiring)
}

@Composable
private fun SwipeableQueueRow(
    track: QueueTrack,
    artwork: @Composable (QueueEntry, Modifier) -> Unit,
    onClick: () -> Unit,
    onLongPress: (() -> Unit)?,
    swipesEnabled: Boolean,
    reduceAnimation: Boolean,
    swipeToPlayNext: Boolean,
    canCommitSwipe: (QueueTrack, QueueSwipeAction) -> Boolean,
    commitSwipe: suspend (QueueTrack, QueueSwipeAction) -> Boolean,
    modifier: Modifier = Modifier,
    selection: QueueSelectionState? = null,
    draggable: Boolean = false,
    onDragStart: () -> Unit = {},
    onDrag: (Float) -> Unit = {},
    onDragEnd: () -> Unit = {},
) {
    if (selection?.active == true) {
        InlineQueueRow(
            song = track.song,
            artwork = artwork,
            onClick = { selection.toggle(track) },
            selectionChecked = selection.isSelected(track),
            modifier = modifier,
        )
        return
    }
    QueueSwipeRow(
        track = track,
        enabled = swipesEnabled,
        reduceAnimation = reduceAnimation,
        swipeToPlayNext = swipeToPlayNext,
        canCommit = canCommitSwipe,
        onCommit = commitSwipe,
        modifier = modifier,
    ) { interactive ->
        val currentInteractive by rememberUpdatedState(interactive)
        val currentDragStart by rememberUpdatedState(onDragStart)
        val currentDrag by rememberUpdatedState(onDrag)
        val currentDragEnd by rememberUpdatedState(onDragEnd)
        var handleDragging by remember(track.key) { mutableStateOf(false) }
        InlineQueueRow(
            song = track.song,
            artwork = artwork,
            onClick = { if (interactive) onClick() },
            onLongPress = onLongPress?.let { { if (interactive) it() } },
            controlsVisible = interactive,
            draggable = draggable,
            onDragStart = {
                handleDragging = currentInteractive
                if (handleDragging) currentDragStart()
            },
            onDrag = { if (handleDragging) currentDrag(it) },
            onDragEnd = {
                if (handleDragging) currentDragEnd()
                handleDragging = false
            },
        )
    }
}

@Composable
private fun QueueHeading(
    title: String,
    reduceAnimation: Boolean,
    modifier: Modifier = Modifier,
    clearAtEnd: Boolean = false,
    trailing: @Composable (Boolean) -> Unit,
) {
    QueueHeadingLayout(modifier.fillMaxWidth(), reduceAnimation, actions = { animate ->
        QueueHeadingActions(clearAtEnd = clearAtEnd, animate = animate) { trailing(animate) }
    }) { width ->
        QueueHeadingText(title, width, MaterialTheme.typography.titleMedium, Color.White.copy(alpha = 0.75f), reduceAnimation)
    }
}

@Composable
private fun <T> retainVisibleHeading(value: T, visible: Boolean): T {
    var last by remember { mutableStateOf(value) }
    SideEffect { if (visible) last = value }
    return if (visible) value else last
}

@Composable
private fun QueueSelectionHeading(
    standalone: Boolean,
    selection: QueueSelectionState?,
    state: QueueSelectionState,
    tracks: List<QueueTrack>,
    reduceAnimation: Boolean,
) {
    val visible = standalone || state.active
    AnimatedVisibility(
        visible = visible,
        enter = if (reduceAnimation) EnterTransition.None else queueHeadingEnter,
        exit = if (reduceAnimation) ExitTransition.None else queueHeadingExit,
        label = "queue selection heading",
    ) {
        QueueHeadingLayout(Modifier.fillMaxWidth().padding(bottom = 4.dp), reduceAnimation, actions = { animate ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                QueueHeadingAction(state.active, animate) { interactive ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { state.selectAll(tracks) }, enabled = interactive && tracks.isNotEmpty()) {
                            Text("Select all", color = Color.White)
                        }
                        IconButton(onClick = state::clear, enabled = interactive) {
                            Icon(Icons.Rounded.Close, "Close selection mode", tint = Color.White)
                        }
                    }
                }
                QueueHeadingAction(standalone && !state.active && selection != null, animate) { interactive ->
                    QueueSelectButton(state::start, interactive)
                }
            }
        }) { width ->
            val title = if (state.active) "${state.selected(tracks).size} selected" else "Queue"
            QueueHeadingText(retainVisibleHeading(title, visible), width, MaterialTheme.typography.titleLarge, Color.White, reduceAnimation)
        }
    }
}

@Composable
private fun QueueSourceHeading(
    source: String,
    primary: Boolean,
    reduceAnimation: Boolean,
    clearAtEnd: Boolean = false,
    subtitleMaxLines: Int = 2,
    trailing: @Composable (Boolean) -> Unit,
) {
    QueueHeadingLayout(
        modifier = Modifier.fillMaxWidth().padding(top = if (primary) QUEUE_PRIMARY_HEADING_TOP_PADDING else 12.dp, bottom = 6.dp),
        reduceAnimation = reduceAnimation,
        textEndGap = 8.dp,
        anchorTextToTop = primary,
        actions = { animate -> QueueHeadingActions(clearAtEnd = clearAtEnd, animate = animate) { trailing(animate) } },
    ) { width ->
        Column {
            if (primary) {
                QueueHeadingText(
                    text = "Continue Playing",
                    width = width,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = MaterialTheme.typography.bodyMedium.fontSize,
                        lineHeight = MaterialTheme.typography.bodyMedium.lineHeight,
                        letterSpacing = MaterialTheme.typography.bodyMedium.letterSpacing,
                    ),
                    color = Color.White,
                    reduceAnimation = reduceAnimation,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
            }
            QueueHeadingText(
                text = source,
                width = width,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.62f),
                reduceAnimation = reduceAnimation,
                maxLines = subtitleMaxLines,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun QueueSectionHeadingActions(
    select: Boolean,
    clear: Boolean,
    add: Boolean,
    reserveAddSpace: Boolean,
    animate: Boolean,
    onSelect: () -> Unit,
    onClear: () -> Unit,
    onAdd: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        QueueHeadingAction(select, animate) { interactive -> QueueSelectButton(onSelect, interactive) }
        QueueHeadingAction(clear, animate, if (reserveAddSpace) Modifier.weight(1f, fill = false) else Modifier) { interactive ->
            val modifier = if (reserveAddSpace) Modifier.widthIn(max = 88.dp) else Modifier
            QueueClearButton(MaterialTheme.typography.labelLarge, onClear, modifier, interactive)
        }
        QueueHeadingAction(add, animate) { interactive ->
            Box(if (reserveAddSpace) Modifier.padding(start = 4.dp) else Modifier) { QueueAddAllButton(interactive, onAdd) }
        }
    }
}

@Composable
private fun QueueSelectButton(onSelect: () -> Unit, interactive: Boolean = true) {
    Box(
        modifier = Modifier.widthIn(max = 88.dp).heightIn(min = 48.dp)
            .clip(RoundedCornerShape(percent = 50))
            .clickable(enabled = interactive, role = Role.Button, onClick = onSelect)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text("Select", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.75f), maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun QueueHeadingActions(clearAtEnd: Boolean = false, animate: Boolean = false, content: @Composable () -> Unit) {
    val handleOffset = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 4.dp else (-4).dp
    val handleEndInset = 4.dp - handleOffset + 20.dp * (4f / 24f)
    val actionEndInset = if (clearAtEnd) {
        8.dp
    } else {
        val minimumSize = LocalMinimumInteractiveComponentSize.current
        val buttonSize = if (minimumSize.value > 40f) minimumSize else 40.dp
        (buttonSize - 20.dp) / 2 + 20.dp * (3f / 24f)
    }
    val targetOffset = actionEndInset - handleEndInset
    val offset = if (animate) animateDpAsState(targetOffset, queueHeadingTween(), label = "queue action edge").value else targetOffset
    Box(Modifier.offset(x = offset)) { content() }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QueueAddAllButton(interactive: Boolean, onClick: () -> Unit) {
    val label = "Add all to playlist"
    TooltipBox(
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = { PlainTooltip(containerColor = Color(0xFF282828), contentColor = Color.White) { Text(label, color = Color.White) } },
        state = rememberTooltipState(),
        focusable = false,
        enableUserInput = interactive,
    ) {
        IconButton(onClick = onClick, enabled = interactive) {
            Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = label, tint = Color.White.copy(alpha = 0.75f), modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun QueueClearButton(style: TextStyle, onClear: () -> Unit, modifier: Modifier, interactive: Boolean) {
    Text(
        text = "Clear",
        style = style,
        color = Color.White.copy(alpha = 0.75f),
        modifier = modifier
            .clip(RoundedCornerShape(percent = 50))
            .clickable(enabled = interactive, onClick = onClear)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    )
}

@Composable
private fun StandaloneAutoplayHeading(hasTracks: Boolean, reduceAnimation: Boolean, trailing: @Composable (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(BitChordIcons.Infinity, contentDescription = null, tint = Color.White.copy(alpha = 0.75f), modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        QueueHeadingLayout(Modifier.weight(1f), reduceAnimation, actions = { animate -> QueueHeadingActions { trailing(animate) } }) { width ->
            Column {
                QueueHeadingText("AutoPlay", width, MaterialTheme.typography.titleMedium, Color.White, reduceAnimation)
                QueueHeadingText(
                    text = if (hasTracks) "Similar music, selected to play next" else "Similar music will keep playing",
                    width = width,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.55f),
                    reduceAnimation = reduceAnimation,
                )
            }
        }
    }
}

private val QUEUE_EDGE_SCROLL_ZONE = 40.dp
private val QUEUE_EDGE_SCROLL_SPEED = 340.dp

@Composable
private fun rememberQueueDrag(listState: LazyListState, tracks: QueueTracks, onMove: (Int, Int) -> Unit): QueueDrag {
    val drag = remember(listState) { QueueDrag(listState) }
    drag.tracks = tracks
    drag.onMove = onMove
    with(LocalDensity.current) {
        drag.edgeZone = QUEUE_EDGE_SCROLL_ZONE.toPx()
        drag.edgeSpeed = QUEUE_EDGE_SCROLL_SPEED.toPx()
    }
    val direction = drag.autoScrollDir
    LaunchedEffect(drag, direction) {
        if (direction == 0) return@LaunchedEffect
        listState.scroll {
            var previous = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                val seconds = ((now - previous) / 1_000_000_000f).coerceAtMost(1f / 30f)
                previous = now
                if (scrollBy(drag.autoScrollSpeed * seconds) == 0f) break
                drag.scrolled()
            }
        }
    }
    return drag
}

private class QueueDrag(private val listState: LazyListState) {
    var tracks = QueueTracks.EMPTY
    var onMove: (Int, Int) -> Unit = { _, _ -> }
    var edgeZone = 0f
    var edgeSpeed = 0f

    var held by mutableStateOf<QueueTrack?>(null)
        private set

    var heldTop by mutableFloatStateOf(0f)
        private set

    var autoScrollDir by mutableIntStateOf(0)
        private set

    var autoScrollSpeed = 0f
        private set

    private var section = QueueSection.USER
    private var heldCenter = 0f
    private var heldSize = 0
    private var awaiting: Int? = null

    fun start(key: String, section: QueueSection) {
        val track = tracks[section].firstOrNull { it.key == key } ?: return
        val item = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key } ?: return
        this.section = section
        heldSize = item.size
        heldCenter = item.offset + item.size / 2f
        heldTop = item.offset.toFloat()
        awaiting = null
        held = track
    }

    fun drag(deltaY: Float) = settle(deltaY)

    fun scrolled() = settle(0f)

    fun end(key: String) {
        if (held?.key != key) return
        held = null
        awaiting = null
        setAutoScroll(0f)
    }

    private fun settle(deltaY: Float) {
        val key = held?.key ?: return
        val rows = tracks[section]
        val info = listState.layoutInfo
        val items = info.visibleItemsInfo
        val half = heldSize / 2f
        var center = heldCenter + deltaY
        rows.firstOrNull()?.let { first -> items.firstOrNull { it.key == first.key }?.let { center = center.coerceAtLeast(it.offset + half) } }
        rows.lastOrNull()?.let { last -> items.firstOrNull { it.key == last.key }?.let { center = center.coerceAtMost(it.offset + it.size - half) } }
        heldCenter = center
        val top = center - half
        val minTop = info.viewportStartOffset.toFloat()
        val viewportEnd = info.viewportEndOffset - info.afterContentPadding
        heldTop = top.coerceIn(minTop, (viewportEnd - heldSize).toFloat().coerceAtLeast(minTop))
        val dragged = items.firstOrNull { it.key == key } ?: return setAutoScroll(0f)
        aimAutoScroll(top, key, rows)
        awaiting?.let {
            if (dragged.index != it) return
            awaiting = null
        }
        val target = items
            .filter { item -> item.key != key && rows.any { it.key == item.key } }
            .minByOrNull { abs(it.offset + it.size / 2f - center) }
            ?: return
        if (abs(center - (target.offset + target.size / 2f)) > target.size / 2f) return
        if (target.index == listState.firstVisibleItemIndex && listState.canScrollBackward) return
        val from = rows.firstOrNull { it.key == key }?.timelineIndex ?: return
        val to = rows.firstOrNull { it.key == target.key }?.timelineIndex ?: return
        onMove(from, to)
        awaiting = target.index
    }

    private fun aimAutoScroll(top: Float, key: String, rows: List<QueueTrack>) {
        val info = listState.layoutInfo
        val speed = edgeScrollSpeed(
            top = top,
            bottom = top + heldSize,
            viewportStart = info.viewportStartOffset,
            viewportEnd = info.viewportEndOffset - info.afterContentPadding,
            zone = edgeZone,
            speed = edgeSpeed,
        )
        val blocked = when {
            speed < 0f -> rows.firstOrNull()?.key == key || !listState.canScrollBackward
            speed > 0f -> rows.lastOrNull()?.key == key || !listState.canScrollForward
            else -> true
        }
        setAutoScroll(if (blocked) 0f else speed)
    }

    private fun setAutoScroll(speed: Float) {
        autoScrollSpeed = speed
        val direction = when {
            speed > 0f -> 1
            speed < 0f -> -1
            else -> 0
        }
        if (autoScrollDir != direction) autoScrollDir = direction
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun InlineQueueRow(
    song: QueueEntry,
    artwork: @Composable (QueueEntry, Modifier) -> Unit,
    onClick: () -> Unit,
    onLongPress: (() -> Unit)? = null,
    selectionChecked: Boolean? = null,
    modifier: Modifier = Modifier,
    controlsVisible: Boolean = true,
    draggable: Boolean = false,
    lifted: Boolean = false,
    onDragStart: () -> Unit = {},
    onDrag: (Float) -> Unit = {},
    onDragEnd: () -> Unit = {},
    interactive: Boolean = true,
) {
    val ltr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val tap = rememberTap()
    val handle: @Composable () -> Unit = {
        if (draggable) {
            Icon(
                Icons.Rounded.DragHandle,
                contentDescription = "Drag to reorder",
                tint = Color.White.copy(alpha = 0.4f),
                modifier = Modifier
                    .size(20.dp)
                    .alpha(if (controlsVisible) 1f else 0f)
                    .then(if (controlsVisible) Modifier else Modifier.clearAndSetSemantics {})
                    .offset(x = if (ltr) 4.dp else (-4).dp)
                    .pointerInput(controlsVisible, interactive) {
                        if (!controlsVisible || !interactive) return@pointerInput
                        detectDragGestures(
                            onDragStart = { tap(); onDragStart() },
                            onDragEnd = { onDragEnd() },
                            onDragCancel = { onDragEnd() },
                            onDrag = { change, amount ->
                                change.consume()
                                onDrag(amount.y)
                            },
                        )
                    },
            )
            Spacer(Modifier.width(4.dp))
        } else if (ltr) {
            Spacer(Modifier.width(24.dp))
        }
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (lifted || selectionChecked == true) Color.White.copy(alpha = 0.06f) else Color.Transparent)
            .then(
                if (!interactive) Modifier
                else if (selectionChecked != null) Modifier.clickable(onClick = onClick)
                else Modifier.combinedClickable(onClick = { tap(); onClick() }, onLongClick = onLongPress?.let { { tap(); it() } }),
            )
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selectionChecked != null) {
            Checkbox(
                checked = selectionChecked,
                onCheckedChange = { onClick() },
                enabled = interactive,
                colors = CheckboxDefaults.colors(checkedColor = Color.White, uncheckedColor = Color.White.copy(alpha = 0.6f), checkmarkColor = Color.Black),
                modifier = Modifier.size(32.dp),
            )
        } else if (!ltr) {
            handle()
        }
        artwork(song, Modifier.size(44.dp).clip(RoundedCornerShape(6.dp)).background(Color.White.copy(alpha = 0.08f)))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(song.title, style = MaterialTheme.typography.titleMedium, color = Color.White.copy(alpha = 0.92f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(song.artist, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.55f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        when {
            selectionChecked != null -> Spacer(Modifier.width(24.dp))
            else -> if (ltr) handle()
        }
    }
}

private const val SHUFFLE_TAP_WINDOW_MS = 350L
private const val AUTOPLAY_TAP_WINDOW_MS = 350L

@Composable
fun QueuePlaybackControls(
    shuffleEnabled: Boolean?,
    repeatMode: Int?,
    autoplayEnabled: Boolean?,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleAutoplay: () -> Unit,
    autoMixEnabled: Boolean?,
    onToggleAutoMix: () -> Unit,
    autoMixAvailable: Boolean = true,
) {
    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (shuffleEnabled != null) {
                QueuePlaybackPill(
                    icon = BitChordIcons.QueueShuffle,
                    label = "Shuffle",
                    state = if (shuffleEnabled) "Shuffle on" else "Shuffle off",
                    active = shuffleEnabled,
                    onClick = onToggleShuffle,
                    modifier = Modifier.weight(1f),
                    tapWindowMs = SHUFFLE_TAP_WINDOW_MS,
                )
            }
            if (repeatMode != null) {
                QueuePlaybackPill(
                    icon = if (repeatMode == QUEUE_REPEAT_ONE) BitChordIcons.QueueRepeatOne else BitChordIcons.QueueRepeat,
                    label = "Repeat",
                    state = when (repeatMode) {
                        QUEUE_REPEAT_ONE -> "Repeat one"
                        QUEUE_REPEAT_ALL -> "Repeat all"
                        else -> "Repeat off"
                    },
                    active = repeatMode != 0,
                    onClick = onCycleRepeat,
                    modifier = Modifier.weight(1f),
                )
            }
            if (autoplayEnabled != null) {
                QueuePlaybackPill(
                    icon = BitChordIcons.Infinity,
                    label = "AutoPlay",
                    state = if (autoplayEnabled) "AutoPlay on" else "AutoPlay off",
                    active = autoplayEnabled,
                    onClick = onToggleAutoplay,
                    modifier = Modifier.weight(1f),
                    tapWindowMs = AUTOPLAY_TAP_WINDOW_MS,
                )
            }
            if (autoMixEnabled != null) {
                QueuePlaybackPill(
                    icon = BitChordIcons.QueueAutoMix,
                    label = "AutoMix",
                    state = if (autoMixEnabled) "AutoMix on" else "AutoMix off",
                    active = autoMixEnabled,
                    onClick = onToggleAutoMix,
                    modifier = Modifier.weight(1f),
                    enabled = autoMixAvailable,
                )
            }
        }
    }
}

@Composable
private fun QueuePlaybackPill(
    icon: ImageVector,
    label: String,
    state: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
    tapWindowMs: Long = 0L,
    enabled: Boolean = true,
) {
    val fill by animateColorAsState(Color.White.copy(alpha = if (active) 0.76f else 0.14f), label = "queuePillFill")
    val ink by animateColorAsState(if (active) Color.Black.copy(alpha = 0.9f) else Color.White, label = "queuePillInk")
    val tap = rememberTap()
    val lastTap = remember { mutableLongStateOf(-tapWindowMs) }
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .height(48.dp)
            .alpha(if (enabled) 1f else 0.38f)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button) {
                val now = android.os.SystemClock.uptimeMillis()
                if (now - lastTap.longValue >= tapWindowMs) {
                    lastTap.longValue = now
                    tap()
                    onClick()
                }
            }
            .semantics {
                contentDescription = label
                stateDescription = state
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier.fillMaxWidth()
                .height(36.dp)
                .clip(CircleShape)
                .background(fill)
                .indication(interaction, ripple(bounded = false, color = ink)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(24.dp))
        }
    }
}
