package com.sound.to.haptics.bitchord.data.smb

import com.hierynomus.msdtyp.AccessMask
import com.hierynomus.msfscc.FileAttributes
import com.hierynomus.mssmb2.SMB2CreateDisposition
import com.hierynomus.mssmb2.SMB2ShareAccess
import com.hierynomus.smbj.SMBClient
import com.hierynomus.smbj.auth.AuthenticationContext
import com.hierynomus.smbj.share.DiskShare
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.EnumSet
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

data class SmbShare(
    val host: String = "",
    val share: String = "",
    val basePath: String = "",
    val username: String = "",
    val password: String = "",
) {
    val configured: Boolean get() = SmbConfig.isConfigured(host, share)

    val folder: String get() = basePath.trim().replace('\\', '/').trim('/')
}

object SmbClient {
    private fun <T> withShare(target: SmbShare, block: (DiskShare) -> T): T {
        require(target.configured) { "Enter a server and a share" }
        val (host, port) = SmbConfig.splitHostPort(target.host)
        val config = com.hierynomus.smbj.SmbConfig.builder()
            .withTimeout(20, TimeUnit.SECONDS)
            .withReadTimeout(30, TimeUnit.SECONDS)
            .withWriteTimeout(30, TimeUnit.SECONDS)
            .withTransactTimeout(30, TimeUnit.SECONDS)
            .build()
        SMBClient(config).use { client ->
            client.connect(host, port).use { connection ->
                val session = connection.authenticate(authFor(target.username, target.password))
                val shareName = target.share.trim().trim('/')
                val share = session.connectShare(shareName) as? DiskShare
                    ?: throw IOException("\"$shareName\" is not a file share")
                return share.use(block)
            }
        }
    }

    internal fun authFor(username: String, password: String): AuthenticationContext =
        if (username.isBlank() && password.isBlank()) {
            AuthenticationContext.guest()
        } else {
            AuthenticationContext(username.trim(), password.toCharArray(), "")
        }

    suspend fun testConnection(target: SmbShare): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching { withShare(target) { it.list(smbPath(target.folder)) }; Unit }
    }

    suspend fun listAudio(target: SmbShare, maxFiles: Int = 10_000): Result<List<String>> = withContext(Dispatchers.IO) {
        runCatching {
            withShare(target) { share ->
                val audio = ArrayList<String>()
                val stack = ArrayDeque<String>()
                stack.add(target.folder)
                val visited = HashSet<String>()
                while (stack.isNotEmpty() && audio.size < maxFiles) {
                    val dir = stack.removeFirst()
                    if (!visited.add(dir.lowercase())) continue
                    for (info in share.list(smbPath(dir))) {
                        val name = info.fileName
                        if (name == "." || name == "..") continue
                        val childPath = if (dir.isBlank()) name else "$dir/$name"
                        val isDir = (info.fileAttributes and FileAttributes.FILE_ATTRIBUTE_DIRECTORY.value) != 0L
                        when {
                            isDir -> if (!visited.contains(childPath.lowercase())) stack.add(childPath)
                            SmbConfig.isAudioFile(name) -> audio.add(childPath)
                        }
                    }
                }
                audio
            }
        }
    }

    suspend fun copyTo(target: SmbShare, path: String, dest: File): Unit = withContext(Dispatchers.IO) {
        val context = coroutineContext
        withShare(target) { share ->
            share.openFile(
                smbPath(path),
                EnumSet.of(AccessMask.GENERIC_READ),
                null,
                SMB2ShareAccess.ALL,
                SMB2CreateDisposition.FILE_OPEN,
                null,
            ).use { file ->
                dest.outputStream().buffered().use { out ->
                    val chunk = ByteArray(256 * 1024)
                    var offset = 0L
                    while (true) {
                        context.ensureActive()
                        val read = file.read(chunk, offset, 0, chunk.size)
                        if (read <= 0) break
                        out.write(chunk, 0, read)
                        offset += read
                    }
                    if (offset == 0L) throw IOException("The file on the share is empty")
                }
            }
        }
    }

    fun smbPath(displayPath: String): String = displayPath.replace('/', '\\').trim('\\')
}
