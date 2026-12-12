package com.sound.to.haptics.haptics.timeline

import android.content.Context
import android.os.Build
import android.os.SystemClock
import com.sound.to.haptics.haptics.HapticLayout
import com.sound.to.haptics.haptics.stems.TransientTrack
import com.sound.to.haptics.settings.AppSettings
import com.sound.to.haptics.settings.TransientSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.IOException
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketTimeoutException

object PcLink {
    const val PORT = 47820
    const val DISCOVERY_PORT = 47821
    private const val MAGIC = "STH1"
    private const val CONNECT_TIMEOUT_MS = 2500
    private const val MAX_MESSAGE = 1 shl 16

    data class Pc(val name: String, val host: String, val port: Int)

    enum class Stage { SENDING, RECEIVING }

    class Unavailable : Exception("No PC is connected")

    class PcException(message: String) : Exception(message)

    val paired: Boolean get() = AppSettings.state.value.let { it.pcHost.isNotBlank() && it.pcToken.isNotBlank() }

    suspend fun discover(timeoutMs: Long = 1500L): List<Pc> = withContext(Dispatchers.IO) {
        DatagramSocket().use { socket ->
            socket.broadcast = true
            socket.soTimeout = 250
            val probe = "$MAGIC?".toByteArray()
            val targets = linkedSetOf<InetAddress>(InetAddress.getByName("255.255.255.255"))
            runCatching {
                java.net.NetworkInterface.getNetworkInterfaces().toList()
                    .filter { it.isUp && !it.isLoopback }
                    .flatMap { it.interfaceAddresses }
                    .filter { it.address is java.net.Inet4Address && it.address.isSiteLocalAddress }
                    .forEach { a ->
                        a.broadcast?.let(targets::add)
                        if (a.networkPrefixLength >= 24) {
                            val b = a.address.address
                            for (i in 1..254) targets += InetAddress.getByAddress(byteArrayOf(b[0], b[1], b[2], i.toByte()))
                        }
                    }
            }
            repeat(2) {
                targets.forEach { t -> runCatching { socket.send(DatagramPacket(probe, probe.size, t, DISCOVERY_PORT)) } }
            }
            val found = linkedMapOf<String, Pc>()
            val buffer = ByteArray(1024)
            val deadline = SystemClock.elapsedRealtime() + timeoutMs
            while (SystemClock.elapsedRealtime() < deadline) {
                val packet = DatagramPacket(buffer, buffer.size)
                try {
                    socket.receive(packet)
                } catch (_: SocketTimeoutException) {
                    continue
                }
                val text = String(packet.data, 0, packet.length)
                if (!text.startsWith("$MAGIC!")) continue
                val json = runCatching { JSONObject(text.substring(MAGIC.length + 1)) }.getOrNull() ?: continue
                val host = packet.address?.hostAddress ?: continue
                found[host] = Pc(json.optString("name", host), host, json.optInt("port", PORT))
            }
            found.values.toList()
        }
    }

    suspend fun pair(host: String, port: Int, code: String): Pc = session(host, port) { io ->
        io.send(JSONObject().put("cmd", "pair").put("code", code.trim()).put("device", "${Build.MANUFACTURER} ${Build.MODEL}"))
        val reply = io.receive()
        if (!reply.optBoolean("ok")) throw PcException(reply.optString("error", "The PC refused the code"))
        val pc = Pc(reply.optString("name", host), host, port)
        AppSettings.setPairedPc(host, port, pc.name, reply.getString("token"))
        pc
    }

    suspend fun convert(context: Context, continuousOgg: File, onStage: (Stage, Float) -> Unit): HapticTimeline {
        val s = AppSettings.state.value
        if (!paired) throw Unavailable()
        onStage(Stage.SENDING, 0f)
        val flac = File(context.cacheDir, "pc_${System.nanoTime()}.flac")
        try {
            val encoded = TransientTrack.runFfmpeg(
                "-y -i \"${continuousOgg.absolutePath}\" -vn -af \"${HapticLayout.MUSIC_PAIR}\" -ar 44100 -c:a flac -compression_level 0 \"${flac.absolutePath}\"",
            )
            if (!encoded || flac.length() == 0L) throw PcException("The song couldn't be prepared for the PC")
            val bytes = try {
                session(s.pcHost, s.pcPort, readTimeoutMs = 300_000) { io ->
                    io.send(JSONObject().put("cmd", "convert").put("token", s.pcToken).put("name", continuousOgg.nameWithoutExtension).put("size", flac.length()))
                    io.sendFile(flac) { onStage(Stage.SENDING, it) }
                    onStage(Stage.RECEIVING, 0f)
                    var result: ByteArray? = null
                    while (result == null) {
                        val message = io.receive()
                        when (message.optString("stage")) {
                            "progress" -> onStage(Stage.RECEIVING, 0.9f * message.optDouble("progress", 0.0).toFloat().coerceIn(0f, 1f))
                            "done" -> {
                                val size = message.optLong("size", -1L)
                                if (size !in 1..HapticTimeline.MAX_BYTES.toLong()) throw PcException("The PC sent an invalid result")
                                result = io.receiveBytes(size.toInt()) { onStage(Stage.RECEIVING, 0.9f + 0.1f * it) }
                                val vocals = message.optLong("vocals", 0L)
                                if (vocals in 1..TransientBake.MAX_VOCAL_BYTES && message.optInt("vocal_rate") == TransientBake.VOCAL_RATE) {
                                    TransientBake.saveVocals(continuousOgg, io.receiveBytes(vocals.toInt()) {})
                                } else {
                                    TransientBake.delete(continuousOgg)
                                }
                            }
                            "error" -> {
                                if (message.optString("code") == "unpaired") {
                                    AppSettings.setPairedPc(s.pcHost, s.pcPort, s.pcName, "")
                                    throw Unavailable()
                                }
                                throw PcException(message.optString("error", "The PC couldn't convert this song"))
                            }
                        }
                    }
                    result
                }
            } catch (e: IOException) {
                throw PcException("The connection to the PC dropped")
            }
            onStage(Stage.RECEIVING, 1f)
            return TimelineStore.save(continuousOgg, bytes) ?: throw PcException("The PC sent a result this app can't read")
        } finally {
            flac.delete()
        }
    }

