package com.sound.to.haptics.ui.bitchord

import androidx.compose.runtime.collectAsState
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.layout.heightIn
import com.sound.to.haptics.ui.liquid.backdrop.backdrops.layerBackdrop
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sound.to.haptics.bitchord.ArtistUi
import com.sound.to.haptics.bitchord.BitChordSongItem
import com.sound.to.haptics.bitchord.data.model.HEADER_ART_PX
import com.sound.to.haptics.bitchord.data.model.HomeShelf
import com.sound.to.haptics.bitchord.data.model.ShelfItem
import com.sound.to.haptics.bitchord.data.model.artworkAt
import com.sound.to.haptics.bitchord.toItem
import kotlin.math.roundToInt

private const val MAX_ARTIST_SONGS = 20
private const val SONGS_PER_COLUMN = 4
private const val ARTIST_ROW_MAX_ITEMS = 5
private const val ARTIST_PHOTO_RATIO = 0.95f
private val HEADER_GUTTER = PAGE_GUTTER + 8.dp
private val ARTIST_CONTENT_GUTTER = PAGE_GUTTER
private val HEADER_DROP = 44.dp
private val ARTIST_HEADER_LIFT = 64.dp
private val ARTIST_PLAY_BUTTON = 70.dp
private const val ARTIST_PLAY_ICON_SCALE = 0.56f
private val ARTIST_SIDE_BUTTON = 52.dp
private val ARTIST_ACTION_GAP = 24.dp
private const val LIGHT_FILL_ALPHA = 0.07f
private const val DISABLED_ACTION_ALPHA = 0.38f
private const val EDGE_ALPHA = 0.10f
private const val COVER_EDGE_ALPHA = 0.215f
private val TOP_RELEASE_CORNER = 24.dp
private val TOP_RELEASE_INSET = 12.dp

class BcArtistActions(
    val onBack: () -> Unit,
    val onPlay: (List<BitChordSongItem>, Int) -> Unit,
    val onShuffle: (List<BitChordSongItem>) -> Unit,
    val onOpen: (ShelfItem) -> Unit,
    val onSongMenu: (BitChordSongItem) -> Unit,
    val onSubscribe: () -> Unit = {},
)

