package com.sound.to.haptics.bitchord.data.sources

import com.sound.to.haptics.bitchord.data.Http
import com.sound.to.haptics.bitchord.data.TrackLog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Request
import java.io.File
import java.io.OutputStream
import java.util.Locale
import kotlin.coroutines.coroutineContext
import kotlin.math.ceil
import kotlin.math.max

internal object SourceFiles {
    private const val TAG = "BitChord"

    enum class Container(val extension: String, val codec: String?) {
        FLAC("flac", "flac"),
        WAV("wav", "wav"),
        MP4("m4a", null),
        MP3("mp3", "mp3"),
        ADTS("aac", "aac"),
        OGG("ogg", null),
        WEBM("webm", null),
    }

    sealed interface Probe {
        data class File(val container: Container, val totalBytes: Long?) : Probe

        data class Manifest(val dash: Boolean) : Probe
    }

    suspend fun keepable(stream: SourceStream): SourceStream? {
        val probe = probe(stream.url, stream.headers, stream.format.codec) ?: run {
            TrackLog.d(TAG, "${stream.format.summary}: not a file haptics can be built from; passing")
            return null
        }
        if (probe !is Probe.File) return stream
        val described = stream.format.copy(codec = stream.format.codec ?: probe.container.codec ?: probe.container.extension)
        val measured = estimatedKbps(probe.totalBytes, stream.durationSec)
            ?.takeIf { described.kbps == null && described.isLossless != true }
        return stream.copy(format = if (measured != null) described.copy(kbps = measured, kbpsInferred = true) else described)
    }

    internal fun estimatedKbps(totalBytes: Long?, durationSec: Int?): Int? {
        if (totalBytes == null || durationSec == null || durationSec <= 0) return null
        return (totalBytes * 8 / 1000 / durationSec).toInt().takeIf { it > 0 }
    }

    suspend fun download(stream: SourceStream, dir: File, stem: String): File = withContext(Dispatchers.IO) {
        val probe = probe(stream.url, stream.headers, stream.format.codec) ?: error("The source sent something that isn't audio")
        val extension = when (probe) {
            is Probe.Manifest -> "m4a"
            is Probe.File -> probe.container.extension
        }
        val target = File(dir, "$stem.$extension")
        try {
            target.outputStream().buffered().use { sink ->
                when (probe) {
                    is Probe.Manifest -> writeManifest(stream.url, stream.headers, probe.dash, sink)
                    is Probe.File -> fetchDirect(stream.url, stream.headers, sink)
                }
            }
            if (target.length() <= 0L) error("The source sent no audio")
            target
        } catch (e: Throwable) {
            target.delete()
            throw e
        }
    }

    private fun request(url: String, headers: Map<String, String>) =
        Request.Builder().url(url).apply { headers.forEach { (name, value) -> header(name, value) } }

    private suspend fun fetchDirect(url: String, headers: Map<String, String>, sink: OutputStream) {
        Http.client.newCall(request(url, headers).build()).execute().use { response ->
            if (response.code !in 200..299) error("Download failed (HTTP ${response.code})")
            val body = response.body ?: error("Download failed: empty response")
            val total = response.header("Content-Length")?.toLongOrNull()?.takeIf { it > 0 }
            val source = body.byteStream()
            val buffer = ByteArray(64 * 1024)
            var written = 0L
            while (true) {
                coroutineContext.ensureActive()
                val read = source.read(buffer)
                if (read == -1) break
                sink.write(buffer, 0, read)
                written += read
            }
            if (total != null && written < total) error("Download stopped at ${written}B of $total")
            if (written == 0L) error("Download failed: nothing was sent")
        }
    }

    private suspend fun writeManifest(url: String, headers: Map<String, String>, dash: Boolean, sink: OutputStream) {
        fun fetch(target: String): ByteArray =
            Http.client.newCall(request(target, headers).build()).execute().use { response ->
                if (!response.isSuccessful) error("Segment failed (HTTP ${response.code})")
                response.body?.bytes() ?: error("Empty segment")
            }

        val base = url.toHttpUrlOrNull() ?: error("Invalid manifest URL")
        val index = String(fetch(url), Charsets.UTF_8)
        val (initRef, mediaRefs) = if (dash) dashSegments(index) else hlsSegments(index)
        fun resolve(ref: String) = base.resolve(ref)?.toString() ?: error("Invalid segment URL")
        sink.write(fetch(resolve(initRef)))
        for (ref in mediaRefs) {
            coroutineContext.ensureActive()
            val segment = fetch(resolve(ref))
            boxes(segment).filter { it.type != "styp" && it.type != "sidx" }.forEach {
                sink.write(segment, it.offset, it.size)
            }
        }
    }