    suspend fun buildTimeline(context: Context, continuousOgg: File, onStage: (Stage?, Float) -> Unit): HapticTimeline? =
        if (AppSettings.state.value.transientSource == TransientSource.PC) {
            convert(context, continuousOgg) { stage, p -> onStage(stage, p) }.also { TransientBake.bake(context, continuousOgg, it) }
        } else {
            onStage(null, 0f)
            TimelineStore.analyzeOnDevice(context, continuousOgg) { onStage(null, it) }
        }

    private suspend fun <T> session(host: String, port: Int, readTimeoutMs: Int = 15_000, block: (Io) -> T): T =
        withContext(Dispatchers.IO) {
            Socket().use { socket ->
                coroutineScope {
                    val closer = launch {
                        try {
                            awaitCancellation()
                        } finally {
                            runCatching { socket.close() }
                        }
                    }
                    try {
                        try {
                            socket.connect(InetSocketAddress(host, port), CONNECT_TIMEOUT_MS)
                        } catch (e: Exception) {
                            if (e is kotlinx.coroutines.CancellationException) throw e
                            throw Unavailable()
                        }
                        socket.soTimeout = readTimeoutMs
                        val io = Io(
                            DataInputStream(BufferedInputStream(socket.getInputStream())),
                            DataOutputStream(BufferedOutputStream(socket.getOutputStream(), 1 shl 16)),
                        )
                        io.output.write(MAGIC.toByteArray())
                        block(io)
                    } finally {
                        closer.cancel()
                    }
                }
            }
        }

    private class Io(val input: DataInputStream, val output: DataOutputStream) {
        fun send(json: JSONObject) {
            val bytes = json.toString().toByteArray()
            output.writeInt(bytes.size)
            output.write(bytes)
            output.flush()
        }

        fun receive(): JSONObject {
            val size = input.readInt()
            if (size !in 1..MAX_MESSAGE) throw PcException("The PC sent a malformed reply")
            val bytes = ByteArray(size)
            input.readFully(bytes)
            return JSONObject(String(bytes))
        }

        fun sendFile(file: File, onProgress: (Float) -> Unit) {
            val total = file.length().coerceAtLeast(1L)
            var sent = 0L
            val buffer = ByteArray(1 shl 16)
            file.inputStream().use { stream ->
                while (true) {
                    val n = stream.read(buffer)
                    if (n < 0) break
                    output.write(buffer, 0, n)
                    sent += n
                    onProgress(sent.toFloat() / total)
                }
            }
            output.flush()
        }

        fun receiveBytes(size: Int, onProgress: (Float) -> Unit): ByteArray {
            val bytes = ByteArray(size)
            var read = 0
            while (read < size) {
                val n = input.read(bytes, read, minOf(1 shl 16, size - read))
                if (n < 0) throw PcException("The PC closed the connection early")
                read += n
                onProgress(read.toFloat() / size)
            }
            return bytes
        }
    }
}

object PcPrompt {
    enum class State { NONE, CONNECT, MISSING }

    private val _state = MutableStateFlow(State.NONE)
    val state: StateFlow<State> = _state.asStateFlow()
    private var retry: (() -> Unit)? = null

    fun ask(onConnected: () -> Unit) {
        retry = onConnected
        _state.value = State.MISSING
    }

    fun connect() {
        _state.value = State.CONNECT
    }

    fun connected() {
        _state.value = State.NONE
        retry?.invoke()
        retry = null
    }

    fun useOnDevice() {
        AppSettings.setTransientSource(TransientSource.DEVICE)
        connected()
    }

    fun useContinuous() {
        AppSettings.setHapticEngine(com.sound.to.haptics.settings.HapticEngine.CONTINUOUS)
        connected()
    }

    fun dismiss() {
        _state.value = State.NONE
        retry = null
    }
}
