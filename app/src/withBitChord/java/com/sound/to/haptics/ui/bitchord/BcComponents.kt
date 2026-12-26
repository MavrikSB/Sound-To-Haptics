package com.sound.to.haptics.ui.bitchord

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import com.sound.to.haptics.ui.theme.glassRim
import com.sound.to.haptics.ui.theme.glassSurface
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.sound.to.haptics.ui.LocalAmbientInteraction
import com.sound.to.haptics.ui.pressScale
import com.sound.to.haptics.ui.theme.GlassAccentRed

val PAGE_GUTTER = 16.dp
val SHELF_CARD_WIDTH = 150.dp
val CARD_CORNER = RoundedCornerShape(12.dp)
val ROW_ART_CORNER = RoundedCornerShape(8.dp)

val isBitChordDark: Boolean
    @Composable get() = MaterialTheme.colorScheme.background.luminance() < 0.5f

@Composable
fun Modifier.thumbnailBorder(shape: androidx.compose.ui.graphics.Shape): Modifier = border(
    0.5.dp,
    if (isBitChordDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.08f),
    shape,
)

@Composable
fun BcArtwork(
    url: String?,
    modifier: Modifier = Modifier,
    px: Int = 544,
    shape: androidx.compose.ui.graphics.Shape = CARD_CORNER,
    border: Boolean = true,
) {
    val context = LocalContext.current
    var failed by remember(url) { mutableStateOf(false) }
    Box(
        modifier
            .clip(shape)
            .then(if (border) Modifier.thumbnailBorder(shape) else Modifier)
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        if (url.isNullOrBlank() || failed) {
            Icon(
                BitChordIcons.MusicNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxSize(0.34f),
            )
        } else {
            val model = remember(url, px) {
                ImageRequest.Builder(context)
                    .data(artworkAt(url, px))
                    .crossfade(220)
                    .build()
            }
            AsyncImage(
                model = model,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                onError = { failed = true },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
fun BcSectionHeader(
    title: String,
    subtitle: String = "",
    modifier: Modifier = Modifier,
    onShowAll: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .padding(horizontal = PAGE_GUTTER, vertical = 10.dp)
            .fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (onShowAll != null) {
            Text(
                text = "Show all",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable(onClick = onShowAll).padding(start = 12.dp, top = 4.dp, bottom = 4.dp),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BcShelfCard(
    title: String,
    subtitle: String,
    thumbnailUrl: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isCurrent: Boolean = false,
    isPlaying: Boolean = false,
    circle: Boolean = false,
    art: (@Composable () -> Unit)? = null,
) {
    val tap = rememberTap()
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier
            .width(SHELF_CARD_WIDTH)
            .then(modifier)
            .pressScale(interaction, pressedScale = 0.96f)
            .clickable(interactionSource = interaction, indication = null) { tap(); onClick() },
        horizontalAlignment = if (circle) Alignment.CenterHorizontally else Alignment.Start,
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
            if (art != null) {
                Box(Modifier.matchParentSize().clip(CARD_CORNER)) { art() }
            } else {
                BcArtwork(
                    url = thumbnailUrl,
                    shape = if (circle) CircleShape else CARD_CORNER,
                    modifier = Modifier.matchParentSize(),
                )
            }
            if (isCurrent && isPlaying) {
                Box(
                    Modifier
                        .align(Alignment.Center)
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center,
                ) { PlayingBars(color = Color.White, modifier = Modifier.size(20.dp)) }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = if (circle) TextAlign.Center else TextAlign.Start,
        )
        if (subtitle.isNotBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = if (circle) TextAlign.Center else TextAlign.Start,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BcSongRow(
    title: String,
    subtitle: String,
    thumbnailUrl: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trackNumber: Int? = null,
    isCurrent: Boolean = false,
    isPlaying: Boolean = false,
    duration: String? = null,
    artSize: Dp = 52.dp,
    activeTint: Color = GlassAccentRed,
    onLongClick: (() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val tap = rememberTap()
    val titleColor by animateColorAsState(
        targetValue = if (isCurrent) activeTint else MaterialTheme.colorScheme.onBackground,
        label = "songRowTitle",
    )
    val background by animateColorAsState(
        targetValue = if (isCurrent) activeTint.copy(alpha = 0.12f) else Color.Transparent,
        label = "songRowBackground",
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(background)
            .combinedClickable(
                onClick = { tap(); onClick() },
                onLongClick = onLongClick,
            )
            .padding(horizontal = PAGE_GUTTER, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (trackNumber != null) {
            Box(Modifier.width(28.dp).height(artSize), contentAlignment = Alignment.Center) {
                if (isCurrent) {
                    PlayingBars(color = activeTint, animate = isPlaying, modifier = Modifier.size(16.dp))
                } else {
                    Text(
                        "$trackNumber",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
            Spacer(Modifier.width(PAGE_GUTTER))
        } else {
            BcArtwork(
                url = thumbnailUrl,
                px = 226,
                shape = ROW_ART_CORNER,
                modifier = Modifier.size(artSize),
            )
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (isCurrent && trackNumber == null) {
            Spacer(Modifier.width(8.dp))
            PlayingBars(color = activeTint, animate = isPlaying, modifier = Modifier.size(16.dp))
        }
        if (duration != null) {
            Spacer(Modifier.width(8.dp))
            Text(
                duration,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        trailing?.invoke(this)
    }
}

@Composable
fun PlayingBars(
    color: Color,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
) {
    val transition = rememberInfiniteTransition(label = "playingBars")
    val periods = intArrayOf(520, 380, 610, 450)
    val heights = periods.mapIndexed { i, period ->
        if (animate) {
            transition.animateFloat(
                initialValue = 0.25f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    tween(period, delayMillis = i * 60, easing = FastOutSlowInEasing),
                    RepeatMode.Reverse,
                ),
                label = "bar$i",
            ).value
        } else {
            floatArrayOf(0.45f, 0.8f, 0.6f, 0.35f)[i]
        }
    }
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.Bottom,
    ) {
        heights.forEach { h ->
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight(h)
                    .clip(RoundedCornerShape(1.dp))
                    .background(color),
            )
        }
    }
}

@Composable
fun Modifier.bcGlassVeil(shape: androidx.compose.ui.graphics.Shape): Modifier {
    val rim = com.sound.to.haptics.ui.theme.LocalLiquidGlass.current
    return this
        .background(Color.White.copy(alpha = com.sound.to.haptics.ui.glassVeilAlpha(0.07f)), shape)
        .then(if (rim) Modifier.glassRim(shape) else Modifier)
        .border(1.dp, Color.White.copy(alpha = 0.10f), shape)
}

@Composable
private fun liquidBackdrop(): com.sound.to.haptics.ui.liquid.backdrop.Backdrop? {
    if (!com.sound.to.haptics.ui.theme.LocalLiquidGlass.current || !com.sound.to.haptics.ui.liquid.isLiquidGlassSupported()) return null
    return (com.sound.to.haptics.ui.theme.LocalGlassRenderer.current as? com.sound.to.haptics.ui.liquid.LiquidGlassRenderer)?.backdrop
}

@Composable
fun Modifier.bcGlass(shape: androidx.compose.ui.graphics.Shape, tint: Color? = null): Modifier =
    if (com.sound.to.haptics.ui.theme.LocalLiquidGlass.current) {
        this.glassSurface(shape, tint)
    } else if (tint != null) {
        this.background(tint, shape)
    } else {
        bcGlassVeil(shape)
    }

@Composable
fun BcCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 50.dp,
    iconSize: Dp = 22.dp,
    filled: Boolean = false,
    enabled: Boolean = true,
    container: Color = if (filled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
    tint: Color = if (filled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground,
) {
    val tap = rememberTap()
    val liquid = liquidBackdrop()
    if (!filled && liquid != null) {
        com.sound.to.haptics.ui.liquid.components.LiquidCircleButton(
            onClick = { tap(); onClick() },
            backdrop = liquid,
            size = size,
            enabled = enabled,
            modifier = modifier.graphicsLayer { alpha = if (enabled) 1f else 0.4f },
        ) {
            Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(iconSize))
        }
        return
    }
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(size)
            .pressScale(interaction, pressedScale = 0.9f)
            .then(if (filled) Modifier.clip(CircleShape).background(container) else Modifier.bcGlass(CircleShape))
            .clickable(interactionSource = interaction, indication = null, enabled = enabled) { tap(); onClick() }
            .graphicsLayer { alpha = if (enabled) 1f else 0.4f },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(iconSize))
    }
}

@Composable
fun BcGlassActionGroup(content: @Composable RowScope.() -> Unit) {
    val liquid = liquidBackdrop()
    if (liquid != null) {
        com.sound.to.haptics.ui.liquid.components.LiquidButton(
            onClick = {},
            backdrop = liquid,
            contentPadding = 2.dp,
            modifier = Modifier.height(44.dp),
            content = content,
        )
    } else {
        Row(
            Modifier.height(44.dp).bcGlass(CircleShape).padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

@Composable
fun BcGroupIcon(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onBackground,
) {
    val tap = rememberTap()
    Box(
        modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { tap(); onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(20.dp))
    }
}

@Composable
fun BcActionPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = true,
    height: Dp = 50.dp,
    enabled: Boolean = true,
) {
    val tap = rememberTap()
    val content = if (filled) Color.Black else MaterialTheme.colorScheme.onSurface
    val liquid = liquidBackdrop()
    if (liquid != null) {
        com.sound.to.haptics.ui.liquid.components.LiquidButton(
            onClick = { if (enabled) { tap(); onClick() } },
            backdrop = liquid,
            modifier = modifier.graphicsLayer { alpha = if (enabled) 1f else 0.4f },
            surfaceColor = if (filled) Color.White.copy(alpha = 0.86f) else Color.Unspecified,
        ) {
            Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.titleMedium, color = content, maxLines = 1)
        }
        return
    }
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .height(height)
            .pressScale(interaction, pressedScale = 0.95f)
            .clip(CircleShape)
            .then(
                if (filled) {
                    Modifier.bcGlass(CircleShape, tint = Color.White.copy(alpha = 0.88f))
                } else {
                    Modifier.bcGlass(CircleShape)
                },
            )
            .clickable(interactionSource = interaction, indication = null, enabled = enabled) { tap(); onClick() }
            .graphicsLayer { alpha = if (enabled) 1f else 0.4f }
            .padding(horizontal = 22.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.titleMedium, color = content, maxLines = 1)
    }
}

@Composable
fun BcPillTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    onSearch: () -> Unit = {},
    leading: ImageVector = BitChordIcons.Search,
    focusRequester: androidx.compose.ui.focus.FocusRequester? = null,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(cs.surfaceVariant)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(leading, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) {
                Text(placeholder, style = MaterialTheme.typography.bodyLarge, color = cs.onSurfaceVariant, maxLines = 1)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = cs.onBackground),
                cursorBrush = SolidColor(GlassAccentRed),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier),
            )
        }
        if (value.isNotEmpty()) {
            Icon(
                Icons.Rounded.Cancel,
                contentDescription = "Clear",
                tint = cs.onSurfaceVariant,
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .clickable { onValueChange("") },
            )
        }
    }
}

@Composable
fun BcMessageState(
    icon: ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(44.dp))
        Spacer(Modifier.height(14.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(18.dp))
            BcActionPill(icon = BitChordIcons.Repeat, label = actionLabel, onClick = onAction, filled = false, height = 44.dp)
        }
    }
}

@Composable
fun SkeletonBlock(modifier: Modifier = Modifier, shape: androidx.compose.ui.graphics.Shape = CARD_CORNER) {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
        label = "skeletonAlpha",
    )
    Box(modifier.clip(shape).graphicsLayer { this.alpha = alpha }.background(MaterialTheme.colorScheme.surfaceVariant))
}

@Composable
fun LikedMusicArt(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(Color(0xFFFF5E7A), GlassAccentRed, Color(0xFFB0102A)))),
        contentAlignment = Alignment.Center,
    ) {
        Icon(BitChordIcons.StarFilled, contentDescription = null, tint = Color.White, modifier = Modifier.size(52.dp))
    }
}

@Composable
fun BcMixArtwork(
    url: String?,
    modifier: Modifier = Modifier,
    px: Int = 544,
    shape: androidx.compose.ui.graphics.Shape = CARD_CORNER,
    border: Boolean = true,
    mini: Boolean = false,
) {
    val blend by com.sound.to.haptics.haptics.AutoMix.state.collectAsState()
    val settings by com.sound.to.haptics.settings.AppSettings.state.collectAsState()
    val next = blend?.takeIf { if (mini) settings.automixMiniArtTransition else settings.automixArtTransition }
    Box(modifier) {
        BcArtwork(url, Modifier.matchParentSize(), px, shape, border)
        if (next != null) {
            BcArtwork(next.artwork as? String, Modifier.matchParentSize().graphicsLayer { alpha = next.progress }, px, shape, border)
        }
    }
}
