package com.sound.to.haptics.update

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import com.sound.to.haptics.BuildConfig
import com.sound.to.haptics.settings.AppSettings
import com.sound.to.haptics.ui.apple.AlertShell
import com.sound.to.haptics.ui.apple.AlertHeader
import com.sound.to.haptics.ui.apple.AlertAction
import com.sound.to.haptics.ui.apple.AlertRule
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

sealed interface UpdateDownload {
    data object Idle : UpdateDownload
    data class Downloading(val fraction: Float) : UpdateDownload
    data class Ready(val apk: File) : UpdateDownload
    data class Failed(val message: String) : UpdateDownload
}

data class AppRelease(val tag: String, val title: String, val apkUrl: String, val notes: String = "")

object AppUpdater {
    private const val LATEST = "https://api.github.com/repos/MavrikSB/Sound-To-Haptics/releases/latest"
    val offer = MutableStateFlow<AppRelease?>(null)
    val download = MutableStateFlow<UpdateDownload>(UpdateDownload.Idle)
    private var checkedThisLaunch = false

    fun versionOf(text: String): List<Int> = Regex("\\d+").findAll(text).map { it.value.toInt() }.toList()

    fun isNewer(remote: String, current: String): Boolean {
        val a = versionOf(remote)
        val b = versionOf(current)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    fun releaseNotes(body: String, maxLines: Int = 40): String {
        val lines = body.lines()
            .map { it.trim().trimStart('#', '*', '-', '>', ' ').replace("**", "").replace("`", "").trim() }
            .filter { it.isNotEmpty() }
        val kept = lines.take(maxLines).map { "• $it" }
        return (kept + if (lines.size > maxLines) listOf("…") else emptyList()).joinToString("\n")
    }

    fun pickApk(names: List<String>, flavor: String): String? =
        names.firstOrNull { it.endsWith(".apk", true) && it.contains(flavor, true) }
            ?: names.firstOrNull { it.endsWith(".apk", true) }

    suspend fun latest(): AppRelease? = withContext(Dispatchers.IO) {
        runCatching {
            val connection = URL(LATEST).openConnection() as HttpURLConnection
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            connection.connectTimeout = 8_000
            connection.readTimeout = 8_000
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val assets = json.getJSONArray("assets")
            val byName = (0 until assets.length()).associate { i ->
                val asset = assets.getJSONObject(i)
                asset.getString("name") to asset.getString("browser_download_url")
            }
            val apk = pickApk(byName.keys.toList(), BuildConfig.FLAVOR) ?: return@runCatching null
            val tag = json.getString("tag_name")
            AppRelease(tag, json.optString("name").ifBlank { tag }, byName.getValue(apk), releaseNotes(json.optString("body")))
        }.getOrNull()
    }

    suspend fun checkOnLaunch() {
        if (checkedThisLaunch) return
        checkedThisLaunch = true
        latest()?.takeIf { isNewer(it.tag, BuildConfig.VERSION_NAME) }?.let { offer.value = it }
    }

    suspend fun checkNow(context: Context) {
        val release = latest()
        when {
            release == null -> Toast.makeText(context, "Couldn't reach GitHub", Toast.LENGTH_SHORT).show()
            isNewer(release.tag, BuildConfig.VERSION_NAME) -> offer.value = release
            else -> Toast.makeText(context, "You're on the latest version", Toast.LENGTH_SHORT).show()
        }
    }

    suspend fun download(context: Context, release: AppRelease) {
        download.value = UpdateDownload.Downloading(0f)
        download.value = withContext(Dispatchers.IO) {
            runCatching {
                val dir = File(context.cacheDir, "updates").apply { deleteRecursively(); mkdirs() }
                val target = File(dir, "update.apk")
                val connection = URL(release.apkUrl).openConnection() as HttpURLConnection
                connection.instanceFollowRedirects = true
                val total = connection.contentLengthLong
                connection.inputStream.use { input ->
                    target.outputStream().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        var done = 0L
                        while (true) {
                            ensureActive()
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            done += read
                            if (total > 0) download.value = UpdateDownload.Downloading(done.toFloat() / total)
                        }
                    }
                }
                if (target.length() > 0L) UpdateDownload.Ready(target) else UpdateDownload.Failed("The download was empty.")
            }.getOrElse { if (it is kotlinx.coroutines.CancellationException) UpdateDownload.Idle else UpdateDownload.Failed("Couldn't download the update.") }
        }
    }

    fun install(context: Context, apk: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
        val install = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(install)
    }
}

@Composable
fun UpdatePrompt() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val autoUpdates = AppSettings.state.collectAsState().value.autoUpdates
    val release by AppUpdater.offer.collectAsState()
    val state by AppUpdater.download.collectAsState()
    var job by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    LaunchedEffect(autoUpdates) {
        if (autoUpdates) AppUpdater.checkOnLaunch()
    }
    val shown = release ?: return
    val dismiss = { AppUpdater.offer.value = null }
    val start = { job = scope.launch { AppUpdater.download(context.applicationContext, shown) } }
    AlertShell(onDismiss = dismiss) { close ->
        AlertHeader(
            "Software Update",
            when (val current = state) {
                is UpdateDownload.Downloading -> "Downloading ${shown.title}… ${(current.fraction * 100).toInt()}%"
                is UpdateDownload.Ready -> "${shown.title} is ready to install."
                is UpdateDownload.Failed -> current.message
                UpdateDownload.Idle -> "${shown.title} is available. You have ${BuildConfig.VERSION_NAME}."
            },
        )
        val downloading = state as? UpdateDownload.Downloading
        if (downloading != null) {
            val fraction by animateFloatAsState(downloading.fraction, label = "updateProgress")
            Box(
                Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp).fillMaxWidth().height(4.dp)
                    .clip(RoundedCornerShape(2.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)),
            ) {
                Box(Modifier.fillMaxWidth(fraction).height(4.dp).clip(RoundedCornerShape(2.dp)).background(MaterialTheme.colorScheme.primary))
            }
        }
        if (shown.notes.isNotBlank()) {
            AlertRule()
            Text(
                "What's New",
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp, fontWeight = FontWeight.W600),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            )
            Box(Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp).heightIn(max = 220.dp).verticalScroll(rememberScrollState())) {
                Text(shown.notes, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 18.sp), color = MaterialTheme.colorScheme.onSurface)
            }
        }
        AlertRule()
        when (val current = state) {
            is UpdateDownload.Downloading -> AlertAction("Cancel", emphasised = false, onClick = { job?.cancel(); AppUpdater.download.value = UpdateDownload.Idle })
            is UpdateDownload.Ready -> {
                AlertAction("Install Now", emphasised = true, onClick = { AppUpdater.install(context, current.apk) })
                AlertRule()
                AlertAction("Later", emphasised = false, onClick = { close(dismiss) })
            }
            is UpdateDownload.Failed -> {
                AlertAction("Try Again", emphasised = true, onClick = start)
                AlertRule()
                AlertAction("Later", emphasised = false, onClick = { close(dismiss) })
            }
            UpdateDownload.Idle -> {
                AlertAction("Download Now", emphasised = true, onClick = start)
                AlertRule()
                AlertAction("Remind Me Later", emphasised = false, onClick = { close(dismiss) })
            }
        }
    }
}
