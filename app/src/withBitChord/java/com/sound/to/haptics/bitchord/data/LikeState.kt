package com.sound.to.haptics.bitchord.data

import android.content.Context
import android.content.SharedPreferences
import com.sound.to.haptics.bitchord.data.model.LikeStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object LikeState {
    private val _overrides = MutableStateFlow<Map<String, LikeStatus>>(emptyMap())
    val overrides: StateFlow<Map<String, LikeStatus>> = _overrides.asStateFlow()

    private var prefs: SharedPreferences? = null

    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences("bitchord_likes", Context.MODE_PRIVATE)
        prefs = p
        val saved = p.all.mapNotNull { (k, v) -> (v as? String)?.let { runCatching { LikeStatus.valueOf(it) }.getOrNull() }?.let { k to it } }.toMap()
        _overrides.value = _overrides.value + saved
    }

    fun set(videoId: String, status: LikeStatus) {
        _overrides.value += (videoId to status)
        prefs?.edit()?.putString(videoId, status.name)?.apply()
    }

    fun rememberStated(videoId: String, stated: LikeStatus?) {
        if (stated != null && stated != LikeStatus.INDIFFERENT && videoId !in _overrides.value) {
            set(videoId, stated)
        }
    }

    fun seedLiked(videoIds: Set<String>) {
        if (videoIds.isEmpty()) return
        val next = _overrides.value.toMutableMap()
        videoIds.forEach { next.putIfAbsent(it, LikeStatus.LIKE) }
        if (next != _overrides.value) _overrides.value = next
    }

    fun clear() {
        _overrides.value = emptyMap()
        prefs?.edit()?.clear()?.apply()
    }
}
