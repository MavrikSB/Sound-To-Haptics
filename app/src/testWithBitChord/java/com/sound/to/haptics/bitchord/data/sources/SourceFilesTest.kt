package com.sound.to.haptics.bitchord.data.sources

import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SourceFilesTest {
    @get:Rule
    val temp = TemporaryFolder()

    private lateinit var server: MockWebServer

    private val routes = mutableMapOf<String, ByteArray>()

    @Before
    fun setUp() {
        server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val body = routes[request.requestUrl?.encodedPath.orEmpty()] ?: return MockResponse().setResponseCode(404)
                return MockResponse().setBody(Buffer().write(body))
            }
        }
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun ascii(text: String) = text.toByteArray(Charsets.ISO_8859_1)

    private fun box(type: String, payload: ByteArray = ByteArray(4)): ByteArray {
        val size = 8 + payload.size
        return byteArrayOf((size ushr 24).toByte(), (size ushr 16).toByte(), (size ushr 8).toByte(), size.toByte()) +
            ascii(type) + payload
    }

    private fun sniffed(head: ByteArray, type: String = "", codec: String? = null) =
        (SourceFiles.sniff(head, type, codec, null) as? SourceFiles.Probe.File)?.container

    @Test
    fun `recognises the containers ffmpeg is handed`() {
        assertEquals(SourceFiles.Container.FLAC, sniffed(ascii("fLaC") + ByteArray(30)))
        assertEquals(SourceFiles.Container.WAV, sniffed(ascii("RIFF\u0000\u0000\u0000\u0000WAVEfmt ")))
        assertEquals(SourceFiles.Container.MP4, sniffed(box("ftyp", ascii("M4A ")) + ByteArray(8)))
        assertEquals(SourceFiles.Container.OGG, sniffed(ascii("OggS") + ByteArray(30)))
        assertEquals(SourceFiles.Container.WEBM, sniffed(byteArrayOf(0x1A, 0x45, 0xDF.toByte(), 0xA3.toByte(), 0)))
        assertEquals(SourceFiles.Container.MP3, sniffed(ascii("ID3") + ByteArray(10)))
        assertEquals(SourceFiles.Container.ADTS, sniffed(ascii("ID3") + ByteArray(10), codec = "aac"))
        assertEquals(SourceFiles.Container.MP3, sniffed(byteArrayOf(0xFF.toByte(), 0xFB.toByte(), 0x90.toByte(), 0)))
        assertEquals(SourceFiles.Container.ADTS, sniffed(byteArrayOf(0xFF.toByte(), 0xF1.toByte(), 0x50, 0)))
    }

    @Test
    fun `a web page is not audio`() {
        assertNull(SourceFiles.sniff(ascii("<!DOCTYPE html><html>"), "text/html", null, null))
        assertNull(SourceFiles.sniff(ByteArray(0), "", null, null))
    }

    @Test
    fun `manifests are told apart by type or by their first line`() {
        assertEquals(SourceFiles.Probe.Manifest(dash = false), SourceFiles.sniff(ascii("#EXTM3U\n"), "", null, null))
        assertEquals(SourceFiles.Probe.Manifest(dash = false), SourceFiles.sniff(ByteArray(4), "application/vnd.apple.mpegurl", null, null))
        assertEquals(SourceFiles.Probe.Manifest(dash = true), SourceFiles.sniff(ascii("<?xml version=\"1.0\"?><MPD>"), "", null, null))
    }

    @Test
    fun `an HLS playlist yields its map and fragments`() {
        val (init, media) = SourceFiles.hlsSegments(
            "#EXTM3U\n#EXT-X-MAP:URI=\"init.mp4\"\n#EXTINF:4.0,\nseg1.m4s\n#EXTINF:4.0,\nseg2.m4s\n#EXT-X-ENDLIST\n",
        )
        assertEquals("init.mp4", init)
        assertEquals(listOf("seg1.m4s", "seg2.m4s"), media)
    }

    @Test
    fun `an encrypted or map-less HLS playlist is refused`() {
        assertTrue(runCatching { SourceFiles.hlsSegments("#EXTM3U\n#EXT-X-KEY:METHOD=AES-128,URI=\"k\"\n#EXT-X-MAP:URI=\"i\"\na\n") }.isFailure)
        assertTrue(runCatching { SourceFiles.hlsSegments("#EXTM3U\n#EXTINF:4.0,\nseg1.ts\n") }.isFailure)
    }

    @Test
    fun `a DASH timeline is counted with its repeats on the lossless rendition`() {
        val mpd = """
            <MPD mediaPresentationDuration="PT9S"><Period>
              <AdaptationSet>
                <Representation id="aac" codecs="mp4a.40.2" bandwidth="320000">
                  <SegmentTemplate initialization="aac/init.mp4" media="aac/${'$'}Number${'$'}.m4s" timescale="1000">
                    <SegmentTimeline><S d="4000"/></SegmentTimeline>
                  </SegmentTemplate>
                </Representation>
                <Representation id="flac" codecs="flac" bandwidth="1000">
                  <SegmentTemplate initialization="flac/init.mp4" media="flac/${'$'}Number${'$'}.m4s?x=1&amp;y=2" startNumber="0" timescale="1000">
                    <SegmentTimeline><S d="4000" r="1"/><S d="1000"/></SegmentTimeline>
                  </SegmentTemplate>
                </Representation>
              </AdaptationSet>
            </Period></MPD>
        """.trimIndent()

        val (init, media) = SourceFiles.dashSegments(mpd)

        assertEquals("flac/init.mp4", init)
        assertEquals(listOf("flac/0.m4s?x=1&y=2", "flac/1.m4s?x=1&y=2", "flac/2.m4s?x=1&y=2"), media)
    }

    @Test
    fun `a DASH template without a timeline is counted from the stated duration`() {
        val mpd = """
            <MPD mediaPresentationDuration="PT1M0.5S"><Period>
              <SegmentTemplate initialization="i.mp4" media="s-${'$'}Number${'$'}.m4s" duration="10" timescale="1"/>
              <Representation id="a" bandwidth="1"/>
            </Period></MPD>
        """.trimIndent()

        val (_, media) = SourceFiles.dashSegments(mpd)

        assertEquals(7, media.size)
        assertEquals("s-1.m4s", media.first())
    }

    @Test
    fun `protected DASH is refused`() {
        val mpd = """<MPD><Period><ContentProtection schemeIdUri="urn:uuid:edef"/>
            <SegmentTemplate initialization="i" media="${'$'}Number${'$'}" duration="1"/></Period></MPD>"""
        assertTrue(runCatching { SourceFiles.dashSegments(mpd) }.isFailure)
    }

    @Test
    fun `a stated length gives a bitrate only when both halves are known`() {
        assertEquals(320, SourceFiles.estimatedKbps(9_600_000, 240))
        assertNull(SourceFiles.estimatedKbps(9_600_000, null))
        assertNull(SourceFiles.estimatedKbps(null, 240))
        assertNull(SourceFiles.estimatedKbps(9_600_000, 0))
    }

    @Test
    fun `a direct file is saved under its real container`() = runBlocking {
        val flac = ascii("fLaC") + ByteArray(2048) { it.toByte() }
        routes["/track"] = flac

        val file = SourceFiles.download(SourceStream(server.url("/track").toString()), temp.root, "stem")

        assertEquals("stem.flac", file.name)
        assertArrayEquals(flac, file.readBytes())
    }

    @Test
    fun `an HLS rendition is joined into one playable file without segment indexes`() = runBlocking {
        val init = box("ftyp", ascii("iso6")) + box("moov")
        val moof = box("moof") + box("mdat", ByteArray(16) { 7 })
        routes["/hls/main.m3u8"] = ascii("#EXTM3U\n#EXT-X-MAP:URI=\"init.mp4\"\n#EXTINF:4,\na.m4s\n#EXTINF:4,\nb.m4s\n")
        routes["/hls/init.mp4"] = init
        routes["/hls/a.m4s"] = box("styp") + box("sidx") + moof
        routes["/hls/b.m4s"] = moof

        val file = SourceFiles.download(SourceStream(server.url("/hls/main.m3u8").toString()), temp.root, "stem")

        assertEquals("stem.m4a", file.name)
        assertArrayEquals(init + moof + moof, file.readBytes())
        assertEquals(listOf("ftyp", "moov", "moof", "mdat", "moof", "mdat"), SourceFiles.boxes(file.readBytes()).map { it.type })
    }

    @Test
    fun `nothing is left behind when the source is not audio`() = runBlocking {
        routes["/page"] = ascii("<html>nope</html>")

        val failure = runCatching { SourceFiles.download(SourceStream(server.url("/page").toString()), temp.root, "stem") }

        assertTrue(failure.isFailure)
        assertFalse(temp.root.listFiles().orEmpty().any { it.name.startsWith("stem") })
    }

    @Test
    fun `keepable passes on a page and names a file's codec from its bytes`() = runBlocking {
        routes["/page"] = ascii("<html>nope</html>")
        routes["/song"] = ascii("fLaC") + ByteArray(600)

        assertNull(SourceFiles.keepable(SourceStream(server.url("/page").toString())))
        assertEquals("flac", SourceFiles.keepable(SourceStream(server.url("/song").toString()))?.format?.codec)
    }
}