@Composable
fun BcArtistPage(artist: ArtistUi, activeVideoId: String?, isPlaying: Boolean, bottomInset: Dp, actions: BcArtistActions) {
    BackHandler(onBack = actions.onBack)
    val page = artist.page
    val appleArt by androidx.compose.runtime.produceState(
        com.sound.to.haptics.bitchord.data.AppleArtistArtRepository.cached(artist.browseId),
        page,
    ) {
        val loaded = page ?: return@produceState
        value = com.sound.to.haptics.bitchord.data.AppleArtistArtRepository.artFor(
            artist.browseId,
            loaded.name ?: artist.name,
            com.sound.to.haptics.bitchord.data.AppleCatalogue.titlesOf(loaded),
        ) ?: value
    }
    val art = appleArt
    val signatureBase = com.sound.to.haptics.settings.AppSettings.state.collectAsState().value.let {
        com.sound.to.haptics.bitchord.data.ArtistSignatureRepository.effectiveBaseUrl(it.signatureApiEnabled, it.signatureApiUrl)
    }
    val signatureName = page?.name ?: artist.name
    val signature by androidx.compose.runtime.produceState(
        com.sound.to.haptics.bitchord.data.ArtistSignatureRepository.cached(signatureName, signatureBase),
        signatureName, signatureBase,
    ) {
        value = com.sound.to.haptics.bitchord.data.ArtistSignatureRepository.signatureFor(signatureName, signatureBase)
    }
    val photo = art?.heroUrl ?: page?.thumbnailUrl?.artworkAt(HEADER_ART_PX)
    val edge = rememberArtworkEdgeColor(page?.thumbnailUrl)
    val wash by androidx.compose.animation.animateColorAsState(
        art?.let { androidx.compose.ui.graphics.lerp(Color(it.background), Color.Black, ARTIST_WASH_DARKEN) } ?: edge,
        androidx.compose.animation.core.tween(500),
        label = "artistWash",
    )
    val playFill = art?.let { playButtonFill(Color(it.accent), Color(it.background)) } ?: Color.White
    val songs = remember(page) { page?.songs.orEmpty().take(MAX_ARTIST_SONGS).map { it.toItem() } }
    val listState = rememberLazyListState()
    val artistBackground = com.sound.to.haptics.ui.liquid.backdrop.backdrops.rememberLayerBackdrop()
    val artistContent = com.sound.to.haptics.ui.liquid.backdrop.backdrops.rememberLayerBackdrop()
    BoxWithConstraints(Modifier.fillMaxSize().background(wash)) {
        val artHeight = (maxWidth / ARTIST_PHOTO_RATIO).coerceAtMost(maxHeight * 0.6f)
        val artPx = with(androidx.compose.ui.platform.LocalDensity.current) { artHeight.toPx() }
        Box(Modifier.fillMaxSize().layerBackdrop(artistContent)) {
        Box(Modifier.fillMaxSize().layerBackdrop(artistBackground).background(wash)) {
            ArtistBackground(photo, wash, artHeight, listState)
            com.sound.to.haptics.ui.SnowBackground()
        }
        androidx.compose.runtime.CompositionLocalProvider(com.sound.to.haptics.ui.theme.LocalGlassRenderer provides remember(artistBackground) { com.sound.to.haptics.ui.liquid.LiquidGlassRenderer(artistBackground) }) {
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = bottomInset + 24.dp)) {
            item(key = "header") {
                Box(Modifier.fillMaxWidth()) {
                    Spacer(Modifier.fillMaxWidth().height(artHeight + HEADER_DROP - ARTIST_HEADER_LIFT))
                    val logo = art?.logoUrl
                    if (logo != null) {
                        coil.compose.AsyncImage(
                            model = logo,
                            contentDescription = page?.name ?: artist.name,
                            contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(start = HEADER_GUTTER, end = HEADER_GUTTER, bottom = 7.dp)
                                .fillMaxWidth()
                                .aspectRatio(art.logoAspect.coerceIn(1.2f, 8f))
                                .heightIn(max = 150.dp),
                        )
                    } else {
                        androidx.compose.foundation.layout.Column(
                            Modifier.align(Alignment.BottomCenter).padding(start = HEADER_GUTTER, end = HEADER_GUTTER, top = 14.dp, bottom = 7.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            signature?.let { sig ->
                                coil.compose.AsyncImage(
                                    model = sig.imageUrl,
                                    contentDescription = null,
                                    contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                                    colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color.White),
                                    modifier = Modifier.fillMaxWidth(0.62f).aspectRatio(sig.aspect.coerceIn(1.2f, 6f)).heightIn(max = 72.dp),
                                )
                            }
                            Text(
                                page?.name ?: artist.name,
                                style = MaterialTheme.typography.displayLarge,
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
            if (songs.isNotEmpty()) {
                item(key = "actions") {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = HEADER_GUTTER),
                        horizontalArrangement = Arrangement.spacedBy(ARTIST_ACTION_GAP, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BcCircleButton(BitChordIcons.Shuffle, "Shuffle", { actions.onShuffle(songs) }, size = ARTIST_SIDE_BUTTON, iconSize = ARTIST_SIDE_BUTTON * 0.44f, tint = Color.White)
                        PlayCircle(fill = playFill, onClick = { actions.onPlay(songs, 0) })
                        val subscribed = page?.subscription?.subscribed == true
                        BcCircleButton(
                            if (subscribed) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            if (subscribed) "Unsubscribe" else "Subscribe",
                            actions.onSubscribe,
                            size = ARTIST_SIDE_BUTTON,
                            iconSize = ARTIST_SIDE_BUTTON * 0.44f,
                            enabled = page?.subscription != null,
                            tint = Color.White,
                        )
                    }
                    Spacer(Modifier.height(22.dp))
                }
            }
            val topRelease = page?.sections?.topRelease()
            if (topRelease != null) item(key = "top-release") { TopReleaseCard(topRelease) { actions.onOpen(topRelease) } }
            if (artist.loading) {
                item(key = "loading") {
                    Column(Modifier.padding(horizontal = ARTIST_CONTENT_GUTTER), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        repeat(4) { ShimmerBox(Modifier.fillMaxWidth().height(48.dp)) }
                    }
                }
            }
            if (songs.isNotEmpty()) {
                item(key = "top-songs") {
                    SectionHeading("Top songs")
                    BoxWithConstraints {
                        val columnWidth = trackColumnWidth(maxWidth)
                        val columns = remember(songs) { songs.withIndex().chunked(SONGS_PER_COLUMN) }
                        ShelfRow(contentPadding = PaddingValues(horizontal = ARTIST_CONTENT_GUTTER), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(columns.size) { c ->
                                Column(Modifier.width(columnWidth)) {
                                    columns[c].forEach { (index, song) ->
                                        CompactTrackRow(
                                            title = song.title,
                                            subtitle = song.artist,
                                            thumbnailUrl = song.thumbnailUrl,
                                            onClick = { actions.onPlay(songs, index) },
                                            onLongPress = { actions.onSongMenu(song) },
                                            isCurrent = song.videoId == activeVideoId,
                                            isPlaying = isPlaying,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            items(page?.sections.orEmpty(), key = { "section:" + it.title }) { shelf ->
                Column(Modifier.padding(top = 22.dp)) {
                    SectionHeading(shelf.title)
                    ShelfRow(contentPadding = PaddingValues(horizontal = ARTIST_CONTENT_GUTTER), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(shelf.items.take(ARTIST_ROW_MAX_ITEMS)) { item -> SectionCard(item) { actions.onOpen(item) } }
                    }
                }
            }
            val description = page?.description
            if (!description.isNullOrBlank() || page?.subscriberCountText != null || page?.monthlyListenerCount != null) {
                item(key = "about") {
                    Box(Modifier.padding(top = 28.dp)) {
                        AboutSection("About the artist", description?.takeIf { it.isNotBlank() }, page.subscriberCountText, page.monthlyListenerCount)
                    }
                }
            }
        }
        }
        }
        if (rememberTopBlurEnabled()) {
            BcTopFadeBlur(
                backdrop = artistContent,
                alpha = {
                    if (listState.firstVisibleItemIndex > 0) 1f
                    else ((listState.firstVisibleItemScrollOffset - artPx * 0.5f) / (artPx * 0.5f)).coerceIn(0f, 1f)
                },
            )
        }
        androidx.compose.runtime.CompositionLocalProvider(com.sound.to.haptics.ui.theme.LocalGlassRenderer provides remember(artistContent) { com.sound.to.haptics.ui.liquid.LiquidGlassRenderer(artistContent) }) {
            BcCircleButton(
                Icons.AutoMirrored.Rounded.ArrowBack,
                "Back",
                actions.onBack,
                Modifier.windowInsetsPadding(WindowInsets.statusBars).padding(start = PAGE_GUTTER, top = 8.dp),
                size = 40.dp,
                tint = Color.White,
            )
        }
    }
}

@Composable
private fun ArtistBackground(photo: String?, wash: Color, artHeight: Dp, listState: LazyListState) {
    Box(Modifier.fillMaxSize().clipToBounds()) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(artHeight)
                .offset { IntOffset(0, (if (listState.firstVisibleItemIndex == 0) -listState.firstVisibleItemScrollOffset.toFloat() else -artHeight.toPx() * 2f).roundToInt()) },
        ) {
            coil.compose.AsyncImage(
                model = photo,
                contentDescription = null,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
            Box(
                Modifier.matchParentSize().background(
                    Brush.verticalGradient(
                        0.45f to Color.Transparent,
                        0.65f to wash.copy(alpha = 0.30f),
                        0.82f to wash.copy(alpha = 0.72f),
                        0.94f to wash.copy(alpha = 0.95f),
                        1.00f to wash,
                    ),
                ),
            )
        }
    }
}

@Composable
private fun PlayCircle(fill: Color, onClick: () -> Unit) {
    val tap = rememberTap()
    val glass = (com.sound.to.haptics.ui.theme.LocalGlassRenderer.current as? com.sound.to.haptics.ui.liquid.LiquidGlassRenderer)?.backdrop
    if (glass != null && com.sound.to.haptics.ui.theme.LocalLiquidGlass.current && com.sound.to.haptics.ui.liquid.isLiquidGlassSupported()) {
        com.sound.to.haptics.ui.liquid.components.LiquidCircleButton(
            onClick = { tap(); onClick() },
            backdrop = glass,
            size = ARTIST_PLAY_BUTTON,
            surfaceColor = fill.copy(alpha = 0.92f),
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = Color.Black, modifier = Modifier.size(ARTIST_PLAY_BUTTON * ARTIST_PLAY_ICON_SCALE))
        }
        return
    }
    Box(
        Modifier
            .size(ARTIST_PLAY_BUTTON)
            .clip(CircleShape)
            .clickable { tap(); onClick() }
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawCircle(fill)
                val box = size.minDimension * ARTIST_PLAY_ICON_SCALE
                val unit = box / 24f
                val origin = Offset((size.width - box) / 2f, (size.height - box) / 2f)
                val triangle = Path().apply {
                    moveTo(origin.x + 6.8f * unit, origin.y + 4.8f * unit)
                    lineTo(origin.x + 19.2f * unit, origin.y + 12f * unit)
                    lineTo(origin.x + 6.8f * unit, origin.y + 19.2f * unit)
                    close()
                }
                drawPath(triangle, Color.Black, blendMode = BlendMode.Clear)
                drawPath(triangle, Color.Black, style = Stroke(width = 2f * unit, cap = StrokeCap.Round, join = StrokeJoin.Round), blendMode = BlendMode.Clear)
            },
    )
}

@Composable
private fun CircleIconButton(icon: ImageVector, contentDescription: String, onClick: () -> Unit, enabled: Boolean = true) {
    val tap = rememberTap()
    Box(
        Modifier
            .size(ARTIST_SIDE_BUTTON)
            .alpha(if (enabled) 1f else DISABLED_ACTION_ALPHA)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = LIGHT_FILL_ALPHA), CircleShape)
            .border(1.dp, Color.White.copy(alpha = EDGE_ALPHA), CircleShape)
            .clickable(enabled = enabled) { tap(); onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = Color.White, modifier = Modifier.size(ARTIST_SIDE_BUTTON * 0.44f))
    }
}

@Composable
private fun TopReleaseCard(item: ShelfItem, onClick: () -> Unit) {
    val shape = RoundedCornerShape(TOP_RELEASE_CORNER)
    val coverShape = RoundedCornerShape(TOP_RELEASE_CORNER - TOP_RELEASE_INSET)
    val kind = item.subtitle.lowercase()
    val label = when {
        kind.contains("single") -> "Recent Single"
        Regex("""\bep\b""").containsMatchIn(kind) -> "Recent EP"
        else -> "Recent Album"
    }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = ARTIST_CONTENT_GUTTER)
            .padding(bottom = 22.dp)
            .clip(shape)
            .background(Color.White.copy(alpha = LIGHT_FILL_ALPHA), shape)
            .border(1.dp, Color.White.copy(alpha = EDGE_ALPHA), shape)
            .clickable(onClick = onClick)
            .padding(TOP_RELEASE_INSET),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BcArtwork(item.thumbnailUrl, px = 480, shape = coverShape, border = false, modifier = Modifier.size(96.dp).border(1.dp, Color.White.copy(alpha = COVER_EDGE_ALPHA), coverShape))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            val secondary = Color.White.copy(alpha = 0.55f)
            Text(item.subtitle, style = MaterialTheme.typography.bodyMedium, color = secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(item.title, style = MaterialTheme.typography.titleLarge.copy(lineHeight = 22.sp), color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(label, style = MaterialTheme.typography.bodyMedium, color = secondary, maxLines = 1)
        }
    }
}

private fun List<HomeShelf>.topRelease(): ShelfItem? =
    asSequence()
        .flatMap { it.items.asSequence() }
        .filter { it.browseId?.startsWith("MPRE") == true }
        .withIndex()
        .maxWithOrNull(compareBy<IndexedValue<ShelfItem>> { Regex("""\b(19|20)\d{2}\b""").find(it.value.subtitle)?.value?.toIntOrNull() ?: 0 }.thenByDescending { it.index })
        ?.value

@Composable
private fun SectionHeading(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.headlineMedium,
        color = Color.White,
        modifier = Modifier.fillMaxWidth().padding(start = ARTIST_CONTENT_GUTTER, end = ARTIST_CONTENT_GUTTER, top = 10.dp, bottom = 8.dp),
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SectionCard(item: ShelfItem, onClick: () -> Unit) {
    Column(Modifier.width(SHELF_CARD_WIDTH).longPressMenuClickable(onClick = onClick, onLongClick = null)) {
        BcArtwork(item.thumbnailUrl, px = 480, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth().aspectRatio(1f))
        Spacer(Modifier.height(8.dp))
        Text(item.title, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(item.subtitle, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.6f), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun AboutSection(title: String, text: String?, subscribers: String?, monthly: String?) {
    var expanded by remember(text) { mutableStateOf(false) }
    var clipped by remember(text) { mutableStateOf(false) }
    Column {
        Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White, modifier = Modifier.padding(start = ARTIST_CONTENT_GUTTER, end = ARTIST_CONTENT_GUTTER, top = 2.dp, bottom = 6.dp))
        if (text != null) {
            Text(
                text,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = Color.White.copy(alpha = 0.6f),
                maxLines = if (expanded) Int.MAX_VALUE else 2,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { if (!expanded) clipped = it.hasVisualOverflow },
                modifier = Modifier.fillMaxWidth().animateContentSize().padding(horizontal = ARTIST_CONTENT_GUTTER)
                    .let { m -> if (clipped || expanded) m.clickable { expanded = !expanded } else m },
            )
            if (clipped || expanded) {
                Text(
                    if (expanded) "Less" else "More",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = ARTIST_CONTENT_GUTTER, vertical = 4.dp).clickable { expanded = !expanded },
                )
            }
        }
        if (subscribers != null || monthly != null) {
            Spacer(Modifier.height(if (text != null) 12.dp else 4.dp))
            Column(Modifier.fillMaxWidth().padding(start = ARTIST_CONTENT_GUTTER, end = ARTIST_CONTENT_GUTTER, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                subscribers?.let { StatChip(Icons.Rounded.Person, "${it.substringBefore(' ')} subscribers") }
                monthly?.let { StatChip(Icons.Rounded.GraphicEq, "${it.substringBefore(' ')} monthly listeners") }
            }
        }
    }
}

@Composable
private fun StatChip(icon: ImageVector, text: String) {
    Row(
        Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.10f)).padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.6f))
    }
}

private const val ARTIST_WASH_DARKEN = 0.38f

internal fun playButtonFill(accent: Color, background: Color): Color = when {
    accent.luminance() >= MIN_PLAY_LUMINANCE -> accent
    background.luminance() >= MIN_PLAY_LUMINANCE -> background
    else -> Color.White
}

private const val MIN_PLAY_LUMINANCE = 0.4f
