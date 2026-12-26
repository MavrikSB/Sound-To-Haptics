package com.sound.to.haptics.ui.bitchord

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sound.to.haptics.bitchord.BitChordPlaylistItem
import com.sound.to.haptics.bitchord.data.YtMusicRepository
import com.sound.to.haptics.bitchord.data.model.HomeShelf
import com.sound.to.haptics.bitchord.data.model.PlaylistPrivacy
import com.sound.to.haptics.bitchord.data.model.ShelfItem
import com.sound.to.haptics.bitchord.data.remote.MusicServers
import com.sound.to.haptics.bitchord.data.smb.SmbConfig
import com.sound.to.haptics.bitchord.data.webdav.WebDavConfig
import com.sound.to.haptics.settings.AppSettings
import com.sound.to.haptics.settings.LibrarySort
import com.sound.to.haptics.ui.apple.AlertAction
import com.sound.to.haptics.ui.apple.AlertHeader
import com.sound.to.haptics.ui.apple.AlertRule
import com.sound.to.haptics.ui.apple.AlertShell

private const val PLAYLISTS = YtMusicRepository.PLAYLISTS_SHELF
private const val ROW_MAX_ITEMS = 5
private val ROW_ART = 64.dp
private val GRID_ROW_GAP = 20.dp
private val LINK_ICON_SIZE = 24.dp
private val LINK_ICON_GAP = 16.dp

class BcLibraryActions(
    val onBack: () -> Unit,
    val onOpen: (ShelfItem) -> Unit,
    val onShowAll: (String) -> Unit,
    val onOpenServer: (BitChordPlaylistItem) -> Unit,
    val onTogglePin: (String) -> Unit,
    val onCreate: (String, PlaylistPrivacy) -> Unit,
    val onRetry: () -> Unit,
)

private fun ShelfItem.pinId(): String? = browseId?.removePrefix("VL")

internal fun ShelfItem.matchesLibraryQuery(query: String): Boolean {
    val words = query.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    val haystack = "$title $subtitle"
    return words.all { haystack.contains(it, ignoreCase = true) }
}

internal fun List<ShelfItem>.arrangedForLibrary(pinned: Set<String>, sort: LibrarySort): List<ShelfItem> = when (sort) {
    LibrarySort.DEFAULT -> sortedByDescending { it.pinId() in pinned }
    LibrarySort.TITLE_ASC -> sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
    LibrarySort.TITLE_DESC -> sortedWith(compareByDescending(String.CASE_INSENSITIVE_ORDER) { it.title })
}

internal fun libraryKeys(items: List<ShelfItem>): List<String> {
    val seen = HashMap<String, Int>()
    return items.map { item ->
        val base = "item:" + (item.browseId ?: item.videoId ?: item.title)
        val count = (seen[base] ?: 0) + 1
        seen[base] = count
        if (count == 1) base else "$base#$count"
    }
}

private fun circleShelf(title: String) = title == "Artists" || title == "Subscriptions"

@Composable
fun BcLibraryPage(
    shelves: List<HomeShelf>,
    loading: Boolean,
    error: String?,
    pinned: Set<String>,
    bottomInset: Dp,
    actions: BcLibraryActions,
    topFade: MutableFloatState,
) {
    BackHandler(onBack = actions.onBack)
    var creating by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val fadeSpan = with(LocalDensity.current) { 60.dp.toPx() }
    LaunchedEffect(listState) {
        snapshotFlow { if (listState.firstVisibleItemIndex > 0) 1f else (listState.firstVisibleItemScrollOffset / fadeSpan).coerceIn(0f, 1f) }
            .collect { topFade.floatValue = it }
    }
    val webDav by MusicServers.webDav.collectAsState()
    val smb by MusicServers.smb.collectAsState()
    val links = buildList {
        if (webDav.configured) add(BitChordPlaylistItem(WebDavConfig.BROWSE_ID, "WebDAV", null, "Music on your server"))
        if (smb.configured) add(BitChordPlaylistItem(SmbConfig.BROWSE_ID, "SMB", null, "Music on a file share"))
    }
    val shown = remember(shelves) {
        if (shelves.any { it.title == PLAYLISTS }) shelves else listOf(HomeShelf(PLAYLISTS, emptyList())) + shelves
    }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding(), bottom = bottomInset + 24.dp),
    ) {
        item(key = "title") {
            Column(Modifier.padding(horizontal = PAGE_GUTTER)) {
                LibraryBack(actions.onBack)
                Text(
                    "Library",
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }
        }
        item(key = "chips") { LibraryFilterChips(shelves, actions.onShowAll) }
        if (links.isNotEmpty()) item(key = "links") { LibraryLinkList(links, actions.onOpenServer) }
        if (loading && shelves.isEmpty()) {
            items(2) { LibrarySkeleton() }
        } else {
            items(shown, key = { "shelf:" + it.title }) { shelf ->
                LibraryShelf(
                    shelf = if (shelf.title == PLAYLISTS) shelf.copy(items = shelf.items.sortedByDescending { it.pinId() in pinned }) else shelf,
                    actions = actions,
                    onNewPlaylist = if (shelf.title == PLAYLISTS) ({ creating = true }) else null,
                )
            }
            if (shelves.isEmpty() && error != null) {
                item(key = "error") {
                    BcMessageState(icon = BitChordIcons.MusicNote, title = "Couldn't load your library", body = error, actionLabel = "Try again", onAction = actions.onRetry)
                }
            }
        }
    }
    if (creating) NewPlaylistDialog(actions.onCreate) { creating = false }
}

