package com.sound.to.haptics.ui

import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.sound.to.haptics.settings.AppSettings
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sound.to.haptics.bitchord.BitChordSongItem
import com.sound.to.haptics.bitchord.BitChordViewModel
import com.sound.to.haptics.bitchord.data.lyrics.LyricsRepository
import com.sound.to.haptics.bitchord.data.model.LikeStatus
import com.sound.to.haptics.settings.PlaybackActivity
import com.sound.to.haptics.ui.bitchord.BcCollectionPage
import com.sound.to.haptics.ui.bitchord.BcConverting
import com.sound.to.haptics.ui.bitchord.BcHomeActions
import com.sound.to.haptics.ui.bitchord.BcHomePage
import com.sound.to.haptics.ui.bitchord.BcMiniPlayer
import com.sound.to.haptics.ui.bitchord.BcNowPlaying
import com.sound.to.haptics.ui.bitchord.BcPlayerActions
import com.sound.to.haptics.ui.bitchord.BcSearchPage
import com.sound.to.haptics.ui.bitchord.BcSignInPage
import com.sound.to.haptics.ui.bitchord.BcWelcomePage
import com.sound.to.haptics.ui.components.AppChrome
import com.sound.to.haptics.ui.components.LocalBottomChromeInset
import com.sound.to.haptics.ui.liquid.LiquidGlassRenderer
import com.sound.to.haptics.ui.liquid.backdrop.backdrops.layerBackdrop
import com.sound.to.haptics.ui.liquid.backdrop.backdrops.rememberLayerBackdrop
import com.sound.to.haptics.ui.theme.GlassAccentRed
import com.sound.to.haptics.ui.theme.LocalGlassRenderer
import kotlinx.coroutines.delay

@Composable
private fun rememberIsOnline(): Boolean {
    val context = LocalContext.current
    val connectivity = remember(context) {
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    }
    var online by remember { mutableStateOf(true) }
    DisposableEffect(connectivity) {
        if (connectivity == null) {
            online = true
            return@DisposableEffect onDispose {}
        }
        online = connectivity.activeNetwork
            ?.let { connectivity.getNetworkCapabilities(it)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) }
            ?: false
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                online = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            }
            override fun onLost(network: Network) {
                online = false
            }
        }
        runCatching { connectivity.registerDefaultNetworkCallback(callback) }
        onDispose { runCatching { connectivity.unregisterNetworkCallback(callback) } }
    }
    return online
}

private enum class BcPage { WELCOME, HOME, SEARCH, LIBRARY, LIBRARY_SHELF, ARTIST, COLLECTION }

@Composable
fun BitChordScreen(viewModel: BitChordViewModel) {
    com.sound.to.haptics.ui.bitchord.PlayerType { BitChordScreenContent(viewModel) }
}

