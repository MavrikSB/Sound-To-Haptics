package com.sound.to.haptics.ui.bitchord

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ShelfRow(
    contentPadding: PaddingValues,
    horizontalArrangement: Arrangement.Horizontal,
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    content: LazyListScope.() -> Unit,
) {
    LazyRow(
        modifier = modifier,
        state = state,
        contentPadding = contentPadding,
        horizontalArrangement = horizontalArrangement,
        flingBehavior = rememberSnapFlingBehavior(lazyListState = state),
        content = content,
    )
}

fun trackColumnWidth(available: Dp): Dp = minOf(available * 0.88f, 400.dp)

data class LibraryGridSpec(val columns: Int, val cardWidth: Dp)

val LIBRARY_GRID_SPACING = 12.dp

fun libraryGrid(available: Dp): LibraryGridSpec {
    val raw = ((available + LIBRARY_GRID_SPACING) / (140.dp + LIBRARY_GRID_SPACING)).toInt()
    val columns = raw.coerceIn(2, 6)
    return LibraryGridSpec(columns, (available - LIBRARY_GRID_SPACING * (columns - 1)) / columns)
}

const val MOTION_FRAME_GAP_MS = 25L

fun localizeCardSubtitle(subtitle: String): String = subtitle

@OptIn(ExperimentalFoundationApi::class)
fun Modifier.longPressMenuClickable(onClick: () -> Unit, onLongClick: (() -> Unit)?): Modifier =
    combinedClickable(onClick = onClick, onLongClick = onLongClick)

fun Modifier.contextClick(@Suppress("UNUSED_PARAMETER") onClick: (() -> Unit)?): Modifier = this

@Composable
fun ShimmerBox(modifier: Modifier, shape: Shape = RoundedCornerShape(8.dp)) {
    val t = rememberInfiniteTransition(label = "shimmer")
    val a by t.animateFloat(0.06f, 0.13f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "shimmerAlpha")
    Box(modifier.clip(shape).background(MaterialTheme.colorScheme.onBackground.copy(alpha = a)))
}

@Composable
fun SectionHeaderSkeleton() {
    Column(Modifier.padding(horizontal = PAGE_GUTTER, vertical = 10.dp)) {
        ShimmerBox(Modifier.width(140.dp).height(18.dp))
    }
}

@Composable
fun RowMoreButton(onClick: () -> Unit, modifier: Modifier = Modifier, tint: Color = MaterialTheme.colorScheme.onSurfaceVariant, iconSize: Dp = 20.dp) {
    Box(
        modifier.offset(x = 8.dp).size(36.dp).clip(CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.MoreVert, contentDescription = "More", tint = tint, modifier = Modifier.size(iconSize))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CompactTrackRow(
    title: String,
    subtitle: String,
    thumbnailUrl: String?,
    onClick: () -> Unit,
    onLongPress: (() -> Unit)?,
    isCurrent: Boolean = false,
    isPlaying: Boolean = false,
) {
    Row(
        Modifier.fillMaxWidth().longPressMenuClickable(onClick = onClick, onLongClick = onLongPress).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(48.dp)) {
            BcArtwork(thumbnailUrl, px = 160, shape = RoundedCornerShape(7.dp), modifier = Modifier.size(48.dp))
            if (isCurrent && isPlaying) PlayingBars(Color.White, Modifier.align(Alignment.Center).size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (onLongPress != null) RowMoreButton(onClick = onLongPress)
    }
}