@Composable
fun BcLibraryShelfPage(
    shelf: HomeShelf,
    pinned: Set<String>,
    bottomInset: Dp,
    actions: BcLibraryActions,
    topFade: MutableFloatState,
) {
    BackHandler(onBack = actions.onBack)
    var query by rememberSaveable(shelf.title) { mutableStateOf("") }
    val searchable = shelf.title == PLAYLISTS || shelf.title == "Albums"
    var gridView by rememberSaveable { mutableStateOf(false) }
    var creating by remember { mutableStateOf(false) }
    val asGrid = gridView || !searchable
    val sort = AppSettings.state.collectAsState().value.librarySort
    val filtered = remember(shelf, query, pinned, sort) {
        shelf.items.arrangedForLibrary(if (shelf.title == PLAYLISTS) pinned else emptySet(), sort).filter { it.matchesLibraryQuery(query) }
    }
    val keys = remember(filtered) { libraryKeys(filtered) }
    val gridState = rememberLazyGridState()
    val fadeSpan = with(LocalDensity.current) { 60.dp.toPx() }
    LaunchedEffect(gridState) {
        snapshotFlow { if (gridState.firstVisibleItemIndex > 0) 1f else (gridState.firstVisibleItemScrollOffset / fadeSpan).coerceIn(0f, 1f) }
            .collect { topFade.floatValue = it }
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val columns = if (asGrid) libraryGrid(maxWidth - PAGE_GUTTER * 2).columns else 1
        val side = if (asGrid) 0.dp else PAGE_GUTTER
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            state = gridState,
            contentPadding = PaddingValues(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding(), bottom = bottomInset + 24.dp),
            horizontalArrangement = Arrangement.spacedBy(if (asGrid) LIBRARY_GRID_SPACING else 0.dp),
            modifier = Modifier.padding(horizontal = if (asGrid) PAGE_GUTTER else 0.dp),
        ) {
            val full: LazyGridItemSpanScope.() -> GridItemSpan = { GridItemSpan(maxLineSpan) }
            item(key = "title", span = full) {
                Column(Modifier.padding(horizontal = side)) {
                    LibraryBack(actions.onBack)
                    Text(
                        shelf.title,
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                }
            }
            if (searchable) {
                item(key = "search", span = full) {
                    LibrarySearchField(query, { query = it }, "Search in ${shelf.title}", Modifier.padding(horizontal = side, vertical = 8.dp))
                }
                item(key = "controls", span = full) {
                    LibrarySortViewRow(sort, filtered.size, gridView, { gridView = !gridView }, Modifier.padding(horizontal = side))
                }
            }
            if (shelf.title == PLAYLISTS && query.isBlank()) {
                item(key = "leading", span = if (asGrid) null else full) {
                    if (asGrid) {
                        Box(Modifier.padding(top = GRID_ROW_GAP)) { NewPlaylistCard({ creating = true }, Modifier.fillMaxWidth()) }
                    } else {
                        NewPlaylistRow { creating = true }
                    }
                }
            }
            if (filtered.isEmpty() && query.isNotBlank()) item(key = "empty", span = full) { LibraryNoMatches(query) }
            items(filtered.size, key = { keys[it] }) { index ->
                val item = filtered[index]
                if (asGrid) {
                    BcShelfCard(
                        title = item.title,
                        subtitle = item.subtitle,
                        thumbnailUrl = item.thumbnailUrl,
                        onClick = { actions.onOpen(item) },
                        modifier = Modifier.padding(top = GRID_ROW_GAP).fillMaxWidth(),
                        circle = circleShelf(shelf.title),
                    )
                } else {
                    LibraryRow(
                        item = item,
                        kind = if (shelf.title == "Albums") "Album" else "Playlist",
                        pinned = item.pinId() in pinned,
                        onClick = { actions.onOpen(item) },
                        onLongPress = if (shelf.title == PLAYLISTS) item.pinId()?.let { { actions.onTogglePin(it) } } else null,
                    )
                }
            }
        }
    }
    if (creating) NewPlaylistDialog(actions.onCreate) { creating = false }
}

