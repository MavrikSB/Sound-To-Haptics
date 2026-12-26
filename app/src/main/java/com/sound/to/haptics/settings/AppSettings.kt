package com.sound.to.haptics.settings

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.os.VibratorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode(val label: String, val description: String) {
    SYSTEM("System", "Match your device's theme"),
    LIGHT("Light", "Always use light theme"),
    DARK("Dark", "Always use dark theme");

    companion object {
        fun fromOrdinalSafe(ordinal: Int): ThemeMode = entries.getOrElse(ordinal) { SYSTEM }
    }
}

enum class ThemeStyle(val label: String, val description: String) {
    STANDARD("Standard", "Solid surfaces"),
    LIQUID_GLASS("Liquid Glass", "Translucent glass bars, sheets and mini player");

    companion object {
        fun fromOrdinalSafe(ordinal: Int): ThemeStyle = entries.getOrElse(ordinal) { STANDARD }
    }
}

enum class HapticEngine(val label: String, val description: String) {
    CONTINUOUS("Continuous", "Smooth, always present texture"),
    TRANSIENT("Transient", "Every hit felt on its own, with bass and melody textures");

    companion object {
        fun fromOrdinalSafe(ordinal: Int): HapticEngine = entries.getOrElse(ordinal) { CONTINUOUS }
    }
}

enum class HapticsMode(val label: String, val description: String) {
    FULL("Full Haptics", "Rhythm, beat and energy of the whole song"),
    VOCALS("Vocals Only", "Vocals and vocal-like melodies"),
    BEATS("Beats Only", "Just the beat, with nothing in between");

    companion object {
        fun fromOrdinalSafe(ordinal: Int): HapticsMode = entries.getOrElse(ordinal) { FULL }
    }
}

enum class LibrarySort(val label: String) {
    DEFAULT("Recents"),
    TITLE_ASC("Alphabetical"),
    TITLE_DESC("Alphabetical (Z–A)"),
}

enum class AudioQuality(val label: String, val detail: String, val maxKbps: Int) {
    LOW("Low", "Up to 64 kbps · fastest to prepare", 64),
    NORMAL("Normal", "Up to 128 kbps", 128),
    HIGH("High", "Up to 160 kbps", 160),
    MAX("Lossless", "Best available", Int.MAX_VALUE);

    companion object {
        fun fromOrdinalSafe(ordinal: Int, fallback: AudioQuality): AudioQuality = entries.getOrElse(ordinal) { fallback }
    }
}

enum class PlayerTheme(val label: String, val description: String) {
    ARTWORK("Artwork", "A soft blur of the cover behind the player"),
    SIMPLE("Simple", "Plain black behind the player");

    companion object {
        fun fromOrdinalSafe(ordinal: Int): PlayerTheme = entries.getOrElse(ordinal) { ARTWORK }
    }
}