@Composable
private fun BitChordScreenContent(viewModel: BitChordViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val convertState by viewModel.convertState.collectAsState()
    val likes by viewModel.likedOverrides.collectAsState()
    val pinned by viewModel.pinned.collectAsState()
    val downloadingPlaylist by viewModel.downloadingPlaylist.collectAsState()
    val videoCuts by viewModel.videoCuts.collectAsState()
    val versionMissing by viewModel.versionMissing.collectAsState()
    val context = LocalContext.current
    val lyricsRepository = remember { LyricsRepository(context) }
    val online = rememberIsOnline()

    val connection = uiState.connection
    val browse = uiState.browse
    val signedIn = connection.isSignedIn

    var playerOpen by rememberSaveable { mutableStateOf(false) }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var libraryOpen by rememberSaveable { mutableStateOf(false) }
    var libraryShelf by rememberSaveable { mutableStateOf<String?>(null) }
    var showSignOut by remember { mutableStateOf(false) }
    var menuSong by remember { mutableStateOf<BitChordSongItem?>(null) }
    var pageMenuPlaylist by remember { mutableStateOf<BitChordSongItem?>(null) }
    var pageMenuArtists by remember { mutableStateOf<Pair<BitChordSongItem, List<com.sound.to.haptics.bitchord.data.model.ArtistRef>>?>(null) }

    LaunchedEffect(Unit) { viewModel.onScreenVisible() }
    LaunchedEffect(signedIn) {
        if (signedIn && browse.homeShelves.isEmpty() && !browse.homeLoading) viewModel.loadHome()
    }

    DisposableEffect(connection.isPlaying) {
        PlaybackActivity.setPlaying(connection.isPlaying)
        onDispose { PlaybackActivity.setPlaying(false) }
    }
    val playerShown = playerOpen && signedIn
    val chromeHidden = playerShown || connection.signingIn
    DisposableEffect(chromeHidden) {
        AppChrome.playerExpanded = chromeHidden
        onDispose { AppChrome.playerExpanded = false }
    }

    val convertingSong: BitChordSongItem? = convertState.trackId?.let { id ->
        ((browse.queue + browse.collectionTracks + browse.visibleTracks + browse.recentlyPlayed).firstOrNull { it.videoId == id }
            ?: BitChordSongItem(id, convertState.title.orEmpty(), convertState.artist.orEmpty(), null, 0L))
            .let { if (it.thumbnailUrl.isNullOrBlank()) it.copy(thumbnailUrl = convertState.thumbnailUrl) else it }
    }
    val nowItem = if (convertState.active) convertingSong ?: connection.currentItem else connection.currentItem ?: convertingSong
    var lastConvert by remember { mutableStateOf(convertState) }
    if (convertState.active) lastConvert = convertState
    var cancelling by remember { mutableStateOf(false) }
    LaunchedEffect(playerOpen) { if (playerOpen) cancelling = false }
    val hasSomething = connection.currentItem != null || convertState.active

    LaunchedEffect(hasSomething, playerOpen) {
        if (playerOpen && !hasSomething) {
            delay(700)
            if (!hasSomething) playerOpen = false
        }
    }

    val play: (List<BitChordSongItem>, Int) -> Unit = { items, index ->
        viewModel.playItems(items, index)
        playerOpen = true
    }

    run {
        if (connection.signingIn) {
            BcSignInPage(onClose = viewModel::cancelLogin, onCaptured = viewModel::onSessionCaptured)
            return
        }
        val shellInset = LocalBottomChromeInset.current
        val showMini = signedIn && hasSomething
        val pageInset = shellInset + if (showMini) 78.dp else 0.dp
        val backdrop = rememberLayerBackdrop()
        val pageBackdrop = rememberLayerBackdrop()
        val sheet = com.sound.to.haptics.ui.motion.rememberPlayerSheetState()
        val homeTopFade = remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
        val libraryTopFade = remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
        val libraryActions = com.sound.to.haptics.ui.bitchord.BcLibraryActions(
            onBack = { if (libraryShelf != null) libraryShelf = null else libraryOpen = false },
            onOpen = viewModel::openLibraryItem,
            onShowAll = { libraryShelf = it },
            onOpenServer = viewModel::openPlaylist,
            onTogglePin = viewModel::togglePin,
            onCreate = viewModel::createPlaylist,
            onRetry = viewModel::retryLibrary,
        )
        val page = when {
            !signedIn -> BcPage.WELCOME
            browse.selectedArtist != null && (browse.artistOnTop || browse.selectedCollection == null) -> BcPage.ARTIST
            browse.selectedCollection != null -> BcPage.COLLECTION
            searchOpen -> BcPage.SEARCH
            libraryShelf != null -> BcPage.LIBRARY_SHELF
            libraryOpen -> BcPage.LIBRARY
            else -> BcPage.HOME
        }

        val collapsible = showMini && nowItem != null && !playerShown
        LaunchedEffect(collapsible) { if (!collapsible) AppChrome.navInline = false }
        DisposableEffect(Unit) { onDispose { AppChrome.navInline = false } }
        val collapseThreshold = with(androidx.compose.ui.platform.LocalDensity.current) { 50.dp.toPx() }
        val collapseOnScroll = remember(collapsible, collapseThreshold) { navCollapseConnection(collapsible, collapseThreshold) }
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            Box(Modifier.fillMaxSize().layerBackdrop(backdrop).nestedScroll(collapseOnScroll)) {
                Box(Modifier.fillMaxSize().layerBackdrop(pageBackdrop)) {
                    com.sound.to.haptics.ui.AmbientBackground(level = if (page == BcPage.HOME) 1f else 0f)
                    com.sound.to.haptics.ui.SnowBackground()
                }
                CompositionLocalProvider(LocalGlassRenderer provides remember(pageBackdrop) { LiquidGlassRenderer(pageBackdrop) }) {
                AnimatedContent(
                    targetState = page,
                    transitionSpec = {
                        val forward = targetState.ordinal > initialState.ordinal
                        if (targetState >= BcPage.LIBRARY || initialState >= BcPage.LIBRARY) {
                            (slideInHorizontally(tween(320)) { if (forward) it / 3 else -it / 3 } + fadeIn(tween(240))) togetherWith
                                (slideOutHorizontally(tween(320)) { if (forward) -it / 4 else it / 4 } + fadeOut(tween(200)))
                        } else {
                            fadeIn(tween(240)) togetherWith fadeOut(tween(160))
                        }
                    },
                    label = "bitchordPage",
                ) { target ->
                    when (target) {
                        BcPage.WELCOME -> BcWelcomePage(
                            error = connection.error,
                            onConnect = viewModel::beginLogin,
                            bottomInset = pageInset,
                        )
                        BcPage.HOME -> BcHomePage(
                            browse = remember(browse, pinned) { if (pinned.isEmpty()) browse else browse.copy(playlists = browse.playlists.sortedByDescending { it.id in pinned }) },
                            accountName = connection.accountName,
                            accountAvatar = connection.accountAvatar,
                            activeVideoId = nowItem?.videoId,
                            isPlaying = connection.isPlaying,
                            online = online,
                            error = connection.error,
                            bottomInset = pageInset,
                            topFade = homeTopFade,
                            actions = BcHomeActions(
                                onOpenSearch = { viewModel.loadRecentSearches(); searchOpen = true },
                                onAccount = { showSignOut = true },
                                onPlayList = play,
                                onOpenPlaylist = viewModel::openPlaylist,
                                onOpenLiked = viewModel::openLikedSongs,
                                onOpenTile = { tile ->
                                    viewModel.openHomeTile(tile)
                                    if (tile.videoId != null) playerOpen = true
                                },
                                onChristmas = viewModel::playChristmas,
                                onRetry = viewModel::retryLibrary,
                                onRetryPlayback = viewModel::retryPlayback,
                                onPlayFrom = { items, index, from -> viewModel.playItems(items, index, from); playerOpen = true },
                                onTopPick = { pick, label -> viewModel.openTopPick(pick, label); if (pick.browseId == null || pick.kind != com.sound.to.haptics.bitchord.data.model.TopPickKind.LATEST_RELEASE) playerOpen = true },
                                onMood = { mood, label -> viewModel.playMood(mood, label); playerOpen = true },
                                onTrackMenu = { menuSong = it },
                                onOpenPlaylists = { libraryShelf = com.sound.to.haptics.bitchord.data.YtMusicRepository.PLAYLISTS_SHELF },
                                onChip = viewModel::selectHomeChip,
                            ),
                        )
                        BcPage.LIBRARY -> com.sound.to.haptics.ui.bitchord.BcLibraryPage(
                            shelves = browse.libraryShelves,
                            loading = browse.status == com.sound.to.haptics.bitchord.BrowseStatus.LOADING,
                            error = browse.error,
                            pinned = pinned,
                            bottomInset = pageInset,
                            actions = libraryActions,
                            topFade = libraryTopFade,
                        )
                        BcPage.LIBRARY_SHELF -> libraryShelf?.let { title ->
                            com.sound.to.haptics.ui.bitchord.BcLibraryShelfPage(
                                shelf = browse.libraryShelves.firstOrNull { it.title == title }
                                    ?: com.sound.to.haptics.bitchord.data.model.HomeShelf(title, emptyList()),
                                pinned = pinned,
                                bottomInset = pageInset,
                                actions = libraryActions,
                                topFade = libraryTopFade,
                            )
                        }
                        BcPage.SEARCH -> BcSearchPage(
                            browse = browse,
                            activeVideoId = nowItem?.videoId,
                            isPlaying = connection.isPlaying,
                            bottomInset = pageInset,
                            onQueryChange = viewModel::updateQuery,
                            onSearch = viewModel::search,
                            onSuggestion = { viewModel.updateQuery(it); viewModel.search() },
                            onPlay = { items, index ->
                                items.getOrNull(index)?.let { viewModel.rememberSearch(com.sound.to.haptics.bitchord.RecentSearchItem(it.videoId, it.title, it.artist, it.thumbnailUrl, "song")) }
                                play(items, index)
                            },
                            onOpenBrowse = { item ->
                                val kind = if (item.type == com.sound.to.haptics.bitchord.data.model.BrowseType.ARTIST) "artist" else "album"
                                viewModel.rememberSearch(com.sound.to.haptics.bitchord.RecentSearchItem(item.browseId, item.title, item.subtitle, item.thumbnailUrl, kind))
                                viewModel.openBrowse(item.browseId, item.title, item.thumbnailUrl)
                            },
                            onRecent = { recent ->
                                viewModel.rememberSearch(recent)
                                if (recent.kind == "song") {
                                    play(listOf(BitChordSongItem(recent.id, recent.title, recent.subtitle, recent.thumbnailUrl, 0L)), 0)
                                } else viewModel.openBrowse(recent.id, recent.title, recent.thumbnailUrl)
                            },
                            onClearRecents = viewModel::clearRecentSearches,
                            onClose = {
                                searchOpen = false
                                viewModel.updateQuery("")
                            },
                        )
                        BcPage.ARTIST -> browse.selectedArtist?.let { artist ->
                            com.sound.to.haptics.ui.bitchord.BcArtistPage(
                                artist = artist,
                                activeVideoId = nowItem?.videoId,
                                isPlaying = connection.isPlaying,
                                bottomInset = pageInset,
                                actions = com.sound.to.haptics.ui.bitchord.BcArtistActions(
                                    onBack = viewModel::closeArtist,
                                    onSubscribe = viewModel::toggleArtistSubscription,
                                    onPlay = { songs, i -> viewModel.playItems(songs, i, artist.name); playerOpen = true },
                                    onShuffle = { songs -> viewModel.playItems(songs.shuffled(), 0, artist.name); playerOpen = true },
                                    onOpen = { item ->
                                        val vid = item.videoId
                                        if (vid != null) {
                                            viewModel.playItems(listOf(BitChordSongItem(vid, item.title, artist.name, item.thumbnailUrl, 0L)), 0, artist.name)
                                            playerOpen = true
                                        } else item.browseId?.let { viewModel.openBrowse(it, item.title, item.thumbnailUrl) }
                                    },
                                    onSongMenu = { menuSong = it },
                                ),
                            )
                        }
                        BcPage.COLLECTION -> {
                            val collection = browse.selectedCollection
                            if (collection != null) {
                                BcCollectionPage(
                                    collection = collection,
                                    tracks = browse.collectionTracks,
                                    loading = browse.collectionLoading,
                                    activeVideoId = nowItem?.videoId,
                                    isPlaying = connection.isPlaying,
                                    bottomInset = pageInset,
                                    onBack = viewModel::closeCollection,
                                    onPlay = play,
                                    pinned = collection.id in pinned,
                                    actions = com.sound.to.haptics.ui.bitchord.BcCollectionActions(
                                        onBack = viewModel::closeCollection,
                                        onPlay = play,
                                        onSongMenu = { menuSong = it },
                                        onPlayNext = viewModel::playNextAll,
                                        onAddToQueue = viewModel::addAllToQueue,
                                        onTogglePin = { viewModel.togglePin(collection.id) },
                                        savedCount = viewModel::savedCount,
                                        onDeleteDownloads = viewModel::deleteSavedAll,
                                        onDownloadAll = { viewModel.downloadAll(collection.id, collection.name, it) },
                                        downloading = downloadingPlaylist == collection.id,
                                        onCancelDownload = viewModel::cancelDownloadAll,
                                        formatLabel = viewModel::formatLabel,
                                    ),
                                )
                            }
                        }
                    }
                }
                }
            }

            val bg = MaterialTheme.colorScheme.background
            val blurPrefs = AppSettings.state.collectAsState().value
            if (page == BcPage.ARTIST || page == BcPage.COLLECTION || page == BcPage.SEARCH) {
            } else if (blurPrefs.progressiveBlur && !blurPrefs.reduceDynamicBlur && com.sound.to.haptics.ui.liquid.isLiquidGlassSupported()) {
                com.sound.to.haptics.ui.bitchord.BcTopFadeBlur(
                    backdrop = backdrop,
                    alpha = { if (page == BcPage.HOME) homeTopFade.floatValue else if (page == BcPage.LIBRARY || page == BcPage.LIBRARY_SHELF) libraryTopFade.floatValue else 1f },
                )
            } else if (blurPrefs.progressiveBlur && !blurPrefs.reduceDynamicBlur) {
            androidx.compose.foundation.layout.Spacer(
                Modifier
                    .fillMaxWidth()
                    .windowInsetsTopHeight(WindowInsets.statusBars)
                    .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(bg, bg.copy(alpha = 0.85f)))),
            )
            androidx.compose.foundation.layout.Spacer(
                Modifier
                    .padding(top = with(androidx.compose.ui.platform.LocalDensity.current) { WindowInsets.statusBars.getTop(this).toDp() })
                    .fillMaxWidth()
                    .height(20.dp)
                    .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(bg.copy(alpha = 0.85f), Color.Transparent))),
            )
            }
            CompositionLocalProvider(LocalGlassRenderer provides remember(backdrop) { LiquidGlassRenderer(backdrop) }) {
                AnimatedVisibility(
                    visible = page == BcPage.HOME,
                    enter = fadeIn(tween(240)),
                    exit = fadeOut(tween(160)),
                    modifier = Modifier.align(Alignment.TopEnd),
                ) {
                    com.sound.to.haptics.ui.bitchord.BcHomeTopButtons(
                        accountName = connection.accountName,
                        accountAvatar = connection.accountAvatar,
                        onLibrary = { libraryOpen = true },
                        onSearch = { viewModel.loadRecentSearches(); searchOpen = true },
                        onAccount = { showSignOut = true },
                    )
                }
            }

            CompositionLocalProvider(LocalGlassRenderer provides remember(backdrop) { LiquidGlassRenderer(backdrop) }, com.sound.to.haptics.ui.motion.LocalPlayerSheet provides sheet) {
                val reduceMotion = AppSettings.state.collectAsState().value.reduceMotion
                val inline = AppChrome.navInline && shellInset > 0.dp
                val fold by androidx.compose.animation.core.animateFloatAsState(
                    if (inline) 1f else 0f,
                    if (reduceMotion) androidx.compose.animation.core.snap() else spring(stiffness = Spring.StiffnessMediumLow),
                    label = "miniFold",
                )
                val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                val gutter = com.sound.to.haptics.ui.components.GLASS_TAB_BAR_GUTTER
                val inlineStart = com.sound.to.haptics.ui.components.GLASS_TAB_INLINE_GUTTER + com.sound.to.haptics.ui.components.GLASS_TAB_INLINE_SIZE + com.sound.to.haptics.ui.components.GLASS_TAB_INLINE_SPACING
                val inlineBottom = navInset + com.sound.to.haptics.ui.components.GLASS_TAB_BAR_LIFT + com.sound.to.haptics.ui.components.GLASS_TAB_INLINE_LIFT
                AnimatedVisibility(
                    visible = showMini && nowItem != null,
                    enter = slideInVertically(spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)) { it } + fadeIn(),
                    exit = slideOutVertically(tween(220)) { it } + fadeOut(tween(180)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(
                            start = androidx.compose.ui.unit.lerp(gutter, inlineStart, fold),
                            end = androidx.compose.ui.unit.lerp(gutter, com.sound.to.haptics.ui.components.GLASS_TAB_INLINE_GUTTER, fold),
                            bottom = androidx.compose.ui.unit.lerp(shellInset + 8.dp, inlineBottom, fold),
                        ),
                ) {
                    if (nowItem != null) {
                        BcMiniPlayer(
                            item = nowItem,
                            isPlaying = connection.isPlaying,
                            isBuffering = connection.isBuffering,
                            converting = convertState.active,
                            progress = convertState.progress,
                            onOpen = { playerOpen = true },
                            onPlayPause = viewModel::togglePlayPause,
                            onNext = viewModel::skipNext,
                            inline = inline,
                            modifier = Modifier.height(androidx.compose.ui.unit.lerp(54.dp, com.sound.to.haptics.ui.components.GLASS_TAB_INLINE_SIZE, fold)),
                        )
                    }
                }
            }

            androidx.compose.runtime.CompositionLocalProvider(com.sound.to.haptics.ui.motion.LocalPlayerSheet provides sheet) {
            com.sound.to.haptics.ui.motion.PlayerSheet(
                state = sheet,
                open = playerShown,
                onOpenChange = { playerOpen = it },
                art = {
                    val fadeFoot = AppSettings.state.collectAsState().value.fullBleedArtwork
                    com.sound.to.haptics.ui.bitchord.BcArtwork(
                        nowItem?.thumbnailUrl,
                        px = 1080,
                        shape = androidx.compose.ui.graphics.RectangleShape,
                        border = false,
                        modifier = Modifier.fillMaxSize().then(
                            if (!fadeFoot) Modifier else Modifier
                                .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
                                .drawWithContent {
                                    drawContent()
                                    val p = sheet.progress
                                    drawRect(
                                        androidx.compose.ui.graphics.Brush.verticalGradient(
                                            0f to Color.Black,
                                            (1f - 0.4f * p) to Color.Black,
                                            1f to Color.Black.copy(alpha = 1f - p),
                                        ),
                                        blendMode = androidx.compose.ui.graphics.BlendMode.DstIn,
                                    )
                                },
                        ),
                    )
                },
            ) {
                AnimatedContent(
                    targetState = convertState.active || cancelling,
                    transitionSpec = { (fadeIn(tween(300)) + scaleIn(initialScale = 0.98f)) togetherWith fadeOut(tween(200)) },
                    label = "playerOrConvert",
                    modifier = Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { } },
                ) { converting ->
                    if (converting) {
                        BcConverting(
                            state = if (convertState.active) convertState else lastConvert,
                            thumbnailUrl = convertingSong?.thumbnailUrl ?: lastConvert.thumbnailUrl,
                            onCancel = { cancelling = true; playerOpen = false; viewModel.cancelConvert() },
                            onClose = { playerOpen = false },
                        )
                    } else {
                        val item = connection.currentItem
                        BcNowPlaying(
                            item = item,
                            positionMs = connection.positionMs,
                            durationMs = connection.durationMs,
                            isPlaying = connection.isPlaying,
                            isBuffering = connection.isBuffering,
                            liked = item != null && likes[item.videoId] == LikeStatus.LIKE,
                            error = connection.error,
                            queue = browse.queue,
                            playingFrom = browse.playingFrom ?: browse.selectedCollection?.name
                                ?: if (browse.query.isNotBlank()) "Search" else null,
                            sensitivity = uiState.haptics.sensitivity,
                            lyricsRepository = lyricsRepository,
                            actions = BcPlayerActions(
                                onClose = { playerOpen = false },
                                audioFile = { viewModel.playingFile },
                                onPlayPause = viewModel::togglePlayPause,
                                onNext = viewModel::skipNext,
                                onPrevious = viewModel::skipPrevious,
                                onSeek = viewModel::seekTo,
                                onToggleLike = { item?.videoId?.let(viewModel::toggleLike) },
                                onJumpTo = viewModel::seekToQueueItem,
                                onMove = viewModel::moveQueueItem,
                                onRetry = viewModel::retryPlayback,
                                onRebuildHaptics = viewModel::recaptureCurrentTrack,
                                onSensitivity = viewModel::updateSensitivity,
                                onRefreshOutputs = viewModel::refreshOutputs,
                                onOutputToPhone = viewModel::setOutputToPhone,
                                onRemove = viewModel::removeFromQueue,
                                onToggleShuffle = viewModel::toggleShuffle,
                                onCycleRepeat = viewModel::cycleRepeat,
                                onToggleAutoplay = viewModel::toggleAutoplay,
                                onPlayAutoplay = viewModel::playAutoplay,
                                onRemoveAutoplay = viewModel::removeAutoplay,
                                onMoveAutoplay = viewModel::moveAutoplay,
                                onPlayNext = viewModel::playNext,
                                onAddToQueue = viewModel::addToQueue,
                                isSaved = viewModel::isSaved,
                                onDeleteSaved = viewModel::deleteSaved,
                                links = { viewModel.trackLinks(it) },
                                onOpenBrowse = { id, title, thumb -> playerOpen = false; viewModel.openBrowse(id, title, thumb) },
                                onLoadPlaylists = viewModel::loadPlaylists,
                                onAddToPlaylist = viewModel::addToPlaylist,
                                playingFile = { viewModel.playingFile },
                                sourceFormat = { connection.currentItem?.videoId?.let(viewModel::formatLabel) },
                                signedIn = connection.isSignedIn,
                                queueIndex = viewModel::currentQueueIndex,
                                onToggleDislike = { item?.videoId?.let(viewModel::toggleDislike) },
                                onStartRadio = viewModel::startRadio,
                                onDownload = viewModel::downloadSong,
                                isDownloading = { it == downloadingPlaylist },
                                onCancelDownload = viewModel::cancelDownloadAll,
                                onCopyLog = viewModel::copyTrackLog,
                                onClearQueue = viewModel::clearUserQueue,
                                onQueueToUser = viewModel::queueToUser,
                                onRemoveQueueItems = viewModel::removeQueueItems,
                                queueSongs = viewModel::queueSongs,
                                onDownloadSongs = { songs -> viewModel.downloadAll("queue", "Queue", songs) },
                                isVideo = item != null && viewModel.isVideoTrack(item.videoId),
                                videoPicture = item != null && item.videoId in videoCuts,
                                versionMissing = item != null && item.videoId in versionMissing,
                                onToggleVersion = item?.videoId?.takeUnless(com.sound.to.haptics.bitchord.data.remote.MusicServers::isRemoteTrack)?.let { { viewModel.toggleVideoVersion() } },
                                levels = viewModel::trackLevels,
                                routed = viewModel::routedOutput,
                            ),
                            disliked = item != null && likes[item.videoId] == LikeStatus.DISLIKE,
                            autoplayTracks = browse.autoplayTracks,
                            shuffle = browse.shuffle,
                            repeatMode = browse.repeatMode,
                            autoplay = browse.autoplay,
                            playlists = browse.playlists,
                            accountName = connection.accountName,
                            transientPlaying = uiState.haptics.transientPlaying,
                            transientApplying = uiState.haptics.transientApplying,
                            bluetoothName = uiState.haptics.bluetoothName,
                            phoneOutputForced = uiState.haptics.phoneOutputForced,
                        )
                    }
                }
            }
            }
        }

        com.sound.to.haptics.ui.bitchord.MenuPopover(open = menuSong != null, anchor = null, onDismiss = { menuSong = null }) {
            menuSong?.let { song ->
                com.sound.to.haptics.ui.bitchord.SongActionsMenu(
                    song = song,
                    liked = likes[song.videoId] == com.sound.to.haptics.bitchord.data.model.LikeStatus.LIKE,
                    actions = com.sound.to.haptics.ui.bitchord.SongMenuActions(
                        onToggleLike = { viewModel.toggleLike(song.videoId) },
                        onAddToPlaylist = { pageMenuPlaylist = song; viewModel.loadPlaylists() },
                        onPlayNext = { viewModel.playNext(song) },
                        onAddToQueue = { viewModel.addToQueue(song) },
                        isSaved = { viewModel.isSaved(song.videoId) },
                        onDeleteSaved = { viewModel.deleteSaved(song.videoId) },
                        links = { viewModel.trackLinks(song.videoId) },
                        onOpenAlbum = { id, name -> viewModel.openBrowse(id, name, song.thumbnailUrl) },
                        onOpenArtist = { id, name -> viewModel.openBrowse(id, name, null) },
                        onCancelDownload = viewModel::cancelDownloadAll,
                        onPickArtist = { pageMenuArtists = song to it },
                        onLyricsOffset = {},
                        signedIn = signedIn,
                        playerRows = false,
                        disliked = likes[song.videoId] == com.sound.to.haptics.bitchord.data.model.LikeStatus.DISLIKE,
                        onToggleDislike = { viewModel.toggleDislike(song.videoId) },
                        onStartRadio = { viewModel.startRadio(song); playerOpen = true },
                        onDownload = { viewModel.downloadSong(song) },
                        downloading = { downloadingPlaylist == song.videoId },
                    ),
                    onClose = { menuSong = null },
                )
            }
        }
        com.sound.to.haptics.ui.apple.AppleSheet(visible = pageMenuPlaylist != null, onDismiss = { pageMenuPlaylist = null }) {
            pageMenuPlaylist?.let { song ->
                com.sound.to.haptics.ui.bitchord.AddToPlaylistSheet(song, browse.playlists) { p -> pageMenuPlaylist = null; viewModel.addToPlaylist(p, song) }
            }
        }
        pageMenuArtists?.let { (song, artists) ->
            com.sound.to.haptics.ui.bitchord.ArtistPickerDialog(
                song = com.sound.to.haptics.bitchord.data.model.Song(song.videoId, song.title, song.artist, song.thumbnailUrl),
                artists = artists,
                onPick = { artist -> pageMenuArtists = null; artist.browseId?.let { viewModel.openBrowse(it, artist.name, null) } },
                onDismiss = { pageMenuArtists = null },
            )
        }

        if (showSignOut) {
            com.sound.to.haptics.ui.bitchord.AccountProfileSelector(
                accounts = connection.accounts,
                activeAccountId = connection.activeAccountId,
                activeProfileId = connection.activeProfileId,
                onSelect = { account, profile -> viewModel.selectAccount(account.accountId, profile.profileId) },
                onAddAccount = { showSignOut = false; viewModel.beginLogin() },
                onRemoveAccount = { account -> viewModel.removeAccount(account.accountId) },
                onDismiss = { showSignOut = false },
            )
        }
    }
}

private fun navCollapseConnection(enabled: Boolean, threshold: Float) = object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
    private var travel = 0f

    override fun onPreScroll(available: androidx.compose.ui.geometry.Offset, source: androidx.compose.ui.input.nestedscroll.NestedScrollSource): androidx.compose.ui.geometry.Offset {
        if (!enabled) return androidx.compose.ui.geometry.Offset.Zero
        val delta = available.y
        if ((travel > 0f && delta < 0f) || (travel < 0f && delta > 0f)) travel = 0f
        travel += delta
        if (travel <= -threshold && !AppChrome.navInline) {
            AppChrome.navInline = true
            travel = 0f
        } else if (travel >= threshold && AppChrome.navInline) {
            AppChrome.navInline = false
            travel = 0f
        }
        return androidx.compose.ui.geometry.Offset.Zero
    }
}
