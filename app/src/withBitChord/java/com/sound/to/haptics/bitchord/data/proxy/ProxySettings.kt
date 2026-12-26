package com.sound.to.haptics.bitchord.data.proxy

import android.content.Context
import android.content.SharedPreferences
import com.sound.to.haptics.bitchord.auth.EncryptedPrefs
import com.sound.to.haptics.bitchord.data.Http
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object ProxySettings {
    private var prefs: SharedPreferences? = null

    private val _config = MutableStateFlow(ProxyConfig())
    val config: StateFlow<ProxyConfig> = _config.asStateFlow()

    @Synchronized
    fun init(context: Context) {
        if (prefs != null) return
        val opened = EncryptedPrefs.open(context, "bitchord_proxy", "bitchord_proxy_plain")
        prefs = opened
        _config.value = ProxyConfig(
            enabled = opened.getBoolean(KEY_ENABLED, false),
            protocol = runCatching { ProxyProtocol.valueOf(opened.getString(KEY_PROTOCOL, null).orEmpty()) }
                .getOrDefault(ProxyProtocol.HTTP),
            host = opened.getString(KEY_HOST, "").orEmpty(),
            port = opened.getInt(KEY_PORT, 0),
            username = opened.getString(KEY_USERNAME, "").orEmpty(),
            password = opened.getString(KEY_PASSWORD, "").orEmpty(),
        ).normalized()
        ProxyRouter.setGlobal(_config.value)
    }

    fun set(config: ProxyConfig) {
        val normalized = config.normalized()
        val previous = _config.value
        _config.value = normalized
        prefs?.edit()
            ?.putBoolean(KEY_ENABLED, normalized.enabled)
            ?.putString(KEY_PROTOCOL, normalized.protocol.name)
            ?.putString(KEY_HOST, normalized.host)
            ?.putInt(KEY_PORT, normalized.port)
            ?.putString(KEY_USERNAME, normalized.username)
            ?.putString(KEY_PASSWORD, normalized.password)
            ?.apply()
        ProxyRouter.setGlobal(normalized)
        if (previous != normalized) Http.evictConnections()
    }

    private const val KEY_ENABLED = "proxy_enabled"
    private const val KEY_PROTOCOL = "proxy_protocol"
    private const val KEY_HOST = "proxy_host"
    private const val KEY_PORT = "proxy_port"
    private const val KEY_USERNAME = "proxy_username"
    private const val KEY_PASSWORD = "proxy_password"
}