data class AppSettingsState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val themeStyle: ThemeStyle = ThemeStyle.STANDARD,
    val reduceMotion: Boolean = false,
    val hapticStrength: Float = 1f,
    val beatsLevel: Float = 0.5f,
    val vocalsLevel: Float = 0.5f,
    val keepScreenOnWhilePlaying: Boolean = false,
    val confirmBeforeClearingCache: Boolean = true,
    val confirmBeforeClearingLibrary: Boolean = true,
    val hapticEngine: HapticEngine = HapticEngine.CONTINUOUS,
    val syncedLyrics: Boolean = true,
    val lyricsBlur: Boolean = true,
    val audioQualityWifi: AudioQuality = AudioQuality.MAX,
    val audioQualityMobile: AudioQuality = AudioQuality.NORMAL,
    val hideVolumeBar: Boolean = false,
    val hideStatusBarInPlayer: Boolean = false,
    val playerTheme: PlayerTheme = PlayerTheme.ARTWORK,
    val progressiveBlur: Boolean = true,
    val autoUpdates: Boolean = true,
    val listenBrainzEnabled: Boolean = false,
    val downloadLikedSongs: Boolean = false,
    val loudnessNormalization: Boolean = true,
    val loudnessOffOnSpeaker: Boolean = true,
    val crossfadeSeconds: Int = 0,
    val automix: Boolean = true,
    val automixArtTransition: Boolean = true,
    val karaokeFeature: Boolean = false,
    val lockScreenPlayer: Boolean = false,
    val lockScreenWhenPaused: Boolean = false,
    val lockScreenLargeClock: Boolean = true,
    val lockScreenAnimatedArtwork: Boolean = true,
    val lockScreenTallArtwork: Boolean = true,
    val lockScreenQuickActions: Boolean = true,
    val lockScreenKeepAwake: Boolean = false,
    val automixMiniArtTransition: Boolean = true,
    val skipSilence: Boolean = false,
    val downloadQuality: Int = AudioQuality.MAX.ordinal,
    val trackLengthToleranceSec: Int = 5,
    val sleepFadeOut: Boolean = true,
    val spatialAudio: Boolean = false,
    val showTotalDuration: Boolean = false,
    val animatedCover: Boolean = true,
    val animatedCoverCellular: Boolean = false,
    val hideLyricsStrip: Boolean = false,
    val songCacheLimitMb: Int = 0,
    val showBestPart: Boolean = true,
    val scrobblePrimaryArtist: Boolean = false,
    val scrobbleMinSeconds: Int = 30,
    val scrobbleDelayPercent: Int = 50,
    val scrobbleMaxDelaySeconds: Int = 240,
    val listenBrainzToken: String = "",
    val glassTint: Float = 0.5f,
    val onboarded: Boolean = true,
    val lyricsFromLrclib: Boolean = true,
    val lyricsFromYouTubeMusic: Boolean = true,
    val lyricsFromYouTubeCaptions: Boolean = true,
    val transientMix: com.sound.to.haptics.haptics.stems.TransientMix = com.sound.to.haptics.haptics.stems.TransientMix(),
    val appFontLegacy: Boolean = false,
    val reduceDynamicBlur: Boolean = false,
    val disableBlendEffects: Boolean = false,
    val glassPerformance: Boolean = false,
    val dynamicBackground: Boolean = true,
    val transientShaping: Int = 0,
    val fullBleedArtwork: Boolean = true,
    val fullBleedDetailArtwork: Boolean = false,
    val hideRecents: Boolean = false,
    val hideHomeVideos: Boolean = false,
    val hideTopPicks: Boolean = false,
    val hideHomeMoods: Boolean = false,
    val hideHomeChips: Boolean = false,
    val librarySort: LibrarySort = LibrarySort.DEFAULT,
    val squareVideoThumbnails: Boolean = false,
    val highPerformanceMode: Boolean = false,
    val performanceRefreshRate: Float = 0f,
    val dontRepeatSuggestions: Boolean = false,
    val showQueueHistory: Boolean = false,
    val hideSongStatus: Boolean = false,
    val showNerdStats: Boolean = false,
    val swipeToPlayNext: Boolean = true,
    val wifiOnlyDownloads: Boolean = false,
    val exportDownloads: Boolean = false,
    val translationLanguage: String = "",
    val lyricsSourcesOff: Set<String> = emptySet(),
    val lyricsSourceOrder: List<String> = emptyList(),
    val appLanguage: String = "",
    val signatureApiEnabled: Boolean = false,
    val signatureApiUrl: String = "",
    val dolbyAtmos: Boolean = true,
    val hapticsMode: HapticsMode = HapticsMode.FULL,
    val hapticOffsetMs: Int = 0,
    val motorHz: Float = 0f,
    val motorQ: Float = 0f,
    val reportedMotorHz: Float = 0f,
    val hapticFeedback: Boolean = true,
    val autoPlayOnBluetooth: Boolean = false,
    val preferUsbDac: Boolean = false,
    val directSourceStream: Boolean = true,
    val automixPerformance: AutomixPerformance = AutomixPerformance.BALANCED,
    val syncDownloadedPlaylists: Boolean = false,
    val homeSpeedDial: Boolean = false,
    val homeHidden: Set<String> = emptySet(),
    val homeOrder: List<String> = emptyList(),
    val preferMusicOnly: Boolean = false,
    val eqEnabled: Boolean = false,
    val eqBands: List<Int> = emptyList(),
    val eqPreset: Int = -1,
) {
    val transientMotorHz: Float get() = if (motorHz > 0f) motorHz else reportedMotorHz
}

object AppSettings {
    private const val PREFS_NAME = "app_settings"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_THEME_STYLE = "theme_style"
    private const val KEY_REDUCE_MOTION = "reduce_motion"
    private const val KEY_HAPTIC_STRENGTH = "haptic_strength"
    private const val KEY_KEEP_SCREEN_ON = "keep_screen_on_while_playing"
    private const val KEY_CONFIRM_CLEAR_CACHE = "confirm_before_clearing_cache"
    private const val KEY_CONFIRM_CLEAR_LIBRARY = "confirm_before_clearing_library"
    private const val KEY_HAPTIC_ENGINE = "haptic_engine"
    private const val KEY_LAYER_PREFIX = "transient_layer_v3_"
    private const val KEY_SYNCED_LYRICS = "synced_lyrics"
    private const val KEY_LYRICS_BLUR = "lyrics_blur"
    private const val KEY_QUALITY_WIFI = "audio_quality_wifi"
    private const val KEY_QUALITY_MOBILE = "audio_quality_mobile"
    private const val KEY_HIDE_VOLUME = "hide_volume_bar"
    private const val KEY_HIDE_STATUS = "hide_status_bar_in_player"
    private const val KEY_PLAYER_THEME = "player_theme"
    private const val KEY_PROGRESSIVE_BLUR = "progressive_blur"
    private const val KEY_AUTO_UPDATES = "auto_updates"
    private const val KEY_GLASS_TINT = "glass_tint"
    private const val KEY_LYRICS_LRCLIB = "lyrics_lrclib"
    private const val KEY_LYRICS_YTM = "lyrics_youtube_music"
    private const val KEY_LYRICS_CAPTIONS = "lyrics_youtube_captions"

