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
import com.sound.to.haptics.ui.apple.AppleAlert
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class AppRelease(val tag: String, val title: String, val apkUrl: String, val notes: String = "")

object AppUpdater {
    private const val LATEST = "https://api.github.com/repos/RNDMBG/Sound-To-Haptics/releases/latest"
    val offer = MutableStateFlow<AppRelease?>(null)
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

    fun releaseNotes(body: String, maxLines: Int = 6): String {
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

    suspend fun downloadAndInstall(context: Context, release: AppRelease) {
        Toast.makeText(context, "Downloading ${release.title}…", Toast.LENGTH_SHORT).show()
        val apk = withContext(Dispatchers.IO) {
            runCatching {
                val dir = File(context.cacheDir, "updates").apply { deleteRecursively(); mkdirs() }
                val target = File(dir, "update.apk")
                val connection = URL(release.apkUrl).openConnection() as HttpURLConnection
                connection.instanceFollowRedirects = true
                connection.inputStream.use { input -> target.outputStream().use { input.copyTo(it) } }
                target.takeIf { it.length() > 0L }
            }.getOrNull()
        }
        if (apk == null) {
            Toast.makeText(context, "Update download failed", Toast.LENGTH_SHORT).show()
            return
        }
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
    LaunchedEffect(autoUpdates) {
        if (autoUpdates) AppUpdater.checkOnLaunch()
    }
    val shown = release ?: return
    AppleAlert(
        title = "Update Available",
        message = "${shown.title} is ready. You have ${BuildConfig.VERSION_NAME}." + if (shown.notes.isNotBlank()) "\n\nWhat's new\n${shown.notes}" else "",
        confirmLabel = "Update",
        dismissLabel = "Later",
        onConfirm = {
            AppUpdater.offer.value = null
            scope.launch { AppUpdater.downloadAndInstall(context.applicationContext, shown) }
        },
        onDismiss = { AppUpdater.offer.value = null },
    )
}
