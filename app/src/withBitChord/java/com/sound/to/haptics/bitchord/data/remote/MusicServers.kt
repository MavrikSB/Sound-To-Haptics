package com.sound.to.haptics.bitchord.data.remote

import android.content.Context
import android.content.SharedPreferences
import com.sound.to.haptics.bitchord.auth.EncryptedPrefs
import com.sound.to.haptics.bitchord.data.Http
import com.sound.to.haptics.bitchord.data.model.Song
import com.sound.to.haptics.bitchord.data.smb.SmbClient
import com.sound.to.haptics.bitchord.data.smb.SmbConfig
import com.sound.to.haptics.bitchord.data.smb.SmbShare
import com.sound.to.haptics.bitchord.data.webdav.WebDavAuth
import com.sound.to.haptics.bitchord.data.webdav.WebDavClient
import com.sound.to.haptics.bitchord.data.webdav.WebDavConfig
import com.sound.to.haptics.bitchord.data.webdav.update
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.net.URLDecoder
import kotlin.coroutines.coroutineContext

data class WebDavServer(
    val url: String = "",
    val username: String = "",
    val password: String = "",
) {
    val configured: Boolean get() = WebDavConfig.isConfigured(url)
}

object MusicServers {
    private var prefs: SharedPreferences? = null

    private val _webDav = MutableStateFlow(WebDavServer())
    val webDav: StateFlow<WebDavServer> = _webDav.asStateFlow()

    private val _smb = MutableStateFlow(SmbShare())
    val smb: StateFlow<SmbShare> = _smb.asStateFlow()

    @Synchronized
    fun init(context: Context) {
        if (prefs != null) return
        val p = EncryptedPrefs.open(context, "bitchord_music_servers", "bitchord_music_servers_plain")
        prefs = p
        fun read(key: String) = p.getString(key, "").orEmpty()
        setWebDav(WebDavServer(read("webdav_url"), read("webdav_username"), read("webdav_password")), persist = false)
        setSmb(
            SmbShare(read("smb_host"), read("smb_share"), read("smb_path"), read("smb_username"), read("smb_password")),
            persist = false,
        )
    }

    fun setWebDav(server: WebDavServer, persist: Boolean = true) {
        val tidy = server.copy(url = WebDavConfig.normalizeUrl(server.url), username = server.username.trim())
        _webDav.value = tidy
        WebDavAuth.update(tidy.url, tidy.username, tidy.password)
        if (persist) {
            prefs?.edit()
                ?.putString("webdav_url", tidy.url)
                ?.putString("webdav_username", tidy.username)
                ?.putString("webdav_password", tidy.password)
                ?.apply()
        }
    }

    fun setSmb(share: SmbShare, persist: Boolean = true) {
        val tidy = share.copy(
            host = share.host.trim(),
            share = share.share.trim().trim('/'),
            basePath = share.folder,
            username = share.username.trim(),
        )
        _smb.value = tidy
        if (persist) {
            prefs?.edit()
                ?.putString("smb_host", tidy.host)
                ?.putString("smb_share", tidy.share)
                ?.putString("smb_path", tidy.basePath)
                ?.putString("smb_username", tidy.username)
                ?.putString("smb_password", tidy.password)
                ?.apply()
        }
    }

    fun isLibrary(browseId: String): Boolean = browseId == WebDavConfig.BROWSE_ID || browseId == SmbConfig.BROWSE_ID

    fun isRemoteTrack(videoId: String): Boolean = WebDavConfig.isWebDavId(videoId) || SmbConfig.isSmbId(videoId)

    suspend fun songs(browseId: String): List<Song> = when (browseId) {
        WebDavConfig.BROWSE_ID -> {
            val server = webDav.value
            WebDavClient.listAudio(server.url, server.username, server.password).getOrThrow()
                .map { WebDavConfig.songFor(it.url, parentFolderName(it.url)) }
        }
        SmbConfig.BROWSE_ID -> {
            val share = smb.value
            SmbClient.listAudio(share).getOrThrow().map { path ->
                SmbConfig.songFor(share.host, share.share, path, path.substringBeforeLast('/', "").substringAfterLast('/'))
            }
        }
        else -> emptyList()
    }

    suspend fun download(videoId: String, dir: File, stem: String): File {
        val extension = videoId.substringAfterLast('/').substringAfterLast('.', "").lowercase().ifBlank { "audio" }
        val dest = File(dir, "$stem.$extension")
        try {
            WebDavConfig.fileUrlOf(videoId)?.let { url ->
                fetch(url, dest)
                return dest
            }
            val share = smb.value
            val path = SmbConfig.pathOf(videoId, share.share) ?: error("This song's server is no longer set up")
            SmbClient.copyTo(share, path, dest)
            return dest
        } catch (e: Throwable) {
            dest.delete()
            throw e
        }
    }

    private suspend fun fetch(url: String, dest: File) = withContext(Dispatchers.IO) {
        Http.client.newCall(Request.Builder().url(url).build()).execute().use { response ->
            if (!response.isSuccessful) error("The server answered ${response.code}")
            val input = response.body?.byteStream() ?: error("The server sent nothing")
            dest.outputStream().buffered().use { out ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    coroutineContext.ensureActive()
                    val read = input.read(buffer)
                    if (read == -1) break
                    out.write(buffer, 0, read)
                }
            }
        }
        if (dest.length() <= 0L) error("The server sent nothing")
    }

    internal fun parentFolderName(fileUrl: String): String? = runCatching {
        val path = java.net.URI(fileUrl).rawPath.orEmpty().trimEnd('/')
        val parent = path.substringBeforeLast('/', "").substringAfterLast('/').trim()
        URLDecoder.decode(parent, "UTF-8").takeIf { it.isNotBlank() }
    }.getOrNull()
}
