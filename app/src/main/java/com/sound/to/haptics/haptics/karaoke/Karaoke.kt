package com.sound.to.haptics.haptics.karaoke

import android.content.Context
import android.content.SharedPreferences
import com.sound.to.haptics.haptics.automix.AutomixModels
import com.sound.to.haptics.settings.AppSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class KaraokeStem { Vocals, Drums, Bass, Other }

data class KaraokeMix(
    val vocals: Float = 1f,
    val drums: Float = 1f,
    val bass: Float = 1f,
    val other: Float = 1f,
) {
    operator fun get(stem: KaraokeStem): Float = when (stem) {
        KaraokeStem.Vocals -> vocals
        KaraokeStem.Drums -> drums
        KaraokeStem.Bass -> bass
        KaraokeStem.Other -> other
    }

    fun with(stem: KaraokeStem, level: Float): KaraokeMix = when (stem) {
        KaraokeStem.Vocals -> copy(vocals = level)
        KaraokeStem.Drums -> copy(drums = level)
        KaraokeStem.Bass -> copy(bass = level)
        KaraokeStem.Other -> copy(other = level)
    }

    fun stemLevels(vocalsOnly: Boolean): FloatArray = FloatArray(StemSeparator.STEMS) { 1f }.also {
        if (!vocalsOnly) {
            it[StemSeparator.DRUMS] = drums
            it[StemSeparator.BASS] = bass
            it[StemSeparator.OTHER] = other
        }
        it[StemSeparator.VOCALS] = vocals
    }

    fun turnsSomethingDown(vocalsOnly: Boolean): Boolean = stemLevels(vocalsOnly).any { it < 1f }
}

enum class KaraokeStatus { Off, Preparing, Singing, NotOnThisOutput, Failed }

object Karaoke {
    val enabled = MutableStateFlow(false)

    private val _mix = MutableStateFlow(KaraokeMix())
    val mix: StateFlow<KaraokeMix> = _mix.asStateFlow()

    val status = MutableStateFlow(KaraokeStatus.Off)

    val unsupported: StateFlow<Boolean> get() = KaraokeDevice.unsupported

    private var prefs: SharedPreferences? = null

    @Synchronized
    fun install(context: Context) {
        KaraokeDevice.install(context)
        AutomixModels.install(context)
        if (prefs != null) return
        val stored = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).also { prefs = it }
        _mix.value = KaraokeMix(
            vocals = stored.getFloat(KaraokeStem.Vocals.key, 1f).coerceIn(0f, 1f),
            drums = stored.getFloat(KaraokeStem.Drums.key, 1f).coerceIn(0f, 1f),
            bass = stored.getFloat(KaraokeStem.Bass.key, 1f).coerceIn(0f, 1f),
            other = stored.getFloat(KaraokeStem.Other.key, 1f).coerceIn(0f, 1f),
        )
    }

    fun setEnabled(on: Boolean) {
        enabled.value = on && AppSettings.state.value.karaokeFeature && !KaraokeDevice.unsupported.value
    }

    fun setFeature(on: Boolean) {
        AppSettings.setKaraokeFeature(on)
        if (!on) enabled.value = false else AutomixModels.downloadKaraoke()
    }

    fun setLevel(stem: KaraokeStem, value: Float) {
        val clamped = value.coerceIn(0f, 1f)
        _mix.value = _mix.value.with(stem, clamped)
        prefs?.edit()?.putFloat(stem.key, clamped)?.apply()
    }

    private val KaraokeStem.key: String get() = "level_" + name.lowercase()
    private const val PREFS = "karaoke"
}
