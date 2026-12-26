package com.sound.to.haptics.ui.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.sound.to.haptics.settings.AppSettings
import com.sound.to.haptics.settings.AppSettingsState
import com.sound.to.haptics.settings.SessionEffects
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.math.roundToInt

object HomeSections {
    const val TOP_PICKS = "Top Picks for You"
    const val RECENTS = "Recents"
    const val MOODS = "Find Your Mood"
    const val PLAYLISTS = "Your playlists"

    val seen = MutableStateFlow<List<String>>(emptyList())

    fun isSpeedDial(title: String): Boolean = title.contains("listen again", ignoreCase = true)

    fun <T> arrange(items: List<T>, settings: AppSettingsState, title: (T) -> String): List<T> {
        val order = settings.homeOrder
        return items
            .filter { title(it) !in settings.homeHidden }
            .sortedBy { order.indexOf(title(it)).let { i -> if (i < 0) Int.MAX_VALUE else i } }
    }
}

@Composable
internal fun CustomizeHomePage(settings: AppSettingsState) {
    val seen by HomeSections.seen.collectAsState()
    val feed = remember(seen, settings.homeOrder) {
        (settings.homeOrder.filter { it in seen } + seen.filter { it !in settings.homeOrder }).distinct()
    }
    fun toggle(title: String, on: Boolean) =
        AppSettings.setHomeHidden(if (on) settings.homeHidden - title else settings.homeHidden + title)

    SettingsGroup(topSpacing = 0.dp, footer = "Show, hide and reorder sections") {
        SettingsSwitchRow(title = HomeSections.TOP_PICKS, checked = !settings.hideTopPicks, onCheckedChange = { AppSettings.setHideTopPicks(!it) })
        RowDivider()
        SettingsSwitchRow(title = HomeSections.RECENTS, checked = !settings.hideRecents, onCheckedChange = { AppSettings.setHideRecents(!it) })
        RowDivider()
        SettingsSwitchRow(title = HomeSections.MOODS, checked = !settings.hideHomeMoods, onCheckedChange = { AppSettings.setHideHomeMoods(!it) })
        RowDivider()
        SettingsSwitchRow(title = HomeSections.PLAYLISTS, checked = HomeSections.PLAYLISTS !in settings.homeHidden, onCheckedChange = { toggle(HomeSections.PLAYLISTS, it) })
    }
    if (feed.isNotEmpty()) {
        SettingsGroup(header = "Drag to reorder", footer = null) {
            feed.forEachIndexed { index, title ->
                if (index > 0) RowDivider()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        SettingsSwitchRow(title = title, checked = title !in settings.homeHidden, onCheckedChange = { toggle(title, it) })
                    }
                    Column(Modifier.padding(end = 8.dp)) {
                        IconButton(onClick = { AppSettings.setHomeOrder(feed.toMutableList().apply { add(index - 1, removeAt(index)) }) }, enabled = index > 0, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Move $title up")
                        }
                        IconButton(onClick = { AppSettings.setHomeOrder(feed.toMutableList().apply { add(index + 1, removeAt(index)) }) }, enabled = index < feed.lastIndex, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Move $title down")
                        }
                    }
                }
            }
        }
    }
    SettingsGroup {
        DestructiveRow("Reset to default") {
            AppSettings.setHomeOrder(emptyList())
            AppSettings.setHomeHidden(emptySet())
            AppSettings.setHideTopPicks(false)
            AppSettings.setHideRecents(false)
            AppSettings.setHideHomeMoods(false)
        }
    }
}

@Composable
internal fun EqualizerPage(settings: AppSettingsState, sessionId: Int, onSystemEqualizer: (() -> Unit)?) {
    val context = LocalContext.current
    val info = remember(sessionId) { SessionEffects.info(context, sessionId) }
    SettingsGroup(topSpacing = 0.dp, footer = if (info == null) "This device has no equalizer effect for apps." else "Shapes the sound inside Sound To Haptics, before it reaches the system.") {
        SettingsSwitchRow(
            icon = com.sound.to.haptics.ui.icons.SfIcons.Tune,
            title = "Equalizer",
            checked = settings.eqEnabled,
            enabled = info != null,
            onCheckedChange = { AppSettings.setEqEnabled(it); SessionEffects.apply() },
        )
    }
    if (info != null && settings.eqEnabled) {
        if (info.presets.isNotEmpty()) {
            ChoiceGroup(
                header = "Preset",
                options = listOf(-1) + info.presets.indices.toList(),
                selected = settings.eqPreset,
                label = { if (it < 0) "Manual" else info.presets[it] },
                footer = null,
            ) { preset ->
                val levels = if (preset < 0) settings.eqBands else SessionEffects.presetLevels(context, preset)
                AppSettings.setEqBands(levels, preset)
                SessionEffects.apply()
            }
        }
        val levels = info.centersHz.indices.map { settings.eqBands.getOrNull(it) ?: 0 }
        val span = (info.maxMb - info.minMb).coerceAtLeast(1)
        SettingsGroup(header = "Bands", footer = "Moving a band leaves the preset behind and the curve becomes your own.") {
            info.centersHz.forEachIndexed { band, hz ->
                if (band > 0) RowDivider()
                SliderRow(
                    icon = com.sound.to.haptics.ui.icons.SfIcons.GraphicEq,
                    title = if (hz >= 1000) "${"%.1f".format(java.util.Locale.ROOT, hz / 1000f).removeSuffix(".0")} kHz" else "$hz Hz",
                    value = "%+.1f dB".format(java.util.Locale.ROOT, levels[band] / 100f),
                    sliderValue = (levels[band] - info.minMb).toFloat() / span,
                    onSliderValue = { v ->
                        val mb = ((info.minMb + v * span) / 50f).roundToInt() * 50
                        AppSettings.setEqBands(levels.toMutableList().also { it[band] = mb }, -1)
                        SessionEffects.apply()
                    },
                )
            }
        }
        SettingsGroup {
            DestructiveRow("Reset all bands") {
                AppSettings.setEqBands(List(info.centersHz.size) { 0 }, -1)
                SessionEffects.apply()
            }
        }
    }
    if (onSystemEqualizer != null) {
        SettingsGroup(footer = "Runs after Sound To Haptics', on the whole audio session. Using both applies both.") {
            SettingsRow(icon = com.sound.to.haptics.ui.icons.SfIcons.Tune, title = "System equalizer", subtitle = "Your device's own panel", onClick = onSystemEqualizer)
        }
    }
}
