package com.sound.to.haptics

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.background
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.compose.foundation.layout.isImeVisible
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.sound.to.haptics.BuildConfig
import com.sound.to.haptics.debug.DebugFlags
import com.sound.to.haptics.haptics.timeline.TransientWatch
import com.sound.to.haptics.settings.AppSettings
import com.sound.to.haptics.settings.UpdateCleanup
import com.sound.to.haptics.settings.PlaybackActivity
import com.sound.to.haptics.settings.ThemeMode
import com.sound.to.haptics.ui.RootScreen
import com.sound.to.haptics.ui.theme.HapticStudioTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) com.sound.to.haptics.haptics.HapticGuard.onAppRefocused(com.sound.to.haptics.settings.PlaybackActivity.isPlaying.value)
    }

    override fun dispatchTouchEvent(event: android.view.MotionEvent): Boolean {
        if (event.actionMasked == android.view.MotionEvent.ACTION_CANCEL) TransientWatch.interrupted()
        return super.dispatchTouchEvent(event)
    }

    @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        AppSettings.init(applicationContext)
        UpdateCleanup.run(applicationContext)
        com.sound.to.haptics.ui.Holidays.init(applicationContext)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) { com.sound.to.haptics.ui.Holidays.watch(applicationContext) }
        }
        com.sound.to.haptics.haptics.automix.AutomixModels.install(applicationContext)
        TransientWatch.install(applicationContext)
        val appContext = applicationContext
        coil.Coil.setImageLoader {
            coil.ImageLoader.Builder(appContext)
                .respectCacheHeaders(false)
                .build()
        }
        com.sound.to.haptics.haptics.stems.StemModel.refresh(applicationContext)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            androidx.core.content.ContextCompat.checkSelfPermission(
                this,
                android.Manifest.permission.POST_NOTIFICATIONS,
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 10_001)
        }
        enableEdgeToEdge()
        setContent {
            val flags by DebugFlags.featureFlags.collectAsState()
            val playingNow by com.sound.to.haptics.settings.PlaybackActivity.isPlaying.collectAsState()
            val rootView = androidx.compose.ui.platform.LocalView.current
            val userSettings by AppSettings.state.collectAsState()
            androidx.compose.runtime.SideEffect { rootView.isHapticFeedbackEnabled = userSettings.hapticFeedback && !playingNow }
            val typing = androidx.compose.foundation.layout.WindowInsets.isImeVisible
            LaunchedEffect(typing) { if (!typing) TransientWatch.interrupted() }
            val wasPlaying = androidx.compose.runtime.remember { booleanArrayOf(false) }
            LaunchedEffect(playingNow) {
                if (wasPlaying[0] && !playingNow && userSettings.hapticFeedback) {
                    rootView.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK)
                }
                wasPlaying[0] = playingNow
            }
            val systemDark = isSystemInDarkTheme()
            val userDark = when (userSettings.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            HapticStudioTheme(
                darkTheme = if (flags.forceDarkTonalElevation) true else userDark,
                themeStyle = userSettings.themeStyle,
            ) {
                val isPlaying by PlaybackActivity.isPlaying.collectAsState()
                LaunchedEffect(userSettings.keepScreenOnWhilePlaying, isPlaying) {
                    val shouldKeepOn = userSettings.keepScreenOnWhilePlaying && isPlaying
                    if (shouldKeepOn) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                }
                androidx.compose.foundation.layout.Box(
                    Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
                ) {
                    androidx.compose.runtime.CompositionLocalProvider(
                        androidx.compose.material3.LocalContentColor provides MaterialTheme.colorScheme.onBackground,
                    ) {
                        RootScreen()
                        com.sound.to.haptics.update.UpdatePrompt()
                        if (!com.sound.to.haptics.settings.AppSettings.state.collectAsState().value.onboarded) {
                            com.sound.to.haptics.ui.onboarding.OnboardingScreen(onDone = { AppSettings.setOnboarded(true) })
                        } else {
                            com.sound.to.haptics.ui.NewYearGreeting()
                        }
                    }
                }
            }
        }
    }
}