    internal suspend fun probe(
        url: String,
        headers: Map<String, String>,
        statedCodec: String? = null,
    ): Probe? = withContext(Dispatchers.IO) {
        runCatching {
            val call = request(url, headers).header("Range", "bytes=0-${PROBE_BYTES - 1}").build()
            Http.client.newCall(call).execute().use { response ->
                if (response.code !in 200..299) return@use null
                val total = if (response.code == 206) {
                    response.header("Content-Range")?.substringAfter('/', "")?.toLongOrNull()
                } else {
                    response.header("Content-Length")?.toLongOrNull()
                }?.takeIf { it > 0 }
                val source = response.body?.source() ?: return@use null
                source.request(PROBE_BYTES.toLong())
                val head = source.buffer.readByteArray(minOf(source.buffer.size, PROBE_BYTES.toLong()))
                sniff(head, response.header("Content-Type").orEmpty(), statedCodec, total)
            }
        }.onFailure {
            if (it is CancellationException) throw it
            TrackLog.w(TAG, "could not probe source file: ${it.message}")
        }.getOrNull()
    }

    internal fun sniff(head: ByteArray, contentType: String, statedCodec: String?, totalBytes: Long?): Probe? {
        val type = contentType.lowercase(Locale.ROOT)
        val text = String(head, Charsets.ISO_8859_1).removePrefix("ï»¿").trimStart()
        if ("mpegurl" in type || text.startsWith("#EXTM3U")) return Probe.Manifest(dash = false)
        if ("dash+xml" in type || "<MPD" in text) return Probe.Manifest(dash = true)
        return containerOf(head, statedCodec)?.let { Probe.File(it, totalBytes) }
    }

    private fun containerOf(head: ByteArray, statedCodec: String?): Container? {
        fun at(offset: Int, ascii: String) = head.size >= offset + ascii.length &&
            ascii.indices.all { head[offset + it] == ascii[it].code.toByte() }
        return when {
            at(0, "fLaC") -> Container.FLAC
            at(0, "RIFF") && at(8, "WAVE") -> Container.WAV
            at(4, "ftyp") -> Container.MP4
            at(0, "OggS") -> Container.OGG
            head.size >= 4 && head[0] == 0x1A.toByte() && head[1] == 0x45.toByte() &&
                head[2] == 0xDF.toByte() && head[3] == 0xA3.toByte() -> Container.WEBM
            at(0, "ID3") -> if (statedCodec.equals("aac", ignoreCase = true)) Container.ADTS else Container.MP3
            head.size >= 2 && head[0] == 0xFF.toByte() -> {
                val second = head[1].toInt() and 0xFF
                when {
                    second and 0xF6 == 0xF0 -> Container.ADTS
                    second and 0xE0 == 0xE0 && second and 0x06 != 0 -> Container.MP3
                    else -> null
                }
            }
            else -> null
        }
    }

