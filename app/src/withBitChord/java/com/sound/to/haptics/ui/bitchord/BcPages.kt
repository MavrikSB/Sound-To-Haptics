package com.sound.to.haptics.ui.bitchord

import androidx.compose.ui.graphics.luminance
import androidx.activity.compose.BackHandler
import com.sound.to.haptics.ui.liquid.backdrop.backdrops.layerBackdrop
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.border
import androidx.compose.ui.focus.focusRequester
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sound.to.haptics.R
import com.sound.to.haptics.bitchord.BitChordBrowseState
import com.sound.to.haptics.bitchord.BitChordPlaylistItem
import com.sound.to.haptics.bitchord.BitChordSongItem
import com.sound.to.haptics.bitchord.BrowseStatus
import com.sound.to.haptics.bitchord.HomeShelfItem
import androidx.compose.runtime.collectAsState
import com.sound.to.haptics.bitchord.HomeTileItem
import com.sound.to.haptics.bitchord.auth.WebSessionMode
import com.sound.to.haptics.bitchord.auth.YtMusicLoginScreen
import com.sound.to.haptics.ui.formatBitChordTime
import com.sound.to.haptics.ui.pressScale
import com.sound.to.haptics.ui.theme.GlassAccentRed
import com.sound.to.haptics.ui.theme.GlassPill
import com.sound.to.haptics.ui.theme.ambientGlow

class BcHomeActions(
    val onOpenSearch: () -> Unit,
    val onAccount: () -> Unit,
    val onPlayList: (List<BitChordSongItem>, Int) -> Unit,
    val onOpenPlaylist: (BitChordPlaylistItem) -> Unit,
    val onOpenLiked: () -> Unit,
    val onOpenTile: (HomeTileItem) -> Unit,
    val onRetry: () -> Unit,
    val onRetryPlayback: () -> Unit = {},
    val onPlayFrom: (List<BitChordSongItem>, Int, String) -> Unit = { l, i, _ -> onPlayList(l, i) },
    val onTopPick: (com.sound.to.haptics.bitchord.data.model.TopPick, String) -> Unit = { _, _ -> },
    val onMood: (com.sound.to.haptics.bitchord.data.model.TopPickMood, String) -> Unit = { _, _ -> },
    val onTrackMenu: (BitChordSongItem) -> Unit = {},
    val onOpenPlaylists: () -> Unit = {},
    val onChristmas: () -> Unit = {},
    val onChip: (com.sound.to.haptics.bitchord.data.model.HomeChip?) -> Unit = {},
)

private fun HomeTileItem.asSong() = videoId?.let {
    BitChordSongItem(videoId = it, title = title, artist = com.sound.to.haptics.bitchord.artistFromSubtitle(subtitle), thumbnailUrl = thumbnailUrl, durationMs = 0L)
}

private fun BitChordSongItem.durationLabel(): String? = durationMs.takeIf { it > 0 }?.let(::formatBitChordTime)

@Composable
fun BcWordmark(modifier: Modifier = Modifier, height: Dp = 30.dp, tint: Color = MaterialTheme.colorScheme.onBackground) {
    Icon(
        painter = painterResource(R.drawable.bc_logo),
        contentDescription = "BitChord",
        tint = tint,
        modifier = modifier.height(height).aspectRatio(730f / 484f),
    )
}

