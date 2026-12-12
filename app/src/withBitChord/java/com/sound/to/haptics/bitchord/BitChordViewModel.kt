package com.sound.to.haptics.bitchord

import android.app.Application
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sound.to.haptics.bitchord.auth.AuthStore
import com.sound.to.haptics.bitchord.auth.CapturedSession
import com.sound.to.haptics.bitchord.auth.GoogleAccountSession
import com.sound.to.haptics.bitchord.auth.YouTubeProfile
import com.sound.to.haptics.bitchord.auth.profileId
import com.sound.to.haptics.bitchord.auth.sessionId
import com.sound.to.haptics.bitchord.data.Http
import com.sound.to.haptics.bitchord.data.YtMusicRepository
import com.sound.to.haptics.bitchord.data.innertube.Innertube
import com.sound.to.haptics.bitchord.data.innertube.PlayerClient
import com.sound.to.haptics.bitchord.data.innertube.StreamResolver
import com.sound.to.haptics.bitchord.data.model.SearchFilter
import com.sound.to.haptics.bitchord.data.model.SearchResult
import com.sound.to.haptics.bitchord.data.model.Song
import com.sound.to.haptics.bitchord.data.model.UserPlaylist
import com.sound.to.haptics.bitchord.data.model.durationMillis
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import com.sound.to.haptics.haptics.HapticOggValidator
import com.sound.to.haptics.haptics.TrackHapticCache
import com.sound.to.haptics.haptics.saveTo
import com.sound.to.haptics.settings.AppSettings
import com.sound.to.haptics.settings.HapticEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private const val TAG = "BitChord"

private const val DOWNLOAD_CHUNK_BYTES = 1L * 1024 * 1024

private const val CONVERT_TIMEOUT_MS = 600_000L

enum class BrowseStatus { IDLE, LOADING }

enum class HapticMode {
    IDLE,
    CAPTURING,
    SYNCED,
    UNSUPPORTED,
    CAPTURE_FAILED,
    ENCODE_FAILED,
    PLAYBACK_FAILED,
}

data class TrackHapticUiState(
    val mode: HapticMode = HapticMode.IDLE,
    val sensitivity: Float = 1f,
    val lastError: String? = null,
    val transientPlaying: Boolean = false,
    val transientApplying: Boolean = false,
    val bluetoothName: String? = null,
    val phoneOutputForced: Boolean = false,
)

enum class ConvertStage { DOWNLOADING, BUILDING, DETECTING, SENDING_TO_PC, RECEIVING_FROM_PC }

data class ConvertState(
    val trackId: String? = null,
    val title: String? = null,
    val artist: String? = null,
    val thumbnailUrl: String? = null,
    val stage: ConvertStage = ConvertStage.DOWNLOADING,
    val progress: Float = 0f,
) {
    val active: Boolean get() = trackId != null
}

data class BitChordSongItem(
    val videoId: String,
    val title: String,
    val artist: String,
    val thumbnailUrl: String?,
    val durationMs: Long,
)

@kotlinx.serialization.Serializable
data class RecentSearchItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val thumbnailUrl: String?,
    val kind: String,
)

data class ArtistUi(
    val browseId: String,
    val name: String,
    val page: com.sound.to.haptics.bitchord.data.model.ArtistPage? = null,
    val loading: Boolean = true,
)

@kotlinx.serialization.Serializable
data class HomeTileItem(
    val key: String,
    val title: String,
    val subtitle: String,
    val thumbnailUrl: String?,
    val videoId: String?,
    val browseId: String?,
)

@kotlinx.serialization.Serializable
data class HomeShelfItem(
    val title: String,
    val subtitle: String,
    val items: List<HomeTileItem>,
    val isList: Boolean = false,
)

data class BitChordPlaylistItem(
    val id: String,
    val name: String,
    val thumbnailUrl: String?,
    val subtitle: String = "Playlist",
)

data class BitChordBrowseState(
    val query: String = "",
    val libraryTracks: List<BitChordSongItem> = emptyList(),
    val recentlyPlayed: List<BitChordSongItem> = emptyList(),
    val playlists: List<BitChordPlaylistItem> = emptyList(),
    val searchResults: List<BitChordSongItem> = emptyList(),
    val searchSuggestions: List<String> = emptyList(),
    val searchBrowse: List<com.sound.to.haptics.bitchord.data.model.BrowseItem> = emptyList(),
    val recentSearches: List<RecentSearchItem> = emptyList(),
    val artistOnTop: Boolean = false,
    val selectedCollection: BitChordPlaylistItem? = null,
    val collectionTracks: List<BitChordSongItem> = emptyList(),
    val collectionLoading: Boolean = false,
    val status: BrowseStatus = BrowseStatus.IDLE,
    val error: String? = null,
    val activeVideoId: String? = null,
    val queue: List<BitChordSongItem> = emptyList(),
    val queueVisible: Boolean = false,
    val autoplayTracks: List<BitChordSongItem> = emptyList(),
    val shuffle: Boolean = false,
    val repeatMode: Int = com.sound.to.haptics.bitchord.playback.RepeatModes.OFF,
    val autoplay: Boolean = true,
    val topPicks: List<com.sound.to.haptics.bitchord.data.model.TopPick>? = null,
    val playingFrom: String? = null,
    val selectedArtist: ArtistUi? = null,
    val homeShelves: List<HomeShelfItem> = emptyList(),
    val homeLoading: Boolean = false,
    val homeError: String? = null,
) {
    val visibleTracks: List<BitChordSongItem>
        get() = if (query.isNotBlank()) searchResults else libraryTracks
}

data class BitChordConnectionState(
    val isControllerConnected: Boolean = false,
    val isSignedIn: Boolean = false,
    val signingIn: Boolean = false,
    val accountName: String? = null,
    val accountEmail: String? = null,
    val accountAvatar: String? = null,
    val accounts: List<GoogleAccountSession> = emptyList(),
    val activeAccountId: String? = null,
    val activeProfileId: String? = null,
    val error: String? = null,
    val isPlaying: Boolean = false,
    val currentItem: BitChordSongItem? = null,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val isBuffering: Boolean = false,
)

data class BitChordScreenState(
    val connection: BitChordConnectionState = BitChordConnectionState(),
    val haptics: TrackHapticUiState = TrackHapticUiState(),
    val browse: BitChordBrowseState = BitChordBrowseState(),
    val capabilities: ProviderCapabilities = BitChordProviderCapabilities.current,
)

private const val SLEEP_FADE_MS = 30_000L
private const val ARTIST_CACHE_SIZE = 12
private const val SPATIAL_STRENGTH: Short = 1000

internal fun artistFromSubtitle(subtitle: String): String {
    val kinds = setOf("song", "video", "single", "ep", "album", "episode", "podcast", "playlist")
    val parts = subtitle.split(" • ", " · ").map(String::trim).filter(String::isNotEmpty)
    val kept = parts.filterIndexed { i, part ->
        !(i == 0 && part.lowercase() in kinds) &&
            !Regex("""^[\d.,]+\s*[KMB]?\s*(views|plays|listeners)$""", RegexOption.IGNORE_CASE).matches(part) &&
            !Regex("""^\d{1,2}:\d{2}(:\d{2})?$""").matches(part)
    }
    return kept.joinToString(" • ").ifBlank { subtitle }
}

internal fun Song.toItem() = BitChordSongItem(
    videoId = videoId,
    title = title,
    artist = artist,
    thumbnailUrl = thumbnailUrl,
    durationMs = durationMillis(),
)

internal fun UserPlaylist.toItem() = BitChordPlaylistItem(
    id = playlistId,
    name = title,
    thumbnailUrl = thumbnailUrl,
    subtitle = subtitle.ifBlank { "Playlist" },
)

private var topPicksBuiltThisLaunch = false

class BitChordViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val cache = TrackHapticCache(appContext)
    private val authStore = AuthStore(appContext)
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private val recentPrefs = appContext.getSharedPreferences("bitchord_recents", Context.MODE_PRIVATE)
    private var localRecents: List<BitChordSongItem> = runCatching {
        val arr = org.json.JSONArray(recentPrefs.getString("items", "[]"))
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            BitChordSongItem(
                o.getString("id"),
                o.optString("title"),
                o.optString("artist"),
                o.optString("thumb").takeIf { it.isNotBlank() },
                o.optLong("duration"),
            )
        }
    }.getOrDefault(emptyList())

    private val formatPrefs = appContext.getSharedPreferences("bitchord_stream_formats", Context.MODE_PRIVATE)
    private val pinPrefs = appContext.getSharedPreferences("bitchord_pins", Context.MODE_PRIVATE)
    private val _pinned = MutableStateFlow(pinPrefs.getStringSet("ids", emptySet()).orEmpty().toSet())
    val pinned: StateFlow<Set<String>> = _pinned.asStateFlow()

    private val _connection = MutableStateFlow(BitChordConnectionState())
    private val _haptics = MutableStateFlow(
        TrackHapticUiState(sensitivity = AppSettings.state.value.hapticStrength)
    )
    private val _browse = MutableStateFlow(BitChordBrowseState())

    private var libraryJob: Job? = null
    private var searchJob: Job? = null
    private var suggestionJob: Job? = null
    private var collectionJob: Job? = null
    private var homeJob: Job? = null
    private var progressJob: Job? = null
    private var convertJob: Job? = null

    private val _convert = MutableStateFlow(ConvertState())
    val convertState: StateFlow<ConvertState> = _convert.asStateFlow()

    private var activeVideoId: String? = null
    private var activeIndex: Int = -1
    private var currentItem: BitChordSongItem? = null
    private var mediaPlayer: MediaPlayer? = null
    private var hapticOnlyPlayer: MediaPlayer? = null
    private var lastRequestedItem: BitChordSongItem? = null
    private var lastRequestedQueue: Pair<List<BitChordSongItem>, Int>? = null

    val uiState: StateFlow<BitChordScreenState> =
        combine(_connection, _haptics, _browse) { connection, haptics, browse ->
            BitChordScreenState(connection, haptics, browse)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BitChordScreenState())

    private val innerTubeReady = viewModelScope.launch(Dispatchers.Default) { BitChordStreamHooks.initInnerTubeX(appContext) }

    init {
        Innertube.appLanguage = { AppSettings.state.value.appLanguage }
        com.sound.to.haptics.bitchord.playback.PlayerPrefs.init(appContext)
        com.sound.to.haptics.bitchord.data.LikeState.init(appContext)
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { com.sound.to.haptics.bitchord.data.sources.SourceRegistry.init(appContext) }
                .onFailure { Log.w(TAG, "sources init failed", it) }
            runCatching { com.sound.to.haptics.bitchord.data.remote.MusicServers.init(appContext) }
                .onFailure { Log.w(TAG, "music servers init failed", it) }
        }
        if (localRecents.isNotEmpty()) _browse.update { it.copy(recentlyPlayed = localRecents) }
        _browse.update { it.copy(autoplay = com.sound.to.haptics.bitchord.playback.PlayerPrefs.autoplay.value) }
        viewModelScope.launch {
            com.sound.to.haptics.bitchord.playback.SleepTimer.deadline.collect { deadline ->
                if (deadline == null) return@collect
                val fadeMs = if (AppSettings.state.value.sleepFadeOut) SLEEP_FADE_MS else 0L
                delay((deadline - fadeMs - android.os.SystemClock.elapsedRealtime()).coerceAtLeast(0L))
                while (fadeMs > 0 && com.sound.to.haptics.bitchord.playback.SleepTimer.deadline.value == deadline) {
                    val left = deadline - android.os.SystemClock.elapsedRealtime()
                    if (left <= 0) break
                    val level = (left.toFloat() / fadeMs).coerceIn(0f, 1f)
                    runCatching { mediaPlayer?.setVolume(level, level) }
                    delay(250)
                }
                if (com.sound.to.haptics.bitchord.playback.SleepTimer.deadline.value != deadline) {
                    runCatching { mediaPlayer?.setVolume(1f, 1f) }
                }
                if (com.sound.to.haptics.bitchord.playback.SleepTimer.deadline.value == deadline) {
                    com.sound.to.haptics.bitchord.playback.SleepTimer.cancel()
                    if (mediaPlayer?.isPlaying == true) togglePlayPause()
                    runCatching { mediaPlayer?.setVolume(1f, 1f) }
                }
            }
        }
        restoreSession()
        _connection.update { it.copy(isControllerConnected = true) }
        viewModelScope.launch {
            AppSettings.state.map { it.spatialAudio }.distinctUntilChanged().drop(1).collect { applySpatialAudio() }
        }
        viewModelScope.launch {
            AppSettings.state.map { it.appLanguage }.distinctUntilChanged().drop(1).collect { loadHome() }
        }
        viewModelScope.launch {
            _connection.map { it.currentItem?.videoId }.distinctUntilChanged().collect { id -> if (id != null) prefetchArtistFor(id) }
        }
        viewModelScope.launch {
            AppSettings.state.map { it.downloadLikedSongs }.distinctUntilChanged().drop(1).collect { on ->
                if (on) startLikedDownloads() else likedDownloadJob?.cancel()
            }
        }
        viewModelScope.launch {
            AppSettings.state.map { Triple(it.loudnessNormalization, it.loudnessOffOnSpeaker, it.crossfadeSeconds) }.distinctUntilChanged().drop(1).collect { applyVolume() }
        }
        viewModelScope.launch {
            AppSettings.state.map { it.hapticEngine to it.transientSource }.distinctUntilChanged().drop(1).collect { replayForEngine() }
        }

        viewModelScope.launch {
            AppSettings.state.map { it.hapticStrength }.distinctUntilChanged().collect { strength ->
                _haptics.update { it.copy(sensitivity = strength) }
            }
        }
    }

    fun isSignedIn(): Boolean = authStore.isSignedIn

    fun beginLogin() {
        _connection.update { it.copy(signingIn = true, error = null) }
    }

    fun cancelLogin() {
        _connection.update { it.copy(signingIn = false) }
    }

    fun onSessionCaptured(session: CapturedSession) {
        viewModelScope.launch {
            _connection.update { it.copy(signingIn = true, error = null) }
            val ok = completeSignIn(session)
            if (ok) {
                _connection.update { it.copy(signingIn = false, isSignedIn = true, error = null) }
                loadLibrary()
            } else {
                _connection.update {
                    it.copy(
                        signingIn = false,
                        isSignedIn = authStore.isSignedIn,
                        error = "That session couldn't be verified with YouTube Music. Try signing in again.",
                    )
                }
            }
        }
    }

    private suspend fun completeSignIn(session: CapturedSession): Boolean {
        if (!session.loggedIn) return false
        return withContext(Dispatchers.IO) {
            val previousCookie = Innertube.cookie
            Innertube.cookie = session.cookie
            Innertube.adoptSessionScope(
                pageId = session.pageId,
                dataSyncId = session.dataSyncId,
                authUser = session.authUser,
                visitorData = session.visitorData,
                clientVersion = session.clientVersion,
                loggedIn = true,
            )
            Innertube.selectChannel(session.pageId, session.dataSyncId, session.authUser)

            val account = withTimeoutOrNull(20_000L) {
                var result = YtMusicRepository.account()
                if (result.isFailure) {
                    delay(750L)
                    result = YtMusicRepository.account()
                }
                result.getOrNull()
            }
            if (account == null) {
                Innertube.cookie = previousCookie
                return@withContext false
            }

            val existing = authStore.sessions.firstOrNull {
                account.email.isNotBlank() && it.email.equals(account.email, ignoreCase = true)
            }
            val accountId = existing?.accountId ?: sessionId(session.cookie, null)
            val selectedProfileId = profileId(session.pageId, session.dataSyncId, account.name)
            val previous = authStore.sessions.firstOrNull { it.accountId == accountId }
            val profile = YouTubeProfile(
                profileId = selectedProfileId,
                name = account.name,
                handle = account.email,
                avatar = account.thumbnailUrl,
                pageId = session.pageId,
                dataSyncId = session.dataSyncId,
                authUser = session.authUser,
                isBrandAccount = session.pageId != null,
            )
            val hasRealIdentity = profile.pageId != null || profile.dataSyncId != null
            val profiles = previous?.profiles.orEmpty().filterNot { known ->
                known.profileId == profile.profileId ||
                    (hasRealIdentity && known.profileId.startsWith("profile:"))
            } + profile
            val stored = GoogleAccountSession(
                accountId = accountId,
                cookie = session.cookie,
                name = account.name,
                email = account.email,
                profiles = profiles,
                activeProfileId = profile.profileId,
            )
            authStore.upsertSession(stored)
            authStore.cookie = session.cookie
            Innertube.cookie = session.cookie
            Innertube.selectChannel(profile.pageId, profile.dataSyncId, profile.authUser)
            StreamResolver.onSessionChanged()
            _connection.update { it.copy(accountName = account.name, accountEmail = account.email, accountAvatar = account.thumbnailUrl) }
            publishAccounts()
            true
        }
    }

    fun signOut() {
        stopAll()
        authStore.signOut()
        Innertube.cookie = null
        Innertube.selectChannel(null, null, null)
        StreamResolver.onSessionChanged()
        resetPlaybackState()
        _connection.update {
            it.copy(isSignedIn = false, accountName = null, accountEmail = null, accountAvatar = null, accounts = emptyList(), activeAccountId = null, activeProfileId = null, signingIn = false, error = null)
        }
        _browse.update {
            it.copy(
                libraryTracks = emptyList(),
                recentlyPlayed = emptyList(),
                playlists = emptyList(),
                searchResults = emptyList(),
                searchSuggestions = emptyList(),
                selectedCollection = null,
                collectionTracks = emptyList(),
                queue = emptyList(),
                activeVideoId = null,
                error = null,
                homeShelves = emptyList(),
                homeLoading = false,
                homeError = null,
            )
        }
    }

    fun retryLibrary() {
        if (!isSignedIn()) return
        loadLibrary()
    }

    private fun restoreSession() {
        val session = runCatching {
            authStore.activeSession?.takeIf { authStore.isSignedIn }
        }.getOrElse { e ->
            Log.e(TAG, "stored session unreadable; clearing it", e)
            runCatching { authStore.signOut() }
            null
        }
        if (session == null) {
            _connection.update { it.copy(isSignedIn = false) }
            return
        }
        Innertube.cookie = session.cookie
        val activeProfile = session.profiles.firstOrNull { it.profileId == session.activeProfileId }
        Innertube.selectChannel(
            activeProfile?.pageId,
            activeProfile?.dataSyncId,
            activeProfile?.authUser,
        )
        _connection.update {
            it.copy(isSignedIn = true, accountName = activeProfile?.name, accountEmail = session.email.ifBlank { null }, accountAvatar = activeProfile?.avatar)
        }
        publishAccounts()
        syncAvatar()
        loadLibrary()
    }

    private fun publishAccounts() {
        val active = authStore.activeSession
        _connection.update { it.copy(accounts = authStore.sessions, activeAccountId = active?.accountId, activeProfileId = active?.activeProfileId) }
    }

    private fun syncAvatar() {
        viewModelScope.launch {
            val account = withContext(Dispatchers.IO) { runCatching { YtMusicRepository.account().getOrNull() }.getOrNull() } ?: return@launch
            if (!_connection.value.isSignedIn) return@launch
            val photo = account.thumbnailUrl
            _connection.update { it.copy(accountAvatar = photo ?: it.accountAvatar, accountEmail = it.accountEmail ?: account.email.ifBlank { null }) }
            if (photo == null) return@launch
            withContext(Dispatchers.IO) {
                val session = authStore.activeSession ?: return@withContext
                if (session.profiles.none { it.profileId == session.activeProfileId && it.avatar != photo }) return@withContext
                authStore.upsertSession(
                    session.copy(profiles = session.profiles.map { if (it.profileId == session.activeProfileId) it.copy(avatar = photo) else it }),
                )
            }
            publishAccounts()
        }
    }

    fun selectAccount(accountId: String, profileId: String) {
        viewModelScope.launch {
            val switched = withContext(Dispatchers.IO) {
                val session = authStore.sessions.firstOrNull { it.accountId == accountId } ?: return@withContext null
                val profile = session.profiles.firstOrNull { it.profileId == profileId } ?: return@withContext null
                authStore.upsertSession(session.copy(activeProfileId = profile.profileId))
                authStore.cookie = session.cookie
                Innertube.cookie = session.cookie
                Innertube.selectChannel(profile.pageId, profile.dataSyncId, profile.authUser)
                StreamResolver.onSessionChanged()
                session to profile
            } ?: return@launch
            val (session, profile) = switched
            _connection.update { it.copy(isSignedIn = true, accountName = profile.name, accountEmail = session.email.ifBlank { null }, accountAvatar = profile.avatar) }
            publishAccounts()
            syncAvatar()
            loadLibrary()
            loadHome()
        }
    }

    fun removeAccount(accountId: String) {
        val wasActive = authStore.activeSession?.accountId == accountId
        if (authStore.sessions.none { it.accountId != accountId }) {
            signOut()
            return
        }
        val active = authStore.activeSession
        val fallback = authStore.removeAccount(accountId)
        if (wasActive && fallback != null) {
            val profile = fallback.profiles.firstOrNull { it.profileId == fallback.activeProfileId } ?: fallback.profiles.firstOrNull()
            if (profile != null) selectAccount(fallback.accountId, profile.profileId)
        } else if (active != null) {
            authStore.select(active.accountId, active.activeProfileId)
            authStore.cookie = active.cookie
        }
        publishAccounts()
    }

    private fun handleExpiredSession() {
        Log.w(TAG, "session rejected by YouTube Music; clearing it")
        stopAll()
        authStore.signOut()
        Innertube.cookie = null
        Innertube.selectChannel(null, null, null)
        StreamResolver.onSessionChanged()
        _connection.update {
            it.copy(
                isSignedIn = false,
                accountName = null,
                error = "Your YouTube Music session expired or was revoked. Sign in again.",
            )
        }
        _browse.update { BitChordBrowseState() }
    }

    private fun serviceStatusCopy(raw: String?, fallback: String): String {
        val r = raw.orEmpty()
        return when {
            r.contains("429") -> "YouTube Music is rate-limiting — try again in a moment."
            Regex("50[0234]").containsMatchIn(r) -> "YouTube Music is having server trouble — try again shortly."
            r.contains("401") || r.contains("403") -> "Your session was rejected — sign in again."
            r.contains("UnknownHost", ignoreCase = true) ||
                r.contains("Connect", ignoreCase = true) ||
                r.contains("Socket", ignoreCase = true) ||
                r.contains("timeout", ignoreCase = true) ->
                "Can't reach YouTube Music — check your connection and try again."
            r.isBlank() -> "Can't reach YouTube Music — check your connection and try again."
            else -> fallback
        }
    }

    fun openHomeTile(item: HomeTileItem) {
        if (item.videoId != null) {
            playTrack(
                BitChordSongItem(
                    videoId = item.videoId,
                    title = item.title,
                    artist = artistFromSubtitle(item.subtitle),
                    thumbnailUrl = item.thumbnailUrl,
                    durationMs = 0L,
                ),
            )
            return
        }
        val browseId = item.browseId
        if (!browseId.isNullOrBlank() && browseId.startsWith("UC")) { openArtist(browseId, item.title); return }
        if (!browseId.isNullOrBlank()) {
            openCollection(
                BitChordPlaylistItem(
                    id = browseId,
                    name = item.title,
                    thumbnailUrl = item.thumbnailUrl,
                    subtitle = item.subtitle,
                ),
                withVLPrefix = false,
            )
        }
    }

    private val topPicksJson = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
    private val topPicksSerializer = kotlinx.serialization.builtins.ListSerializer(com.sound.to.haptics.bitchord.data.model.TopPick.serializer())
    private fun topPicksFile() = File(getApplication<Application>().filesDir, "top_picks.json")
    private fun homeShelvesFile() = File(getApplication<Application>().filesDir, "home_shelves.json")
    private val homeShelvesSerializer = kotlinx.serialization.builtins.ListSerializer(HomeShelfItem.serializer())

    fun loadHome() {
        if (!isSignedIn()) return
        homeJob?.cancel()
        _browse.update { it.copy(homeLoading = true, homeError = null) }
        homeJob = viewModelScope.launch {
            if (_browse.value.homeShelves.isEmpty()) {
                val cachedShelves = withContext(Dispatchers.IO) {
                    runCatching { topPicksJson.decodeFromString(homeShelvesSerializer, homeShelvesFile().readText()) }.getOrNull()
                }
                if (!cachedShelves.isNullOrEmpty() && _browse.value.homeShelves.isEmpty()) _browse.update { it.copy(homeShelves = cachedShelves) }
            }
            val saved = topPicksFile()
            val cached = withContext(Dispatchers.IO) {
                runCatching { topPicksJson.decodeFromString(topPicksSerializer, saved.readText()) }.getOrNull()
            }
            if (!cached.isNullOrEmpty() && _browse.value.topPicks.isNullOrEmpty()) _browse.update { it.copy(topPicks = cached) }
            val homeAsync = async(Dispatchers.IO) { YtMusicRepository.home() }
            if (!topPicksBuiltThisLaunch) {
                topPicksBuiltThisLaunch = true
                topPicksJob?.cancel()
                topPicksJob = viewModelScope.launch {
                    val picks = withContext(Dispatchers.IO) {
                        runCatching { com.sound.to.haptics.bitchord.data.TopPicks.build({ homeAsync.await().getOrNull()?.shelves.orEmpty() }, com.sound.to.haptics.bitchord.data.TopPicks.LocalTaste()) }.getOrNull()
                    }
                    if (!picks.isNullOrEmpty()) {
                        _browse.update { it.copy(topPicks = picks) }
                        withContext(Dispatchers.IO) { runCatching { saved.writeText(topPicksJson.encodeToString(topPicksSerializer, picks)) } }
                    } else {
                        topPicksBuiltThisLaunch = false
                        _browse.update { it.copy(topPicks = it.topPicks.orEmpty()) }
                    }
                }
            }
            val result = homeAsync.await()
            val shelves = result.getOrNull()?.shelves.orEmpty()
                .filter { it.items.isNotEmpty() }
                .map { shelf ->
                    HomeShelfItem(
                        title = shelf.title,
                        subtitle = shelf.subtitle,
                        isList = shelf.layout == com.sound.to.haptics.bitchord.data.model.ShelfLayout.LIST,
                        items = shelf.items.filterNot { it.isVideo && it.videoId == null }.mapIndexed { i, item ->
                            HomeTileItem(
                                key = "${shelf.title}:${item.videoId ?: item.browseId ?: i}:$i",
                                title = item.title,
                                subtitle = item.subtitle,
                                thumbnailUrl = item.thumbnailUrl,
                                videoId = item.videoId,
                                browseId = item.browseId,
                            )
                        },
                    )
                }
                .filter { it.items.isNotEmpty() }
            if (shelves.isNotEmpty()) {
                withContext(Dispatchers.IO) { runCatching { homeShelvesFile().writeText(topPicksJson.encodeToString(homeShelvesSerializer, shelves)) } }
            }
            _browse.update {
                it.copy(
                    homeShelves = shelves.ifEmpty { it.homeShelves },
                    homeLoading = false,
                    homeError = if (shelves.isEmpty() && it.homeShelves.isEmpty()) {
                        serviceStatusCopy(result.exceptionOrNull()?.message, "Couldn't load your home feed.")
                    } else null,
                )
            }
        }
    }

    fun moveQueueItem(from: Int, to: Int) {
        val queue = _browse.value.queue
        if (from !in queue.indices || to !in queue.indices || from == to) return
        val reordered = queue.toMutableList().apply { add(to, removeAt(from)) }
        val playingId = activeVideoId
        if (playingId != null) {
            val newIndex = reordered.indexOfFirst { it.videoId == playingId }
            if (newIndex >= 0) activeIndex = newIndex
        }
        _browse.update { it.copy(queue = reordered) }
    }

    private fun loadLibrary() {
        loadHome()
        libraryJob?.cancel()
        _browse.update { it.copy(status = BrowseStatus.LOADING, error = null) }
        libraryJob = viewModelScope.launch {
            val historyAsync = async(Dispatchers.IO) { YtMusicRepository.history() }
            val playlistsAsync = async(Dispatchers.IO) { YtMusicRepository.userPlaylists() }
            launch {
                val early = historyAsync.await().getOrNull().orEmpty().map { it.toItem() }
                if (early.isNotEmpty()) {
                    _browse.update { it.copy(recentlyPlayed = (localRecents + early).distinctBy { r -> r.videoId }.take(RECENTS_LIMIT)) }
                }
            }
            launch {
                val early = playlistsAsync.await().getOrNull()
                if (!early.isNullOrEmpty()) _browse.update { it.copy(playlists = early.map { p -> p.toItem() }) }
            }
            val libraryResult = withContext(Dispatchers.IO) { YtMusicRepository.library() }
            if (libraryResult.isFailure) {
                val account = withContext(Dispatchers.IO) { YtMusicRepository.account() }
                if (account.isFailure && isSignedIn()) {
                    handleExpiredSession()
                    return@launch
                }
            }
            val historyResult = historyAsync.await()
            val playlistsResult = playlistsAsync.await()
            val library = libraryResult.getOrNull()
            val history = historyResult.getOrNull()
            val playlists = playlistsResult.getOrNull()
            val liked = library?.likedSongs.orEmpty().map { it.toItem() }
            likedForDownload = liked
            startLikedDownloads()
            val historyItems = history.orEmpty().map { it.toItem() }
            val libraryTracks = library?.librarySongs.orEmpty().map { it.toItem() }
                .ifEmpty { liked }
                .ifEmpty { historyItems }
            val rawError = libraryResult.exceptionOrNull()?.message
                ?: historyResult.exceptionOrNull()?.message
            _browse.update {
                it.copy(
                    libraryTracks = libraryTracks,
                    recentlyPlayed = (localRecents + historyItems).distinctBy { r -> r.videoId }.take(RECENTS_LIMIT),
                    playlists = playlists.orEmpty().map { it.toItem() },
                    status = BrowseStatus.IDLE,
                    error = if (libraryTracks.isEmpty() && playlists.isNullOrEmpty()) {
                        serviceStatusCopy(rawError, "Couldn't load your library — try the search bar.")
                    } else null,
                )
            }
        }
    }

    fun updateQuery(query: String) {
        searchJob?.cancel()
        suggestionJob?.cancel()
        _browse.update {
            it.copy(
                query = query,
                searchResults = if (query.trim() == it.query.trim()) it.searchResults else emptyList(),
                searchBrowse = if (query.trim() == it.query.trim()) it.searchBrowse else emptyList(),
                status = BrowseStatus.IDLE,
                error = null,
            )
        }
        if (query.trim().length >= 2) {
            suggestionJob = viewModelScope.launch {
                delay(250)
                if (_browse.value.query.trim() != query.trim()) return@launch
                val suggestions = withContext(Dispatchers.IO) {
                    YtMusicRepository.searchSuggestions(query.trim()).getOrNull()
                }.orEmpty()
                if (_browse.value.query.trim() == query.trim()) {
                    _browse.update { it.copy(searchSuggestions = suggestions.take(6)) }
                }
            }
        } else {
            _browse.update { it.copy(searchSuggestions = emptyList()) }
        }
    }

    fun search() {
        searchJob?.cancel()
        val query = _browse.value.query.trim()
        if (query.isEmpty()) {
            _browse.update { it.copy(searchResults = emptyList(), searchBrowse = emptyList(), status = BrowseStatus.IDLE, error = null) }
            return
        }
        _browse.update { it.copy(status = BrowseStatus.LOADING, error = null, searchSuggestions = emptyList()) }
        searchJob = viewModelScope.launch {
            val allAsync = async(Dispatchers.IO) { YtMusicRepository.search(query, SearchFilter.ALL) }
            val searchResult = withContext(Dispatchers.IO) {
                YtMusicRepository.search(query, SearchFilter.SONGS)
            }
            val browseItems = allAsync.await().getOrNull().orEmpty()
                .filterIsInstance<SearchResult.Browse>()
                .map { it.item }
                .filter { it.type == com.sound.to.haptics.bitchord.data.model.BrowseType.ARTIST || it.type == com.sound.to.haptics.bitchord.data.model.BrowseType.ALBUM }
                .distinctBy { it.browseId }
            if (_browse.value.query.trim() != query) return@launch
            val thrown = searchResult.exceptionOrNull()
            val results = searchResult.getOrNull()
            val tracks = results.orEmpty().mapNotNull { result ->
                when (result) {
                    is SearchResult.TopTrack -> result.song.toItem()
                    is SearchResult.Track -> result.song.toItem()
                    is SearchResult.Browse -> null
                }
            }
            _browse.update {
                it.copy(
                    searchResults = tracks,
                    searchBrowse = browseItems,
                    status = BrowseStatus.IDLE,
                    error = when {
                        thrown != null ->
                            serviceStatusCopy(thrown.message, "Search failed — try again.")
                        tracks.isEmpty() && browseItems.isEmpty() -> "No tracks found for \"$query\"."
                        else -> null
                    },
                )
            }
        }
    }

    private val searchPrefs by lazy { getApplication<Application>().getSharedPreferences("bitchord_search", android.content.Context.MODE_PRIVATE) }
    private val recentSerializer = kotlinx.serialization.builtins.ListSerializer(RecentSearchItem.serializer())

    private fun saveSearchRecents(items: List<RecentSearchItem>) {
        _browse.update { it.copy(recentSearches = items) }
        searchPrefs.edit().putString("recent", topPicksJson.encodeToString(recentSerializer, items)).apply()
    }

    fun loadRecentSearches() {
        val items = runCatching { topPicksJson.decodeFromString(recentSerializer, searchPrefs.getString("recent", null) ?: "[]") }.getOrDefault(emptyList())
        _browse.update { it.copy(recentSearches = items) }
    }

    fun rememberSearch(item: RecentSearchItem) =
        saveSearchRecents((listOf(item) + _browse.value.recentSearches.filterNot { it.id == item.id }).take(20))

    fun clearRecentSearches() = saveSearchRecents(emptyList())

    fun openLikedSongs() {
        val collection = BitChordPlaylistItem(
            id = LIKED_COLLECTION_ID,
            name = "Liked music",
            thumbnailUrl = null,
            subtitle = "Playlist",
        )
        _browse.update {
            it.copy(selectedCollection = collection, collectionLoading = true, collectionTracks = emptyList())
        }
        collectionJob?.cancel()
        collectionJob = viewModelScope.launch {
            val library = withContext(Dispatchers.IO) { YtMusicRepository.library().getOrNull() }
            val tracks = library?.likedSongs.orEmpty().map { it.toItem() }
            if (_browse.value.selectedCollection?.id != LIKED_COLLECTION_ID) return@launch
            _browse.update { it.copy(collectionTracks = tracks, collectionLoading = false) }
        }
    }

    fun openPlaylist(item: BitChordPlaylistItem) =
        if (com.sound.to.haptics.bitchord.data.remote.MusicServers.isLibrary(item.id)) openServerLibrary(item) else openCollection(item, withVLPrefix = true)

    private fun openServerLibrary(item: BitChordPlaylistItem) {
        _browse.update {
            it.copy(selectedCollection = item, collectionLoading = true, collectionTracks = emptyList(), artistOnTop = false)
        }
        collectionJob?.cancel()
        collectionJob = viewModelScope.launch {
            val songs = try {
                com.sound.to.haptics.bitchord.data.remote.MusicServers.songs(item.id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "listing ${item.id} failed", e)
                toast("Couldn't load ${item.name}: ${e.message ?: e.javaClass.simpleName}")
                emptyList()
            }
            if (_browse.value.selectedCollection?.id != item.id) return@launch
            _browse.update { it.copy(collectionTracks = songs.map { song -> song.toItem() }, collectionLoading = false) }
        }
    }

    private fun openCollection(item: BitChordPlaylistItem, withVLPrefix: Boolean) {
        _browse.update {
            it.copy(selectedCollection = item, collectionLoading = true, collectionTracks = emptyList(), artistOnTop = false)
        }
        collectionJob?.cancel()
        collectionJob = viewModelScope.launch {
            val page = withContext(Dispatchers.IO) {
                YtMusicRepository.browseSongs(if (withVLPrefix) "VL${item.id}" else item.id).getOrNull()
            }
            if (_browse.value.selectedCollection?.id != item.id) return@launch
            val tracks = page?.songs.orEmpty().map { it.toItem() }
            _browse.update { it.copy(collectionTracks = tracks, collectionLoading = false) }
        }
    }

    fun closeCollection() {
        collectionJob?.cancel()
        _browse.update { it.copy(selectedCollection = null, collectionTracks = emptyList(), collectionLoading = false) }
    }

    fun playTrack(item: BitChordSongItem) {
        val queue = _browse.value.visibleTracks
        val startIndex = queue.indexOfFirst { it.videoId == item.videoId }.coerceAtLeast(0)
        playQueue(queue.ifEmpty { listOf(item) }, startIndex)
    }

    fun playItems(items: List<BitChordSongItem>, startIndex: Int, from: String? = null) {
        if (items.isEmpty()) return
        _browse.update { it.copy(playingFrom = from) }
        playQueue(items, startIndex.coerceIn(0, items.lastIndex))
    }

    private var topPicksJob: Job? = null

    fun openTopPick(pick: com.sound.to.haptics.bitchord.data.model.TopPick, label: String) {
        val browseId = pick.browseId
        if (pick.kind == com.sound.to.haptics.bitchord.data.model.TopPickKind.LATEST_RELEASE && browseId != null) {
            openBrowse(browseId, pick.title, pick.images.firstOrNull())
            return
        }
        viewModelScope.launch {
            val songs = withContext(Dispatchers.IO) { com.sound.to.haptics.bitchord.data.TopPicks.queue(pick) }.getOrNull().orEmpty()
            if (songs.isEmpty()) { toast("Couldn't load tracks"); return@launch }
            activeVideoId = null
            playItems(songs.map { it.toItem() }, 0, from = label)
        }
    }

    fun playMood(mood: com.sound.to.haptics.bitchord.data.model.TopPickMood, label: String) =
        openTopPick(com.sound.to.haptics.bitchord.data.TopPicks.moodStation(mood), label)

    fun playCollectionTrack(item: BitChordSongItem) {
        val queue = _browse.value.collectionTracks
        val startIndex = queue.indexOfFirst { it.videoId == item.videoId }.coerceAtLeast(0)
        playQueue(queue, startIndex)
    }

    private val timelinePlayer = com.sound.to.haptics.haptics.timeline.TimelinePlayer(application)

    private fun transientWanted(): Boolean = AppSettings.state.value.hapticEngine == HapticEngine.TRANSIENT

    private fun currentTimeline(videoId: String): com.sound.to.haptics.haptics.timeline.HapticTimeline? =
        com.sound.to.haptics.haptics.timeline.TimelineStore.current(
            cache.fileFor(videoId),
            AppSettings.state.value.transientSource == com.sound.to.haptics.settings.TransientSource.PC,
        )

    private fun isReady(videoId: String): Boolean =
        cache.exists(videoId) && com.sound.to.haptics.haptics.HapticLayout.isContinuousCurrent(cache.fileFor(videoId)) &&
            (!transientWanted() || currentTimeline(videoId) != null)

    private fun deleteTrack(videoId: String) {
        com.sound.to.haptics.haptics.stems.TransientTrack.delete(cache.fileFor(videoId))
        com.sound.to.haptics.haptics.timeline.TimelineStore.delete(cache.fileFor(videoId))
        cache.delete(videoId)
    }

    private fun playQueue(items: List<BitChordSongItem>, startIndex: Int) {
        val start = items.getOrNull(startIndex) ?: items.firstOrNull() ?: return
        val videoId = start.videoId

        if (activeVideoId != null && activeVideoId == videoId && mediaPlayer != null) {
            return
        }
        if (!videoId.isNullOrBlank() && !isReady(videoId)) {
            beginConvertThenPlay(start, items, startIndex)
            return
        }
        startPlayback(items, startIndex)
    }

    private fun startPlayback(items: List<BitChordSongItem>, startIndex: Int) {
        val start = items.getOrNull(startIndex) ?: return
        val ogg = cache.fileFor(start.videoId)
        val timeline = if (transientWanted()) currentTimeline(start.videoId) else null
        _haptics.update { it.copy(transientPlaying = timeline != null) }
        if (!ogg.exists() || ogg.length() == 0L) {
            _connection.update { it.copy(error = "The cached haptic track is missing. Try again to rebuild it.") }
            return
        }
        _browse.update { it.copy(activeVideoId = start.videoId, queue = items, queueVisible = false) }
        noteRecent(start)
        sessionSeen += start.videoId
        activeVideoId = start.videoId
        activeIndex = startIndex
        refreshAutoplay()
        currentItem = start
        lastRequestedItem = start
        lastRequestedQueue = items to startIndex
        releasePlayers()
        val baked = timeline?.let { com.sound.to.haptics.haptics.timeline.TransientBake.current(ogg) }
        if (timeline != null && baked == null && com.sound.to.haptics.haptics.timeline.TransientBake.canBake(ogg)) {
            viewModelScope.launch { com.sound.to.haptics.haptics.timeline.TransientBake.bake(getApplication(), ogg, timeline) }
        }
        try {
            playOggFile(baked ?: ogg, timeline.takeIf { baked == null })
        } catch (e: Exception) {
            Log.w(TAG, "cached haptic track for ${start.videoId} would not open; dropping it", e)
            releasePlayers()
            deleteTrack(start.videoId)
            _connection.update { it.copy(error = "This track's haptic file was damaged. Tap retry to rebuild it.", isPlaying = false) }
        }
    }

    var playingFile: File? = null
        private set

    fun audioSessionId(): Int = runCatching { mediaPlayer?.audioSessionId ?: 0 }.getOrDefault(0)

    private fun playOggFile(ogg: File, timeline: com.sound.to.haptics.haptics.timeline.HapticTimeline? = null) {
        playingFile = ogg
        val ctx = getApplication<Application>().applicationContext
        val btDevice = bluetoothDevice()
        val useBluetoothSplit = btDevice != null && timeline == null

        mediaPlayer = MediaPlayer().apply {
            if (useBluetoothSplit) {
                setAudioAttributes(buildNeutralAudioAttributes())
                setDataSource(ogg.absolutePath)
                btDevice.let { setPreferredDevice(it) }
                setVolume(1.0f, 1.0f)
            } else {
                setAudioAttributes(if (timeline != null) buildNeutralAudioAttributes() else buildHapticAudioAttributes())
                setDataSource(ogg.absolutePath)
                if (timeline == null || _haptics.value.phoneOutputForced) findBuiltInSpeaker()?.let { speaker ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) setPreferredDevice(speaker)
                }
                setVolume(1.0f, 1.0f)
            }
            setOnErrorListener { _, what, extra ->
                _connection.update {
                    it.copy(
                        error = "The haptic track stopped playing (decoder error $what/$extra).",
                        isPlaying = false,
                    )
                }
                releasePlayers()
                true
            }
            setOnCompletionListener { onPlaybackCompleted() }
            prepare()
        }
        hapticOnlyPlayer = null
        splitActive = useBluetoothSplit
        loadLevels(ogg, _connection.value.currentItem?.videoId)
        applySpatialAudio()
        viewModelScope.launch(Dispatchers.IO) { enforceCacheLimit(null) }
        if (useBluetoothSplit) {
            mediaPlayer?.setVolume(0f, 0f)
            attachHapticLeg(ogg)
        }
        runCatching { mediaPlayer?.start() }
            .onFailure { Log.w(TAG, "audio player failed to start", it) }
        val started = mediaPlayer
        if (timeline != null && started != null) timelinePlayer.start(timeline, com.sound.to.haptics.haptics.timeline.PlayerClock(started))
        val item = currentItem
        val duration = mediaPlayer?.duration?.takeIf { it > 0 }?.toLong() ?: item?.durationMs ?: 0L
        _connection.update {
            it.copy(
                isPlaying = true,
                isBuffering = false,
                error = null,
                currentItem = item,
                positionMs = 0L,
                durationMs = duration,
            )
        }
        _haptics.update { it.copy(mode = HapticMode.SYNCED, lastError = null) }
        startProgressTracker()
    }

    private var hapticLegJob: Job? = null

    private fun attachHapticLeg(ogg: File) {
        hapticLegJob?.cancel()
        hapticLegJob = viewModelScope.launch {
            val app = getApplication<Application>()
            val main = mediaPlayer ?: return@launch
            val mutedSince = android.os.SystemClock.elapsedRealtime()
            val hapticOnly = try {
                withTimeoutOrNull(15_000L) { com.sound.to.haptics.haptics.HapticLayout.makeHapticOnly(app, ogg) }
            } finally {
                if (mediaPlayer === main) {
                    runCatching { main.seekTo((main.currentPosition - (android.os.SystemClock.elapsedRealtime() - mutedSince)).toInt().coerceAtLeast(0)) }
                    runCatching { main.setVolume(1f, 1f) }
                }
            }
            if (hapticOnly == null || mediaPlayer !== main || playingFile != ogg || hapticOnlyPlayer != null) return@launch
            val leg = runCatching {
                MediaPlayer().apply {
                    setAudioAttributes(buildHapticAudioAttributes())
                    setDataSource(hapticOnly.absolutePath)
                    findBuiltInSpeaker()?.let { speaker ->
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) setPreferredDevice(speaker)
                    }
                    setOnErrorListener { _, what, extra ->
                        Log.e(TAG, "BitChord haptic leg failed (decoder error $what/$extra)")
                        true
                    }
                    prepare()
                }
            }.onFailure { Log.w(TAG, "haptic leg failed to prepare", it) }.getOrNull() ?: return@launch
            hapticOnlyPlayer = leg
            com.sound.to.haptics.haptics.HapticLegSync.startAligned(main, leg)
            com.sound.to.haptics.haptics.HapticLegSync.follow(main, leg) { mediaPlayer === main && hapticOnlyPlayer === leg }
        }
    }

    private fun buildNeutralAudioAttributes() = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                setHapticChannelsMuted(true)
            }
        }
        .build()

    private fun bluetoothDevice(): AudioDeviceInfo? =
        if (_haptics.value.phoneOutputForced) null else connectedBluetoothDevice()

    private fun connectedBluetoothDevice(): AudioDeviceInfo? = com.sound.to.haptics.BluetoothRoute.mediaDevice(audioManager)

    private fun buildHapticAudioAttributes() = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                setHapticChannelsMuted(false)
            }
        }
        .build()

    private fun findBuiltInSpeaker(): AudioDeviceInfo? =
        audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).firstOrNull {
            it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER ||
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET
        }

    private fun replayForEngine() {
        val player = mediaPlayer ?: return
        val item = currentItem ?: return
        val queue = _browse.value.queue.ifEmpty { listOf(item) }
        val index = queue.indexOfFirst { it.videoId == item.videoId }.coerceAtLeast(0)
        val position = runCatching { player.currentPosition.toLong() }.getOrDefault(0L)
        val wasPlaying = runCatching { player.isPlaying }.getOrDefault(false)
        if (isReady(item.videoId)) {
            startPlayback(queue, index)
            seekTo(position)
            if (!wasPlaying) mediaPlayer?.let { if (it.isPlaying) togglePlayPause() }
        } else {
            releasePlayers()
            _connection.update { it.copy(isPlaying = false) }
            beginConvertThenPlay(item, queue, index)
        }
    }

    private fun releasePlayers() {
        timelinePlayer.stop()
        hapticLegJob?.cancel()
        progressJob?.cancel()
        mainHandler.removeCallbacksAndMessages(null)
        try { mediaPlayer?.release() } catch (_: Exception) {}
        mediaPlayer = null
        try { hapticOnlyPlayer?.release() } catch (_: Exception) {}
        hapticOnlyPlayer = null
    }

    fun cancelConvert() {
        convertJob?.cancel()
        convertJob = null
        _convert.value = ConvertState()
    }

    private var likedDownloadJob: Job? = null
    private var likedForDownload: List<BitChordSongItem> = emptyList()

    private fun startLikedDownloads() {
        likedDownloadJob?.cancel()
        if (!AppSettings.state.value.downloadLikedSongs || likedForDownload.isEmpty()) return
        val songs = likedForDownload
        likedDownloadJob = viewModelScope.launch {
            val app = getApplication<Application>()
            for (song in songs) {
                val id = song.videoId.takeIf { it.isNotBlank() } ?: continue
                if (cache.exists(id)) continue
                if (!AppSettings.state.value.downloadLikedSongs || convertJob?.isActive == true) break
                if (AppSettings.state.value.wifiOnlyDownloads && onMeteredNetwork()) break
                try {
                    innerTubeReady.join()
                    val downloaded = downloadAndEncode(app, song, forDownload = true)
                    cleanupQuietly(downloaded, File(app.cacheDir, "${downloaded.name}.tmp"))
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "liked download failed for $id", e)
                }
            }
        }
    }

    private fun beginConvertThenPlay(head: BitChordSongItem, items: List<BitChordSongItem>, startIndex: Int) {
        likedDownloadJob?.cancel()
        val videoId = head.videoId
        lastRequestedItem = head
        lastRequestedQueue = items to startIndex
        val previous = convertJob
        previous?.cancel()
        lateinit var self: Job
        fun current() = convertJob === self
        self = viewModelScope.launch {
            previous?.join()
            val app = getApplication<Application>()
            try {
                app.cacheDir.listFiles { _, name ->
                    name.startsWith("bitchord_analyze_") || name.startsWith("bitchord_dl_")
                }?.forEach { runCatching { it.delete() } }
                withTimeout(CONVERT_TIMEOUT_MS) {
                    convertThenPlay(head, items, startIndex, app, videoId)
                }

                if (!current()) return@launch
                _convert.value = ConvertState()
                if (!cache.exists(videoId)) {
                    reportUnplayable("This track couldn't be prepared for playback. Check your connection and tap retry.")
                    return@launch
                }
                if (!isReady(videoId)) {
                    reportUnplayable("Transient haptics couldn't be prepared for this track. Tap retry, or switch to Continuous.")
                    return@launch
                }
                startPlayback(items, startIndex)
            } catch (e: com.sound.to.haptics.haptics.timeline.PcLink.Unavailable) {
                if (!current()) return@launch
                _convert.value = ConvertState()
                com.sound.to.haptics.haptics.timeline.PcPrompt.ask { beginConvertThenPlay(head, items, startIndex) }
            } catch (e: com.sound.to.haptics.haptics.timeline.PcLink.PcException) {
                if (!current()) return@launch
                _convert.value = ConvertState()
                reportUnplayable(e.message ?: "The PC couldn't convert this track. Tap retry.")
            } catch (e: WifiOnlyException) {
                if (!current()) return@launch
                _convert.value = ConvertState()
                reportUnplayable("This song isn't on your phone yet and downloads are set to Wi-Fi only. Connect to Wi-Fi, or turn it off in Settings › Downloads.")
            } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
                Log.w(TAG, "conversion timed out for $videoId", e)
                if (!current()) return@launch
                _convert.value = ConvertState()
                reportUnplayable("This track couldn't be prepared — it timed out or the network dropped. Tap retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "conversion failed for $videoId", e)
                if (!current()) return@launch
                _convert.value = ConvertState()
                reportUnplayable("This track couldn't be prepared for playback. Tap retry.")
            }
        }
        convertJob = self
    }

    private fun reportUnplayable(message: String) {
        _connection.update { it.copy(error = message, isPlaying = false) }
        _haptics.update { it.copy(mode = HapticMode.IDLE, lastError = message) }
        releasePlayers()
    }

    private suspend fun convertThenPlay(
        head: BitChordSongItem,
        items: List<BitChordSongItem>,
        startIndex: Int,
        app: Application,
        videoId: String,
    ) {
            if (cache.exists(videoId)) {
                val cached = cache.fileFor(videoId)
                if (!com.sound.to.haptics.haptics.HapticLayout.isContinuousCurrent(cached)) {
                    _convert.update {
                        ConvertState(trackId = videoId, title = head.title, artist = head.artist, thumbnailUrl = head.thumbnailUrl, stage = ConvertStage.DOWNLOADING, progress = 0.05f)
                    }
                    if (!com.sound.to.haptics.haptics.HapticLayout.upgradeContinuous(cached)) {
                        deleteTrack(videoId)
                        return convertThenPlay(head, items, startIndex, app, videoId)
                    }
                }
                if (!transientWanted() || isReady(videoId)) return
                _convert.update {
                    ConvertState(trackId = videoId, title = head.title, artist = head.artist, thumbnailUrl = head.thumbnailUrl, stage = ConvertStage.DETECTING, progress = 0.05f)
                }
                buildTimeline(app, videoId)
                return
            }
            if (AppSettings.state.value.wifiOnlyDownloads && onMeteredNetwork()) throw WifiOnlyException()
            innerTubeReady.join()
            _convert.update {
                ConvertState(
                    trackId = videoId,
                    title = head.title,
                    artist = head.artist,
                    thumbnailUrl = head.thumbnailUrl,
                    stage = ConvertStage.DOWNLOADING,
                    progress = 0.05f,
                )
            }

            val downloaded = downloadAndEncode(app, head, forDownload = AppSettings.state.value.exportDownloads) {
                _convert.update { it.copy(stage = ConvertStage.BUILDING, progress = 0.55f) }
            }
            try {
                if (transientWanted()) buildTimeline(app, videoId)
                if (AppSettings.state.value.exportDownloads) exportToMusic(app, head, cache.fileFor(videoId))
            } finally {
                cleanupQuietly(downloaded, File(app.cacheDir, "${downloaded.name}.tmp"))
            }
    }

    private suspend fun downloadAndEncode(app: Application, song: BitChordSongItem, forDownload: Boolean, onBuilding: () -> Unit = {}): File {
        val videoId = song.videoId
        val stem = "bitchord_dl_${videoId.filter(Char::isLetterOrDigit).takeLast(32)}_${System.nanoTime()}"
        val remote = com.sound.to.haptics.bitchord.data.remote.MusicServers.isRemoteTrack(videoId)
        val fromSource = if (remote) null else com.sound.to.haptics.bitchord.data.sources.SourcePlayback.fetch(
            dir = app.cacheDir,
            stem = stem,
            title = song.title,
            artist = song.artist,
            durationMs = song.durationMs,
            ceilingKbps = downloadCeilingKbps(),
            forDownload = forDownload,
            budgetMs = if (forDownload) {
                com.sound.to.haptics.bitchord.data.sources.SourcePlayback.DOWNLOAD_BUDGET_MS
            } else {
                com.sound.to.haptics.bitchord.data.sources.SourcePlayback.PLAY_BUDGET_MS
            },
        )
        if (fromSource != null) {
            try {
                val encoded = encodeDownloaded(app, videoId, fromSource.file, onBuilding)
                formatPrefs.edit().putString(videoId, "${fromSource.format.summary} · ${fromSource.source}").apply()
                com.sound.to.haptics.bitchord.data.NerdStats.onSourceStream(videoId, fromSource.format, fromSource.source)
                return encoded
            } catch (e: CancellationException) {
                fromSource.file.delete()
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "${fromSource.source} file for $videoId did not convert, using YouTube Music", e)
            }
        }
        var dlAudio: File? = null
        try {
            if (remote) {
                dlAudio = com.sound.to.haptics.bitchord.data.remote.MusicServers.download(videoId, app.cacheDir, stem)
            } else {
                val stream = withContext(Dispatchers.IO) {
                    StreamResolver.resolveForDownload(videoId, maxKbps = downloadCeilingKbps(), requireM4a = false)
                }
                val rawExt = stream.downloadExtension.lowercase().ifBlank { "webm" }
                rememberFormat(videoId, stream.mimeType, stream.kbps)
                dlAudio = File(app.cacheDir, "$stem.$rawExt")
                val url = stream.url
                if (url.isBlank()) throw IllegalStateException("download resolution returned nothing")
                val headers = StreamResolver.mediaHeadersFor(url)
                val spool = File(app.cacheDir, "${dlAudio.name}.tmp")
                val written = withContext(Dispatchers.IO) { downloadWithHeaders(url, headers, spool, dlAudio) }
                if (!written) throw IllegalStateException("download produced no bytes")
            }
        } catch (e: CancellationException) {
            dlAudio?.let { cleanupQuietly(it, File(app.cacheDir, "${it.name}.tmp")) }
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "download step failed for $videoId", e)
            dlAudio?.let { cleanupQuietly(it, File(app.cacheDir, "${it.name}.tmp")) }
            throw IllegalStateException("The track couldn't be downloaded: ${e.message ?: e.javaClass.simpleName}", e)
        }
        return encodeDownloaded(app, videoId, dlAudio, onBuilding)
    }

    private suspend fun encodeDownloaded(app: Application, videoId: String, downloaded: File, onBuilding: () -> Unit): File {
        onBuilding()

        val finalOgg = cache.fileFor(videoId)
        val partOgg = File(finalOgg.parentFile, finalOgg.name + ".part.ogg")
        val encoded = try {
            encodeHapticOgg(downloaded, partOgg) && partOgg.length() > 0 && (finalOgg.delete() || !finalOgg.exists()) && partOgg.renameTo(finalOgg)
        } finally {
            partOgg.delete()
        }
        if (!encoded) {
            Log.w(TAG, "haptic OGG encode failed for $videoId")
            cleanupQuietly(downloaded, File(app.cacheDir, "${downloaded.name}.tmp"))
            throw IllegalStateException("The downloaded track couldn't be converted to a haptic file.")
        }
        val validation = withContext(Dispatchers.IO) {
            runCatching { HapticOggValidator.validate(cache.fileFor(videoId)) }.getOrNull()
        }
        if (validation == null || !validation.valid) {
            cleanupQuietly(downloaded, File(app.cacheDir, "${downloaded.name}.tmp"))
            cache.delete(videoId)
            throw IllegalStateException("Converted haptic OGG validation failed: ${validation?.reason ?: "unknown"}")
        }
        return downloaded
    }

    private suspend fun buildTimeline(app: Application, videoId: String) {
        val start = _convert.value.progress
        com.sound.to.haptics.haptics.timeline.PcLink.buildTimeline(app, cache.fileFor(videoId)) { stage, p ->
            val (next, base, span) = when (stage) {
                null -> Triple(ConvertStage.DETECTING, 0f, 1f)
                com.sound.to.haptics.haptics.timeline.PcLink.Stage.SENDING -> Triple(ConvertStage.SENDING_TO_PC, 0f, 0.3f)
                com.sound.to.haptics.haptics.timeline.PcLink.Stage.RECEIVING -> Triple(ConvertStage.RECEIVING_FROM_PC, 0.3f, 0.7f)
            }
            _convert.update { it.copy(stage = next, progress = start + (1f - start) * (base + span * p)) }
        }
    }

    private suspend fun encodeHapticOgg(source: File, output: File): Boolean = withContext(Dispatchers.Default) {
        val cmd = "-y -i \"${source.absolutePath}\" -vn -filter_complex \"${com.sound.to.haptics.haptics.HapticLayout.CONTINUOUS_GRAPH}\" " +
            "-map \"[out]\" -map_metadata 0 -ar 44100 -c:a libvorbis -q:a 10 " +
            "${com.sound.to.haptics.haptics.HapticLayout.CONTINUOUS_TAG_ARGS} " +
            "-metadata title=\"Sound To Haptics\" -shortest \"${output.absolutePath}\""
        runFfmpeg(cmd)
    }

    private suspend fun runFfmpeg(cmd: String): Boolean {
        val done = kotlinx.coroutines.CompletableDeferred<Boolean>()
        val session = com.arthenica.ffmpegkit.FFmpegKit.executeAsync(cmd) { result ->
            done.complete(com.arthenica.ffmpegkit.ReturnCode.isSuccess(result.returnCode))
        }
        return try {
            done.await()
        } catch (e: CancellationException) {
            runCatching { session.cancel() }
            kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) { withTimeoutOrNull(10_000L) { done.await() } }
            throw e
        }
    }

    private fun downloadWithHeaders(url: String, headers: Map<String, String>, spool: File, dest: File): Boolean = try {
        val parsed = url.toHttpUrlOrNull()
        val total = parsed?.queryParameter("clen")?.toLongOrNull()
        val rangeBytes = minOf(
            DOWNLOAD_CHUNK_BYTES,
            PlayerClient.rangeBytesFor(url),
        )
        val client = Http.client.newBuilder()
            .callTimeout(45, TimeUnit.SECONDS)
            .build()
        Log.w(
            TAG,
            "download GET host=${parsed?.host} client=${parsed?.queryParameter("c")} " +
                "cver=${parsed?.queryParameter("cver")} clen=$total rangeBytes=$rangeBytes",
        )
        var written = 0L
        var failed = false
        FileOutputStream(spool).use { outs ->
            do {
                val before = written
                val start = written
                val end = if (total != null) minOf(total, start + rangeBytes) else Long.MAX_VALUE
                val req = Request.Builder().url(url).apply {
                    headers.forEach { (name, value) -> header(name, value) }
                    if (end != Long.MAX_VALUE) header("Range", "bytes=$start-${end - 1}")
                }.get().build()
                client.newCall(req).execute().use { response ->
                    if (!response.isSuccessful) {
                        Log.w(TAG, "download failed: HTTP ${response.code} ${response.message} url=${url.take(140)}")
                        failed = true
                        return@use
                    }
                    val type = response.header("Content-Type")

                    if (type != null && (type.startsWith("text/") || type.startsWith("application/json") || type.contains("html"))) {
                        Log.w(TAG, "download refused: content-type=$type url=${url.take(140)}")
                        failed = true
                        return@use
                    }
                    response.body.byteStream().use { ins ->
                        val buf = ByteArray(1 shl 16)
                        while (true) {
                            val n = ins.read(buf)
                            if (n <= 0) break
                            outs.write(buf, 0, n)
                            written += n
                        }
                    }
                    Log.w(TAG, "download chunk ok: type=$type bytes=$written")
                }
                if (failed) break
                if (written == before) {
                    Log.w(TAG, "download stalled at $written bytes: no content-length progress")
                    failed = true
                }
            } while (total == null || written < total)
        }
        if (failed || written <= 0L) {
            spool.delete()
            false
        } else {
            spool.renameTo(dest)
            val ok = dest.exists() && dest.length() > 0
            Log.w(TAG, "download done: bytes=${dest.length()} ok=$ok")
            ok
        }
    } catch (e: Exception) {
        Log.w(TAG, "download threw: ${e.javaClass.simpleName}: ${e.message}")
        spool.delete()
        false
    }

    private fun onMeteredNetwork(): Boolean =
        (getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager)?.isActiveNetworkMetered ?: false

    private class WifiOnlyException : IllegalStateException("Wi-Fi only")

    private suspend fun exportToMusic(app: Application, song: BitChordSongItem, ogg: File) = withContext(Dispatchers.IO) {
        runCatching {
            val name = "${song.artist} - ${song.title}".map { if (it in "\\/:*?\"<>|") '_' else it }.joinToString("").take(120) + ".ogg"
            val values = android.content.ContentValues().apply {
                put(android.provider.MediaStore.Audio.Media.DISPLAY_NAME, name)
                put(android.provider.MediaStore.Audio.Media.MIME_TYPE, "audio/ogg")
                put(android.provider.MediaStore.Audio.Media.TITLE, song.title)
                put(android.provider.MediaStore.Audio.Media.ARTIST, song.artist)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(android.provider.MediaStore.Audio.Media.RELATIVE_PATH, "Music/Sound To Haptics")
                    put(android.provider.MediaStore.Audio.Media.IS_PENDING, 1)
                }
            }
            val resolver = app.contentResolver
            val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                android.provider.MediaStore.Audio.Media.getContentUri(android.provider.MediaStore.VOLUME_EXTERNAL_PRIMARY)
            } else {
                android.provider.MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            }
            val uri = resolver.insert(collection, values) ?: return@runCatching
            resolver.openOutputStream(uri)?.use { out -> ogg.inputStream().use { it.copyTo(out) } }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                resolver.update(uri, android.content.ContentValues().apply { put(android.provider.MediaStore.Audio.Media.IS_PENDING, 0) }, null, null)
            }
        }.onFailure { Log.w(TAG, "export to Music failed", it) }
    }

    private fun downloadCeilingKbps(): Int {
        val metered = onMeteredNetwork()
        val settings = AppSettings.state.value
        com.sound.to.haptics.settings.AudioQuality.entries.getOrNull(settings.downloadQuality)?.let { return it.maxKbps }
        return (if (metered) settings.audioQualityMobile else settings.audioQualityWifi).maxKbps
    }

    private fun cleanupQuietly(vararg files: File) {
        files.forEach { runCatching { it.delete() } }
    }

    fun retryPlayback() {
        _connection.update { it.copy(error = null) }
        val (items, index) = lastRequestedQueue ?: run { lastRequestedItem?.let(::playTrack); return }
        playQueue(items, index)
    }

    fun togglePlayPause() {
        val p = mediaPlayer
        if (p == null) {
            val item = currentItem ?: return
            val queue = _browse.value.queue
            val index = queue.indexOfFirst { it.videoId == item.videoId }.coerceAtLeast(0)
            playQueue(queue.ifEmpty { listOf(item) }, index)
            return
        }
        if (p.isPlaying) {
            p.pause()
            com.sound.to.haptics.haptics.HapticLegSync.pauseIfPlaying(hapticOnlyPlayer)
            _connection.update { it.copy(isPlaying = false) }
        } else {
            p.start()
            hapticOnlyPlayer?.let { if (!it.isPlaying) runCatching { it.start() } }
            startProgressTracker()
            _connection.update { it.copy(isPlaying = true, error = null) }
        }
    }

    fun skipNext() {
        skipTrack(direction = 1)
    }

    fun skipPrevious() {
        val position = mediaPlayer?.currentPosition?.toLong() ?: _connection.value.positionMs
        if (position > 3_000L) {
            seekTo(0)
            return
        }
        skipTrack(direction = -1)
    }

    private fun skipTrack(direction: Int): Boolean {
        val queue = _browse.value.queue
        val index = queue.indexOfFirst { it.videoId == activeVideoId }
        if (index < 0) return false
        var raw = if (direction > 0) index + 1 else index - 1
        if (raw !in queue.indices) {
            if (direction < 0) return false
            raw = nextIndexAfterEnd() ?: return false
        }
        return startOrConvert(_browse.value.queue, raw)
    }

    private fun nextIndexAfterEnd(): Int? {
        val b = _browse.value
        if (activeIndex + 1 in b.queue.indices) return activeIndex + 1
        if (b.repeatMode == com.sound.to.haptics.bitchord.playback.RepeatModes.ALL && b.queue.isNotEmpty()) return 0
        if (b.autoplay && b.autoplayTracks.isNotEmpty()) {
            _browse.update { it.copy(queue = it.queue + it.autoplayTracks, autoplayTracks = emptyList()) }
            return activeIndex + 1
        }
        return null
    }

    private var autoplaySeed: String? = null
    private val sessionSeen = java.util.Collections.synchronizedSet(LinkedHashSet<String>())
    private var autoplayJob: Job? = null

    private fun refreshAutoplay() {
        val b = _browse.value
        val seed = activeVideoId ?: return
        if (!b.autoplay || activeIndex < b.queue.size - 2 || seed == autoplaySeed) return
        autoplaySeed = seed
        autoplayJob?.cancel()
        autoplayJob = viewModelScope.launch {
            val radio = withContext(Dispatchers.IO) { YtMusicRepository.radio(seed) }.getOrNull().orEmpty()
            val queued = _browse.value.queue.map { it.videoId }.toSet()
            val noRepeats = AppSettings.state.value.dontRepeatSuggestions
            val picks = radio.map { it.toItem() }
                .filter { it.videoId.isNotBlank() && it.videoId !in queued && !(noRepeats && it.videoId in sessionSeen) }
                .distinctBy { it.videoId }
                .take(25)
            sessionSeen += picks.map { it.videoId }
            _browse.update { it.copy(autoplayTracks = picks) }
        }
    }

    fun toggleAutoplay() {
        val on = !_browse.value.autoplay
        com.sound.to.haptics.bitchord.playback.PlayerPrefs.setAutoplay(on)
        _browse.update { it.copy(autoplay = on, autoplayTracks = if (on) it.autoplayTracks else emptyList()) }
        autoplaySeed = null
        if (on) refreshAutoplay()
    }

    fun cycleRepeat() {
        val next = when (_browse.value.repeatMode) {
            com.sound.to.haptics.bitchord.playback.RepeatModes.OFF -> com.sound.to.haptics.bitchord.playback.RepeatModes.ALL
            com.sound.to.haptics.bitchord.playback.RepeatModes.ALL -> com.sound.to.haptics.bitchord.playback.RepeatModes.ONE
            else -> com.sound.to.haptics.bitchord.playback.RepeatModes.OFF
        }
        _browse.update { it.copy(repeatMode = next) }
    }

    private var unshuffled: List<BitChordSongItem>? = null

    fun toggleShuffle() {
        val b = _browse.value
        val queue = b.queue
        if (!b.shuffle) {
            unshuffled = queue
            val head = queue.take(activeIndex + 1)
            val rest = queue.drop(activeIndex + 1).shuffled()
            _browse.update { it.copy(queue = head + rest, shuffle = true) }
        } else {
            val original = unshuffled.orEmpty()
            unshuffled = null
            val playing = queue.getOrNull(activeIndex)
            val ordered = original.filter { o -> queue.any { it.videoId == o.videoId } } +
                queue.filter { q -> original.none { it.videoId == q.videoId } }
            val index = playing?.let { p -> ordered.indexOfFirst { it.videoId == p.videoId } } ?: -1
            if (index >= 0) activeIndex = index
            _browse.update { it.copy(queue = ordered, shuffle = false) }
        }
    }

    fun playNext(item: BitChordSongItem) {
        val queue = _browse.value.queue
        if (activeVideoId == null || queue.isEmpty()) { playItems(listOf(item), 0); return }
        val at = (activeIndex + 1).coerceIn(0, queue.size)
        _browse.update { it.copy(queue = queue.toMutableList().apply { add(at, item) }) }
        toast("Playing next")
    }

    fun addToQueue(item: BitChordSongItem) {
        val queue = _browse.value.queue
        if (activeVideoId == null || queue.isEmpty()) { playItems(listOf(item), 0); return }
        _browse.update { it.copy(queue = queue + item) }
        toast("Added to queue")
    }

    fun removeFromQueue(index: Int) {
        val queue = _browse.value.queue
        if (index !in queue.indices) return
        if (index == activeIndex) {
            val rest = queue.toMutableList().apply { removeAt(index) }
            if (rest.isEmpty()) {
                releasePlayers()
                activeVideoId = null; activeIndex = -1; currentItem = null
                _browse.update { it.copy(queue = emptyList(), activeVideoId = null) }
                _connection.update { it.copy(isPlaying = false, positionMs = 0L, currentItem = null) }
                return
            }
            _browse.update { it.copy(queue = rest) }
            startOrConvert(rest, index.coerceAtMost(rest.lastIndex))
            return
        }
        if (index < activeIndex) activeIndex -= 1
        _browse.update { it.copy(queue = queue.toMutableList().apply { removeAt(index) }) }
    }

    fun removeAutoplay(index: Int) {
        _browse.update { b -> b.copy(autoplayTracks = b.autoplayTracks.toMutableList().apply { if (index in indices) removeAt(index) }) }
    }

    fun moveAutoplay(from: Int, to: Int) {
        _browse.update { b ->
            val list = b.autoplayTracks
            if (from !in list.indices || to !in list.indices) b else b.copy(autoplayTracks = list.toMutableList().apply { add(to, removeAt(from)) })
        }
    }

    fun playAutoplay(index: Int) {
        val b = _browse.value
        if (index !in b.autoplayTracks.indices) return
        val moved = b.autoplayTracks.take(index + 1)
        val queue = b.queue + moved
        _browse.update { it.copy(queue = queue, autoplayTracks = it.autoplayTracks.drop(index + 1)) }
        startOrConvert(queue, queue.lastIndex)
    }

    fun loadPlaylists() {
        if (!isSignedIn()) return
        viewModelScope.launch {
            val list = withContext(Dispatchers.IO) { YtMusicRepository.userPlaylists() }.getOrNull() ?: return@launch
            _browse.update { it.copy(playlists = list.map { p -> p.toItem() }) }
        }
    }

    fun addToPlaylist(playlist: BitChordPlaylistItem, item: BitChordSongItem) {
        viewModelScope.launch {
            val id = playlist.id.removePrefix("VL")
            val ok = withContext(Dispatchers.IO) { YtMusicRepository.addToPlaylist(id, listOf(item.videoId)) }.isSuccess
            toast(if (ok) "Added to ${playlist.name}" else "Couldn't add to ${playlist.name}")
        }
    }

    private val linksCache = java.util.concurrent.ConcurrentHashMap<String, com.sound.to.haptics.bitchord.data.model.Song>()
    private val artistCache = java.util.Collections.synchronizedMap(
        object : LinkedHashMap<String, com.sound.to.haptics.bitchord.data.model.ArtistPage>(ARTIST_CACHE_SIZE, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, com.sound.to.haptics.bitchord.data.model.ArtistPage>) = size > ARTIST_CACHE_SIZE
        },
    )
    private val artistComplete = java.util.Collections.synchronizedSet(HashSet<String>())

    suspend fun trackLinks(videoId: String): com.sound.to.haptics.bitchord.data.model.Song? {
        linksCache[videoId]?.let { return it }
        return withContext(Dispatchers.IO) { YtMusicRepository.trackLinks(videoId).getOrNull() }?.also { linksCache[videoId] = it }
    }

    private fun prefetchArtistFor(videoId: String) {
        viewModelScope.launch {
            val artistId = trackLinks(videoId)?.artistId ?: return@launch
            if (artistCache.containsKey(artistId)) return@launch
            withContext(Dispatchers.IO) { YtMusicRepository.artistLanding(artistId) }.getOrNull()?.let { artistCache.putIfAbsent(artistId, it) }
        }
    }

    fun openBrowse(browseId: String, title: String, thumbnailUrl: String?) {
        if (browseId.startsWith("UC")) { openArtist(browseId, title); return }
        openCollection(BitChordPlaylistItem(id = browseId, name = title, thumbnailUrl = thumbnailUrl, subtitle = ""), withVLPrefix = false)
    }

    private var artistJob: Job? = null

    fun openArtist(browseId: String, name: String) {
        artistJob?.cancel()
        val cached = artistCache[browseId]
        _browse.update { it.copy(selectedArtist = ArtistUi(browseId, cached?.name ?: name, page = cached, loading = cached == null), artistOnTop = true) }
        if (cached != null && browseId in artistComplete) return
        fun show(page: com.sound.to.haptics.bitchord.data.model.ArtistPage?) = _browse.update { b ->
            if (b.selectedArtist?.browseId != browseId) b
            else b.copy(selectedArtist = b.selectedArtist.copy(page = page ?: b.selectedArtist.page, loading = false, name = page?.name ?: b.selectedArtist.name))
        }
        artistJob = viewModelScope.launch {
            val full = async(Dispatchers.IO) { YtMusicRepository.artistPage(browseId).getOrNull() }
            if (cached == null) {
                withContext(Dispatchers.IO) { YtMusicRepository.artistLanding(browseId) }.getOrNull()?.let { landing ->
                    if (!full.isCompleted) show(landing)
                }
            }
            val page = full.await()
            if (page != null) {
                artistCache[browseId] = page
                artistComplete += browseId
            }
            show(page)
        }
    }

    fun toggleArtistSubscription() {
        val artist = _browse.value.selectedArtist ?: return
        val subscription = artist.page?.subscription ?: return
        val next = !subscription.subscribed
        fun mark(on: Boolean) = _browse.update { b ->
            b.copy(selectedArtist = b.selectedArtist?.let { a -> a.copy(page = a.page?.copy(subscription = subscription.copy(subscribed = on))) })
        }
        mark(next)
        viewModelScope.launch {
            runCatching { com.sound.to.haptics.bitchord.data.innertube.Innertube.setSubscribed(subscription.channelId, next) }
                .onFailure {
                    mark(!next)
                    toast(if (isSignedIn()) "Couldn't update the subscription" else "Sign in to subscribe")
                }
        }
    }

    fun closeArtist() {
        artistJob?.cancel()
        _browse.update { it.copy(selectedArtist = null, artistOnTop = false) }
    }

    fun isSaved(videoId: String): Boolean = cache.exists(videoId)

    fun deleteSaved(videoId: String) {
        deleteTrack(videoId)
        toast("Removed from this phone")
    }

    private fun noteRecent(item: BitChordSongItem) {
        if (item.videoId.isBlank()) return
        localRecents = (listOf(item) + localRecents.filter { it.videoId != item.videoId }).take(RECENTS_LIMIT)
        _browse.update { b -> b.copy(recentlyPlayed = (listOf(item) + b.recentlyPlayed.filter { it.videoId != item.videoId }).take(RECENTS_LIMIT)) }
        val arr = org.json.JSONArray()
        localRecents.forEach {
            arr.put(
                org.json.JSONObject()
                    .put("id", it.videoId)
                    .put("title", it.title)
                    .put("artist", it.artist)
                    .put("thumb", it.thumbnailUrl.orEmpty())
                    .put("duration", it.durationMs),
            )
        }
        recentPrefs.edit().putString("items", arr.toString()).apply()
    }


    private fun rememberFormat(videoId: String, mimeType: String, kbps: Int) {
        val codec = com.sound.to.haptics.bitchord.data.NerdStats.codecLabel(mimeType) ?: return
        formatPrefs.edit().putString(videoId, if (kbps > 0) "$codec · $kbps kbps" else codec).apply()
    }

    fun formatLabel(videoId: String): String? = formatPrefs.getString(videoId, null)?.takeIf { cache.exists(videoId) }

    fun togglePin(id: String) {
        val next = if (id in _pinned.value) _pinned.value - id else _pinned.value + id
        _pinned.value = next
        pinPrefs.edit().putStringSet("ids", next).apply()
        toast(if (id in next) "Pinned" else "Unpinned")
    }

    fun playNextAll(items: List<BitChordSongItem>) {
        if (items.isEmpty()) return
        val queue = _browse.value.queue
        if (activeVideoId == null || queue.isEmpty()) { playItems(items, 0); return }
        val at = (activeIndex + 1).coerceIn(0, queue.size)
        _browse.update { it.copy(queue = queue.toMutableList().apply { addAll(at, items) }) }
        toast("Playing next")
    }

    fun addAllToQueue(items: List<BitChordSongItem>) {
        if (items.isEmpty()) return
        val queue = _browse.value.queue
        if (activeVideoId == null || queue.isEmpty()) { playItems(items, 0); return }
        _browse.update { it.copy(queue = queue + items) }
        toast("Added to queue")
    }

    fun savedCount(items: List<BitChordSongItem>): Int = items.count { it.videoId.isNotBlank() && cache.exists(it.videoId) }

    private var playlistDownloadJob: Job? = null

    private val _downloadingPlaylist = MutableStateFlow<String?>(null)
    val downloadingPlaylist: StateFlow<String?> = _downloadingPlaylist.asStateFlow()

    fun cancelDownloadAll() {
        playlistDownloadJob?.cancel()
    }

    fun downloadAll(id: String, name: String, items: List<BitChordSongItem>) {
        if (playlistDownloadJob?.isActive == true) { toast("A playlist is already downloading"); return }
        val pending = items.filter { it.videoId.isNotBlank() && !cache.exists(it.videoId) }.distinctBy { it.videoId }
        if (pending.isEmpty()) { toast("Everything here is already downloaded"); return }
        if (AppSettings.state.value.wifiOnlyDownloads && onMeteredNetwork()) { toast("Downloads are set to Wi-Fi only"); return }
        val app = getApplication<Application>()
        toast("Downloading ${pending.size} songs")
        _downloadingPlaylist.value = id
        PlaylistDownloadService.onCancel = ::cancelDownloadAll
        playlistDownloadJob = viewModelScope.launch {
            var saved = 0
            try {
                pending.forEachIndexed { index, song ->
                    val step = "${index + 1} of ${pending.size} · ${song.title}"
                    PlaylistDownloadService.progress(app, "Downloading $name", step, index, pending.size)
                    try {
                        innerTubeReady.join()
                        val downloaded = downloadAndEncode(app, song, forDownload = true) {
                            PlaylistDownloadService.progress(app, "Converting to haptics · $name", step, index, pending.size)
                        }
                        cleanupQuietly(downloaded, File(app.cacheDir, "${downloaded.name}.tmp"))
                        saved++
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w(TAG, "playlist download failed for ${song.videoId}", e)
                    }
                }
                val failed = pending.size - saved
                PlaylistDownloadService.finish(app, "$name downloaded", if (failed == 0) "$saved songs ready with haptics" else "$saved songs ready · $failed couldn't be downloaded")
            } catch (e: CancellationException) {
                PlaylistDownloadService.finish(app, "$name download stopped", "$saved of ${pending.size} songs saved")
                throw e
            } finally {
                _downloadingPlaylist.value = null
            }
        }
    }

    fun deleteSavedAll(items: List<BitChordSongItem>) {
        val saved = items.filter { it.videoId.isNotBlank() && cache.exists(it.videoId) && it.videoId != activeVideoId }
        saved.forEach { deleteTrack(it.videoId) }
        toast(if (saved.size == 1) "Removed 1 song from this phone" else "Removed ${saved.size} songs from this phone")
    }

    private fun toast(text: String) {
        android.widget.Toast.makeText(appContext, text, android.widget.Toast.LENGTH_SHORT).show()
    }

    private fun startOrConvert(queue: List<BitChordSongItem>, index: Int): Boolean {
        val track = queue.getOrNull(index) ?: return false
        if (track.videoId.isBlank()) return false
        if (isReady(track.videoId)) {
            startPlayback(queue, index)
            return true
        }
        return convertForTransition(track)
    }

    private var seekGeneration = 0L

    fun seekTo(positionMs: Long) {
        val duration = mediaPlayer?.duration?.takeIf { it > 0 }?.toLong()
            ?: _connection.value.durationMs.takeIf { it > 0 }
        val clamped = if (duration != null) positionMs.coerceIn(0L, duration) else positionMs.coerceAtLeast(0L)
        seekGeneration += 1
        val generation = seekGeneration
        val player = mediaPlayer
        if (player == null) {
            _connection.update { it.copy(positionMs = clamped) }
            return
        }
        try {
            player.setOnSeekCompleteListener { audio ->
                if (generation != seekGeneration) {
                    audio.setOnSeekCompleteListener(null)
                    return@setOnSeekCompleteListener
                }
                val actual = audio.currentPosition
                try {
                    hapticOnlyPlayer?.let { leg -> viewModelScope.launch { com.sound.to.haptics.haptics.HapticLegSync.startAligned(audio, leg) } }
                } catch (e: Exception) {
                    Log.w(TAG, "seekTo haptic leg failed", e)
                }
                audio.setOnSeekCompleteListener(null)
            }
            player.seekTo(clamped.toInt())
        } catch (e: Exception) {
            Log.w(TAG, "seekTo audio failed", e)
            try {
                hapticOnlyPlayer?.let { leg -> viewModelScope.launch { com.sound.to.haptics.haptics.HapticLegSync.startAligned(player, leg) } }
            } catch (e2: Exception) {
                Log.w(TAG, "seekTo haptic leg failed", e2)
            }
        }
        _connection.update { it.copy(positionMs = clamped) }
    }

    fun skipForward() = seekTo((_connection.value.positionMs + 10_000L).coerceAtMost(_connection.value.durationMs))

    fun skipBackward() = seekTo((_connection.value.positionMs - 10_000L).coerceAtLeast(0L))

    fun toggleQueue() {
        _browse.update { it.copy(queueVisible = !it.queueVisible) }
    }

    fun seekToQueueItem(index: Int) {
        val queue = _browse.value.queue
        if (index < 0 || index >= queue.size) return
        if (index == activeIndex) {
            seekTo(0)
            return
        }
        startOrConvert(queue, index)
    }

    private fun convertForTransition(track: BitChordSongItem): Boolean {
        val videoId = track.videoId
        if (videoId.isNullOrBlank() || isReady(videoId)) return false
        val queue = _browse.value.queue
        val index = queue.indexOfFirst { it.videoId == videoId }
        if (index < 0) return false
        releasePlayers()
        beginConvertThenPlay(track, queue, index)
        return true
    }

    @Suppress("DEPRECATION")
    private var virtualizer: android.media.audiofx.Virtualizer? = null

    @Suppress("DEPRECATION")
    private fun applySpatialAudio() {
        runCatching { virtualizer?.release() }
        virtualizer = null
        if (!AppSettings.state.value.spatialAudio) return
        val session = mediaPlayer?.audioSessionId ?: return
        virtualizer = runCatching {
            android.media.audiofx.Virtualizer(0, session).apply {
                if (strengthSupported) setStrength(SPATIAL_STRENGTH)
                enabled = true
            }
        }.getOrNull()
    }

    private fun enforceCacheLimit(keep: String?) {
        val limitMb = AppSettings.state.value.songCacheLimitMb
        if (limitMb <= 0) return
        val dir = File(getApplication<Application>().filesDir, "bitchord_haptics_v${com.sound.to.haptics.haptics.HapticProcessing.VERSION}")
        val files = dir.listFiles()?.filter { it.isFile }.orEmpty()
        var total = files.sumOf { it.length() }
        val limit = limitMb * 1_000_000L
        if (total <= limit) return
        val keepBase = keep?.let { cache.fileFor(it).nameWithoutExtension }
        val groups = files.groupBy { it.name.substringBefore('.') }
            .filterKeys { it != keepBase && it != playingFile?.name?.substringBefore('.') }
            .entries.sortedBy { (_, group) -> group.maxOf { it.lastModified() } }
        for ((_, group) in groups) {
            if (total <= limit) break
            group.forEach { f -> total -= f.length(); f.delete() }
        }
    }

    suspend fun accountChannels(): List<com.sound.to.haptics.bitchord.data.model.AccountChannel> =
        withContext(Dispatchers.IO) { YtMusicRepository.accountChannels().getOrDefault(emptyList()) }

    fun switchChannel(channel: com.sound.to.haptics.bitchord.data.model.AccountChannel) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val session = authStore.sessions.firstOrNull { it.cookie == authStore.cookie } ?: return@withContext
                val active = session.profiles.firstOrNull { it.profileId == session.activeProfileId }
                val profile = YouTubeProfile(
                    profileId = profileId(channel.pageId, channel.dataSyncId, channel.name),
                    name = channel.name,
                    handle = channel.subtitle,
                    avatar = channel.thumbnailUrl,
                    pageId = channel.pageId,
                    dataSyncId = channel.dataSyncId,
                    authUser = active?.authUser,
                    isBrandAccount = channel.pageId != null,
                )
                authStore.upsertSession(
                    session.copy(
                        profiles = session.profiles.filterNot { it.profileId == profile.profileId } + profile,
                        activeProfileId = profile.profileId,
                    ),
                )
                Innertube.selectChannel(profile.pageId, profile.dataSyncId, profile.authUser)
                StreamResolver.onSessionChanged()
            }
            _connection.update { it.copy(accountName = channel.name, accountAvatar = channel.thumbnailUrl ?: it.accountAvatar) }
            publishAccounts()
            loadLibrary()
            loadHome()
        }
    }

    private val levelsPrefs = appContext.getSharedPreferences("bitchord_levels", Context.MODE_PRIVATE)
    private var currentLevels: com.sound.to.haptics.bitchord.data.TrackLevels? = null
    private var splitActive = false
    private var loudnessScale = 1f
    private var enhancer: android.media.audiofx.LoudnessEnhancer? = null

    private fun loadLevels(ogg: File, videoId: String?) {
        val key = videoId ?: ogg.nameWithoutExtension
        currentLevels = com.sound.to.haptics.bitchord.data.TrackLevels.decode(levelsPrefs.getString(key, null))
        applyVolume()
        if (currentLevels != null) return
        viewModelScope.launch(Dispatchers.IO) {
            val log = runCatching {
                com.arthenica.ffmpegkit.FFmpegKit.execute(
                    "-hide_banner -nostats -i \"${ogg.absolutePath}\" -af \"${com.sound.to.haptics.haptics.HapticLayout.MUSIC_PAIR},silencedetect=noise=-50dB:d=1,ebur128=framelog=quiet\" -f null -",
                ).allLogsAsString
            }.getOrNull() ?: return@launch
            val levels = com.sound.to.haptics.bitchord.data.TrackLevels.parse(log)
            levelsPrefs.edit().putString(key, levels.encode()).apply()
            withContext(Dispatchers.Main) {
                if (playingFile == ogg) {
                    currentLevels = levels
                    applyVolume()
                }
            }
        }
    }

    private fun applyVolume() {
        val settings = AppSettings.state.value
        runCatching { enhancer?.release() }
        enhancer = null
        val normalize = settings.loudnessNormalization && !(settings.loudnessOffOnSpeaker && !splitActive)
        val gain = if (normalize) currentLevels?.gainDb() ?: 0f else 0f
        loudnessScale = if (gain < 0f) com.sound.to.haptics.bitchord.data.TrackLevels.dbToScale(gain) else 1f
        val session = mediaPlayer?.audioSessionId
        if (gain > 0f && session != null) {
            enhancer = runCatching { android.media.audiofx.LoudnessEnhancer(session).apply { setTargetGain((gain * 100).toInt()); enabled = true } }.getOrNull()
        }
        mediaPlayer?.let { setPlayerVolume(it, 1f) }
    }

    private fun setPlayerVolume(player: MediaPlayer, fade: Float) {
        val level = loudnessScale * fade
        runCatching { player.setVolume(level, level) }
    }

    private fun shapePlayback(player: MediaPlayer) {
        val settings = AppSettings.state.value
        val position = runCatching { player.currentPosition.toLong() }.getOrDefault(0L)
        val duration = runCatching { player.duration.toLong() }.getOrDefault(0L)
        if (settings.skipSilence && duration > 0) {
            currentLevels?.silenceAt(position)?.let { gap ->
                seekTo(minOf(gap.last, duration - 200))
                return
            }
        }
        val fadeMs = settings.crossfadeSeconds * 1_000L
        if (fadeMs > 0 && duration > fadeMs * 2) {
            val fade = minOf(1f, position.toFloat() / fadeMs, (duration - position).toFloat() / fadeMs).coerceIn(0f, 1f)
            setPlayerVolume(player, fade)
        }
    }

    private var scrobbledKey: String? = null

    private fun maybeScrobble() {
        val settings = AppSettings.state.value
        if (!settings.listenBrainzEnabled || settings.listenBrainzToken.isBlank()) return
        val state = _connection.value
        val item = state.currentItem ?: return
        val key = item.videoId
        if (key == scrobbledKey) return
        if (!com.sound.to.haptics.bitchord.data.ListenBrainz.shouldScrobble(state.positionMs, state.durationMs, settings.scrobbleMinSeconds, settings.scrobbleDelayPercent, settings.scrobbleMaxDelaySeconds)) return
        scrobbledKey = key
        val startedSec = (System.currentTimeMillis() - state.positionMs) / 1000
        viewModelScope.launch {
            val artist = if (settings.scrobblePrimaryArtist) com.sound.to.haptics.bitchord.data.ListenBrainz.primaryArtist(item.artist) else item.artist
            com.sound.to.haptics.bitchord.data.ListenBrainz.submit(settings.listenBrainzToken, artist, item.title, startedSec, state.durationMs)
        }
    }

    private fun startProgressTracker() {
        progressJob?.cancel()
        progressJob = viewModelScope.launch {
            while (true) {
                try {
                    val p = mediaPlayer
                    if (p != null && p.isPlaying) {
                        _connection.update { current ->
                            current.copy(
                                positionMs = p.currentPosition.toLong(),
                                durationMs = p.duration.takeIf { it > 0 }?.toLong() ?: current.durationMs,
                            )
                        }
                        maybeScrobble()
                        shapePlayback(p)
                    }
                } catch (_: Exception) {
                }
                delay(if (AppSettings.state.value.crossfadeSeconds > 0) 100 else 400)
            }
        }
    }

    private fun onPlaybackCompleted() {
        scrobbledKey = null
        com.sound.to.haptics.haptics.HapticLegSync.pauseIfPlaying(hapticOnlyPlayer)
        if (com.sound.to.haptics.bitchord.playback.SleepTimer.afterTrack.value) {
            com.sound.to.haptics.bitchord.playback.SleepTimer.cancel()
            _connection.update { it.copy(isPlaying = false, positionMs = 0L) }
            return
        }
        if (_browse.value.repeatMode == com.sound.to.haptics.bitchord.playback.RepeatModes.ONE && activeIndex in _browse.value.queue.indices) {
            startPlayback(_browse.value.queue, activeIndex)
            return
        }
        val nextIndex = nextIndexAfterEnd()
        val queue = _browse.value.queue
        val next = nextIndex ?: (activeIndex + 1)
        releasePlayers()
        _haptics.update { it.copy(mode = HapticMode.IDLE, lastError = null) }
        if (next in queue.indices) {
            startOrConvert(queue, next)
            return
        }
        activeVideoId = null
        activeIndex = -1
        currentItem = null
        _browse.update { it.copy(activeVideoId = null) }
        _connection.update { it.copy(isPlaying = false, positionMs = 0L) }
    }

    val likedOverrides: StateFlow<Map<String, com.sound.to.haptics.bitchord.data.model.LikeStatus>> =
        com.sound.to.haptics.bitchord.data.LikeState.overrides

    fun toggleLike(videoId: String) {
        if (videoId.isBlank()) return
        val liked = likedOverrides.value[videoId] == com.sound.to.haptics.bitchord.data.model.LikeStatus.LIKE
        val next = if (liked) {
            com.sound.to.haptics.bitchord.data.model.LikeStatus.INDIFFERENT
        } else {
            com.sound.to.haptics.bitchord.data.model.LikeStatus.LIKE
        }
        com.sound.to.haptics.bitchord.data.LikeState.set(videoId, next)
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    com.sound.to.haptics.bitchord.data.innertube.Innertube.rate(videoId, next)
                }
            } catch (e: Exception) {
                Log.w(TAG, "like sync failed for $videoId, kept locally", e)
            }
        }
    }

    fun updateSensitivity(v: Float) {
        AppSettings.setHapticStrength(v)
        _haptics.update { it.copy(sensitivity = v.coerceIn(0f, 1f)) }
    }

    fun onScreenVisible() {
    }

    private fun resetPlaybackState() {
        activeVideoId = null
        activeIndex = -1
        currentItem = null
        _connection.update {
            it.copy(isPlaying = false, currentItem = null, positionMs = 0L, durationMs = 0L)
        }
        _browse.update { it.copy(activeVideoId = null) }
    }

    private fun isBluetoothOutputConnected(): Boolean {
        val ctx = getApplication<Application>()
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.M) return false
        val audioManager = ctx.getSystemService(android.content.Context.AUDIO_SERVICE) as android.media.AudioManager
        return com.sound.to.haptics.BluetoothRoute.mediaDevice(audioManager) != null
    }

    fun stopAll() {
        releasePlayers()
        _haptics.update { it.copy(mode = HapticMode.IDLE, lastError = null) }
        resetPlaybackState()
    }

    fun refreshOutputs() {
        val bt = connectedBluetoothDevice()
        _haptics.update { it.copy(bluetoothName = bt?.productName?.toString()?.takeIf { n -> n.isNotBlank() } ?: bt?.let { "Bluetooth" }) }
    }

    fun setOutputToPhone(phone: Boolean) {
        if (_haptics.value.phoneOutputForced == phone) return
        _haptics.update { it.copy(phoneOutputForced = phone) }
        val p = mediaPlayer ?: return
        val wasPlaying = p.isPlaying
        val position = runCatching { p.currentPosition }.getOrDefault(0)
        val queue = _browse.value.queue
        val index = queue.indexOfFirst { it.videoId == activeVideoId }
        if (index < 0) return
        startPlayback(queue, index)
        if (position > 0) seekTo(position.toLong())
        if (!wasPlaying) togglePlayPause()
    }

    fun recaptureCurrentTrack() {
        val trackId = activeVideoId ?: return
        val queue = _browse.value.queue
        val index = queue.indexOfFirst { it.videoId == trackId }.let { if (it >= 0) it else activeIndex }
        val item = queue.getOrNull(index) ?: return
        deleteTrack(trackId)
        releasePlayers()
        beginConvertThenPlay(item, queue, index.coerceAtLeast(0))
    }

    fun stopLearning() {
    }

    private val hapticGuardJob = viewModelScope.launch { com.sound.to.haptics.haptics.HapticGuard.rekicks.collect { rekickHaptics() } }

    private fun rekickHaptics() {
        if (_haptics.value.transientPlaying) return
        val carrier = hapticOnlyPlayer ?: mediaPlayer ?: return
        if (!runCatching { carrier.isPlaying }.getOrDefault(false)) return
        runCatching {
            carrier.pause()
            carrier.start()
        }
    }

    override fun onCleared() {
        super.onCleared()
        PlaylistDownloadService.onCancel = null
        hapticGuardJob.cancel()
        stopAll()
    }

    companion object {
        private const val LIKED_COLLECTION_ID = "liked"
        private const val RECENTS_LIMIT = 20
    }
}
