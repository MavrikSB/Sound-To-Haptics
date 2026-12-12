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
import com.sound.to.haptics.BuildConfig
import com.sound.to.haptics.debug.DebugFlags
import com.sound.to.haptics.settings.AppSettings
import com.sound.to.haptics.settings.PlaybackActivity
import com.sound.to.haptics.settings.ThemeMode
import com.sound.to.haptics.ui.RootScreen
import com.sound.to.haptics.ui.theme.HapticStudioTheme

class MainActivity : ComponentActivity() {
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) com.sound.to.haptics.haptics.HapticGuard.onAppRefocused(com.sound.to.haptics.settings.PlaybackActivity.isPlaying.value)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        AppSettings.init(applicationContext)
        val appContext = applicationContext
        coil.Coil.setImageLoader {
            coil.ImageLoader.Builder(appContext)
                .respectCacheHeaders(false)
                .build()
        }
        com.sound.to.haptics.haptics.stems.StemModel.refresh(applicationContext)

        if (BuildConfig.FLAVOR == "withBitChord" && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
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
            androidx.compose.runtime.SideEffect { rootView.isHapticFeedbackEnabled = !playingNow }
            val userSettings by AppSettings.state.collectAsState()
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
                            com.sound.to.haptics.ui.onboarding.OnboardingScreen(onDone = com.sound.to.haptics.settings.AppSettings::setOnboarded)
                        }
                    }
                }
            }
        }
    }
}