    internal fun hlsSegments(playlist: String): Pair<String, List<String>> {
        if (!playlist.startsWith("#EXTM3U")) error("Invalid HLS playlist")
        if (playlist.contains("#EXT-X-KEY:") && !playlist.contains("METHOD=NONE")) {
            error("Encrypted HLS cannot be used")
        }
        val init = Regex("""#EXT-X-MAP:.*URI="([^"]+)"""").find(playlist)?.groupValues?.get(1)
            ?: error("HLS playlist has no initialisation segment")
        val media = playlist.lineSequence().map(String::trim)
            .filter { it.isNotEmpty() && !it.startsWith('#') }
            .toList()
        if (media.isEmpty()) error("HLS playlist has no fragments")
        return init to media
    }

    internal fun dashSegments(manifest: String): Pair<String, List<String>> {
        if (Regex("<ContentProtection", RegexOption.IGNORE_CASE).containsMatchIn(manifest)) {
            error("Encrypted DASH cannot be used")
        }
        if (Regex("<Period[\\s>]").findAll(manifest).count() > 1) error("Multi-period DASH cannot be used")
        val rendition = bestRendition(manifest)
        val scope = rendition?.takeIf { Regex("<SegmentTemplate", RegexOption.IGNORE_CASE).containsMatchIn(it) }
            ?: manifest
        val template = Regex("<SegmentTemplate([^>]*)>", RegexOption.IGNORE_CASE).find(scope)?.groupValues?.get(1)
            ?: error("DASH manifest has no segment template")
        fun attr(name: String) =
            Regex("""\b$name\s*=\s*"([^"]*)"""", RegexOption.IGNORE_CASE).find(template)?.groupValues?.get(1)

        val initialization = attr("initialization")?.let(::unescape) ?: error("DASH manifest has no initialization segment")
        val mediaTemplate = attr("media")?.let(::unescape) ?: error("DASH manifest has no media template")
        if (!mediaTemplate.contains("\$Number\$")) error("Unsupported DASH media template")
        val timescale = attr("timescale")?.toDoubleOrNull()?.takeIf { it > 0 } ?: 1.0
        val startNumber = attr("startNumber")?.toIntOrNull() ?: 1

        var count = 0
        Regex("<SegmentTimeline>(.*?)</SegmentTimeline>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            .find(scope)?.groupValues?.get(1)
            ?.let { timeline ->
                Regex("<S\\b([^>]*)/?>", RegexOption.IGNORE_CASE).findAll(timeline).forEach { entry ->
                    val body = entry.groupValues[1]
                    if (Regex("""\bd\s*=\s*"\d+"""").containsMatchIn(body)) {
                        count += (Regex("""\br\s*=\s*"(\d+)"""").find(body)?.groupValues?.get(1)?.toIntOrNull() ?: 0) + 1
                    }
                }
            }
        if (count == 0) {
            val d = attr("duration")?.toLongOrNull()?.takeIf { it > 0 }
                ?: error("DASH manifest has neither a timeline nor a segment duration")
            val total = Regex("""mediaPresentationDuration\s*=\s*"([^"]*)"""").find(manifest)
                ?.groupValues?.get(1)?.let(::isoSeconds)
                ?: error("DASH manifest states no duration")
            count = max(1, ceil(total / (d / timescale)).toInt())
        }
        return initialization to (0 until count).map { mediaTemplate.replace("\$Number\$", (startNumber + it).toString()) }
    }

    private fun bestRendition(manifest: String): String? =
        Regex(
            """<Representation\b([^>]*?)(?:/>|>(.*?)</Representation>)""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
        ).findAll(manifest).maxWithOrNull(
            compareBy<MatchResult>(
                { Regex("""\bcodecs\s*=\s*"(flac|alac)""", RegexOption.IGNORE_CASE).containsMatchIn(it.groupValues[1]) },
                {
                    Regex("""\bbandwidth\s*=\s*"(\d+)"""", RegexOption.IGNORE_CASE).find(it.groupValues[1])
                        ?.groupValues?.get(1)?.toLongOrNull() ?: 0L
                },
            ),
        )?.groupValues?.get(2)

    private fun unescape(value: String) = value
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&apos;", "'")
        .replace("&amp;", "&")

    private fun isoSeconds(value: String): Double? {
        val match = Regex("""PT(?:(\d+(?:\.\d+)?)H)?(?:(\d+(?:\.\d+)?)M)?(?:(\d+(?:\.\d+)?)S)?""")
            .find(value) ?: return null
        val (h, m, s) = match.destructured
        val seconds = (h.toDoubleOrNull() ?: 0.0) * 3600 + (m.toDoubleOrNull() ?: 0.0) * 60 + (s.toDoubleOrNull() ?: 0.0)
        return seconds.takeIf { it > 0 }
    }

    class Box(val offset: Int, val size: Int, val type: String)

    internal fun boxes(bytes: ByteArray): List<Box> {
        val out = mutableListOf<Box>()
        var pos = 0
        while (pos + 8 <= bytes.size) {
            var size = readU32(bytes, pos)
            var header = 8
            if (size == 1L) {
                if (pos + 16 > bytes.size) break
                size = (readU32(bytes, pos + 8) shl 32) or readU32(bytes, pos + 12)
                header = 16
            } else if (size == 0L) {
                size = (bytes.size - pos).toLong()
            }
            if (size < header || pos + size > bytes.size) break
            out += Box(pos, size.toInt(), String(bytes, pos + 4, 4, Charsets.ISO_8859_1))
            pos += size.toInt()
        }
        return out
    }

    private fun readU32(b: ByteArray, off: Int): Long =
        ((b[off].toLong() and 0xFF) shl 24) or ((b[off + 1].toLong() and 0xFF) shl 16) or
            ((b[off + 2].toLong() and 0xFF) shl 8) or (b[off + 3].toLong() and 0xFF)

    private const val PROBE_BYTES = 512
}