@Composable
fun BcHomePage(
    browse: BitChordBrowseState,
    accountName: String?,
    accountAvatar: String? = null,
    activeVideoId: String?,
    isPlaying: Boolean,
    online: Boolean,
    error: String?,
    bottomInset: Dp,
    actions: BcHomeActions,
    topFade: androidx.compose.runtime.MutableFloatState? = null,
) {
    val listState = rememberLazyListState()
    if (topFade != null) {
        LaunchedEffect(listState) {
            androidx.compose.runtime.snapshotFlow {
                val items = listState.layoutInfo.visibleItemsInfo
                when (listState.firstVisibleItemIndex) {
                    0 -> {
                        val status = items.firstOrNull { it.index == 0 }?.size ?: 0
                        val title = items.firstOrNull { it.index == 1 }?.size ?: 1
                        ((listState.firstVisibleItemScrollOffset - status).toFloat() / title).coerceIn(0f, 1f)
                    }
                    1 -> {
                        val title = items.firstOrNull { it.index == 1 }?.size ?: 1
                        (listState.firstVisibleItemScrollOffset.toFloat() / title).coerceIn(0f, 1f)
                    }
                    else -> 1f
                }
            }.collect { topFade.floatValue = it }
        }
    }
    var showMoods by remember { mutableStateOf(false) }
    val holiday by com.sound.to.haptics.ui.Holidays.christmas.collectAsState()
    var snowBurst by remember { mutableIntStateOf(0) }
    val prefs = com.sound.to.haptics.settings.AppSettings.state.collectAsState().value
    LaunchedEffect(browse.homeShelves) {
        if (browse.homeShelves.isNotEmpty()) com.sound.to.haptics.ui.settings.HomeSections.seen.value = browse.homeShelves.map { it.title }.distinct()
    }
    val arranged = remember(browse.homeShelves, prefs.hideHomeVideos, prefs.homeHidden, prefs.homeOrder) {
        val base = if (!prefs.hideHomeVideos) {
            browse.homeShelves
        } else {
            browse.homeShelves.mapNotNull { shelf ->
                val kept = shelf.items.filterNot { it.isVideoTile() }
                if (kept.isEmpty()) null else shelf.copy(items = kept)
            }
        }
        com.sound.to.haptics.ui.settings.HomeSections.arrange(base, prefs) { it.title }
    }
    val speedDial = if (prefs.homeSpeedDial) arranged.firstOrNull { com.sound.to.haptics.ui.settings.HomeSections.isSpeedDial(it.title) } else null
    val shelves = if (speedDial == null) arranged else arranged.filter { it !== speedDial }
    Box(Modifier.fillMaxSize()) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomInset + 24.dp),
    ) {
        item(key = "status") { Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars)) }
        item(key = "title") {
            val logoHeight = with(androidx.compose.ui.platform.LocalDensity.current) { (MaterialTheme.typography.displayLarge.fontSize * 0.9f).toDp() }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = PAGE_GUTTER).padding(top = 12.dp, bottom = 22.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (holiday) FestiveWordmark(logoHeight) { snowBurst++; actions.onChristmas() } else BcWordmark(height = logoHeight)
                Spacer(Modifier.weight(1f))
            }
        }
        item(key = "banners") {
            Column(Modifier.padding(horizontal = PAGE_GUTTER)) {
                AnimatedVisibility(!online, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                    GlassPill(text = "You're offline. Saved haptic tracks still play.", icon = Icons.Rounded.CloudOff, modifier = Modifier.padding(bottom = 8.dp))
                }
                AnimatedVisibility(error != null, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                    GlassPill(
                        text = error.orEmpty(),
                        icon = Icons.Rounded.ErrorOutline,
                        iconTint = GlassAccentRed,
                        modifier = Modifier.padding(bottom = 8.dp).clip(CircleShape).clickable(onClick = actions.onRetryPlayback),
                    )
                }
            }
        }

        if (!prefs.hideHomeChips && browse.homeChips.isNotEmpty()) {
            item(key = "chips") { HomeChipRow(browse.homeChips, browse.selectedHomeChip, actions.onChip) }
        }
        if (browse.selectedHomeChip != null && !prefs.hideHomeChips) {
            val narrowed = browse.homeChipShelves
            if (narrowed == null) {
                items(3, key = { "chip-skeleton:$it" }) { SkeletonShelf() }
            } else {
                itemsIndexed(narrowed, key = { i, shelf -> "chip:$i:${shelf.title}" }) { _, shelf -> HomeShelf(shelf, activeVideoId, isPlaying, actions) }
                if (narrowed.isEmpty()) item(key = "chip-empty") {
                    BcMessageState(icon = BitChordIcons.MusicNote, title = "Nothing here yet", body = "", actionLabel = "Try again", onAction = { actions.onChip(browse.selectedHomeChip) })
                }
            }
            return@LazyColumn
        }

        if (speedDial != null) item(key = "speed-dial") { SpeedDialGrid(speedDial, activeVideoId, isPlaying, actions) }

        val picks = browse.topPicks
        if (!prefs.hideTopPicks) when {
            !picks.isNullOrEmpty() -> item(key = "top-picks") {
                TopPicksShelf(picks = picks, listenerName = accountName, onClick = actions.onTopPick, onLongPress = null)
            }
            picks == null && browse.homeLoading -> topPicksSkeleton()
        }

        val recents = browse.recentlyPlayed
        if (recents.isNotEmpty() && !prefs.hideRecents) {
            item(key = "recents") {
                RecentShelf("Recents", "", recents, activeVideoId, isPlaying, onPlay = { actions.onPlayFrom(recents, it, "Recents") }, onMenu = actions.onTrackMenu)
            }
        }

        shelves.forEachIndexed { index, shelf ->
            if (index == 1 && !prefs.hideHomeMoods) item(key = "find-your-mood") { FindYourMoodShelf(actions.onMood, onShowAll = { showMoods = true }) }
            item(key = "shelf:$index:${shelf.title}") { HomeShelf(shelf, activeVideoId, isPlaying, actions) }
        }
        if (browse.homeShelves.isEmpty() && browse.homeLoading) {
            items(2, key = { "skeleton:$it" }) { SkeletonShelf() }
        }

        if (com.sound.to.haptics.ui.settings.HomeSections.PLAYLISTS !in prefs.homeHidden) item(key = "playlists") {
            val webDav by com.sound.to.haptics.bitchord.data.remote.MusicServers.webDav.collectAsState()
            val smb by com.sound.to.haptics.bitchord.data.remote.MusicServers.smb.collectAsState()
            Column(Modifier.padding(bottom = 26.dp)) {
                BcSectionHeader("Your playlists", onShowAll = actions.onOpenPlaylists)
                ShelfRow(contentPadding = PaddingValues(horizontal = PAGE_GUTTER), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    item(key = "liked") {
                        BcShelfCard(title = "Liked Music", subtitle = "Auto playlist", thumbnailUrl = null, onClick = actions.onOpenLiked, art = { LikedMusicArt() })
                    }
                    if (webDav.configured) {
                        item(key = "webdav") {
                            val library = BitChordPlaylistItem(com.sound.to.haptics.bitchord.data.webdav.WebDavConfig.BROWSE_ID, "WebDAV", null, "Music on your server")
                            BcShelfCard(title = library.name, subtitle = library.subtitle, thumbnailUrl = null, onClick = { actions.onOpenPlaylist(library) })
                        }
                    }
                    if (smb.configured) {
                        item(key = "smb") {
                            val library = BitChordPlaylistItem(com.sound.to.haptics.bitchord.data.smb.SmbConfig.BROWSE_ID, "SMB", null, "Music on a file share")
                            BcShelfCard(title = library.name, subtitle = library.subtitle, thumbnailUrl = null, onClick = { actions.onOpenPlaylist(library) })
                        }
                    }
                    items(browse.playlists, key = { "pl:" + it.id }) { playlist ->
                        BcShelfCard(title = playlist.name, subtitle = playlist.subtitle, thumbnailUrl = playlist.thumbnailUrl, onClick = { actions.onOpenPlaylist(playlist) })
                    }
                    if (browse.playlists.isEmpty() && browse.status == BrowseStatus.LOADING) items(3) { SkeletonCard() }
                }
            }
        }

        if (recents.isEmpty() && browse.homeShelves.isEmpty() && browse.status != BrowseStatus.LOADING && !browse.homeLoading) {
            item(key = "empty") {
                BcMessageState(
                    icon = BitChordIcons.MusicNote,
                    title = "Nothing here yet",
                    body = browse.error ?: browse.homeError ?: "Search for a song to start your library.",
                    actionLabel = "Try again",
                    onAction = actions.onRetry,
                )
            }
        }
    }
    }
    com.sound.to.haptics.ui.apple.AppleSheet(visible = showMoods, onDismiss = { showMoods = false }) {
        Box(Modifier.fillMaxWidth().height(520.dp)) {
            MoodGridPage(
                gridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState(),
                onClick = { mood, label -> showMoods = false; actions.onMood(mood, label) },
                contentPadding = PaddingValues(bottom = 16.dp),
            )
        }
    }
    if (holiday) com.sound.to.haptics.ui.Snowfall(snowBurst)
}

