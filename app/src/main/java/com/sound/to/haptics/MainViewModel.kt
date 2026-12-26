package com.sound.to.haptics

import android.app.Application
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.provider.OpenableColumns
import android.os.Looper
import android.util.Log
import android.webkit.MimeTypeMap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.ReturnCode
import com.sound.to.haptics.haptics.HapticLayout
import com.sound.to.haptics.haptics.HapticOggValidator
import com.sound.to.haptics.haptics.HapticProcessing
import com.sound.to.haptics.haptics.LayeredHapticAnalysis
import com.sound.to.haptics.haptics.MotorTrack
import com.sound.to.haptics.haptics.MultiLayerAudioAnalyzer
import com.sound.to.haptics.haptics.OnsetEvent
import com.sound.to.haptics.haptics.loadLayeredHapticAnalysis
import com.sound.to.haptics.haptics.loadOnsetEvents
import com.sound.to.haptics.haptics.saveTo
import com.sound.to.haptics.library.HapticLibrary
import com.sound.to.haptics.library.HapticSong
import com.sound.to.haptics.settings.AppSettings
import com.sound.to.haptics.settings.HapticEngine
import kotlin.coroutines.resume
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

enum class ConversionStage { IDLE, COPYING, ANALYZING, EXTRACTING, BUILDING, OPTIMIZING, DETECTING, SUCCESS, ERROR }

private const val RESTART_THRESHOLD_MS = 3000

internal fun queueTarget(ids: List<String>, currentId: String?, step: Int): Int? {
    if (ids.size < 2) return null
    val index = ids.indexOf(currentId)
    if (index < 0) return if (step > 0) 0 else ids.lastIndex
    return (index + step).mod(ids.size)
}

data class PlayerState(
    val isPlaying: Boolean = false,
    val currentPosition: Int = 0,
    val duration: Int = 0,
    val fileName: String? = null,
    val artist: String = "Sound To Haptics"
)

data class UiState(
    val conversionStage: ConversionStage = ConversionStage.IDLE,
    val progress: Float = 0f,
    val selectedSourceName: String? = null,
    val errorMessage: String? = null,
    val playerState: PlayerState = PlayerState(),
    val sensitivity: Float = 1f,
    val hapticPreviewEnabled: Boolean = true,
    val bluetoothDeviceConnected: Boolean = false,
    val transientPlaying: Boolean = false,
)

private enum class PlaybackSource { NONE, FILE, DEMO }

class MainViewModel(application: Application) : AndroidViewModel(application) {
    companion object {
        @Suppress("DEPRECATION")
        private const val SCO_STATE_UPDATED = AudioManager.ACTION_SCO_AUDIO_STATE_UPDATED
        private const val DEMO_ID = "demo"
        private const val DEMO_ARTIST = "Apple Music Haptics audio 2026 iOS 26"
        private const val TAG = "SoundToHaptics"
        private const val FEEL_SETTLE_MS = 700L
    }

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val library = HapticLibrary(application.applicationContext)
    private val _librarySongs = MutableStateFlow<List<HapticSong>>(emptyList())

    val librarySongs: StateFlow<List<HapticSong>> = _librarySongs.asStateFlow()

    private var mediaPlayer: MediaPlayer? = null
    private val motor = com.sound.to.haptics.haptics.MotorPlayer(application)
    private var resumeAt: Pair<String, Int>? = null
    private var progressJob: Job? = null

    private var currentOnsetEvents: List<OnsetEvent> = emptyList()
    private var currentLayerAnalysis: LayeredHapticAnalysis? = null

    private var currentHapticFile: String? = null
    private var currentPlaybackSource = PlaybackSource.NONE
    private var currentPlaybackPath: String? = null

    fun currentAudioFile(): File? = (currentPlaybackPath ?: currentHapticFile)?.let(::File)?.takeIf { it.isFile }
        ?: File(getApplication<Application>().filesDir, "demo/Every End.ogg").takeIf { currentPlaybackSource == PlaybackSource.DEMO }

    fun livePositionMs(): Long = runCatching { mediaPlayer?.currentPosition?.toLong() }.getOrNull() ?: 0L

