package com.sound.to.haptics.ui.settings

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.media.audiofx.AudioEffect
import android.net.Uri
import android.view.Display
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import coil.annotation.ExperimentalCoilApi
import coil.imageLoader
import com.sound.to.haptics.settings.AppSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.roundToInt

internal fun Context.findActivity(): Activity? {
    var c: Context? = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

internal fun Display.sameSizeModes(): List<Display.Mode> {
    val current = mode
    return supportedModes.filter { it.physicalWidth == current.physicalWidth && it.physicalHeight == current.physicalHeight }
}

internal fun Display.supportedRefreshRates(): List<Int> =
    sameSizeModes().map { it.refreshRate.roundToInt() }.distinct().sorted()

@Composable
internal fun ApplyPerformanceMode(enabled: Boolean, refreshRate: Float) {
    val view = LocalView.current
    DisposableEffect(enabled, refreshRate) {
        val window = view.context.findActivity()?.window
        val display = view.display
        if (window != null && display != null) {
            val attrs = window.attributes
            attrs.preferredDisplayModeId = if (enabled) {
                val modes = display.sameSizeModes()
                val wanted = if (refreshRate > 0f) refreshRate else modes.maxOfOrNull { it.refreshRate } ?: 0f
                modes.minByOrNull { abs(it.refreshRate - wanted) }?.modeId ?: 0
            } else {
                0
            }
            window.attributes = attrs
        }
        onDispose {}
    }
}

internal fun openSystemEqualizer(context: Context, sessionId: Int): Boolean {
    val intent = Intent(AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL).apply {
        putExtra(AudioEffect.EXTRA_AUDIO_SESSION, sessionId)
        putExtra(AudioEffect.EXTRA_PACKAGE_NAME, context.packageName)
        putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
    }
    val activity = context.findActivity() ?: return false
    if (intent.resolveActivity(context.packageManager) == null) return false
    return runCatching { activity.startActivityForResult(intent, 0) }.isSuccess
}

internal fun hasSystemEqualizer(context: Context): Boolean =
    Intent(AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL).resolveActivity(context.packageManager) != null

@OptIn(ExperimentalCoilApi::class)
internal suspend fun clearImageCache(context: Context) = withContext(Dispatchers.IO) {
    context.imageLoader.memoryCache?.clear()
    context.imageLoader.diskCache?.clear()
}

internal object SettingsBackup {
    private const val FORMAT = "sound-to-haptics-backup"
    private val FILES = listOf("app_settings", "bitchord_player")

    fun suggestedName(): String = "sound-to-haptics-" + java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date()) + ".json"

    private fun encode(value: Any?): JSONObject? = when (value) {
        is Boolean -> JSONObject().put("t", "b").put("v", value)
        is Int -> JSONObject().put("t", "i").put("v", value)
        is Long -> JSONObject().put("t", "l").put("v", value)
        is Float -> JSONObject().put("t", "f").put("v", value.toDouble())
        is String -> JSONObject().put("t", "s").put("v", value)
        is Set<*> -> JSONObject().put("t", "set").put("v", JSONArray(value.filterIsInstance<String>()))
        else -> null
    }

    private fun decode(o: JSONObject): Any? = when (o.optString("t")) {
        "b" -> o.getBoolean("v")
        "i" -> o.getInt("v")
        "l" -> o.getLong("v")
        "f" -> o.getDouble("v").toFloat()
        "s" -> o.getString("v")
        "set" -> o.getJSONArray("v").let { a -> (0 until a.length()).map { a.getString(it) }.toSet() }
        else -> null
    }

    suspend fun exportTo(context: Context, target: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject().put("format", FORMAT).put("version", 1)
            var count = 0
            FILES.forEach { name ->
                val values = if (name == "app_settings") AppSettings.exportValues() else context.getSharedPreferences(name, Context.MODE_PRIVATE).all
                val obj = JSONObject()
                values.forEach { (k, v) -> encode(v)?.let { obj.put(k, it); count++ } }
                root.put(name, obj)
            }
            context.contentResolver.openOutputStream(target, "wt")?.use { it.write(root.toString(2).toByteArray()) }
                ?: error("couldn't open the file")
            count
        }
    }

    suspend fun importFrom(context: Context, source: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val text = context.contentResolver.openInputStream(source)?.use { it.readBytes().decodeToString() } ?: error("couldn't open the file")
            val root = JSONObject(text)
            require(root.optString("format") == FORMAT) { "not a Sound To Haptics backup" }
            var count = 0
            FILES.forEach { name ->
                val obj = root.optJSONObject(name) ?: return@forEach
                val values = obj.keys().asSequence().associateWith { k -> decode(obj.getJSONObject(k)) }.filterValues { it != null }
                count += values.size
                if (name == "app_settings") {
                    withContext(Dispatchers.Main) { AppSettings.importValues(context, values) }
                } else {
                    context.getSharedPreferences(name, Context.MODE_PRIVATE).edit().apply {
                        clear()
                        values.forEach { (k, v) ->
                            when (v) {
                                is Boolean -> putBoolean(k, v)
                                is Int -> putInt(k, v)
                                is Long -> putLong(k, v)
                                is Float -> putFloat(k, v)
                                is String -> putString(k, v)
                                is Set<*> -> putStringSet(k, v.filterIsInstance<String>().toSet())
                            }
                        }
                    }.commit()
                }
            }
            count
        }
    }
}