@Composable
private fun HomeChipRow(
    chips: List<com.sound.to.haptics.bitchord.data.model.HomeChip>,
    selected: com.sound.to.haptics.bitchord.data.model.HomeChip?,
    onSelect: (com.sound.to.haptics.bitchord.data.model.HomeChip?) -> Unit,
) {
    val tap = rememberTap()
    androidx.compose.foundation.lazy.LazyRow(
        modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
        contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(chips) { chip ->
            val on = chip == selected
            val ink = MaterialTheme.colorScheme.onSurface
            val fill by androidx.compose.animation.animateColorAsState(if (on) ink else ink.copy(alpha = 0.1f), label = "chipFill")
            val label by androidx.compose.animation.animateColorAsState(if (on) MaterialTheme.colorScheme.surface else ink, label = "chipLabel")
            Box(
                Modifier
                    .height(34.dp)
                    .clip(CircleShape)
                    .background(fill)
                    .clickable { tap(); onSelect(if (on) null else chip) }
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(chip.title, style = MaterialTheme.typography.labelLarge, color = label, maxLines = 1)
            }
        }
    }
}

@Composable
private fun RecentShelf(
    title: String,
    subtitle: String,
    songs: List<BitChordSongItem>,
    activeVideoId: String?,
    isPlaying: Boolean,
    onPlay: (Int) -> Unit,
    onMenu: ((BitChordSongItem) -> Unit)?,
) {
    Column(Modifier.padding(bottom = 26.dp)) {
        BcSectionHeader(title, subtitle)
        BoxWithConstraints {
            val columnWidth = trackColumnWidth(maxWidth)
            val columns = remember(songs) { songs.withIndex().chunked(4) }
            ShelfRow(contentPadding = PaddingValues(horizontal = PAGE_GUTTER), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(columns.size) { c ->
                    Column(Modifier.width(columnWidth)) {
                        columns[c].forEach { (index, song) ->
                            CompactTrackRow(
                                title = song.title,
                                subtitle = song.artist,
                                thumbnailUrl = song.thumbnailUrl,
                                onClick = { onPlay(index) },
                                onLongPress = onMenu?.let { { it(song) } },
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

@Composable
fun BcHomeTopButtons(accountName: String?, accountAvatar: String?, onLibrary: () -> Unit, onSearch: () -> Unit, onAccount: () -> Unit, modifier: Modifier = Modifier) {
    val logoHeight = with(androidx.compose.ui.platform.LocalDensity.current) { (MaterialTheme.typography.displayLarge.fontSize * 0.9f).toDp() }
    Row(
        modifier
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(end = PAGE_GUTTER, top = 12.dp + ((logoHeight - 40.dp) / 2).coerceAtLeast(0.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BcGlassActionGroup {
            BcGroupIcon(BitChordIcons.Library, "Library", onLibrary)
            BcGroupIcon(BitChordIcons.Search, "Search", onSearch)
            Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                AccountBadge(accountName, accountAvatar, onClick = onAccount)
            }
        }
    }
}

@Composable
private fun AccountBadge(name: String?, avatar: String?, onClick: () -> Unit) {
    val tap = rememberTap()
    val initial = name?.trim()?.firstOrNull()?.uppercaseChar()
    Box(
        Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(Color(0xFFFF6B81), GlassAccentRed)))
            .clickable { tap(); onClick() },
        contentAlignment = Alignment.Center,
    ) {
        if (initial != null) {
            Text(initial.toString(), color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        } else {
            Icon(Icons.Rounded.Person, contentDescription = "Account", tint = Color.White, modifier = Modifier.size(20.dp))
        }
        if (avatar != null) {
            coil.compose.AsyncImage(
                model = avatar,
                contentDescription = name ?: "Account",
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.matchParentSize().clip(CircleShape),
            )
        }
    }
}

@Composable
private fun HomeShelf(shelf: HomeShelfItem, activeVideoId: String?, isPlaying: Boolean, actions: BcHomeActions) {
    val songs = remember(shelf) { shelf.items.mapNotNull { it.asSong() } }
    if (shelf.isList && songs.size == shelf.items.size) {
        RecentShelf(shelf.title, shelf.subtitle, songs, activeVideoId, isPlaying, onPlay = { actions.onPlayFrom(songs, it, shelf.title) }, onMenu = actions.onTrackMenu)
        return
    }
    Column(Modifier.padding(bottom = 26.dp)) {
        BcSectionHeader(shelf.title, shelf.subtitle)
        ShelfRow(contentPadding = PaddingValues(horizontal = PAGE_GUTTER), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            items(shelf.items, key = { it.key }) { tile ->
                val artistTile = tile.videoId == null && tile.browseId?.startsWith("UC") == true
                BcShelfCard(
                    title = tile.title,
                    subtitle = tile.subtitle,
                    thumbnailUrl = tile.thumbnailUrl,
                    circle = artistTile,
                    isCurrent = tile.videoId != null && tile.videoId == activeVideoId,
                    isPlaying = isPlaying,
                    onClick = {
                        val index = songs.indexOfFirst { it.videoId == tile.videoId }
                        if (tile.videoId != null && index >= 0) actions.onPlayFrom(songs, index, shelf.title) else actions.onOpenTile(tile)
                    },
                )
            }
        }
    }
}

@Composable
private fun SpeedDialGrid(shelf: HomeShelfItem, activeVideoId: String?, isPlaying: Boolean, actions: BcHomeActions) {
    val songs = remember(shelf) { shelf.items.mapNotNull { it.asSong() } }
    Column(Modifier.padding(bottom = 26.dp)) {
        BcSectionHeader(shelf.title, shelf.subtitle)
        Column(Modifier.padding(horizontal = PAGE_GUTTER), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            shelf.items.take(9).chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { tile ->
                        val current = tile.videoId != null && tile.videoId == activeVideoId
                        Box(
                            Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .clickable {
                                    val index = songs.indexOfFirst { it.videoId == tile.videoId }
                                    if (tile.videoId != null && index >= 0) actions.onPlayFrom(songs, index, shelf.title) else actions.onOpenTile(tile)
                                },
                        ) {
                            coil.compose.AsyncImage(
                                model = tile.thumbnailUrl,
                                contentDescription = null,
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                modifier = Modifier.matchParentSize(),
                            )
                            Box(
                                Modifier
                                    .matchParentSize()
                                    .background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.72f))),
                            )
                            Text(
                                tile.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (current && isPlaying) GlassAccentRed else Color.White,
                                maxLines = 2,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                modifier = Modifier.align(Alignment.BottomStart).padding(8.dp),
                            )
                        }
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun SkeletonCard() {
    Column(Modifier.width(SHELF_CARD_WIDTH)) {
        SkeletonBlock(Modifier.fillMaxWidth().aspectRatio(1f))
        Spacer(Modifier.height(10.dp))
        SkeletonBlock(Modifier.fillMaxWidth(0.8f).height(14.dp), RoundedCornerShape(4.dp))
        Spacer(Modifier.height(6.dp))
        SkeletonBlock(Modifier.fillMaxWidth(0.5f).height(12.dp), RoundedCornerShape(4.dp))
    }
}

@Composable
private fun SkeletonShelf() {
    Column(Modifier.padding(bottom = 26.dp)) {
        SkeletonBlock(
            Modifier.padding(horizontal = PAGE_GUTTER, vertical = 14.dp).width(160.dp).height(18.dp),
            RoundedCornerShape(4.dp),
        )
        Row(Modifier.padding(horizontal = PAGE_GUTTER), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            repeat(3) { SkeletonCard() }
        }
    }
}

@Composable
fun BcSearchPage(
    browse: BitChordBrowseState,
    activeVideoId: String?,
    isPlaying: Boolean,
    bottomInset: Dp,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onSuggestion: (String) -> Unit,
    onPlay: (List<BitChordSongItem>, Int) -> Unit,
    onOpenBrowse: (com.sound.to.haptics.bitchord.data.model.BrowseItem) -> Unit,
    onRecent: (com.sound.to.haptics.bitchord.RecentSearchItem) -> Unit,
    onClearRecents: () -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    fun dismissKeyboard() { keyboard?.hide(); focusManager.clearFocus() }
    Column(Modifier.fillMaxSize()) {
        Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
        Text(
            "Search",
            style = MaterialTheme.typography.displayLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(start = PAGE_GUTTER, end = PAGE_GUTTER, top = 12.dp, bottom = 10.dp),
        )
        Row(
            Modifier.padding(horizontal = PAGE_GUTTER).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BcPillTextField(
                value = browse.query,
                onValueChange = onQueryChange,
                placeholder = "Artists, songs, lyrics and more",
                onSearch = onSearch,
                focusRequester = focus,
                modifier = Modifier.weight(1f),
            )
            Text(
                "Cancel",
                style = MaterialTheme.typography.bodyLarge,
                color = GlassAccentRed,
                modifier = Modifier
                    .padding(start = 12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onClose)
                    .padding(vertical = 6.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        val results = browse.searchResults
        val topArtist = browse.searchBrowse.firstOrNull { it.type == com.sound.to.haptics.bitchord.data.model.BrowseType.ARTIST }
        val albums = browse.searchBrowse.filter { it.type == com.sound.to.haptics.bitchord.data.model.BrowseType.ALBUM }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomInset + 24.dp),
        ) {
            if (browse.query.isBlank() && browse.recentSearches.isNotEmpty()) {
                item(key = "recentHeader") {
                    Row(Modifier.fillMaxWidth().padding(start = PAGE_GUTTER, end = PAGE_GUTTER, top = 10.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Recently Searched", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.weight(1f))
                        Text("Clear", style = MaterialTheme.typography.bodyLarge, color = GlassAccentRed, modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable(onClick = onClearRecents).padding(6.dp))
                    }
                }
                items(browse.recentSearches, key = { "recent:${it.id}" }) { recent ->
                    if (recent.kind == "artist") {
                        SearchArtistRow(recent.title, "Artist", recent.thumbnailUrl) { onRecent(recent) }
                    } else {
                        BcSongRow(
                            title = recent.title,
                            subtitle = if (recent.kind == "song") "Song · ${recent.subtitle}" else recent.subtitle,
                            thumbnailUrl = recent.thumbnailUrl,
                            isCurrent = recent.id == activeVideoId,
                            isPlaying = isPlaying,
                            onClick = { dismissKeyboard(); onRecent(recent) },
                        )
                    }
                }
            }
            if (topArtist != null) {
                item(key = "topArtist:${topArtist.browseId}") {
                    SearchArtistRow(topArtist.title, topArtist.subtitle.ifBlank { "Artist" }, topArtist.thumbnailUrl, large = true) { onOpenBrowse(topArtist) }
                }
            }
            if (browse.query.isNotBlank() && results.isEmpty() && browse.searchSuggestions.isNotEmpty()) {
                items(browse.searchSuggestions, key = { "sug:$it" }) { suggestion ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onSuggestion(suggestion) }
                            .padding(horizontal = PAGE_GUTTER, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(BitChordIcons.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(14.dp))
                        Text(suggestion, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            if (results.isNotEmpty()) {
                item(key = "resultsHeader") { BcSectionHeader("Songs") }
                itemsIndexed(results, key = { i, s -> "res:$i:${s.videoId}" }) { index, song ->
                    BcSongRow(
                        title = song.title,
                        subtitle = song.artist,
                        thumbnailUrl = song.thumbnailUrl,
                        duration = song.durationLabel(),
                        isCurrent = song.videoId == activeVideoId,
                        isPlaying = isPlaying,
                        onClick = { dismissKeyboard(); onPlay(results, index) },
                    )
                }
            }
            if (albums.isNotEmpty()) {
                item(key = "albumsHeader") { BcSectionHeader("Albums") }
                item(key = "albums") {
                    LazyRow(contentPadding = PaddingValues(horizontal = PAGE_GUTTER), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(albums, key = { "album:${it.browseId}" }) { album ->
                            BcShelfCard(title = album.title, subtitle = album.subtitle, thumbnailUrl = album.thumbnailUrl, onClick = { dismissKeyboard(); onOpenBrowse(album) })
                        }
                    }
                }
            }
            if (browse.status == BrowseStatus.LOADING && results.isEmpty()) {
                item(key = "loading") {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        com.sound.to.haptics.ui.apple.AppleSpinner(color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
                    }
                }
            } else if (browse.query.isNotBlank() && results.isEmpty() && browse.searchBrowse.isEmpty() && browse.searchSuggestions.isEmpty()) {
                item(key = "none") {
                    BcMessageState(
                        icon = BitChordIcons.Search,
                        title = "No results",
                        body = browse.error ?: "Check the spelling, or try a new search.",
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchArtistRow(name: String, subtitle: String, thumbnailUrl: String?, large: Boolean = false, onClick: () -> Unit) {
    val size = if (large) 84.dp else 52.dp
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = PAGE_GUTTER, vertical = if (large) 12.dp else 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BcArtwork(url = thumbnailUrl, shape = CircleShape, modifier = Modifier.size(size))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(name, style = if (large) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(com.sound.to.haptics.ui.icons.SfIcons.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
    }
}

enum class CollectionSort { DEFAULT, DATE_ADDED_DESC, DATE_ADDED_ASC, TITLE_ASC, TITLE_DESC }

internal fun List<BitChordSongItem>.sortedFor(sort: CollectionSort): List<BitChordSongItem> = when (sort) {
    CollectionSort.DEFAULT, CollectionSort.DATE_ADDED_ASC -> this
    CollectionSort.DATE_ADDED_DESC -> asReversed()
    CollectionSort.TITLE_ASC -> sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
    CollectionSort.TITLE_DESC -> sortedWith(compareByDescending(String.CASE_INSENSITIVE_ORDER) { it.title })
}

internal fun List<BitChordSongItem>.matching(query: String): List<BitChordSongItem> {
    val q = query.trim()
    if (q.isEmpty()) return this
    return filter { it.title.contains(q, ignoreCase = true) || it.artist.contains(q, ignoreCase = true) }
}

internal fun playtimeLabel(totalMs: Long): String? {
    val minutes = totalMs / 60_000L
    if (minutes <= 0L) return null
    return if (minutes >= 60) "${minutes / 60}h ${minutes % 60}m" else "$minutes min"
}

class BcCollectionActions(
    val onBack: () -> Unit,
    val onPlay: (List<BitChordSongItem>, Int) -> Unit,
    val onSongMenu: (BitChordSongItem) -> Unit = {},
    val onPlayNext: (List<BitChordSongItem>) -> Unit = {},
    val onAddToQueue: (List<BitChordSongItem>) -> Unit = {},
    val onTogglePin: () -> Unit = {},
    val savedCount: (List<BitChordSongItem>) -> Int = { 0 },
    val onDeleteDownloads: (List<BitChordSongItem>) -> Unit = {},
    val onDownloadAll: (List<BitChordSongItem>) -> Unit = {},
    val downloading: Boolean = false,
    val onCancelDownload: () -> Unit = {},
    val formatLabel: (String) -> String? = { null },
)

@Composable
fun BcCollectionPage(
    collection: BitChordPlaylistItem,
    tracks: List<BitChordSongItem>,
    loading: Boolean,
    activeVideoId: String?,
    isPlaying: Boolean,
    bottomInset: Dp,
    onBack: () -> Unit,
    onPlay: (List<BitChordSongItem>, Int) -> Unit,
    pinned: Boolean = false,
    actions: BcCollectionActions = BcCollectionActions(onBack, onPlay),
) {
    var searching by rememberSaveable(collection.id) { mutableStateOf(false) }
    var query by rememberSaveable(collection.id) { mutableStateOf("") }
    var sort by rememberSaveable(collection.id) { mutableStateOf(CollectionSort.DEFAULT) }
    var sortOpen by remember { mutableStateOf(false) }
    var moreOpen by remember { mutableStateOf(false) }
    var sortAnchor by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    var moreAnchor by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    BackHandler {
        if (searching) {
            searching = false
            query = ""
        } else {
            actions.onBack()
        }
    }
    val ordered = remember(tracks, sort) { tracks.sortedFor(sort) }
    val listBackdrop = com.sound.to.haptics.ui.liquid.backdrop.backdrops.rememberLayerBackdrop()
    val pageBackdrop = com.sound.to.haptics.ui.liquid.backdrop.backdrops.rememberLayerBackdrop()
    val shown = remember(ordered, query) { ordered.matching(query) }
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val headerAlpha by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) 1f
            else (listState.firstVisibleItemScrollOffset / with(density) { 280.dp.toPx() }).coerceIn(0f, 1f)
        }
    }
    val liked = collection.id == "liked"
    val kind = if (collection.id.startsWith("MPRE") || collection.id.startsWith("OLAK")) "Album" else "Playlist"
    val meta = listOfNotNull(
        kind,
        tracks.size.takeIf { it > 0 }?.let { "$it Track" + if (it == 1) "" else "s" },
        playtimeLabel(tracks.sumOf { it.durationMs }),
    ).joinToString(" · ")
    val artEdge by androidx.compose.animation.animateColorAsState(
        rememberArtworkEdgeColor(if (liked) null else collection.thumbnailUrl),
        androidx.compose.animation.core.tween(600),
        label = "collectionTint",
    )
    val darkPage = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val pageTop = androidx.compose.ui.graphics.lerp(artEdge, if (darkPage) Color.Black else Color.White, if (darkPage) 0.3f else 0.6f)
    val pageBottom = androidx.compose.ui.graphics.lerp(artEdge, if (darkPage) Color.Black else Color.White, if (darkPage) 0.78f else 0.88f)
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().layerBackdrop(listBackdrop)) {
        Box(Modifier.fillMaxSize().layerBackdrop(pageBackdrop).background(Brush.verticalGradient(listOf(pageTop, pageBottom)))) {
            com.sound.to.haptics.ui.SnowBackground()
        }
        androidx.compose.runtime.CompositionLocalProvider(com.sound.to.haptics.ui.theme.LocalGlassRenderer provides remember(pageBackdrop) { com.sound.to.haptics.ui.liquid.LiquidGlassRenderer(pageBackdrop) }) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomInset + 24.dp),
        ) {
            item(key = "hero") {
                val fullBleed = com.sound.to.haptics.settings.AppSettings.state.collectAsState().value.fullBleedDetailArtwork
                Column(
                    Modifier.fillMaxWidth().then(if (fullBleed) Modifier else Modifier.windowInsetsPadding(WindowInsets.statusBars).padding(top = 60.dp)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val shape = RoundedCornerShape(10.dp)
                    if (fullBleed) {
                        val page = pageTop
                        Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
                            if (liked) {
                                Box(Modifier.matchParentSize()) { LikedMusicArt() }
                            } else {
                                BcArtwork(collection.thumbnailUrl, px = 1080, shape = androidx.compose.ui.graphics.RectangleShape, border = false, modifier = Modifier.matchParentSize())
                            }
                            Box(
                                Modifier.matchParentSize().background(
                                    androidx.compose.ui.graphics.Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.25f), 0.2f to Color.Transparent, 0.62f to Color.Transparent, 1f to page),
                                ),
                            )
                        }
                    } else Box(
                        Modifier
                            .fillMaxWidth(0.76f)
                            .widthIn(max = 340.dp)
                            .aspectRatio(1f)
                            .ambientGlow(alpha = 0.18f, radiusFraction = 0.8f)
                            .shadow(18.dp, shape),
                    ) {
                        if (liked) {
                            Box(Modifier.matchParentSize().clip(shape)) { LikedMusicArt() }
                        } else {
                            BcArtwork(collection.thumbnailUrl, px = 720, shape = shape, modifier = Modifier.matchParentSize())
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    Text(
                        collection.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = PAGE_GUTTER + 8.dp),
                    )
                    if (collection.subtitle.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            collection.subtitle,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Normal, fontSize = 19.sp),
                            color = GlassAccentRed,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = PAGE_GUTTER + 8.dp),
                        )
                    }
                    if (meta.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            meta,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = PAGE_GUTTER + 8.dp),
                        )
                    }
                    if (tracks.isNotEmpty()) {
                        Spacer(Modifier.height(18.dp))
                        Row(
                            Modifier.widthIn(max = 420.dp).fillMaxWidth().padding(horizontal = PAGE_GUTTER + 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            BcActionPill(
                                icon = BitChordIcons.Play,
                                label = "Play",
                                onClick = { actions.onPlay(ordered, 0) },
                                modifier = Modifier.weight(1f),
                            )
                            BcActionPill(
                                icon = BitChordIcons.Shuffle,
                                label = "Shuffle",
                                filled = false,
                                onClick = { actions.onPlay(tracks.shuffled(), 0) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    AnimatedVisibility(
                        visible = searching,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically(),
                    ) {
                        CollectionSearchField(query, { query = it }, onClose = { searching = false; query = "" })
                    }
                }
            }
            if (loading && tracks.isEmpty()) {
                items(6, key = { "sk:$it" }) {
                    Row(Modifier.padding(horizontal = PAGE_GUTTER, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        SkeletonBlock(Modifier.size(52.dp), ROW_ART_CORNER)
                        Spacer(Modifier.width(14.dp))
                        Column {
                            SkeletonBlock(Modifier.width(180.dp).height(14.dp), RoundedCornerShape(4.dp))
                            Spacer(Modifier.height(6.dp))
                            SkeletonBlock(Modifier.width(110.dp).height(12.dp), RoundedCornerShape(4.dp))
                        }
                    }
                }
            } else if (tracks.isEmpty()) {
                item(key = "empty") {
                    BcMessageState(BitChordIcons.MusicNote, "No songs", "This collection is empty.")
                }
            } else if (shown.isEmpty()) {
                item(key = "nomatch") {
                    Text(
                        "No songs match “${query.trim()}”",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(top = 32.dp),
                    )
                }
            }
            itemsIndexed(shown, key = { i, s -> "t:$i:${s.videoId}" }) { index, song ->
                val format = remember(song.videoId) { actions.formatLabel(song.videoId) }
                BcSongRow(
                    title = song.title,
                    subtitle = listOfNotNull(song.artist.takeIf { it.isNotBlank() }, format).joinToString(" · "),
                    thumbnailUrl = song.thumbnailUrl,
                    duration = song.durationLabel(),
                    isCurrent = song.videoId == activeVideoId,
                    isPlaying = isPlaying,
                    onClick = { actions.onPlay(shown, index) },
                    onLongClick = { actions.onSongMenu(song) },
                    trailing = {
                        val tap = rememberTap()
                        Box(
                            Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .clickable { tap(); actions.onSongMenu(song) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "More", tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(22.dp))
                        }
                    },
                )
            }
        }
        }
        }

        val topBlur = rememberTopBlurEnabled()
        if (topBlur) BcTopFadeBlur(backdrop = listBackdrop, alpha = { 1f })
        Box(
            Modifier
                .fillMaxWidth()
                .graphicsLayer { alpha = headerAlpha }
                .background(pageTop.copy(alpha = if (topBlur) 0f else 0.86f))
                .windowInsetsPadding(WindowInsets.statusBars)
                .height(56.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                collection.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 66.dp, end = 180.dp),
            )
        }
        androidx.compose.runtime.CompositionLocalProvider(
            com.sound.to.haptics.ui.theme.LocalGlassRenderer provides remember(listBackdrop) { com.sound.to.haptics.ui.liquid.LiquidGlassRenderer(listBackdrop) },
        ) {
        Row(
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BcCircleButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                onClick = {
                    if (searching) {
                        searching = false
                        query = ""
                    } else {
                        actions.onBack()
                    }
                },
                size = 44.dp,
                iconSize = 20.dp,
            )
            Spacer(Modifier.weight(1f))
            if (tracks.isNotEmpty()) {
                BcGlassActionGroup {
                    BcGroupIcon(
                        if (searching) Icons.Rounded.Close else BitChordIcons.Search,
                        if (searching) "Close search" else "Search this list",
                        {
                            if (searching) query = ""
                            searching = !searching
                        },
                    )
                    BcGroupIcon(Icons.AutoMirrored.Rounded.Sort, "Sort songs", { sortOpen = true }, Modifier.anchorFor { sortAnchor = it })
                    BcGroupIcon(Icons.Rounded.MoreHoriz, "More", { moreOpen = true }, Modifier.anchorFor { moreAnchor = it })
                }
            }
        }
        }
    }

    MenuPopover(open = sortOpen, anchor = sortAnchor, onDismiss = { sortOpen = false }) {
        val dateActive = sort == CollectionSort.DATE_ADDED_DESC || sort == CollectionSort.DATE_ADDED_ASC
        val arrow by androidx.compose.animation.core.animateFloatAsState(
            if (sort == CollectionSort.DATE_ADDED_ASC) 180f else 0f,
            androidx.compose.animation.core.tween(200),
            label = "dateAddedArrow",
        )
        MenuRow(
            "Date added",
            null,
            onClick = { sort = if (sort == CollectionSort.DATE_ADDED_DESC) CollectionSort.DATE_ADDED_ASC else CollectionSort.DATE_ADDED_DESC },
            trailing = if (dateActive) {
                { Icon(Icons.Rounded.ArrowUpward, contentDescription = null, tint = GlassAccentRed, modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = arrow }) }
            } else {
                null
            },
        )
        listOf(
            CollectionSort.DEFAULT to "Default order",
            CollectionSort.TITLE_ASC to "Alphabetical (A to Z)",
            CollectionSort.TITLE_DESC to "Alphabetical (Z to A)",
        ).forEach { (option, label) ->
            MenuRow(
                label,
                null,
                onClick = {
                    sort = option
                    sortOpen = false
                },
                trailing = if (sort == option) {
                    { Icon(BitChordIcons.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(20.dp)) }
                } else {
                    null
                },
            )
        }
    }

    MenuPopover(open = moreOpen, anchor = moreAnchor, onDismiss = { moreOpen = false }) {
        MenuRow("Play next", Icons.AutoMirrored.Rounded.PlaylistPlay, onClick = { moreOpen = false; actions.onPlayNext(ordered) })
        MenuRow("Add to queue", Icons.AutoMirrored.Rounded.QueueMusic, onClick = { moreOpen = false; actions.onAddToQueue(ordered) })
        MenuRow(if (pinned) "Unpin" else "Pin", BitChordIcons.Pin, onClick = { moreOpen = false; actions.onTogglePin() })
        val saved = remember(moreOpen, tracks) { actions.savedCount(tracks) }
        if (actions.downloading) {
            MenuRow("Cancel Download", androidx.compose.material.icons.Icons.Rounded.Close, onClick = { moreOpen = false; actions.onCancelDownload() })
        } else if (saved < tracks.size) {
            MenuRow("Download", com.sound.to.haptics.ui.icons.SfIcons.Download, onClick = { moreOpen = false; actions.onDownloadAll(tracks) })
        }
        if (saved > 0) {
            MenuRow("Delete download", Icons.Rounded.DeleteOutline, onClick = { moreOpen = false; actions.onDeleteDownloads(tracks) })
        }
    }
}

@Composable
private fun CollectionSearchField(query: String, onQueryChange: (String) -> Unit, onClose: () -> Unit) {
    val focus = remember { androidx.compose.ui.focus.FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = PAGE_GUTTER + 8.dp)
            .padding(bottom = 10.dp)
            .height(46.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.6f))
            .border(0.5.dp, Color.White.copy(alpha = 0.10f), shape)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(BitChordIcons.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text("Search this list", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            androidx.compose.foundation.text.BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onBackground),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(GlassAccentRed),
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
            )
        }
        Box(
            Modifier.size(30.dp).clip(CircleShape).clickable { if (query.isEmpty()) onClose() else onQueryChange("") },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Close, contentDescription = if (query.isEmpty()) "Close search" else "Clear search", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(17.dp))
        }
    }
}

@Composable
fun BcWelcomePage(error: String?, onConnect: () -> Unit, bottomInset: Dp) {
    Box(
        Modifier
            .fillMaxSize()
            .padding(bottom = bottomInset),
    ) {
        Column(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars).padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(Modifier.size(200.dp).ambientGlow(alpha = 0.42f, radiusFraction = 0.55f), contentAlignment = Alignment.Center) {
                BcWordmark(height = 72.dp)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Your music, felt.",
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "Sign in with your YouTube Music account. Every track you play is turned into a haptic track you can feel.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(32.dp))
            val tap = rememberTap()
            val interaction = remember { MutableInteractionSource() }
            Row(
                Modifier
                    .fillMaxWidth()
                    .widthIn(max = 380.dp)
                    .height(54.dp)
                    .pressScale(interaction, 0.96f)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .clickable(interactionSource = interaction, indication = null) { tap(); onConnect() },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    "Continue with Google",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
            if (error != null) {
                Spacer(Modifier.height(16.dp))
                GlassPill(text = error, icon = Icons.Rounded.ErrorOutline, iconTint = GlassAccentRed)
            }
            Spacer(Modifier.height(18.dp))
            Text(
                "BitChord is open source (GPL-3.0). Your session stays on this device.",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun BcSignInPage(
    onClose: () -> Unit,
    onCaptured: (com.sound.to.haptics.bitchord.auth.CapturedSession) -> Unit,
) {
    BackHandler(onBack = onClose)
    var pageReady by remember { mutableStateOf(false) }
    var captureRequest by remember { mutableIntStateOf(0) }
    var attemptError by remember { mutableStateOf<String?>(null) }
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars).windowInsetsPadding(WindowInsets.navigationBars)) {
            Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                BcCircleButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Close sign in",
                    onClick = onClose,
                    size = 36.dp,
                    iconSize = 20.dp,
                    modifier = Modifier.align(Alignment.CenterStart),
                )
                BcWordmark(height = 22.dp, modifier = Modifier.align(Alignment.Center))
                Text(
                    "Done",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (pageReady) GlassAccentRed else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(enabled = pageReady) {
                            attemptError = null
                            captureRequest += 1
                        }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                )
            }
            Text(
                "Sign in to YouTube Music, then tap Done.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 4.dp),
            )
            Spacer(Modifier.height(8.dp))
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 12.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .thumbnailBorder(RoundedCornerShape(24.dp)),
            ) {
                YtMusicLoginScreen(
                    mode = WebSessionMode.SIGN_IN,
                    onCaptured = onCaptured,
                    captureRequest = captureRequest,
                    onCaptureUnavailable = { attemptError = "Not signed in yet. Finish signing in first." },
                    onPageReady = { ready -> pageReady = ready },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        attemptError?.let { message ->
            GlassPill(
                text = message,
                icon = Icons.Rounded.ErrorOutline,
                iconTint = GlassAccentRed,
                modifier = Modifier.align(Alignment.BottomCenter).padding(32.dp),
            )
        }
    }
}

internal fun HomeTileItem.isVideoTile(): Boolean {
    if (videoId == null) return false
    val first = subtitle.substringBefore(" • ").substringBefore(" · ").trim()
    return first.equals("Video", ignoreCase = true) || first.equals("Episode", ignoreCase = true) || subtitle.contains(" views", ignoreCase = true)
}
