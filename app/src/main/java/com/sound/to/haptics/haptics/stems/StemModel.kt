package com.sound.to.haptics.haptics.stems

import android.app.ActivityManager
import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlin.coroutines.coroutineContext

object StemModel {
    private const val REVISION = "486643021f18a4d057d282fff1d11b89a30e9887"
    private const val BASE_URL = "https://huggingface.co/Best-Practice/spleeter-4stems-onnx/resolve/$REVISION/"

    private class Part(val stem: Stem, val fileName: String, val size: Long, val sha256: String)

    private val PARTS = listOf(
        Part(Stem.VOCALS, "vocals.fp16.onnx", 19_714_141L, "db47148ab1c52709ce694893f532c91abfe3edc4d46238939570e036a22878ca"),
        Part(Stem.DRUMS, "drums.fp16.onnx", 19_714_140L, "7ae4002e5633634674f74dc3356d5875b0da894d59ce0f60e844bb8f9cb8aa92"),
        Part(Stem.BASS, "bass.fp16.onnx", 19_714_139L, "ba4c4949a27222492cca49859901a873b4b71461dc48c7c5a51f93d31eb11f55"),
        Part(Stem.OTHER, "other.fp16.onnx", 19_714_140L, "3cc59116cb7195946ab9596d8ca25984d09c0f8a70db8cf85d063132f97bc61d"),
    )

    val SIZE_BYTES: Long = PARTS.sumOf { it.size }

    private const val MIN_DEVICE_RAM_BYTES = 3_000_000_000L

    sealed interface State {
        data object Missing : State
        data class Downloading(val progress: Float) : State
        data object Ready : State
        data class Failed(val message: String) : State
        data object Unsupported : State
    }

    private val _state = MutableStateFlow<State>(State.Missing)
    val state: StateFlow<State> = _state.asStateFlow()

    private fun dir(context: Context) = File(context.filesDir, "models/spleeter")

    fun file(context: Context, stem: Stem): File = File(dir(context), PARTS.first { it.stem == stem }.fileName)

    fun isReady(context: Context): Boolean = PARTS.all { File(dir(context), it.fileName).length() == it.size }

    fun deviceCanRun(context: Context): Boolean {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return false
        val info = ActivityManager.MemoryInfo().also(am::getMemoryInfo)
        return info.totalMem >= MIN_DEVICE_RAM_BYTES
    }

    fun refresh(context: Context) {
        File(context.filesDir, "models/htdemucs_fp16weights.onnx").delete()
        if (_state.value !is State.Downloading) {
            _state.value = when {
                !deviceCanRun(context) -> State.Unsupported
                isReady(context) -> State.Ready
                else -> State.Missing
            }
        }
        if (!isReady(context) && com.sound.to.haptics.settings.AppSettings.state.value.hapticEngine ==
            com.sound.to.haptics.settings.HapticEngine.TRANSIENT
        ) {
            com.sound.to.haptics.settings.AppSettings.setHapticEngine(com.sound.to.haptics.settings.HapticEngine.CONTINUOUS)
        }
    }

    fun delete(context: Context) {
        job?.cancel()
        dir(context).deleteRecursively()
        _state.value = State.Missing
        refresh(context)
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null

    fun startDownload(context: Context) {
        if (job?.isActive == true) return
        val app = context.applicationContext
        job = scope.launch { download(app) }
    }

    private suspend fun download(context: Context) = withContext(Dispatchers.IO) {
        val folder = dir(context).apply { mkdirs() }
        var done = PARTS.filter { File(folder, it.fileName).length() == it.size }.sumOf { it.size }
        _state.value = State.Downloading(done.toFloat() / SIZE_BYTES)
        try {
            for (part in PARTS) {
                val target = File(folder, part.fileName)
                if (target.length() == part.size) continue
                val temp = File(folder, "${part.fileName}.part")
                try {
                    fetch(BASE_URL + part.fileName, temp, part) { n ->
                        done += n
                        _state.value = State.Downloading(done.toFloat() / SIZE_BYTES)
                    }
                    target.delete()
                    if (!temp.renameTo(target)) error("couldn't save the model")
                } finally {
                    temp.delete()
                }
            }
            _state.value = State.Ready
        } catch (e: kotlinx.coroutines.CancellationException) {
            _state.value = State.Missing
            throw e
        } catch (e: Exception) {
            _state.value = State.Failed(e.message ?: "download failed")
        }
    }

    private suspend fun fetch(url: String, out: File, part: Part, onBytes: (Int) -> Unit) {
        val digest = MessageDigest.getInstance("SHA-256")
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 30_000
            instanceFollowRedirects = true
        }
        try {
            if (connection.responseCode !in 200..299) error("HTTP ${connection.responseCode}")
            var written = 0L
            connection.inputStream.use { input ->
                out.outputStream().buffered(1 shl 16).use { sink ->
                    val buf = ByteArray(1 shl 16)
                    while (true) {
                        coroutineContext.ensureActive()
                        val n = input.read(buf)
                        if (n < 0) break
                        sink.write(buf, 0, n)
                        digest.update(buf, 0, n)
                        written += n
                        if (written > part.size) error("download is larger than expected")
                        onBytes(n)
                    }
                }
            }
            if (written != part.size) error("download was cut short")
        } finally {
            connection.disconnect()
        }
        val hex = digest.digest().joinToString("") { "%02x".format(it) }
        if (hex != part.sha256) error("a downloaded file didn't match its checksum")
    }
}