    private lateinit var prefs: SharedPreferences
    private var initialized = false

    private val _state = MutableStateFlow(AppSettingsState())
    val state: StateFlow<AppSettingsState> = _state.asStateFlow()

    fun init(context: Context) {
        if (initialized) return
        prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.contains("pc_token") || prefs.contains("transient_source")) {
            prefs.edit().apply { listOf("transient_source", "pc_host", "pc_port", "pc_name", "pc_token").forEach(::remove) }.apply()
        }
        _state.value = AppSettingsState(
            themeMode = ThemeMode.fromOrdinalSafe(prefs.getInt(KEY_THEME_MODE, ThemeMode.SYSTEM.ordinal)),
            themeStyle = ThemeStyle.fromOrdinalSafe(prefs.getInt(KEY_THEME_STYLE, ThemeStyle.STANDARD.ordinal)),
            reduceMotion = prefs.getBoolean(KEY_REDUCE_MOTION, false),
            hapticStrength = prefs.getFloat(KEY_HAPTIC_STRENGTH, 1f),
            beatsLevel = prefs.getFloat("beats_level", 0.5f).coerceIn(0f, 1f),
            vocalsLevel = prefs.getFloat("vocals_level", 0.5f).coerceIn(0f, 1f),
            keepScreenOnWhilePlaying = prefs.getBoolean(KEY_KEEP_SCREEN_ON, false),
            confirmBeforeClearingCache = prefs.getBoolean(KEY_CONFIRM_CLEAR_CACHE, true),
            confirmBeforeClearingLibrary = prefs.getBoolean(KEY_CONFIRM_CLEAR_LIBRARY, true),
            hapticEngine = HapticEngine.fromOrdinalSafe(prefs.getInt(KEY_HAPTIC_ENGINE, HapticEngine.CONTINUOUS.ordinal)),
            syncedLyrics = prefs.getBoolean(KEY_SYNCED_LYRICS, true),
            lyricsBlur = prefs.getBoolean(KEY_LYRICS_BLUR, true),
            audioQualityWifi = AudioQuality.fromOrdinalSafe(prefs.getInt(KEY_QUALITY_WIFI, AudioQuality.MAX.ordinal), AudioQuality.MAX),
            audioQualityMobile = AudioQuality.fromOrdinalSafe(prefs.getInt(KEY_QUALITY_MOBILE, AudioQuality.NORMAL.ordinal), AudioQuality.NORMAL),
            hideVolumeBar = prefs.getBoolean(KEY_HIDE_VOLUME, false),
            hideStatusBarInPlayer = prefs.getBoolean(KEY_HIDE_STATUS, false),
            playerTheme = PlayerTheme.fromOrdinalSafe(prefs.getInt(KEY_PLAYER_THEME, PlayerTheme.ARTWORK.ordinal)),
            progressiveBlur = prefs.getBoolean(KEY_PROGRESSIVE_BLUR, true),
            autoUpdates = prefs.getBoolean(KEY_AUTO_UPDATES, true),
            listenBrainzEnabled = prefs.getBoolean("listenbrainz_enabled", false),
            downloadLikedSongs = prefs.getBoolean("download_liked_songs", false),
            loudnessNormalization = prefs.getBoolean("loudness_normalization", true),
            loudnessOffOnSpeaker = prefs.getBoolean("loudness_off_on_speaker", true),
            crossfadeSeconds = prefs.getInt("crossfade_seconds", 0),
            automix = prefs.getBoolean("automix", true),
            automixArtTransition = prefs.getBoolean("automix_art_transition", true),
            karaokeFeature = prefs.getBoolean("karaoke_feature", false),
            lockScreenPlayer = prefs.getBoolean("lock_screen_player", false),
            lockScreenWhenPaused = prefs.getBoolean("lock_screen_when_paused", false),
            lockScreenLargeClock = prefs.getBoolean("lock_screen_large_clock", true),
            lockScreenAnimatedArtwork = prefs.getBoolean("lock_screen_animated_artwork", true),
            lockScreenTallArtwork = prefs.getBoolean("lock_screen_tall_artwork", true),
            lockScreenQuickActions = prefs.getBoolean("lock_screen_quick_actions", true),
            lockScreenKeepAwake = prefs.getBoolean("lock_screen_keep_awake", false),
            automixMiniArtTransition = prefs.getBoolean("automix_mini_art_transition", true),
            skipSilence = prefs.getBoolean("skip_silence", false),
            downloadQuality = prefs.getInt("download_quality", AudioQuality.MAX.ordinal),
            trackLengthToleranceSec = prefs.getInt("track_length_tolerance_sec", 5).coerceIn(0, 10),
            sleepFadeOut = prefs.getBoolean("sleep_fade_out", true),
            spatialAudio = prefs.getBoolean("spatial_audio", false),
            showTotalDuration = prefs.getBoolean("show_total_duration", false),
            animatedCover = prefs.getBoolean("animated_cover", true),
            animatedCoverCellular = prefs.getBoolean("animated_cover_cellular", false),
            hideLyricsStrip = prefs.getBoolean("hide_lyrics_strip", false),
            songCacheLimitMb = prefs.getInt("song_cache_limit_mb", 0),
            showBestPart = prefs.getBoolean("show_best_part", true),
            scrobblePrimaryArtist = prefs.getBoolean("scrobble_primary_artist", false),
            scrobbleMinSeconds = prefs.getInt("scrobble_min_seconds", 30),
            scrobbleDelayPercent = prefs.getInt("scrobble_delay_percent", 50),
            scrobbleMaxDelaySeconds = prefs.getInt("scrobble_max_delay_seconds", 240),
            listenBrainzToken = prefs.getString("listenbrainz_token", "").orEmpty(),
            glassTint = prefs.getFloat(KEY_GLASS_TINT, 0.5f),
            onboarded = prefs.getBoolean("onboarded", prefs.all.isNotEmpty()),
            lyricsFromLrclib = prefs.getBoolean(KEY_LYRICS_LRCLIB, true),
            lyricsFromYouTubeMusic = prefs.getBoolean(KEY_LYRICS_YTM, true),
            lyricsFromYouTubeCaptions = prefs.getBoolean(KEY_LYRICS_CAPTIONS, true),
            transientMix = com.sound.to.haptics.haptics.stems.HapticLayer.entries.fold(com.sound.to.haptics.haptics.stems.TransientMix()) { m, layer ->
                m.with(layer, prefs.getFloat(KEY_LAYER_PREFIX + layer.name.lowercase(), m[layer]))
            },
            appFontLegacy = prefs.getBoolean("app_font_legacy", false),
            reduceDynamicBlur = prefs.getBoolean("reduce_dynamic_blur", false),
            disableBlendEffects = prefs.getBoolean("disable_blend_effects", false),
            glassPerformance = prefs.getBoolean("glass_performance", false),
            dynamicBackground = prefs.getBoolean("dynamic_background", true),
            transientShaping = prefs.getInt("transient_shaping", 0),
            fullBleedArtwork = prefs.getBoolean("full_bleed_artwork", true),
            fullBleedDetailArtwork = prefs.getBoolean("full_bleed_detail_artwork", false),
            hideRecents = prefs.getBoolean("hide_recents", false),
            hideHomeVideos = prefs.getBoolean("hide_home_videos", false),
            hideTopPicks = prefs.getBoolean("hide_top_picks", false),
            hideHomeMoods = prefs.getBoolean("hide_home_moods", false),
            hideHomeChips = prefs.getBoolean("hide_home_chips", false),
            librarySort = LibrarySort.entries.firstOrNull { it.name == prefs.getString("library_sort", null) } ?: LibrarySort.DEFAULT,
            squareVideoThumbnails = prefs.getBoolean("square_video_thumbnails", false),
            highPerformanceMode = prefs.getBoolean("high_performance_mode", false),
            performanceRefreshRate = prefs.getFloat("performance_refresh_rate", 0f),
            dontRepeatSuggestions = prefs.getBoolean("dont_repeat_suggestions", false),
            showQueueHistory = prefs.getBoolean("show_queue_history", false),
            hideSongStatus = prefs.getBoolean("hide_song_status", false),
            showNerdStats = prefs.getBoolean("show_nerd_stats", false),
            swipeToPlayNext = prefs.getBoolean("swipe_to_play_next", true),
            wifiOnlyDownloads = prefs.getBoolean("wifi_only_downloads", false),
            exportDownloads = prefs.getBoolean("export_downloads", false),
            translationLanguage = prefs.getString("translation_language", "").orEmpty(),
            lyricsSourcesOff = prefs.getStringSet("lyrics_sources_off", emptySet()).orEmpty().toSet(),
            lyricsSourceOrder = prefs.getString("lyrics_source_order", "").orEmpty().split(",").filter(String::isNotBlank),
            appLanguage = prefs.getString("app_language", "").orEmpty(),
            signatureApiEnabled = prefs.getBoolean("signature_api_enabled", false),
            signatureApiUrl = prefs.getString("signature_api_url", "").orEmpty(),
            dolbyAtmos = prefs.getBoolean("dolby_atmos", true),
            hapticsMode = HapticsMode.fromOrdinalSafe(prefs.getInt("haptics_mode", 0)),
            hapticOffsetMs = prefs.getInt("haptic_offset_ms", 0).coerceIn(-MAX_HAPTIC_OFFSET_MS, MAX_HAPTIC_OFFSET_MS),
            motorHz = prefs.getFloat("motor_hz", 0f),
            motorQ = prefs.getFloat("motor_q", 0f),
            reportedMotorHz = reportedMotorHz(context),
            hapticFeedback = prefs.getBoolean("haptic_feedback", true),
            autoPlayOnBluetooth = prefs.getBoolean("auto_play_on_bluetooth", false),
            preferUsbDac = prefs.getBoolean("prefer_usb_dac", false),
            directSourceStream = prefs.getBoolean("direct_source_stream", true),
            automixPerformance = AutomixPerformance.entries.getOrElse(prefs.getInt("automix_performance", 1)) { AutomixPerformance.BALANCED },
            syncDownloadedPlaylists = prefs.getBoolean("sync_downloaded_playlists", false),
            homeSpeedDial = prefs.getBoolean("home_speed_dial", false),
            homeHidden = prefs.getStringSet("home_hidden", emptySet()).orEmpty().toSet(),
            homeOrder = prefs.getString("home_order", "").orEmpty().split("\u001F").filter(String::isNotBlank),
            preferMusicOnly = prefs.getBoolean("prefer_music_only", false),
            eqEnabled = prefs.getBoolean("eq_enabled", false),
            eqBands = prefs.getString("eq_bands", "").orEmpty().split(",").mapNotNull { it.toIntOrNull() },
            eqPreset = prefs.getInt("eq_preset", -1),
        )
        initialized = true
    }

    fun setThemeMode(mode: ThemeMode) {
        _state.value = _state.value.copy(themeMode = mode)
        if (initialized) prefs.edit().putInt(KEY_THEME_MODE, mode.ordinal).apply()
    }

    fun setThemeStyle(style: ThemeStyle) {
        _state.value = _state.value.copy(themeStyle = style)
        if (initialized) prefs.edit().putInt(KEY_THEME_STYLE, style.ordinal).apply()
    }

    fun setReduceMotion(enabled: Boolean) {
        _state.value = _state.value.copy(reduceMotion = enabled)
        if (initialized) prefs.edit().putBoolean(KEY_REDUCE_MOTION, enabled).apply()
    }

    fun setHapticStrength(strength: Float) {
        val clamped = strength.coerceIn(0f, 1f)
        _state.value = _state.value.copy(hapticStrength = clamped)
        if (initialized) prefs.edit().putFloat(KEY_HAPTIC_STRENGTH, clamped).apply()
    }

    fun setBeatsLevel(v: Float) = v.coerceIn(0f, 1f).let { level -> update("beats_level", level) { it.copy(beatsLevel = level) } }
    fun setVocalsLevel(v: Float) = v.coerceIn(0f, 1f).let { level -> update("vocals_level", level) { it.copy(vocalsLevel = level) } }

    fun setKeepScreenOnWhilePlaying(enabled: Boolean) {
        _state.value = _state.value.copy(keepScreenOnWhilePlaying = enabled)
        if (initialized) prefs.edit().putBoolean(KEY_KEEP_SCREEN_ON, enabled).apply()
    }

    fun setConfirmBeforeClearingCache(enabled: Boolean) {
        _state.value = _state.value.copy(confirmBeforeClearingCache = enabled)
        if (initialized) prefs.edit().putBoolean(KEY_CONFIRM_CLEAR_CACHE, enabled).apply()
    }

    fun setConfirmBeforeClearingLibrary(enabled: Boolean) {
        _state.value = _state.value.copy(confirmBeforeClearingLibrary = enabled)
        if (initialized) prefs.edit().putBoolean(KEY_CONFIRM_CLEAR_LIBRARY, enabled).apply()
    }

    fun setHapticEngine(engine: HapticEngine) {
        _state.value = _state.value.copy(hapticEngine = engine)
        if (initialized) prefs.edit().putInt(KEY_HAPTIC_ENGINE, engine.ordinal).apply()
    }

    fun setTransientLayer(layer: com.sound.to.haptics.haptics.stems.HapticLayer, value: Float) {
        _state.value = _state.value.copy(transientMix = _state.value.transientMix.with(layer, value))
        if (initialized) prefs.edit().putFloat(KEY_LAYER_PREFIX + layer.name.lowercase(), _state.value.transientMix[layer]).apply()
    }

    fun setSyncedLyrics(enabled: Boolean) {
        _state.value = _state.value.copy(syncedLyrics = enabled)
        if (initialized) prefs.edit().putBoolean(KEY_SYNCED_LYRICS, enabled).apply()
    }

    fun setLyricsBlur(enabled: Boolean) {
        _state.value = _state.value.copy(lyricsBlur = enabled)
        if (initialized) prefs.edit().putBoolean(KEY_LYRICS_BLUR, enabled).apply()
    }

    private fun update(key: String, value: Any, change: (AppSettingsState) -> AppSettingsState) {
        _state.value = change(_state.value)
        if (!initialized) return
        prefs.edit().apply {
            when (value) {
                is Boolean -> putBoolean(key, value)
                is Int -> putInt(key, value)
                is Float -> putFloat(key, value)
                is String -> putString(key, value)
                is Set<*> -> putStringSet(key, value.filterIsInstance<String>().toSet())
            }
        }.apply()
    }

    fun setAudioQualityWifi(q: AudioQuality) = update(KEY_QUALITY_WIFI, q.ordinal) { it.copy(audioQualityWifi = q) }
    fun setAudioQualityMobile(q: AudioQuality) = update(KEY_QUALITY_MOBILE, q.ordinal) { it.copy(audioQualityMobile = q) }
    fun setHideVolumeBar(v: Boolean) = update(KEY_HIDE_VOLUME, v) { it.copy(hideVolumeBar = v) }
    fun setHideStatusBarInPlayer(v: Boolean) = update(KEY_HIDE_STATUS, v) { it.copy(hideStatusBarInPlayer = v) }
    fun setPlayerTheme(t: PlayerTheme) = update(KEY_PLAYER_THEME, t.ordinal) { it.copy(playerTheme = t) }
    fun setProgressiveBlur(v: Boolean) = update(KEY_PROGRESSIVE_BLUR, v) { it.copy(progressiveBlur = v) }
    fun setAutoUpdates(v: Boolean) = update(KEY_AUTO_UPDATES, v) { it.copy(autoUpdates = v) }
    fun setListenBrainzEnabled(v: Boolean) = update("listenbrainz_enabled", v) { it.copy(listenBrainzEnabled = v) }
    fun setDownloadLikedSongs(v: Boolean) = update("download_liked_songs", v) { it.copy(downloadLikedSongs = v) }
    fun setLoudnessNormalization(v: Boolean) = update("loudness_normalization", v) { it.copy(loudnessNormalization = v) }
    fun setLoudnessOffOnSpeaker(v: Boolean) = update("loudness_off_on_speaker", v) { it.copy(loudnessOffOnSpeaker = v) }
    fun setCrossfadeSeconds(v: Int) = update("crossfade_seconds", v) { it.copy(crossfadeSeconds = v) }
    fun setAutomix(v: Boolean) = update("automix", v) { it.copy(automix = v) }
    fun setLockScreenPlayer(v: Boolean) = update("lock_screen_player", v) { it.copy(lockScreenPlayer = v) }
    fun setLockScreenWhenPaused(v: Boolean) = update("lock_screen_when_paused", v) { it.copy(lockScreenWhenPaused = v) }
    fun setLockScreenLargeClock(v: Boolean) = update("lock_screen_large_clock", v) { it.copy(lockScreenLargeClock = v) }
    fun setLockScreenAnimatedArtwork(v: Boolean) = update("lock_screen_animated_artwork", v) { it.copy(lockScreenAnimatedArtwork = v) }
    fun setLockScreenTallArtwork(v: Boolean) = update("lock_screen_tall_artwork", v) { it.copy(lockScreenTallArtwork = v) }
    fun setLockScreenQuickActions(v: Boolean) = update("lock_screen_quick_actions", v) { it.copy(lockScreenQuickActions = v) }
    fun setLockScreenKeepAwake(v: Boolean) = update("lock_screen_keep_awake", v) { it.copy(lockScreenKeepAwake = v) }
    fun setKaraokeFeature(v: Boolean) = update("karaoke_feature", v) { it.copy(karaokeFeature = v) }
    fun setAutomixArtTransition(v: Boolean) = update("automix_art_transition", v) { it.copy(automixArtTransition = v) }
    fun setAutomixMiniArtTransition(v: Boolean) = update("automix_mini_art_transition", v) { it.copy(automixMiniArtTransition = v) }
    fun setSkipSilence(v: Boolean) = update("skip_silence", v) { it.copy(skipSilence = v) }
    fun setDownloadQuality(v: Int) = update("download_quality", v) { it.copy(downloadQuality = v) }
    fun setTrackLengthToleranceSec(v: Int) = v.coerceIn(0, 10).let { s -> update("track_length_tolerance_sec", s) { it.copy(trackLengthToleranceSec = s) } }
    fun setSleepFadeOut(v: Boolean) = update("sleep_fade_out", v) { it.copy(sleepFadeOut = v) }
    fun setSpatialAudio(v: Boolean) = update("spatial_audio", v) { it.copy(spatialAudio = v) }
    fun setShowTotalDuration(v: Boolean) = update("show_total_duration", v) { it.copy(showTotalDuration = v) }
    fun setAnimatedCover(v: Boolean) = update("animated_cover", v) { it.copy(animatedCover = v) }
    fun setAnimatedCoverCellular(v: Boolean) = update("animated_cover_cellular", v) { it.copy(animatedCoverCellular = v) }
    fun setHideLyricsStrip(v: Boolean) = update("hide_lyrics_strip", v) { it.copy(hideLyricsStrip = v) }
    fun setSongCacheLimitMb(v: Int) = update("song_cache_limit_mb", v) { it.copy(songCacheLimitMb = v) }
    fun setShowBestPart(v: Boolean) = update("show_best_part", v) { it.copy(showBestPart = v) }
    fun setScrobblePrimaryArtist(v: Boolean) = update("scrobble_primary_artist", v) { it.copy(scrobblePrimaryArtist = v) }
    fun setScrobbleMinSeconds(v: Int) = update("scrobble_min_seconds", v) { it.copy(scrobbleMinSeconds = v) }
    fun setScrobbleDelayPercent(v: Int) = update("scrobble_delay_percent", v) { it.copy(scrobbleDelayPercent = v) }
    fun setScrobbleMaxDelaySeconds(v: Int) = update("scrobble_max_delay_seconds", v) { it.copy(scrobbleMaxDelaySeconds = v) }
    fun setListenBrainzToken(v: String) = update("listenbrainz_token", v.trim()) { it.copy(listenBrainzToken = v.trim()) }
    fun setOnboarded(v: Boolean) = update("onboarded", v) { it.copy(onboarded = v) }

    fun setGlassTint(v: Float) = update(KEY_GLASS_TINT, v.coerceIn(0f, 1f)) { it.copy(glassTint = v.coerceIn(0f, 1f)) }
    fun setLyricsFromLrclib(v: Boolean) = update(KEY_LYRICS_LRCLIB, v) { it.copy(lyricsFromLrclib = v) }
    fun setLyricsFromYouTubeMusic(v: Boolean) = update(KEY_LYRICS_YTM, v) { it.copy(lyricsFromYouTubeMusic = v) }
    fun setLyricsFromYouTubeCaptions(v: Boolean) = update(KEY_LYRICS_CAPTIONS, v) { it.copy(lyricsFromYouTubeCaptions = v) }

    fun setAppFontLegacy(v: Boolean) = update("app_font_legacy", v) { it.copy(appFontLegacy = v) }
    fun setDisableBlendEffects(v: Boolean) = update("disable_blend_effects", v) { it.copy(disableBlendEffects = v) }
    fun setGlassPerformance(v: Boolean) = update("glass_performance", v) { it.copy(glassPerformance = v) }
    fun setDynamicBackground(v: Boolean) = update("dynamic_background", v) { it.copy(dynamicBackground = v) }
    fun setTransientShaping(v: Int) = update("transient_shaping", v) { it.copy(transientShaping = v) }
    fun setFullBleedArtwork(v: Boolean) = update("full_bleed_artwork", v) { it.copy(fullBleedArtwork = v) }
    fun setFullBleedDetailArtwork(v: Boolean) = update("full_bleed_detail_artwork", v) { it.copy(fullBleedDetailArtwork = v) }
    fun setHideRecents(v: Boolean) = update("hide_recents", v) { it.copy(hideRecents = v) }
    fun setHideHomeVideos(v: Boolean) = update("hide_home_videos", v) { it.copy(hideHomeVideos = v) }
    fun setHideTopPicks(v: Boolean) = update("hide_top_picks", v) { it.copy(hideTopPicks = v) }
    fun setHideHomeChips(v: Boolean) = update("hide_home_chips", v) { it.copy(hideHomeChips = v) }
    fun setLibrarySort(v: LibrarySort) = update("library_sort", v.name) { it.copy(librarySort = v) }
    fun setHideHomeMoods(v: Boolean) = update("hide_home_moods", v) { it.copy(hideHomeMoods = v) }
    fun setSquareVideoThumbnails(v: Boolean) = update("square_video_thumbnails", v) { it.copy(squareVideoThumbnails = v) }
    fun setPerformanceRefreshRate(v: Float) = update("performance_refresh_rate", v) { it.copy(performanceRefreshRate = v) }
    fun setDontRepeatSuggestions(v: Boolean) = update("dont_repeat_suggestions", v) { it.copy(dontRepeatSuggestions = v) }
    fun setShowQueueHistory(v: Boolean) = update("show_queue_history", v) { it.copy(showQueueHistory = v) }
    fun setHideSongStatus(v: Boolean) = update("hide_song_status", v) { it.copy(hideSongStatus = v) }
    fun setShowNerdStats(v: Boolean) = update("show_nerd_stats", v) { it.copy(showNerdStats = v) }
    fun setSwipeToPlayNext(v: Boolean) = update("swipe_to_play_next", v) { it.copy(swipeToPlayNext = v) }
    fun setWifiOnlyDownloads(v: Boolean) = update("wifi_only_downloads", v) { it.copy(wifiOnlyDownloads = v) }
    fun setExportDownloads(v: Boolean) = update("export_downloads", v) { it.copy(exportDownloads = v) }
    fun setTranslationLanguage(v: String) = update("translation_language", v) { it.copy(translationLanguage = v) }
    fun setAppLanguage(v: String) = update("app_language", v) { it.copy(appLanguage = v) }
    fun setSignatureApiEnabled(v: Boolean) = update("signature_api_enabled", v) { it.copy(signatureApiEnabled = v) }
    fun setSignatureApiUrl(v: String) = update("signature_api_url", v) { it.copy(signatureApiUrl = v) }
    fun setDolbyAtmos(v: Boolean) = update("dolby_atmos", v) { it.copy(dolbyAtmos = v) }
    fun setHapticsMode(v: HapticsMode) = update("haptics_mode", v.ordinal) { it.copy(hapticsMode = v) }
    const val MAX_HAPTIC_OFFSET_MS = 400
    private var offsetKey = "haptic_offset_ms"

    fun setHapticOffsetMs(v: Int) = v.coerceIn(-MAX_HAPTIC_OFFSET_MS, MAX_HAPTIC_OFFSET_MS).let { ms -> update(offsetKey, ms) { it.copy(hapticOffsetMs = ms) } }

    fun useHapticOffsetOf(device: String?) {
        val key = if (device.isNullOrBlank()) "haptic_offset_ms" else "haptic_offset_ms:$device"
        if (key == offsetKey || !initialized) return
        offsetKey = key
        val ms = prefs.getInt(key, prefs.getInt("haptic_offset_ms", 0)).coerceIn(-MAX_HAPTIC_OFFSET_MS, MAX_HAPTIC_OFFSET_MS)
        _state.value = _state.value.copy(hapticOffsetMs = ms)
    }
    private fun reportedMotorHz(context: Context): Float {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return 0f
        return runCatching { context.getSystemService(VibratorManager::class.java).defaultVibrator.resonantFrequency }
            .getOrNull()?.takeIf { it in 100f..300f } ?: 0f
    }

    fun setMotor(hz: Float, q: Float) {
        prefs.edit().putFloat("motor_hz", hz).putFloat("motor_q", q).apply()
        _state.value = _state.value.copy(motorHz = hz, motorQ = q)
    }

    fun setLyricsSourcesOff(v: Set<String>) = update("lyrics_sources_off", v) { it.copy(lyricsSourcesOff = v) }
    fun setLyricsSourceOrder(v: List<String>) = update("lyrics_source_order", v.joinToString(",")) { it.copy(lyricsSourceOrder = v) }
    fun setReduceDynamicBlur(v: Boolean) {
        update("reduce_dynamic_blur", v) { it.copy(reduceDynamicBlur = v) }
        if (v) update("high_performance_mode", false) { it.copy(highPerformanceMode = false) }
    }
    fun setHighPerformanceMode(v: Boolean) {
        update("high_performance_mode", v) { it.copy(highPerformanceMode = v) }
        if (v) {
            update("reduce_dynamic_blur", false) { it.copy(reduceDynamicBlur = false) }
            setReduceMotion(false)
        }
    }


    fun exportValues(): Map<String, Any?> = if (initialized) prefs.all.filterKeys { !it.startsWith("pc_") } else emptyMap()

    fun importValues(context: Context, values: Map<String, Any?>) {
        if (!initialized) init(context)
        prefs.edit().apply {
            clear()
            values.forEach { (k, v) ->
                when (v) {
                    is Boolean -> putBoolean(k, v)
                    is Int -> putInt(k, v)
                    is Long -> putLong(k, v)
                    is Float -> putFloat(k, v)
                    is String -> putString(k, v)
                    is Set<*> -> putStringSet(k, v.filterIsInstance<String>().toSet())
                }
            }
        }.commit()
        initialized = false
        init(context)
    }


    fun resetToDefaults() {
        _state.value = AppSettingsState(reportedMotorHz = _state.value.reportedMotorHz)
        if (initialized) prefs.edit().clear().apply()
    }

    fun setHapticFeedback(v: Boolean) = update("haptic_feedback", v) { it.copy(hapticFeedback = v) }
    fun setAutoPlayOnBluetooth(v: Boolean) = update("auto_play_on_bluetooth", v) { it.copy(autoPlayOnBluetooth = v) }
    fun setPreferUsbDac(v: Boolean) = update("prefer_usb_dac", v) { it.copy(preferUsbDac = v) }
    fun setDirectSourceStream(v: Boolean) = update("direct_source_stream", v) { it.copy(directSourceStream = v) }
    fun setAutomixPerformance(v: AutomixPerformance) = update("automix_performance", v.ordinal) { it.copy(automixPerformance = v) }
    fun setSyncDownloadedPlaylists(v: Boolean) = update("sync_downloaded_playlists", v) { it.copy(syncDownloadedPlaylists = v) }
    fun setHomeSpeedDial(v: Boolean) = update("home_speed_dial", v) { it.copy(homeSpeedDial = v) }
    fun setHomeHidden(v: Set<String>) = update("home_hidden", v) { it.copy(homeHidden = v) }
    fun setHomeOrder(v: List<String>) = update("home_order", v.joinToString("\u001F")) { it.copy(homeOrder = v) }
    fun setPreferMusicOnly(v: Boolean) = update("prefer_music_only", v) { it.copy(preferMusicOnly = v) }
    fun setEqEnabled(v: Boolean) = update("eq_enabled", v) { it.copy(eqEnabled = v) }
    fun setEqBands(v: List<Int>, preset: Int = -1) {
        update("eq_bands", v.joinToString(",")) { it.copy(eqBands = v) }
        update("eq_preset", preset) { it.copy(eqPreset = preset) }
    }
}

enum class AutomixPerformance(val label: String, val detail: String, val threads: Int) {
    EFFICIENT("Efficient", "1 thread · lowest heat and battery use · analysis may take longer", 1),
    BALANCED("Balanced", "2 threads · recommended balance of speed, heat and battery", 2),
    PERFORMANCE("Performance", "4 threads · fastest analysis · higher heat and battery use", 4),
}

object PlaybackActivity {
    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    fun setPlaying(playing: Boolean) {
        if (_isPlaying.value != playing) _isPlaying.value = playing
    }
}