@Composable
private fun LibraryBack(onBack: () -> Unit) {
    BcCircleButton(
        icon = Icons.AutoMirrored.Rounded.ArrowBack,
        contentDescription = "Back",
        onClick = onBack,
        size = 44.dp,
        iconSize = 20.dp,
        modifier = Modifier.padding(top = 12.dp),
    )
}

@Composable
private fun LibraryShelf(shelf: HomeShelf, actions: BcLibraryActions, onNewPlaylist: (() -> Unit)?) {
    val extra = if (onNewPlaylist != null) 1 else 0
    val visible = shelf.items.take(ROW_MAX_ITEMS - extra)
    val keys = remember(visible) { libraryKeys(visible) }
    Column(Modifier.padding(bottom = 26.dp)) {
        BcSectionHeader(shelf.title, shelf.subtitle, onShowAll = { actions.onShowAll(shelf.title) }.takeIf { shelf.items.size + extra > ROW_MAX_ITEMS })
        ShelfRow(contentPadding = PaddingValues(horizontal = PAGE_GUTTER), horizontalArrangement = Arrangement.spacedBy(LIBRARY_GRID_SPACING)) {
            items(visible.size, key = { keys[it] }) { index ->
                val item = visible[index]
                BcShelfCard(
                    title = item.title,
                    subtitle = item.subtitle,
                    thumbnailUrl = item.thumbnailUrl,
                    onClick = { actions.onOpen(item) },
                    circle = circleShelf(shelf.title),
                )
            }
            if (onNewPlaylist != null) item(key = "new") { NewPlaylistCard(onNewPlaylist) }
        }
    }
}

@Composable
private fun NewPlaylistCard(onClick: () -> Unit, modifier: Modifier = Modifier) {
    BcShelfCard(
        title = "New playlist",
        subtitle = "Saved to YouTube Music",
        thumbnailUrl = null,
        onClick = onClick,
        modifier = modifier,
        art = {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
                Icon(BitChordIcons.Plus, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp))
            }
        },
    )
}

@Composable
private fun LibraryLinkList(links: List<BitChordPlaylistItem>, onClick: (BitChordPlaylistItem) -> Unit) {
    Column(Modifier.padding(top = 4.dp, bottom = 22.dp)) {
        links.forEachIndexed { index, link ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp).clickable { onClick(link) }.padding(horizontal = PAGE_GUTTER),
            ) {
                Icon(BitChordIcons.Library, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(LINK_ICON_SIZE))
                Spacer(Modifier.width(LINK_ICON_GAP))
                Text(
                    link.name,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    BitChordIcons.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(20.dp),
                )
            }
            if (index < links.lastIndex) {
                HorizontalDivider(
                    modifier = Modifier.padding(start = PAGE_GUTTER + LINK_ICON_SIZE + LINK_ICON_GAP),
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outline,
                )
            }
        }
    }
}

