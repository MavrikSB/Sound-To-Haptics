package com.sound.to.haptics.ui

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.sound.to.haptics.haptics.ChristmasTune
import com.sound.to.haptics.settings.PlaybackActivity
import com.sound.to.haptics.ui.apple.AppleAlert
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Month

object Holidays {
    private const val KEY_OVER = "christmas_2026_over"
    private const val TUNE_DELAY_MS = 900L
    private const val CHECK_MS = 30_000L
    private const val MIN_CHECK_MS = 100L
    private val newYear: LocalDate = LocalDate.of(2027, 1, 1)
    private val lastGreeting: LocalDate = LocalDate.of(2027, 1, 4)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var prefs: SharedPreferences? = null

    private val _christmas = MutableStateFlow(false)
    val christmas: StateFlow<Boolean> = _christmas.asStateFlow()

    private val _greeting = MutableStateFlow(false)
    val greeting: StateFlow<Boolean> = _greeting.asStateFlow()

    internal fun isChristmas(today: LocalDate, over: Boolean): Boolean = !over && today.year == 2026 && today.month == Month.DECEMBER

    internal fun isNewYear(today: LocalDate): Boolean = today in newYear..lastGreeting

    fun init(context: Context) {
        val stored = prefs ?: context.applicationContext.getSharedPreferences("holidays", Context.MODE_PRIVATE).also { prefs = it }
        _christmas.value = isChristmas(LocalDate.now(), stored.getBoolean(KEY_OVER, false))
    }

    suspend fun watch(context: Context) {
        val stored = prefs ?: return
        while (!stored.getBoolean(KEY_OVER, false)) {
            val today = LocalDate.now()
            _christmas.value = isChristmas(today, over = false)
            if (today >= newYear) {
                stored.edit().putBoolean(KEY_OVER, true).apply()
                if (isNewYear(today)) welcome(context.applicationContext)
                return
            }
            delay(Duration.between(LocalDateTime.now(), newYear.atStartOfDay()).toMillis().coerceIn(MIN_CHECK_MS, CHECK_MS))
        }
    }

    private fun welcome(context: Context) {
        _greeting.value = true
        scope.launch {
            PlaybackActivity.isPlaying.first { !it }
            delay(TUNE_DELAY_MS)
            ChristmasTune.play(context)
        }
    }

    fun dismissGreeting() {
        _greeting.value = false
    }
}

@Composable
fun NewYearGreeting() {
    val shown by Holidays.greeting.collectAsState()
    if (!shown) return
    AppleAlert(
        title = "Happy New Year! \uD83C\uDF89",
        message = "Thank you for using Sound To Haptics this year, it has been a great pleasure developing this app for people in need of it. This year will be filled with amazing updates and features!\n\nThank you kind one,\n\nMavrikSB",
        confirmLabel = "Thanks",
        onConfirm = Holidays::dismissGreeting,
        onDismiss = Holidays::dismissGreeting,
        dismissLabel = null,
    )
}
