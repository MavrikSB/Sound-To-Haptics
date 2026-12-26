package com.sound.to.haptics.settings

import android.content.Context
import java.io.File
import kotlin.concurrent.thread

object UpdateCleanup {
    private const val INSTALLED_AT = "installed_at"
    private const val DOOMED = "old_music"
    private val rebuilt = listOf(".timeline", ".tbake.ogg", ".tbake.tag", ".vocals.pcm", ".motor", ".transient", ".stems.ogg")
    private val rebuiltTracks = Regex(""".+\.transient\d*\.ogg""")

    fun run(context: Context) {
        val app = context.applicationContext
        val seen = app.getSharedPreferences("update_cleanup", Context.MODE_PRIVATE)
        val installed = app.packageManager.getPackageInfo(app.packageName, 0).lastUpdateTime
        if (seen.getLong(INSTALLED_AT, 0L) != installed) {
            wipe(app.filesDir, app.cacheDir)
            seen.edit().putLong(INSTALLED_AT, installed).apply()
        }
        thread(name = "old-music", priority = Thread.MIN_PRIORITY) {
            app.filesDir.listFiles { f -> f.name.startsWith(DOOMED) }?.forEach { it.deleteRecursively() }
        }
    }

    internal fun wipe(files: File, cache: File) {
        files.listFiles { f -> f.name.startsWith("bitchord_haptics") || f.name == "demo" }?.forEach {
            if (!it.renameTo(File(files, "$DOOMED-${System.nanoTime()}"))) it.deleteRecursively()
        }
        File(files, "haptic_library").listFiles { f -> rebuilt.any(f.name::endsWith) || rebuiltTracks.matches(f.name) }?.forEach { it.delete() }
        listOf("karaoke", "haptic_only").forEach { File(cache, it).deleteRecursively() }
        cache.listFiles { f -> f.isFile && listOf("wave_", "bitchord_dl_", "bitchord_analyze_").any(f.name::startsWith) }?.forEach { it.delete() }
    }
}