@Composable
private fun LibraryFilterChips(shelves: List<HomeShelf>, onOpen: (String) -> Unit) {
    val chips = listOf(PLAYLISTS, "Albums", "Artists").filter { name -> name == PLAYLISTS || shelves.any { it.title == name } }
    LazyRow(
        contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
    ) {
        items(chips) { name ->
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .height(34.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { onOpen(name) }
                    .padding(horizontal = 16.dp),
            ) {
                Text(name, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
private fun LibrarySearchField(query: String, onQueryChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier) {
    val focus = LocalFocusManager.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 12.dp),
    ) {
        Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) {
                Text(
                    placeholder,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (query.isNotEmpty()) {
            IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun LibrarySortViewRow(sort: LibrarySort, count: Int, gridView: Boolean, onToggleView: () -> Unit, modifier: Modifier = Modifier) {
    var menuOpen by remember { mutableStateOf(false) }
    val ink = MaterialTheme.colorScheme.onSurface
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.fillMaxWidth().heightIn(min = 44.dp)) {
        Box {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable { menuOpen = true }.padding(vertical = 6.dp, horizontal = 2.dp),
            ) {
                Icon(Icons.Rounded.SwapVert, contentDescription = "Sort", tint = ink, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(sort.label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = ink)
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                LibrarySort.entries.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option.label, color = if (option == sort) MaterialTheme.colorScheme.primary else ink) },
                        onClick = {
                            AppSettings.setLibrarySort(option)
                            menuOpen = false
                        },
                    )
                }
            }
        }
        Spacer(Modifier.width(10.dp))
        Text(
            if (count == 1) "1 item" else "$count items",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable(role = Role.Button, onClick = onToggleView).padding(vertical = 6.dp, horizontal = 2.dp),
        ) {
            val icon: ImageVector = if (gridView) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView
            Icon(icon, contentDescription = if (gridView) "List view" else "Grid view", tint = ink, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun LibraryRow(item: ShelfItem, kind: String, pinned: Boolean, onClick: () -> Unit, onLongPress: (() -> Unit)?) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .longPressMenuClickable(onClick = onClick, onLongClick = onLongPress)
            .padding(horizontal = PAGE_GUTTER, vertical = 6.dp),
    ) {
        BcArtwork(item.thumbnailUrl, px = 226, shape = RoundedCornerShape(4.dp), modifier = Modifier.size(ROW_ART))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                item.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (pinned) {
                    Icon(Icons.Rounded.PushPin, contentDescription = "Pinned", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    when {
                        item.subtitle.isBlank() -> kind
                        item.subtitle.startsWith(kind, ignoreCase = true) -> item.subtitle
                        else -> "$kind • ${item.subtitle}"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun NewPlaylistRow(onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = PAGE_GUTTER, vertical = 6.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(ROW_ART).clip(RoundedCornerShape(4.dp)).background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(30.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("New playlist", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onBackground)
            Text("Saved to YouTube Music", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
private fun LibraryNoMatches(query: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 48.dp),
    ) {
        Text(
            "No results for “${query.trim()}”",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "Try searching again using a different spelling or keyword.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun LibrarySkeleton() {
    Column(Modifier.padding(bottom = 26.dp)) {
        SectionHeaderSkeleton()
        Row(Modifier.padding(horizontal = PAGE_GUTTER), horizontalArrangement = Arrangement.spacedBy(LIBRARY_GRID_SPACING)) {
            repeat(3) { ShimmerBox(Modifier.width(SHELF_CARD_WIDTH).aspectRatio(1f)) }
        }
    }
}

@Composable
private fun NewPlaylistDialog(onCreate: (String, PlaylistPrivacy) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var privacy by remember { mutableStateOf(PlaylistPrivacy.PRIVATE) }
    AlertShell(onDismiss) { close ->
        AlertHeader("New playlist", "Saved to YouTube Music")
        BcPillTextField(name, { name = it }, "Playlist name", Modifier.padding(horizontal = 16.dp), leading = BitChordIcons.Plus)
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        ) {
            PlaylistPrivacy.entries.forEach { option ->
                val on = option == privacy
                val ink = MaterialTheme.colorScheme.onSurface
                Text(
                    option.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (on) MaterialTheme.colorScheme.surface else ink,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (on) ink else ink.copy(alpha = 0.1f))
                        .clickable(role = Role.RadioButton) { privacy = option }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                )
            }
        }
        AlertRule()
        AlertAction("Create", emphasised = true, enabled = name.isNotBlank(), onClick = { close { onDismiss(); onCreate(name.trim(), privacy) } })
        AlertRule()
        AlertAction("Cancel", emphasised = false, onClick = { close(onDismiss) })
    }
}