    fun audioSessionId(): Int = runCatching { mediaPlayer?.audioSessionId ?: 0 }.getOrDefault(0)
    private var activeLibrarySong: HapticSong? = null
    private var pendingSourceName: String = "Haptic track"
    private var conversionJob: Job? = null
    private var conversionPostProcessJob: Job? = null
    private var conversionGeneration = 0L
    private var activeConversionCanceller: (() -> Unit)? = null
    private var activeInputFile: File? = null
    private var activeOutputFile: File? = null
    private val audioManager = application.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private val bluetoothReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                AudioManager.ACTION_AUDIO_BECOMING_NOISY -> {
                    pausePlaybackForRouteLoss()
                    refreshBluetoothState()
                }
                BluetoothDevice.ACTION_ACL_CONNECTED,
                BluetoothDevice.ACTION_ACL_DISCONNECTED,
                SCO_STATE_UPDATED -> {
                    refreshBluetoothState()
                }
            }
        }
    }

    private fun pausePlaybackForRouteLoss() {
        if (mediaPlayer?.isPlaying != true) return
        try { mediaPlayer?.pause() } catch (_: Exception) {}
        motor.resync()
        _uiState.update { it.copy(playerState = it.playerState.copy(isPlaying = false)) }
        progressJob?.cancel()
    }

    private var transientJob: Job? = null

    private fun prepareTimelineThenPlay(song: HapticSong) {
        transientJob?.cancel()
        val context = getApplication<Application>().applicationContext
        transientJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    conversionStage = ConversionStage.DETECTING,
                    progress = 0f, selectedSourceName = if (song.id == DEMO_ID) song.artist else song.title, errorMessage = null,
                )
            }
            val failure = try {
                val timeline = com.sound.to.haptics.haptics.timeline.TimelineStore.build(context, song.file) { p ->
                    _uiState.update { it.copy(conversionStage = ConversionStage.DETECTING, progress = p) }
                }
                if (timeline != null) null else "Transient haptics couldn't be prepared for this song. Try again, or switch to Continuous."
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.w("MainViewModel", "transient timeline failed", e)
                "Transient haptics couldn't be prepared for this song. Try again, or switch to Continuous."
            }
            if (failure == null) {
                _uiState.update { it.copy(conversionStage = ConversionStage.SUCCESS, progress = 1f) }
                playFromFile(song.filePath, song)
            } else {
                _uiState.update { it.copy(conversionStage = ConversionStage.ERROR, errorMessage = failure) }
            }
        }
    }

    init {
        viewModelScope.launch(Dispatchers.IO) {
            _librarySongs.value = library.scan()
        }
        viewModelScope.launch {
            AppSettings.state
                .map { it.hapticStrength }
                .distinctUntilChanged()
                .collect { strength ->
                    _uiState.update { it.copy(sensitivity = strength) }
                }
        }
        viewModelScope.launch {
            AppSettings.state
                .map { it.hapticEngine }
                .distinctUntilChanged()
                .collect { replayHere() }
        }
        viewModelScope.launch {
            AppSettings.state.map { MotorTrack.settingsKey(transient = true, it) }.distinctUntilChanged().drop(1).collectLatest {
                delay(FEEL_SETTLE_MS)
                mixJob?.join()
                val song = activeLibrarySong?.takeIf { isTransientEngineActive() && mediaPlayer != null && !motor.active } ?: return@collectLatest
                com.sound.to.haptics.haptics.timeline.TransientBake.bake(getApplication(), song.file)
                if (activeLibrarySong !== song) return@collectLatest
                if (mediaPlayer?.isPlaying == true) replayHere() else feelStale = true
            }
        }

        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            addAction(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                addAction(SCO_STATE_UPDATED)
            }
        }
        application.registerReceiver(bluetoothReceiver, filter)
        refreshBluetoothState()
    }

    private fun refreshBluetoothState() {
        val wasBt = _uiState.value.bluetoothDeviceConnected
        val hasBt: Boolean
        val btDevice: AudioDeviceInfo?

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val devices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            btDevice = BluetoothRoute.mediaDevice(audioManager)
            hasBt = btDevice != null
        } else {
            @Suppress("DEPRECATION")
            hasBt = BluetoothAdapter.getDefaultAdapter()
                ?.getProfileConnectionState(BluetoothProfile.A2DP) == BluetoothProfile.STATE_CONNECTED
            btDevice = null
        }

        AppSettings.useHapticOffsetOf(btDevice?.productName?.toString())
        _uiState.update { it.copy(bluetoothDeviceConnected = hasBt) }

        if (wasBt && !hasBt && splitPlayback) pausePlaybackForRouteLoss()
    }

    private fun findBuiltInSpeaker(): AudioDeviceInfo? {
        return audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).firstOrNull {
            it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER ||
                    it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                    it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET
        }
    }

    fun onFileSelected(uri: Uri) {
        cancelActiveConversion()
        startConversion(uri, conversionGeneration)
    }

    fun cancelConversion() {
        cancelActiveConversion()
        transientJob?.cancel()
        transientJob = null
        _uiState.update {
            it.copy(
                conversionStage = ConversionStage.IDLE,
                progress = 0f,
                selectedSourceName = null,
                errorMessage = null,
            )
        }
    }

    private fun cancelActiveConversion() {
        conversionGeneration++
        conversionJob?.cancel()
        conversionJob = null
        conversionPostProcessJob?.cancel()
        conversionPostProcessJob = null
        activeConversionCanceller?.invoke()
        activeConversionCanceller = null
        activeInputFile?.delete()
        activeOutputFile?.delete()
        activeInputFile = null
        activeOutputFile = null
    }

    private fun startConversion(sourceUri: Uri, generation: Long) {
        conversionJob = viewModelScope.launch {
            var inputFile: File? = null
            var outputFile: File? = null
            try {
                val context = getApplication<Application>().applicationContext
                _uiState.update {
                    it.copy(
                        conversionStage = ConversionStage.COPYING,
                        progress = 0.06f,
                        selectedSourceName = null,
                        errorMessage = null,
                    )
                }

                val sourceName = withContext(Dispatchers.IO) { getDisplayName(sourceUri, context) }
                val ext = withContext(Dispatchers.IO) { getFileExtension(sourceUri, context) ?: "audio" }
                if (generation != conversionGeneration) return@launch
                pendingSourceName = sourceName
                _uiState.update { it.copy(selectedSourceName = sourceName, progress = 0.08f) }

                inputFile = File(context.cacheDir, "input_${System.currentTimeMillis()}.$ext")
                activeInputFile = inputFile
                withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(sourceUri)?.use { src ->
                        FileOutputStream(inputFile).use { dst -> src.copyTo(dst) }
                    } ?: throw IllegalStateException("Could not read source file")
                }
                if (generation != conversionGeneration) return@launch

                _uiState.update { it.copy(conversionStage = ConversionStage.ANALYZING, progress = 0.25f) }
                delay(120)
                _uiState.update { it.copy(conversionStage = ConversionStage.EXTRACTING, progress = 0.48f) }
                delay(120)
                _uiState.update { it.copy(conversionStage = ConversionStage.BUILDING, progress = 0.68f) }

                outputFile = File(context.cacheDir, "converted_${System.currentTimeMillis()}.ogg")
                activeOutputFile = outputFile
                performFFmpegConversion(inputFile, outputFile, sourceName, generation)
            } catch (e: CancellationException) {
                inputFile?.delete()
                outputFile?.delete()
                throw e
            } catch (e: Exception) {
                inputFile?.delete()
                outputFile?.delete()
                Log.e(TAG, "Conversion failed", e)
                if (generation == conversionGeneration) {
                    activeInputFile = null
                    activeOutputFile = null
                    _uiState.update {
                        it.copy(
                            conversionStage = ConversionStage.ERROR,
                            errorMessage = e.message?.takeIf { message -> message.isNotBlank() }
                                ?: "The audio file could not be processed.",
                        )
                    }
                }
            }
        }
    }

    private fun getDisplayName(uri: Uri, ctx: Context): String {
        var displayName: String? = null
        if (uri.scheme == "content") {
            runCatching {
                ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        displayName = cursor.getString(cursor.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME))
                            ?.takeIf { it.isNotBlank() }
                    }
                }
            }
        }
        return displayName
            ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
            ?: "Haptic track.audio"
    }

    private fun getFileExtension(uri: Uri, ctx: Context): String? =
        if (uri.scheme == "content") MimeTypeMap.getSingleton()
            .getExtensionFromMimeType(ctx.contentResolver.getType(uri))
        else MimeTypeMap.getFileExtensionFromUrl(uri.toString())

    private fun performFFmpegConversion(
        input: File,
        output: File,
        sourceName: String = pendingSourceName,
        generation: Long,
    ) {
        val graph = HapticLayout.CONTINUOUS_GRAPH

        val cmd = "-y -i \"${input.absolutePath}\" -vn -filter_complex \"$graph\" " +
                "-map \"[out]\" -map_metadata 0 -ar 44100 -c:a libvorbis -q:a 10 " +
                "${HapticLayout.CONTINUOUS_TAG_ARGS} " +
                "-metadata title=\"Sound To Haptics\" -shortest \"${output.absolutePath}\""

        Log.d("SoundToHaptics", "FFmpeg source-faithful stereo + bass haptic channel")

        val session = FFmpegKit.executeAsync(cmd) { result ->
            if (generation != conversionGeneration) {
                input.delete()
                output.delete()
            } else {
                activeConversionCanceller = null
                if (ReturnCode.isSuccess(result.returnCode)) {
                    conversionPostProcessJob = viewModelScope.launch {
                        try {
                            if (generation != conversionGeneration) {
                                input.delete()
                                output.delete()
                                return@launch
                            }
                            _uiState.update { it.copy(conversionStage = ConversionStage.OPTIMIZING, progress = 0.88f) }

                            val validation = withContext(Dispatchers.IO) {
                                HapticOggValidator.validate(output)
                            }
                            if (!validation.valid) {
                                throw IllegalStateException("Converted haptic OGG validation failed: ${validation.reason}")
                            }

                            currentLayerAnalysis = analyzeLayersOrEmpty(input)
                            currentOnsetEvents = currentLayerAnalysis?.events.orEmpty()

                            if (generation != conversionGeneration) {
                                input.delete()
                                output.delete()
                                return@launch
                            }
                            val durationMs = validation.durationMs
                            val artist = withContext(Dispatchers.IO) { readArtist(input) }
                            val song = withContext(Dispatchers.IO) {
                                val saved = library.addConverted(
                                    convertedFile = output,
                                    originalName = sourceName,
                                    durationMs = durationMs,
                                    artist = artist,
                                )

                                library.markPlayed(saved) ?: saved
                            }
                            if (generation != conversionGeneration) {
                                withContext(Dispatchers.IO) { library.delete(song) }
                                return@launch
                            }
                            currentLayerAnalysis?.let { analysis ->
                                withContext(Dispatchers.IO) { analysis.saveTo(song.layerFile) }
                            }
                            if (currentOnsetEvents.isNotEmpty()) {
                                withContext(Dispatchers.IO) { currentOnsetEvents.saveTo(song.onsetFile) }
                            }
                            withContext(Dispatchers.IO) { saveCover(input, song.coverFile) }
                            input.delete()
                            output.delete()
                            activeInputFile = null
                            activeOutputFile = null
                            refreshLibrary()

                            delay(150)
                            if (generation != conversionGeneration) return@launch
                            activeLibrarySong = song
                            currentHapticFile = song.filePath
                            _uiState.update {
                                it.copy(
                                    conversionStage = ConversionStage.SUCCESS,
                                    progress = 1f,
                                    selectedSourceName = song.title,
                                    errorMessage = null,
                                )
                            }
                            playFromFile(song.filePath, song)
                        } catch (e: CancellationException) {
                            input.delete()
                            output.delete()
                            throw e
                        } catch (e: Exception) {
                            input.delete()
                            output.delete()
                            Log.e(TAG, "Conversion finalization failed", e)
                            if (generation == conversionGeneration) {
                                activeInputFile = null
                                activeOutputFile = null
                                _uiState.update {
                                    it.copy(
                                        conversionStage = ConversionStage.ERROR,
                                        errorMessage = e.message?.takeIf { message -> message.isNotBlank() }
                                            ?: "The converted track could not be saved.",
                                    )
                                }
                            }
                        } finally {
                            if (generation == conversionGeneration) conversionPostProcessJob = null
                        }
                    }
                } else {
                    Log.e(TAG, "FFmpeg failed: ${result.allLogsAsString}")
                    input.delete()
                    output.delete()
                    activeInputFile = null
                    activeOutputFile = null
                    _uiState.update {
                        it.copy(
                            conversionStage = ConversionStage.ERROR,
                            errorMessage = "The audio encoder could not finish this file. Try another audio format.",
                        )
                    }
                }
            }
        }
        if (generation == conversionGeneration) {
            activeConversionCanceller = { session.cancel() }
        } else {
            session.cancel()
        }
    }

    private fun saveCover(source: File, target: File) {
        runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(source.absolutePath)
                retriever.embeddedPicture?.takeIf { it.isNotEmpty() }?.let(target::writeBytes)
            } finally {
                retriever.release()
            }
        }
    }

    private fun readArtist(file: File): String = runCatching {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(file.absolutePath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?.takeIf { it.isNotBlank() }
                ?: "Imported audio"
        } finally {
            retriever.release()
        }
    }.getOrDefault("Imported audio")

    private fun refreshLibrary() {
        viewModelScope.launch(Dispatchers.IO) {
            _librarySongs.value = library.scan()
        }
    }

    fun playLibrarySong(song: HapticSong) {
        if (!song.file.exists()) {
            _uiState.update {
                it.copy(
                    conversionStage = ConversionStage.ERROR,
                    errorMessage = "This saved haptic file is missing. Re-import the original audio to play it again.",
                )
            }
            refreshLibrary()
            return
        }
        if (song.processingVersion != HapticProcessing.VERSION) {
            _uiState.update {
                it.copy(
                    conversionStage = ConversionStage.ERROR,
                    errorMessage = "This saved track was made by an older haptic engine. Re-import the original audio to build the new bass, flow, and impact layers.",
                )
            }
            return
        }

        viewModelScope.launch {
            val validation = withContext(Dispatchers.IO) {
                HapticOggValidator.validate(song.file)
            }
            if (!validation.valid) {
                Log.e(TAG, "Saved haptic OGG rejected: ${validation.reason} path=${song.filePath}")
                _uiState.update {
                    it.copy(
                        conversionStage = ConversionStage.ERROR,
                        errorMessage = "This saved haptic track is invalid and could not be played: ${validation.reason}",
                    )
                }
                return@launch
            }

            activeLibrarySong = song
            currentHapticFile = song.filePath
            currentOnsetEvents = loadOnsetEvents(song.onsetFile).orEmpty()
            _uiState.update {
                it.copy(
                    conversionStage = ConversionStage.SUCCESS,
                    progress = 1f,
                    selectedSourceName = song.title,
                    errorMessage = null,
                    playerState = it.playerState.copy(fileName = song.title, artist = song.artist),
                )
            }
            withContext(Dispatchers.IO) {
                library.markPlayed(song)
                _librarySongs.value = library.scan()
            }
            playFromFile(song.filePath, song)
            if (AppSettings.state.value.automix) {
                com.sound.to.haptics.haptics.automix.AutomixAnalysis.request(getApplication(), song.file, song.durationMs)
                nextLibrarySong()?.let { com.sound.to.haptics.haptics.automix.AutomixAnalysis.request(getApplication(), it.file, it.durationMs) }
            }
        }
    }

    fun deleteLibrarySong(song: HapticSong) {
        if (activeLibrarySong?.id == song.id) {
            releaseAllPlayers()
            activeLibrarySong = null
            currentHapticFile = null
            currentPlaybackPath = null
            currentPlaybackSource = PlaybackSource.NONE
            currentLayerAnalysis = null
            currentOnsetEvents = emptyList()
                _uiState.update { it.copy(conversionStage = ConversionStage.IDLE, errorMessage = null, playerState = PlayerState()) }
        }
        viewModelScope.launch(Dispatchers.IO) {
            com.sound.to.haptics.haptics.automix.AutomixAnalysis.forget(song.file)
            library.delete(song)
            _librarySongs.value = library.scan()
        }
    }

    fun clearLibrary() {
        cancelActiveConversion()
        releaseAllPlayers()
        activeLibrarySong = null
        currentHapticFile = null
        currentPlaybackPath = null
        currentPlaybackSource = PlaybackSource.NONE
        currentLayerAnalysis = null
        currentOnsetEvents = emptyList()
        _uiState.update { it.copy(conversionStage = ConversionStage.IDLE, errorMessage = null, playerState = PlayerState()) }
        viewModelScope.launch(Dispatchers.IO) {
            library.clear()
            _librarySongs.value = library.scan()
        }
    }

    private suspend fun analyzeLayersOrEmpty(sourceFile: File): LayeredHapticAnalysis? {
        val context = getApplication<Application>().applicationContext
        val analysisPcm = File(context.cacheDir, "analysis_${System.currentTimeMillis()}.pcm")
        return try {
            val cmd = "-y -i \"${sourceFile.absolutePath}\" -vn -ac 2 -ar 44100 -f s16le \"${analysisPcm.absolutePath}\""
            val success = withContext(Dispatchers.Default) {
                suspendCancellableCoroutine<Boolean> { cont ->
                    val session = FFmpegKit.executeAsync(cmd) { result ->
                        if (cont.isActive) cont.resume(ReturnCode.isSuccess(result.returnCode))
                    }
                    cont.invokeOnCancellation { session.cancel() }
                }
            }
            if (!success) {
                Log.e(TAG, "Layer analysis decode failed")
                null
            } else {
                withContext(Dispatchers.Default) {
                    MultiLayerAudioAnalyzer.analyze(
                        analysisPcm,
                        sampleRate = 44100,
                        channelCount = 2,
                    )
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Layer analysis failed", e)
            null
        } finally {
            analysisPcm.delete()
        }
    }

    fun playFromFile(path: String, song: HapticSong? = activeLibrarySong) {
        val source = File(path)
        if (source.exists() && !HapticLayout.isContinuousCurrent(source)) {
            releaseAllPlayers()
            viewModelScope.launch {
                if (HapticLayout.upgradeContinuous(source)) playFromFile(path, song)
                else reportPlaybackError("This saved track couldn't be updated to the new haptic layout. Re-import the original audio.")
            }
            return
        }
        currentPlaybackSource = PlaybackSource.FILE
        currentPlaybackPath = path
        activeLibrarySong = song ?: library.findByPath(path)
        currentHapticFile = path
        currentLayerAnalysis = activeLibrarySong
            ?.takeIf { it.processingVersion == HapticProcessing.VERSION }
            ?.let { loadLayeredHapticAnalysis(it.layerFile) }
        currentOnsetEvents = currentLayerAnalysis?.events
            ?: activeLibrarySong?.let { loadOnsetEvents(it.onsetFile).orEmpty() }
            ?: emptyList()

        val song = activeLibrarySong
        val transient = song != null && isTransientEngineActive()
        val timeline = song?.takeIf { transient }?.let {
            com.sound.to.haptics.haptics.timeline.TimelineStore.current(it.file)
        }
        if (song != null && transient && timeline == null) {
            releaseAllPlayers()
            prepareTimelineThenPlay(song)
            return
        }
        refreshBluetoothState()
        val external = _uiState.value.bluetoothDeviceConnected && motor.available
        val baked = song?.takeIf { timeline != null }?.let { com.sound.to.haptics.haptics.timeline.TransientBake.current(it.file) }
        if (song != null && timeline != null && baked == null && song.file != bakeFailed && !external) {
            releaseAllPlayers()
            bakeThenPlay(path, song)
            return
        }
        _uiState.update { it.copy(transientPlaying = transient) }
        releaseAllPlayers()
        val playPath = baked?.absolutePath ?: path
        try {
            if (_uiState.value.bluetoothDeviceConnected || timeline != null && baked == null) startMotorPlayback(playPath, File(path), transient)
            else startStandardPlayback(playPath)
        } catch (e: Exception) {
            reportPlaybackError("This haptic track could not be played on the current audio route.", e)
        }
    }

    private fun replayHere() {
        val player = mediaPlayer ?: return
        if (currentPlaybackSource != PlaybackSource.FILE) return
        val path = currentPlaybackPath ?: return
        val wasPlaying = player.isPlaying
        replayFromHere(path, player)
        if (!wasPlaying) stopPlayback()
    }

    private fun replayFromHere(path: String, player: MediaPlayer) {
        resumeAt = path to runCatching { player.currentPosition }.getOrDefault(0)
        playFromFile(path, activeLibrarySong)
    }

    private fun startWhereLeft(player: MediaPlayer) {
        val at = resumeAt?.takeIf { it.first == currentPlaybackPath }?.second ?: 0
        resumeAt = null
        if (at > 0) runCatching { player.seekTo(at.toLong(), MediaPlayer.SEEK_CLOSEST) }
        player.start()
    }

    private var bakeFailed: File? = null

    private fun bakeThenPlay(path: String, song: HapticSong) {
        transientJob?.cancel()
        transientJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    conversionStage = ConversionStage.DETECTING,
                    progress = 1f, selectedSourceName = if (song.id == DEMO_ID) song.artist else song.title, errorMessage = null,
                )
            }
            val baked = com.sound.to.haptics.haptics.timeline.TransientBake.bake(getApplication(), song.file)
            bakeFailed = song.file.takeIf { baked == null }
            _uiState.update { it.copy(conversionStage = ConversionStage.SUCCESS, progress = 1f) }
            playFromFile(path, song)
        }
    }

    private fun startStandardPlayback(path: String) {
        val adopted = takeHandover(path)
        mediaPlayer = adopted ?: standardPlayer(path).also(::startWhereLeft)
        onPlaybackStarted()
    }

    private fun standardPlayer(path: String): MediaPlayer =
        MediaPlayer().apply {
            setAudioAttributes(buildHapticAudioAttributes())
            setDataSource(path)
            findBuiltInSpeaker()?.let { speaker ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) setPreferredDevice(speaker)
            }
            setVolume(1.0f, 1.0f)
            setOnErrorListener { _, what, extra ->
                reportPlaybackError("The saved haptic OGG stopped playing (decoder error $what/$extra).")
                true
            }
            setOnCompletionListener { onPlaybackFinished() }
            prepare()
        }

    private var mixIncoming: Pair<String, MediaPlayer>? = null
    private var mixHandover: Pair<String, MediaPlayer>? = null
    private var mixJob: Job? = null
    private var mixNext: HapticSong? = null

    private var mixRun: com.sound.to.haptics.haptics.automix.AutomixEngine.Run? = null
    private var mixEase: com.sound.to.haptics.haptics.automix.MixPlan? = null
    private var mixEaseJob: Job? = null
    private var mixPlanCache: Triple<String, Long, com.sound.to.haptics.haptics.automix.MixPlan?>? = null

    private fun takeHandover(path: String): MediaPlayer? {
        val held = mixHandover?.takeIf { it.first == path }?.second
        mixHandover = null
        val ease = mixEase
        mixEase = null
        if (held != null && ease != null) {
            mixEaseJob?.cancel()
            mixEaseJob = viewModelScope.launch {
                com.sound.to.haptics.haptics.automix.AutomixEngine.ease(held, ease.rate, ease.easeBeatMs) { mediaPlayer === held }
            }
        }
        return held
    }

    private fun nextLibrarySong(): HapticSong? {
        if (currentPlaybackSource != PlaybackSource.FILE) return null
        val songs = _librarySongs.value
        val target = queueTarget(songs.map { it.id }, activeLibrarySong?.id ?: return null, 1) ?: return null
        return songs.getOrNull(target)?.takeIf { it.id != activeLibrarySong?.id }
    }

    private fun maybeStartMix(player: MediaPlayer) {
        if (mixJob != null || player !== mediaPlayer) return
        val duration = runCatching { player.duration.toLong() }.getOrDefault(0L)
        val position = runCatching { player.currentPosition.toLong() }.getOrDefault(0L)
        val current = activeLibrarySong ?: return
        val next = nextLibrarySong() ?: return com.sound.to.haptics.haptics.automix.MixOverview.clear()
        if (!next.file.exists() || next.processingVersion != HapticProcessing.VERSION || !HapticLayout.isContinuousCurrent(next.file)) return com.sound.to.haptics.haptics.automix.MixOverview.clear()
        val bluetooth = _uiState.value.bluetoothDeviceConnected
        val key = "${current.id}>${next.id}>$bluetooth"
        val cached = mixPlanCache
        val plan = if (cached != null && cached.first == key && kotlin.math.abs(cached.second - position) < 1_000L) {
            cached.third
        } else {
            com.sound.to.haptics.haptics.automix.AutomixAnalysis.request(getApplication(), current.file, current.durationMs)
            com.sound.to.haptics.haptics.automix.AutomixAnalysis.request(getApplication(), next.file, next.durationMs)
            com.sound.to.haptics.haptics.automix.AutomixEngine.plan(
                current = com.sound.to.haptics.haptics.automix.AutomixAnalysis.analysisFor(current.file),
                next = com.sound.to.haptics.haptics.automix.AutomixAnalysis.analysisFor(next.file),
                currentTrack = com.sound.to.haptics.haptics.automix.TransitionTrackInfo(current.id, duration, current.title, current.artist),
                nextTrack = com.sound.to.haptics.haptics.automix.TransitionTrackInfo(next.id, next.durationMs, next.title, next.artist),
                positionMs = position,
                durationMs = duration,
                allowTempo = !bluetooth,
                fallbackBeatMs = com.sound.to.haptics.haptics.AutoMix.beatMs(
                    com.sound.to.haptics.haptics.timeline.TimelineStore.current(current.file),
                ),
            ).also {
                mixPlanCache = Triple(key, position, it)
                val unbaked = isTransientEngineActive() && com.sound.to.haptics.haptics.timeline.TransientBake.current(next.file) == null
                if (unbaked) com.sound.to.haptics.haptics.automix.MixOverview.clear()
                else com.sound.to.haptics.haptics.automix.MixOverview.publish(overviewTrack(current, duration), overviewTrack(next, next.durationMs), it)
            }
        } ?: return
        if (!com.sound.to.haptics.haptics.automix.AutomixEngine.shouldArm(plan, position)) return
        val transient = isTransientEngineActive()
        val timeline = if (transient) com.sound.to.haptics.haptics.timeline.TimelineStore.current(next.file) else null
        if (transient && timeline == null) return
        val baked = timeline?.let { com.sound.to.haptics.haptics.timeline.TransientBake.current(next.file) }
        if (timeline != null && baked == null) return
        val path = baked?.absolutePath ?: next.filePath
        val inc = runCatching { if (bluetooth) bluetoothPlayer(path) else standardPlayer(path) }
            .onFailure { Log.w(TAG, "automix could not open ${next.title}", it) }.getOrNull() ?: return
        runCatching { inc.setVolume(0f, 0f) }
        mixIncoming = path to inc
        mixNext = next
        mixPlanCache = null
        player.setOnCompletionListener { finishMix() }
        val run = com.sound.to.haptics.haptics.automix.AutomixEngine.Run(player, inc, plan) { gain ->
            runCatching { player.setVolume(gain, gain) }
        }
        mixRun = run
        val cover = next.coverFile.takeIf { it.exists() }
        mixJob = viewModelScope.launch {
            run.run { progress, playing ->
                if (progress > 0.5f && motor.isFollowing(player)) motor.follow(inc, next.file, transient)
                com.sound.to.haptics.haptics.AutoMix.state.value = com.sound.to.haptics.haptics.AutoMix.Blend(
                    next.title,
                    next.artist,
                    cover,
                    progress,
                    plan.beatMs,
                    playing,
                    smart = plan.smart,
                    style = plan.style,
                    outgoingBpm = plan.outgoingBpm,
                    incomingBpm = plan.incomingBpm,
                    outgoingKey = plan.outgoingKey,
                    incomingKey = plan.incomingKey,
                )
            }
            finishMix()
        }
    }

    private fun overviewTrack(song: HapticSong, durationMs: Long) = com.sound.to.haptics.haptics.automix.MixTrack(
        song.file, song.title, song.artist, song.coverFile.takeIf { it.exists() }, durationMs,
        com.sound.to.haptics.haptics.automix.AutomixAnalysis.analysisFor(song.file),
        com.sound.to.haptics.haptics.automix.AutomixAnalysis.pending(song.file),
    )

    private fun finishMix() {
        val inc = mixIncoming ?: return
        val next = mixNext ?: return
        val run = mixRun
        mixIncoming = null
        mixNext = null
        mixRun = null
        val job = mixJob
        mixJob = null
        com.sound.to.haptics.haptics.AutoMix.state.value = null
        run?.release()
        if (run?.started != true) {
            job?.cancel()
            runCatching { inc.second.release() }
            mediaPlayer?.setOnCompletionListener { onPlaybackFinished() }
            onPlaybackFinished()
            return
        }
        mixEase = run.plan.takeIf { it.rate != 1.0 }
        mixHandover = inc
        playLibrarySong(next)
        job?.cancel()
    }

    private fun cancelMix() {
        val job = mixJob
        mixJob = null
        job?.cancel()
        mixRun?.release()
        mixRun = null
        mixIncoming?.second?.let { runCatching { it.release() } }
        mixIncoming = null
        mixNext = null
        com.sound.to.haptics.haptics.AutoMix.state.value = null
        mediaPlayer?.let { p ->
            p.setOnCompletionListener { onPlaybackFinished() }
            runCatching { p.setVolume(1f, 1f) }
            activeLibrarySong?.takeIf { motor.active }?.let { motor.follow(p, it.file, isTransientEngineActive()) }
        }
    }

    private var splitPlayback = false
    private var feelStale = false

    private fun routeStale(): Boolean =
        currentPlaybackSource == PlaybackSource.FILE && (feelStale || splitPlayback != _uiState.value.bluetoothDeviceConnected)

    private fun onBluetoothSettled() {
        refreshBluetoothState()
        val player = mediaPlayer ?: return
        if (routeStale() && runCatching { player.isPlaying }.getOrDefault(false)) replayFromHere(currentPlaybackPath ?: return, player)
    }

    private fun startMotorPlayback(path: String, song: File, transient: Boolean) {
        val adopted = takeHandover(path)
        val player = adopted ?: bluetoothPlayer(path).also(::startWhereLeft)
        mediaPlayer = player
        splitPlayback = _uiState.value.bluetoothDeviceConnected
        motor.muted = !_uiState.value.hapticPreviewEnabled
        motor.follow(player, song, transient)
        onPlaybackStarted()
    }

    private fun bluetoothPlayer(path: String): MediaPlayer =
        MediaPlayer().apply {
            setAudioAttributes(buildNeutralAudioAttributes())
            setDataSource(path)
            setOnErrorListener { _, what, extra ->
                reportPlaybackError("The saved haptic OGG could not play on the Bluetooth route (decoder error $what/$extra).")
                true
            }
            setOnCompletionListener { onPlaybackFinished() }
            prepare()
        }

    fun playDemo() {
        if (AppSettings.state.value.hapticEngine == HapticEngine.TRANSIENT) {
            playDemoTransient()
            return
        }
        releaseAllPlayers()
        try {
            currentPlaybackSource = PlaybackSource.DEMO
            currentPlaybackPath = null
            activeLibrarySong = null
            currentOnsetEvents = emptyList()
            currentLayerAnalysis = null
            _uiState.update { it.copy(transientPlaying = false) }
            startDemoPlayback()
            _uiState.update { it.copy(conversionStage = ConversionStage.SUCCESS, errorMessage = null) }
        } catch (e: Exception) {
            Log.e("SoundToHaptics", "Demo unavailable", e)

            val detail = e.message?.takeIf { it.isNotBlank() }
            reportPlaybackError(
                if (detail != null) "The demo haptic OGG could not play ($detail)."
                else "The demo haptic OGG could not play.",
                e,
            )
        }
    }

    private fun playDemoTransient() {
        val ctx = getApplication<Application>()
        val file = File(ctx.filesDir, "demo/Every End.ogg")
        if (file.length() == 0L) {
            val ok = runCatching {
                file.parentFile?.mkdirs()
                ctx.assets.open("Exported.ogg").use { input -> file.outputStream().use { input.copyTo(it) } }
            }.isSuccess
            if (!ok) { reportPlaybackError("The demo track could not be prepared for Transient."); return }
        }
        val song = HapticSong(
            id = DEMO_ID, title = "Demo", originalName = "Demo",
            artist = DEMO_ARTIST, filePath = file.absolutePath,
        )
        playFromFile(file.absolutePath, song)
        _uiState.update { if (it.conversionStage == ConversionStage.IDLE) it.copy(conversionStage = ConversionStage.SUCCESS, errorMessage = null) else it }
    }

    private fun startDemoPlayback(position: Int = 0, autoStart: Boolean = true) {
        val ctx = getApplication<Application>().applicationContext
        val demoCopy = File(ctx.filesDir, "demo/Every End.ogg")
        if (demoCopy.length() == 0L) viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                demoCopy.parentFile?.mkdirs()
                val staging = File(demoCopy.parentFile, "Every End.ogg.part")
                ctx.assets.open("Exported.ogg").use { input -> staging.outputStream().use { input.copyTo(it) } }
                staging.renameTo(demoCopy)
            }
        }
        mediaPlayer = MediaPlayer().apply {
            setAudioAttributes(buildHapticAudioAttributes())
            val afd = ctx.assets.openFd("Exported.ogg")
            setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            afd.close()
            setVolume(1.0f, 1.0f)
            setOnErrorListener { _, what, extra ->
                reportPlaybackError("The demo haptic OGG could not play (decoder error $what/$extra).")
                true
            }
            setOnCompletionListener { onPlaybackFinished() }

            prepare()
            if (position > 0) seekTo(position.coerceAtMost(duration))
            if (autoStart) start()
        }
        onPlaybackStarted(isDemo = true, isPlaying = autoStart)
    }

    private fun isTransientEngineActive(): Boolean {
        if (currentPlaybackSource != PlaybackSource.FILE) return false
        return AppSettings.state.value.hapticEngine == HapticEngine.TRANSIENT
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

    private fun buildHapticAudioAttributes() = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                setHapticChannelsMuted(!_uiState.value.hapticPreviewEnabled)
            }
        }
        .build()

    private fun onPlaybackStarted(isDemo: Boolean = false, isPlaying: Boolean = true) {
        val p = mediaPlayer ?: return
        pausedByUser = !isPlaying
        com.sound.to.haptics.settings.SessionEffects.attach(p.audioSessionId, withSpatial = true)
        _uiState.update {
            it.copy(playerState = it.playerState.copy(
                isPlaying = isPlaying,
                duration = p.duration,
                currentPosition = p.currentPosition,
                fileName = if (isDemo) "Demo" else activeLibrarySong?.title ?: "Haptic Track",
                artist = if (isDemo) DEMO_ARTIST else activeLibrarySong?.artist ?: "Imported audio",
            ))
        }
        if (isPlaying) startProgressTracker()
    }

    private fun startProgressTracker() {
        progressJob?.cancel()
        progressJob = viewModelScope.launch {
            while (true) {
                val p = mediaPlayer
                if (p != null && p.isPlaying) {
                    _uiState.update { it.copy(playerState = it.playerState.copy(currentPosition = p.currentPosition)) }
                    if (AppSettings.state.value.automix) maybeStartMix(p) else com.sound.to.haptics.haptics.automix.MixOverview.clear()
                }
                delay(100)
            }
        }
    }

    private var pausedByUser = false

    private val stopOutputWatch = com.sound.to.haptics.settings.OutputDevices.watch(
        application,
        onBluetoothConnected = {
            val p = mediaPlayer
            if (p != null && !pausedByUser && !runCatching { p.isPlaying }.getOrDefault(true)) togglePlayPause()
        },
        onUsbChanged = {},
        onBluetoothSettled = ::onBluetoothSettled,
    )

    fun stopPlayback() {
        pausedByUser = true
        mediaPlayer?.takeIf { it.isPlaying }?.pause()
        motor.resync()
        _uiState.update { it.copy(playerState = it.playerState.copy(isPlaying = false)) }
    }

    fun togglePlayPause() {
        val p = mediaPlayer ?: return
        pausedByUser = p.isPlaying
        if (!p.isPlaying && routeStale()) return replayFromHere(currentPlaybackPath ?: return, p)
        if (p.isPlaying) {
            p.pause()
            mixRun?.pause()
            motor.resync()
            _uiState.update { it.copy(playerState = it.playerState.copy(isPlaying = false)) }
        } else {
            p.start()
            mixRun?.resume()
            motor.resync()
            _uiState.update { it.copy(playerState = it.playerState.copy(isPlaying = true)) }
            startProgressTracker()
        }
    }

    fun seekTo(pos: Int) {
        if (mixJob != null) cancelMix()
        mediaPlayer?.seekTo(pos)
        motor.resync()
        _uiState.update { it.copy(playerState = it.playerState.copy(currentPosition = pos)) }
    }

    fun skipForward() {
        val p = mediaPlayer ?: return
        seekTo((p.currentPosition + 10000).coerceAtMost(p.duration))
    }

    fun skipSong(step: Int) {
        val songs = _librarySongs.value
        if (step < 0 && (mediaPlayer?.currentPosition ?: 0) > RESTART_THRESHOLD_MS) { seekTo(0); return }
        val target = queueTarget(songs.map { it.id }, activeLibrarySong?.id, step) ?: return
        playLibrarySong(songs[target])
    }

    fun skipBackward() {
        val p = mediaPlayer ?: return
        seekTo((p.currentPosition - 10000).coerceAtLeast(0))
    }

    private fun reportPlaybackError(message: String, error: Exception? = null) {
        if (error == null) Log.e(TAG, message) else Log.e(TAG, message, error)
        mixHandover?.second?.let { runCatching { it.release() } }
        mixHandover = null
        releaseAllPlayers()
        _uiState.update {
            it.copy(
                conversionStage = ConversionStage.ERROR,
                playerState = it.playerState.copy(isPlaying = false),
                errorMessage = message,
            )
        }
    }

    private fun onPlaybackFinished() {
        progressJob?.cancel()
        progressJob = null
        _uiState.update { it.copy(playerState = it.playerState.copy(isPlaying = false, currentPosition = 0)) }
        if (AppSettings.state.value.automix) nextLibrarySong()?.let { playLibrarySong(it) }
    }

    fun resetToIdle() {
        releaseAllPlayers()
        currentPlaybackSource = PlaybackSource.NONE
        currentPlaybackPath = null
        activeLibrarySong = null
        currentLayerAnalysis = null
        currentOnsetEvents = emptyList()
        _uiState.update {
            it.copy(
                transientPlaying = false,
                conversionStage = ConversionStage.IDLE,
                progress = 0f,
                selectedSourceName = null,
                errorMessage = null,
                playerState = PlayerState(),
            )
        }
    }

    fun updateSensitivity(v: Float) {
        AppSettings.setHapticStrength(v)
        _uiState.update { it.copy(sensitivity = v.coerceIn(0f, 1f)) }
    }

    fun toggleHapticPreview(enabled: Boolean) {
        _uiState.update { it.copy(hapticPreviewEnabled = enabled) }
        motor.muted = !enabled
        if (motor.active) return
        val player = mediaPlayer ?: return
        val pos = player.currentPosition
        val wasPlaying = player.isPlaying

        when (currentPlaybackSource) {
            PlaybackSource.FILE -> {
                val file = currentPlaybackPath ?: currentHapticFile ?: return
                playFromFile(file)
                seekTo(pos)
                if (!wasPlaying) stopPlayback()
            }
            PlaybackSource.DEMO -> {
                releaseAllPlayers()
                try {
                    startDemoPlayback(position = pos, autoStart = wasPlaying)
                    _uiState.update { it.copy(conversionStage = ConversionStage.SUCCESS) }
                } catch (e: Exception) {
                    Log.e("SoundToHaptics", "Demo restart failed", e)
                }
            }
            PlaybackSource.NONE -> Unit
        }
    }

    private fun releaseAllPlayers() {
        splitPlayback = false
        feelStale = false
        mixJob?.cancel()
        mixJob = null
        mixRun?.release()
        mixRun = null
        mixEaseJob?.cancel()
        mixEaseJob = null
        mixIncoming?.second?.let { runCatching { it.release() } }
        mixIncoming = null
        com.sound.to.haptics.haptics.AutoMix.state.value = null
        com.sound.to.haptics.haptics.automix.MixOverview.clear()
        if (mixHandover == null || !motor.isFollowing(mixHandover?.second)) motor.stop()
        progressJob?.cancel()
        mainHandler.removeCallbacksAndMessages(null)
        try { mediaPlayer?.release() } catch (_: Exception) {}
        mediaPlayer = null
    }

    private val hapticGuardJob = viewModelScope.launch { com.sound.to.haptics.haptics.HapticGuard.rekicks.collect { rekickHaptics() } }

    private fun rekickHaptics() {
        if (motor.active) return motor.renew()
        if (splitPlayback) return
        val carrier = mediaPlayer ?: return
        if (!runCatching { carrier.isPlaying }.getOrDefault(false)) return
        runCatching {
            carrier.pause()
            carrier.start()
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopOutputWatch()
        hapticGuardJob.cancel()
        cancelActiveConversion()
        try { getApplication<Application>().unregisterReceiver(bluetoothReceiver) } catch (_: Exception) {}
        releaseAllPlayers()
    }
}
